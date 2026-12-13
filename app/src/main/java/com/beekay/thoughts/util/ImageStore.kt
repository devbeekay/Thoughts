package com.beekay.thoughts.util

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import java.io.File

/** Thought images live in `filesDir/images`. */
object ImageStore {
    private const val DIR = "images"
    private const val TAG = "ImageStore"

    fun dir(context: Context): File = File(context.filesDir, DIR).also { it.mkdirs() }

    fun file(context: Context, name: String): File = File(dir(context), name)

    /** Copies the picked image into the app folder. Returns the stored file name or null on failure. */
    fun copyFromUri(context: Context, uri: Uri): String? = try {
        val mime = context.contentResolver.getType(uri)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
        val target = File(dir(context), "Img_${System.currentTimeMillis()}.$ext")
        val input = context.contentResolver.openInputStream(uri)
        if (input == null) {
            null
        } else {
            input.use { ins -> target.outputStream().use { ins.copyTo(it) } }
            target.name
        }
    } catch (ex: Exception) {
        Log.e(TAG, "Could not copy image", ex)
        null
    }

    fun delete(context: Context, name: String?) {
        if (name.isNullOrEmpty()) return
        val f = file(context, name)
        if (f.exists()) f.delete()
    }
}
