package io.github.nadeemiqbal.soundscape.transcription.whisper

import io.github.givimad.whisperjni.WhisperContext
import io.github.givimad.whisperjni.WhisperFullParams
import io.github.givimad.whisperjni.WhisperJNI
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import io.github.nadeemiqbal.soundscape.transcription.TranscriptChunk
import io.github.nadeemiqbal.soundscape.transcription.Transcriber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Path

/**
 * Desktop JVM transcription backed by whisper.cpp via the whisper-jni binding.
 *
 * Usage:
 * ```
 * WhisperTranscriber.installNativeLibs() // once per JVM
 * val transcriber = WhisperTranscriber(modelPath = "/path/to/ggml-base.en.bin")
 * transcriber.transcribe(AudioSource.File("/path/to/audio.wav")).collect { chunk ->
 *     println(chunk.text)
 * }
 * ```
 *
 * Source must be a 16-bit PCM WAV at 16 kHz mono (whisper.cpp's expected format).
 * If your source is something else, pass it through `soundscape-desktop-ffmpeg` first.
 *
 * Models come from [Hugging Face's whisper.cpp model collection](https://huggingface.co/ggerganov/whisper.cpp).
 * `ggml-tiny.en.bin` (~75 MB) is fastest; `ggml-base.en.bin` (~140 MB) is the recommended balance;
 * `ggml-small.en.bin` (~470 MB) approaches medium-quality. soundscape does **not** bundle a model
 * with the artifact: at 75-470 MB they would dominate Maven Central's bandwidth budget and force
 * every consumer to pay the cost whether they need transcription or not. Point at a model file
 * you've pre-downloaded; the README shows a one-liner curl recipe.
 */
public class WhisperTranscriber(
    modelPath: String,
    private val language: String = "en",
) : Transcriber {

    private val jni: WhisperJNI = WhisperJNI().also { jniInstance ->
        WhisperJNI.loadLibrary()
    }
    private val context: WhisperContext = jni.init(Path.of(modelPath))
        ?: throw SoundscapeException.TranscriptionUnavailable("whisper.cpp failed to load model at $modelPath")

    override fun transcribe(audio: AudioSource, locale: String): Flow<TranscriptChunk> = flow {
        val wavPath = when (val s = audio) {
            is AudioSource.File -> s.path
            else -> throw SoundscapeException.TranscriptionUnavailable(
                "WhisperTranscriber requires AudioSource.File pointing at a 16-bit mono 16 kHz WAV. " +
                    "Run the source through soundscape-desktop-ffmpeg first if it is not in that format.",
            )
        }
        val samples = readWavToFloat32(wavPath)
        val params = WhisperFullParams().apply {
            language = this@WhisperTranscriber.language.ifEmpty { locale.substringBefore('-') }
            translate = false
            printRealtime = false
            printProgress = false
            printTimestamps = false
        }
        val rc = jni.full(context, params, samples, samples.size)
        if (rc != 0) {
            throw SoundscapeException.TranscriptionUnavailable("whisper.cpp full() returned $rc")
        }
        val segmentCount = jni.fullNSegments(context)
        for (i in 0 until segmentCount) {
            val text = jni.fullGetSegmentText(context, i)
            val startMs = jni.fullGetSegmentTimestamp0(context, i) * 10L // whisper returns centiseconds
            val endMs = jni.fullGetSegmentTimestamp1(context, i) * 10L
            emit(TranscriptChunk(text = text.trim(), isFinal = true, startMs = startMs, endMs = endMs))
        }
    }

    public fun close() {
        runCatching { jni.free(context) }
    }

    public companion object {
        /**
         * Pre-loads whisper-jni's native libraries. Safe to call multiple times. Called
         * implicitly the first time a [WhisperTranscriber] is constructed; call it explicitly
         * at app start if you want to fail fast on platforms without bundled native libs.
         */
        @JvmStatic
        public fun installNativeLibs() {
            WhisperJNI.loadLibrary()
        }
    }

    /**
     * Reads a 16-bit PCM mono WAV at any sample rate into the float32 buffer whisper.cpp wants
     * (-1..1 normalized). Whisper expects 16 kHz mono; if the file is at a different rate the
     * caller should resample first (use soundscape-desktop-ffmpeg).
     */
    private fun readWavToFloat32(path: String): FloatArray {
        val file = File(path)
        require(file.exists()) { "Audio file not found: $path" }
        FileInputStream(file).use { fis ->
            val header = ByteArray(44)
            require(fis.read(header) == 44) { "Truncated WAV header: $path" }
            require(header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte()) {
                "Not a RIFF/WAV file: $path"
            }
            val data = fis.readBytes()
            val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
            val sampleCount = data.size / 2
            val out = FloatArray(sampleCount)
            for (i in 0 until sampleCount) {
                out[i] = bb.short.toFloat() / 32768f
            }
            return out
        }
    }
}
