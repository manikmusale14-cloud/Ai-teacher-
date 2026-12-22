package com.example.data

import java.util.Locale

/**
 * Rich built-in fallback generator for Step-by-Step Deep Teaching, Point Doubt Clearing,
 * and 10–20 MCQ Daily Tests so every screen always produces genuine educational content
 * in Marathi, Hindi, or English even when offline or without GEMINI_API_KEY.
 */
object DeepTeachingFallback {

    fun buildStructuredLessonPlan(
        topicOrQuestion: String,
        language: SpeakLanguage,
        age: Int = 10
    ): StructuredLessonPlan {
        val raw = topicOrQuestion.trim().ifBlank { "Tense" }
        val lower = raw.lowercase(Locale.ROOT)
        val base = when {
            lower.contains("tense") || lower.contains("काळ") || lower.contains("काल") -> buildTensePlan(language)
            lower.contains("बाष्पीभवन") || lower.contains("evaporat") || lower.contains("जलचक्र") || lower.contains("water cycle") -> buildEvaporationPlan(language)
            lower.contains("प्रकाशसंश्लेषण") || lower.contains("photosynthesis") -> buildPhotosynthesisPlan(language)
            lower.contains("अपूर्णांक") || lower.contains("fraction") || lower.contains("गणित") -> buildFractionPlan(language)
            else -> buildGenericDeepPlan(raw, language)
        }
        return adaptPlanToAge(base, age)
    }

    private fun adaptPlanToAge(plan: StructuredLessonPlan, age: Int): StructuredLessonPlan {
        val level = TeachingLevel.forAge(age)
        val lang = plan.language
        return when (level) {
            TeachingLevel.EARLY_LEARNER -> {
                val simplePoints = plan.points.take(2).mapIndexed { idx, p ->
                    p.copy(
                        index = idx,
                        bulletPoints = p.bulletPoints.take(2).map { it.substringBefore(" —").take(70) },
                        notebookInstruction = when (lang) {
                            SpeakLanguage.HINDI -> "अपनी कॉपी में एक प्यारा चित्र बनाओ या केवल 1 आसान शब्द लिखो।"
                            SpeakLanguage.ENGLISH -> "Draw a cute picture or write just 1 easy word in your notebook."
                            SpeakLanguage.MARATHI -> "वहीत एक छान चित्र काढ किंवा फक्त १ सोपा शब्द लिही बाळा."
                        },
                        doubtPrompt = when (lang) {
                            SpeakLanguage.HINDI -> "अरे वाह! यह आसान लगा ना? बोलकर बताओ!"
                            SpeakLanguage.ENGLISH -> "Yay! Was that easy? Say it aloud!"
                            SpeakLanguage.MARATHI -> "अरे वाह! हे छान व सोपे वाटले ना? मोठ्याने बोलून दाखव!"
                        }
                    )
                }
                val gentleOverview = when (lang) {
                    SpeakLanguage.HINDI -> "आओ खेल-खेल में '${plan.topicTitle}' सीखें!"
                    SpeakLanguage.ENGLISH -> "Let us learn '${plan.topicTitle}' in a fun, easy way!"
                    SpeakLanguage.MARATHI -> "चला खेळत-खेळत '${plan.topicTitle}' सोप्या शब्दांत शिकूया!"
                }
                plan.copy(overview = gentleOverview, points = simplePoints)
            }
            TeachingLevel.PRIMARY -> {
                val pts = plan.points.take(3).mapIndexed { idx, p -> p.copy(index = idx) }
                plan.copy(points = pts)
            }
            TeachingLevel.UPPER_PRIMARY -> plan
            TeachingLevel.MIDDLE_SCHOOL -> {
                val extra = LessonPoint(
                    index = plan.points.size,
                    heading = when (lang) {
                        SpeakLanguage.HINDI -> "कारण व अनुप्रयोग (Reasoning & Application)"
                        SpeakLanguage.ENGLISH -> "Deep Reasoning & Application"
                        SpeakLanguage.MARATHI -> "सखोल कारणमीमांसा व उपयोजन"
                    },
                    bulletPoints = when (lang) {
                        SpeakLanguage.HINDI -> listOf(
                            "'${plan.topicTitle}' में 'क्यों' और 'कैसे' का तर्क समझें।",
                            "दो उप-प्रकारों की तुलना तालिका बनाकर याद रखें।"
                        )
                        SpeakLanguage.ENGLISH -> listOf(
                            "Understand the 'why' and 'how' behind '${plan.topicTitle}'.",
                            "Compare key sub-types in a clean summary table."
                        )
                        SpeakLanguage.MARATHI -> listOf(
                            "'${plan.topicTitle}' मधील 'का?' आणि 'कसे?' यामागचे कारण समजून घे.",
                            "उपप्रकारांची तुलना करणारा तक्ता तयार करून सराव कर."
                        )
                    },
                    keynote = when (lang) {
                        SpeakLanguage.HINDI -> "तुलना व उदाहरण से हर नियम पक्का होता है।"
                        SpeakLanguage.ENGLISH -> "Comparing sub-types sharpens exam accuracy."
                        SpeakLanguage.MARATHI -> "तुलना आणि उदाहरणे वापरल्याने परीक्षेत अचूक उत्तर येते!"
                    },
                    notebookInstruction = when (lang) {
                        SpeakLanguage.HINDI -> "कॉपी में 2 कॉलम की तुलना तालिका और 3 अभ्यास वाक्य लिखो।"
                        SpeakLanguage.ENGLISH -> "Create a 2-column comparison table and write 3 application examples."
                        SpeakLanguage.MARATHI -> "वहीत २ रकान्यांचा तुलनात्मक तक्ता आणि ३ सरावात्मक उदाहरणे लिही."
                    },
                    doubtPrompt = when (lang) {
                        SpeakLanguage.HINDI -> "क्या इस नियम के पीछे का कारण स्पष्ट हुआ?"
                        SpeakLanguage.ENGLISH -> "Is the reasoning behind the rule clear?"
                        SpeakLanguage.MARATHI -> "यामागील तर्क पूर्णपणे स्पष्ट झाला का? शंका असेल तर विचार."
                    }
                )
                plan.copy(points = plan.points + extra)
            }
            TeachingLevel.HIGH_SCHOOL -> {
                val extraDeep = LessonPoint(
                    index = plan.points.size,
                    heading = when (lang) {
                        SpeakLanguage.HINDI -> "मुख्य अपवाद व नियम विश्लेषण"
                        SpeakLanguage.ENGLISH -> "Exceptions & Edge-Case Analysis"
                        SpeakLanguage.MARATHI -> "महत्त्वाचे अपवाद व सखोल विश्लेषण"
                    },
                    bulletPoints = when (lang) {
                        SpeakLanguage.HINDI -> listOf(
                            "'${plan.topicTitle}' से जुड़े मुख्य अपवादों (Exceptions) पर ध्यान दें।",
                            "परीक्षा में भ्रमित करने वाले प्रश्नों में सटीक शब्द/सूत्र पहचानें।"
                        )
                        SpeakLanguage.ENGLISH -> listOf(
                            "Master the exceptions and edge cases in '${plan.topicTitle}'.",
                            "Identify exact keywords, structure, or formula cues in exam questions."
                        )
                        SpeakLanguage.MARATHI -> listOf(
                            "'${plan.topicTitle}' मधील महत्त्वाचे अपवाद आणि बारकावे लक्षात ठेव.",
                            "बोर्डाच्या प्रश्नांत अचूक संज्ञा, सूत्र किंवा रचना ओळखण्याचा सराव कर."
                        )
                    },
                    keynote = when (lang) {
                        SpeakLanguage.HINDI -> "अपवाद याद रखने से बोर्ड परीक्षा में पूरे अंक मिलते हैं।"
                        SpeakLanguage.ENGLISH -> "Exceptions often carry the deciding marks in board exams."
                        SpeakLanguage.MARATHI -> "अपवाद आणि अचूक संज्ञा लक्षात ठेवल्याने परीक्षेत पूर्ण गुण मिळतात."
                    },
                    notebookInstruction = when (lang) {
                        SpeakLanguage.HINDI -> "कॉपी में संक्षिप्त रिवीज़न कार्ड बनाओ: नियम + 2 अपवाद + 3 बोर्ड प्रश्न।"
                        SpeakLanguage.ENGLISH -> "Write a concise revision card: Rule + 2 Exceptions + 3 Exam-style questions."
                        SpeakLanguage.MARATHI -> "वहीत संक्षिप्त उजळणी टीप तयार कर: नियम + २ अपवाद + ३ परीक्षाभिमुख प्रश्न."
                    },
                    doubtPrompt = when (lang) {
                        SpeakLanguage.HINDI -> "क्या इस विषय का कोई अपवाद या प्रश्न अभी बाकी है?"
                        SpeakLanguage.ENGLISH -> "Do you want to clarify any exception or exam question?"
                        SpeakLanguage.MARATHI -> "यातील कोणताही अपवाद किंवा बोर्ड-स्तरीय शंका असल्यास विचार."
                    }
                )
                val examRecap = LessonPoint(
                    index = plan.points.size + 1,
                    heading = when (lang) {
                        SpeakLanguage.HINDI -> "बोर्ड-स्तरीय अभ्यास रणनीति"
                        SpeakLanguage.ENGLISH -> "Board-Style Practice Strategy"
                        SpeakLanguage.MARATHI -> "परीक्षाभिमुख लेखन व सराव"
                    },
                    bulletPoints = when (lang) {
                        SpeakLanguage.HINDI -> listOf(
                            "उत्तर लिखते समय पहले परिभाषा, फिर नियम और अंत में उदाहरण लिखें।",
                            "समय सीमित रखकर 15–20 MCQ का अभ्यास करें।"
                        )
                        SpeakLanguage.ENGLISH -> listOf(
                            "Structure answers cleanly: Definition -> Rule/Principle -> Example.",
                            "Time yourself with 15–20 MCQs to build speed and accuracy."
                        )
                        SpeakLanguage.MARATHI -> listOf(
                            "उत्तर लिहिताना क्रम ठेव: व्याख्या → नियम/तत्त्व → उदाहरण.",
                            "वेळ लावून १५–२० बहुपर्यायी प्रश्नांचा सराव कर."
                        )
                    },
                    keynote = when (lang) {
                        SpeakLanguage.HINDI -> "सटीकता + प्रस्तुति = उच्च स्कोर!"
                        SpeakLanguage.ENGLISH -> "Clarity + Accuracy = Top Exam Score!"
                        SpeakLanguage.MARATHI -> "अचूकता + सुबक मांडणी = उच्च गुण!"
                    },
                    notebookInstruction = when (lang) {
                        SpeakLanguage.HINDI -> "कॉपी में 5 बिंदु का त्वरित सारांश लिखो और फिर दैनिक टेस्ट दो।"
                        SpeakLanguage.ENGLISH -> "Summarize the entire topic in 5 crisp lines, then take the Daily Test."
                        SpeakLanguage.MARATHI -> "वहीत संपूर्ण विषयाचा ५ ओळींचा अचूक सारांश लिही आणि दैनिक चाचणी दे."
                    },
                    doubtPrompt = when (lang) {
                        SpeakLanguage.HINDI -> "क्या अब 15 या 20 प्रश्नों का टेस्ट देने के लिए तैयार हो?"
                        SpeakLanguage.ENGLISH -> "Ready to attempt a 15 or 20-question Daily Test?"
                        SpeakLanguage.MARATHI -> "आता १५ किंवा २० प्रश्नांची दैनिक चाचणी देण्यासाठी तयार आहेस का?"
                    }
                )
                plan.copy(points = plan.points + extraDeep + examRecap)
            }
        }
    }

    private fun buildTensePlan(language: SpeakLanguage): StructuredLessonPlan = when (language) {
        SpeakLanguage.HINDI -> StructuredLessonPlan(
            topicTitle = "Tense (काल)",
            subject = "English Grammar",
            language = language,
            overview = "आज हम Tense (काल) को एक-एक आसान बिंदु से सीखेंगे।",
            points = listOf(
                LessonPoint(
                    index = 0,
                    heading = "महत्त्व (Importance of Tense)",
                    bulletPoints = listOf(
                        "Tense बताता है कि कोई कार्य कब हुआ — अभी, पहले या आगे।",
                        "सही अंग्रेज़ी बोलने और लिखने के लिए Tense सबसे ज़रूरी है।",
                        "बिना Tense के वाक्य का समय स्पष्ट नहीं होता।"
                    ),
                    keynote = "याद रखें: Tense = क्रिया का समय (Time of Action)।",
                    notebookInstruction = "अपनी कॉपी में लिखो: 'Tense = क्रिया का समय (कब हुआ?)'।",
                    doubtPrompt = "क्या तुम्हें यह समझ आया कि Tense क्यों ज़रूरी है?"
                ),
                LessonPoint(
                    index = 1,
                    heading = "परिभाषा (Definition)",
                    bulletPoints = listOf(
                        "क्रिया (Verb) का वह रूप जो समय दिखाता है, उसे Tense कहते हैं।",
                        "जैसे: I play (मैं खेलता हूँ), I played (मैंने खेला), I will play (मैं खेलूँगा)।"
                    ),
                    keynote = "मुख्य सूत्र: Verb बदलता है तो वाक्य का समय बदल जाता है।",
                    notebookInstruction = "कॉपी में लिखो: 'Verb के समय को दर्शाने वाला रूप Tense है' और तीनों उदाहरण लिखो।",
                    doubtPrompt = "तीनों वाक्यों में Verb (play) कैसे बदला, क्या यह साफ़ है?"
                ),
                LessonPoint(
                    index = 2,
                    heading = "प्रकार (3 Main Types)",
                    bulletPoints = listOf(
                        "1. Present Tense (वर्तमान काल) — जो अभी हो रहा है।",
                        "2. Past Tense (भूतकाल) — जो पहले हो चुका है।",
                        "3. Future Tense (भविष्य काल) — जो आगे होगा।"
                    ),
                    keynote = "हर मुख्य काल के 4 उप-प्रकार होते हैं (Simple, Continuous, Perfect, Perfect Continuous)।",
                    notebookInstruction = "कॉपी में एक चार्ट बनाओ और तीनों कालों के नाम व हिंदी अर्थ लिखो।",
                    doubtPrompt = "तीनों मुख्य Tense के नाम याद हुए? कोई शंका हो तो पूछो!"
                ),
                LessonPoint(
                    index = 3,
                    heading = "नियम व उदाहरण (Rules & Examples)",
                    bulletPoints = listOf(
                        "Present: I read a book. (मैं किताब पढ़ता हूँ।)",
                        "Past: I read / played yesterday. (मैं कल खेला।)",
                        "Future: I will read tomorrow. (मैं कल पढूँगा।)"
                    ),
                    keynote = "Future Tense बनाने के लिए अक्सर 'will + Verb' लगाते हैं।",
                    notebookInstruction = "अपनी कॉपी में अपने रोज़ के काम पर 3 वाक्य लिखो — एक Present, एक Past, एक Future!",
                    doubtPrompt = "क्या तुम अब तीनों कालों में वाक्य बना सकते हो?"
                )
            )
        )

        SpeakLanguage.ENGLISH -> StructuredLessonPlan(
            topicTitle = "Tense (Time of Action)",
            subject = "English Grammar",
            language = language,
            overview = "Let us learn Tense step by step—one clear point at a time.",
            points = listOf(
                LessonPoint(
                    index = 0,
                    heading = "Importance of Tense",
                    bulletPoints = listOf(
                        "Tense tells us WHEN an action happens: now, before, or later.",
                        "It makes spoken and written English clear and meaningful.",
                        "Every correct sentence needs the right tense."
                    ),
                    keynote = "Remember: Tense = Time of Action.",
                    notebookInstruction = "Write in your notebook: 'Importance: Tense shows the time of an action.'",
                    doubtPrompt = "Did you understand why Tense is important?"
                ),
                LessonPoint(
                    index = 1,
                    heading = "Definition of Tense",
                    bulletPoints = listOf(
                        "Tense is the form of a verb that shows time.",
                        "Example: I play (now), I played (yesterday), I will play (tomorrow)."
                    ),
                    keynote = "Changing the verb form changes the time of the sentence.",
                    notebookInstruction = "Copy the definition and all 3 examples using 'play' into your notebook.",
                    doubtPrompt = "Is the definition of Tense clear? Ask if you have any doubt."
                ),
                LessonPoint(
                    index = 2,
                    heading = "3 Main Types of Tense",
                    bulletPoints = listOf(
                        "1. Present Tense — action happening now (I eat).",
                        "2. Past Tense — action already completed (I ate).",
                        "3. Future Tense — action that will happen later (I will eat)."
                    ),
                    keynote = "Each main tense also has 4 forms: Simple, Continuous, Perfect, Perfect Continuous.",
                    notebookInstruction = "Draw 3 neat boxes in your notebook: Present, Past, and Future with 1 example each.",
                    doubtPrompt = "Can you name all three main tenses?"
                ),
                LessonPoint(
                    index = 3,
                    heading = "Simple Rules & Practice",
                    bulletPoints = listOf(
                        "Present: Add -s/-es with he/she/it (She reads).",
                        "Past: Usually add -ed (She walked).",
                        "Future: Use will + base verb (She will read)."
                    ),
                    keynote = "Watch for time words: now, yesterday, tomorrow.",
                    notebookInstruction = "Write 3 sentences of your own about 'reading' in Present, Past, and Future tense.",
                    doubtPrompt = "Any doubt in the rules before we start the Daily Test?"
                )
            )
        )

        SpeakLanguage.MARATHI -> StructuredLessonPlan(
            topicTitle = "Tense (काळ)",
            subject = "English Grammar",
            language = language,
            overview = "आज आपण Tense (काळ) हा महत्त्वाचा विषय एका-एका सोप्या मुद्द्याने शिकूया.",
            points = listOf(
                LessonPoint(
                    index = 0,
                    heading = "१. महत्त्व (Importance)",
                    bulletPoints = listOf(
                        "कोणतीही क्रिया कधी घडली — आता, काल की उद्या — हे Tense सांगतो.",
                        "अचूक इंग्रजी बोलण्यासाठी आणि लिहिण्यासाठी Tense अत्यंत गरजेचा आहे.",
                        "योग्य काळ वापरला नाही तर वाक्याचा अर्थ बदलू शकतो."
                    ),
                    keynote = "लक्षात ठेव: Tense = क्रियेची वेळ (Time of Action).",
                    notebookInstruction = "वहीत लिही: 'महत्त्व: Tense मुळे वाक्यातील क्रियेची वेळ समजते.'",
                    doubtPrompt = "तुला हे समजले का की Tense का महत्त्वाचा आहे? काही शंका असेल तर विचार."
                ),
                LessonPoint(
                    index = 1,
                    heading = "२. व्याख्या (Definition)",
                    bulletPoints = listOf(
                        "ज्या क्रियापदाच्या रूपावरून क्रियेची वेळ समजते, त्याला Tense (काळ) म्हणतात.",
                        "उदाहरण: I play (मी खेळतो), I played (मी खेळलो), I will play (मी खेळेन)."
                    ),
                    keynote = "Verb (क्रियापद) बदलले की लगेच वाक्याचा काळ बदलतो!",
                    notebookInstruction = "वहीत व्याख्या लिही आणि 'play' ची तिन्ही रूपे खालीलप्रमाणे लिहून काढ.",
                    doubtPrompt = "तीन्ही वाक्यांत क्रियापद कसे बदलले हे समजले का?"
                ),
                LessonPoint(
                    index = 2,
                    heading = "३. मुख्य प्रकार (Types of Tense)",
                    bulletPoints = listOf(
                        "१) Present Tense (वर्तमानकाळ) — क्रिया आता घडते.",
                        "२) Past Tense (भूतकाळ) — क्रिया घडून गेली आहे.",
                        "३) Future Tense (भविष्यकाळ) — क्रिया पुढे घडणार आहे."
                    ),
                    keynote = "प्रत्येक मुख्य काळाचे ४ उपप्रकार असतात: Simple, Continuous, Perfect, Perfect Continuous.",
                    notebookInstruction = "वहीत ३ चौकटी काढून त्यात Present, Past आणि Future त्यांची मराठी नावे लिही.",
                    doubtPrompt = "तीन मुख्य काळांची नावे नीट लक्षात आली का? शंका असेल तर नक्की विचार."
                ),
                LessonPoint(
                    index = 3,
                    heading = "४. नियम व उदाहरणे (Rules & Examples)",
                    bulletPoints = listOf(
                        "Present: He/She सोबत क्रियापदाला -s/-es लागते (She reads a book).",
                        "Past: बहुतेक क्रियापदांना -ed लागते (He played cricket).",
                        "Future: क्रियापदापूर्वी 'will' वापरतात (I will study tomorrow)."
                    ),
                    keynote = "काळ ओळखण्यासाठी हे शब्द लक्षात ठेव: now (आता), yesterday (काल), tomorrow (उद्या).",
                    notebookInstruction = "वहीत स्वतःची ३ वाक्ये लिही: एक वर्तमानकाळ, एक भूतकाळ आणि एक भविष्यकाळ.",
                    doubtPrompt = "हे नियम व उदाहरणे स्पष्ट झाली का? पुढे जायचे का?"
                )
            )
        )
    }

    private fun buildEvaporationPlan(language: SpeakLanguage): StructuredLessonPlan = StructuredLessonPlan(
        topicTitle = "बाष्पीभवन (Evaporation)",
        subject = "Science (विज्ञान)",
        language = language,
        overview = "आज आपण सूर्याच्या उष्णतेने पाण्याची वाफ कशी होते ते टप्प्याटप्प्याने शिकूया.",
        points = listOf(
            LessonPoint(
                index = 0,
                heading = "१. व्याख्या व महत्त्व",
                bulletPoints = listOf(
                    "उष्णतेमुळे पाण्याचे वाफेत (बाष्प) रूपांतर होण्याच्या क्रियेला बाष्पीभवन म्हणतात.",
                    "पाऊस पडण्यासाठी आणि जलचक्र चालण्यासाठी बाष्पीभवन अत्यंत महत्त्वाचे आहे."
                ),
                keynote = "पाणी + उष्णता → पाण्याची वाफ (बाष्पीभवन).",
                notebookInstruction = "वहीत लिही: 'व्याख्या: उष्णतेने पाण्याचे वाफेत रूपांतर म्हणजे बाष्पीभवन.'",
                doubtPrompt = "बाष्पीभवनाची व्याख्या समजली का? शंका असेल तर विचार."
            ),
            LessonPoint(
                index = 1,
                heading = "२. दैनंदिन उदाहरणे",
                bulletPoints = listOf(
                    "उन्हात ओले कपडे वाळतात कारण त्यातील पाण्याची वाफ होते.",
                    "चहा किंवा भात शिजताना भांड्यातून वर येणारी वाफ.",
                    "उन्हाळ्यात तलाव आणि नदीचे पाणी कमी होते."
                ),
                keynote = "सूर्याची उष्णता आणि वाहता वारा बाष्पीभवन जलद करतो!",
                notebookInstruction = "वहीत बाष्पीभवनाची कोणतीही २ घरगुती उदाहरणे लिही.",
                doubtPrompt = "अजून एखादे उदाहरण तुला सुचते का?"
            ),
            LessonPoint(
                index = 2,
                heading = "३. ढग व पाऊस (जलचक्रातील भूमिका)",
                bulletPoints = listOf(
                    "वाफ हलकी असल्यामुळे ती वर आकाशात जाते.",
                    "वर गेल्यानंतर वाफ थंड होते व तिचे छोटे थेंब बनून ढग तयार होतात.",
                    "ढग जड झाले की पाऊस म्हणून जमिनीवर पडतात."
                ),
                keynote = "क्रम: पाणी → वाफ → ढग → पाऊस!",
                notebookInstruction = "वहीत छोटा प्रवाह-आकृती (Flowchart) काढ: पाणी → बाष्पीभवन → ढग → पाऊस.",
                doubtPrompt = "वाफेपासून ढग कसे बनतात हे नीट समजले का?"
            )
        )
    )

    private fun buildPhotosynthesisPlan(language: SpeakLanguage): StructuredLessonPlan = StructuredLessonPlan(
        topicTitle = "प्रकाशसंश्लेषण (Photosynthesis)",
        subject = "Science (विज्ञान)",
        language = language,
        overview = "झाडे स्वतःचे अन्न कसे तयार करतात ते सोप्या मुद्द्यांतून शिकूया.",
        points = listOf(
            LessonPoint(
                index = 0,
                heading = "१. व्याख्या व महत्त्व",
                bulletPoints = listOf(
                    "हिरवी झाडे सूर्यप्रकाशाच्या मदतीने स्वतःचे अन्न तयार करतात, याला प्रकाशसंश्लेषण म्हणतात.",
                    "या क्रियेमुळेच आपल्याला अन्न आणि शुद्ध ऑक्सिजन मिळतो."
                ),
                keynote = "पाने ही झाडाचे 'स्वयंपाकघर' आहेत!",
                notebookInstruction = "वहीत लिही: 'प्रकाशसंश्लेषण = झाडांनी सूर्यप्रकाशात अन्न तयार करण्याची क्रिया.'",
                doubtPrompt = "झाडाचा कोणता भाग स्वयंपाकघर आहे ते समजले का?"
            ),
            LessonPoint(
                index = 1,
                heading = "२. लागणारे घटक (Ingredients)",
                bulletPoints = listOf(
                    "१) सूर्यप्रकाश (Sunlight)",
                    "२) मुळांनी शोषलेले पाणी (Water)",
                    "३) हवेतील कार्बन डायऑक्साइड (CO₂) आणि पानातील हरितद्रव्य"
                ),
                keynote = "सूर्यप्रकाश + पाणी + CO₂ → अन्न + ऑक्सिजन (O₂).",
                notebookInstruction = "वहीत हे सूत्र मोठ्या व स्वच्छ अक्षरात लिहून चौकट कर.",
                doubtPrompt = "चारही घटक तुला लक्षात राहिले का?"
            )
        )
    )

    private fun buildFractionPlan(language: SpeakLanguage): StructuredLessonPlan = StructuredLessonPlan(
        topicTitle = "अपूर्णांक (Fractions)",
        subject = "Mathematics (गणित)",
        language = language,
        overview = "समान तुकडे करून अपूर्णांक सोप्या पद्धतीने समजून घेऊया.",
        points = listOf(
            LessonPoint(
                index = 0,
                heading = "१. अपूर्णांक म्हणजे काय?",
                bulletPoints = listOf(
                    "एखाद्या पूर्ण वस्तूचे समान भाग केल्यावर त्यातील काही भागांना अपूर्णांक म्हणतात.",
                    "उदाहरण: एका भाकरीचे ४ समान तुकडे करून १ तुकडा घेतला तर १/४."
                ),
                keynote = "अपूर्णांक = समान भाग घेतले / एकूण समान भाग.",
                notebookInstruction = "वहीत एक गोल काढून त्याचे ४ समान भाग कर आणि १ भाग रंगवून १/४ लिही.",
                doubtPrompt = "१/४ हे कसे लिहिले जाते ते समजले का?"
            ),
            LessonPoint(
                index = 1,
                heading = "२. अंश व छेद (Numerator & Denominator)",
                bulletPoints = listOf(
                    "रेषेच्या वरची संख्या = अंश (Numerator).",
                    "रेषेच्या खालची संख्या = छेद (Denominator).",
                    "उदा. ३/५ मध्ये ३ हा अंश आणि ५ हा छेद आहे."
                ),
                keynote = "छेद कधीही शून्य (0) नसतो!",
                notebookInstruction = "वहीत लिही: '३/५ → अंश = ३, छेद = ५'.",
                doubtPrompt = "अंश आणि छेद यातला फरक स्पष्ट झाला का?"
            )
        )
    )

    private fun buildGenericDeepPlan(topic: String, language: SpeakLanguage): StructuredLessonPlan = when (language) {
        SpeakLanguage.HINDI -> StructuredLessonPlan(
            topicTitle = topic,
            subject = "General Study",
            language = language,
            overview = "आज हम '$topic' को एक-एक बिंदु से समझेंगे।",
            points = listOf(
                LessonPoint(0, "1. महत्त्व (Importance)", listOf("'$topic' को समझना पढ़ाई और रोज़मर्रा के जीवन में उपयोगी है।", "यह आगे के कठिन पाठों को आसान बनाता है।"), "मुख्य बात: पहले विषय का उद्देश्य समझें।", "कॉपी में लिखो: '$topic का महत्त्व' और 1 कारण लिखो।", "क्या यह पहला बिंदु साफ़ है?"),
                LessonPoint(1, "2. परिभाषा (Definition)", listOf("'$topic' की मूल पहचान इसके नाम और कार्य से होती है।", "इसे छोटे और सरल शब्दों में याद रखें।"), "सूत्र: सरल भाषा में लिखने से जल्दी याद होता है।", "कॉपी में '$topic' की 1 सरल लाइन की परिभाषा लिखो।", "कोई शंका हो तो पूछो!"),
                LessonPoint(2, "3. मुख्य उदाहरण (Examples)", listOf("अपने आसपास के जीवन से '$topic' का 1 उदाहरण जोड़ें।", "उदाहरण देखने से नियम पक्का याद रहता है।"), "उदाहरण के साथ याद की गई बात कभी नहीं भूलती।", "कॉपी में '$topic' के 2 छोटे उदाहरण लिखो।", "क्या तुम अगला बिंदु सीखने के लिए तैयार हो?")
            )
        )
        SpeakLanguage.ENGLISH -> StructuredLessonPlan(
            topicTitle = topic,
            subject = "General Study",
            language = language,
            overview = "Let us study '$topic' step by step.",
            points = listOf(
                LessonPoint(0, "1. Importance", listOf("Understanding '$topic' builds a strong foundation.", "It helps in exams and everyday thinking."), "Keynote: Always ask WHY a topic matters.", "Write the title '$topic' and 1 line on why it matters.", "Is this first point clear?"),
                LessonPoint(1, "2. Core Meaning / Definition", listOf("Break '$topic' into simple words you already know.", "Focus on the main idea first before details."), "Keynote: Simple understanding beats rote memorization.", "Write a 1-sentence definition of '$topic' in your notebook.", "Do you have any doubt about the meaning?"),
                LessonPoint(2, "3. Real-Life Examples & Revision", listOf("Connect '$topic' to 2 everyday Indian examples.", "Review your notes aloud once after writing."), "Keynote: Teaching it back helps you remember longer!", "Write 2 examples of '$topic' and read them aloud.", "Ready to take your Daily Test?")
            )
        )
        SpeakLanguage.MARATHI -> StructuredLessonPlan(
            topicTitle = topic,
            subject = "सामान्य अभ्यास",
            language = language,
            overview = "आज आपण '$topic' हा विषय एका-एका सोप्या मुद्द्याने शिकूया.",
            points = listOf(
                LessonPoint(0, "१. महत्त्व (Importance)", listOf("'$topic' समजून घेतल्यास पुढचे पाठ आणि परीक्षेचे प्रश्न सोपे होतात.", "रोजच्या जीवनाशी जोडले की अभ्यास अधिक मनोरंजक वाटतो."), "महत्त्वाचा मुद्दा: आधी 'का शिकायचे?' हे समजून घे.", "वहीत '$topic' असे शीर्षक टाकून त्याचे महत्त्व एका वाक्यात लिही.", "तुला हा पहिला मुद्दा समजला का? काही शंका असेल तर विचार."),
                LessonPoint(1, "२. व्याख्या व मुख्य कल्पना", listOf("'$topic' चे मूळ स्वरूप सोप्या मराठी शब्दांत समजून घे.", "मोठ्या माहितीचे छोटे तुकडे करून लक्षात ठेव."), "लक्षात ठेव: पाठांतरापेक्षा समजून घेणे जास्त फायद्याचे!", "वहीत '$topic' ची मुख्य कल्पना १-२ सोप्या ओळींत लिही.", "यात काही शंका आहे का?"),
                LessonPoint(2, "३. उदाहरणे व सराव", listOf("घरातील किंवा शाळेतील २ उदाहरणे '$topic' शी जोडून बघ.", "लिहून झाल्यावर एकदा मोठ्याने वाचून सराव कर."), "सराव केल्याने आत्मविश्वास वाढतो!", "वहीत '$topic' ची २ उदाहरणे लिहून मोठ्याने वाच.", "हा मुद्दा लिहून झाला का? पुढे जायचे का?")
            )
        )
    }

    fun answerPointDoubt(
        point: LessonPoint,
        doubtText: String,
        language: SpeakLanguage,
        age: Int = 10
    ): String {
        val level = TeachingLevel.forAge(age)
        return if (level == TeachingLevel.EARLY_LEARNER) {
            when (language) {
                SpeakLanguage.HINDI -> "अरे वाह, बहुत अच्छा पूछा! बस इतना याद रखो: ${point.keynote}।"
                SpeakLanguage.ENGLISH -> "Good question! Just remember this easy line: ${point.keynote}."
                SpeakLanguage.MARATHI -> "अरे वाह बाळा, छान विचारलंस! एवढंच लक्षात ठेव: ${point.keynote}."
            }
        } else {
            when (language) {
                SpeakLanguage.HINDI ->
                    "बहुत अच्छा सवाल! '${point.heading}' के बारे में तुम्हारी शंका '$doubtText' का सरल जवाब है: ${point.keynote} ${point.bulletPoints.firstOrNull().orEmpty()} अब इसे कॉपी में नोट कर लो।"
                SpeakLanguage.ENGLISH ->
                    "Great question! About '${point.heading}' and your doubt '$doubtText': remember that ${point.keynote} ${point.bulletPoints.firstOrNull().orEmpty()} Now write it neatly in your notebook."
                SpeakLanguage.MARATHI ->
                    "खूप छान शंका विचारलीस! '${point.heading}' मधील '$doubtText' याबद्दल सोपे उत्तर असे आहे: ${point.keynote} ${point.bulletPoints.firstOrNull().orEmpty()} आता हे नीट वहीत लिहून 'लिहून झाले / OK' दाब!"
            }
        }
    }

    fun buildDailyTestQuestions(
        studiedPoints: List<StudiedPointEntity>,
        language: SpeakLanguage,
        questionCount: Int,
        age: Int = 10
    ): List<QuizQuestion> {
        val target = questionCount.coerceIn(10, 20)
        val pool = mutableListOf<QuizQuestion>()
        val level = TeachingLevel.forAge(age)

        // Build contextual MCQs directly from today's studied points when available
        studiedPoints.distinctBy { it.topicTitle + it.pointHeading }.forEach { sp ->
            val opts = listOf(
                sp.pointHeading.take(40),
                "केवळ पाठांतर (Only Memorize)",
                "चुकीचा पर्याय (Wrong Option)",
                "काहीही संबंध नाही (None)"
            )
            val qText = when (language) {
                SpeakLanguage.HINDI -> "आज पढ़े गए '${sp.topicTitle}' का कौन सा बिंदु सही है?"
                SpeakLanguage.ENGLISH -> "Which point belongs to '${sp.topicTitle}' studied today?"
                SpeakLanguage.MARATHI -> "आज शिकलेल्या '${sp.topicTitle}' मधील योग्य मुद्दा कोणता?"
            }
            pool.add(
                QuizQuestion(
                    questionMr = qText,
                    questionEn = sp.topicTitle,
                    visualKeyword = sp.topicTitle,
                    emoji = "📘",
                    options = opts,
                    correctIndex = 0,
                    encouragementMr = "शाब्बास! अचूक उत्तर!"
                )
            )
        }

        // Prioritize age-appropriate questions from the curated MCQ bank
        val bank = curatedMcqBank(language).let { list ->
            when (level) {
                TeachingLevel.EARLY_LEARNER, TeachingLevel.PRIMARY -> list.reversed().sortedBy { it.questionMr.length }
                TeachingLevel.MIDDLE_SCHOOL, TeachingLevel.HIGH_SCHOOL -> list.sortedByDescending { it.questionMr.length }
                TeachingLevel.UPPER_PRIMARY -> list
            }
        }
        for (q in bank) {
            if (pool.size >= target) break
            pool.add(q)
        }
        return pool.take(target)
    }

    private fun curatedMcqBank(language: SpeakLanguage): List<QuizQuestion> = when (language) {
        SpeakLanguage.ENGLISH -> listOf(
            QuizQuestion("What does Tense show in a sentence?", "Tense", "tense", "📘", listOf("Time of action", "Color of object", "Size of noun", "Punctuation"), 0, "Great job!"),
            QuizQuestion("How many main types of Tense are there?", "Tense", "tense", "🕒", listOf("2", "3", "4", "5"), 1, "Correct! Present, Past, Future."),
            QuizQuestion("Which sentence is in Future Tense?", "Tense", "tense", "🚀", listOf("I played.", "I play.", "I will play.", "I am playing."), 2, "Awesome! 'will play' shows future."),
            QuizQuestion("Identify Past Tense: 'She ____ to school yesterday.'", "Tense", "tense", "🏫", listOf("walk", "walks", "walked", "will walk"), 2, "Well done!"),
            QuizQuestion("What is water turning into vapor called?", "Science", "evaporation", "💨", listOf("Evaporation", "Freezing", "Melting", "Shadow"), 0, "Correct! Evaporation."),
            QuizQuestion("Which part of a plant makes food?", "Science", "plant", "🌱", listOf("Root", "Leaf", "Stem", "Soil"), 1, "Correct! Green leaves."),
            QuizQuestion("Which planet is our home?", "Science", "solar system", "🌍", listOf("Mars", "Venus", "Earth", "Jupiter"), 2, "Great!"),
            QuizQuestion("What is 1/4 + 1/4?", "Math", "fractions", "🧮", listOf("1/2", "1/8", "3/4", "2"), 0, "Correct!"),
            QuizQuestion("In 3/5, which number is the numerator?", "Math", "fractions", "➗", listOf("3", "5", "8", "2"), 0, "Nice work!"),
            QuizQuestion("Which word shows Present Tense?", "Tense", "tense", "✨", listOf("yesterday", "tomorrow", "now", "last year"), 2, "Correct!"),
            QuizQuestion("Where was Chhatrapati Shivaji Maharaj born?", "History", "raigad", "🏰", listOf("Shivneri", "Raigad", "Sinhagad", "Pratapgad"), 0, "Awesome!"),
            QuizQuestion("Which gas do plants release during photosynthesis?", "Science", "photosynthesis", "🌬️", listOf("Oxygen", "Smoke", "Nitrogen", "Dust"), 0, "Super!"),
            QuizQuestion("What causes day and night on Earth?", "Science", "day night", "🌗", listOf("Earth's rotation", "Wind", "Rain", "Clouds"), 0, "Spot on!"),
            QuizQuestion("Which tense is: 'I eat an apple every day.'?", "Tense", "tense", "🍎", listOf("Present", "Past", "Future", "None"), 0, "Correct!"),
            QuizQuestion("What is 12 + 8?", "Math", "math", "➕", listOf("18", "20", "22", "16"), 1, "Right answer!"),
            QuizQuestion("Which river/water source gives clouds through evaporation?", "Science", "water cycle", "🌊", listOf("Oceans & rivers", "Rocks", "Sand", "Wood"), 0, "Great!"),
            QuizQuestion("What is the past form of 'go'?", "Tense", "tense", "🚶", listOf("goes", "gone", "went", "will go"), 2, "Awesome!"),
            QuizQuestion("How many hours does Earth take to rotate once?", "Science", "day night", "⏰", listOf("12 hours", "24 hours", "30 hours", "7 hours"), 1, "Correct!"),
            QuizQuestion("Which is a helping verb for Future Tense?", "Tense", "tense", "📝", listOf("will", "did", "was", "ate"), 0, "Yes! 'will'."),
            QuizQuestion("What is the denominator in 2/7?", "Math", "fractions", "🔢", listOf("2", "7", "9", "5"), 1, "Well done!")
        )

        SpeakLanguage.HINDI -> listOf(
            QuizQuestion("Tense वाक्य में क्या बताता है?", "Tense", "tense", "📘", listOf("कार्य का समय", "रंग", "आकार", "वजन"), 0, "शाबाश!"),
            QuizQuestion("Tense के मुख्य कितने प्रकार हैं?", "Tense", "tense", "🕒", listOf("2", "3", "4", "5"), 1, "सही उत्तर!"),
            QuizQuestion("इनमें से कौन सा वाक्य Future Tense है?", "Tense", "tense", "🚀", listOf("I played", "I play", "I will play", "I ate"), 2, "बहुत अच्छे!"),
            QuizQuestion("पानी के भाप में बदलने को क्या कहते हैं?", "Science", "evaporation", "💨", listOf("वाष्पीकरण", "जमना", "घर्षण", "परावर्तन"), 0, "शाबाश!"),
            QuizQuestion("पौधे का कौन सा भाग भोजन बनाता है?", "Science", "plant", "🌱", listOf("जड़", "पत्ती", "तना", "मिट्टी"), 1, "बिल्कुल सही!"),
            QuizQuestion("1/4 + 1/4 कितना होता है?", "Math", "fractions", "🧮", listOf("1/2", "1/8", "3/4", "2"), 0, "सही!"),
            QuizQuestion("पृथ्वी किस तारे के चारों ओर घूमती है?", "Science", "solar system", "☀️", listOf("चंद्रमा", "सूर्य", "मंगल", "शनि"), 1, "अच्छी बात!"),
            QuizQuestion("'go' का Past Tense क्या है?", "Tense", "tense", "🚶", listOf("goes", "went", "will go", "going"), 1, "वाह!"),
            QuizQuestion("दिन और रात क्यों होते हैं?", "Science", "day night", "🌗", listOf("पृथ्वी का घूमना", "हवा", "बारिश", "बर्फ"), 0, "सही उत्तर!"),
            QuizQuestion("3/5 में अंश (Numerator) कौन सा है?", "Math", "fractions", "➗", listOf("3", "5", "8", "2"), 0, "शाबाश!"),
            QuizQuestion("छत्रपति शिवाजी महाराज का जन्म कहाँ हुआ?", "History", "raigad", "🏰", listOf("शिवनेरी", "रायगढ़", "सिंहगढ़", "पनहाला"), 0, "सही!"),
            QuizQuestion("प्रकाश संश्लेषण में पौधे कौन सी गैस छोड़ते हैं?", "Science", "photosynthesis", "🌬️", listOf("ऑक्सीजन", "धुआँ", "धूल", "भाप"), 0, "बढ़िया!"),
            QuizQuestion("कौन सा शब्द Present Tense दिखाता है?", "Tense", "tense", "✨", listOf("yesterday", "tomorrow", "now", "before"), 2, "सही!"),
            QuizQuestion("12 + 8 कितना होता है?", "Math", "math", "➕", listOf("18", "20", "22", "16"), 1, "सही!"),
            QuizQuestion("पृथ्वी को एक चक्कर लगाने में कितने घंटे लगते हैं?", "Science", "day night", "⏰", listOf("12 घंटे", "24 घंटे", "48 घंटे", "10 घंटे"), 1, "शाबाश!"),
            QuizQuestion("Future Tense में कौन सा शब्द लगता है?", "Tense", "tense", "📝", listOf("will", "did", "was", "ate"), 0, "सही!"),
            QuizQuestion("2/7 में हर (Denominator) क्या है?", "Math", "fractions", "🔢", listOf("2", "7", "9", "5"), 1, "अच्छे!"),
            QuizQuestion("वाष्प ऊपर ठंडी होकर क्या बनाती है?", "Science", "water cycle", "☁️", listOf("बादल", "पत्थर", "रेत", "पेड़"), 0, "सही!"),
            QuizQuestion("'I eat' कौन सा Tense है?", "Tense", "tense", "🍎", listOf("Present", "Past", "Future", "कोई नहीं"), 0, "बढ़िया!"),
            QuizQuestion("सूर्यमंडल में हमारा ग्रह कौन सा है?", "Science", "solar system", "🌍", listOf("मंगल", "पृथ्वी", "शुक्र", "बुध"), 1, "शाबाश!")
        )

        SpeakLanguage.MARATHI -> listOf(
            QuizQuestion("Tense (काळ) वाक्यात काय दाखवतो?", "English Grammar", "tense", "📘", listOf("क्रियेची वेळ", "रंग", "आकार", "वजन"), 0, "शाब्बास! अचूक उत्तर!"),
            QuizQuestion("Tense चे मुख्य प्रकार किती आहेत?", "English Grammar", "tense", "🕒", listOf("२", "३", "४", "५"), 1, "वाह! Present, Past आणि Future!"),
            QuizQuestion("खालीलपैकी कोणते वाक्य Future Tense (भविष्यकाळ) आहे?", "English Grammar", "tense", "🚀", listOf("I played", "I play", "I will play", "I ate"), 2, "अचूक! 'will play' म्हणजे भविष्यकाळ!"),
            QuizQuestion("पाण्याचे वाफेत रूपांतर होण्याच्या क्रियेला काय म्हणतात?", "Science (विज्ञान)", "evaporation", "💨", listOf("बाष्पीभवन", "गोठणे", "घर्षण", "परावर्तन"), 0, "शाब्बास! बाष्पीभवन!"),
            QuizQuestion("झाडाचा कोणता भाग स्वतःसाठी अन्न तयार करतो?", "Science (विज्ञान)", "plant", "🌱", listOf("मूळ", "पान", "खोड", "माती"), 1, "बरोबर! हिरवी पाने!"),
            QuizQuestion("१/४ + १/४ किती होतात?", "Mathematics (गणित)", "fractions", "🧮", listOf("१/२", "१/८", "३/४", "२"), 0, "अचूक उत्तर!"),
            QuizQuestion("सूर्यमालेतील कोणता ग्रह आपल्यासाठी घर आहे?", "Science (विज्ञान)", "solar system", "🌍", listOf("मंगळ", "पृथ्वी", "शुक्र", "गुरू"), 1, "खूप छान! आपली पृथ्वी!"),
            QuizQuestion("'go' चे Past Tense (भूतकाळी रूप) कोणते?", "English Grammar", "tense", "🚶", listOf("goes", "went", "will go", "going"), 1, "शाब्बास! went!"),
            QuizQuestion("पृथ्वीवर दिवस आणि रात्र कशामुळे होतात?", "Science (विज्ञान)", "day night", "🌗", listOf("पृथ्वीचे स्वतःभोवती फिरणे", "वारा", "पाऊस", "ढग"), 0, "अचूक! परिवलनामुळे!"),
            QuizQuestion("३/५ या अपूर्णांकात अंश (Numerator) कोणता?", "Mathematics (गणित)", "fractions", "➗", listOf("३", "५", "८", "२"), 0, "बरोबर! वरची संख्या म्हणजे अंश!"),
            QuizQuestion("छत्रपती शिवाजी महाराजांचा जन्म कोणत्या किल्ल्यावर झाला?", "History (इतिहास)", "raigad", "🏰", listOf("शिवनेरी", "रायगड", "सिंहगड", "पन्हाळा"), 0, "शाब्बास! शिवनेरी किल्ला!"),
            QuizQuestion("प्रकाशसंश्लेषणात झाडे कोणता वायू बाहेर सोडतात?", "Science (विज्ञान)", "photosynthesis", "🌬️", listOf("ऑक्सिजन", "धूर", "धूळ", "वाफ"), 0, "अचूक! शुद्ध ऑक्सिजन!"),
            QuizQuestion("Present Tense ओळखणारा शब्द कोणता?", "English Grammar", "tense", "✨", listOf("yesterday", "tomorrow", "now", "before"), 2, "शाब्बास! now म्हणजे आता!"),
            QuizQuestion("१२ + ८ किती होतात?", "Mathematics (गणित)", "math", "➕", listOf("१८", "२०", "२२", "१६"), 1, "वाह! २०!"),
            QuizQuestion("पृथ्वीला स्वतःभोवती एक फेरी मारायला किती तास लागतात?", "Science (विज्ञान)", "day night", "⏰", listOf("१२ तास", "२४ तास", "४८ तास", "१० तास"), 1, "बरोबर! २४ तास!"),
            QuizQuestion("Future Tense बनवताना कोणते सहाय्यक क्रियापद वापरतात?", "English Grammar", "tense", "📝", listOf("will", "did", "was", "ate"), 0, "अचूक! 'will'!"),
            QuizQuestion("२/७ या अपूर्णांकात छेद (Denominator) कोणता?", "Mathematics (गणित)", "fractions", "🔢", listOf("२", "७", "९", "५"), 1, "शाब्बास! खालची संख्या म्हणजे छेद!"),
            QuizQuestion("वाफ आकाशात थंड झाल्यावर काय बनते?", "Science (विज्ञान)", "water cycle", "☁️", listOf("ढग", "दगड", "वाळू", "झाड"), 0, "खूप छान! ढग!"),
            QuizQuestion("'I eat a mango.' हे वाक्य कोणत्या काळातील आहे?", "English Grammar", "tense", "🥭", listOf("Present (वर्तमानकाळ)", "Past (भूतकाळ)", "Future (भविष्यकाळ)", "कोणतेही नाही"), 0, "अचूक उत्तर!"),
            QuizQuestion("हिंदवी स्वराज्याची राजधानी कोणता किल्ला होता?", "History (इतिहास)", "raigad", "🚩", listOf("रायगड", "तोरणा", "पन्हाळा", "विजयदुर्ग"), 0, "शाब्बास! किल्ले रायगड!")
        )
    }
}
