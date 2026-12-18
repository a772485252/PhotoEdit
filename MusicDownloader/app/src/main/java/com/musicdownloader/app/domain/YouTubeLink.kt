package com.musicdownloader.app.domain

import java.net.URI

/** Only pass a canonical single-video URL to the downloader, never the share text. */
object YouTubeLink {
    private val videoId = Regex("[A-Za-z0-9_-]{11}")
    private val url = Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE)

    fun normalize(text: String): String? {
        val raw = url.find(text)?.value ?: return null
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        if (uri.rawUserInfo != null || uri.port != -1) return null
        val path = uri.rawPath.trimEnd('/')
        val id = when (uri.host?.lowercase()) {
            "youtu.be" -> path.removePrefix("/")
            "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com" -> when {
                path == "/watch" -> uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.drop(2)
                path.startsWith("/shorts/") -> path.removePrefix("/shorts/")
                path.startsWith("/embed/") -> path.removePrefix("/embed/")
                else -> null
            }
            else -> null
        } ?: return null
        if (!videoId.matches(id)) return null
        return "https://www.youtube.com/watch?v=$id"
    }
}
