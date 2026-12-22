package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClassroomSubject
import com.example.data.CuratedMediaPack
import com.example.data.DailyTestAnswerRecord
import com.example.data.DeepTeachingFallback
import com.example.data.GuruTaiAiService
import com.example.data.GuruTaiDatabase
import com.example.data.GuruTaiRepository
import com.example.data.LocalMarathiTeacher
import com.example.data.NetworkHelper
import com.example.data.SavedBookFile
import com.example.data.SmartTvVisualType
import com.example.data.SpeakLanguage
import com.example.data.StudentProfile
import com.example.data.TeachingLevel
import com.example.data.TopicBackgroundTheme
import com.example.voice.MouthViseme
import com.example.voice.VoiceController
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
            assertTrue(repository.profiles.first().isEmpty())

            val student = repository.addStudentProfile(
                name = "सिया",
                grade = "इयत्ता ४ थी",
                age = 10,
                dailyTargetMinutes = 45,
                avatarEmoji = "👧",
                isYoungKidMode = false
            )
            val timetable = repository.observeTimetable(student.id).first()
            assertEquals(7, timetable.size)
            assertEquals(1, timetable.first().dayOfWeek)
            assertEquals(7, timetable.last().dayOfWeek)
        }
    }

    @Test
    fun test03_profileMemoryStrictSeparation() {
        runBlocking {
            repository.ensureSeeded()
            val studentOne = repository.addStudentProfile(
                name = "सिया",
                grade = "इयत्ता ४ थी",
                age = 10,
                dailyTargetMinutes = 45,
                avatarEmoji = "👧",
                isYoungKidMode = false
            )
            val studentTwo = repository.addStudentProfile(
                name = "अन्वी",
                grade = "UKG (बालवर्ग)",
                age = 6,
                dailyTargetMinutes = 25,
                avatarEmoji = "🧒",
                isYoungKidMode = true
            )

            repository.recordLessonAndReward(
                studentId = studentOne.id,
                subject = "Science",
                title = "Solar System",
                summaryMr = "सूर्यमाला पाठ पूर्ण",
                tvKeyword = "solar system",
                starsEarned = 5,
                topicCompleted = "सूर्यमाला"
            )
            repository.recordQuizResult(
                studentId = studentOne.id,
                subject = "Weekly Quiz",
                score = 5,
                total = 5,
                weakTopicNote = ""
            )

            val memOne = repository.observeMemory(studentOne.id).first()!!
            val memTwo = repository.observeMemory(studentTwo.id).first()!!

            assertEquals(10, memOne.totalStars)
            assertEquals(0, memTwo.totalStars)
            assertTrue(GuruTaiRepository.fromJsonArray(memOne.completedTopicsJson).contains("सूर्यमाला"))
            assertTrue(GuruTaiRepository.fromJsonArray(memTwo.completedTopicsJson).isEmpty())
            assertEquals("Apple", memTwo.lastLearnedWordEn)
            assertNotEquals(memOne.totalStars, memTwo.totalStars)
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
            assertEquals(0, initialProfiles.size)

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
            assertEquals(1, afterAdd.size)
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

            // Delete custom student and confirm list returns cleanly to empty
            repository.deleteStudentProfile(aarav.id)
            assertEquals(0, repository.profiles.first().size)
        }
    }

    @Test
    fun test08_lipSyncVisemesNaturalSpeechAndTopicBackgrounds() {
        assertEquals(
            TopicBackgroundTheme.EVAPORATION,
            CuratedMediaPack.detectBackgroundTheme(
                "बाष्पीभवन evaporation",
                SmartTvVisualType.DIAGRAM_WATER_CYCLE,
                TopicBackgroundTheme.CLASSROOM_WARM
            )
        )
        assertEquals(
            SmartTvVisualType.DIAGRAM_PHOTOSYNTHESIS,
            CuratedMediaPack.detectVisualType("प्रकाशसंश्लेषण photosynthesis", SmartTvVisualType.LESSON_SUMMARY)
        )
        assertEquals(
            SmartTvVisualType.DIAGRAM_DAY_NIGHT,
            CuratedMediaPack.detectVisualType("दिवस आणि रात्र", SmartTvVisualType.LESSON_SUMMARY)
        )

        val cleaned = VoiceController.prepareTextForNaturalSpeech("**नमस्कार** • आज आपण बाष्पीभवन शिकूया ।")
        assertEquals("नमस्कार, आज आपण बाष्पीभवन शिकूया।", cleaned)

        assertEquals(MouthViseme.OPEN_WIDE, VoiceController.visemeForSegment("आ"))
        assertEquals(MouthViseme.ROUND_O, VoiceController.visemeForSegment("ओ"))
        assertEquals(MouthViseme.CLOSED, VoiceController.visemeForSegment("म"))
        assertEquals(MouthViseme.CLOSED, VoiceController.visemeForSegment("   "))
    }

    @Test
    fun test09_alwaysShowMarathiFallbackResult() {
        val student = StudentProfile(
            id = "s1",
            displayNameEn = "Riya",
            displayNameMr = "रिया",
            gradeMr = "इयत्ता ४ थी",
            age = 10,
            dailyTargetMinutes = 45,
            avatarEmoji = "👧",
            isYoungKidMode = false
        )

        val evap = LocalMarathiTeacher.buildTeacherResponse(student, "बाष्पीभवन म्हणजे काय")
        assertEquals(SpeakLanguage.MARATHI, evap.language)
        assertEquals(TopicBackgroundTheme.EVAPORATION, evap.tvMedia.backgroundTheme)
        assertTrue(evap.speechText.contains("बाष्पीभवन"))
        assertTrue(evap.tvMedia.stageSteps.isNotEmpty())

        val math = LocalMarathiTeacher.buildTeacherResponse(student, "12 + 8")
        assertEquals(SmartTvVisualType.MATH_EQUATION, math.tvMedia.visualType)
        assertEquals("12 + 8 = 20", math.tvMedia.mathExpression)
        assertTrue(math.speechText.contains("20"))

        val unknown = LocalMarathiTeacher.buildTeacherResponse(student, "अंतराळ यान")
        assertEquals(SpeakLanguage.MARATHI, unknown.language)
        assertTrue(unknown.speechText.isNotBlank())
        assertTrue(unknown.followUpQuestion.isNotBlank())

        val quiz = LocalMarathiTeacher.buildFallbackQuiz(student)
        assertEquals(5, quiz.size)
        assertTrue(quiz.all { it.questionMr.isNotBlank() && it.options.size == 4 })

        val plan = LocalMarathiTeacher.buildFallbackDailyPlan(null)
        assertEquals(3, plan.todayWords.size)
        assertTrue(plan.revisionQuestionMr.isNotBlank())
    }

    @Test
    fun test10_deepTeachingDailyTestAndPermanentHistory() {
        runBlocking {
            repository.ensureSeeded()
            // 1. Structured step-by-step lesson plans for Tense in Marathi, Hindi, English
            SpeakLanguage.entries.forEach { lang ->
                val plan = DeepTeachingFallback.buildStructuredLessonPlan("Tense", lang)
                assertTrue(plan.points.size >= 4)
                assertTrue(plan.points.all {
                    it.heading.isNotBlank() &&
                        it.bulletPoints.isNotEmpty() &&
                        it.keynote.isNotBlank() &&
                        it.notebookInstruction.isNotBlank() &&
                        it.doubtPrompt.isNotBlank()
                })
                val doubtAns = DeepTeachingFallback.answerPointDoubt(plan.points.first(), "why?", lang)
                assertTrue(doubtAns.isNotBlank())
            }

            // 2. Daily Test 10–20 MCQ generation
            val student = repository.addStudentProfile(
                name = "तन्वी",
                grade = "इयत्ता ४ थी",
                age = 10,
                dailyTargetMinutes = 45,
                avatarEmoji = "👧",
                isYoungKidMode = false
            )
            val tensePlan = DeepTeachingFallback.buildStructuredLessonPlan("Tense", SpeakLanguage.MARATHI)
            repository.recordStudiedPoint(
                studentId = student.id,
                subject = tensePlan.subject,
                topicTitle = tensePlan.topicTitle,
                point = tensePlan.points.first(),
                languageCode = SpeakLanguage.MARATHI.code
            )
            val todayStudied = repository.getTodayStudiedPoints(student.id)
            assertEquals(1, todayStudied.size)

            val mcqs15 = DeepTeachingFallback.buildDailyTestQuestions(todayStudied, SpeakLanguage.MARATHI, 15)
            assertEquals(15, mcqs15.size)
            assertTrue(mcqs15.all { it.options.size == 4 && it.correctIndex in 0..3 })

            // 3. Breakdown JSON round-trip & permanent Room attempt storage
            val breakdown = listOf(
                DailyTestAnswerRecord("Q1", "A", "A", true),
                DailyTestAnswerRecord("Q2", "B", "C", false)
            )
            val decoded = DailyTestAnswerRecord.fromJson(DailyTestAnswerRecord.toJson(breakdown))
            assertEquals(2, decoded.size)
            assertTrue(decoded[0].isCorrect)
            assertEquals("C", decoded[1].correctOption)

            repository.recordTestAttempt(
                studentId = student.id,
                subject = "English Grammar",
                topic = "Tense",
                totalQuestions = 15,
                score = 12,
                languageCode = "mr",
                weakPoints = listOf("Future Tense"),
                breakdown = breakdown
            )
            val attempts = repository.allTestAttempts.first()
            assertEquals(1, attempts.size)
            assertEquals(80, attempts.first().percentage)

            // 4. Cascade delete when student profile is deleted
            repository.deleteStudentProfile(student.id)
            assertTrue(repository.allTestAttempts.first().isEmpty())
            assertTrue(repository.allStudiedPoints.first().isEmpty())
        }
    }

    @Test
    fun test11_ageAdaptiveTeachingLevel() {
        assertEquals(TeachingLevel.EARLY_LEARNER, TeachingLevel.forAge(4))
        assertEquals(TeachingLevel.PRIMARY, TeachingLevel.forAge(7))
        assertEquals(TeachingLevel.UPPER_PRIMARY, TeachingLevel.forAge(10))
        assertEquals(TeachingLevel.MIDDLE_SCHOOL, TeachingLevel.forAge(13))
        assertEquals(TeachingLevel.HIGH_SCHOOL, TeachingLevel.forAge(16))

        val planAge4 = DeepTeachingFallback.buildStructuredLessonPlan("Tense", SpeakLanguage.MARATHI, age = 4)
        val planAge10 = DeepTeachingFallback.buildStructuredLessonPlan("Tense", SpeakLanguage.MARATHI, age = 10)
        val planAge13 = DeepTeachingFallback.buildStructuredLessonPlan("Tense", SpeakLanguage.MARATHI, age = 13)
        val planAge16 = DeepTeachingFallback.buildStructuredLessonPlan("Tense", SpeakLanguage.MARATHI, age = 16)

        assertEquals(2, planAge4.points.size)
        assertEquals(4, planAge10.points.size)
        assertEquals(5, planAge13.points.size)
        assertEquals(6, planAge16.points.size)
        assertTrue(planAge4.points.first().notebookInstruction.contains("चित्र"))
        assertTrue(planAge16.points.last().heading.contains("परीक्षा"))

        val youngProfile = StudentProfile("p1", "पिहू", "Pihu", "Nursery", age = 4, dailyTargetMinutes = 20, isYoungKidMode = true)
        val teenProfile = StudentProfile("p2", "रोहन", "Rohan", "इयत्ता १० वी", age = 16, dailyTargetMinutes = 60, isYoungKidMode = false)
        assertTrue(youngProfile.teachingLevel.aiDirective(4, "Nursery").contains("Early Learner"))
        assertTrue(teenProfile.teachingLevel.aiDirective(16, "इयत्ता १० वी").contains("Board Exam"))

        val youngResp = LocalMarathiTeacher.buildTeacherResponse(youngProfile, "बाष्पीभवन म्हणजे काय")
        val teenResp = LocalMarathiTeacher.buildTeacherResponse(teenProfile, "बाष्पीभवन म्हणजे काय")
        assertTrue(youngResp.speechText.length < teenResp.speechText.length)
        assertTrue(teenResp.speechText.contains("अपवाद"))
    }

    @Test
    fun test12_deepComprehensionFollowUpsAndExpandedTopics() {
        val student = StudentProfile("s1", "आरव", "Aarav", "इयत्ता ६ वी", age = 12, dailyTargetMinutes = 50, isYoungKidMode = false)

        val tense = LocalMarathiTeacher.buildTeacherResponse(student, "tense manje kay")
        assertTrue(tense.speechText.contains("Present Tense"))
        assertTrue(tense.topicCompleted.contains("Tense"))

        val body = LocalMarathiTeacher.buildTeacherResponse(student, "hriday kase kam karte")
        assertTrue(body.speechText.contains("हृदय"))

        val gravity = LocalMarathiTeacher.buildTeacherResponse(student, "gravity manje kay")
        assertTrue(gravity.speechText.contains("गुरुत्वाकर्षण"))

        val india = LocalMarathiTeacher.buildTeacherResponse(student, "maharashtra rajdhani")
        assertTrue(india.speechText.contains("मुंबई"))

        val followUp = LocalMarathiTeacher.buildTeacherResponse(
            profile = student,
            userPrompt = "उदाहरण दे",
            previousTopic = tense.topicCompleted,
            previousSpeech = tense.speechText
        )
        assertTrue(followUp.speechText.contains("Tense"))
        assertTrue(followUp.tvMedia.titleMr.contains("सोपे स्पष्टीकरण"))
    }

    @Test
    fun test13_firebaseAiLogicModelAndFailoverRules() {
        assertEquals("gemini-4-hydrogen", GuruTaiAiService.ACTIVE_PRIMARY_MODEL)
        assertEquals("gemini-3.5-flash-lite", GuruTaiAiService.ACTIVE_FALLBACK_MODEL)
        assertEquals("gemini-nano-banana-2.1", GuruTaiAiService.ACTIVE_IMAGE_MODEL)

        assertTrue(GuruTaiAiService.isTransientServerMessage("Service overloaded 503"))
        assertTrue(GuruTaiAiService.isTransientServerMessage("HTTP 429 quota exceeded"))
        assertTrue(GuruTaiAiService.isTransientServerMessage("Deadline exceeded"))
        assertTrue(!GuruTaiAiService.isTransientServerMessage("HTTP 403 App Check token invalid"))
        assertTrue(!GuruTaiAiService.isTransientServerMessage("HTTP 400 invalid argument"))
    }
}
