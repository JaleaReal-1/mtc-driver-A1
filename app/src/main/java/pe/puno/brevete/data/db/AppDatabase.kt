package pe.puno.brevete.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        QuestionProgressEntity::class,
        ExamAttemptEntity::class,
        ExamAnswerEntity::class,
        CircuitAttemptEntity::class,
        ChecklistStateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun breveteDao(): BreveteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "brevete_puno_a1.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
