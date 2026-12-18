package com.musicdownloader.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeLinkTest {
    @Test fun normalizesSharedVideoAndDropsPlaylistAndTracking() {
        val expected = "https://www.youtube.com/watch?v=abcdefghijk"
        assertEquals(expected, YouTubeLink.normalize("分享 https://youtu.be/abcdefghijk?si=example"))
        assertEquals(expected, YouTubeLink.normalize("https://m.youtube.com/watch?list=sample&v=abcdefghijk&t=10"))
        assertEquals(expected, YouTubeLink.normalize("https://www.youtube.com/shorts/abcdefghijk"))
    }

    @Test fun rejectsOtherHostsAndNonVideoLinks() {
        assertNull(YouTubeLink.normalize("https://youtube.com.example.org/watch?v=abcdefghijk"))
        assertNull(YouTubeLink.normalize("https://youtube.com/playlist?list=sample"))
        assertNull(YouTubeLink.normalize("https://youtu.be/abcdefghijk/extra"))
        assertNull(YouTubeLink.normalize("https://www.douyin.com/video/123"))
    }
}
