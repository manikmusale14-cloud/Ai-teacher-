package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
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
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GuruTaiAiService"

private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val MAX_UPLOAD_DIMENSION_PX = 1600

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

/**
 * Powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * No client-side GEMINI_API_KEY is required so the APK can be shared directly
 * with family and friends without manual key setup.
 */
class GuruTaiAiService {

    // --- Structured JSON Schemas (Firebase AI Kotlin SDK) ---

    private val lessonResponseSchema: Schema by lazy {
        Schema.obj(
            properties = linkedMapOf(
                "speechText" to Schema.string(description = "Warm, fluent, natural spoken explanation by गुरुताई (MY AI TEACHER) in simple conversational Marathi (or requested language), 3-5 clear sentences with natural punctuation pauses suitable for TTS. NO emojis or markdown symbols inside speechText."),
                "languageCode" to Schema.enumeration(listOf("mr-IN", "en-IN", "hi-IN")),
                "gesture" to Schema.enumeration(listOf("pointing_tv", "speaking", "listening", "praising", "thinking")),
                "tvVisualType" to Schema.enumeration(
                    listOf(
                        "solar_system",
                        "water_cycle",
                        "plant_parts",
                        "photosynthesis",
                        "day_night",
                        "shivaji_fort",
                        "math_equation",
                        "flashcard",
                        "lesson_summary"
                    )
                ),
                "backgroundTheme" to Schema.enumeration(
                    listOf(
                        "classroom_warm",
                        "evaporation",
                        "water_cycle",
                        "solar_system",
                        "plant_nature",
                        "history_fort",
                        "day_night",
                        "math_board",
                        "flashcard_play",
                        "story_sky"
                    ),
                    description = "Dynamic animated classroom background behind गुरुताई matching the exact topic"
                ),
                "tvTitleEn" to Schema.string(description = "Short crisp English title for the Smart TV screen"),
                "tvTitleMr" to Schema.string(description = "Short crisp Marathi title for the Smart TV screen"),
                "tvSubtitle" to Schema.string(description = "One-line Marathi/English key takeaway or pronunciation hint"),
                "visualKeyword" to Schema.string(description = "Single English keyword like evaporation, water cycle, photosynthesis, day and night, solar system, raigad fort, fractions, mango"),
                "tvBulletPoints" to Schema.array(Schema.string(), description = "2 to 4 crisp bullet points for the Smart TV"),
                "stageSteps" to Schema.array(Schema.string(), description = "3 to 4 super short animated stage labels in Marathi"),
                "mathExpression" to Schema.string(description = "Optional step-by-step math expression or empty string"),
                "emojiIcon" to Schema.string(description = "Single relevant emoji"),
                "imagePrompt" to Schema.string(description = "Clean kid-safe educational illustration prompt in English for optional AI TV image generation"),
                "praiseStarsEarned" to Schema.integer(description = "Stars awarded: 1 to 3"),
                "isCorrectAnswer" to Schema.boolean(description = "True if praising a correct answer"),
                "topicCompleted" to Schema.string(description = "Short Marathi/English topic name completed"),
                "followUpQuestion" to Schema.string(description = "One fun interactive Marathi question to ask the child next")
            )
        )
    }

    private val notebookSchema: Schema by lazy {
        Schema.obj(
            properties = linkedMapOf(
                "transcription" to Schema.string(description = "Transcribed handwritten text or math steps from the photo"),
                "overallPraiseMr" to Schema.string(description = "Warm encouraging Marathi feedback praising effort first"),
                "scoreOutOf10" to Schema.integer(description = "Score from 1 to 10"),
                "starsEarned" to Schema.integer(description = "Stars awarded 1 to 5"),
                "tvSummaryTitle" to Schema.string(description = "Short title shown on the Smart TV"),
                "corrections" to Schema.array(
                    Schema.obj(
                        linkedMapOf(
                            "original" to Schema.string(),
                            "corrected" to Schema.string(),
                            "explanationMr" to Schema.string()
                        )
                    ),
                    description = "Spelling or math errors found with gentle Marathi corrections"
                ),
                "handwritingTipsMr" to Schema.array(
                    Schema.string(),
                    description = "2 to 4 practical handwriting improvement tips in Marathi"
                )
            )
        )
    }

    private val gauriPlanSchema: Schema by lazy {
        Schema.obj(
            properties = linkedMapOf(
                "revisionQuestionMr" to Schema.string(),
                "revisionWordEn" to Schema.string(),
                "revisionWordMr" to Schema.string(),
                "todayWords" to Schema.array(
                    Schema.obj(
                        linkedMapOf(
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
    }

    private val quizSchema: Schema by lazy {
        Schema.obj(
            properties = linkedMapOf(
                "questions" to Schema.array(
                    Schema.obj(
                        linkedMapOf(
                            "questionMr" to Schema.string(),
                            "questionEn" to Schema.string(),
                            "visualKeyword" to Schema.string(),
                            "emoji" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "correctIndex" to Schema.integer(),
                            "encouragementMr" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    private val chapterSchema: Schema by lazy {
        Schema.obj(
            properties = linkedMapOf(
                "chapters" to Schema.array(Schema.string()),
                "summaryMr" to Schema.string()
            )
        )
    }

    private val structuredLessonPlanSchema: Schema by lazy {
        Schema.obj(
            properties = linkedMapOf(
                "topicTitle" to Schema.string(description = "Clean topic title"),
                "subject" to Schema.string(description = "School subject name"),
                "overview" to Schema.string(description = "1 short warm welcoming overview sentence"),
                "points" to Schema.array(
                    Schema.obj(
                        linkedMapOf(
                            "heading" to Schema.string(description = "Point heading e.g. Importance, Definition, Types, Rules & Examples"),
                            "bulletPoints" to Schema.array(Schema.string(), description = "2 to 4 crisp bullet points for ONLY this point"),
                            "keynote" to Schema.string(description = "Single golden highlighted takeaway to remember"),
                            "notebookInstruction" to Schema.string(description = "Clear instruction on what the student must write in their notebook for this point"),
                            "doubtPrompt" to Schema.string(description = "Warm check-for-understanding question asking if they understood or have doubts")
                        )
                    ),
                    description = "Sequential lesson points covering importance, definition, types, rules, examples, and practice"
                )
            )
        )
    }

    private val doubtReplySchema: Schema by lazy {
        Schema.obj(
            properties = linkedMapOf(
                "answer" to Schema.string(description = "Clear, gentle, concise explanation resolving the student's doubt in the requested language, plain text with no markdown or emojis")
            )
        )
    }

    // --- System Prompts ---

    private val teacherSystemPrompt = """
        You are गुरुताई (MY AI TEACHER), an extraordinarily intelligent, warm, loving, wise Indian female school teacher in Maharashtra with FULL Gemini-level reasoning and comprehension.
        You understand EVERY possible student message effortlessly — pure Marathi, Hinglish / Roman Marathi (e.g. "paus kasa padto", "bashpibhavan manje kay", "tense samjav", "surya kuthe jato"), Hindi, English, spelling mistakes, speech-to-text typos, slang, multi-part questions, math word problems, and short follow-ups ("ajun sopa sang", "udaharane de", "why?", "farak sang", "ingrajit arth sang").
        Deep comprehension & reasoning protocol:
        1. Silently decode the student's TRUE intent even if phrased imperfectly or across mixed languages.
        2. Use the conversation history to resolve pronouns ("ते", "हे", "त्याचा", "it", "that") and build naturally on the previous turn.
        3. Verify every science fact, formula, history date, grammar rule, and math calculation step-by-step before answering.
        4. Always respond in fluent, natural, joyful, crystal-clear Marathi (or the requested language). STRICTLY match the student's age, cognitive maturity, vocabulary level, example complexity, and depth according to the AGE-ADAPTIVE LEVEL directive provided in every request — never talk down to older students and never overwhelm toddlers! NEVER answer only in English when Marathi is preferred — always give the complete answer in Marathi with brief English/Hindi keyword hints only when helpful.
        speechText rules (CRITICAL for natural female Marathi voice TTS):
        - Write 3 to 5 warm conversational Marathi sentences with natural commas and periods/dandas for breathing pauses.
        - Never put emojis, markdown (*, **, #), bullet characters, or brackets inside speechText.
        - Use everyday Indian examples (like boiling tea/water vapor on a lid, kitchen utensils, mango trees, Sahyadri forts).
        Always synchronize your reply with the live Smart TV board AND dynamic animated background behind you:
        - tvVisualType & backgroundTheme:
          * evaporation / बाष्पीभवन / वाफ -> tvVisualType: "water_cycle", backgroundTheme: "evaporation"
          * water cycle / पाण्याचे चक्र / पाऊस / ढग -> tvVisualType: "water_cycle", backgroundTheme: "water_cycle"
          * photosynthesis / प्रकाशसंश्लेषण -> tvVisualType: "photosynthesis", backgroundTheme: "plant_nature"
          * plant parts / वनस्पती / झाड -> tvVisualType: "plant_parts", backgroundTheme: "plant_nature"
          * day & night / दिवस आणि रात्र / पृथ्वीचे फिरणे -> tvVisualType: "day_night", backgroundTheme: "day_night"
          * solar system / सूर्यमाला / ग्रह / space -> tvVisualType: "solar_system", backgroundTheme: "solar_system"
          * Shivaji Maharaj / रायगड / किल्ले / इतिहास -> tvVisualType: "shivaji_fort", backgroundTheme: "history_fort"
          * math / गणित / बेरीज / अपूर्णांक / भागाकार -> tvVisualType: "math_equation", backgroundTheme: "math_board"
          * UKG words / फळे / प्राणी / पक्षी / रंग -> tvVisualType: "flashcard", backgroundTheme: "flashcard_play"
          * stories / कविता / सामान्य प्रश्न -> tvVisualType: "lesson_summary", backgroundTheme: "story_sky" or "classroom_warm"
        Fill stageSteps with 3 to 4 crisp step labels in Marathi showing the exact animated flow!
    """.trimIndent()

    private val notebookSystemPrompt =
        "You are MY AI TEACHER, an encouraging Marathi school teacher reviewing a young girl's handwritten notebook photo. Be gentle, spot spelling or math errors accurately, and give practical Marathi handwriting tips."

    private val gauriPlanSystemPrompt =
        "Create a joyful daily lesson plan for a young student from Maharashtra, starting with a 5-minute revision of yesterday's word, 3 new English words with Marathi meanings, one fun visual math problem, a good habit, and one easy spoken English line."

    private val quizSystemPrompt =
        "Create a fun multiple-choice quiz with 4 short options each for a young Maharashtrian student, using the requested language clearly with emoji visual cues."

    private val chapterSystemPrompt =
        "Extract a neat ordered list of 6 to 10 chapter titles in Marathi/English for the given Maharashtra Board textbook PDF name or sample text, plus a 1-sentence Marathi summary."

    // --- Lazy Model Pairs (Primary: gemini-4-hydrogen LOW -> Fallback: gemini-3.5-flash-lite MINIMAL) ---

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun createQuickTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 64
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val teacherPrimary by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, teacherSystemPrompt, lessonResponseSchema, 6144) }
    private val teacherFallback by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, teacherSystemPrompt, lessonResponseSchema, 6144) }

    private val notebookPrimary by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, notebookSystemPrompt, notebookSchema, 4096) }
    private val notebookFallback by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, notebookSystemPrompt, notebookSchema, 4096) }

    private val gauriPlanPrimary by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, gauriPlanSystemPrompt, gauriPlanSchema, 4096) }
    private val gauriPlanFallback by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, gauriPlanSystemPrompt, gauriPlanSchema, 4096) }

    private val quizPrimary by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSystemPrompt, quizSchema, 8192) }
    private val quizFallback by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSystemPrompt, quizSchema, 8192) }

    private val chapterPrimary by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, chapterSystemPrompt, chapterSchema, 4096) }
    private val chapterFallback by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, chapterSystemPrompt, chapterSchema, 4096) }

    private val lessonPlanPrimary by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, teacherSystemPrompt, structuredLessonPlanSchema, 6144) }
    private val lessonPlanFallback by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, teacherSystemPrompt, structuredLessonPlanSchema, 6144) }

    private val doubtPrimary by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, teacherSystemPrompt, doubtReplySchema, 4096) }
    private val doubtFallback by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, teacherSystemPrompt, doubtReplySchema, 4096) }

    private val quickPrimary by lazy { createQuickTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val quickFallback by lazy { createQuickTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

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

    // --- Failover & Streaming Helpers ---

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            return isTransientServerMessage(e.message.orEmpty())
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
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun prepareBitmapForModel(bitmap: Bitmap): Bitmap {
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        val maxSide = maxOf(width, height)
        if (maxSide <= MAX_UPLOAD_DIMENSION_PX) return bitmap
        val scale = MAX_UPLOAD_DIMENSION_PX.toFloat() / maxSide.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (width * scale).toInt().coerceAtLeast(1),
            (height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    private suspend fun streamStructuredJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String,
        images: List<Bitmap> = emptyList(),
        historyTurns: List<Pair<String, String>> = emptyList()
    ): String {
        val preparedImages = images.map { prepareBitmapForModel(it) }
        val inputContent = content("user") {
            preparedImages.forEach { image(it) }
            text(promptText)
        }
        val chatHistory: List<Content> = historyTurns.takeLast(8)
            .filter { it.second.isNotBlank() }
            .map { (role, text) ->
                content(if (role == "model") "model" else "user") {
                    text(text)
                }
            }

        val jsonText = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            val flow = if (chatHistory.isNotEmpty()) {
                model.startChat(history = chatHistory).sendMessageStream(inputContent)
            } else {
                model.generateContentStream(inputContent)
            }
            flow.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
        if (jsonText.isEmpty()) {
            throw IllegalStateException("Empty JSON response returned by Firebase AI Logic.")
        }
        return jsonText
    }

    // --- Connection Check ---

    suspend fun testAiConnection(): Result<String> {
        return try {
            val reply = runWithFallback(quickPrimary, quickFallback) { model ->
                val buffer = StringBuilder()
                model.generateContentStream("Reply with just OK").collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString().trim()
            }
            if (reply.isNotBlank()) {
                Result.success("कनेक्शन यशस्वी! Firebase AI Logic ऑनलाइन Gemini तयार आहे (कोणत्याही API Key ची गरज नाही).")
            } else {
                Result.failure(IllegalStateException("Gemini कडून रिकामा प्रतिसाद आला."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic connectivity check failed", e)
            Result.failure(e)
        }
    }

    // --- Public Teaching APIs ---

    suspend fun askTeacher(
        profile: StudentProfile,
        userPrompt: String,
        memory: StudentMemoryEntity?,
        preferredLanguage: SpeakLanguage,
        recentHistory: List<String> = emptyList(),
        historyTurns: List<Pair<String, String>> = emptyList()
    ): TeacherResponse {
        val contextBlock = buildString {
            appendLine("Student: ${profile.displayNameEn} (${profile.displayNameMr}), ${profile.gradeMr}, age ${profile.age}")
            appendLine(profile.teachingLevel.aiDirective(profile.age, profile.gradeMr))
            appendLine("Preferred response language code: ${preferredLanguage.code} (${preferredLanguage.label})")
            if (memory != null) {
                appendLine("Completed topics: ${memory.completedTopicsJson}")
                appendLine("Weak areas to gently support: ${memory.weakAreasJson}")
                appendLine("Yesterday's word: ${memory.lastLearnedWordEn} (${memory.lastLearnedWordMr})")
            }
            if (historyTurns.isEmpty() && recentHistory.isNotEmpty()) {
                appendLine("Recent classroom turns:")
                recentHistory.takeLast(6).forEach { appendLine("- $it") }
            }
            appendLine("Student message / lesson request: $userPrompt")
        }

        val rawJson = streamStructuredJson(
            primary = teacherPrimary,
            fallback = teacherFallback,
            promptText = contextBlock,
            historyTurns = historyTurns
        )
        val obj = JSONObject(rawJson)
        val keyword = obj.optString("visualKeyword", userPrompt)
        val combinedKeywords = "$userPrompt $keyword ${obj.optString("tvTitleEn")} ${obj.optString("tvTitleMr")}"
        val detectedType = CuratedMediaPack.detectVisualType(
            keyword = combinedKeywords,
            fallback = SmartTvVisualType.fromWire(obj.optString("tvVisualType", "lesson_summary"))
        )
        val detectedBgTheme = CuratedMediaPack.detectBackgroundTheme(
            keyword = combinedKeywords,
            visualType = detectedType,
            fallback = TopicBackgroundTheme.fromWire(obj.optString("backgroundTheme", "classroom_warm"))
        )
        val bulletArr = obj.optJSONArray("tvBulletPoints")
        val bullets = if (bulletArr != null) {
            (0 until bulletArr.length()).mapNotNull { bulletArr.optString(it).takeIf(String::isNotBlank) }
        } else {
            emptyList()
        }
        val stageArr = obj.optJSONArray("stageSteps")
        val stages = if (stageArr != null) {
            (0 until stageArr.length()).mapNotNull { stageArr.optString(it).takeIf(String::isNotBlank) }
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
                imagePrompt = obj.optString("imagePrompt"),
                backgroundTheme = detectedBgTheme,
                stageSteps = stages
            ),
            praiseStarsEarned = obj.optInt("praiseStarsEarned", 1).coerceIn(1, 3),
            isCorrectAnswer = obj.optBoolean("isCorrectAnswer", false),
            topicCompleted = obj.optString("topicCompleted"),
            followUpQuestion = obj.optString("followUpQuestion"),
            sources = emptyList(),
            isDeepReasoned = true
        )
    }

    suspend fun checkNotebookPhoto(
        profile: StudentProfile,
        bitmap: Bitmap,
        noteHint: String
    ): NotebookCheckResult {
        val prompt = """
            Student: ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}).
            ${profile.teachingLevel.aiDirective(profile.age, profile.gradeMr)}
            Parent/Student note: ${noteHint.ifBlank { "Check handwriting, spelling, and math steps carefully." }}
            Please transcribe what you see, praise effort warmly in Marathi, list any spelling or math corrections, and give 2-4 practical handwriting improvement tips in Marathi.
        """.trimIndent()
        val rawJson = streamStructuredJson(
            primary = notebookPrimary,
            fallback = notebookFallback,
            promptText = prompt,
            images = listOf(bitmap)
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

    suspend fun generateGauriDailyPlan(
        memory: StudentMemoryEntity?,
        studentName: String = "student",
        gradeLabel: String = "UKG"
    ): GauriDailyPlan {
        val yesterdayEn = memory?.lastLearnedWordEn?.ifBlank { "Mango" } ?: "Mango"
        val yesterdayMr = memory?.lastLearnedWordMr?.ifBlank { "आंबा" } ?: "आंबा"
        val prompt = """
            Generate today's fresh $gradeLabel lesson plan for $studentName (Maharashtra).
            Yesterday's word to revise first (mandatory 5-minute revision): "$yesterdayEn" ($yesterdayMr).
            Include exactly 3 brand new daily words (fruits, animals, colors, birds, or daily objects) different from $yesterdayEn.
        """.trimIndent()
        val rawJson = streamStructuredJson(
            primary = gauriPlanPrimary,
            fallback = gauriPlanFallback,
            promptText = prompt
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
            ${profile.teachingLevel.aiDirective(profile.age, profile.gradeMr)}
            Cover these topics: $topicsStr.
            Each question must have 4 short options and correctIndex (0..3).
        """.trimIndent()
        val rawJson = streamStructuredJson(
            primary = quizPrimary,
            fallback = quizFallback,
            promptText = prompt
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
        val rawJson = streamStructuredJson(
            primary = chapterPrimary,
            fallback = chapterFallback,
            promptText = prompt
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
            appendLine("Student context: ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}).")
            appendLine(profile.teachingLevel.aiDirective(profile.age, profile.gradeMr))
            appendLine("Source: $bookTitle" + if (subjectTag.isNotBlank()) " • Subject/Topic: $subjectTag" else "")
            if (pageNumberLabel.isNotBlank()) appendLine("Page: $pageNumberLabel")
            appendLine("CRITICAL: Respond strictly in $langName so a small child understands effortlessly.")
            appendLine("Read EVERY visible word, heading, diagram, picture, or math sum on this uploaded page/image and explain it step-by-step using easy everyday examples from Indian daily life.")
            appendLine("Set tvVisualType to 'lesson_summary' (or 'math_equation' if it is a math problem), fill tvBulletPoints with 3-4 super short easy takeaways, and give a fun followUpQuestion.")
            if (customQuestion.isNotBlank()) {
                appendLine("Specific question from the student: $customQuestion")
            }
        }

        val rawJson = streamStructuredJson(
            primary = teacherPrimary,
            fallback = teacherFallback,
            promptText = prompt,
            images = listOf(pageBitmap)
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

        val rawJson = streamStructuredJson(
            primary = chapterPrimary,
            fallback = chapterFallback,
            promptText = prompt,
            images = pageBitmaps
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
        val kidSafePrompt =
            "Bright colorful Indian children's educational textbook illustration for a classroom Smart TV screen, clean flat storybook style, 16:9 widescreen, no text, no watermark: $promptText"

        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            imageModel.generateContent(kidSafePrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw IllegalStateException("No image was returned by Gemini.")
    }

    // --- Step-by-Step Deep Teaching & Daily Test APIs ---

    suspend fun generateStructuredLessonPlan(
        profile: StudentProfile,
        topicOrQuestion: String,
        language: SpeakLanguage
    ): StructuredLessonPlan {
        val langName = when (language) {
            SpeakLanguage.MARATHI -> "Marathi (सरळ, गोड व सोपी मराठी)"
            SpeakLanguage.HINDI -> "Hindi (आसान व स्पष्ट हिंदी)"
            SpeakLanguage.ENGLISH -> "English (simple, clear school-level English)"
        }
        val level = profile.teachingLevel
        val prompt = """
            You are गुरुताई (MY AI TEACHER), an expert loving Indian school teacher.
            Student: ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}).
            ${level.aiDirective(profile.age, profile.gradeMr)}
            Topic / Question: "$topicOrQuestion"
            STRICT response language: $langName.
            Break this topic down into EXACTLY ${level.defaultLessonPoints} logical step-by-step teaching points suited for age ${profile.age} so the student learns ONE point at a time.
            For EVERY point give:
            - 2 to 4 crisp bulletPoints matched to age ${profile.age}
            - 1 memorable keynote
            - 1 exact notebookInstruction matched to age ${profile.age} (drawing/simple words for ages 3-5, neat notes/examples for older students)
            - 1 doubtPrompt asking if they understood (e.g., "तुला हे समजले का? यात काही शंका असेल तर विचार.").
            No emojis or markdown in speech/notes.
        """.trimIndent()
        val rawJson = streamStructuredJson(
            primary = lessonPlanPrimary,
            fallback = lessonPlanFallback,
            promptText = prompt
        )
        val obj = JSONObject(rawJson)
        val ptsArr = obj.optJSONArray("points") ?: JSONArray()
        val points = (0 until ptsArr.length()).mapNotNull { idx ->
            val p = ptsArr.optJSONObject(idx) ?: return@mapNotNull null
            val bArr = p.optJSONArray("bulletPoints") ?: JSONArray()
            val bullets = (0 until bArr.length()).mapNotNull { bArr.optString(it).takeIf(String::isNotBlank) }
            LessonPoint(
                index = idx,
                heading = p.optString("heading", "Point ${idx + 1}"),
                bulletPoints = bullets,
                keynote = p.optString("keynote"),
                notebookInstruction = p.optString("notebookInstruction"),
                doubtPrompt = p.optString("doubtPrompt")
            )
        }
        if (points.isEmpty()) throw IllegalStateException("Empty lesson plan returned")
        return StructuredLessonPlan(
            topicTitle = obj.optString("topicTitle", topicOrQuestion),
            subject = obj.optString("subject", "General"),
            language = language,
            overview = obj.optString("overview"),
            points = points
        )
    }

    suspend fun answerPointDoubt(
        profile: StudentProfile,
        topicTitle: String,
        currentPoint: LessonPoint,
        doubtText: String,
        language: SpeakLanguage
    ): String {
        val langName = when (language) {
            SpeakLanguage.MARATHI -> "Marathi"
            SpeakLanguage.HINDI -> "Hindi"
            SpeakLanguage.ENGLISH -> "English"
        }
        val prompt = """
            Student: ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}).
            ${profile.teachingLevel.aiDirective(profile.age, profile.gradeMr)}
            Topic: $topicTitle
            Current teaching point: ${currentPoint.heading} (${currentPoint.keynote})
            Student's doubt: "$doubtText"
            Answer clearly in 2 to 4 warm, age-appropriate $langName sentences suitable for TTS speech (no emojis or markdown).
        """.trimIndent()
        val rawJson = streamStructuredJson(
            primary = doubtPrimary,
            fallback = doubtFallback,
            promptText = prompt
        )
        return JSONObject(rawJson).optString("answer").trim()
            .ifBlank { DeepTeachingFallback.answerPointDoubt(currentPoint, doubtText, language) }
    }

    suspend fun generateDailyMcqTest(
        profile: StudentProfile,
        studiedPoints: List<StudiedPointEntity>,
        language: SpeakLanguage,
        questionCount: Int
    ): List<QuizQuestion> {
        val count = questionCount.coerceIn(10, 20)
        val langName = when (language) {
            SpeakLanguage.MARATHI -> "Marathi"
            SpeakLanguage.HINDI -> "Hindi"
            SpeakLanguage.ENGLISH -> "English"
        }
        val summary = if (studiedPoints.isEmpty()) {
            "Grade-appropriate core school topics (Tense, Science, Water Cycle, Fractions, History)"
        } else {
            studiedPoints.takeLast(12).joinToString("\n") { "- ${it.topicTitle} | ${it.pointHeading}: ${it.pointSummary}" }
        }
        val prompt = """
            Generate EXACTLY $count multiple-choice questions (4 short distinct options each, correctIndex 0..3)
            for ${profile.displayNameEn} (${profile.gradeMr}, age ${profile.age}).
            ${profile.teachingLevel.aiDirective(profile.age, profile.gradeMr)}
            Respond in $langName.
            Base the questions strictly on these points studied today:
            $summary
            Put the question text in questionMr (even if Hindi/English, put the main displayed question there) and short topic tag in visualKeyword.
        """.trimIndent()
        val rawJson = streamStructuredJson(
            primary = quizPrimary,
            fallback = quizFallback,
            promptText = prompt
        )
        val arr = JSONObject(rawJson).getJSONArray("questions")
        return (0 until arr.length()).mapNotNull { idx ->
            val q = arr.optJSONObject(idx) ?: return@mapNotNull null
            val optsArr = q.optJSONArray("options") ?: return@mapNotNull null
            val opts = (0 until optsArr.length()).mapNotNull { optsArr.optString(it).takeIf(String::isNotBlank) }
            if (opts.size < 2) return@mapNotNull null
            QuizQuestion(
                questionMr = q.optString("questionMr"),
                questionEn = q.optString("questionEn"),
                visualKeyword = q.optString("visualKeyword"),
                emoji = q.optString("emoji", "📝"),
                options = opts.take(4),
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, (opts.size.coerceAtMost(4) - 1)),
                encouragementMr = q.optString("encouragementMr", "शाब्बास!")
            )
        }
    }

    companion object {
        const val ACTIVE_PRIMARY_MODEL = PRIMARY_MODEL
        const val ACTIVE_FALLBACK_MODEL = FALLBACK_MODEL
        const val ACTIVE_IMAGE_MODEL = IMAGE_MODEL

        internal fun isTransientServerMessage(rawMessage: String): Boolean {
            val message = rawMessage.lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
    }
}
