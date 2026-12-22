package com.example.data

import android.graphics.Bitmap

data class StudentProfile(
    val id: String,
    val displayNameMr: String,
    val displayNameEn: String,
    val gradeMr: String,
    val age: Int,
    val dailyTargetMinutes: Int,
    val avatarEmoji: String = "🧒",
    val isYoungKidMode: Boolean = false
) {
    val isPlaceholder: Boolean
        get() = id.isBlank()

    val teachingLevel: TeachingLevel
        get() = TeachingLevel.forAge(age)

    companion object {
        val EMPTY = StudentProfile(
            id = "",
            displayNameMr = "विद्यार्थी",
            displayNameEn = "Student",
            gradeMr = "वर्ग निवडा",
            age = 8,
            dailyTargetMinutes = 40,
            avatarEmoji = "🎓",
            isYoungKidMode = false
        )

        val GRADE_PRESETS: List<Pair<String, Boolean>> = listOf(
            "Nursery (बालवर्ग)" to true,
            "LKG" to true,
            "UKG (बालवर्ग)" to true,
            "इयत्ता १ ली" to true,
            "इयत्ता २ री" to false,
            "इयत्ता ३ री" to false,
            "इयत्ता ४ थी" to false,
            "इयत्ता ५ वी" to false,
            "इयत्ता ६ वी" to false,
            "इयत्ता ७ वी" to false,
            "इयत्ता ८ वी" to false,
            "इयत्ता ९ वी" to false,
            "इयत्ता १० वी" to false
        )

        val AVATAR_EMOJIS: List<String> = listOf("👧", "👦", "🧒", "👶", "🌟", "🎓", "😊", "🦋")
    }
}

enum class TeachingLevel(
    val minAge: Int,
    val maxAge: Int,
    val labelMr: String,
    val shortLabelMr: String,
    val descriptionMr: String,
    val defaultLessonPoints: Int,
    val recommendedMinutes: Int,
    val isPlayMode: Boolean
) {
    EARLY_LEARNER(
        minAge = 3,
        maxAge = 5,
        labelMr = "बालवाडी पातळी (वय ३–५)",
        shortLabelMr = "बालवाडी पातळी",
        descriptionMr = "छोटे शब्द, गोष्टी, चित्रे व खेळातून शिक्षण",
        defaultLessonPoints = 2,
        recommendedMinutes = 20,
        isPlayMode = true
    ),
    PRIMARY(
        minAge = 6,
        maxAge = 8,
        labelMr = "प्राथमिक पातळी (वय ६–८)",
        shortLabelMr = "प्राथमिक (६–८)",
        descriptionMr = "सोपी वाक्ये, घरची उदाहरणे आणि मूलभूत सराव",
        defaultLessonPoints = 3,
        recommendedMinutes = 30,
        isPlayMode = false
    ),
    UPPER_PRIMARY(
        minAge = 9,
        maxAge = 11,
        labelMr = "उच्च प्राथमिक (वय ९–११)",
        shortLabelMr = "उच्च प्राथमिक (९–११)",
        descriptionMr = "महत्त्व, व्याख्या, प्रकार, नियम व वहीतील नोंदी",
        defaultLessonPoints = 4,
        recommendedMinutes = 40,
        isPlayMode = false
    ),
    MIDDLE_SCHOOL(
        minAge = 12,
        maxAge = 14,
        labelMr = "माध्यमिक पातळी (वय १२–१४)",
        shortLabelMr = "माध्यमिक (१२–१४)",
        descriptionMr = "सखोल कारणमीमांसा, उपप्रकार व सरावात्मक प्रश्न",
        defaultLessonPoints = 5,
        recommendedMinutes = 50,
        isPlayMode = false
    ),
    HIGH_SCHOOL(
        minAge = 15,
        maxAge = 18,
        labelMr = "उच्च माध्यमिक (वय १५–१८)",
        shortLabelMr = "उच्च माध्यमिक (१५–१८)",
        descriptionMr = "परीक्षाभिमुख विश्लेषण, अपवाद, सूत्रे व बोर्ड-स्तरीय MCQ",
        defaultLessonPoints = 6,
        recommendedMinutes = 60,
        isPlayMode = false
    );

    fun aiDirective(age: Int, gradeMr: String): String = when (this) {
        EARLY_LEARNER ->
            "AGE-ADAPTIVE LEVEL (STRICT): Student is $age years old ($gradeMr — Early Learner / Playschool). Use very tiny, joyful, affectionate sentences (5-8 words each), concrete everyday toy/fruit/animal/home examples, NO heavy grammar jargon or abstract definitions. Notebook tasks should be simple drawing, tracing, or writing 1-2 easy words. MCQs must be super easy and playful."
        PRIMARY ->
            "AGE-ADAPTIVE LEVEL (STRICT): Student is $age years old ($gradeMr — Primary). Use simple warm storytelling sentences, familiar Indian home/school examples, gentle step-by-step clarity, and short 1-line notebook copy tasks. MCQs must test basic recognition and simple recall."
        UPPER_PRIMARY ->
            "AGE-ADAPTIVE LEVEL (STRICT): Student is $age years old ($gradeMr — Upper Primary). Teach clearly with structured Importance, Definition, Types, and Rules with everyday examples. Encourage neat summary notes and 3 practice sentences. MCQs should test understanding and basic application."
        MIDDLE_SCHOOL ->
            "AGE-ADAPTIVE LEVEL (STRICT): Student is $age years old ($gradeMr — Middle School). Teach at deeper conceptual depth: explain WHY and HOW mechanisms work, include sub-types, clear comparisons, formulas/grammar syntax, and structured notebook tables. MCQs should include reasoning and application questions with plausible distractors."
        HIGH_SCHOOL ->
            "AGE-ADAPTIVE LEVEL (STRICT): Student is $age years old ($gradeMr — High School / Board Exam level). Teach with academic rigor, precise terminology, complete classifications, key exceptions/edge cases, worked examples, and concise exam-revision notes. MCQs must be analytical, board-exam quality with strong distractors."
    }

    companion object {
        fun forAge(age: Int): TeachingLevel = when {
            age <= 5 -> EARLY_LEARNER
            age <= 8 -> PRIMARY
            age <= 11 -> UPPER_PRIMARY
            age <= 14 -> MIDDLE_SCHOOL
            else -> HIGH_SCHOOL
        }
    }
}

enum class TeacherGesture(val wireValue: String, val labelMr: String) {
    POINTING_TV("pointing_tv", "टीव्हीकडे दाखवत आहे"),
    SPEAKING("speaking", "समजावून सांगत आहे"),
    LISTENING("listening", "लक्ष देऊन ऐकत आहे"),
    PRAISING("praising", "शाब्बास! कौतुक करत आहे"),
    THINKING("thinking", "विचार करत आहे");

    companion object {
        fun fromWire(value: String): TeacherGesture =
            entries.firstOrNull { it.wireValue.equals(value.trim(), ignoreCase = true) } ?: SPEAKING
    }
}

enum class SmartTvVisualType(val wireValue: String) {
    DIAGRAM_SOLAR_SYSTEM("solar_system"),
    DIAGRAM_WATER_CYCLE("water_cycle"),
    DIAGRAM_PLANT_PARTS("plant_parts"),
    DIAGRAM_PHOTOSYNTHESIS("photosynthesis"),
    DIAGRAM_DAY_NIGHT("day_night"),
    HISTORY_SHIVAJI_FORT("shivaji_fort"),
    MATH_EQUATION("math_equation"),
    FLASHCARD("flashcard"),
    NOTEBOOK_REVIEW("notebook_review"),
    LESSON_SUMMARY("lesson_summary"),
    AI_IMAGE("ai_image"),
    UPLOADED_PAGE("uploaded_page");

    companion object {
        fun fromWire(value: String): SmartTvVisualType =
            entries.firstOrNull { it.wireValue.equals(value.trim(), ignoreCase = true) }
                ?: LESSON_SUMMARY
    }
}

enum class TopicBackgroundTheme(val wireValue: String) {
    CLASSROOM_WARM("classroom_warm"),
    EVAPORATION("evaporation"),
    WATER_CYCLE("water_cycle"),
    SOLAR_SYSTEM("solar_system"),
    PLANT_NATURE("plant_nature"),
    HISTORY_FORT("history_fort"),
    DAY_NIGHT("day_night"),
    MATH_BOARD("math_board"),
    FLASHCARD_PLAY("flashcard_play"),
    STORY_SKY("story_sky");

    companion object {
        fun fromWire(value: String): TopicBackgroundTheme =
            entries.firstOrNull { it.wireValue.equals(value.trim(), ignoreCase = true) }
                ?: CLASSROOM_WARM
    }
}

enum class SpeakLanguage(val code: String, val label: String) {
    MARATHI("mr-IN", "मराठी"),
    ENGLISH("en-IN", "English"),
    HINDI("hi-IN", "हिंदी")
}

data class SmartTvMedia(
    val visualType: SmartTvVisualType = SmartTvVisualType.LESSON_SUMMARY,
    val titleEn: String = "Welcome to MY AI TEACHER",
    val titleMr: String = "MY AI TEACHER वर्गात स्वागत!",
    val subtitle: String = "आज आपण काहीतरी छान आणि सोपं शिकूया.",
    val visualKeyword: String = "classroom",
    val bulletPoints: List<String> = emptyList(),
    val mathExpression: String = "",
    val emojiIcon: String = "📚",
    val imagePrompt: String = "",
    val aiBitmap: Bitmap? = null,
    val isGeneratingImage: Boolean = false,
    val imageError: String? = null,
    val backgroundTheme: TopicBackgroundTheme = TopicBackgroundTheme.CLASSROOM_WARM,
    val stageSteps: List<String> = emptyList()
)

data class GroundingSource(
    val title: String,
    val url: String
)

data class TeacherResponse(
    val speechText: String,
    val language: SpeakLanguage,
    val gesture: TeacherGesture,
    val tvMedia: SmartTvMedia,
    val praiseStarsEarned: Int,
    val topicCompleted: String,
    val followUpQuestion: String,
    val isCorrectAnswer: Boolean = false,
    val sources: List<GroundingSource> = emptyList(),
    val isDeepReasoned: Boolean = false
)

data class ChatBubble(
    val id: Long = System.nanoTime(),
    val isStudent: Boolean,
    val text: String,
    val gesture: TeacherGesture? = null,
    val followUp: String = "",
    val sources: List<GroundingSource> = emptyList()
)

data class NotebookCheckResult(
    val transcription: String,
    val overallPraiseMr: String,
    val scoreOutOf10: Int,
    val starsEarned: Int,
    val errorsAndCorrections: List<NotebookCorrection>,
    val handwritingTipsMr: List<String>,
    val tvSummaryTitle: String
)

data class NotebookCorrection(
    val original: String,
    val corrected: String,
    val explanationMr: String
)

data class QuizQuestion(
    val questionMr: String,
    val questionEn: String,
    val visualKeyword: String,
    val emoji: String,
    val options: List<String>,
    val correctIndex: Int,
    val encouragementMr: String
)

data class GauriDailyPlan(
    val revisionQuestionMr: String,
    val revisionWordEn: String,
    val revisionWordMr: String,
    val todayWords: List<FlashcardWord>,
    val mathActivityTitle: String,
    val mathProblem: String,
    val mathHintMr: String,
    val goodHabitMr: String,
    val spokenEnglishLine: String
)

data class FlashcardWord(
    val englishWord: String,
    val marathiMeaning: String,
    val pronunciationMr: String,
    val emoji: String,
    val sampleSentenceEn: String
)

data class ParsedChaptersResult(
    val subject: String,
    val chapters: List<String>,
    val summaryMr: String
)

enum class ClassroomSubject(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val emoji: String
) {
    ENGLISH("english", "English", "इंग्रजी", "📖"),
    MARATHI("marathi", "Marathi", "मराठी", "🪔"),
    HINDI("hindi", "Hindi", "हिंदी", "📝"),
    MATH("math", "Mathematics", "गणित", "🔢"),
    SCIENCE("science", "Science", "विज्ञान", "🌱"),
    HISTORY("history", "History", "इतिहास", "🏰"),
    SOCIAL_SCIENCE("social_science", "Social Science", "सामाजिक शास्त्र", "🌍")
}
