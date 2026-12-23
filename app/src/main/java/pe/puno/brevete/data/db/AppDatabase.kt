package pe.puno.brevete.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        QuestionProgressEntity::class,
        ExamAttemptEntity::class,
        ExamAnswerEntity::class,
        CircuitAttemptEntity::class,
        ChecklistStateEntity::class,
        SavedExamSessionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun breveteDao(): BreveteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_exam_session` (
                        `id` INTEGER NOT NULL,
                        `mode` TEXT NOT NULL,
                        `currentIndex` INTEGER NOT NULL,
                        `remainingSec` INTEGER NOT NULL,
                        `startedAtMillis` INTEGER NOT NULL,
                        `savedAtMillis` INTEGER NOT NULL,
                        `answeredCount` INTEGER NOT NULL,
                        `confirmedCount` INTEGER NOT NULL,
                        `correctSoFar` INTEGER NOT NULL,
                        `questionsJson` TEXT NOT NULL,
                        `answersJson` TEXT NOT NULL,
                        `confirmedJson` TEXT NOT NULL,
                        `flaggedJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "brevete_puno_a1.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

