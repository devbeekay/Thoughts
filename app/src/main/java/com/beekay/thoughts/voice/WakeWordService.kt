package com.beekay.thoughts.voice

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Handler
import android.os.IBinder
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.beekay.thoughts.MainActivity
import com.beekay.thoughts.R
import com.beekay.thoughts.db.ThoughtDB
import com.beekay.thoughts.model.Thought
import com.beekay.thoughts.util.encryptThought
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.vosk.Model
import org.vosk.Recognizer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Hands-free capture. Phase 1 listens (grammar limited to the wake phrase). On wake it beeps,
 * dictates until silence, saves an encrypted thought and returns to Phase 1. Audio never leaves
 * the device and is never stored.
 */
class WakeWordService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loop: Job? = null
    private var dictation: DictationSession? = null
    @Volatile private var paused = false
    private var once = false
    private lateinit var audioManager: AudioManager
    private var focusRequest: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AudioManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            VoiceSettings.setEnabled(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        once = intent?.getBooleanExtra(EXTRA_ONCE, false) == true
        startInForeground()
        if (loop == null) {
            _running.value = true
            requestFocus()
            loop = scope.launch { listenLoop() }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        dictation?.stop()
        loop?.cancel()
        scope.cancel()
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        _running.value = false
        super.onDestroy()
    }

    private fun startInForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Voice capture", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, WakeWordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val phrase = VoiceSettings.wakePhrase(this)
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_note_add)
            .setContentTitle(if (once) "Listening for your thought" else "Listening for \"$phrase\"")
            .setContentText(if (once) "Speak now; it stops after a pause" else "Say it, then dictate your thought")
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(R.drawable.ic_close, "Stop", stop)
            .build()
        ServiceCompat.startForeground(this, NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
    }

    private fun requestFocus() {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
            )
            .setOnAudioFocusChangeListener { change ->
                paused = change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
            }
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private suspend fun listenLoop() {
        val model = try {
            VoiceModel.get(this)
        } catch (e: Exception) {
            fail("Speech model failed to load: ${e.message}")
            return
        }
        if (once) {
            // Manual trigger: no wake word, one dictation, then stop (zero idle battery).
            beep(ToneGenerator.TONE_PROP_BEEP)
            vibrate()
            val text = dictate(model)
            if (!text.isNullOrBlank()) {
                save(text)
                beep(ToneGenerator.TONE_PROP_ACK)
            } else {
                beep(ToneGenerator.TONE_PROP_NACK)
            }
            stopSelf()
            return
        }
        val phrase = VoiceSettings.wakePhrase(this)
        while (currentCoroutineContext().isActive) {
            val heard = waitForWakePhrase(model, phrase)
            if (!heard) break
            beep(ToneGenerator.TONE_PROP_BEEP)
            vibrate()
            val text = dictate(model)
            if (!text.isNullOrBlank()) {
                save(text)
                beep(ToneGenerator.TONE_PROP_ACK)
            }
        }
    }

    /** Phase 1. Returns true when the wake phrase was heard, false when cancelled or failed. */
    @SuppressLint("MissingPermission")
    private suspend fun waitForWakePhrase(model: Model, phrase: String): Boolean =
        withContext(Dispatchers.IO) {
            val rate = 16000
            val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val record = try {
                AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, minBuf * 4)
            } catch (e: Exception) { fail("Microphone error: ${e.message}"); return@withContext false }
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release(); fail("Could not open the microphone"); return@withContext false
            }
            val grammar = "[\"$phrase\", \"[unk]\"]"
            val recognizer = Recognizer(model, rate.toFloat(), grammar)
            val buf = ShortArray(minBuf)
            var heard = false
            try {
                record.startRecording()
                while (isActive && !heard) {
                    if (paused) { delay(500); continue }
                    val n = record.read(buf, 0, buf.size)
                    if (n < 0) { fail("Microphone read failed"); break }
                    if (n == 0) continue
                    val json = if (recognizer.acceptWaveForm(buf, n)) recognizer.result
                    else recognizer.partialResult
                    val text = WakeWordMatcher.field(json, "text") + " " +
                        WakeWordMatcher.field(json, "partial")
                    if (WakeWordMatcher.matches(text, phrase)) heard = true
                }
            } finally {
                try { record.stop() } catch (_: Exception) {}
                record.release()
                recognizer.close()
            }
            heard
        }

    /** Phase 2. Suspends until dictation ends; returns the recognised text. */
    private suspend fun dictate(model: Model): String? {
        val result = CompletableDeferred<String?>()
        val session = DictationSession(
            context = this, model = model,
            onPartial = {},
            onFinal = { result.complete(it) },
            onError = { msg -> result.complete(null); beep(ToneGenerator.TONE_PROP_NACK); android.util.Log.e(TAG, msg) },
        )
        dictation = session
        session.start()
        return try {
            result.await()
        } finally {
            session.stop()
            dictation = null
        }
    }

    private suspend fun save(text: String) {
        val now = LocalDateTime.now().format(FORMAT)
        ThoughtDB.getDatabase(this).thoughtDAO.insertThought(
            Thought(
                thought = encryptThought(text),
                createdOn = now,
                updatedOn = now,
                imgSource = null,
                starred = false,
            )
        )
    }

    private fun fail(message: String) {
        android.util.Log.e(TAG, message)
        VoiceSettings.setEnabled(this, false)
        beep(ToneGenerator.TONE_PROP_NACK)
        stopSelf()
    }

    private fun beep(tone: Int) {
        try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).apply {
                startTone(tone, 150)
                Handler(mainLooper).postDelayed({ release() }, 400)
            }
        } catch (_: Exception) {}
    }

    private fun vibrate() {
        try {
            getSystemService(VibratorManager::class.java).defaultVibrator
                .vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }

    companion object {
        private const val TAG = "WakeWordService"
        private const val CHANNEL = "voice"
        private const val NOTIF_ID = 4242
        private const val EXTRA_ONCE = "once"
        private const val ACTION_STOP = "com.beekay.thoughts.voice.STOP"
        private val FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")

        private val _running = MutableStateFlow(false)
        val running: StateFlow<Boolean> = _running

        /** Must be called while the app is visible or from a user action (Android 16 microphone FGS rule). */
        fun start(context: Context) {
            VoiceSettings.setEnabled(context, true)
            context.startForegroundService(Intent(context, WakeWordService::class.java))
        }

        /** Manual trigger: capture a single thought, then stop. Not persisted as "always listening". */
        fun captureOnce(context: Context) {
            context.startForegroundService(
                Intent(context, WakeWordService::class.java).putExtra(EXTRA_ONCE, true)
            )
        }

        fun stop(context: Context) {
            VoiceSettings.setEnabled(context, false)
            context.stopService(Intent(context, WakeWordService::class.java))
        }
    }
}
