package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.NyayaLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceAdvocateManager(context: Context) {

    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    @Volatile private var ttsFailed = false
    @Volatile private var pendingSpeech: Pair<String, NyayaLanguage>? = null
    private var lastSpokenText: String? = null
    private var lastLanguage: NyayaLanguage = NyayaLanguage.EN

    private val _listening = MutableStateFlow(false)
    val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                ttsFailed = false
                pendingSpeech?.let { (text, lang) ->
                    pendingSpeech = null
                    speak(text, lang)
                }
            } else {
                ttsReady = false
                ttsFailed = true
                if (pendingSpeech != null) {
                    pendingSpeech = null
                    _voiceError.value = "Text-to-Speech engine is unavailable on this device."
                }
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _speaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _speaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _speaking.value = false
            }
        })
    }

    fun startListening(
        language: NyayaLanguage,
        onResultText: (String) -> Unit,
        onPartialText: (String) -> Unit = {}
    ) {
        _voiceError.value = null
        // Stop any active TTS playback to avoid microphone feedback / audio conflict
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _voiceError.value = "Speech recognition service is unavailable on this device."
            return
        }
        stopListening()

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _listening.value = true
                    _rmsLevel.value = 0.1f
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    // Normalize SpeechRecognizer dB range roughly [-2, 10] -> [0f, 1f]
                    _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _listening.value = false
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _listening.value = false
                    _rmsLevel.value = 0f
                    if (error != SpeechRecognizer.ERROR_CLIENT) {
                        _voiceError.value = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH ->
                                "Did not catch that clearly. Please speak again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "No speech detected. Tap the mic and speak clearly."
                            SpeechRecognizer.ERROR_AUDIO ->
                                "Microphone audio capture error."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission is required for voice input."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "Voice recognizer is busy. Wait a second and tap again."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Voice recognition requires an active network connection."
                            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                                "${language.label} voice pack unavailable on this device — try English or install it in Google Speech settings."
                            SpeechRecognizer.ERROR_SERVER ->
                                "Speech recognition service temporarily unavailable."
                            else -> "Voice input could not complete (code $error)."
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    _listening.value = false
                    _rmsLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()?.trim().orEmpty()
                    if (spoken.isNotEmpty()) {
                        onResultText(spoken)
                    } else {
                        _voiceError.value = "Did not catch that clearly. Please speak again."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()?.trim().orEmpty()
                    if (partial.isNotEmpty()) {
                        onPartialText(partial)
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _listening.value = false
            _rmsLevel.value = 0f
            _voiceError.value = e.localizedMessage ?: "Unable to start speech recognition."
        }
    }

    fun stopListening() {
        _listening.value = false
        _rmsLevel.value = 0f
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    fun speak(text: String, language: NyayaLanguage) {
        if (text.isBlank()) return
        // Stop active mic listening to avoid audio conflict
        stopListening()
        if (ttsFailed) {
            _voiceError.value = "Text-to-Speech engine is unavailable on this device."
            return
        }
        val cleanText = text
            .replace(Regex("[*#`>]"), " ")
            .replace(Regex("https?://\\S+"), "official link")
            .take(3500)

        lastSpokenText = cleanText
        lastLanguage = language

        if (!ttsReady) {
            pendingSpeech = cleanText to language
            return
        }

        val locale = Locale.forLanguageTag(language.bcp47)
        val availability = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            tts?.language = locale
        } else {
            tts?.language = Locale.forLanguageTag("en-IN")
            if (language != NyayaLanguage.EN) {
                _voiceError.value = "${language.label} TTS voice not installed; reading in English."
            }
        }

        _speaking.value = true
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "nyaya_tts_${System.currentTimeMillis()}")
    }

    fun repeatLast() {
        val last = lastSpokenText
        if (last.isNullOrBlank()) {
            _voiceError.value = "Nothing spoken yet. Tap Speak on any AI reply first."
            return
        }
        speak(last, lastLanguage)
    }

    fun stopSpeaking() {
        pendingSpeech = null
        _speaking.value = false
        tts?.stop()
    }

    fun reportError(message: String) {
        if (message.isNotBlank()) {
            _voiceError.value = message
        }
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        stopListening()
        stopSpeaking()
        tts?.shutdown()
        tts = null
    }
}
