package com.beekay.thoughts.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vosk.Model
import java.io.File

/** Unpacks the bundled Vosk model (assets/model-en-us) once and shares a single [Model]. */
object VoiceModel {
    private const val ASSET_DIR = "model-en-us"
    private val mutex = Mutex()
    @Volatile private var model: Model? = null

    suspend fun get(context: Context): Model = model ?: mutex.withLock {
        model ?: withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val target = File(app.filesDir, "vosk/$ASSET_DIR")
            val marker = File(target, ".complete")
            if (!marker.exists()) {
                target.deleteRecursively()
                copyAsset(app, ASSET_DIR, target)
                marker.writeText("ok")
            }
            Model(target.absolutePath).also { model = it }
        }
    }

    private fun copyAsset(context: Context, path: String, dest: File) {
        val children = context.assets.list(path).orEmpty()
        if (children.isEmpty()) {
            dest.parentFile?.mkdirs()
            context.assets.open(path).use { input -> dest.outputStream().use { input.copyTo(it) } }
        } else {
            dest.mkdirs()
            children.forEach { copyAsset(context, "$path/$it", File(dest, it)) }
        }
    }
}
