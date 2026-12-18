package com.musicdownloader.app.processing

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore.Audio.Media
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class MusicStore(private val context: Context) {
    suspend fun save(mp3: ImportedMp3): Uri = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(Media.DISPLAY_NAME, mp3.name)
            put(Media.TITLE, mp3.name.removeSuffix(".mp3"))
            put(Media.MIME_TYPE, "audio/mpeg")
            put(Media.IS_MUSIC, 1)
            if (Build.VERSION.SDK_INT >= 29) {
                put(Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/音乐下载")
                put(Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("无法创建音乐文件")
        try {
            val bytes = resolver.openOutputStream(uri)?.use { output ->
                mp3.file.inputStream().use { input -> input.copyTo(output) }
            }
            check(bytes != null && bytes > 0 && bytes == mp3.file.length())
            if (Build.VERSION.SDK_INT >= 29) {
                val published = ContentValues().apply { put(Media.IS_PENDING, 0) }
                check(resolver.update(uri, published, null, null) == 1)
            }
            uri
        } catch (error: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }
}
