package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GuruTaiRepository(private val dao: GuruTaiDao) {

    val profiles: Flow<List<StudentProfileEntity>> = dao.observeProfiles()
    val textbooks: Flow<List<SubjectTextbookEntity>> = dao.observeTextbooks()
    val uploadedBooks: Flow<List<UploadedBookEntity>> = dao.observeUploadedBooks()
    val allMemories: Flow<List<StudentMemoryEntity>> = dao.observeAllMemories()
    val allLessons: Flow<List<DailyLessonEntity>> = dao.observeAllLessons()
    val allWeeklyTests: Flow<List<WeeklyTestEntity>> = dao.observeAllWeeklyTests()

    fun observeMemory(studentId: String): Flow<StudentMemoryEntity?> = dao.observeMemory(studentId)
    fun observeLessons(studentId: String): Flow<List<DailyLessonEntity>> = dao.observeLessons(studentId)
    fun observeWeeklyTests(studentId: String): Flow<List<WeeklyTestEntity>> = dao.observeWeeklyTests(studentId)
    fun observeTimetable(studentId: String): Flow<List<TimetableEntity>> = dao.observeTimetable(studentId)

    suspend fun ensureSeeded() {
        val defaultProfiles = listOf(
            StudentProfileEntity(
                id = StudentProfile.ASMITA.id,
                displayNameMr = StudentProfile.ASMITA.displayNameMr,
                displayNameEn = StudentProfile.ASMITA.displayNameEn,
                gradeMr = StudentProfile.ASMITA.gradeMr,
                age = StudentProfile.ASMITA.age,
                dailyTargetMinutes = StudentProfile.ASMITA.dailyTargetMinutes,
                avatarEmoji = StudentProfile.ASMITA.avatarEmoji,
                isYoungKidMode = StudentProfile.ASMITA.isYoungKidMode,
                isBuiltIn = true,
                createdAt = 1L
            ),
            StudentProfileEntity(
                id = StudentProfile.GAURI.id,
                displayNameMr = StudentProfile.GAURI.displayNameMr,
                displayNameEn = StudentProfile.GAURI.displayNameEn,
                gradeMr = StudentProfile.GAURI.gradeMr,
                age = StudentProfile.GAURI.age,
                dailyTargetMinutes = StudentProfile.GAURI.dailyTargetMinutes,
                avatarEmoji = StudentProfile.GAURI.avatarEmoji,
                isYoungKidMode = StudentProfile.GAURI.isYoungKidMode,
                isBuiltIn = true,
                createdAt = 2L
            )
        )
        dao.insertProfilesIfMissing(defaultProfiles)

        val defaultTextbooks = ClassroomSubject.entries.map { subject ->
            SubjectTextbookEntity(
                subjectId = subject.id,
                subjectNameEn = subject.nameEn,
                subjectNameMr = subject.nameMr,
                customBookName = "इयत्ता ४ थी - ${subject.nameMr}",
                pdfUri = null,
                pdfFileName = null,
                chaptersJson = "[]",
                completedChaptersJson = "[]",
                totalChapters = 0,
                completedCount = 0
            )
        }
        dao.insertTextbooksIfMissing(defaultTextbooks)

        val todayKey = currentDateKey()
        val defaultMemories = listOf(
            StudentMemoryEntity(
                studentId = StudentProfile.ASMITA.id,
                displayNameMr = StudentProfile.ASMITA.displayNameMr,
                totalStars = 0,
                badgesJson = "[]",
                completedTopicsJson = "[]",
                pendingTopicsJson = toJsonArray(
                    listOf(
                        "छत्रपती शिवाजी महाराज - रायगड किल्ला",
                        "सूर्यमाला (Solar System)",
                        "पाण्याचे चक्र (Water Cycle)",
                        "अपूर्णांक व भागाकार (Fractions & Division)"
                    )
                ),
                strengthsJson = toJsonArray(listOf("वाचन आवड", "जिज्ञासा")),
                weakAreasJson = toJsonArray(listOf("इंग्रजी स्पेलिंग सराव", "हस्ताक्षर सुधारणा")),
                todayMinutesStudied = 0,
                lastStudyDate = todayKey,
                lastLearnedTopic = "",
                lastLearnedWordEn = "",
                lastLearnedWordMr = ""
            ),
            StudentMemoryEntity(
                studentId = StudentProfile.GAURI.id,
                displayNameMr = StudentProfile.GAURI.displayNameMr,
                totalStars = 0,
                badgesJson = "[]",
                completedTopicsJson = "[]",
                pendingTopicsJson = toJsonArray(
                    listOf(
                        "फळे व रंग (Fruits & Colors)",
                        "प्राणी व पक्षी (Animals & Birds)",
                        "बेरीज व वजाबाकी (Fun Math)",
                        "चांगल्या सवयी (Good Habits)"
                    )
                ),
                strengthsJson = toJsonArray(listOf("चित्रे ओळखणे", "गोष्टी ऐकणे")),
                weakAreasJson = toJsonArray(listOf("इंग्रजी उच्चार सराव")),
                todayMinutesStudied = 0,
                lastStudyDate = todayKey,
                lastLearnedTopic = "",
                lastLearnedWordEn = "Mango",
                lastLearnedWordMr = "आंबा"
            )
        )
        dao.insertMemoriesIfMissing(defaultMemories)

        if (dao.timetableCountForStudent(StudentProfile.ASMITA.id) == 0) {
            dao.insertTimetableEntries(defaultWeeklyTimetableFor(StudentProfile.ASMITA.id))
        }
    }

    suspend fun addStudentProfile(
        name: String,
        grade: String,
        age: Int,
        dailyTargetMinutes: Int,
        avatarEmoji: String,
        isYoungKidMode: Boolean
    ): StudentProfile {
        val cleanName = name.trim()
        val cleanGrade = grade.trim().ifBlank { if (isYoungKidMode) "UKG (बालवर्ग)" else "इयत्ता ४ थी" }
        val safeAge = age.coerceIn(3, 18)
        val safeTarget = dailyTargetMinutes.coerceIn(10, 120)
        val newId = "student_${java.util.UUID.randomUUID().toString().take(8)}"
        val entity = StudentProfileEntity(
            id = newId,
            displayNameMr = cleanName,
            displayNameEn = cleanName,
            gradeMr = cleanGrade,
            age = safeAge,
            dailyTargetMinutes = safeTarget,
            avatarEmoji = avatarEmoji.ifBlank { "🧒" },
            isYoungKidMode = isYoungKidMode,
            isBuiltIn = false,
            createdAt = System.currentTimeMillis()
        )
        dao.insertProfile(entity)

        val todayKey = currentDateKey()
        val defaultPending = if (isYoungKidMode) {
            listOf("फळे व रंग (Fruits & Colors)", "प्राणी व पक्षी (Animals & Birds)", "सोपी बेरीज", "चांगल्या सवयी")
        } else {
            listOf("$cleanGrade - भाषा वाचन", "$cleanGrade - गणित सराव", "$cleanGrade - विज्ञान / परिसर अभ्यास", "इंग्रजी शब्दसंग्रह")
        }
        dao.upsertMemory(
            StudentMemoryEntity(
                studentId = newId,
                displayNameMr = cleanName,
                totalStars = 0,
                badgesJson = "[]",
                completedTopicsJson = "[]",
                pendingTopicsJson = toJsonArray(defaultPending),
                strengthsJson = toJsonArray(listOf("जिज्ञासा", "नवीन शिकण्याची आवड")),
                weakAreasJson = "[]",
                todayMinutesStudied = 0,
                lastStudyDate = todayKey,
                lastLearnedTopic = "",
                lastLearnedWordEn = if (isYoungKidMode) "Apple" else "",
                lastLearnedWordMr = if (isYoungKidMode) "सफरचंद" else ""
            )
        )
        if (!isYoungKidMode) {
            dao.insertTimetableEntries(defaultWeeklyTimetableFor(newId))
        }
        return entity.toDomain()
    }

    suspend fun updateStudentProfile(
        id: String,
        name: String,
        grade: String,
        age: Int,
        dailyTargetMinutes: Int,
        avatarEmoji: String,
        isYoungKidMode: Boolean
    ): StudentProfile? {
        val current = dao.getProfile(id) ?: return null
        val cleanName = name.trim().ifBlank { current.displayNameMr }
        val cleanGrade = grade.trim().ifBlank { current.gradeMr }
        val updated = current.copy(
            displayNameMr = cleanName,
            displayNameEn = cleanName,
            gradeMr = cleanGrade,
            age = age.coerceIn(3, 18),
            dailyTargetMinutes = dailyTargetMinutes.coerceIn(10, 120),
            avatarEmoji = avatarEmoji.ifBlank { current.avatarEmoji },
            isYoungKidMode = isYoungKidMode
        )
        dao.updateProfile(updated)
        dao.getMemory(id)?.let { mem ->
            dao.upsertMemory(mem.copy(displayNameMr = cleanName, updatedAt = System.currentTimeMillis()))
        }
        if (!isYoungKidMode && dao.timetableCountForStudent(id) == 0) {
            dao.insertTimetableEntries(defaultWeeklyTimetableFor(id))
        }
        return updated.toDomain()
    }

    suspend fun deleteStudentProfile(id: String): Boolean {
        dao.deleteProfileById(id)
        dao.deleteMemoryByStudentId(id)
        dao.deleteLessonsByStudentId(id)
        dao.deleteWeeklyTestsByStudentId(id)
        dao.deleteTimetableByStudentId(id)
        return true
    }

    private fun defaultWeeklyTimetableFor(studentId: String): List<TimetableEntity> = listOf(
        TimetableEntity(
            studentId = studentId, dayOfWeek = 1,
            dayLabelMr = "सोमवार", dayLabelEn = "Mon",
            slot1Title = "English Reading & Vocabulary", slot1Minutes = 25,
            slot2Title = "Mathematics (गणित)", slot2Minutes = 25
        ),
        TimetableEntity(
            studentId = studentId, dayOfWeek = 2,
            dayLabelMr = "मंगळवार", dayLabelEn = "Tue",
            slot1Title = "Science (विज्ञान)", slot1Minutes = 25,
            slot2Title = "Marathi Grammar & Handwriting", slot2Minutes = 20
        ),
        TimetableEntity(
            studentId = studentId, dayOfWeek = 3,
            dayLabelMr = "बुधवार", dayLabelEn = "Wed",
            slot1Title = "History & Social Science", slot1Minutes = 25,
            slot2Title = "Hindi Reading (हिंदी वाचन)", slot2Minutes = 20
        ),
        TimetableEntity(
            studentId = studentId, dayOfWeek = 4,
            dayLabelMr = "गुरुवार", dayLabelEn = "Thu",
            slot1Title = "English Grammar & Speaking", slot1Minutes = 25,
            slot2Title = "Mathematics (गणित)", slot2Minutes = 25
        ),
        TimetableEntity(
            studentId = studentId, dayOfWeek = 5,
            dayLabelMr = "शुक्रवार", dayLabelEn = "Fri",
            slot1Title = "Science / History Revision", slot1Minutes = 25,
            slot2Title = "Spoken English Practice", slot2Minutes = 20
        ),
        TimetableEntity(
            studentId = studentId, dayOfWeek = 6,
            dayLabelMr = "शनिवार", dayLabelEn = "Sat",
            slot1Title = "Weekly Quiz & Handwriting Check", slot1Minutes = 25,
            slot2Title = "Weak-Topic Practice", slot2Minutes = 20,
            isSpecialDay = true
        ),
        TimetableEntity(
            studentId = studentId, dayOfWeek = 7,
            dayLabelMr = "रविवार", dayLabelEn = "Sun",
            slot1Title = "Educational Games & Story Time", slot1Minutes = 25,
            slot2Title = "Weekly Parent Report", slot2Minutes = 15,
            isSpecialDay = true
        )
    )

    suspend fun recordLessonAndReward(
        studentId: String,
        subject: String,
        title: String,
        summaryMr: String,
        tvKeyword: String,
        starsEarned: Int,
        topicCompleted: String = "",
        lastWordEn: String = "",
        lastWordMr: String = ""
    ) {
        val todayKey = currentDateKey()
        dao.insertLesson(
            DailyLessonEntity(
                studentId = studentId,
                dateKey = todayKey,
                subject = subject,
                title = title,
                speechSummaryMr = summaryMr,
                tvKeyword = tvKeyword,
                starsEarned = starsEarned,
                isCompleted = true
            )
        )

        val current = dao.getMemory(studentId) ?: return
        val newStars = current.totalStars + starsEarned
        val completed = fromJsonArray(current.completedTopicsJson).toMutableList()
        if (topicCompleted.isNotBlank() && completed.none { it.equals(topicCompleted, ignoreCase = true) }) {
            completed.add(0, topicCompleted)
        }
        val badges = fromJsonArray(current.badgesJson).toMutableList()
        if (newStars >= 5 && "तारा विद्यार्थी ⭐" !in badges) badges.add("तारा विद्यार्थी ⭐")
        if (newStars >= 15 && "सुपर अभ्यासक 🏆" !in badges) badges.add("सुपर अभ्यासक 🏆")
        if (completed.size >= 3 && "सातत्य चॅम्पियन 🎖️" !in badges) badges.add("सातत्य चॅम्पियन 🎖️")

        val minutesToday = if (current.lastStudyDate == todayKey) current.todayMinutesStudied + 2 else 2
        dao.upsertMemory(
            current.copy(
                totalStars = newStars,
                badgesJson = toJsonArray(badges),
                completedTopicsJson = toJsonArray(completed.take(25)),
                todayMinutesStudied = minutesToday,
                lastStudyDate = todayKey,
                lastLearnedTopic = topicCompleted.ifBlank { current.lastLearnedTopic },
                lastLearnedWordEn = lastWordEn.ifBlank { current.lastLearnedWordEn },
                lastLearnedWordMr = lastWordMr.ifBlank { current.lastLearnedWordMr },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addStudyMinutes(studentId: String, minutes: Int) {
        val current = dao.getMemory(studentId) ?: return
        val todayKey = currentDateKey()
        val updated = if (current.lastStudyDate == todayKey) {
            current.todayMinutesStudied + minutes
        } else {
            minutes
        }
        dao.upsertMemory(
            current.copy(
                todayMinutesStudied = updated,
                lastStudyDate = todayKey,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordQuizResult(
        studentId: String,
        subject: String,
        score: Int,
        total: Int,
        weakTopicNote: String
    ) {
        val weekLabel = SimpleDateFormat("dd MMM", Locale.ENGLISH).format(Date())
        dao.insertWeeklyTest(
            WeeklyTestEntity(
                studentId = studentId,
                weekLabel = weekLabel,
                subject = subject,
                score = score,
                totalQuestions = total,
                weakTopicNote = weakTopicNote
            )
        )
        val bonusStars = score.coerceAtLeast(1)
        val current = dao.getMemory(studentId) ?: return
        val badges = fromJsonArray(current.badgesJson).toMutableList()
        if (score == total && "क्विझ विजेती 👑" !in badges) badges.add("क्विझ विजेती 👑")
        val weak = fromJsonArray(current.weakAreasJson).toMutableList()
        if (weakTopicNote.isNotBlank() && weakTopicNote !in weak) {
            weak.add(0, weakTopicNote)
        }
        dao.upsertMemory(
            current.copy(
                totalStars = current.totalStars + bonusStars,
                badgesJson = toJsonArray(badges),
                weakAreasJson = toJsonArray(weak.take(8)),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateTextbookBook(
        subjectId: String,
        customName: String,
        pdfUri: String?,
        pdfFileName: String?
    ) {
        val current = dao.getTextbook(subjectId) ?: return
        dao.upsertTextbook(
            current.copy(
                customBookName = customName.ifBlank { current.customBookName },
                pdfUri = pdfUri,
                pdfFileName = pdfFileName,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTextbookPdf(subjectId: String) {
        val current = dao.getTextbook(subjectId) ?: return
        dao.upsertTextbook(
            current.copy(
                pdfUri = null,
                pdfFileName = null,
                chaptersJson = "[]",
                completedChaptersJson = "[]",
                totalChapters = 0,
                completedCount = 0,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveParsedChapters(subjectId: String, chapters: List<String>) {
        val current = dao.getTextbook(subjectId) ?: return
        dao.upsertTextbook(
            current.copy(
                chaptersJson = toJsonArray(chapters),
                completedChaptersJson = "[]",
                totalChapters = chapters.size,
                completedCount = 0,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleChapterCompleted(subjectId: String, chapterTitle: String) {
        val current = dao.getTextbook(subjectId) ?: return
        val completed = fromJsonArray(current.completedChaptersJson).toMutableList()
        if (chapterTitle in completed) {
            completed.remove(chapterTitle)
        } else {
            completed.add(chapterTitle)
        }
        dao.upsertTextbook(
            current.copy(
                completedChaptersJson = toJsonArray(completed),
                completedCount = completed.size,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun cacheMediaMetadata(
        keyword: String,
        titleEn: String,
        titleMr: String,
        visualType: String,
        descriptionMr: String
    ) {
        dao.upsertMediaCache(
            MediaCacheEntity(
                keyword = keyword.lowercase(Locale.ROOT),
                titleEn = titleEn,
                titleMr = titleMr,
                visualType = visualType,
                localFilePath = null,
                descriptionMr = descriptionMr
            )
        )
    }

    // --- Unlimited Uploaded Books (Any Subject PDFs & Images) ---

    suspend fun addUploadedBook(
        title: String,
        subjectTag: String,
        savedFile: SavedBookFile,
        languageCode: String
    ): Long {
        return dao.insertUploadedBook(
            UploadedBookEntity(
                title = title.ifBlank { savedFile.originalFileName.substringBeforeLast('.') },
                subjectTag = subjectTag.trim(),
                filePath = savedFile.absolutePath,
                originalFileName = savedFile.originalFileName,
                mimeType = savedFile.mimeType,
                fileSizeBytes = savedFile.fileSizeBytes,
                pageCount = savedFile.pageCount,
                preferredLanguageCode = languageCode
            )
        )
    }

    suspend fun updateUploadedBookDetails(
        bookId: Long,
        newTitle: String,
        newSubjectTag: String,
        newLangCode: String
    ) {
        val current = dao.getUploadedBook(bookId) ?: return
        dao.updateUploadedBook(
            current.copy(
                title = newTitle.ifBlank { current.title },
                subjectTag = newSubjectTag.trim(),
                preferredLanguageCode = newLangCode,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateUploadedBookLastPage(bookId: Long, pageIndex: Int) {
        val current = dao.getUploadedBook(bookId) ?: return
        dao.updateUploadedBook(
            current.copy(
                lastViewedPage = pageIndex.coerceIn(0, (current.pageCount - 1).coerceAtLeast(0)),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveUploadedBookChapters(bookId: Long, chapters: List<String>) {
        val current = dao.getUploadedBook(bookId) ?: return
        dao.updateUploadedBook(
            current.copy(
                chaptersJson = toJsonArray(chapters),
                completedChaptersJson = "[]",
                totalChapters = chapters.size,
                completedCount = 0,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleUploadedBookChapter(bookId: Long, chapterTitle: String) {
        val current = dao.getUploadedBook(bookId) ?: return
        val completed = fromJsonArray(current.completedChaptersJson).toMutableList()
        if (chapterTitle in completed) completed.remove(chapterTitle) else completed.add(chapterTitle)
        dao.updateUploadedBook(
            current.copy(
                completedChaptersJson = toJsonArray(completed),
                completedCount = completed.size,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun replaceUploadedBookFile(
        bookId: Long,
        savedFile: SavedBookFile
    ) {
        val current = dao.getUploadedBook(bookId) ?: return
        if (current.filePath != savedFile.absolutePath) {
            BookStorageHelper.deleteFileSafely(current.filePath)
        }
        dao.updateUploadedBook(
            current.copy(
                filePath = savedFile.absolutePath,
                originalFileName = savedFile.originalFileName,
                mimeType = savedFile.mimeType,
                fileSizeBytes = savedFile.fileSizeBytes,
                pageCount = savedFile.pageCount,
                lastViewedPage = 0,
                chaptersJson = "[]",
                completedChaptersJson = "[]",
                totalChapters = 0,
                completedCount = 0,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteUploadedBook(bookId: Long) {
        val current = dao.getUploadedBook(bookId)
        if (current != null) {
            BookStorageHelper.deleteFileSafely(current.filePath)
        }
        dao.deleteUploadedBook(bookId)
    }

    companion object {
        fun currentDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())

        fun toJsonArray(items: List<String>): String {
            val arr = JSONArray()
            items.forEach { arr.put(it) }
            return arr.toString()
        }

        fun fromJsonArray(raw: String): List<String> {
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { idx ->
                    arr.optString(idx).takeIf { it.isNotBlank() }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

fun StudentProfileEntity.toDomain(): StudentProfile = StudentProfile(
    id = id,
    displayNameMr = displayNameMr,
    displayNameEn = displayNameEn,
    gradeMr = gradeMr,
    age = age,
    dailyTargetMinutes = dailyTargetMinutes,
    avatarEmoji = avatarEmoji,
    isYoungKidMode = isYoungKidMode
)
