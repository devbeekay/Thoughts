package com.beekay.thoughts.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import org.vosk.Model
import org.vosk.Recognizer
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Free-form dictation: AudioRecord (16 kHz mono) -> Vosk. Calls [onPartial] while speaking and
 * [onFinal] exactly once when it ends (about 2 s of silence after speech, a spoken stop phrase,
 * or [stop]). Callbacks arrive on a worker thread. Requires RECORD_AUDIO.
 */
class DictationSession(
    private val context: Context,
    private val model: Model,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val silenceMs: Long = 2000,
    private val maxMs: Long = 120_000,
) {
    @Volatile private var stopRequested = false
    private var worker: Thread? = null

    @SuppressLint("MissingPermission")
    fun start() {
        if (worker != null) return
        worker = thread(name = "dictation") { run() }
    }

    fun stop() { stopRequested = true }

    @SuppressLint("MissingPermission")
    private fun run() {
        val rate = 16000
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) { onError("Microphone not available"); return }
        val record = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, minBuf * 4)
        } catch (e: Exception) { onError(e.message ?: "Microphone error"); return }
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release(); onError("Could not open the microphone"); return
        }
        val recognizer = Recognizer(model, rate.toFloat())
        val committed = StringBuilder()
        var lastPartial = ""
        var heardSpeech = false
        var lastSpeechAt = System.currentTimeMillis()
        val startedAt = lastSpeechAt
        val buf = ShortArray(minBuf)
        try {
            record.startRecording()
            while (!stopRequested) {
                val n = record.read(buf, 0, buf.size)
                if (n < 0) { onError("Microphone read failed"); break }
                if (n == 0) continue
                val now = System.currentTimeMillis()
                var loud = false
                for (i in 0 until n) if (abs(buf[i].toInt()) > 1500) { loud = true; break }
                if (loud) lastSpeechAt = now

                if (recognizer.acceptWaveForm(buf, n)) {
                    val text = WakeWordMatcher.field(recognizer.result, "text")
                    if (text.isNotBlank()) {
                        heardSpeech = true
                        committed.append(' ').append(text)
                        lastPartial = ""
                        val (clean, hit) = WakeWordMatcher.stripStopPhrase(committed.toString())
                        if (hit) { committed.clear().append(clean); break }
                    }
                } else {
                    val partial = WakeWordMatcher.field(recognizer.partialResult, "partial")
                    if (partial.isNotBlank()) {
                        heardSpeech = true
                        lastSpeechAt = now
                        if (partial != lastPartial) {
                            lastPartial = partial
                            val (clean, hit) = WakeWordMatcher.stripStopPhrase("$committed $partial")
                            onPartial(clean.trim())
                            if (hit) { committed.clear().append(clean); lastPartial = ""; break }
                        }
                    }
                }
                if (heardSpeech && now - lastSpeechAt > silenceMs) break
                if (now - startedAt > maxMs) break
            }
            val tail = WakeWordMatcher.field(recognizer.finalResult, "text")
            if (tail.isNotBlank()) committed.append(' ').append(tail)
        } catch (e: Exception) {
            onError(e.message ?: "Dictation failed")
        } finally {
            try { record.stop() } catch (_: Exception) {}
            record.release()
            recognizer.close()
        }
        onFinal(WakeWordMatcher.stripStopPhrase(committed.toString()).first.trim())
    }
}
