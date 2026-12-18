package com.photoedit.app.processing

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicClipTest {
    @Test fun loopsFromSelectedOffsetAcrossEncoderBuffersWithoutSplittingStereoFrames() {
        val clip = MusicClip(48000, 2, 1000)
        val input = ByteBuffer.allocate(50 * 4).apply {
            putInt(48 * 4, 1)
            putInt(49 * 4, 2)
        }
        clip.append(input, skipUs = 1000)
        val output = ByteBuffer.allocate(5 * 4)
        clip.writeFrames(output, 0, 3)
        clip.writeFrames(output, 3, 2)
        output.rewind()
        assertArrayEquals(intArrayOf(1, 2, 1, 2, 1), IntArray(5) { output.getInt() })
    }

    @Test fun stopsAtVideoDuration() {
        val clip = MusicClip(8000, 1, 1)
        clip.append(ByteBuffer.allocate(20), skipUs = 0)
        assertTrue(clip.full)
    }
}
