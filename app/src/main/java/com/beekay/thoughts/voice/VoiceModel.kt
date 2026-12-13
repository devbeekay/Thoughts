package com.beekay.thoughts.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vosk.Model
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

sealed interface ModelState {
    data object Missing : ModelState
    /** [progress] is 0f..1f, or -1f while unpacking. */
    data class Downloading(val progress: Float) : ModelState
    data object Ready : ModelState
    data class Failed(val message: String) : ModelState
}

/**
 * Downloads the Vosk speech model on first use (about 40 MB, one time), verifies its SHA-256,
 * unpacks it into app storage and shares a single [Model]. Nothing is bundled in the APK.
 */
object VoiceModel {
    private const val NAME = "vosk-model-small-en-us-0.15"
    private const val URL_ZIP = "https://alphacephei.com/vosk/models/$NAME.zip"
    private const val SHA256 = "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"

    private val mutex = Mutex()
    @Volatile private var model: Model? = null
    private val _state = MutableStateFlow<ModelState>(ModelState.Missing)
    val state: StateFlow<ModelState> = _state

    fun isInstalled(context: Context) = File(dir(context), ".complete").exists()

    private fun dir(context: Context) = File(context.applicationContext.filesDir, "vosk/$NAME")

    /** Returns the model, downloading it first if needed. Throws [java.io.IOException] on failure. */
    suspend fun get(context: Context): Model = model ?: mutex.withLock {
        model ?: withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val target = dir(app)
            try {
                if (!File(target, ".complete").exists()) download(app, target)
                Model(target.absolutePath).also {
                    model = it
                    _state.value = ModelState.Ready
                }
            } catch (e: Exception) {
                _state.value = ModelState.Failed(e.message ?: "Could not download the voice model")
                throw e
            }
        }
    }

    fun dismissError() { if (_state.value is ModelState.Failed) _state.value = ModelState.Missing }

    private fun download(app: Context, target: File) {
        _state.value = ModelState.Downloading(0f)
        val zip = File(app.cacheDir, "$NAME.zip")
        val staging = File(app.filesDir, "vosk/.staging")
        try {
            val conn = (URL(URL_ZIP).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000; readTimeout = 30_000
            }
            if (conn.responseCode != 200) throw java.io.IOException("Download failed (HTTP ${conn.responseCode})")
            val total = conn.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            conn.inputStream.use { input ->
                zip.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n); digest.update(buf, 0, n)
                        done += n
                        if (total > 0) _state.value = ModelState.Downloading(done.toFloat() / total)
                    }
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            if (hash != SHA256) throw java.io.IOException("Downloaded model failed verification")

            _state.value = ModelState.Downloading(-1f)
            staging.deleteRecursively(); staging.mkdirs()
            ZipInputStream(zip.inputStream().buffered()).use { zin ->
                generateSequence { zin.nextEntry }.forEach { e ->
                    val rel = e.name.substringAfter("$NAME/", "")
                    if (rel.isEmpty()) return@forEach
                    val out = File(staging, rel).canonicalFile
                    if (!out.path.startsWith(staging.canonicalPath + File.separator)) return@forEach // zip-slip guard
                    if (e.isDirectory) out.mkdirs() else {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { zin.copyTo(it) }
                    }
                }
            }
            File(staging, ".complete").writeText("ok")
            target.deleteRecursively()
            target.parentFile?.mkdirs()
            if (!staging.renameTo(target)) throw java.io.IOException("Could not install the voice model")
        } finally {
            zip.delete()
            staging.deleteRecursively()
        }
    }
}
