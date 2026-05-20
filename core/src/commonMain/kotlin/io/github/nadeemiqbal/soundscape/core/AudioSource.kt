package io.github.nadeemiqbal.soundscape.core

public interface AudioSource {
    public data class File(val path: String) : AudioSource
    public data class Url(
        val url: String,
        val headers: Map<String, String> = emptyMap(),
    ) : AudioSource

    public data class Raw(val pcm: AudioBuffer) : AudioSource
    public data class Bytes(val data: ByteArray, val format: AudioFormat) : AudioSource {
        override fun equals(other: Any?): Boolean =
            this === other || (other is Bytes && data.contentEquals(other.data) && format == other.format)

        override fun hashCode(): Int = 31 * data.contentHashCode() + format.hashCode()
    }
}
