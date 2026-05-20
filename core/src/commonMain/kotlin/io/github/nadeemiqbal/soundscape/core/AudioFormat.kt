package io.github.nadeemiqbal.soundscape.core

public enum class ContainerFormat {
    Wav,
    Mp3,
    Mp4Aac,
    OggOpus,
    Flac,
    Alac,
    WebM,
}

public enum class SampleEncoding {
    PcmInt16,
    PcmInt24,
    PcmInt32,
    PcmFloat32,
}

public data class AudioFormat(
    val container: ContainerFormat,
    val sampleRate: Int,
    val channels: Int,
    val encoding: SampleEncoding = SampleEncoding.PcmInt16,
    val bitrate: Int? = null,
) {
    public companion object {
        public val Cd: AudioFormat = AudioFormat(ContainerFormat.Wav, 44_100, 2, SampleEncoding.PcmInt16)
        public val Voice: AudioFormat = AudioFormat(ContainerFormat.Wav, 16_000, 1, SampleEncoding.PcmInt16)
        public val Studio: AudioFormat = AudioFormat(ContainerFormat.Wav, 48_000, 2, SampleEncoding.PcmFloat32)

        public fun detect(headerBytes: ByteArray): ContainerFormat? {
            if (headerBytes.size < 12) return null
            val b = headerBytes
            return when {
                b[0] == 'R'.code.toByte() && b[1] == 'I'.code.toByte() &&
                    b[2] == 'F'.code.toByte() && b[3] == 'F'.code.toByte() -> ContainerFormat.Wav
                b[0] == 'O'.code.toByte() && b[1] == 'g'.code.toByte() &&
                    b[2] == 'g'.code.toByte() && b[3] == 'S'.code.toByte() -> ContainerFormat.OggOpus
                b[0] == 'f'.code.toByte() && b[1] == 'L'.code.toByte() &&
                    b[2] == 'a'.code.toByte() && b[3] == 'C'.code.toByte() -> ContainerFormat.Flac
                b[0] == 0xFF.toByte() && (b[1].toInt() and 0xE0) == 0xE0 -> ContainerFormat.Mp3
                b[0] == 'I'.code.toByte() && b[1] == 'D'.code.toByte() &&
                    b[2] == '3'.code.toByte() -> ContainerFormat.Mp3
                b[4] == 'f'.code.toByte() && b[5] == 't'.code.toByte() &&
                    b[6] == 'y'.code.toByte() && b[7] == 'p'.code.toByte() -> ContainerFormat.Mp4Aac
                else -> null
            }
        }
    }
}
