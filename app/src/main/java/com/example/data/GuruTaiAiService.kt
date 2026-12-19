package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GuruTaiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GuruTaiAiService {

    // --- Structured JSON Schemas ---

    private val lessonResponseSchema = Schema.obj(
        properties = mapOf(
            "speechText" to Schema.string(description = "Warm spoken explanation by MY AI TEACHER in natural Marathi (or requested language), concise 3-5 sentences suitable for TTS."),
            "languageCode" to Schema.enumeration(values = listOf("mr-IN", "en-IN", "hi-IN")),
            "gesture" to Schema.enumeration(
                values = listOf("pointing_tv", "speaking", "listening", "praising", "thinking")
            ),
            "tvVisualType" to Schema.enumeration(
                values = listOf(
                    "solar_system",
                    "water_cycle",
                    "plant_parts",
                    "shivaji_fort",
                    "math_equation",
                    "flashcard",
                    "lesson_summary"
                )
            ),
            "tvTitleEn" to Schema.string(description = "Short crisp English title for the Smart TV screen"),
            "tvTitleMr" to Schema.string(description = "Short crisp Marathi title for the Smart TV screen"),
            "tvSubtitle" to Schema.string(description = "One-line Marathi/English key takeaway or pronunciation hint"),
            "visualKeyword" to Schema.string(description = "Single English keyword like mango, solar system, raigad fort, water cycle, fractions"),
            "tvBulletPoints" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 crisp bullet points for the Smart TV"
            ),
            "mathExpression" to Schema.string(description = "Optional step-by-step math expression or empty string"),
            "emojiIcon" to Schema.string(description = "Single relevant emoji"),
            "imagePrompt" to Schema.string(description = "Clean kid-safe educational illustration prompt in English for optional AI TV image generation"),
            "praiseStarsEarned" to Schema.integer(description = "Stars awarded: 1 to 3"),
            "isCorrectAnswer" to Schema.boolean(description = "True if praising a correct answer"),
            "topicCompleted" to Schema.string(description = "Short Marathi/English topic name completed"),
            "followUpQuestion" to Schema.string(description = "One fun interactive Marathi question to ask the child next")
        )
    )

    private val notebookSchema = Schema.obj(
        properties = mapOf(
            "transcription" to Schema.string(description = "Transcribed handwritten text or math steps from the photo"),
            "overallPraiseMr" to Schema.string(description = "Warm encouraging Marathi feedback praising effort first"),
            "scoreOutOf10" to Schema.integer(description = "Score from 1 to 10"),
            "starsEarned" to Schema.integer(description = "Stars awarded 1 to 5"),
            "tvSummaryTitle" to Schema.string(description = "Short title shown on the Smart TV"),
            "corrections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "original" to Schema.string(),
                        "corrected" to Schema.string(),
                        "explanationMr" to Schema.string()
                    )
                ),
                description = "Spelling or math errors found with gentle Marathi corrections"
            ),
            "handwritingTipsMr" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 practical handwriting improvement tips in Marathi"
            )
        )
    )

    private val gauriPlanSchema = Schema.obj(
        properties = mapOf(
            "revisionQuestionMr" to Schema.string(),
            "revisionWordEn" to Schema.string(),
            "revisionWordMr" to Schema.string(),
            "todayWords" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "englishWord" to Schema.string(),
                        "marathiMeaning" to Schema.string(),
                        "pronunciationMr" to Schema.string(),
                        "emoji" to Schema.string(),
                        "sampleSentenceEn" to Schema.string()
                    )
                )
            ),
            "mathActivityTitle" to Schema.string(),
            "mathProblem" to Schema.string(),
            "mathHintMr" to Schema.string(),
            "goodHabitMr" to Schema.string(),
            "spokenEnglishLine" to Schema.string()
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionMr" to Schema.string(),
                        "questionEn" to Schema.string(),
                        "visualKeyword" to Schema.string(),
                        "emoji" to Schema.string(),
                        "options" to Schema.array(items = Schema.string()),
                        "correctIndex" to Schema.integer(),
                        "encouragementMr" to Schema.string()
                    )
                )
            )
        )
    )

    private val chapterSchema = Schema.obj(
        properties = mapOf(
            "chapters" to Schema.array(items = Schema.string()),
            "summaryMr" to Schema.string()
        )
    )

    // --- Lazy Models ---

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemPrompt: String,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private val teacherSystemPrompt = """
        You are MY AI TEACHER, a warm, loving, wise Indian female school teacher in Maharashtra.
        You are teaching two young sisters:
        - Asmita (10 years old, 4th Standard Maharashtra Board)
        - Gauri (6 years old, UKG / बालवर्ग)
        Primary teaching language is natural, friendly, child-safe Marathi (मराठी), blending clear English and Hindi when teaching vocabulary, reading, or math terms.
        Always address the child warmly by name, encourage curiosity, praise effort, and respectfully portray Indian history (especially Chhatrapati Shivaji Maharaj and Maharashtra forts).
        Every reply MUST synchronize your speech with a Smart TV visual board behind you and a natural teacher gesture.
        Choose tvVisualType carefully:
        - solar_system for planets/space
        - water_cycle for rain/evaporation/water
        - plant_parts for plants/leaves/roots
        - shivaji_fort for Shivaji Maharaj/history/forts
        - math_equation for math/addition/fractions/division
        - flashcard for UKG vocabulary (fruits, animals, birds, colors, objects)
        - lesson_summary for general Q&A, grammar, stories, habits
    """.trimIndent()

    private val primaryTeacherModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, lessonResponseSchema, teacherSystemPrompt, 4096)
    }
    private val fallbackTeacherModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, lessonResponseSchema, teacherSystemPrompt, 4096)
    }

    private val primaryNotebookModel by lazy {
        buildJsonModel(
            PRIMARY_MODEL, ThinkingLevel.LOW, notebookSchema,
            "You are MY AI TEACHER, an encouraging Marathi school teacher reviewing a young girl's handwritten notebook photo. Be gentle, spot spelling or math errors accurately, and give practical Marathi handwriting tips.",
            4096
        )
    }
    private val fallbackNotebookModel by lazy {
        buildJsonModel(
            FALLBACK_MODEL, ThinkingLevel.MINIMAL, notebookSchema,
            "You are MY AI TEACHER, an encouraging Marathi school teacher reviewing a young girl's handwritten notebook photo. Be gentle, spot spelling or math errors accurately, and give practical Marathi handwriting tips.",
            4096
        )
    }

    private val primaryGauriModel by lazy {
        buildJsonModel(
            PRIMARY_MODEL, ThinkingLevel.LOW, gauriPlanSchema,
            "Create a joyful daily UKG lesson plan for 6-year-old Gauri from Maharashtra, starting with a 5-minute revision of yesterday's word, 3 new English words with Marathi meanings, one fun visual math problem, a good habit, and one easy spoken English line.",
            4096
        )
    }
    private val fallbackGauriModel by lazy {
        buildJsonModel(
            FALLBACK_MODEL, ThinkingLevel.MINIMAL, gauriPlanSchema,
            "Create a joyful daily UKG lesson plan for 6-year-old Gauri from Maharashtra, starting with a 5-minute revision of yesterday's word, 3 new English words with Marathi meanings, one fun visual math problem, a good habit, and one easy spoken English line.",
            4096
        )
    }

    private val primaryQuizModel by lazy {
        buildJsonModel(
            PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema,
            "Create a fun 5-question multiple-choice quiz with 4 short options each for a young Maharashtrian girl, using Marathi and English clearly with emoji visual cues.",
            8192
        )
    }
    private val fallbackQuizModel by lazy {
        buildJsonModel(
            FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema,
            "Create a fun 5-question multiple-choice quiz with 4 short options each for a young Maharashtrian girl, using Marathi and English clearly with emoji visual cues.",
            8192
        )
    }

    private val primaryChapterModel by lazy {
        buildJsonModel(
            PRIMARY_MODEL, ThinkingLevel.LOW, chapterSchema,
            "Extract a neat ordered list of 6 to 10 chapter titles in Marathi/English for the given Maharashtra Board 4th Standard textbook PDF name or sample text, plus a 1-sentence Marathi summary.",
            4096
        )
    }
    private val fallbackChapterModel by lazy {
        buildJsonModel(
            FALLBACK_MODEL, ThinkingLevel.MINIMAL, chapterSchema,
            "Extract a neat ordered list of 6 to 10 chapter titles in Marathi/English for the given Maharashtra Board 4th Standard textbook PDF name or sample text, plus a 1-sentence Marathi summary.",
            4096
        )
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    // --- Failover Engine ---

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String,
        imageBitmap: Bitmap? = null,
        onPartial: ((Int) -> Unit)? = null
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        val inputContent = if (imageBitmap != null) {
            content {
                image(imageBitmap)
                text(promptText)
            }
        } else {
            content { text(promptText) }
        }
        model.generateContentStream(inputContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartial?.invoke(buffer.length)
            }
        }
        buffer.toString()
    }

    // --- Public APIs ---

    suspend fun askTeacher(
        profile: StudentProfile,
        userPrompt: String,
        memory: StudentMemoryEntity?,
        preferredLanguage: SpeakLanguage,
        recentHistory: List<String> = emptyList()
    ): TeacherResponse {
        val contextBlock = buildString {
            appendLine("Student: ${profile.displayNameEn} (${profile.displayNameMr}), ${profile.gradeMr}, age ${profile.age}")
            appendLine("Preferred response language code: ${preferredLanguage.code} (${preferredLanguage.label})")
            if (memory != null) {
                appendLine("Completed topics: ${memory.completedTopicsJson}")
                appendLine("Weak areas to gently support: ${memory.weakAreasJson}")
                appendLine("Yesterday's word: ${memory.lastLearnedWordEn} (${memory.lastLearnedWordMr})")
            }
            if (recentHistory.isNotEmpty()) {
                appendLine("Recent classroom turns:")
                recentHistory.takeLast(4).forEach { appendLine("- $it") }
            }
            appendLine("Student message / lesson request: $userPrompt")
        }

        val rawJson = streamJson(primaryTeacherModel, fallbackTeacherModel, contextBlock)
        val obj = JSONObject(rawJson)
        val keyword = obj.optString("visualKeyword", userPrompt)
        val detectedType = CuratedMediaPack.detectVisualType(
            keyword = "$keyword ${obj.optString("tvTitleEn")} ${obj.optString("tvTitleMr")}",
            fallback = SmartTvVisualType.fromWire(obj.optString("tvVisualType", "lesson_summary"))
        )
        val bulletArr = obj.optJSONArray("tvBulletPoints")
        val bullets = if (bulletArr != null) {
            (0 until bulletArr.length()).mapNotNull { bulletArr.optString(it).takeIf(String::isNotBlank) }
        } else {
            emptyList()
        }
        val langCode = obj.optString("languageCode", preferredLanguage.code)
        val lang = SpeakLanguage.entries.firstOrNull { it.code == langCode } ?: preferredLanguage

        return TeacherResponse(
            speechText = obj.getString("speechText"),
            language = lang,
            gesture = TeacherGesture.fromWire(obj.optString("gesture", "speaking")),
            tvMedia = SmartTvMedia(
                visualType = detectedType,
                titleEn = obj.optString("tvTitleEn", "Smart TV Lesson"),
                titleMr = obj.optString("tvTitleMr", "आजचा धडा"),
                subtitle = obj.optString("tvSubtitle"),
                visualKeyword = keyword,
                bulletPoints = bullets,
                mathExpression = obj.optString("mathExpression"),
                emojiIcon = obj.optString("emojiIcon", CuratedMediaPack.fallbackGauriIcon(keyword)),
                imagePrompt = obj.optString("imagePrompt")
            ),
            praiseStarsEarned = obj.optInt("praiseStarsEarned", 1).coerceIn(1, 3),
            isCorrectAnswer = obj.optBoolean("isCorrectAnswer", false),
            topicCompleted = obj.optString("topicCompleted"),
            followUpQuestion = obj.optString("followUpQuestion")
        )
    }

    suspend fun checkNotebookPhoto(
        profile: StudentProfile,
        bitmap: Bitmap,
        noteHint: String
    ): NotebookCheckResult {
        val prompt = """
            Student: ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}).
            Parent/Student note: ${noteHint.ifBlank { "Check handwriting, spelling, and math steps carefully." }}
            Please transcribe what you see, praise effort warmly in Marathi, list any spelling or math corrections, and give 2-4 practical handwriting improvement tips in Marathi.
        """.trimIndent()
        val rawJson = streamJson(primaryNotebookModel, fallbackNotebookModel, prompt, bitmap)
        val obj = JSONObject(rawJson)
        val corrArr = obj.optJSONArray("corrections")
        val corrections = if (corrArr != null) {
            (0 until corrArr.length()).map { idx ->
                val c = corrArr.getJSONObject(idx)
                NotebookCorrection(
                    original = c.optString("original"),
                    corrected = c.optString("corrected"),
                    explanationMr = c.optString("explanationMr")
                )
            }
        } else {
            emptyList()
        }
        val tipsArr = obj.optJSONArray("handwritingTipsMr")
        val tips = if (tipsArr != null) {
            (0 until tipsArr.length()).mapNotNull { tipsArr.optString(it).takeIf(String::isNotBlank) }
        } else {
            emptyList()
        }
        return NotebookCheckResult(
            transcription = obj.optString("transcription"),
            overallPraiseMr = obj.optString("overallPraiseMr"),
            scoreOutOf10 = obj.optInt("scoreOutOf10", 8).coerceIn(1, 10),
            starsEarned = obj.optInt("starsEarned", 3).coerceIn(1, 5),
            errorsAndCorrections = corrections,
            handwritingTipsMr = tips,
            tvSummaryTitle = obj.optString("tvSummaryTitle", "वही तपासणी पूर्ण!")
        )
    }

    suspend fun generateGauriDailyPlan(memory: StudentMemoryEntity?): GauriDailyPlan {
        val yesterdayEn = memory?.lastLearnedWordEn?.ifBlank { "Mango" } ?: "Mango"
        val yesterdayMr = memory?.lastLearnedWordMr?.ifBlank { "आंबा" } ?: "आंबा"
        val prompt = """
            Generate today's fresh UKG lesson plan for Gauri (6 years old, Maharashtra).
            Yesterday's word to revise first (mandatory 5-minute revision): "$yesterdayEn" ($yesterdayMr).
            Include exactly 3 brand new daily words (fruits, animals, colors, birds, or daily objects) different from $yesterdayEn.
        """.trimIndent()
        val rawJson = streamJson(primaryGauriModel, fallbackGauriModel, prompt)
        val obj = JSONObject(rawJson)
        val wordsArr = obj.optJSONArray("todayWords")
        val words = if (wordsArr != null) {
            (0 until wordsArr.length()).map { idx ->
                val w = wordsArr.getJSONObject(idx)
                FlashcardWord(
                    englishWord = w.optString("englishWord"),
                    marathiMeaning = w.optString("marathiMeaning"),
                    pronunciationMr = w.optString("pronunciationMr"),
                    emoji = w.optString("emoji", "⭐"),
                    sampleSentenceEn = w.optString("sampleSentenceEn")
                )
            }
        } else {
            emptyList()
        }
        return GauriDailyPlan(
            revisionQuestionMr = obj.optString("revisionQuestionMr"),
            revisionWordEn = obj.optString("revisionWordEn", yesterdayEn),
            revisionWordMr = obj.optString("revisionWordMr", yesterdayMr),
            todayWords = words,
            mathActivityTitle = obj.optString("mathActivityTitle"),
            mathProblem = obj.optString("mathProblem"),
            mathHintMr = obj.optString("mathHintMr"),
            goodHabitMr = obj.optString("goodHabitMr"),
            spokenEnglishLine = obj.optString("spokenEnglishLine")
        )
    }

    suspend fun generateWeeklyQuiz(
        profile: StudentProfile,
        completedTopics: List<String>
    ): List<QuizQuestion> {
        val topicsStr = if (completedTopics.isEmpty()) {
            if (profile.isYoungKidMode) "Fruits, Colors, Animals, Counting, Good Habits"
            else "Solar System, Water Cycle, Chhatrapati Shivaji Maharaj, Fractions, English Vocabulary"
        } else {
            completedTopics.take(8).joinToString(", ")
        }
        val prompt = """
            Generate exactly 5 joyful multiple-choice quiz questions for ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}).
            Cover these topics: $topicsStr.
            Each question must have 4 short options and correctIndex (0..3).
        """.trimIndent()
        val rawJson = streamJson(primaryQuizModel, fallbackQuizModel, prompt)
        val arr = JSONObject(rawJson).getJSONArray("questions")
        return (0 until arr.length()).map { idx ->
            val q = arr.getJSONObject(idx)
            val optsArr = q.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            QuizQuestion(
                questionMr = q.getString("questionMr"),
                questionEn = q.optString("questionEn"),
                visualKeyword = q.optString("visualKeyword"),
                emoji = q.optString("emoji", "❓"),
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                encouragementMr = q.optString("encouragementMr", "शाब्बास!")
            )
        }
    }

    suspend fun parseTextbookChapters(
        subjectNameMr: String,
        subjectNameEn: String,
        bookName: String,
        pdfFileName: String
    ): ParsedChaptersResult {
        val prompt = """
            Subject: $subjectNameEn ($subjectNameMr)
            Custom Book Name: $bookName
            Uploaded PDF file name: $pdfFileName
            Generate a well-structured Maharashtra Board 4th Standard chapter list (7 to 10 realistic chapters in Marathi + English) matching this book, plus a short encouraging Marathi summary.
        """.trimIndent()
        val rawJson = streamJson(primaryChapterModel, fallbackChapterModel, prompt)
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("chapters")
        val chapters = (0 until arr.length()).map { arr.getString(it) }
        return ParsedChaptersResult(
            subject = subjectNameEn,
            chapters = chapters,
            summaryMr = obj.optString("summaryMr")
        )
    }

    suspend fun explainUploadedMedia(
        profile: StudentProfile,
        pageBitmap: Bitmap,
        bookTitle: String,
        subjectTag: String,
        pageNumberLabel: String,
        preferredLanguage: SpeakLanguage,
        customQuestion: String = ""
    ): TeacherResponse {
        val langName = when (preferredLanguage) {
            SpeakLanguage.MARATHI -> "Marathi (अगदी सोपी, गोड मराठी)"
            SpeakLanguage.HINDI -> "Hindi (बिल्कुल आसान, प्यारी हिंदी)"
            SpeakLanguage.ENGLISH -> "English (very simple, kid-friendly English)"
        }
        val prompt = buildString {
            appendLine("You are MY AI TEACHER, a loving teacher explaining an uploaded textbook page or image to a young child.")
            appendLine("Student context: ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}) — adapt tone to be super simple, encouraging, and crystal clear for young children.")
            appendLine("Source: $bookTitle" + if (subjectTag.isNotBlank()) " • Subject/Topic: $subjectTag" else "")
            if (pageNumberLabel.isNotBlank()) appendLine("Page: $pageNumberLabel")
            appendLine("CRITICAL: Respond strictly in $langName so a small child understands effortlessly.")
            appendLine("Read EVERY visible word, heading, diagram, picture, or math sum on this uploaded page/image and explain it step-by-step using easy everyday examples from Indian daily life.")
            appendLine("Set tvVisualType to 'lesson_summary' (or 'math_equation' if it is a math problem), fill tvBulletPoints with 3-4 super short easy takeaways, and give a fun followUpQuestion.")
            if (customQuestion.isNotBlank()) {
                appendLine("Specific question from the student: $customQuestion")
            }
        }

        val rawJson = streamJson(
            primary = primaryTeacherModel,
            fallback = fallbackTeacherModel,
            promptText = prompt,
            imageBitmap = pageBitmap
        )
        val obj = JSONObject(rawJson)
        val bulletArr = obj.optJSONArray("tvBulletPoints")
        val bullets = if (bulletArr != null) {
            (0 until bulletArr.length()).mapNotNull { bulletArr.optString(it).takeIf(String::isNotBlank) }
        } else {
            emptyList()
        }
        return TeacherResponse(
            speechText = obj.getString("speechText"),
            language = preferredLanguage,
            gesture = TeacherGesture.POINTING_TV,
            tvMedia = SmartTvMedia(
                visualType = SmartTvVisualType.UPLOADED_PAGE,
                titleEn = obj.optString("tvTitleEn", bookTitle),
                titleMr = obj.optString("tvTitleMr", bookTitle),
                subtitle = obj.optString("tvSubtitle", pageNumberLabel),
                visualKeyword = obj.optString("visualKeyword", bookTitle),
                bulletPoints = bullets,
                mathExpression = obj.optString("mathExpression"),
                emojiIcon = obj.optString("emojiIcon", "📖"),
                aiBitmap = pageBitmap
            ),
            praiseStarsEarned = obj.optInt("praiseStarsEarned", 2).coerceIn(1, 3),
            isCorrectAnswer = obj.optBoolean("isCorrectAnswer", false),
            topicCompleted = obj.optString("topicCompleted", bookTitle),
            followUpQuestion = obj.optString("followUpQuestion")
        )
    }

    suspend fun parseChaptersFromPages(
        pageBitmaps: List<Bitmap>,
        bookTitle: String,
        subjectTag: String,
        fileName: String,
        language: SpeakLanguage
    ): ParsedChaptersResult {
        val langHint = when (language) {
            SpeakLanguage.MARATHI -> "Marathi (or bilingual as printed in the book)"
            SpeakLanguage.HINDI -> "Hindi (or bilingual as printed in the book)"
            SpeakLanguage.ENGLISH -> "English"
        }
        val prompt = """
            Book Title: $bookTitle
            Subject/Tag (any subject allowed): ${subjectTag.ifBlank { "Auto-detect from pages" }}
            File Name: $fileName
            Look carefully at these uploaded pages (Table of Contents / opening pages).
            Extract the actual chapters, lessons, or major topics visible in this book in $langHint.
            If no index page is shown, infer 4 to 8 clear study topics from the visible content.
            Also write a short 1-sentence encouraging summary in $langHint.
        """.trimIndent()

        val rawJson = runWithFallback(primaryChapterModel, fallbackChapterModel) { model ->
            val buffer = StringBuilder()
            val input = content {
                pageBitmaps.forEach { bmp -> image(bmp) }
                text(prompt)
            }
            model.generateContentStream(input).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("chapters")
        val chapters = (0 until arr.length()).map { arr.getString(it) }
        return ParsedChaptersResult(
            subject = subjectTag.ifBlank { bookTitle },
            chapters = chapters,
            summaryMr = obj.optString("summaryMr")
        )
    }

    suspend fun generateSmartTvIllustration(promptText: String): Bitmap {
        val kidSafePrompt = "Bright colorful Indian children's educational textbook illustration for a classroom Smart TV screen, clean flat storybook style, no text, no watermark: $promptText"
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            imageModel.generateContent(kidSafePrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("No image was returned by the model.")
    }
}
