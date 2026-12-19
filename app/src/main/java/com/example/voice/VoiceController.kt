package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.SpeakLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "VoiceController"

class VoiceController(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsReady = false
    private var pendingSpeech: Pair<String, SpeakLanguage>? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _speechRate = MutableStateFlow(0.95f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _voiceStatusMessage = MutableStateFlow<String?>(null)
    val voiceStatusMessage: StateFlow<String?> = _voiceStatusMessage.asStateFlow()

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
            selectFemaleVoiceFor(SpeakLanguage.MARATHI)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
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

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.65f, 1.35f)
        _speechRate.value = clamped
        tts?.setSpeechRate(clamped)
    }

    fun previewLanguage(language: SpeakLanguage) {
        if (isTtsReady) {
            selectFemaleVoiceFor(language)
        }
    }

    private fun selectFemaleVoiceFor(language: SpeakLanguage) {
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(language.code)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Graceful regional fallback: Hindi -> Marathi -> en-IN
            val fallbackLocale = when (language) {
                SpeakLanguage.MARATHI -> Locale.forLanguageTag("hi-IN")
                SpeakLanguage.HINDI -> Locale.forLanguageTag("en-IN")
                SpeakLanguage.ENGLISH -> Locale.forLanguageTag("en-US")
            }
            val fbResult = engine.setLanguage(fallbackLocale)
            if (fbResult == TextToSpeech.LANG_MISSING_DATA || fbResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.forLanguageTag("en-IN"))
            }
        }
        try {
            val matchingVoices = engine.voices.orEmpty().filter { voice ->
                voice.locale.language.equals(locale.language, ignoreCase = true)
            }
            val preferredFemale = matchingVoices.firstOrNull { voice ->
                val name = voice.name.lowercase(Locale.ROOT)
                "female" in name || "wavenet-a" in name || "wavenet-c" in name ||
                    "standard-a" in name || "standard-c" in name || "mra" in name || "hia" in name
            } ?: matchingVoices.firstOrNull()
            if (preferredFemale != null) {
                engine.voice = preferredFemale
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to pick specific voice", e)
        }
        engine.setPitch(1.06f) // Warm Indian female teacher tone
        engine.setSpeechRate(_speechRate.value)
    }

    fun speak(text: String, language: SpeakLanguage = SpeakLanguage.MARATHI) {
        if (text.isBlank()) return
        if (!isTtsReady) {
            pendingSpeech = text to language
            return
        }
        selectFemaleVoiceFor(language)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "my_ai_teacher_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        pendingSpeech = null
        tts?.stop()
        _isSpeaking.value = false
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
                        _voiceStatusMessage.value = "MY AI TEACHER ऐकत आहेत... बोला!"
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
        tts?.shutdown()
        tts = null
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}
