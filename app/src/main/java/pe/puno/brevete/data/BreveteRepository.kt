package pe.puno.brevete.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject
import pe.puno.brevete.data.db.BreveteDao
import pe.puno.brevete.data.db.ChecklistStateEntity
import pe.puno.brevete.data.db.CircuitAttemptEntity
import pe.puno.brevete.data.db.ExamAnswerEntity
import pe.puno.brevete.data.db.ExamAttemptEntity
import pe.puno.brevete.data.db.QuestionProgressEntity
import pe.puno.brevete.data.db.SavedExamSessionEntity
import pe.puno.brevete.data.model.DEFAULT_PUNO_STEPS
import pe.puno.brevete.data.model.DrtcChecklistStep
import pe.puno.brevete.data.model.MasteryState
import pe.puno.brevete.data.model.Question
import pe.puno.brevete.data.model.ReadinessSummary
import pe.puno.brevete.data.model.ShuffledQuestion
import pe.puno.brevete.data.model.StudyFilter
import pe.puno.brevete.data.model.Topic
import pe.puno.brevete.data.model.TopicStat
import kotlin.math.roundToInt
import kotlin.random.Random

object BalotarioParser {
    fun parse(jsonText: String): List<Question> {
        val arr = JSONArray(jsonText)
        val out = ArrayList<Question>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val opts = List(optsArr.length()) { idx -> optsArr.getString(idx) }
            val topicCode = obj.getString("topic")
            out.add(
                Question(
                    id = obj.getInt("id"),
                    topic = Topic.fromCode(topicCode),
                    topicLabel = obj.optString("topicLabel", Topic.fromCode(topicCode).label),
                    signalCode = obj.optString("signalCode", ""),
                    statement = obj.getString("statement"),
                    options = opts,
                    correctIndex = obj.getInt("correctIndex"),
                    image = obj.optString("image", ""),
                    explanation = obj.optString("explanation", ""),
                    tip = obj.optString("tip", ""),
                    isTrap = obj.optBoolean("isTrap", false)
                )
            )
        }
        return out.sortedBy { it.id }
    }
}

object ExamEngine {
    const val EXAM_QUESTION_COUNT = 40
    const val EXAM_DURATION_SEC = 40 * 60
    const val MIN_PASSING_SCORE = 35

    fun shuffleQuestion(q: Question, random: Random = Random.Default): ShuffledQuestion {
        // Keep "Todas las alternativas..." or "Ninguna de las alternativas..." at position D (index 3)
        // if present at index 3, while shuffling the other 3 options, matching real exam readability!
        val lastOpt = q.options.getOrNull(3)?.lowercase().orEmpty()
        val pinLast = lastOpt.contains("todas las alternativas") ||
            lastOpt.contains("todas son correctas") ||
            lastOpt.contains("ninguna de las alternativas") ||
            lastOpt.contains("a y c son correctas") ||
            lastOpt.contains("a y b son correctas")

        val order = if (pinLast) {
            listOf(0, 1, 2).shuffled(random) + 3
        } else {
            listOf(0, 1, 2, 3).shuffled(random)
        }
        return ShuffledQuestion(question = q, optionOrder = order)
    }

    /**
     * Generates a 40-question exam from the 200-question official bank.
     * @param smartCoverage if true, prioritizes unseen and failed questions so the student covers all 200 faster.
     */
    fun generateExam(
        allQuestions: List<Question>,
        progressMap: Map<Int, QuestionProgressEntity>,
        smartCoverage: Boolean = false,
        random: Random = Random.Default
    ): List<ShuffledQuestion> {
        val chosen = if (!smartCoverage) {
            allQuestions.shuffled(random).take(EXAM_QUESTION_COUNT)
        } else {
            allQuestions
                .shuffled(random)
                .sortedBy { q ->
                    val p = progressMap[q.id]
                    when (p?.masteryState ?: MasteryState.UNSEEN) {
                        MasteryState.FAILED -> 0
                        MasteryState.UNSEEN -> 1
                        MasteryState.LEARNING -> 2
                        MasteryState.MASTERED -> 3
                    }
                }
                .take(EXAM_QUESTION_COUNT)
                .shuffled(random)
        }
        return chosen.map { shuffleQuestion(it, random) }
    }

    fun computeReadiness(
        totalQuestions: Int,
        progressMap: Map<Int, QuestionProgressEntity>,
        exams: List<ExamAttemptEntity>,
        circuits: List<CircuitAttemptEntity>
    ): ReadinessSummary {
        var seen = 0
        var mastered = 0
        var failed = 0
        var learning = 0
        for (p in progressMap.values) {
            when (p.masteryState) {
                MasteryState.UNSEEN -> Unit
                MasteryState.FAILED -> {
                    seen++
                    failed++
                }
                MasteryState.LEARNING -> {
                    seen++
                    learning++
                }
                MasteryState.MASTERED -> {
                    seen++
                    mastered++
                }
            }
        }

        val last5 = exams.take(5)
        val last5Avg = if (last5.isEmpty()) 0f else last5.map { it.score }.average().toFloat()
        val bestScore = exams.maxOfOrNull { it.score } ?: 0
        val passedExams = exams.count { it.passed }
        var consecutive = 0
        for (e in exams) {
            if (e.passed) consecutive++ else break
        }

        val circuitPasses = circuits.count { it.passed }

        // Weighted readiness index (0..100):
        // - 35% coverage & mastery of the 200 official questions
        // - 45% recent 40-question exam performance (target >= 36/40)
        // - 10% consecutive exam pass streak (target >= 3 in a row)
        // - 10% Patallani circuit passed at least once
        val masteryPart = ((seen * 0.4f + mastered * 0.6f) / totalQuestions.coerceAtLeast(1))
            .coerceIn(0f, 1f) * 35f
        val examPart = if (last5.isEmpty()) 0f else ((last5Avg / 37f).coerceIn(0f, 1f) * 45f)
        val streakPart = (consecutive.coerceAtMost(3) / 3f) * 10f
        val circuitPart = if (circuitPasses >= 1) 10f else if (circuits.isNotEmpty()) 4f else 0f

        val pct = (masteryPart + examPart + streakPart + circuitPart).roundToInt().coerceIn(0, 100)

        val (title, advice) = when {
            pct >= 88 && consecutive >= 3 && seen >= 170 ->
                "¡Listo para aprobar en DRTC Puno!" to "Dominas el balotario y llevas $consecutive simulacros aprobados seguidos. Repasa tus favoritas el día previo."
            pct >= 70 ->
                "Muy buen nivel — afinando detalles" to "Estás cerca de la meta segura (37/40). Refuerza las preguntas falladas y practica el estacionamiento en Patallani."
            pct >= 40 ->
                "En entrenamiento activo" to "Ya cubriste $seen de $totalQuestions preguntas. Prioriza Señales Verticales (66 preguntas) y haz simulacros completos."
            else ->
                "Iniciando preparación A-I" to "Empieza estudiando por temas o rinde un simulacro diagnóstico de 40 preguntas para detectar tus puntos débiles."
        }

        return ReadinessSummary(
            totalQuestions = totalQuestions,
            seenCount = seen,
            masteredCount = mastered,
            failedCount = failed,
            learningCount = learning,
            totalExams = exams.size,
            passedExams = passedExams,
            bestScore = bestScore,
            last5AvgScore = last5Avg,
            consecutivePasses = consecutive,
            circuitAttempts = circuits.size,
            circuitPasses = circuitPasses,
            readinessPercent = pct,
            verdictTitle = title,
            verdictAdvice = advice
        )
    }
}

data class SavedExamSnapshot(
    val mode: String,
    val questions: List<ShuffledQuestion>,
    val currentIndex: Int,
    val answers: Map<Int, Int>,
    val confirmedIndices: Set<Int>,
    val flaggedIndices: Set<Int>,
    val remainingSec: Int,
    val startedAtMillis: Long,
    val savedAtMillis: Long
)

object ExamSessionCodec {
    fun encode(snapshot: SavedExamSnapshot): SavedExamSessionEntity {
        val qArr = JSONArray()
        for (sq in snapshot.questions) {
            val obj = JSONObject()
            obj.put("q", sq.question.id)
            val orderArr = JSONArray()
            for (o in sq.optionOrder) orderArr.put(o)
            obj.put("o", orderArr)
            qArr.put(obj)
        }

        val ansObj = JSONObject()
        for ((k, v) in snapshot.answers) {
            ansObj.put(k.toString(), v)
        }

        val confArr = JSONArray()
        for (idx in snapshot.confirmedIndices.sorted()) confArr.put(idx)

        val flagArr = JSONArray()
        for (idx in snapshot.flaggedIndices.sorted()) flagArr.put(idx)

        var correctSoFar = 0
        for (idx in snapshot.confirmedIndices) {
            val sq = snapshot.questions.getOrNull(idx) ?: continue
            val sel = snapshot.answers[idx] ?: -1
            if (sel == sq.displayedCorrectIndex) correctSoFar++
        }

        return SavedExamSessionEntity(
            id = 1,
            mode = snapshot.mode,
            currentIndex = snapshot.currentIndex.coerceIn(0, (snapshot.questions.size - 1).coerceAtLeast(0)),
            remainingSec = snapshot.remainingSec.coerceAtLeast(1),
            startedAtMillis = snapshot.startedAtMillis,
            savedAtMillis = snapshot.savedAtMillis,
            answeredCount = snapshot.answers.size,
            confirmedCount = snapshot.confirmedIndices.size,
            correctSoFar = correctSoFar,
            questionsJson = qArr.toString(),
            answersJson = ansObj.toString(),
            confirmedJson = confArr.toString(),
            flaggedJson = flagArr.toString()
        )
    }

    fun decode(entity: SavedExamSessionEntity, questionById: Map<Int, Question>): SavedExamSnapshot? {
        return runCatching {
            val qArr = JSONArray(entity.questionsJson)
            val questions = ArrayList<ShuffledQuestion>(qArr.length())
            for (i in 0 until qArr.length()) {
                val obj = qArr.getJSONObject(i)
                val qId = obj.getInt("q")
                val q = questionById[qId] ?: return null
                val oArr = obj.getJSONArray("o")
                val order = List(oArr.length()) { idx -> oArr.getInt(idx) }
                questions.add(ShuffledQuestion(question = q, optionOrder = order))
            }
            if (questions.isEmpty()) return null

            val ansObj = JSONObject(entity.answersJson)
            val answers = mutableMapOf<Int, Int>()
            val keys = ansObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                answers[k.toInt()] = ansObj.getInt(k)
            }

            val confArr = JSONArray(entity.confirmedJson)
            val confirmed = mutableSetOf<Int>()
            for (i in 0 until confArr.length()) confirmed.add(confArr.getInt(i))

            val flagArr = JSONArray(entity.flaggedJson)
            val flagged = mutableSetOf<Int>()
            for (i in 0 until flagArr.length()) flagged.add(flagArr.getInt(i))

            SavedExamSnapshot(
                mode = entity.mode,
                questions = questions,
                currentIndex = entity.currentIndex.coerceIn(0, questions.lastIndex),
                answers = answers,
                confirmedIndices = confirmed,
                flaggedIndices = flagged,
                remainingSec = entity.remainingSec.coerceAtLeast(1),
                startedAtMillis = entity.startedAtMillis,
                savedAtMillis = entity.savedAtMillis
            )
        }.getOrNull()
    }
}

class BreveteRepository(
    context: Context,
    private val dao: BreveteDao
) {
    val allQuestions: List<Question> by lazy {
        val text = context.assets.open("balotario_a1.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        BalotarioParser.parse(text)
    }

    private val questionById: Map<Int, Question> by lazy {
        allQuestions.associateBy { it.id }
    }

    val signalFlashcards: List<Question> by lazy {
        allQuestions.filter { it.signalCode.isNotBlank() || it.image.isNotBlank() }
    }

    val progressFlow: Flow<Map<Int, QuestionProgressEntity>> =
        combine(dao.observeAllProgress()) { arr ->
            arr[0].associateBy { it.questionId }
        }

    val examsFlow: Flow<List<ExamAttemptEntity>> = dao.observeExamAttempts()

    val savedExamFlow: Flow<SavedExamSessionEntity?> = dao.observeSavedExamSession()

    val circuitsFlow: Flow<List<CircuitAttemptEntity>> = dao.observeCircuitAttempts()

    val checklistFlow: Flow<List<DrtcChecklistStep>> =
        combine(dao.observeChecklist()) { arr ->
            val map = arr[0].associateBy({ it.stepId }, { it.completed })
            DEFAULT_PUNO_STEPS.map { step ->
                step.copy(completed = map[step.id] ?: false)
            }
        }

    fun getQuestion(id: Int): Question? = questionById[id]

    fun computeTopicStats(progressMap: Map<Int, QuestionProgressEntity>): List<TopicStat> {
        return Topic.entries.map { topic ->
            val qs = allQuestions.filter { it.topic == topic }
            var seen = 0
            var mastered = 0
            var failed = 0
            var totalCorrect = 0
            var totalAttempts = 0
            for (q in qs) {
                val p = progressMap[q.id]
                if (p != null && p.timesSeen > 0) {
                    seen++
                    totalCorrect += p.timesCorrect
                    totalAttempts += (p.timesCorrect + p.timesWrong)
                    when (p.masteryState) {
                        MasteryState.MASTERED -> mastered++
                        MasteryState.FAILED -> failed++
                        else -> Unit
                    }
                }
            }
            val acc = if (totalAttempts == 0) 0 else ((totalCorrect * 100f) / totalAttempts).roundToInt()
            TopicStat(
                topic = topic,
                totalQuestions = qs.size,
                seenQuestions = seen,
                masteredQuestions = mastered,
                failedQuestions = failed,
                accuracyPercent = acc
            )
        }
    }

    fun buildStudyDeck(
        filter: StudyFilter,
        topic: Topic?,
        progressMap: Map<Int, QuestionProgressEntity>
    ): List<ShuffledQuestion> {
        val list = when (filter) {
            StudyFilter.ALL_200 -> allQuestions
            StudyFilter.BY_TOPIC -> allQuestions.filter { it.topic == (topic ?: Topic.SENALES) }
            StudyFilter.FAILED_ONLY -> allQuestions.filter { q ->
                val p = progressMap[q.id]
                p != null && (p.masteryState == MasteryState.FAILED || (p.timesWrong > 0 && p.streak < 2))
            }
            StudyFilter.FAVORITES -> allQuestions.filter { q -> progressMap[q.id]?.isFavorite == true }
            StudyFilter.TRAPS_ONLY -> allQuestions.filter { it.isTrap }
            StudyFilter.QUICK_15 -> allQuestions.shuffled().take(15)
        }
        return list.map { ExamEngine.shuffleQuestion(it) }
    }

    suspend fun recordSingleAnswer(questionId: Int, isCorrect: Boolean) {
        val current = dao.getProgress(questionId) ?: QuestionProgressEntity(questionId = questionId)
        val updated = current.copy(
            timesSeen = current.timesSeen + 1,
            timesCorrect = current.timesCorrect + if (isCorrect) 1 else 0,
            timesWrong = current.timesWrong + if (isCorrect) 0 else 1,
            streak = if (isCorrect) current.streak + 1 else 0,
            lastSeenAt = System.currentTimeMillis()
        )
        dao.upsertProgress(updated)
    }

    suspend fun toggleFavorite(questionId: Int) {
        val current = dao.getProgress(questionId) ?: QuestionProgressEntity(questionId = questionId)
        dao.upsertProgress(current.copy(isFavorite = !current.isFavorite))
    }

    suspend fun saveCompletedExam(
        startedAt: Long,
        durationSec: Int,
        mode: String,
        questions: List<ShuffledQuestion>,
        selectedDisplayedIndices: Map<Int, Int>
    ): Long {
        var score = 0
        val topicTotals = mutableMapOf<Topic, Pair<Int, Int>>() // correct to total
        val answerEntities = ArrayList<ExamAnswerEntity>(questions.size)

        for ((idx, sq) in questions.withIndex()) {
            val dispSel = selectedDisplayedIndices[idx] ?: -1
            val origSel = if (dispSel in 0..3) sq.optionOrder[dispSel] else -1
            val correct = origSel == sq.question.correctIndex
            if (correct) score++

            val prev = topicTotals[sq.question.topic] ?: (0 to 0)
            topicTotals[sq.question.topic] = (prev.first + if (correct) 1 else 0) to (prev.second + 1)

            if (dispSel in 0..3) {
                recordSingleAnswer(sq.question.id, correct)
            }
            answerEntities.add(
                ExamAnswerEntity(
                    attemptId = 0L,
                    questionId = sq.question.id,
                    selectedOriginalIndex = origSel,
                    isCorrect = correct
                )
            )
        }

        val breakdownObj = JSONObject()
        for ((t, pair) in topicTotals) {
            breakdownObj.put(t.code, "${pair.first}/${pair.second}")
        }

        val attemptId = dao.insertExamAttempt(
            ExamAttemptEntity(
                startedAt = startedAt,
                finishedAt = System.currentTimeMillis(),
                score = score,
                totalQuestions = questions.size,
                passed = score >= ExamEngine.MIN_PASSING_SCORE,
                durationSec = durationSec,
                mode = mode,
                topicBreakdownJson = breakdownObj.toString()
            )
        )
        dao.insertExamAnswers(answerEntities.map { it.copy(attemptId = attemptId) })
        dao.clearSavedExamSession()
        return attemptId
    }

    suspend fun saveInProgressExam(snapshot: SavedExamSnapshot) {
        dao.upsertSavedExamSession(ExamSessionCodec.encode(snapshot))
    }

    suspend fun loadSavedExamSnapshot(): SavedExamSnapshot? {
        val entity = dao.getSavedExamSession() ?: return null
        return ExamSessionCodec.decode(entity, questionById)
    }

    suspend fun clearSavedExam() {
        dao.clearSavedExamSession()
    }

    suspend fun loadExamAnswers(attemptId: Long): List<ExamAnswerEntity> =
        dao.getAnswersForAttempt(attemptId)

    suspend fun saveCircuitAttempt(
        transmission: String,
        faultPoints: Int,
        passed: Boolean,
        durationSec: Int,
        stationsCompleted: Int,
        faultsSummary: String
    ): Long {
        return dao.insertCircuitAttempt(
            CircuitAttemptEntity(
                finishedAt = System.currentTimeMillis(),
                transmission = transmission,
                faultPoints = faultPoints,
                passed = passed,
                durationSec = durationSec,
                stationsCompleted = stationsCompleted,
                faultsSummary = faultsSummary
            )
        )
    }

    suspend fun setChecklistCompleted(stepId: Int, completed: Boolean) {
        dao.upsertChecklist(ChecklistStateEntity(stepId = stepId, completed = completed))
    }

    suspend fun resetAllStats() {
        dao.clearSavedExamSession()
        dao.clearExamAnswers()
        dao.clearExams()
        dao.clearProgress()
        dao.clearCircuitAttempts()
    }
}
