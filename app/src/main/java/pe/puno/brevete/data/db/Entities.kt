package pe.puno.brevete.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import pe.puno.brevete.data.model.MasteryState

@Entity(tableName = "question_progress")
data class QuestionProgressEntity(
    @PrimaryKey val questionId: Int,
    val timesSeen: Int = 0,
    val timesCorrect: Int = 0,
    val timesWrong: Int = 0,
    /** Consecutive correct answers; >= 2 counts as MASTERED */
    val streak: Int = 0,
    val isFavorite: Boolean = false,
    val lastSeenAt: Long = 0L
) {
    val masteryState: MasteryState
        get() = when {
            timesSeen == 0 -> MasteryState.UNSEEN
            streak == 0 && timesWrong > 0 -> MasteryState.FAILED
            streak >= 2 -> MasteryState.MASTERED
            else -> MasteryState.LEARNING
        }
}

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startedAt: Long,
    val finishedAt: Long,
    val score: Int,
    val totalQuestions: Int = 40,
    val passed: Boolean,
    val durationSec: Int,
    /** "OFICIAL" (40 random) or "INTELIGENTE" (prioritizes unseen/weak) */
    val mode: String,
    /** JSON object {"SENALES":"10/12", ...} */
    val topicBreakdownJson: String
)

@Entity(tableName = "exam_answers")
data class ExamAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val attemptId: Long,
    val questionId: Int,
    /** -1 if left unanswered */
    val selectedOriginalIndex: Int,
    val isCorrect: Boolean
)

@Entity(tableName = "circuit_attempts")
data class CircuitAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val finishedAt: Long,
    /** "AUTOMATICO" or "MECANICO" */
    val transmission: String,
    val faultPoints: Int,
    val passed: Boolean,
    val durationSec: Int,
    val stationsCompleted: Int,
    val faultsSummary: String
)

@Entity(tableName = "checklist_state")
data class ChecklistStateEntity(
    @PrimaryKey val stepId: Int,
    val completed: Boolean
)
