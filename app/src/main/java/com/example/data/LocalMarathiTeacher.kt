package com.example.data

import java.util.Locale

/**
 * Built-in Marathi teaching engine ensuring गुरुताई (MY AI TEACHER) ALWAYS shows
 * a rich, accurate Marathi explanation with synced Smart TV diagram, animated background,
 * stage steps, and follow-up question even when offline or when GEMINI_API_KEY is not configured.
 */
object LocalMarathiTeacher {

    fun buildTeacherResponse(
        profile: StudentProfile,
        userPrompt: String,
        previousTopic: String = "",
        previousSpeech: String = ""
    ): TeacherResponse {
        val raw = userPrompt.trim()
        val lower = raw.lowercase(Locale.ROOT)
        val studentPrefix = if (profile.isPlaceholder || profile.displayNameMr.isBlank()) {
            "बाळा"
        } else {
            profile.displayNameMr
        }
        val isYoung = profile.isYoungKidMode || profile.teachingLevel == TeachingLevel.EARLY_LEARNER
        val levelNote = when (profile.teachingLevel) {
            TeachingLevel.EARLY_LEARNER -> "हा मुद्दा अगदी खेळत-खेळत लक्षात ठेव बाळा."
            TeachingLevel.PRIMARY -> "हे घरातल्या सोप्या उदाहरणावरून सहज लक्षात राहते."
            TeachingLevel.UPPER_PRIMARY -> "हे मुख्य मुद्दे वहीत नीट लिहून ठेव."
            TeachingLevel.MIDDLE_SCHOOL -> "यामागील कारण आणि उपप्रकारही तपासून बघ."
            TeachingLevel.HIGH_SCHOOL -> "परीक्षेच्या दृष्टीने व्याख्या, तत्त्व व अपवाद लक्षात ठेव."
        }

        // Smart follow-up resolution using previous classroom turn
        val isFollowUp = previousTopic.isNotBlank() && containsAny(
            lower,
            "अजून सोप", "सोपं सांग", "पुन्हा सांग", "नाही समज", "उदाहरण", "इंग्रजीत", "का होते", "कारण",
            "ajun", "sopa", "punha", "nahi samaj", "udaharan", "example", "simpler", "explain again", "why", "meaning"
        )
        if (isFollowUp) {
            val followSpeech = when {
                containsAny(lower, "उदाहरण", "udaharan", "example") ->
                    "नक्कीच $studentPrefix! '$previousTopic' चे रोजच्या जीवनातील सोपे उदाहरण बघ: घरातील किंवा शाळेतील गोष्टींशी जोडल्यावर हे लगेच लक्षात राहते. $levelNote"
                containsAny(lower, "इंग्रजीत", "english", "ingrajit", "meaning") ->
                    "छान विचारलंस $studentPrefix! '$previousTopic' याचा अर्थ इंग्रजीत समजून घेताना त्याचे मुख्य नाव आणि एक छोटे इंग्रजी वाक्य एकत्र लक्षात ठेव."
                else ->
                    "काही हरकत नाही $studentPrefix, मी '$previousTopic' अगदी सोप्या शब्दांत पुन्हा सांगते. आधी मुख्य मुद्दा एकदा नीट ऐक: ${previousSpeech.substringBefore(".").take(120)}. $levelNote"
            }
            return TeacherResponse(
                speechText = followSpeech,
                language = SpeakLanguage.MARATHI,
                gesture = TeacherGesture.SPEAKING,
                tvMedia = SmartTvMedia(
                    visualType = SmartTvVisualType.LESSON_SUMMARY,
                    titleEn = previousTopic,
                    titleMr = "$previousTopic — सोपे स्पष्टीकरण",
                    subtitle = "तुझ्या प्रश्नानुसार पुन्हा समजावले",
                    visualKeyword = previousTopic,
                    bulletPoints = listOf(
                        "विषय: $previousTopic",
                        "मुख्य कल्पना छोट्या टप्प्यांत समजून घे",
                        "वहीत १ सोपे उदाहरण लिहून ठेव"
                    ),
                    emojiIcon = "💡",
                    backgroundTheme = TopicBackgroundTheme.CLASSROOM_WARM,
                    stageSteps = listOf("मुख्य मुद्दा", "सोपे उदाहरण", "उजळणी", "पक्के लक्षात")
                ),
                praiseStarsEarned = 1,
                isCorrectAnswer = false,
                topicCompleted = previousTopic,
                followUpQuestion = "आता '$previousTopic' नीट समजले का? की पुढचा विषय सुरू करूया?"
            )
        }

        val response = when {
            // 0A. English Grammar / Tense / Noun / Verb / काळ
            containsAny(lower, "tense", "काळ", "काल", "grammar", "व्याकरण", "noun", "नाम", "verb", "क्रियापद", "adjective", "विशेषण", "vyakaran", "kaal") ->
                TeacherResponse(
                    speechText = if (isYoung) {
                        "बघ $studentPrefix, काल म्हणजे आधी, आज म्हणजे आता, आणि उद्या म्हणजे पुढे! यालाच इंग्रजीत Tense म्हणतात. खूप सोपे आहे ना?"
                    } else {
                        "खूप छान प्रश्न विचारलास $studentPrefix! Tense म्हणजे क्रियेची वेळ. Present Tense म्हणजे वर्तमानकाळ (आता घडते), Past Tense म्हणजे भूतकाळ (घडून गेले), आणि Future Tense म्हणजे भविष्यकाळ (पुढे घडेल). उदाहरणार्थ: I play, I played, I will play. $levelNote"
                    },
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.LESSON_SUMMARY,
                        titleEn = "Tense & Grammar",
                        titleMr = "Tense (काळ) — इंग्रजी व्याकरण",
                        subtitle = "Present • Past • Future",
                        visualKeyword = "tense",
                        bulletPoints = listOf(
                            "Present (वर्तमान): I play (मी खेळतो)",
                            "Past (भूतकाळ): I played (मी खेळलो)",
                            "Future (भविष्य): I will play (मी खेळेन)"
                        ),
                        emojiIcon = "📘",
                        backgroundTheme = TopicBackgroundTheme.CLASSROOM_WARM,
                        stageSteps = listOf("Present", "Past", "Future", "वाक्य सराव")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "Tense (काळ)",
                    followUpQuestion = "'I will read tomorrow.' हे वाक्य कोणत्या काळातील आहे?"
                )

            // 0B. Human Body / Brain / Heart / Lungs / शरीर
            containsAny(lower, "हृदय", "मेंदू", "फुफ्फुस", "रक्त", "शरीर", "पचन", "heart", "brain", "lungs", "blood", "body", "digestion", "hriday", "mendu", "sharir") ->
                TeacherResponse(
                    speechText = if (isYoung) {
                        "बघ $studentPrefix, आपलं हृदय आपल्या छातीत धक-धक करतं आणि मेंदू आपल्याला विचार करायला मदत करतो!"
                    } else {
                        "अरे वा $studentPrefix, शरीरातील अवयव खूप महत्त्वाचे आहेत. हृदय पंप सारखे काम करून संपूर्ण शरीरात रक्त पोहोचवते. फुफ्फुसे हवेतील शुद्ध ऑक्सिजन घेतात, तर मेंदू आपल्या सर्व विचारांचे आणि हालचालींचे नियंत्रण करतो. $levelNote"
                    },
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.LESSON_SUMMARY,
                        titleEn = "Human Body Organs",
                        titleMr = "मानवी शरीराचे मुख्य अवयव",
                        subtitle = "हृदय • फुफ्फुसे • मेंदू",
                        visualKeyword = "human body",
                        bulletPoints = listOf(
                            "हृदय: शरीरात रक्त फिरवते",
                            "फुफ्फुसे: ऑक्सिजन घेण्याचे काम",
                            "मेंदू: शरीराचे नियंत्रण केंद्र"
                        ),
                        emojiIcon = "🫀",
                        backgroundTheme = TopicBackgroundTheme.CLASSROOM_WARM,
                        stageSteps = listOf("हृदय", "फुफ्फुसे", "मेंदू", "निरोगी सवयी")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "मानवी शरीर",
                    followUpQuestion = "आपल्या शरीरात रक्त पंप करण्याचे काम कोणता अवयव करतो?"
                )

            // 0C. Gravity / Electricity / Magnet / गुरुत्वाकर्षण / वीज / चुंबक
            containsAny(lower, "गुरुत्वाकर्षण", "वीज", "विद्युत", "चुंबक", "प्रकाश", "आवाज", "gravity", "electricity", "magnet", "light", "sound", "force", "gurutva", "chumbak") ->
                TeacherResponse(
                    speechText = if (isYoung) {
                        "बघ $studentPrefix, आपण चेंडू वर फेकला की तो खालीच येतो, कारण पृथ्वी त्याला आपल्याकडे खेचते!"
                    } else {
                        "खूप जिज्ञासू प्रश्न आहे $studentPrefix! पृथ्वी प्रत्येक वस्तूला आपल्या केंद्राकडे खेचते, या बलाला गुरुत्वाकर्षण (Gravity) म्हणतात. म्हणूनच झाडावरचे फळ किंवा वर फेकलेला चेंडू नेहमी खाली पडतो. विजेच्या प्रवाहामुळे दिवे, पंखे आणि आपले स्मार्ट उपकरणे चालतात. $levelNote"
                    },
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.LESSON_SUMMARY,
                        titleEn = "Gravity & Energy",
                        titleMr = "गुरुत्वाकर्षण व ऊर्जा",
                        subtitle = "निसर्गातील अद्भुत शक्ती",
                        visualKeyword = "gravity",
                        bulletPoints = listOf(
                            "गुरुत्वाकर्षण: पृथ्वी वस्तूंना खाली खेचते",
                            "वीज: बल्ब, पंखे चालवणारी ऊर्जा",
                            "चुंबक: लोखंडाला आकर्षित करते"
                        ),
                        emojiIcon = "⚡",
                        backgroundTheme = TopicBackgroundTheme.STORY_SKY,
                        stageSteps = listOf("बल", "आकर्षण", "ऊर्जा", "वापर")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "गुरुत्वाकर्षण व ऊर्जा",
                    followUpQuestion = "सफरचंद झाडावरून खालीच का पडते?"
                )

            // 0D. India / Maharashtra / Capital / भारत / राजधानी
            containsAny(lower, "भारत", "महाराष्ट्र", "राजधानी", "मुंबई", "दिल्ली", "राष्ट्रध्वज", "तिरंगा", "india", "maharashtra", "capital", "delhi", "mumbai", "flag", "national") ->
                TeacherResponse(
                    speechText = "शाब्बास $studentPrefix! आपल्या प्रिय भारताची राजधानी नवी दिल्ली आहे आणि महाराष्ट्राची राजधानी मुंबई आहे. आपल्या राष्ट्रध्वजाला तिरंगा म्हणतात — त्यात केशरी, पांढरा आणि हिरवा हे तीन रंग व मध्यभागी निळे अशोकचक्र असते. $levelNote",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.PRAISING,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.LESSON_SUMMARY,
                        titleEn = "India & Maharashtra",
                        titleMr = "आपला भारत व महाराष्ट्र",
                        subtitle = "राजधानी, तिरंगा व राष्ट्रीय चिन्हे",
                        visualKeyword = "india",
                        bulletPoints = listOf(
                            "भारताची राजधानी: नवी दिल्ली",
                            "महाराष्ट्राची राजधानी: मुंबई",
                            "राष्ट्रध्वज: तिरंगा (२४ आऱ्यांचे अशोकचक्र)"
                        ),
                        emojiIcon = "🇮🇳",
                        backgroundTheme = TopicBackgroundTheme.HISTORY_FORT,
                        stageSteps = listOf("भारत", "महाराष्ट्र", "राजधानी", "तिरंगा")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "भारत व महाराष्ट्र",
                    followUpQuestion = "आपल्या महाराष्ट्राची राजधानी कोणती?"
                )

            // 1. Evaporation / बाष्पीभवन
            containsAny(lower, "बाष्पीभवन", "बाष्प", "वाफ", "evaporation", "evaporat", "vapor", "vapour", "steam", "bashpibhavan", "baf", "vaf") ->
                TeacherResponse(
                    speechText = if (isYoung) {
                        "बघ $studentPrefix, गरम पाणी झाले की त्याची पांढरी वाफ वर आकाशात जाते. तिला बाष्पीभवन म्हणतात. खूप छान!"
                    } else {
                        "शाब्बास $studentPrefix, खूप छान प्रश्न विचारलास. सूर्याच्या उष्णतेमुळे नदी, तलाव आणि समुद्राचे पाणी गरम होते आणि त्याची हलकी वाफ बनून आकाशाकडे वर जाते, यालाच बाष्पीभवन म्हणतात. स्वयंपाकघरात चहाचे किंवा भाताचे पाणी उकळताना वर जी पांढरी वाफ दिसते, तेही बाष्पीभवनाचेच उदाहरण आहे. $levelNote"
                    },
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.DIAGRAM_WATER_CYCLE,
                        titleEn = "Evaporation Process",
                        titleMr = "बाष्पीभवन (पाण्याची वाफ)",
                        subtitle = "उष्णतेने पाण्याचे वाफेत रूपांतर होते",
                        visualKeyword = "evaporation",
                        bulletPoints = listOf(
                            "सूर्याच्या उष्णतेने पाणी तापते",
                            "पाण्याची हलकी वाफ (बाष्प) बनते",
                            "वाफ वर जाऊन थंड होते व ढग बनतात"
                        ),
                        emojiIcon = "💨",
                        imagePrompt = "Indian school science diagram showing sun heating lake water turning into rising white vapor forming clouds",
                        backgroundTheme = TopicBackgroundTheme.EVAPORATION,
                        stageSteps = listOf("पाणी तापते", "वाफ बनते", "वर जाते", "ढग तयार")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "बाष्पीभवन",
                    followUpQuestion = "ओले कपडे उन्हात वाळायला घातले की पाणी कुठे जाते? विचार करून सांग!"
                )

            // 2. Water Cycle / पाण्याचे चक्र / पाऊस
            containsAny(lower, "पाण्याचे चक्र", "जलचक्र", "पाऊस", "ढग", "water cycle", "rain", "cloud", "paus", "panyache chakra", "dhag") ->
                TeacherResponse(
                    speechText = "चला $studentPrefix, आज पाण्याचे मजेदार चक्र शिकूया. प्रथम सूर्याच्या उष्णतेने समुद्राच्या पाण्याची वाफ होऊन ती आकाशात जाते. तिथे वाफ थंड होऊन मोठे ढग बनतात आणि जड झाल्यावर पाऊस बनून पुन्हा जमिनीवर पडतात. या सतत चालणाऱ्या फिरण्यालाच जलचक्र म्हणतात.",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.DIAGRAM_WATER_CYCLE,
                        titleEn = "Water Cycle",
                        titleMr = "पाण्याचे चक्र (जलचक्र)",
                        subtitle = "बाष्पीभवन → ढग → पाऊस → पुन्हा नदी",
                        visualKeyword = "water cycle",
                        bulletPoints = listOf(
                            "१. उष्णतेने पाण्याची वाफ होते (बाष्पीभवन)",
                            "२. वाफ थंड होऊन ढग तयार होतात",
                            "३. ढगांमधून पाऊस जमिनीवर पडतो"
                        ),
                        emojiIcon = "🌧️",
                        imagePrompt = "Water cycle illustration with glowing sun, blue ocean, rising vapor arrows, fluffy clouds, and falling rain",
                        backgroundTheme = TopicBackgroundTheme.WATER_CYCLE,
                        stageSteps = listOf("बाष्पीभवन", "ढग निर्मिती", "पाऊस", "नदीत पाणी")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "पाण्याचे चक्र",
                    followUpQuestion = "पावसाचे पाणी जमिनीवर पडल्यावर शेवटी कुठे वाहून जाते?"
                )

            // 3. Photosynthesis / प्रकाशसंश्लेषण
            containsAny(lower, "प्रकाशसंश्लेषण", "photosynthesis", "prakashsanshleshan", "झाडे अन्न", "अन्न निर्मिती") ->
                TeacherResponse(
                    speechText = "खूप छान प्रश्न आहे $studentPrefix. जसे आई स्वयंपाकघरात जेवण बनवते, तसेच हिरवी झाडे स्वतःच्या पानांमध्ये अन्न बनवतात. सूर्यप्रकाश, जमिनीतील पाणी आणि हवेतील कार्बन डायऑक्साइड वापरून झाडे स्वतःचे अन्न तयार करतात, यालाच प्रकाशसंश्लेषण म्हणतात. या प्रक्रियेत झाडे आपल्याला शुद्ध ऑक्सिजन देतात.",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.DIAGRAM_PHOTOSYNTHESIS,
                        titleEn = "Photosynthesis",
                        titleMr = "प्रकाशसंश्लेषण",
                        subtitle = "हिरवी पाने सूर्यप्रकाशात अन्न तयार करतात",
                        visualKeyword = "photosynthesis",
                        bulletPoints = listOf(
                            "सूर्यप्रकाश + पाणी + कार्बन डायऑक्साइड",
                            "पानांच्या हिरव्या रंगात अन्न तयार होते",
                            "झाडे शुद्ध ऑक्सिजन बाहेर सोडतात"
                        ),
                        emojiIcon = "🌱",
                        imagePrompt = "Green plant receiving sunlight, water from roots, carbon dioxide, releasing oxygen bubbles",
                        backgroundTheme = TopicBackgroundTheme.PLANT_NATURE,
                        stageSteps = listOf("सूर्यप्रकाश", "पाणी शोषण", "अन्न निर्मिती", "ऑक्सिजन")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "प्रकाशसंश्लेषण",
                    followUpQuestion = "झाडाचा कोणता भाग आपल्यासाठी अन्न तयार करतो?"
                )

            // 4. Plant Parts / वनस्पतीचे भाग
            containsAny(lower, "वनस्पती", "झाड", "झाडाचे भाग", "मूळ", "खोड", "पान", "फूल", "plant", "leaf", "stem", "root", "flower", "zhad") ->
                TeacherResponse(
                    speechText = "बघा $studentPrefix, स्मार्ट टीव्हीवर एक सुंदर रोप दिसत आहे. झाडाची मुळे मातीतून पाणी आणि क्षार शोषून घेतात. खोड झाडाला ताठ उभे ठेवते, तर हिरवी पाने अन्न तयार करतात. सुंदर फुलांपासून पुढे फळे आणि बिया तयार होतात.",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.DIAGRAM_PLANT_PARTS,
                        titleEn = "Parts of a Plant",
                        titleMr = "वनस्पतीचे भाग",
                        subtitle = "मूळ, खोड, पान, फूल आणि फळ",
                        visualKeyword = "plant parts",
                        bulletPoints = listOf(
                            "मूळ: मातीतून पाणी शोषते",
                            "खोड: झाडाला आधार देते",
                            "पान: झाडाचे स्वयंपाकघर आहे"
                        ),
                        emojiIcon = "🌿",
                        imagePrompt = "Labeled diagram of parts of a flowering plant with roots, stem, leaves, and orange flower",
                        backgroundTheme = TopicBackgroundTheme.PLANT_NATURE,
                        stageSteps = listOf("मूळ", "खोड", "पान", "फूल")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "वनस्पतीचे भाग",
                    followUpQuestion = "झाडाला ताठ उभे राहायला कोणता भाग मदत करतो?"
                )

            // 5. Day & Night / दिवस आणि रात्र
            containsAny(lower, "दिवस आणि रात्र", "दिवस रात्र", "रात्र", "पृथ्वीचे फिरणे", "day and night", "day night", "rotation", "divas ratra", "pruthvi") ->
                TeacherResponse(
                    speechText = "किती छान विचारलंस $studentPrefix. आपली पृथ्वी एका भोवऱ्यासारखी स्वतःभोवती गोल फिरते, तिला परिवलन म्हणतात. पृथ्वीचा जो भाग सूर्यासमोर येतो तिथे प्रकाश पडतो आणि दिवस होतो. तर सूर्याच्या विरुद्ध बाजूला अंधार असल्याने तिथे रात्र होते.",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.DIAGRAM_DAY_NIGHT,
                        titleEn = "Day and Night",
                        titleMr = "दिवस आणि रात्र",
                        subtitle = "पृथ्वी स्वतःभोवती २४ तासांत फिरते",
                        visualKeyword = "day and night",
                        bulletPoints = listOf(
                            "पृथ्वी स्वतःभोवती सतत फिरते",
                            "सूर्यासमोरच्या भागात दिवस असतो",
                            "मागच्या अंधाराच्या भागात रात्र असते"
                        ),
                        emojiIcon = "🌗",
                        imagePrompt = "Half lit rotating Earth facing the bright Sun on one side and starry moon night on the other",
                        backgroundTheme = TopicBackgroundTheme.DAY_NIGHT,
                        stageSteps = listOf("पृथ्वी फिरते", "सूर्यप्रकाश", "दिवस", "रात्र")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "दिवस आणि रात्र",
                    followUpQuestion = "पृथ्वीला स्वतःभोवती एक फेरी पूर्ण करायला किती तास लागतात?"
                )

            // 6. Solar System / सूर्यमाला
            containsAny(lower, "सूर्यमाला", "ग्रह", "सूर्य", "चंद्र", "solar system", "planet", "sun", "moon", "earth", "space", "suryamala", "grah") ->
                TeacherResponse(
                    speechText = "अरे वा $studentPrefix, चला अंतराळाची सफर करूया. आपल्या सूर्यमालेच्या मध्यभागी तप्त सूर्य आहे आणि त्याच्याभोवती आठ ग्रह फिरत असतात. बुध, शुक्र, पृथ्वी, मंगळ, गुरू, शनी, युरेनस आणि नेपच्यून हे ते ग्रह आहेत. आपली पृथ्वी ही एकमेव ग्रह आहे जिथे पाणी, हवा आणि आपण सर्व राहतो.",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.DIAGRAM_SOLAR_SYSTEM,
                        titleEn = "Solar System",
                        titleMr = "आपली सूर्यमाला",
                        subtitle = "सूर्य आणि त्याच्याभोवती फिरणारे ८ ग्रह",
                        visualKeyword = "solar system",
                        bulletPoints = listOf(
                            "सूर्य हा सूर्यमालेचा मुख्य तारा आहे",
                            "पृथ्वी तिसऱ्या क्रमांकाचा ग्रह आहे",
                            "मंगळ ग्रहाला लाल ग्रह म्हणतात"
                        ),
                        emojiIcon = "☀️",
                        imagePrompt = "Vibrant colorful solar system with golden sun and eight orbiting planets in deep blue space",
                        backgroundTheme = TopicBackgroundTheme.SOLAR_SYSTEM,
                        stageSteps = listOf("सूर्य केंद्र", "आठ ग्रह", "आपली पृथ्वी", "कक्षा भ्रमण")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "सूर्यमाला",
                    followUpQuestion = "सूर्यमालेतील कोणता ग्रह आपल्यासाठी घर आहे?"
                )

            // 7. Shivaji Maharaj / रायगड / किल्ले / इतिहास
            containsAny(lower, "शिवराय", "शिवाजी", "रायगड", "किल्ला", "किल्ले", "इतिहास", "स्वराज्य", "shivaji", "raigad", "fort", "history", "swarajya", "maratha") ->
                TeacherResponse(
                    speechText = "छत्रपती शिवाजी महाराज हे आपल्या महाराष्ट्राचे आणि संपूर्ण देशाचे आदर्श आहेत $studentPrefix. त्यांनी रयतेच्या सुखासाठी हिंदवी स्वराज्याची स्थापना केली. रायगड हा त्यांच्या स्वराज्याची राजधानी होता आणि तिथेच त्यांचा भव्य राज्याभिषेक झाला. आपणही त्यांच्यासारखे शूर, प्रामाणिक आणि मोठ्यांचा आदर करणारे बनूया.",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.PRAISING,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.HISTORY_SHIVAJI_FORT,
                        titleEn = "Raigad Fort & Shivaji Maharaj",
                        titleMr = "छत्रपती शिवाजी महाराज व रायगड",
                        subtitle = "हिंदवी स्वराज्याची राजधानी रायगड",
                        visualKeyword = "raigad fort",
                        bulletPoints = listOf(
                            "जन्म: १९ फेब्रुवारी १६३०, शिवनेरी किल्ला",
                            "राज्याभिषेक: रायगड किल्ल्यावर १६७४ मध्ये",
                            "रयतेचे कल्याण आणि शौर्याचा आदर्श"
                        ),
                        emojiIcon = "🏰",
                        imagePrompt = "Golden sunrise over majestic Sahyadri mountain fort Raigad with fluttering saffron flag",
                        backgroundTheme = TopicBackgroundTheme.HISTORY_FORT,
                        stageSteps = listOf("शिवनेरी", "स्वराज्य", "रायगड", "राज्याभिषेक")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "शिवराय व रायगड",
                    followUpQuestion = "छत्रपती शिवाजी महाराजांचा जन्म कोणत्या किल्ल्यावर झाला?"
                )

            // 8. Math / गणित / अपूर्णांक / पाढे / बेरीज-वजाबाकी
            containsAny(lower, "गणित", "अपूर्णांक", "बेरीज", "वजाबाकी", "गुणाकार", "भागाकार", "पाढे", "मोजणी", "math", "fraction", "add", "subtract", "multiply", "divide", "ganit", "apurnank", "berij") ||
                Regex("\\d+\\s*[+\\-*/×÷]\\s*\\d+").containsMatchIn(lower) -> {
                val solvedExpr = trySolveSimpleArithmetic(lower)
                val speech = if (solvedExpr != null) {
                    "शाब्बास $studentPrefix, या सोप्या गणिताचे अचूक उत्तर आहे: $solvedExpr. स्मार्ट टीव्हीवर प्रत्येक पायरी नीट बघ आणि वहीत लिहून सराव कर."
                } else {
                    "गणित हा खूप मजेदार खेळ आहे $studentPrefix. समजा एका भाकरीचे चार समान तुकडे केले आणि त्यातील एक तुकडा खाल्ला, तर त्याला एक चतुर्थांश म्हणजेच १/४ असे म्हणतात. रोज सराव केला की गणित अगदी सोपे वाटते."
                }
                val expr = solvedExpr ?: "1/4 + 1/4 = 2/4 = 1/2"
                TeacherResponse(
                    speechText = speech,
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.MATH_EQUATION,
                        titleEn = "Fun Math Board",
                        titleMr = "सोपे गणित व अपूर्णांक",
                        subtitle = "पायरी-पायरीने उत्तर समजा",
                        visualKeyword = "math",
                        bulletPoints = listOf(
                            "वरची संख्या = अंश (Numerator)",
                            "खालची संख्या = छेद (Denominator)",
                            "सरावाने गणित झटपट सुटते!"
                        ),
                        mathExpression = expr,
                        emojiIcon = "🧮",
                        imagePrompt = "Colorful Indian chalkboard showing friendly fraction pie slices and simple math equation",
                        backgroundTheme = TopicBackgroundTheme.MATH_BOARD,
                        stageSteps = listOf("प्रश्न वाचा", "मांडा", "गणना करा", "उत्तर तपासा")
                    ),
                    praiseStarsEarned = 2,
                    isCorrectAnswer = true,
                    topicCompleted = "गणित सराव",
                    followUpQuestion = "एका सफरचंदाचे दोन समान भाग केले, तर प्रत्येक भागाला काय म्हणतात?"
                )
            }

            // 9. Flashcards for fruits, animals, colors, UKG words
            containsAny(lower, "mango", "आंबा", "apple", "सफरचंद", "elephant", "हत्ती", "lion", "सिंह", "tiger", "वाघ", "banana", "केळी", "cow", "गाय", "dog", "कुत्रा", "cat", "मांजर", "फळे", "प्राणी", "रंग", "फ्लॅशकार्ड", "flashcard", "word", "फल", "जानवर", "abc", "alphabet") -> {
                val (en, mr, pron, emoji) = pickFlashcardWord(lower)
                TeacherResponse(
                    speechText = "वा $studentPrefix, स्मार्ट टीव्हीवर बघा. $emoji $en म्हणजे मराठीत $mr. याचा उच्चार '$pron' असा होतो. आता माझ्यामागून मोठ्याने म्हण: $en म्हणजे $mr!",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.PRAISING,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.FLASHCARD,
                        titleEn = en,
                        titleMr = mr,
                        subtitle = "उच्चार: $pron • बोला व लक्षात ठेवा",
                        visualKeyword = en.lowercase(Locale.ROOT),
                        bulletPoints = listOf("$en = $mr", "उच्चार: $pron"),
                        emojiIcon = emoji,
                        imagePrompt = "Cute colorful children flashcard illustration of $en",
                        backgroundTheme = TopicBackgroundTheme.FLASHCARD_PLAY,
                        stageSteps = listOf("चित्र बघा", "शब्द ऐका", "मोठ्याने बोला", "लक्षात ठेवा")
                    ),
                    praiseStarsEarned = 1,
                    isCorrectAnswer = true,
                    topicCompleted = "$en = $mr",
                    followUpQuestion = "छान! आता '$mr' याला इंग्रजीमध्ये काय म्हणतात ते पुन्हा सांग!"
                )
            }

            // 10. Greetings / नमस्कार
            containsAny(lower, "नमस्कार", "हॅलो", "हाय", "hello", "hi", "namaskar", "good morning", "good evening", "सुप्रभात") ->
                TeacherResponse(
                    speechText = "नमस्कार $studentPrefix! गुरुताईच्या स्मार्ट वर्गात तुझे मनापासून स्वागत आहे. आज आपण विज्ञान, गणित, इतिहास किंवा कोणतीही छान गोष्ट मराठीत शिकूया. खालील बटन दाब किंवा तुला पडलेला प्रश्न विचार!",
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.PRAISING,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.LESSON_SUMMARY,
                        titleEn = "Welcome to GuruTai AI",
                        titleMr = "नमस्कार $studentPrefix!",
                        subtitle = "चला आज काहीतरी नवीन शिकूया",
                        visualKeyword = "classroom",
                        bulletPoints = listOf(
                            "💨 बाष्पीभवन व पाण्याचे चक्र",
                            "☀️ सूर्यमाला व दिवस-रात्र",
                            "🏰 शिवराय, गणित व इंग्रजी शब्द"
                        ),
                        emojiIcon = "🙏",
                        backgroundTheme = TopicBackgroundTheme.STORY_SKY,
                        stageSteps = listOf("प्रश्न विचारा", "टीव्ही पहा", "मराठीत शिका", "तारे मिळवा")
                    ),
                    praiseStarsEarned = 1,
                    isCorrectAnswer = false,
                    topicCompleted = "",
                    followUpQuestion = "आज आपण बाष्पीभवन शिकायचे की सूर्यमालेची सफर करायची?"
                )

            // 11. Universal fallback — always gives a clear, encouraging Marathi response & board!
            else -> {
                val shortTopic = raw.take(36).trim()
                val speech = if (isYoung) {
                    "छान प्रश्न विचारलास $studentPrefix! '$shortTopic' याबद्दल आपण स्मार्ट टीव्हीवर सोप्या भाषेत बघूया. प्रत्येक गोष्ट आपण चित्र पाहून, बोलून आणि खेळातून शिकू शकतो. आता तू मला आणखी एक छोटा प्रश्न विचार!"
                } else {
                    "खूप छान प्रश्न विचारलास $studentPrefix! '$shortTopic' हा विषय समजून घेताना त्यामागचे कारण, रोजच्या जीवनातील उदाहरण आणि मुख्य मुद्दा या तीन गोष्टी लक्षात ठेवल्या की तो कायमचा स्मरणात राहतो. स्मार्ट टीव्हीवरील मुद्दे वाच आणि खालील कोणताही झटपट विषय निवडून आपण लगेच अ‍ॅनिमेटेड आकृतीसह अभ्यास करूया."
                }
                TeacherResponse(
                    speechText = speech,
                    language = SpeakLanguage.MARATHI,
                    gesture = TeacherGesture.POINTING_TV,
                    tvMedia = SmartTvMedia(
                        visualType = SmartTvVisualType.LESSON_SUMMARY,
                        titleEn = "Smart Marathi Lesson",
                        titleMr = shortTopic.ifBlank { "आजचा पाठ" },
                        subtitle = "सोप्या मराठीत मुख्य मुद्दे",
                        visualKeyword = shortTopic,
                        bulletPoints = listOf(
                            "विषय: $shortTopic",
                            "रोजच्या जीवनातील उदाहरणासह समजून घ्या",
                            "सविस्तर ऑनलाइन AI उत्तरासाठी इंटरनेट चालू करा"
                        ),
                        emojiIcon = "📘",
                        imagePrompt = "Friendly Indian classroom smartboard illustrating $shortTopic for school children",
                        backgroundTheme = TopicBackgroundTheme.STORY_SKY,
                        stageSteps = listOf("समजून घ्या", "उदाहरण", "सराव", "उजळणी")
                    ),
                    praiseStarsEarned = 1,
                    isCorrectAnswer = false,
                    topicCompleted = shortTopic,
                    followUpQuestion = "तुला यातील कोणत्या मुद्याचे अजून सोपे उदाहरण हवे आहे?"
                )
            }
        }
        return if (!isYoung && !response.speechText.contains(levelNote)) {
            response.copy(speechText = "${response.speechText} $levelNote")
        } else {
            response
        }
    }

    fun buildFallbackQuiz(profile: StudentProfile): List<QuizQuestion> = if (profile.isYoungKidMode || profile.teachingLevel.isPlayMode) {
        listOf(
            QuizQuestion("आंबा (Mango) या फळाचा रंग कोणता असतो?", "What color is a mango?", "mango", "🥭", listOf("पिवळा (Yellow)", "निळा (Blue)", "काळा (Black)", "जांभळा (Purple)"), 0, "शाब्बास! पिवळा गोड आंबा!"),
            QuizQuestion("कोणता प्राणी सर्वात मोठा आहे?", "Which animal is the biggest?", "elephant", "🐘", listOf("मांजर", "हत्ती", "उंदीर", "ससा"), 1, "वाह! हत्ती खूप मोठा असतो!"),
            QuizQuestion("२ + ३ किती होतात?", "What is 2 + 3?", "math", "🧮", listOf("४", "५", "६", "७"), 1, "अचूक उत्तर! ५!"),
            QuizQuestion("सूर्य दिवसा दिसतो की रात्री?", "When do we see the Sun?", "day_night", "☀️", listOf("रात्री", "दिवसा", "कधीच नाही", "फक्त पावसात"), 1, "छान! सूर्य दिवसा दिसतो!"),
            QuizQuestion("झाडाच्या पानांचा रंग कोणता असतो?", "What color are leaves?", "plant", "🌿", listOf("लाल", "हिरवा", "काळा", "गुलाबी"), 1, "शाब्बास! पाने हिरवी असतात!")
        )
    } else {
        listOf(
            QuizQuestion("पाण्याचे वाफेत रूपांतर होण्याच्या क्रियेला काय म्हणतात?", "What is water turning into vapor called?", "evaporation", "💨", listOf("बाष्पीभवन", "पचन", "घर्षण", "परावर्तन"), 0, "शाब्बास! बाष्पीभवन अगदी बरोबर!"),
            QuizQuestion("छत्रपती शिवाजी महाराजांचा जन्म कोणत्या किल्ल्यावर झाला?", "Where was Shivaji Maharaj born?", "raigad fort", "🏰", listOf("प्रतापगड", "शिवनेरी", "सिंहगड", "पन्हाळा"), 1, "खूप छान! शिवनेरी किल्ला!"),
            QuizQuestion("सूर्यमालेतील कोणता ग्रह आपल्यासाठी घर आहे?", "Which planet is our home?", "solar system", "🌍", listOf("मंगळ", "शुक्र", "पृथ्वी", "गुरू"), 2, "अचूक! आपली पृथ्वी!"),
            QuizQuestion("झाडे स्वतःचे अन्न कोणत्या क्रियेने तयार करतात?", "How do green plants make food?", "photosynthesis", "🌱", listOf("प्रकाशसंश्लेषण", "श्वसन", "वाष्पीभवन", "विलयन"), 0, "शाब्बास! प्रकाशसंश्लेषण!"),
            QuizQuestion("१/४ + १/४ किती होतात?", "What is 1/4 + 1/4?", "math", "🧮", listOf("१/२", "१", "१/४", "३/४"), 0, "वाह! २/४ म्हणजेच १/२!")
        )
    }

    fun buildFallbackDailyPlan(memory: StudentMemoryEntity?): GauriDailyPlan {
        val yesterdayEn = memory?.lastLearnedWordEn?.ifBlank { "Apple" } ?: "Apple"
        val yesterdayMr = memory?.lastLearnedWordMr?.ifBlank { "सफरचंद" } ?: "सफरचंद"
        return GauriDailyPlan(
            revisionQuestionMr = "काल शिकलेला '$yesterdayEn' म्हणजे मराठीत काय, आठवते का?",
            revisionWordEn = yesterdayEn,
            revisionWordMr = yesterdayMr,
            todayWords = listOf(
                FlashcardWord("Mango", "आंबा", "मँगो", "🥭", "Mango is sweet."),
                FlashcardWord("Elephant", "हत्ती", "एलिफंट", "🐘", "The elephant is big."),
                FlashcardWord("Star", "तारा", "स्टार", "⭐", "I see a bright star.")
            ),
            mathActivityTitle = "मजेदार फळ मोजणी",
            mathProblem = "तुझ्याकडे २ आंबे आहेत आणि आईने अजून २ दिले, तर एकूण किती आंबे झाले?",
            mathHintMr = "बोटांवर २ आणि पुढे २ मोज: ३, ४!",
            goodHabitMr = "जेवण्यापूर्वी आणि नंतर हात स्वच्छ धुवावेत.",
            spokenEnglishLine = "May I drink water, please?"
        )
    }

    private fun trySolveSimpleArithmetic(lower: String): String? {
        val match = Regex("(\\d+)\\s*([+\\-*/×÷])\\s*(\\d+)").find(lower) ?: return null
        val a = match.groupValues[1].toLongOrNull() ?: return null
        val op = match.groupValues[2]
        val b = match.groupValues[3].toLongOrNull() ?: return null
        val answer = when (op) {
            "+" -> "${a + b}"
            "-" -> "${a - b}"
            "*", "×" -> "${a * b}"
            "/", "÷" -> if (b != 0L) {
                if (a % b == 0L) "${a / b}" else String.format(Locale.US, "%.2f", a.toDouble() / b.toDouble())
            } else return null
            else -> return null
        }
        return "$a $op $b = $answer"
    }

    private data class FlashcardQuad(val en: String, val mr: String, val pron: String, val emoji: String)

    private fun pickFlashcardWord(lower: String): FlashcardQuad = when {
        containsAny(lower, "apple", "सफरचंद") -> FlashcardQuad("Apple", "सफरचंद", "अ‍ॅपल", "🍎")
        containsAny(lower, "elephant", "हत्ती") -> FlashcardQuad("Elephant", "हत्ती", "एलिफंट", "🐘")
        containsAny(lower, "lion", "सिंह") -> FlashcardQuad("Lion", "सिंह", "लायन", "🦁")
        containsAny(lower, "tiger", "वाघ") -> FlashcardQuad("Tiger", "वाघ", "टायगर", "🐯")
        containsAny(lower, "banana", "केळी") -> FlashcardQuad("Banana", "केळी", "बनाना", "🍌")
        containsAny(lower, "cow", "गाय") -> FlashcardQuad("Cow", "गाय", "काऊ", "🐄")
        containsAny(lower, "dog", "कुत्रा") -> FlashcardQuad("Dog", "कुत्रा", "डॉग", "🐕")
        containsAny(lower, "cat", "मांजर") -> FlashcardQuad("Cat", "मांजर", "कॅट", "🐱")
        else -> FlashcardQuad("Mango", "आंबा", "मँगो", "🥭")
    }

    private fun containsAny(text: String, vararg keys: String): Boolean =
        keys.any { text.contains(it) }
}
