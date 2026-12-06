package com.beekay.thoughts.ui.thoughts

import android.content.Context
import android.net.Uri
import com.beekay.thoughts.model.Thought
import com.beekay.thoughts.model.ThoughtDao
import com.beekay.thoughts.util.ImageStore
import com.beekay.thoughts.util.encryptThought
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val THOUGHTS_FILE = "thoughts.txt"
private const val PICTURES_DIR = "pictures/"

/** Swaps `dd-MM-yyyy HH:mm:ss` and `yyyy-MM-dd HH:mm:ss` (the transfer format uses the latter). */
private fun swapDateOrder(value: String): String {
    val parts = value.split(" ")
    if (parts.size < 2) return value
    return parts[0].split("-").reversed().joinToString("-") + " " + parts[1]
}

/** Zip import / export. Run on a background dispatcher. */
object ThoughtsTransfer {

    /** Reads thoughts.txt (JSON) and pictures from the zip. Returns the thoughts to insert (text already encrypted). */
    fun importZip(context: Context, uri: Uri): List<Thought> {
        val imagesDir = ImageStore.dir(context)
        val result = mutableListOf<Thought>()
        val input = context.contentResolver.openInputStream(uri) ?: return result
        ZipInputStream(input).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory) {
                    if (name.endsWith(THOUGHTS_FILE)) {
                        val json = zis.readBytes().toString(Charsets.UTF_8)
                        result += parseThoughts(json, imagesDir)
                    } else {
                        // Only keep the last path segment so entries can't escape the images folder.
                        val fileName = name.substringAfterLast('/')
                        if (fileName.isNotBlank()) {
                            File(imagesDir, fileName).outputStream().use { zis.copyTo(it) }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return result
    }

    private fun parseThoughts(json: String, imagesDir: File): List<Thought> {
        val type = object : TypeToken<List<ThoughtDao>>() {}.type
        val items: List<ThoughtDao> = Gson().fromJson(json, type) ?: return emptyList()
        val emptyBytes = byteArrayOf(0)
        return items.mapNotNull {
            try {
                val fileName = when {
                    it.img != null && it.img.isNotEmpty() && !it.img.contentEquals(emptyBytes) -> {
                        File(imagesDir, "${it.id}.png").also { f -> f.writeBytes(it.img) }.name
                    }
                    !it.imgSource.isNullOrEmpty() -> it.imgSource.substringAfterLast("/")
                    else -> null
                }
                val created = swapDateOrder(it.timestamp)
                Thought(
                    id = it.id,
                    thought = encryptThought(it.thoughtText),
                    createdOn = created,
                    updatedOn = created,
                    imgSource = fileName,
                    starred = it.starred
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    /** Writes [thoughts] (decrypted text) and their images to [uri] as a zip. Returns the count written. */
    fun exportZip(context: Context, uri: Uri, thoughts: List<Thought>): Int {
        val dtos = thoughts.map {
            ThoughtDao(
                id = it.id,
                thoughtText = it.thought,
                timestamp = swapDateOrder(it.createdOn),
                imgSource = it.imgSource,
                img = null,
                starred = it.starred
            )
        }
        val output = context.contentResolver.openOutputStream(uri) ?: return 0
        ZipOutputStream(output).use { zos ->
            zos.putNextEntry(ZipEntry(THOUGHTS_FILE))
            zos.write(Gson().toJson(dtos).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            thoughts.mapNotNull { it.imgSource?.takeIf { n -> n.isNotEmpty() } }.distinct().forEach { name ->
                val f = ImageStore.file(context, name)
                if (f.exists()) {
                    zos.putNextEntry(ZipEntry(PICTURES_DIR + name))
                    f.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        return dtos.size
    }
}
