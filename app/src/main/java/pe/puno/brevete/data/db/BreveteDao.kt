package pe.puno.brevete.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BreveteDao {
    @Query("SELECT * FROM question_progress")
    fun observeAllProgress(): Flow<List<QuestionProgressEntity>>

    @Query("SELECT * FROM question_progress WHERE questionId = :questionId")
    suspend fun getProgress(questionId: Int): QuestionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: QuestionProgressEntity)

    @Query("SELECT * FROM exam_attempts ORDER BY finishedAt DESC")
    fun observeExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Insert
    suspend fun insertExamAttempt(attempt: ExamAttemptEntity): Long

    @Insert
    suspend fun insertExamAnswers(answers: List<ExamAnswerEntity>)

    @Query("SELECT * FROM exam_answers WHERE attemptId = :attemptId ORDER BY id ASC")
    suspend fun getAnswersForAttempt(attemptId: Long): List<ExamAnswerEntity>

    @Query("SELECT * FROM circuit_attempts ORDER BY finishedAt DESC")
    fun observeCircuitAttempts(): Flow<List<CircuitAttemptEntity>>

    @Insert
    suspend fun insertCircuitAttempt(attempt: CircuitAttemptEntity): Long

    @Query("SELECT * FROM checklist_state")
    fun observeChecklist(): Flow<List<ChecklistStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklist(item: ChecklistStateEntity)

    @Query("DELETE FROM question_progress")
    suspend fun clearProgress()

    @Query("DELETE FROM exam_attempts")
    suspend fun clearExams()

    @Query("DELETE FROM exam_answers")
    suspend fun clearExamAnswers()

    @Query("DELETE FROM circuit_attempts")
    suspend fun clearCircuitAttempts()
}
