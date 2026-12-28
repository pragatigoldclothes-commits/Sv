package com.example.services

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.AssistantLanguage
import java.util.Locale
import java.util.UUID

private const val TAG = "SpeechService"

/**
 * Manages real Android SpeechRecognizer (STT) and TextToSpeech (TTS) with
 * Hindi/Hinglish/English locale support, barge-in interruption, and cancellation.
 */
class SpeechService(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    private var speechRate: Float = 1.28f
    private var speechPitch: Float = 1.12f
    private var speechVolume: Float = 1.0f

    var onSpeakingChanged: ((Boolean) -> Unit)? = null
    var onPartialTranscript: ((String) -> Unit)? = null
    var onFinalTranscript: ((String) -> Unit)? = null
    var onRmsChanged: ((Float) -> Unit)? = null
    var onListenError: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    runCatching {
                        tts?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                    }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { onSpeakingChanged?.invoke(true) }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { onSpeakingChanged?.invoke(false) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { onSpeakingChanged?.invoke(false) }
                        }

                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                            mainHandler.post { onSpeakingChanged?.invoke(false) }
                        }
                    })
                    applyLanguage(AssistantLanguage.HINGLISH)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS unavailable: ${e.message}")
            ttsReady = false
        }
    }

    fun updateVoiceConfig(rate: Float, pitch: Float, volume: Float) {
        speechRate = rate.coerceIn(0.85f, 1.75f)
        speechPitch = pitch.coerceIn(0.90f, 1.35f)
        speechVolume = volume.coerceIn(0.40f, 1.0f)
        if (ttsReady) {
            tts?.setSpeechRate(speechRate)
            tts?.setPitch(speechPitch)
        }
    }

    fun ensureAudibleMediaVolume() {
        runCatching {
            val audioManager = context.getSystemService(AudioManager::class.java) ?: return
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (maxVol > 0 && currentVol < (maxVol * 0.5f).toInt()) {
                val targetVol = (maxVol * 0.8f).toInt().coerceIn(1, maxVol)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            }
        }
    }

    fun applyLanguage(language: AssistantLanguage) {
        if (!ttsReady) return
        val locale = when (language) {
            AssistantLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
            AssistantLanguage.HINGLISH,
            AssistantLanguage.ENGLISH -> Locale.forLanguageTag("en-IN")
        }
        val result = tts?.setLanguage(locale)
        val activeLocale = if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
            Locale.US
        } else {
            locale
        }
        selectPreferredVoice(activeLocale)
        tts?.setPitch(speechPitch)
        tts?.setSpeechRate(speechRate)
    }

    private fun selectPreferredVoice(targetLocale: Locale) {
        runCatching {
            val voices = tts?.voices ?: return
            val matching = voices.filter { voice ->
                voice.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                    !voice.isNetworkConnectionRequired
            }
            if (matching.isEmpty()) return
            val preferred = matching.maxByOrNull { voice ->
                var score = voice.quality
                if (voice.locale.country.equals(targetLocale.country, ignoreCase = true)) score += 200
                val name = voice.name.lowercase(Locale.ROOT)
                if (name.contains("female") || name.contains("hie") || name.contains("ene") || name.contains("local")) {
                    score += 50
                }
                score
            }
            if (preferred != null) {
                tts?.voice = preferred
            }
        }
    }

    fun speak(text: String, language: AssistantLanguage) {
        val clean = text
            .replace(Regex("[*_#`]+"), "")
            .take(500)
            .trim()
        if (clean.isBlank()) return
        applyLanguage(language)
        if (!ttsReady) {
            onSpeakingChanged?.invoke(false)
            return
        }
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, speechVolume)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        onSpeakingChanged?.invoke(false)
    }

    fun isRecognizerAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(language: AssistantLanguage) {
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onListenError?.invoke("Speech recognition service unavailable on this device. Use the command bar below.")
                return@post
            }
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                        setRecognitionListener(createListener())
                    }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to start SpeechRecognizer", e)
                onListenError?.invoke("Microphone recognizer busy or unavailable. Try typing a command.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
        }
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            onRmsChanged?.invoke(normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            val msg = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected — tap Mic or type a command."
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed."
                SpeechRecognizer.ERROR_NETWORK -> "Network required for cloud speech recognition."
                else -> "Listening paused — tap Mic to retry."
            }
            onListenError?.invoke(msg)
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            if (best.isNotBlank()) {
                onFinalTranscript?.invoke(best)
            } else {
                onListenError?.invoke("Didn't catch that — please try again.")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotBlank()) {
                onPartialTranscript?.invoke(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun release() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
                tts?.stop()
                tts?.shutdown()
                tts = null
            } catch (_: Exception) {
            }
        }
    }
}
