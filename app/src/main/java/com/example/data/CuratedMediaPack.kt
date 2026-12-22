package com.example.data

object CuratedMediaPack {
    data class FlashcardVisual(
        val key: String,
        val englishWord: String,
        val marathiMeaning: String,
        val emoji: String,
        val visualType: SmartTvVisualType,
        val accentColorHex: Long
    )

    val gauriFlashcards = listOf(
        FlashcardVisual("mango", "Mango", "आंबा", "🥭", SmartTvVisualType.FLASHCARD, 0xFFFF9800),
        FlashcardVisual("apple", "Apple", "सफरचंद", "🍎", SmartTvVisualType.FLASHCARD, 0xFFE53935),
        FlashcardVisual("banana", "Banana", "केळे", "🍌", SmartTvVisualType.FLASHCARD, 0xFFFBC02D),
        FlashcardVisual("orange", "Orange", "संत्रे", "🍊", SmartTvVisualType.FLASHCARD, 0xFFFB8C00),
        FlashcardVisual("grapes", "Grapes", "द्राक्षे", "🍇", SmartTvVisualType.FLASHCARD, 0xFF8E24AA),
        FlashcardVisual("peacock", "Peacock", "मोर", "🦚", SmartTvVisualType.FLASHCARD, 0xFF00897B),
        FlashcardVisual("elephant", "Elephant", "हत्ती", "🐘", SmartTvVisualType.FLASHCARD, 0xFF546E7A),
        FlashcardVisual("lion", "Lion", "सिंह", "🦁", SmartTvVisualType.FLASHCARD, 0xFFF57C00),
        FlashcardVisual("tiger", "Tiger", "वाघ", "🐯", SmartTvVisualType.FLASHCARD, 0xFFEF6C00),
        FlashcardVisual("cow", "Cow", "गाय", "🐄", SmartTvVisualType.FLASHCARD, 0xFF6D4C41),
        FlashcardVisual("parrot", "Parrot", "पोपट", "🦜", SmartTvVisualType.FLASHCARD, 0xFF43A047),
        FlashcardVisual("sun", "Sun", "सूर्य", "☀️", SmartTvVisualType.FLASHCARD, 0xFFFFB300),
        FlashcardVisual("rainbow", "Rainbow", "इंद्रधनुष्य", "🌈", SmartTvVisualType.FLASHCARD, 0xFF7E57C2),
        FlashcardVisual("lotus", "Lotus", "कमळ", "🪷", SmartTvVisualType.FLASHCARD, 0xFFEC407A),
        FlashcardVisual("milk", "Milk", "दूध", "🥛", SmartTvVisualType.FLASHCARD, 0xFF42A5F5),
        FlashcardVisual("cat", "Cat", "मांजर", "🐱", SmartTvVisualType.FLASHCARD, 0xFFFF7043),
        FlashcardVisual("dog", "Dog", "कुत्रा", "🐶", SmartTvVisualType.FLASHCARD, 0xFF8D6E63)
    )

    fun detectVisualType(keyword: String, fallback: SmartTvVisualType): SmartTvVisualType {
        val k = keyword.lowercase()
        return when {
            "photosynthesis" in k || "प्रकाशसंश्लेषण" in k || "prakash sanshleshan" in k ->
                SmartTvVisualType.DIAGRAM_PHOTOSYNTHESIS
            "day and night" in k || "day night" in k || "rotation" in k || "दिवस आणि रात्र" in k || "दिवस रात्र" in k || "पृथ्वी फिरते" in k ->
                SmartTvVisualType.DIAGRAM_DAY_NIGHT
            "solar" in k || "planet" in k || "space" in k || "सूर्यमाला" in k || "ग्रह" in k || "अंतराळ" in k || ("sun" in k && "earth" in k) ->
                SmartTvVisualType.DIAGRAM_SOLAR_SYSTEM
            "water cycle" in k || "evaporation" in k || "evaporat" in k || "vapor" in k || "rain" in k || "cloud" in k ||
                "पाणी" in k || "पाऊस" in k || "बाष्पीभवन" in k || "वाफ" in k || "ढग" in k || "bashpibhavan" in k || "paus" in k ->
                SmartTvVisualType.DIAGRAM_WATER_CYCLE
            "plant" in k || "leaf" in k || "root" in k || "flower" in k || "वनस्पती" in k || "झाड" in k || "फूल" in k || "stem" in k ->
                SmartTvVisualType.DIAGRAM_PLANT_PARTS
            "shivaji" in k || "raigad" in k || "fort" in k || "शिवाजी" in k || "रायगड" in k || "किल्ला" in k || "स्वराज्य" in k ->
                SmartTvVisualType.HISTORY_SHIVAJI_FORT
            "math" in k || "add" in k || "subtract" in k || "multiply" in k || "fraction" in k || "division" in k ||
                "गणित" in k || "बेरीज" in k || "वजाबाकी" in k || "अपूर्णांक" in k || "+" in k || "÷" in k ->
                SmartTvVisualType.MATH_EQUATION
            gauriFlashcards.any { it.key in k || it.englishWord.lowercase() in k || it.marathiMeaning in keyword } ->
                SmartTvVisualType.FLASHCARD
            else -> fallback
        }
    }

    fun detectBackgroundTheme(
        keyword: String,
        visualType: SmartTvVisualType,
        fallback: TopicBackgroundTheme = TopicBackgroundTheme.CLASSROOM_WARM
    ): TopicBackgroundTheme {
        val k = keyword.lowercase()
        return when {
            "evaporat" in k || "vapor" in k || "बाष्पीभवन" in k || "वाफ" in k || "bashpibhavan" in k ->
                TopicBackgroundTheme.EVAPORATION
            visualType == SmartTvVisualType.DIAGRAM_WATER_CYCLE ->
                TopicBackgroundTheme.WATER_CYCLE
            visualType == SmartTvVisualType.DIAGRAM_SOLAR_SYSTEM ->
                TopicBackgroundTheme.SOLAR_SYSTEM
            visualType == SmartTvVisualType.DIAGRAM_PLANT_PARTS || visualType == SmartTvVisualType.DIAGRAM_PHOTOSYNTHESIS ->
                TopicBackgroundTheme.PLANT_NATURE
            visualType == SmartTvVisualType.DIAGRAM_DAY_NIGHT ->
                TopicBackgroundTheme.DAY_NIGHT
            visualType == SmartTvVisualType.HISTORY_SHIVAJI_FORT ->
                TopicBackgroundTheme.HISTORY_FORT
            visualType == SmartTvVisualType.MATH_EQUATION ->
                TopicBackgroundTheme.MATH_BOARD
            visualType == SmartTvVisualType.FLASHCARD ->
                TopicBackgroundTheme.FLASHCARD_PLAY
            "story" in k || "गोष्ट" in k || "कथा" in k || "कविता" in k ->
                TopicBackgroundTheme.STORY_SKY
            else -> fallback
        }
    }

    fun quickTopicsFor(profile: StudentProfile): List<Pair<String, String>> = if (!profile.isYoungKidMode) {
        listOf(
            "💨 बाष्पीभवन" to "${profile.displayNameMr} (${profile.gradeMr}) ला बाष्पीभवन (Evaporation) आणि पाण्याची वाफ ढगात कशी जाते हे सोप्या मराठीत व स्मार्ट टीव्ही आकृतीसह समजावून सांगा.",
            "☀️ सूर्यमाला" to "${profile.displayNameMr} (${profile.gradeMr}) ला सूर्यमाला (Solar System) मराठीत समजावून सांगा आणि स्मार्ट टीव्हीवर आकृती दाखवा.",
            "🌧️ पाण्याचे चक्र" to "पाण्याचे चक्र (Water Cycle) सोप्या मराठीत टप्प्याटप्प्याने समजावून सांगा.",
            "🏰 शिवराय व रायगड" to "छत्रपती शिवाजी महाराज आणि रायगड किल्ल्याबद्दल मराठीत आदरपूर्वक गोष्ट सांगा.",
            "🌱 प्रकाशसंश्लेषण" to "वनस्पती आपले अन्न कसे बनवतात (प्रकाशसंश्लेषण / Photosynthesis) हे सोप्या मराठीत समजावून सांगा.",
            "🌗 दिवस आणि रात्र" to "दिवस आणि रात्र (Day and Night) कसे होतात हे पृथ्वी फिरण्याच्या उदाहरणासह मराठीत समजावून सांगा.",
            "➗ अपूर्णांक गणित" to "${profile.gradeMr} math fractions (अपूर्णांक) सोप्या उदाहरणासह मराठीत शिकवा."
        )
    } else {
        listOf(
            "🥭 Mango / आंबा" to "${profile.displayNameMr} (${profile.gradeMr}) ला Mango म्हणजे आंबा हे फळ दाखवून इंग्रजी आणि मराठीत मजेदारपणे शिकवा.",
            "🌧️ पाऊस कसा पडतो" to "${profile.displayNameMr} ला पाऊस कसा पडतो (Water Cycle) हे खूप सोप्या गोष्टीसारखे मराठीत सांगा.",
            "🐘 Elephant / हत्ती" to "${profile.displayNameMr} ला Elephant (हत्ती) या प्राण्याबद्दल फ्लॅशकार्ड दाखवून इंग्रजी व मराठीत शिकवा.",
            "🦚 Peacock / मोर" to "${profile.displayNameMr} ला Peacock (मोर) या राष्ट्रीय पक्ष्याबद्दल रंग आणि आवाज यासह शिकवा.",
            "🍎 Apple / सफरचंद" to "${profile.displayNameMr} ला Apple (सफरचंद) हे फ्लॅशकार्ड दाखवून रंग आणि उच्चार शिकवा.",
            "➕ सोपी बेरीज" to "${profile.displayNameMr} ला चित्रे/फळे वापरून 3 + 2 ची सोपी बेरीज मराठीत शिकवा.",
            "🧼 चांगल्या सवयी" to "${profile.displayNameMr} ला सकाळच्या चांगल्या सवयी (Good Habits) गोष्टीसारख्या शिकवा."
        )
    }

    fun fallbackGauriIcon(keyword: String): String {
        val k = keyword.lowercase()
        return gauriFlashcards.firstOrNull {
            it.key in k || it.englishWord.lowercase() in k || it.marathiMeaning in keyword
        }?.emoji ?: "✨"
    }
}
