package io.github.nadeemiqbal.soundscape.desktopffmpeg

import io.github.nadeemiqbal.soundscape.core.AudioSource
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.Frame
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ShortBuffer

/**
 * Decodes an `AudioSource.File` or `AudioSource.Url` through FFmpeg, producing 16-bit PCM
 * little-endian audio at the source's native sample rate / channel count. The output is either
 * a raw `FloatArray` (samples normalized to `-1.0..1.0`) or a 16-bit WAV file on disk, so
 * downstream consumers can play AAC, ALAC, M4A, Opus, etc. on Desktop JVM where JavaSound's
 * built-in SPIs do not cover them.
 *
 * This is a v0.3 stop-gap before the JavaSound `AudioFileReader` SPI in v0.4 lets us register
 * the FFmpeg-backed decoder transparently with `AudioSystem.getAudioInputStream(...)`.
 */
public object FfmpegDecoder {

    public data class DecodedAudio(
        val samples: FloatArray,
        val sampleRate: Int,
        val channels: Int,
    ) {
        override fun equals(other: Any?): Boolean =
            this === other || (other is DecodedAudio && samples.contentEquals(other.samples) && sampleRate == other.sampleRate && channels == other.channels)
        override fun hashCode(): Int = 31 * (31 * samples.contentHashCode() + sampleRate) + channels
    }

    /** Decodes the entire audio source into a normalized `FloatArray`. */
    public fun decode(source: AudioSource): DecodedAudio {
        val locator = when (source) {
            is AudioSource.File -> source.path
            is AudioSource.Url -> source.url
            else -> error("FfmpegDecoder requires AudioSource.File or AudioSource.Url")
        }
        val grabber = FFmpegFrameGrabber(locator)
        grabber.audioChannels = 2
        grabber.sampleFormat = org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_S16
        grabber.start()
        try {
            val sr = grabber.sampleRate.takeIf { it > 0 } ?: 44_100
            val ch = grabber.audioChannels.takeIf { it > 0 } ?: 2
            val accumulator = ByteArrayOutputStream()
            while (true) {
                val frame = grabber.grabSamples() ?: break
                val sampleBuffers = frame.samples ?: continue
                sampleBuffers.forEach { buf ->
                    if (buf is ShortBuffer) {
                        val bytes = ByteArray(buf.remaining() * 2)
                        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                        while (buf.hasRemaining()) bb.putShort(buf.get())
                        accumulator.write(bytes)
                    }
                }
            }
            val bytes = accumulator.toByteArray()
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val sampleCount = bytes.size / 2
            val samples = FloatArray(sampleCount) { bb.short.toFloat() / 32768f }
            return DecodedAudio(samples = samples, sampleRate = sr, channels = ch)
        } finally {
            runCatching { grabber.stop() }
            runCatching { grabber.release() }
        }
    }

    /**
     * Decodes [source] and writes a 16-bit PCM mono 16 kHz WAV file at [outPath] - the exact
     * format whisper.cpp expects for [io.github.nadeemiqbal.soundscape.transcription.whisper].
     * Returns the path written.
     */
    public fun decodeToWhisperWav(source: AudioSource, outPath: String): String {
        val locator = when (source) {
            is AudioSource.File -> source.path
            is AudioSource.Url -> source.url
            else -> error("decodeToWhisperWav requires AudioSource.File or AudioSource.Url")
        }
        val grabber = FFmpegFrameGrabber(locator).apply {
            audioChannels = 1
            sampleFormat = org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_S16
            sampleRate = 16_000
        }
        grabber.start()
        val file = File(outPath).apply { parentFile?.mkdirs() }
        DataOutputStream(file.outputStream()).use { out ->
            // Reserved WAV header - we patch the lengths at the end.
            out.writeBytes("RIFF"); writeIntLE(out, 0); out.writeBytes("WAVE")
            out.writeBytes("fmt "); writeIntLE(out, 16); writeShortLE(out, 1); writeShortLE(out, 1)
            writeIntLE(out, 16_000); writeIntLE(out, 16_000 * 2); writeShortLE(out, 2); writeShortLE(out, 16)
            out.writeBytes("data"); writeIntLE(out, 0)
            var dataBytes = 0L
            try {
                while (true) {
                    val frame = grabber.grabSamples() ?: break
                    val sampleBuffers = frame.samples ?: continue
                    sampleBuffers.forEach { buf ->
                        if (buf is ShortBuffer) {
                            val bytes = ByteArray(buf.remaining() * 2)
                            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                            while (buf.hasRemaining()) bb.putShort(buf.get())
                            out.write(bytes)
                            dataBytes += bytes.size
                        }
                    }
                }
            } finally {
                runCatching { grabber.stop() }
                runCatching { grabber.release() }
            }
            out.flush()
            RandomAccessFile(file, "rw").use { raf ->
                raf.seek(4); writeIntLE(raf, (36L + dataBytes).toInt())
                raf.seek(40); writeIntLE(raf, dataBytes.toInt())
            }
        }
        return outPath
    }

    private fun writeIntLE(out: DataOutputStream, v: Int) {
        out.write(v and 0xFF); out.write((v ushr 8) and 0xFF); out.write((v ushr 16) and 0xFF); out.write((v ushr 24) and 0xFF)
    }
    private fun writeShortLE(out: DataOutputStream, v: Int) {
        out.write(v and 0xFF); out.write((v ushr 8) and 0xFF)
    }
    private fun writeIntLE(f: RandomAccessFile, v: Int) {
        f.write(v and 0xFF); f.write((v ushr 8) and 0xFF); f.write((v ushr 16) and 0xFF); f.write((v ushr 24) and 0xFF)
    }
}
