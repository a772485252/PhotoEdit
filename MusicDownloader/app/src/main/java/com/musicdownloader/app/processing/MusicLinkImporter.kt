package com.musicdownloader.app.processing

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

internal data class ImportedMp3(val file: File, val name: String) {
    fun discard() {
        file.delete()
        file.parentFile?.delete()
    }
}
internal class MusicImportFailure(val hint: String) : IOException(hint)

/** A future Douyin implementation can supply the same local MP3 without changing video export. */
internal fun interface MusicLinkImporter {
    suspend fun importAudio(videoUrl: String): ImportedMp3
}

internal class YouTubeMusicImporter(private val context: Context) : MusicLinkImporter {
    override suspend fun importAudio(videoUrl: String): ImportedMp3 = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "music-${UUID.randomUUID()}")
        if (!folder.mkdir()) throw IOException("无法创建音乐缓存")
        val mp3 = File(folder, "audio.mp3")
        var finished = false
        try {
            YoutubeDL.init(context)
            FFmpeg.init(context)
            val request = YoutubeDLRequest(videoUrl).apply {
                addOption("--ignore-config")
                addOption("--no-playlist")
                addOption("--no-simulate")
                addOption("--no-progress")
                addOption("--socket-timeout", 20)
                addOption("--match-filter", "!is_live & !is_upcoming")
                addOption("-f", "bestaudio")
                addOption("-x")
                addOption("--audio-format", "mp3")
                addOption("--audio-quality", "192K")
                addOption("--print", "after_move:title")
                addOption("-o", File(folder, "audio.%(ext)s").absolutePath)
            }
            val result = runInterruptible {
                YoutubeDL.execute(request, processId = folder.name, redirectErrorStream = false)
            }
            if (!mp3.isFile || mp3.length() == 0L) throw MusicImportFailure("没有可用音轨，请选择已发布的非直播视频")
            val title = result.out.trim().lineSequence().first().replace('/', '_').replace('\\', '_')
            finished = true
            ImportedMp3(mp3, title.ifBlank { "YouTube 音乐" } + ".mp3")
        } catch (e: YoutubeDLException) {
            // Never display raw downloader output (URLs and temporary paths).
            val detail = e.message.orEmpty().lowercase()
            throw MusicImportFailure(when {
                "sign in" in detail || "private video" in detail || "403" in detail ->
                    "无法匿名访问该视频，请更换公开链接"
                "no space left" in detail -> "手机空间不足，请清理后重新导入"
                "postprocessing" in detail -> "MP3 转换失败，请尝试其他视频"
                else -> "无法获取 YouTube 音轨，请检查网络或更换视频链接"
            })
        } finally {
            folder.listFiles()?.forEach { if (!finished || it != mp3) it.deleteRecursively() }
            if (!finished) folder.delete()
        }
    }
}
