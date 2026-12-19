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
    companion object {
        val ASMITA = StudentProfile(
            id = "asmita",
            displayNameMr = "अस्मिता",
            displayNameEn = "Asmita",
            gradeMr = "इयत्ता ४ थी",
            age = 10,
            dailyTargetMinutes = 45,
            avatarEmoji = "👧",
            isYoungKidMode = false
        )
        val GAURI = StudentProfile(
            id = "gauri",
            displayNameMr = "गौरी",
            displayNameEn = "Gauri",
            gradeMr = "UKG (बालवर्ग)",
            age = 6,
            dailyTargetMinutes = 25,
            avatarEmoji = "🧒",
            isYoungKidMode = true
        )
        val defaults: List<StudentProfile> = listOf(ASMITA, GAURI)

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
    val imageError: String? = null
)

data class TeacherResponse(
    val speechText: String,
    val language: SpeakLanguage,
    val gesture: TeacherGesture,
    val tvMedia: SmartTvMedia,
    val praiseStarsEarned: Int,
    val topicCompleted: String,
    val followUpQuestion: String,
    val isCorrectAnswer: Boolean = false
)

data class ChatBubble(
    val id: Long = System.nanoTime(),
    val isStudent: Boolean,
    val text: String,
    val gesture: TeacherGesture? = null,
    val followUp: String = ""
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
