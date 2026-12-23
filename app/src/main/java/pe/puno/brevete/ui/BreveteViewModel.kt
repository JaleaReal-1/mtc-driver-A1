package pe.puno.brevete.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.puno.brevete.data.BreveteRepository
import pe.puno.brevete.data.ExamEngine
import pe.puno.brevete.data.SavedExamSnapshot
import pe.puno.brevete.data.db.CircuitAttemptEntity
import pe.puno.brevete.data.db.ExamAttemptEntity
import pe.puno.brevete.data.db.QuestionProgressEntity
import pe.puno.brevete.data.db.SavedExamSessionEntity
import pe.puno.brevete.data.model.DEFAULT_PUNO_STEPS
import pe.puno.brevete.data.model.DrtcChecklistStep
import pe.puno.brevete.data.model.Question
import pe.puno.brevete.data.model.ReadinessSummary
import pe.puno.brevete.data.model.ShuffledQuestion
import pe.puno.brevete.data.model.StudyFilter
import pe.puno.brevete.data.model.Topic
import pe.puno.brevete.data.model.TopicStat

data class DashboardUiState(
    val readiness: ReadinessSummary = ReadinessSummary(),
    val topicStats: List<TopicStat> = emptyList(),
    val exams: List<ExamAttemptEntity> = emptyList(),
    val circuits: List<CircuitAttemptEntity> = emptyList(),
    val checklist: List<DrtcChecklistStep> = DEFAULT_PUNO_STEPS,
    val progressMap: Map<Int, QuestionProgressEntity> = emptyMap(),
    val favoriteCount: Int = 0,
    val trapCount: Int = 0
)

enum class ExamPhase {
    LOBBY,
    IN_PROGRESS,
    RESULTS
}

data class ActiveExamState(
    val phase: ExamPhase = ExamPhase.LOBBY,
    val mode: String = "OFICIAL",
    val questions: List<ShuffledQuestion> = emptyList(),
    val currentIndex: Int = 0,
    /** questionIndex (0..39) -> displayedOptionIndex (0..3) */
    val answers: Map<Int, Int> = emptyMap(),
    /** Questions whose answer has been submitted/locked to show green/red feedback */
    val confirmedIndices: Set<Int> = emptySet(),
    val flaggedIndices: Set<Int> = emptySet(),
    val soundEnabled: Boolean = true,
    val remainingSec: Int = ExamEngine.EXAM_DURATION_SEC,
    val startedAtMillis: Long = 0L,
    val usedSec: Int = 0,
    val score: Int = 0,
    val passed: Boolean = false
)

enum class StudyPhase {
    HUB,
    PRACTICE,
    FLASHCARDS
}

data class ActiveStudyState(
    val phase: StudyPhase = StudyPhase.HUB,
    val title: String = "",
    val deck: List<ShuffledQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedDisplayedOption: Int? = null,
    val sessionCorrect: Int = 0,
    val sessionAnswered: Int = 0,
    val flashcards: List<Question> = emptyList(),
    val flashcardIndex: Int = 0,
    val flashcardFlipped: Boolean = false
)

class BreveteViewModel(
    val repository: BreveteRepository
) : ViewModel() {

    private val trapTotal = repository.allQuestions.count { it.isTrap }

    val dashboardState: StateFlow<DashboardUiState> = combine(
        repository.progressFlow,
        repository.examsFlow,
        repository.circuitsFlow,
        repository.checklistFlow
    ) { progressMap, exams, circuits, checklist ->
        val readiness = ExamEngine.computeReadiness(
            totalQuestions = repository.allQuestions.size,
            progressMap = progressMap,
            exams = exams,
            circuits = circuits
        )
        val topics = repository.computeTopicStats(progressMap)
        val favs = progressMap.values.count { it.isFavorite }
        DashboardUiState(
            readiness = readiness,
            topicStats = topics,
            exams = exams,
            circuits = circuits,
            checklist = checklist,
            progressMap = progressMap,
            favoriteCount = favs,
            trapCount = trapTotal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(
            topicStats = repository.computeTopicStats(emptyMap()),
            trapCount = trapTotal
        )
    )

    val savedExamSession: StateFlow<SavedExamSessionEntity?> = repository.savedExamFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _examState = MutableStateFlow(ActiveExamState())
    val examState: StateFlow<ActiveExamState> = _examState.asStateFlow()

    private val _studyState = MutableStateFlow(ActiveStudyState())
    val studyState: StateFlow<ActiveStudyState> = _studyState.asStateFlow()

    private var timerJob: Job? = null

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_examState.value.phase == ExamPhase.IN_PROGRESS && _examState.value.remainingSec > 0) {
                delay(1000L)
                _examState.update { st ->
                    if (st.phase != ExamPhase.IN_PROGRESS) st
                    else st.copy(remainingSec = (st.remainingSec - 1).coerceAtLeast(0))
                }
                if (_examState.value.remainingSec == 0 && _examState.value.phase == ExamPhase.IN_PROGRESS) {
                    finishExam()
                }
            }
        }
    }

    private fun buildSnapshot(st: ActiveExamState): SavedExamSnapshot = SavedExamSnapshot(
        mode = st.mode,
        questions = st.questions,
        currentIndex = st.currentIndex,
        answers = st.answers,
        confirmedIndices = st.confirmedIndices,
        flaggedIndices = st.flaggedIndices,
        remainingSec = st.remainingSec,
        startedAtMillis = st.startedAtMillis,
        savedAtMillis = System.currentTimeMillis()
    )

    fun startExam(smartCoverage: Boolean) {
        timerJob?.cancel()
        val keepSound = _examState.value.soundEnabled
        val mode = if (smartCoverage) "INTELIGENTE" else "OFICIAL"
        val qs = ExamEngine.generateExam(
            allQuestions = repository.allQuestions,
            progressMap = dashboardState.value.progressMap,
            smartCoverage = smartCoverage
        )
        _examState.value = ActiveExamState(
            phase = ExamPhase.IN_PROGRESS,
            mode = mode,
            questions = qs,
            currentIndex = 0,
            answers = emptyMap(),
            confirmedIndices = emptySet(),
            flaggedIndices = emptySet(),
            soundEnabled = keepSound,
            remainingSec = ExamEngine.EXAM_DURATION_SEC,
            startedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveInProgressExam(buildSnapshot(_examState.value))
        }
        startTimerLoop()
    }

    fun resumeSavedExam() {
        viewModelScope.launch {
            val snap = repository.loadSavedExamSnapshot() ?: return@launch
            val keepSound = _examState.value.soundEnabled
            _examState.value = ActiveExamState(
                phase = ExamPhase.IN_PROGRESS,
                mode = snap.mode,
                questions = snap.questions,
                currentIndex = snap.currentIndex,
                answers = snap.answers,
                confirmedIndices = snap.confirmedIndices,
                flaggedIndices = snap.flaggedIndices,
                soundEnabled = keepSound,
                remainingSec = snap.remainingSec,
                startedAtMillis = snap.startedAtMillis
            )
            startTimerLoop()
        }
    }

    fun saveAndPauseExam() {
        val snap = _examState.value
        timerJob?.cancel()
        if (snap.phase == ExamPhase.IN_PROGRESS && snap.questions.isNotEmpty()) {
            val toSave = buildSnapshot(snap)
            viewModelScope.launch {
                repository.saveInProgressExam(toSave)
            }
        }
        _examState.value = ActiveExamState(
            phase = ExamPhase.LOBBY,
            soundEnabled = snap.soundEnabled
        )
    }

    fun autoSaveExamIfRunning() {
        val snap = _examState.value
        if (snap.phase == ExamPhase.IN_PROGRESS && snap.questions.isNotEmpty()) {
            val toSave = buildSnapshot(snap)
            viewModelScope.launch {
                repository.saveInProgressExam(toSave)
            }
        }
    }

    fun discardSavedExam() {
        viewModelScope.launch {
            repository.clearSavedExam()
        }
    }

    fun selectExamOption(displayedOption: Int) {
        _examState.update { st ->
            if (st.phase != ExamPhase.IN_PROGRESS || st.currentIndex in st.confirmedIndices) st
            else st.copy(answers = st.answers + (st.currentIndex to displayedOption))
        }
    }

    /**
     * Confirms/submits the currently selected answer, locking it and auto-saving the exam.
     * Returns true if correct, false if incorrect, or null if no option selected / already confirmed.
     */
    fun confirmCurrentExamAnswer(): Boolean? {
        val st = _examState.value
        if (st.phase != ExamPhase.IN_PROGRESS) return null
        val idx = st.currentIndex
        if (idx in st.confirmedIndices) return null
        val selected = st.answers[idx] ?: return null
        val sq = st.questions.getOrNull(idx) ?: return null
        val isCorrect = selected == sq.displayedCorrectIndex

        val updated = st.copy(confirmedIndices = st.confirmedIndices + idx)
        _examState.value = updated
        viewModelScope.launch {
            repository.saveInProgressExam(buildSnapshot(updated))
        }
        return isCorrect
    }

    fun toggleExamSound() {
        _examState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun jumpToExamQuestion(index: Int) {
        _examState.update { st ->
            if (index in st.questions.indices) st.copy(currentIndex = index) else st
        }
    }

    fun toggleExamFlag() {
        _examState.update { st ->
            val idx = st.currentIndex
            val next = if (idx in st.flaggedIndices) st.flaggedIndices - idx else st.flaggedIndices + idx
            st.copy(flaggedIndices = next)
        }
    }

    fun finishExam() {
        timerJob?.cancel()
        val snap = _examState.value
        if (snap.phase != ExamPhase.IN_PROGRESS) return
        val used = (ExamEngine.EXAM_DURATION_SEC - snap.remainingSec).coerceAtLeast(1)
        var score = 0
        snap.questions.forEachIndexed { idx, sq ->
            val sel = snap.answers[idx] ?: -1
            if (sel == sq.displayedCorrectIndex) score++
        }
        val passed = score >= ExamEngine.MIN_PASSING_SCORE
        _examState.value = snap.copy(
            phase = ExamPhase.RESULTS,
            usedSec = used,
            score = score,
            passed = passed
        )
        viewModelScope.launch {
            repository.saveCompletedExam(
                startedAt = snap.startedAtMillis,
                durationSec = used,
                mode = snap.mode,
                questions = snap.questions,
                selectedDisplayedIndices = snap.answers
            )
        }
    }

    fun closeExamToLobby(discardSaved: Boolean = false) {
        timerJob?.cancel()
        val keepSound = _examState.value.soundEnabled
        _examState.value = ActiveExamState(phase = ExamPhase.LOBBY, soundEnabled = keepSound)
        if (discardSaved) {
            viewModelScope.launch {
                repository.clearSavedExam()
            }
        }
    }

    // --- Study & Flashcards ---

    fun startStudySession(filter: StudyFilter, topic: Topic? = null) {
        val deck = repository.buildStudyDeck(
            filter = filter,
            topic = topic,
            progressMap = dashboardState.value.progressMap
        )
        if (deck.isEmpty()) return
        val title = when (filter) {
            StudyFilter.ALL_200 -> "Balotario Completo (200)"
            StudyFilter.BY_TOPIC -> topic?.label ?: "Práctica por Tema"
            StudyFilter.FAILED_ONLY -> "Repaso de mis Errores"
            StudyFilter.FAVORITES -> "Preguntas Favoritas"
            StudyFilter.TRAPS_ONLY -> "Preguntas Trampa MTC"
            StudyFilter.QUICK_15 -> "Práctica Rápida (15)"
        }
        _studyState.value = ActiveStudyState(
            phase = StudyPhase.PRACTICE,
            title = title,
            deck = deck,
            currentIndex = 0,
            selectedDisplayedOption = null
        )
    }

    fun answerStudyQuestion(displayedOption: Int) {
        val st = _studyState.value
        if (st.phase != StudyPhase.PRACTICE || st.selectedDisplayedOption != null) return
        val sq = st.deck.getOrNull(st.currentIndex) ?: return
        val isCorrect = displayedOption == sq.displayedCorrectIndex
        _studyState.update {
            it.copy(
                selectedDisplayedOption = displayedOption,
                sessionAnswered = it.sessionAnswered + 1,
                sessionCorrect = it.sessionCorrect + if (isCorrect) 1 else 0
            )
        }
        viewModelScope.launch {
            repository.recordSingleAnswer(sq.question.id, isCorrect)
        }
    }

    fun nextStudyQuestion() {
        _studyState.update { st ->
            if (st.currentIndex + 1 < st.deck.size) {
                st.copy(currentIndex = st.currentIndex + 1, selectedDisplayedOption = null)
            } else {
                ActiveStudyState(phase = StudyPhase.HUB)
            }
        }
    }

    fun prevStudyQuestion() {
        _studyState.update { st ->
            if (st.currentIndex > 0) {
                st.copy(currentIndex = st.currentIndex - 1, selectedDisplayedOption = null)
            } else st
        }
    }

    fun startSignalFlashcards() {
        val cards = repository.signalFlashcards.shuffled()
        _studyState.value = ActiveStudyState(
            phase = StudyPhase.FLASHCARDS,
            title = "Flashcards de Señales (${cards.size})",
            flashcards = cards,
            flashcardIndex = 0,
            flashcardFlipped = false
        )
    }

    fun flipFlashcard() {
        _studyState.update { it.copy(flashcardFlipped = !it.flashcardFlipped) }
    }

    fun moveFlashcard(delta: Int) {
        _studyState.update { st ->
            if (st.flashcards.isEmpty()) st
            else {
                val next = (st.flashcardIndex + delta).mod(st.flashcards.size)
                st.copy(flashcardIndex = next, flashcardFlipped = false)
            }
        }
    }

    fun exitStudyToHub() {
        _studyState.value = ActiveStudyState(phase = StudyPhase.HUB)
    }

    fun toggleFavorite(questionId: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(questionId)
        }
    }

    fun savePatallaniAttempt(
        transmission: String,
        faultPoints: Int,
        passed: Boolean,
        durationSec: Int,
        stationsCompleted: Int,
        faultsSummary: String
    ) {
        viewModelScope.launch {
            repository.saveCircuitAttempt(
                transmission = transmission,
                faultPoints = faultPoints,
                passed = passed,
                durationSec = durationSec,
                stationsCompleted = stationsCompleted,
                faultsSummary = faultsSummary
            )
        }
    }

    fun toggleChecklist(stepId: Int, completed: Boolean) {
        viewModelScope.launch {
            repository.setChecklistCompleted(stepId, completed)
        }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetAllStats()
        }
    }

    class Factory(private val repository: BreveteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BreveteViewModel(repository) as T
        }
    }
}
