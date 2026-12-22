package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.NetworkHelper
import com.example.data.SpeakLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "VoiceController"

enum class MouthViseme {
    CLOSED,
    HALF_OPEN,
    OPEN_WIDE,
    ROUND_O
}

class VoiceController(private val context: Context) : TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsReady = false
    private var pendingSpeech: Pair<String, SpeakLanguage>? = null
    private var lipSyncFallbackJob: Job? = null
    @Volatile
    private var lastRangeStartMs: Long = 0L

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _speechRate = MutableStateFlow(0.94f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _voiceStatusMessage = MutableStateFlow<String?>(null)
    val voiceStatusMessage: StateFlow<String?> = _voiceStatusMessage.asStateFlow()

    private val _mouthViseme = MutableStateFlow(MouthViseme.CLOSED)
    val mouthViseme: StateFlow<MouthViseme> = _mouthViseme.asStateFlow()

    private val _spokenCharIndex = MutableStateFlow(0)
    val spokenCharIndex: StateFlow<Int> = _spokenCharIndex.asStateFlow()

    private val _activeUtteranceText = MutableStateFlow("")
    val activeUtteranceText: StateFlow<String> = _activeUtteranceText.asStateFlow()

    private val _activeVoiceName = MutableStateFlow("mr-IN")
    val activeVoiceName: StateFlow<String> = _activeVoiceName.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            selectBestFemaleVoiceFor(SpeakLanguage.MARATHI)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    lastRangeStartMs = 0L
                    _spokenCharIndex.value = 0
                    _isSpeaking.value = true
                    _mouthViseme.value = MouthViseme.HALF_OPEN
                    startLipSyncFallbackTicker()
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    val activeText = _activeUtteranceText.value
                    if (activeText.isEmpty()) return
                    lastRangeStartMs = System.currentTimeMillis()
                    val safeEnd = end.coerceIn(0, activeText.length)
                    val safeStart = start.coerceIn(0, safeEnd)
                    _spokenCharIndex.value = safeEnd
                    val segment = activeText.substring(safeStart, safeEnd)
                    _mouthViseme.value = visemeForSegment(segment)
                }

                override fun onDone(utteranceId: String?) {
                    finishSpeakingState()
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    finishSpeakingState(revealAll = !interrupted)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finishSpeakingState(revealAll = true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    finishSpeakingState(revealAll = true)
                }
            })
            // Flush any queued speech requested before TTS finished booting
            pendingSpeech?.let { (text, lang) ->
                pendingSpeech = null
                speak(text, lang)
            }
        } else {
            Log.w(TAG, "TTS init failed with status $status")
            pendingSpeech = null
        }
    }

    private fun finishSpeakingState(revealAll: Boolean = true) {
        lipSyncFallbackJob?.cancel()
        lipSyncFallbackJob = null
        _isSpeaking.value = false
        _mouthViseme.value = MouthViseme.CLOSED
        if (revealAll) {
            _spokenCharIndex.value = _activeUtteranceText.value.length
        }
    }

    /**
     * Smooth fallback syllable & typewriter progression for API 24–25 or TTS engines
     * that do not emit onRangeStart callbacks. If real onRangeStart events are arriving,
     * this ticker stays idle and lets TTS drive both mouth visemes and typewriter index directly.
     */
    private fun startLipSyncFallbackTicker() {
        lipSyncFallbackJob?.cancel()
        lipSyncFallbackJob = scope.launch {
            var syllableStep = 0
            while (_isSpeaking.value) {
                val activeText = _activeUtteranceText.value
                val msPerChar = (58f / _speechRate.value.coerceIn(0.65f, 1.35f)).toLong().coerceIn(36L, 105L)
                delay(msPerChar)
                if (!_isSpeaking.value) break

                val sinceRealEvent = System.currentTimeMillis() - lastRangeStartMs
                val useFallback = lastRangeStartMs == 0L || sinceRealEvent > 480L
                if (useFallback && activeText.isNotEmpty()) {
                    val nextIdx = (_spokenCharIndex.value + 1).coerceAtMost(activeText.length)
                    _spokenCharIndex.value = nextIdx
                    val ch = activeText[(nextIdx - 1).coerceAtLeast(0)]
                    if (ch == ' ' || ch == ',' || ch == '.' || ch == '।' || ch == '?' || ch == '!') {
                        if (ch == ',' || ch == '.' || ch == '।' || ch == '?' || ch == '!') {
                            _mouthViseme.value = MouthViseme.CLOSED
                        }
                    } else if (syllableStep % 2 == 0) {
                        _mouthViseme.value = visemeForChar(ch)
                    }
                    syllableStep++
                }
            }
            _mouthViseme.value = MouthViseme.CLOSED
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.65f, 1.35f)
        _speechRate.value = clamped
        tts?.setSpeechRate(clamped)
    }

    fun previewLanguage(language: SpeakLanguage) {
        if (isTtsReady) {
            selectBestFemaleVoiceFor(language)
        }
    }

    private fun scoreVoice(voice: Voice, targetLocale: Locale, isOnline: Boolean): Int {
        val voiceLang = voice.locale.language.lowercase(Locale.ROOT)
        val targetLang = targetLocale.language.lowercase(Locale.ROOT)
        if (voiceLang != targetLang) return Int.MIN_VALUE

        val features = voice.features.orEmpty().map { it.lowercase(Locale.ROOT) }
        if ("notinstalled" in features) return Int.MIN_VALUE

        val name = voice.name.lowercase(Locale.ROOT)
        var score = 0

        // Exact region match (e.g. mr-IN over generic mr)
        if (voice.locale.country.equals(targetLocale.country, ignoreCase = true)) {
            score += 100
        }

        // Quality ranking: prioritize neural / very high quality voices
        score += when (voice.quality) {
            Voice.QUALITY_VERY_HIGH -> 70
            Voice.QUALITY_HIGH -> 45
            Voice.QUALITY_NORMAL -> 20
            else -> 0
        }

        // Prefer Google Neural / WaveNet network voices when online
        if ("network" in name || voice.isNetworkConnectionRequired) {
            score += if (isOnline) 28 else -40
        }

        // Female warm voice heuristics for Google Cloud / Android TTS voices
        val femaleHints = listOf(
            "wavenet-a", "wavenet-c", "neural2-a", "neural2-c", "standard-a", "standard-c",
            "female", "-mrf", "-mra", "-mrc", "-hif", "-hia", "-hic", "natural", "studio"
        )
        if (femaleHints.any { it in name }) {
            score += 35
        }
        val maleHints = listOf("wavenet-b", "wavenet-d", "-male", "_male", "male-", "man-")
        if (maleHints.any { it in name }) {
            score -= 30
        }

        return score
    }

    private fun selectBestFemaleVoiceFor(language: SpeakLanguage) {
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(language.code)
        val result = engine.setLanguage(locale)
        var effectiveLocale = locale
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackLocale = when (language) {
                SpeakLanguage.MARATHI -> Locale.forLanguageTag("hi-IN")
                SpeakLanguage.HINDI -> Locale.forLanguageTag("en-IN")
                SpeakLanguage.ENGLISH -> Locale.forLanguageTag("en-US")
            }
            val fbResult = engine.setLanguage(fallbackLocale)
            effectiveLocale = if (fbResult == TextToSpeech.LANG_MISSING_DATA || fbResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.forLanguageTag("en-IN"))
                Locale.forLanguageTag("en-IN")
            } else {
                fallbackLocale
            }
        }
        try {
            val isOnline = NetworkHelper.isInternetAvailable(context)
            val bestVoice = engine.voices.orEmpty()
                .map { it to scoreVoice(it, effectiveLocale, isOnline) }
                .filter { (_, score) -> score > Int.MIN_VALUE }
                .maxByOrNull { (_, score) -> score }
                ?.first

            if (bestVoice != null) {
                engine.voice = bestVoice
                _activeVoiceName.value = friendlyVoiceLabel(bestVoice, effectiveLocale)
                Log.d(TAG, "Selected voice: ${bestVoice.name} (quality=${bestVoice.quality}, net=${bestVoice.isNetworkConnectionRequired})")
            } else {
                _activeVoiceName.value = effectiveLocale.toLanguageTag()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to rank specific voices", e)
            _activeVoiceName.value = effectiveLocale.toLanguageTag()
        }
        // Subtle warm Indian female teacher pitch (natural, never squeaky/robotic)
        engine.setPitch(1.03f)
        engine.setSpeechRate(_speechRate.value)
    }

    private fun friendlyVoiceLabel(voice: Voice, locale: Locale): String {
        val name = voice.name.lowercase(Locale.ROOT)
        val tier = when {
            "neural" in name || "wavenet" in name || voice.quality >= Voice.QUALITY_VERY_HIGH -> "HD"
            "network" in name -> "Natural"
            else -> "Standard"
        }
        return "${locale.toLanguageTag()} • $tier"
    }

    fun speak(text: String, language: SpeakLanguage = SpeakLanguage.MARATHI) {
        val cleaned = prepareTextForNaturalSpeech(text)
        if (cleaned.isBlank()) return
        _activeUtteranceText.value = cleaned
        _spokenCharIndex.value = 0
        if (!isTtsReady) {
            pendingSpeech = cleaned to language
            return
        }
        selectBestFemaleVoiceFor(language)
        val params = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Bundle() else null
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, "my_ai_teacher_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        pendingSpeech = null
        lipSyncFallbackJob?.cancel()
        lipSyncFallbackJob = null
        tts?.stop()
        _isSpeaking.value = false
        _mouthViseme.value = MouthViseme.CLOSED
    }

    fun startListening(
        language: SpeakLanguage,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("या डिव्हाइसवर व्हॉइस ओळख (Speech Recognition) उपलब्ध नाही.")
            return
        }
        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _voiceStatusMessage.value = "AI Teacher ऐकत आहेत... बोला!"
                    }

                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _voiceStatusMessage.value = null
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _voiceStatusMessage.value = null
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "आवाज स्पष्ट ऐकू आला नाही. पुन्हा प्रयत्न करा."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "वेळ संपली. माईक दाबून पुन्हा बोला."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "व्हॉइस ओळखीसाठी इंटरनेट कनेक्शन आवश्यक आहे."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "माईक परवानगी आवश्यक आहे."
                            else -> "आवाज ओळखता आला नाही. पुन्हा बोला."
                        }
                        onError(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _voiceStatusMessage.value = null
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                        if (!text.isNullOrBlank()) {
                            onResult(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.code)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.code)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            _voiceStatusMessage.value = null
            Log.e(TAG, "Speech recognition start error", e)
            onError("माईक सुरू करता आला नाही.")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _voiceStatusMessage.value = null
    }

    fun release() {
        stopSpeaking()
        scope.cancel()
        tts?.shutdown()
        tts = null
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    companion object {
        /**
         * Strips markdown/control symbols and cleans punctuation spacing so Marathi TTS
         * produces natural pauses and fluent diction without reading formatting characters aloud.
         */
        fun prepareTextForNaturalSpeech(raw: String): String {
            return raw
                .replace(Regex("[*_#`~]"), "")
                .replace(Regex("\\s*[•·]\\s*"), ", ")
                .replace(Regex("\\s+([,.?!।])"), "$1")
                .replace(Regex("([,.?!।])([^\\s\\d])"), "$1 $2")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        /**
         * Maps Devanagari/Latin phonetic cues to realistic lip-sync mouth visemes.
         */
        fun visemeForSegment(segment: String): MouthViseme {
            if (segment.isBlank()) return MouthViseme.CLOSED
            // Prioritize distinctive vowel matras inside the spoken word/syllable
            for (ch in segment) {
                when (ch) {
                    'आ', 'ा', 'ऐ', 'ै' -> return MouthViseme.OPEN_WIDE
                    'ओ', 'ो', 'औ', 'ौ', 'उ', 'ु', 'ऊ', 'ू' -> return MouthViseme.ROUND_O
                }
            }
            for (ch in segment) {
                val mapped = visemeForChar(ch)
                if (mapped != MouthViseme.CLOSED) return mapped
            }
            return MouthViseme.CLOSED
        }

        fun visemeForChar(ch: Char): MouthViseme = when (ch.lowercaseChar()) {
            'आ', 'ा', 'ऐ', 'ै', 'a' -> MouthViseme.OPEN_WIDE
            'ओ', 'ो', 'औ', 'ौ', 'उ', 'ु', 'ऊ', 'ू', 'o', 'u', 'w' -> MouthViseme.ROUND_O
            'म', 'प', 'ब', 'भ', 'फ', 'm', 'p', 'b', ' ', ',', '.', '।', '?', '!', ':' -> MouthViseme.CLOSED
            else -> MouthViseme.HALF_OPEN
        }
    }
}
