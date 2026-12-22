package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "subject_textbooks")
data class SubjectTextbookEntity(
    @PrimaryKey val subjectId: String,
    val subjectNameEn: String,
    val subjectNameMr: String,
    val customBookName: String,
    val pdfUri: String?,
    val pdfFileName: String?,
    val chaptersJson: String,
    val completedChaptersJson: String,
    val totalChapters: Int,
    val completedCount: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "student_memory")
data class StudentMemoryEntity(
    @PrimaryKey val studentId: String,
    val displayNameMr: String,
    val totalStars: Int,
    val badgesJson: String,
    val completedTopicsJson: String,
    val pendingTopicsJson: String,
    val strengthsJson: String,
    val weakAreasJson: String,
    val todayMinutesStudied: Int,
    val lastStudyDate: String,
    val lastLearnedTopic: String,
    val lastLearnedWordEn: String,
    val lastLearnedWordMr: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_lessons")
data class DailyLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: String,
    val dateKey: String,
    val subject: String,
    val title: String,
    val speechSummaryMr: String,
    val tvKeyword: String,
    val starsEarned: Int,
    val isCompleted: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "weekly_tests")
data class WeeklyTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: String,
    val weekLabel: String,
    val subject: String,
    val score: Int,
    val totalQuestions: Int,
    val weakTopicNote: String,
    val takenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "timetable")
data class TimetableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: String,
    val dayOfWeek: Int,
    val dayLabelMr: String,
    val dayLabelEn: String,
    val slot1Title: String,
    val slot1Minutes: Int,
    val slot2Title: String,
    val slot2Minutes: Int,
    val isSpecialDay: Boolean = false
)

@Entity(tableName = "media_cache")
data class MediaCacheEntity(
    @PrimaryKey val keyword: String,
    val titleEn: String,
    val titleMr: String,
    val visualType: String,
    val localFilePath: String?,
    val descriptionMr: String,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "uploaded_books")
data class UploadedBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subjectTag: String,
    val filePath: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val lastViewedPage: Int = 0,
    val preferredLanguageCode: String = "mr-IN",
    val chaptersJson: String = "[]",
    val completedChaptersJson: String = "[]",
    val totalChapters: Int = 0,
    val completedCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "student_profiles")
data class StudentProfileEntity(
    @PrimaryKey val id: String,
    val displayNameMr: String,
    val displayNameEn: String,
    val gradeMr: String,
    val age: Int,
    val dailyTargetMinutes: Int,
    val avatarEmoji: String = "🧒",
    val isYoungKidMode: Boolean = false,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "test_attempts")
data class TestAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: String,
    val dateKey: String,
    val timeLabel: String,
    val subject: String,
    val topic: String,
    val totalQuestions: Int,
    val score: Int,
    val percentage: Int,
    val languageCode: String,
    val weakPointsJson: String,
    val breakdownJson: String,
    val takenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "studied_points")
data class StudiedPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: String,
    val dateKey: String,
    val subject: String,
    val topicTitle: String,
    val pointHeading: String,
    val pointSummary: String,
    val notebookTask: String,
    val languageCode: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Database(
    entities = [
        StudentProfileEntity::class,
        SubjectTextbookEntity::class,
        UploadedBookEntity::class,
        StudentMemoryEntity::class,
        DailyLessonEntity::class,
        WeeklyTestEntity::class,
        TimetableEntity::class,
        MediaCacheEntity::class,
        TestAttemptEntity::class,
        StudiedPointEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GuruTaiDatabase : RoomDatabase() {
    abstract fun guruTaiDao(): GuruTaiDao

    companion object {
        @Volatile
        private var INSTANCE: GuruTaiDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `uploaded_books` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subjectTag` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `originalFileName` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `pageCount` INTEGER NOT NULL,
                        `lastViewedPage` INTEGER NOT NULL,
                        `preferredLanguageCode` TEXT NOT NULL,
                        `chaptersJson` TEXT NOT NULL,
                        `completedChaptersJson` TEXT NOT NULL,
                        `totalChapters` INTEGER NOT NULL,
                        `completedCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_profiles` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `displayNameMr` TEXT NOT NULL,
                        `displayNameEn` TEXT NOT NULL,
                        `gradeMr` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `dailyTargetMinutes` INTEGER NOT NULL,
                        `avatarEmoji` TEXT NOT NULL,
                        `isYoungKidMode` INTEGER NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `test_attempts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `timeLabel` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `totalQuestions` INTEGER NOT NULL,
                        `score` INTEGER NOT NULL,
                        `percentage` INTEGER NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `weakPointsJson` TEXT NOT NULL,
                        `breakdownJson` TEXT NOT NULL,
                        `takenAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `studied_points` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `topicTitle` TEXT NOT NULL,
                        `pointHeading` TEXT NOT NULL,
                        `pointSummary` TEXT NOT NULL,
                        `notebookTask` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): GuruTaiDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val legacyDb = appContext.getDatabasePath("gurutai_classroom.db")
                val newDb = appContext.getDatabasePath("my_ai_teacher.db")
                if (legacyDb.exists() && !newDb.exists()) {
                    try {
                        newDb.parentFile?.mkdirs()
                        legacyDb.copyTo(newDb, overwrite = false)
                        val legacyWal = java.io.File("${legacyDb.path}-wal")
                        val legacyShm = java.io.File("${legacyDb.path}-shm")
                        if (legacyWal.exists()) legacyWal.copyTo(java.io.File("${newDb.path}-wal"), overwrite = false)
                        if (legacyShm.exists()) legacyShm.copyTo(java.io.File("${newDb.path}-shm"), overwrite = false)
                    } catch (_: Exception) {
                    }
                }
                INSTANCE ?: Room.databaseBuilder(
                    appContext,
                    GuruTaiDatabase::class.java,
                    "my_ai_teacher.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
