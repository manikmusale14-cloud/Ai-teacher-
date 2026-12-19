package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClassroomSubject
import com.example.data.CuratedMediaPack
import com.example.data.GuruTaiDatabase
import com.example.data.GuruTaiRepository
import com.example.data.NetworkHelper
import com.example.data.SavedBookFile
import com.example.data.SmartTvVisualType
import com.example.data.SpeakLanguage
import com.example.data.StudentProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MyAiTeacherQaTest {

    private lateinit var context: Context
    private lateinit var db: GuruTaiDatabase
    private lateinit var repository: GuruTaiRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GuruTaiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GuruTaiRepository(db.guruTaiDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun test01_appBrandingIsMyAiTeacher() {
        val appName = context.getString(R.string.app_name)
        assertEquals("MY AI TEACHER", appName)
    }

    @Test
    fun test02_databaseSeedingAndSevenSubjects() {
        runBlocking {
            repository.ensureSeeded()
            val textbooks = repository.textbooks.first()
            assertEquals(ClassroomSubject.entries.size, textbooks.size)
            assertEquals(7, textbooks.size)

            val timetable = repository.observeTimetable(StudentProfile.ASMITA.id).first()
            assertEquals(7, timetable.size)
            assertEquals(1, timetable.first().dayOfWeek)
            assertEquals(7, timetable.last().dayOfWeek)
        }
    }

    @Test
    fun test03_profileMemoryStrictSeparation() {
        runBlocking {
            repository.ensureSeeded()

            repository.recordLessonAndReward(
                studentId = StudentProfile.ASMITA.id,
                subject = "Science",
                title = "Solar System",
                summaryMr = "सूर्यमाला पाठ पूर्ण",
                tvKeyword = "solar system",
                starsEarned = 5,
                topicCompleted = "सूर्यमाला"
            )
            repository.recordQuizResult(
                studentId = StudentProfile.ASMITA.id,
                subject = "Weekly Quiz",
                score = 5,
                total = 5,
                weakTopicNote = ""
            )

            val asmita = repository.observeMemory(StudentProfile.ASMITA.id).first()!!
            val gauri = repository.observeMemory(StudentProfile.GAURI.id).first()!!

            assertEquals(10, asmita.totalStars)
            assertEquals(0, gauri.totalStars)
            assertTrue(GuruTaiRepository.fromJsonArray(asmita.completedTopicsJson).contains("सूर्यमाला"))
            assertTrue(GuruTaiRepository.fromJsonArray(gauri.completedTopicsJson).isEmpty())
            assertEquals("Mango", gauri.lastLearnedWordEn)
            assertNotEquals(asmita.totalStars, gauri.totalStars)
        }
    }

    @Test
    fun test04_smartTvDynamicVisualDetection() {
        assertEquals(
            SmartTvVisualType.DIAGRAM_PLANT_PARTS,
            CuratedMediaPack.detectVisualType("parts of a plant stem and leaf", SmartTvVisualType.LESSON_SUMMARY)
        )
        assertEquals(
            SmartTvVisualType.HISTORY_SHIVAJI_FORT,
            CuratedMediaPack.detectVisualType("Chhatrapati Shivaji Maharaj Raigad", SmartTvVisualType.LESSON_SUMMARY)
        )
        assertEquals(
            SmartTvVisualType.DIAGRAM_SOLAR_SYSTEM,
            CuratedMediaPack.detectVisualType("solar system planets", SmartTvVisualType.LESSON_SUMMARY)
        )
        assertEquals(
            SmartTvVisualType.FLASHCARD,
            CuratedMediaPack.detectVisualType("Mango", SmartTvVisualType.LESSON_SUMMARY)
        )
        assertEquals(
            SmartTvVisualType.FLASHCARD,
            CuratedMediaPack.detectVisualType("Elephant", SmartTvVisualType.LESSON_SUMMARY)
        )
        assertEquals("🐘", CuratedMediaPack.fallbackGauriIcon("elephant"))
        assertEquals("🥭", CuratedMediaPack.fallbackGauriIcon("mango"))
    }

    @Test
    fun test05_unlimitedUploadedBooksCrudAndReplace() {
        runBlocking {
            val tempPdf1 = File.createTempFile("book1", ".pdf", context.cacheDir).apply { writeText("pdf-1") }
            val tempPdf2 = File.createTempFile("book2", ".pdf", context.cacheDir).apply { writeText("pdf-2-replaced") }
            val tempImg = File.createTempFile("page1", ".jpg", context.cacheDir).apply { writeText("img-1") }

            val id1 = repository.addUploadedBook(
                title = "Science Std 4",
                subjectTag = "Science",
                savedFile = SavedBookFile(tempPdf1.absolutePath, "science.pdf", "application/pdf", 1200L, 12),
                languageCode = SpeakLanguage.MARATHI.code
            )
            val id2 = repository.addUploadedBook(
                title = "English Story Page",
                subjectTag = "English",
                savedFile = SavedBookFile(tempImg.absolutePath, "story.jpg", "image/jpeg", 800L, 1),
                languageCode = SpeakLanguage.ENGLISH.code
            )

            var books = repository.uploadedBooks.first()
            assertEquals(2, books.size)

            // Rename book
            repository.updateUploadedBookDetails(id1, "My Science Book", "Science", SpeakLanguage.HINDI.code)
            repository.saveUploadedBookChapters(id1, listOf("Chapter 1: Plants", "Chapter 2: Water"))
            repository.toggleUploadedBookChapter(id1, "Chapter 1: Plants")

            var updated = repository.uploadedBooks.first().first { it.id == id1 }
            assertEquals("My Science Book", updated.title)
            assertEquals(2, updated.totalChapters)
            assertEquals(1, updated.completedCount)
            assertEquals(SpeakLanguage.HINDI.code, updated.preferredLanguageCode)

            // Replace PDF file and verify old chapters reset & old file replaced
            repository.replaceUploadedBookFile(
                bookId = id1,
                savedFile = SavedBookFile(tempPdf2.absolutePath, "science_v2.pdf", "application/pdf", 2400L, 20)
            )
            updated = repository.uploadedBooks.first().first { it.id == id1 }
            assertEquals("science_v2.pdf", updated.originalFileName)
            assertEquals(20, updated.pageCount)
            assertEquals(0, updated.totalChapters)
            assertEquals(0, updated.completedCount)

            // Delete book
            repository.deleteUploadedBook(id2)
            books = repository.uploadedBooks.first()
            assertEquals(1, books.size)
            assertEquals(id1, books.first().id)

            tempPdf2.delete()
        }
    }

    @Test
    fun test06_offlineAndTimeoutFriendlyErrors() {
        val offlineMr = NetworkHelper.friendlyErrorMessage(UnknownHostException("host"), SpeakLanguage.MARATHI)
        val offlineHi = NetworkHelper.friendlyErrorMessage(UnknownHostException("host"), SpeakLanguage.HINDI)
        val offlineEn = NetworkHelper.friendlyErrorMessage(UnknownHostException("host"), SpeakLanguage.ENGLISH)
        val timeoutEn = NetworkHelper.friendlyErrorMessage(SocketTimeoutException("timeout"), SpeakLanguage.ENGLISH)

        assertTrue(offlineMr.contains("इंटरनेट"))
        assertTrue(offlineHi.contains("इंटरनेट"))
        assertTrue(offlineEn.contains("No internet"))
        assertTrue(timeoutEn.contains("MY AI TEACHER"))
    }

    @Test
    fun test07_dynamicStudentProfileCrudAndSeparation() {
        runBlocking {
            repository.ensureSeeded()
            val initialProfiles = repository.profiles.first()
            assertEquals(2, initialProfiles.size)

            // Add a new student with custom name and class
            val aarav = repository.addStudentProfile(
                name = "आरव",
                grade = "इयत्ता ६ वी",
                age = 12,
                dailyTargetMinutes = 50,
                avatarEmoji = "👦",
                isYoungKidMode = false
            )
            val afterAdd = repository.profiles.first()
            assertEquals(3, afterAdd.size)
            assertTrue(afterAdd.any { it.displayNameMr == "आरव" && it.gradeMr == "इयत्ता ६ वी" })

            // Verify memory & 7-day timetable were created separately for the new student
            val aaravMem = repository.observeMemory(aarav.id).first()!!
            assertEquals("आरव", aaravMem.displayNameMr)
            assertEquals(0, aaravMem.totalStars)
            assertEquals(7, repository.observeTimetable(aarav.id).first().size)

            // Edit student class & name
            val updated = repository.updateStudentProfile(
                id = aarav.id,
                name = "आरव मोहिते",
                grade = "इयत्ता ७ वी",
                age = 13,
                dailyTargetMinutes = 55,
                avatarEmoji = "🎓",
                isYoungKidMode = false
            )!!
            assertEquals("आरव मोहिते", updated.displayNameMr)
            assertEquals("इयत्ता ७ वी", updated.gradeMr)
            assertEquals("आरव मोहिते", repository.observeMemory(aarav.id).first()!!.displayNameMr)

            // Delete custom student and confirm others untouched
            repository.deleteStudentProfile(aarav.id)
            assertEquals(2, repository.profiles.first().size)
        }
    }
}
