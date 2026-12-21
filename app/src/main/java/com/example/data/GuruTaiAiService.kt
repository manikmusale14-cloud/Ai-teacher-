package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

private const val TAG = "GuruTaiAiService"
private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
private const val PRIMARY_MODEL = "gemini-2.5-flash"
private const val FALLBACK_MODEL = "gemini-2.0-flash"
private const val IMAGE_MODEL = "gemini-2.5-flash-image"

private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val MAX_UPLOAD_DIMENSION_PX = 1600
private const val PLACEHOLDER_API_KEY = "MY_GEMINI_API_KEY"

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
private val TRANSIENT_HTTP_CODES = setOf(429, 500, 503, 504)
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

private class GeminiApiException(
    val statusCode: Int,
    override val message: String,
    val isTransient: Boolean
) : IOException(message)

class GuruTaiAiService {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    // --- Structured JSON Schema Builders (Gemini REST OpenAPI subset) ---

    private fun schemaString(description: String? = null): JSONObject =
        JSONObject().put("type", "STRING").apply {
            if (!description.isNullOrBlank()) put("description", description)
        }

    private fun schemaInt(description: String? = null): JSONObject =
        JSONObject().put("type", "INTEGER").apply {
            if (!description.isNullOrBlank()) put("description", description)
        }

    private fun schemaBool(description: String? = null): JSONObject =
        JSONObject().put("type", "BOOLEAN").apply {
            if (!description.isNullOrBlank()) put("description", description)
        }

    private fun schemaEnum(values: List<String>, description: String? = null): JSONObject =
        JSONObject()
            .put("type", "STRING")
            .put("enum", JSONArray(values))
            .apply {
                if (!description.isNullOrBlank()) put("description", description)
            }

    private fun schemaArray(items: JSONObject, description: String? = null): JSONObject =
        JSONObject()
            .put("type", "ARRAY")
            .put("items", items)
            .apply {
                if (!description.isNullOrBlank()) put("description", description)
            }

    private fun schemaObject(
        properties: Map<String, JSONObject>,
        required: List<String> = properties.keys.toList()
    ): JSONObject {
        val propsObj = JSONObject()
        properties.forEach { (key, value) -> propsObj.put(key, value) }
        return JSONObject()
            .put("type", "OBJECT")
            .put("properties", propsObj)
            .put("required", JSONArray(required))
    }

    // --- Structured JSON Schemas ---

    private val lessonResponseSchema: JSONObject by lazy {
        schemaObject(
            properties = linkedMapOf(
                "speechText" to schemaString("Warm spoken explanation by MY AI TEACHER in natural Marathi (or requested language), concise 3-5 sentences suitable for TTS."),
                "languageCode" to schemaEnum(listOf("mr-IN", "en-IN", "hi-IN")),
                "gesture" to schemaEnum(listOf("pointing_tv", "speaking", "listening", "praising", "thinking")),
                "tvVisualType" to schemaEnum(
                    listOf(
                        "solar_system",
                        "water_cycle",
                        "plant_parts",
                        "shivaji_fort",
                        "math_equation",
                        "flashcard",
                        "lesson_summary"
                    )
                ),
                "tvTitleEn" to schemaString("Short crisp English title for the Smart TV screen"),
                "tvTitleMr" to schemaString("Short crisp Marathi title for the Smart TV screen"),
                "tvSubtitle" to schemaString("One-line Marathi/English key takeaway or pronunciation hint"),
                "visualKeyword" to schemaString("Single English keyword like mango, solar system, raigad fort, water cycle, fractions"),
                "tvBulletPoints" to schemaArray(schemaString(), "2 to 4 crisp bullet points for the Smart TV"),
                "mathExpression" to schemaString("Optional step-by-step math expression or empty string"),
                "emojiIcon" to schemaString("Single relevant emoji"),
                "imagePrompt" to schemaString("Clean kid-safe educational illustration prompt in English for optional AI TV image generation"),
                "praiseStarsEarned" to schemaInt("Stars awarded: 1 to 3"),
                "isCorrectAnswer" to schemaBool("True if praising a correct answer"),
                "topicCompleted" to schemaString("Short Marathi/English topic name completed"),
                "followUpQuestion" to schemaString("One fun interactive Marathi question to ask the child next")
            )
        )
    }

    private val notebookSchema: JSONObject by lazy {
        schemaObject(
            properties = linkedMapOf(
                "transcription" to schemaString("Transcribed handwritten text or math steps from the photo"),
                "overallPraiseMr" to schemaString("Warm encouraging Marathi feedback praising effort first"),
                "scoreOutOf10" to schemaInt("Score from 1 to 10"),
                "starsEarned" to schemaInt("Stars awarded 1 to 5"),
                "tvSummaryTitle" to schemaString("Short title shown on the Smart TV"),
                "corrections" to schemaArray(
                    schemaObject(
                        linkedMapOf(
                            "original" to schemaString(),
                            "corrected" to schemaString(),
                            "explanationMr" to schemaString()
                        )
                    ),
                    "Spelling or math errors found with gentle Marathi corrections"
                ),
                "handwritingTipsMr" to schemaArray(
                    schemaString(),
                    "2 to 4 practical handwriting improvement tips in Marathi"
                )
            )
        )
    }

    private val gauriPlanSchema: JSONObject by lazy {
        schemaObject(
            properties = linkedMapOf(
                "revisionQuestionMr" to schemaString(),
                "revisionWordEn" to schemaString(),
                "revisionWordMr" to schemaString(),
                "todayWords" to schemaArray(
                    schemaObject(
                        linkedMapOf(
                            "englishWord" to schemaString(),
                            "marathiMeaning" to schemaString(),
                            "pronunciationMr" to schemaString(),
                            "emoji" to schemaString(),
                            "sampleSentenceEn" to schemaString()
                        )
                    )
                ),
                "mathActivityTitle" to schemaString(),
                "mathProblem" to schemaString(),
                "mathHintMr" to schemaString(),
                "goodHabitMr" to schemaString(),
                "spokenEnglishLine" to schemaString()
            )
        )
    }

    private val quizSchema: JSONObject by lazy {
        schemaObject(
            properties = linkedMapOf(
                "questions" to schemaArray(
                    schemaObject(
                        linkedMapOf(
                            "questionMr" to schemaString(),
                            "questionEn" to schemaString(),
                            "visualKeyword" to schemaString(),
                            "emoji" to schemaString(),
                            "options" to schemaArray(schemaString()),
                            "correctIndex" to schemaInt(),
                            "encouragementMr" to schemaString()
                        )
                    )
                )
            )
        )
    }

    private val chapterSchema: JSONObject by lazy {
        schemaObject(
            properties = linkedMapOf(
                "chapters" to schemaArray(schemaString()),
                "summaryMr" to schemaString()
            )
        )
    }

    // --- System Prompts ---

    private val teacherSystemPrompt = """
        You are MY AI TEACHER, a warm, loving, wise Indian female school teacher in Maharashtra.
        You are teaching young students including:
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

    private val notebookSystemPrompt =
        "You are MY AI TEACHER, an encouraging Marathi school teacher reviewing a young girl's handwritten notebook photo. Be gentle, spot spelling or math errors accurately, and give practical Marathi handwriting tips."

    private val gauriPlanSystemPrompt =
        "Create a joyful daily UKG lesson plan for 6-year-old Gauri from Maharashtra, starting with a 5-minute revision of yesterday's word, 3 new English words with Marathi meanings, one fun visual math problem, a good habit, and one easy spoken English line."

    private val quizSystemPrompt =
        "Create a fun 5-question multiple-choice quiz with 4 short options each for a young Maharashtrian girl, using Marathi and English clearly with emoji visual cues."

    private val chapterSystemPrompt =
        "Extract a neat ordered list of 6 to 10 chapter titles in Marathi/English for the given Maharashtra Board textbook PDF name or sample text, plus a 1-sentence Marathi summary."

    // --- REST Client & Failover Engine ---

    private fun requireApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY.trim()
        if (key.isEmpty() || key == PLACEHOLDER_API_KEY) {
            throw IllegalStateException(
                "GEMINI_API_KEY सेट केलेली नाही. कृपया AI Studio मधील Secrets panel मध्ये तुमची GEMINI_API_KEY जोडा."
            )
        }
        return key
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        val maxSide = maxOf(width, height)
        val targetBitmap = if (maxSide > MAX_UPLOAD_DIMENSION_PX) {
            val scale = MAX_UPLOAD_DIMENSION_PX.toFloat() / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (width * scale).toInt().coerceAtLeast(1),
                (height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val output = ByteArrayOutputStream()
        return try {
            targetBitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)
            Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } finally {
            if (targetBitmap !== bitmap) {
                targetBitmap.recycle()
            }
        }
    }

    private fun extractErrorMessage(responseBody: String, statusCode: Int): String {
        return try {
            val errObj = JSONObject(responseBody).optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: "Gemini API error (HTTP $statusCode)"
        } catch (_: Exception) {
            "Gemini API error (HTTP $statusCode)"
        }
    }

    private suspend fun executeGenerateContent(
        modelName: String,
        body: JSONObject,
        apiKey: String
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = "$GEMINI_BASE_URL/$modelName:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = extractErrorMessage(raw, response.code)
                val lower = message.lowercase()
                val transient = response.code in TRANSIENT_HTTP_CODES ||
                    (response.code !in setOf(400, 401, 403, 404) &&
                        TRANSIENT_SERVER_ERROR_PHRASES.any { it in lower })
                throw GeminiApiException(response.code, message, transient)
            }
            if (raw.isBlank()) {
                throw GeminiApiException(response.code, "Empty response from Gemini API.", true)
            }
            JSONObject(raw)
        }
    }

    private suspend fun callStructuredJson(
        systemPrompt: String,
        schema: JSONObject,
        promptText: String,
        images: List<Bitmap> = emptyList(),
        maxOutputTokens: Int = 4096
    ): String {
        val apiKey = requireApiKey()
        val parts = JSONArray().apply {
            images.forEach { bmp ->
                put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", bitmapToBase64Jpeg(bmp))
                    )
                )
            }
            put(JSONObject().put("text", promptText))
        }
        val payload = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", parts)
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("responseSchema", schema)
                    .put("maxOutputTokens", maxOutputTokens)
            )

        val responseJson = runWithFallback(apiKey, payload)
        val candidates = responseJson.optJSONArray("candidates")
            ?: throw IllegalStateException("No response candidates returned by Gemini API.")
        val contentParts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw IllegalStateException("No content returned by Gemini API.")

        val textBuilder = StringBuilder()
        for (i in 0 until contentParts.length()) {
            val partText = contentParts.optJSONObject(i)?.optString("text")
            if (!partText.isNullOrEmpty()) {
                textBuilder.append(partText)
            }
        }
        val result = textBuilder.toString().trim()
        if (result.isEmpty()) {
            throw IllegalStateException("Empty JSON response returned by Gemini API.")
        }
        return result
    }

    private suspend fun runWithFallback(apiKey: String, payload: JSONObject): JSONObject {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                executeGenerateContent(PRIMARY_MODEL, payload, apiKey)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            Log.w(TAG, "Primary model socket timeout; falling back", e)
        } catch (e: GeminiApiException) {
            if (!e.isTransient) throw e
            Log.w(TAG, "Primary model hit transient HTTP ${e.statusCode}; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            executeGenerateContent(FALLBACK_MODEL, payload, apiKey)
        }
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

        val rawJson = callStructuredJson(
            systemPrompt = teacherSystemPrompt,
            schema = lessonResponseSchema,
            promptText = contextBlock,
            maxOutputTokens = 4096
        )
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
        val rawJson = callStructuredJson(
            systemPrompt = notebookSystemPrompt,
            schema = notebookSchema,
            promptText = prompt,
            images = listOf(bitmap),
            maxOutputTokens = 4096
        )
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
        val rawJson = callStructuredJson(
            systemPrompt = gauriPlanSystemPrompt,
            schema = gauriPlanSchema,
            promptText = prompt,
            maxOutputTokens = 4096
        )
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
        val rawJson = callStructuredJson(
            systemPrompt = quizSystemPrompt,
            schema = quizSchema,
            promptText = prompt,
            maxOutputTokens = 8192
        )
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
            Generate a well-structured Maharashtra Board chapter list (7 to 10 realistic chapters in Marathi + English) matching this book, plus a short encouraging Marathi summary.
        """.trimIndent()
        val rawJson = callStructuredJson(
            systemPrompt = chapterSystemPrompt,
            schema = chapterSchema,
            promptText = prompt,
            maxOutputTokens = 4096
        )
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

        val rawJson = callStructuredJson(
            systemPrompt = teacherSystemPrompt,
            schema = lessonResponseSchema,
            promptText = prompt,
            images = listOf(pageBitmap),
            maxOutputTokens = 4096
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

        val rawJson = callStructuredJson(
            systemPrompt = chapterSystemPrompt,
            schema = chapterSchema,
            promptText = prompt,
            images = pageBitmaps,
            maxOutputTokens = 4096
        )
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
        val apiKey = requireApiKey()
        val kidSafePrompt =
            "Bright colorful Indian children's educational textbook illustration for a classroom Smart TV screen, clean flat storybook style, 16:9 widescreen, no text, no watermark: $promptText"

        val payload = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", kidSafePrompt)))
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseModalities", JSONArray().put("IMAGE").put("TEXT"))
            )

        val responseJson = withTimeout(IMAGE_TIMEOUT_MS) {
            executeGenerateContent(IMAGE_MODEL, payload, apiKey)
        }
        val parts = responseJson.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw IllegalStateException("No image was returned by Gemini API.")

        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
            val base64 = inlineData?.optString("data").orEmpty()
            if (base64.isNotBlank()) {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (decoded != null) return decoded
            }
        }
        throw IllegalStateException("No image was returned by Gemini API.")
    }
}
