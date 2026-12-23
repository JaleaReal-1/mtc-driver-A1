package pe.puno.brevete

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.puno.brevete.circuit.Gear
import pe.puno.brevete.circuit.PATALLANI_CONES
import pe.puno.brevete.circuit.PatallaniSimEngine
import pe.puno.brevete.circuit.SimVehicleState
import pe.puno.brevete.data.BalotarioParser
import pe.puno.brevete.data.ExamEngine
import pe.puno.brevete.data.db.ExamAttemptEntity
import pe.puno.brevete.data.db.QuestionProgressEntity
import java.io.File
import kotlin.random.Random

class BreveteEngineTest {

    private fun loadAssetsQuestions() = run {
        val candidates = listOf(
            File("src/main/assets/balotario_a1.json"),
            File("app/src/main/assets/balotario_a1.json")
        )
        val file = candidates.first { it.exists() }
        BalotarioParser.parse(file.readText(Charsets.UTF_8))
    }

    @Test
    fun balotarioContainsAll200OfficialQuestionsAndImages() {
        val questions = loadAssetsQuestions()
        assertEquals(200, questions.size)
        assertEquals((1..200).toList(), questions.map { it.id })

        val signalsDir = listOf(
            File("src/main/assets/signals"),
            File("app/src/main/assets/signals")
        ).first { it.exists() }

        var imageCount = 0
        for (q in questions) {
            assertTrue("Empty statement on Q${q.id}", q.statement.isNotBlank())
            assertEquals("Expected 4 options on Q${q.id}", 4, q.options.size)
            assertTrue("Invalid correctIndex on Q${q.id}", q.correctIndex in 0..3)
            assertTrue("Missing explanation on Q${q.id}", q.explanation.length > 20)
            if (q.image.isNotBlank()) {
                imageCount++
                assertTrue("Signal image ${q.image} missing", File(signalsDir, q.image).exists())
            }
        }
        assertEquals(67, imageCount)
    }

    @Test
    fun examGeneratorPicks40UniqueQuestionsAndPreservesCorrectAnswerWhenShuffled() {
        val questions = loadAssetsQuestions()
        val exam = ExamEngine.generateExam(
            allQuestions = questions,
            progressMap = emptyMap(),
            smartCoverage = false,
            random = Random(42)
        )
        assertEquals(40, exam.size)
        assertEquals(40, exam.map { it.question.id }.toSet().size)

        for (sq in exam) {
            val expectedText = sq.question.options[sq.question.correctIndex]
            val displayedCorrectText = sq.displayedOptions[sq.displayedCorrectIndex]
            assertEquals("Shuffled answer mismatch on Q${sq.question.id}", expectedText, displayedCorrectText)
        }
    }

    @Test
    fun readinessCalculationHonors35PassingThreshold() {
        val progress = (1..180).associateWith { id ->
            QuestionProgressEntity(
                questionId = id,
                timesSeen = 2,
                timesCorrect = 2,
                timesWrong = 0,
                streak = 2
            )
        }
        val exams = listOf(
            ExamAttemptEntity(1, 0, 100, score = 38, passed = true, durationSec = 1500, mode = "OFICIAL", topicBreakdownJson = "{}"),
            ExamAttemptEntity(2, 0, 90, score = 37, passed = true, durationSec = 1600, mode = "OFICIAL", topicBreakdownJson = "{}"),
            ExamAttemptEntity(3, 0, 80, score = 36, passed = true, durationSec = 1700, mode = "OFICIAL", topicBreakdownJson = "{}")
        )
        val summary = ExamEngine.computeReadiness(200, progress, exams, emptyList())
        assertEquals(180, summary.masteredCount)
        assertEquals(3, summary.consecutivePasses)
        assertTrue("Expected high readiness, got ${summary.readinessPercent}", summary.readinessPercent >= 85)
    }

    @Test
    fun patallaniEnginePenalizesNoSeatbeltBlinkerAndConeCollision() {
        var st = SimVehicleState(seatbeltOn = false, gear = Gear.DRIVE_1)
        st = PatallaniSimEngine.step(st, dt = 0.2f, throttle = true, brake = false, steer = 0f)
        assertEquals("Driving without seatbelt must add 30 grave fault points", 30, st.totalFaultPoints)
        assertTrue(st.passed)

        // Move onto first cone without turn signal -> leaves station 0 without blinker (-15) + hits cone (-60) = 105
        val cone = PATALLANI_CONES.first()
        st = st.copy(x = cone.x, y = cone.y)
        st = PatallaniSimEngine.step(st, dt = 0.05f, throttle = false, brake = true, steer = 0f)
        assertEquals(105, st.totalFaultPoints)
        assertFalse("60+ fault points must fail the Patallani circuit", st.passed)
    }

    @Test
    fun savedExamCodecPreservesQuestionsAnswersConfirmedAndTimer() {
        val questions = loadAssetsQuestions()
        val byId = questions.associateBy { it.id }
        val exam = ExamEngine.generateExam(questions, emptyMap(), smartCoverage = false, random = Random(7))

        val q0Correct = exam[0].displayedCorrectIndex
        val q1Wrong = (exam[1].displayedCorrectIndex + 1) % 4
        val snapshot = pe.puno.brevete.data.SavedExamSnapshot(
            mode = "OFICIAL",
            questions = exam,
            currentIndex = 5,
            answers = mapOf(0 to q0Correct, 1 to q1Wrong, 2 to 0),
            confirmedIndices = setOf(0, 1),
            flaggedIndices = setOf(3, 5),
            remainingSec = 1425,
            startedAtMillis = 1000L,
            savedAtMillis = 2000L
        )

        val encoded = pe.puno.brevete.data.ExamSessionCodec.encode(snapshot)
        assertEquals(3, encoded.answeredCount)
        assertEquals(2, encoded.confirmedCount)
        assertEquals(1, encoded.correctSoFar)
        assertEquals(1425, encoded.remainingSec)

        val decoded = pe.puno.brevete.data.ExamSessionCodec.decode(encoded, byId)!!
        assertEquals("OFICIAL", decoded.mode)
        assertEquals(40, decoded.questions.size)
        assertEquals(exam.map { it.question.id }, decoded.questions.map { it.question.id })
        assertEquals(exam[0].optionOrder, decoded.questions[0].optionOrder)
        assertEquals(5, decoded.currentIndex)
        assertEquals(snapshot.answers, decoded.answers)
        assertEquals(setOf(0, 1), decoded.confirmedIndices)
        assertEquals(setOf(3, 5), decoded.flaggedIndices)
        assertEquals(1425, decoded.remainingSec)
    }
}
