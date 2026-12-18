package com.photoedit.app.processing

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class MusicClip(val rate: Int, val channels: Int, durationMs: Long) {
    private val frameBytes = channels * 2
    private val pcm = ByteArray((durationMs * rate / 1000).toInt() * frameBytes)
    private var size = 0
    val full get() = size == pcm.size
    val empty get() = size == 0

    fun append(buffer: ByteBuffer, skipUs: Long) {
        val skip = minOf(skipUs * rate / 1_000_000, (buffer.remaining() / frameBytes).toLong())
        buffer.position(buffer.position() + skip.toInt() * frameBytes)
        val bytes = minOf(buffer.remaining(), pcm.size - size) / frameBytes * frameBytes
        buffer.get(pcm, size, bytes)
        size += bytes
    }

    fun writeFrames(target: ByteBuffer, start: Int, count: Int) {
        var offset = start * frameBytes % size
        var remaining = count * frameBytes
        while (remaining > 0) {
            val bytes = minOf(size - offset, remaining)
            target.put(pcm, offset, bytes)
            remaining -= bytes
            offset = 0
        }
    }
}

private class InvalidMusicStart : IllegalArgumentException("起播位置没有可用音频，请调小秒数或更换音乐")

internal suspend fun decodeMusic(context: Context, uri: Uri, seconds: Int, durationMs: Long): MusicClip {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(context, uri, null)
        val track = (0 until extractor.trackCount).first {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        }
        extractor.selectTrack(track)
        val format = extractor.getTrackFormat(track)
        val startUs = seconds * 1_000_000L
        if (format.containsKey(MediaFormat.KEY_DURATION) && startUs >= format.getLong(MediaFormat.KEY_DURATION)) {
            throw InvalidMusicStart()
        }
        if (startUs > 0) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val decoder = MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
        try {
            decoder.configure(format, null, null, 0)
            decoder.start()
            return readClip(extractor, decoder, startUs, durationMs)
        } finally {
            decoder.release()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: InvalidMusicStart) {
        throw e
    } catch (e: Exception) {
        throw IllegalArgumentException("无法读取音乐，请更换为可播放的 MP3 或 M4A 文件", e)
    } finally {
        extractor.release()
    }
}

private suspend fun readClip(
    extractor: MediaExtractor, decoder: MediaCodec, startUs: Long, durationMs: Long
): MusicClip {
    val info = MediaCodec.BufferInfo()
    var clip: MusicClip? = null
    var inputEnded = false
    while (clip?.full != true) {
        currentCoroutineContext().ensureActive()
        if (!inputEnded) {
            val index = decoder.dequeueInputBuffer(10_000)
            if (index >= 0) {
                val buffer = requireNotNull(decoder.getInputBuffer(index))
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) {
                    decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    inputEnded = true
                } else {
                    decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                    extractor.advance()
                }
            }
        }
        val index = decoder.dequeueOutputBuffer(info, 10_000)
        if (index < 0) continue
        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
            if (clip == null) {
                val format = decoder.outputFormat
                val rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                require(rate in 8000..96000 && channels in 1..2)
                require(!format.containsKey(MediaFormat.KEY_PCM_ENCODING) ||
                    format.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_16BIT)
                clip = MusicClip(rate, channels, durationMs)
            }
            val data = requireNotNull(decoder.getOutputBuffer(index))
            data.position(info.offset)
            data.limit(info.offset + info.size)
            clip.append(data, (startUs - info.presentationTimeUs).coerceAtLeast(0))
        }
        decoder.releaseOutputBuffer(index, false)
        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
    }
    return clip?.takeUnless { it.empty } ?: throw InvalidMusicStart()
}
