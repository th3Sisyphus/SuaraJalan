package com.suarajalan.wareader.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class SpeechItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val speechRate: Float = 1.0f,
    val label: String = ""
)

data class TtsPlaybackState(
    val isEngineReady: Boolean = false,
    val hasIndonesianVoice: Boolean = true,
    val isSpeaking: Boolean = false,
    val currentLabel: String? = null,
    val pendingCount: Int = 0
)

/**
 * Sequential FIFO Text-to-Speech queue with transient AudioFocus ducking so navigation
 * apps and music lower smoothly while WhatsApp messages are spoken through headset/Bluetooth.
 */
class TtsQueueManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val lock = Any()
    private val queue = ArrayDeque<SpeechItem>()
    private var currentItem: SpeechItem? = null
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var indonesianAvailable = true

    private val speechAudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(speechAudioAttributes)
        .setAcceptsDelayedFocusGain(false)
        .setOnAudioFocusChangeListener { /* Transient ducking; handled automatically */ }
        .build()

    private var hasAudioFocus = false

    private val _state = MutableStateFlow(TtsPlaybackState())
    val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

    init {
        initEngine()
    }

    private fun initEngine() {
        synchronized(lock) {
            if (tts != null) return
            tts = TextToSpeech(appContext, this)
        }
    }

    override fun onInit(status: Int) {
        synchronized(lock) {
            if (status != TextToSpeech.SUCCESS) {
                isInitialized = false
                emitStateLocked()
                return
            }
            val engine = tts ?: return
            engine.setAudioAttributes(speechAudioAttributes)

            val idLocale = Locale.forLanguageTag("id-ID")
            val langResult = engine.setLanguage(idLocale)
            indonesianAvailable = langResult != TextToSpeech.LANG_MISSING_DATA &&
                langResult != TextToSpeech.LANG_NOT_SUPPORTED
            if (!indonesianAvailable) {
                engine.language = Locale.getDefault()
            }

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    synchronized(lock) {
                        emitStateLocked()
                    }
                }

                override fun onDone(utteranceId: String?) {
                    onUtteranceFinished(utteranceId)
                }

                @Deprecated("Deprecated in Android API")
                override fun onError(utteranceId: String?) {
                    onUtteranceFinished(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    onUtteranceFinished(utteranceId)
                }
            })

            isInitialized = true
            emitStateLocked()
            if (currentItem == null && queue.isNotEmpty()) {
                speakNextLocked()
            }
        }
    }

    fun enqueue(text: String, speechRate: Float = 1.0f, label: String = "") {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        synchronized(lock) {
            if (tts == null) {
                initEngine()
            }
            // Cap queue to avoid stale backlog during heavy bursts
            if (queue.size >= MAX_QUEUE_SIZE) {
                queue.removeFirst()
            }
            queue.addLast(
                SpeechItem(
                    text = cleaned,
                    speechRate = speechRate.coerceIn(0.7f, 1.5f),
                    label = label
                )
            )
            if (isInitialized && currentItem == null) {
                speakNextLocked()
            } else {
                emitStateLocked()
            }
        }
    }

    fun stopAndClear() {
        synchronized(lock) {
            queue.clear()
            currentItem = null
            tts?.stop()
            abandonFocusLocked()
            emitStateLocked()
        }
    }

    fun shutdown() {
        synchronized(lock) {
            queue.clear()
            currentItem = null
            tts?.stop()
            tts?.shutdown()
            tts = null
            isInitialized = false
            abandonFocusLocked()
            emitStateLocked()
        }
    }

    private fun onUtteranceFinished(utteranceId: String?) {
        synchronized(lock) {
            if (currentItem?.id == utteranceId || utteranceId == null) {
                currentItem = null
                if (queue.isNotEmpty()) {
                    speakNextLocked()
                } else {
                    abandonFocusLocked()
                    emitStateLocked()
                }
            }
        }
    }

    private fun speakNextLocked() {
        val engine = tts
        if (!isInitialized || engine == null) return

        val next = queue.removeFirstOrNull()
        if (next == null) {
            currentItem = null
            abandonFocusLocked()
            emitStateLocked()
            return
        }

        requestFocusLocked()
        currentItem = next
        engine.setSpeechRate(next.speechRate)

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val result = engine.speak(next.text, TextToSpeech.QUEUE_FLUSH, params, next.id)
        if (result == TextToSpeech.ERROR) {
            currentItem = null
            if (queue.isNotEmpty()) {
                speakNextLocked()
            } else {
                abandonFocusLocked()
            }
        }
        emitStateLocked()
    }

    private fun requestFocusLocked() {
        if (!hasAudioFocus) {
            val res = audioManager.requestAudioFocus(focusRequest)
            hasAudioFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonFocusLocked() {
        if (hasAudioFocus) {
            audioManager.abandonAudioFocusRequest(focusRequest)
            hasAudioFocus = false
        }
    }

    private fun emitStateLocked() {
        _state.value = TtsPlaybackState(
            isEngineReady = isInitialized,
            hasIndonesianVoice = indonesianAvailable,
            isSpeaking = currentItem != null,
            currentLabel = currentItem?.label?.takeIf { it.isNotBlank() },
            pendingCount = queue.size
        )
    }

    companion object {
        private const val MAX_QUEUE_SIZE = 20
    }
}
