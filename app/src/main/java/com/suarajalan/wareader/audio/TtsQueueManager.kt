package com.suarajalan.wareader.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    val label: String = "",
    val isRepeatable: Boolean = true,
    val preDelayMs: Long = 0L
)

data class TtsPlaybackState(
    val isEngineReady: Boolean = false,
    val hasIndonesianVoice: Boolean = true,
    val isSpeaking: Boolean = false,
    val currentLabel: String? = null,
    val pendingCount: Int = 0,
    val hasLastRepeatableMessage: Boolean = false,
    val lastRepeatableLabel: String? = null
)

/**
 * Sequential FIFO Text-to-Speech queue with transient AudioFocus ducking so navigation
 * apps and music lower smoothly while WhatsApp messages are spoken through headset/Bluetooth.
 */
class TtsQueueManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val queue = ArrayDeque<SpeechItem>()
    private var currentItem: SpeechItem? = null
    private var lastRepeatableItem: SpeechItem? = null
    private var pendingDelayedRunnable: Runnable? = null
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

    fun enqueue(
        text: String,
        speechRate: Float = 1.0f,
        label: String = "",
        isRepeatable: Boolean = true,
        preDelayMs: Long = 0L
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        val item = SpeechItem(
            text = cleaned,
            speechRate = speechRate.coerceIn(0.7f, 1.5f),
            label = label,
            isRepeatable = isRepeatable,
            preDelayMs = preDelayMs.coerceAtLeast(0L)
        )
        enqueueItem(item)
    }

    fun enqueueUrgentWithOptionalRepeat(
        text: String,
        speechRate: Float = 1.0f,
        label: String = "",
        repeatTwice: Boolean
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        val first = SpeechItem(
            text = cleaned,
            speechRate = speechRate.coerceIn(0.7f, 1.5f),
            label = label,
            isRepeatable = true
        )
        enqueueItem(first)

        if (repeatTwice) {
            enqueueItem(
                SpeechItem(
                    text = "Saya ulangi. $cleaned",
                    speechRate = speechRate.coerceIn(0.7f, 1.5f),
                    label = "$label (Ulang)",
                    isRepeatable = false,
                    preDelayMs = 800L
                )
            )
        }
    }

    fun repeatLastMessage(): Boolean {
        val itemToRepeat = synchronized(lock) { lastRepeatableItem } ?: return false
        enqueue(
            text = itemToRepeat.text,
            speechRate = itemToRepeat.speechRate,
            label = itemToRepeat.label.ifEmpty { "Pesan Terakhir" },
            isRepeatable = false
        )
        return true
    }

    private fun enqueueItem(item: SpeechItem) {
        synchronized(lock) {
            if (tts == null) {
                initEngine()
            }
            if (item.isRepeatable) {
                lastRepeatableItem = item
            }
            if (queue.size >= MAX_QUEUE_SIZE) {
                queue.removeFirst()
            }
            queue.addLast(item)
            if (isInitialized && currentItem == null && pendingDelayedRunnable == null) {
                speakNextLocked()
            } else {
                emitStateLocked()
            }
        }
    }

    fun stopAndClear() {
        synchronized(lock) {
            pendingDelayedRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingDelayedRunnable = null
            queue.clear()
            currentItem = null
            tts?.stop()
            abandonFocusLocked()
            emitStateLocked()
        }
    }

    fun shutdown() {
        synchronized(lock) {
            pendingDelayedRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingDelayedRunnable = null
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

        if (next.preDelayMs > 0L) {
            currentItem = next
            emitStateLocked()
            val runnable = Runnable {
                synchronized(lock) {
                    pendingDelayedRunnable = null
                    if (currentItem?.id == next.id) {
                        speakItemNowLocked(next)
                    }
                }
            }
            pendingDelayedRunnable = runnable
            mainHandler.postDelayed(runnable, next.preDelayMs)
            return
        }

        speakItemNowLocked(next)
    }

    private fun speakItemNowLocked(item: SpeechItem) {
        val engine = tts
        if (!isInitialized || engine == null) {
            currentItem = null
            abandonFocusLocked()
            emitStateLocked()
            return
        }

        requestFocusLocked()
        currentItem = item
        engine.setSpeechRate(item.speechRate)

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val result = engine.speak(item.text, TextToSpeech.QUEUE_FLUSH, params, item.id)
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
            pendingCount = queue.size,
            hasLastRepeatableMessage = lastRepeatableItem != null,
            lastRepeatableLabel = lastRepeatableItem?.label?.takeIf { it.isNotBlank() }
        )
    }

    companion object {
        private const val MAX_QUEUE_SIZE = 20
    }
}
