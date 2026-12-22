package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GuruTaiDao {
    // Student Profiles (Dynamic children + class/grade)
    @Query("SELECT * FROM student_profiles ORDER BY createdAt ASC")
    fun observeProfiles(): Flow<List<StudentProfileEntity>>

    @Query("SELECT * FROM student_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String): StudentProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(entity: StudentProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfilesIfMissing(entities: List<StudentProfileEntity>)

    @androidx.room.Update
    suspend fun updateProfile(entity: StudentProfileEntity)

    @Query("DELETE FROM student_profiles WHERE id = :id")
    suspend fun deleteProfileById(id: String)

    // Textbooks
    @Query("SELECT * FROM subject_textbooks ORDER BY rowid ASC")
    fun observeTextbooks(): Flow<List<SubjectTextbookEntity>>

    @Query("SELECT * FROM subject_textbooks WHERE subjectId = :subjectId LIMIT 1")
    suspend fun getTextbook(subjectId: String): SubjectTextbookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTextbook(entity: SubjectTextbookEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTextbooksIfMissing(entities: List<SubjectTextbookEntity>)

    // Unlimited Uploaded Books (Any Subject PDFs & Images)
    @Query("SELECT * FROM uploaded_books ORDER BY updatedAt DESC")
    fun observeUploadedBooks(): Flow<List<UploadedBookEntity>>

    @Query("SELECT * FROM uploaded_books WHERE id = :bookId LIMIT 1")
    suspend fun getUploadedBook(bookId: Long): UploadedBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUploadedBook(entity: UploadedBookEntity): Long

    @androidx.room.Update
    suspend fun updateUploadedBook(entity: UploadedBookEntity)

    @Query("DELETE FROM uploaded_books WHERE id = :bookId")
    suspend fun deleteUploadedBook(bookId: Long)

    // Student Memory
    @Query("SELECT * FROM student_memory")
    fun observeAllMemories(): Flow<List<StudentMemoryEntity>>

    @Query("SELECT * FROM student_memory WHERE studentId = :studentId LIMIT 1")
    fun observeMemory(studentId: String): Flow<StudentMemoryEntity?>

    @Query("SELECT * FROM student_memory WHERE studentId = :studentId LIMIT 1")
    suspend fun getMemory(studentId: String): StudentMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(entity: StudentMemoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMemoriesIfMissing(entities: List<StudentMemoryEntity>)

    @Query("DELETE FROM student_memory WHERE studentId = :studentId")
    suspend fun deleteMemoryByStudentId(studentId: String)

    // Daily Lessons
    @Query("SELECT * FROM daily_lessons ORDER BY createdAt DESC")
    fun observeAllLessons(): Flow<List<DailyLessonEntity>>

    @Query("SELECT * FROM daily_lessons WHERE studentId = :studentId ORDER BY createdAt DESC LIMIT 30")
    fun observeLessons(studentId: String): Flow<List<DailyLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: DailyLessonEntity)

    @Query("DELETE FROM daily_lessons WHERE studentId = :studentId")
    suspend fun deleteLessonsByStudentId(studentId: String)

    // Weekly Tests
    @Query("SELECT * FROM weekly_tests ORDER BY takenAt DESC")
    fun observeAllWeeklyTests(): Flow<List<WeeklyTestEntity>>

    @Query("SELECT * FROM weekly_tests WHERE studentId = :studentId ORDER BY takenAt DESC LIMIT 20")
    fun observeWeeklyTests(studentId: String): Flow<List<WeeklyTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeklyTest(test: WeeklyTestEntity)

    @Query("DELETE FROM weekly_tests WHERE studentId = :studentId")
    suspend fun deleteWeeklyTestsByStudentId(studentId: String)

    // Timetable
    @Query("SELECT * FROM timetable WHERE studentId = :studentId ORDER BY dayOfWeek ASC")
    fun observeTimetable(studentId: String): Flow<List<TimetableEntity>>

    @Query("SELECT COUNT(*) FROM timetable")
    suspend fun timetableCount(): Int

    @Query("SELECT COUNT(*) FROM timetable WHERE studentId = :studentId")
    suspend fun timetableCountForStudent(studentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetableEntries(entries: List<TimetableEntity>)

    @Query("DELETE FROM timetable WHERE studentId = :studentId")
    suspend fun deleteTimetableByStudentId(studentId: String)

    // Media Cache
    @Query("SELECT * FROM media_cache WHERE keyword = :keyword LIMIT 1")
    suspend fun getCachedMedia(keyword: String): MediaCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaCache(cache: MediaCacheEntity)

    // Test Attempts (Permanent Daily Test History)
    @Query("SELECT * FROM test_attempts ORDER BY takenAt DESC")
    fun observeAllTestAttempts(): Flow<List<TestAttemptEntity>>

    @Query("SELECT * FROM test_attempts WHERE studentId = :studentId ORDER BY takenAt DESC")
    fun observeTestAttempts(studentId: String): Flow<List<TestAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestAttempt(attempt: TestAttemptEntity): Long

    @Query("DELETE FROM test_attempts WHERE studentId = :studentId")
    suspend fun deleteTestAttemptsByStudentId(studentId: String)

    // Studied Points (Step-by-Step Deep Teaching Memory)
    @Query("SELECT * FROM studied_points ORDER BY createdAt DESC")
    fun observeAllStudiedPoints(): Flow<List<StudiedPointEntity>>

    @Query("SELECT * FROM studied_points WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun observeStudiedPoints(studentId: String): Flow<List<StudiedPointEntity>>

    @Query("SELECT * FROM studied_points WHERE studentId = :studentId AND dateKey = :dateKey ORDER BY createdAt ASC")
    suspend fun getStudiedPointsForDate(studentId: String, dateKey: String): List<StudiedPointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudiedPoint(point: StudiedPointEntity): Long

    @Query("DELETE FROM studied_points WHERE studentId = :studentId")
    suspend fun deleteStudiedPointsByStudentId(studentId: String)
}
