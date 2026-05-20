package io.github.nadeemiqbal.soundscape.core

public data class Metadata(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val artworkUrl: String? = null,
    val artworkBytes: ByteArray? = null,
    val durationMs: Long? = null,
    val trackNumber: Int? = null,
    val genre: String? = null,
    val custom: Map<String, String> = emptyMap(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Metadata) return false
        return title == other.title && artist == other.artist && album == other.album &&
            artworkUrl == other.artworkUrl &&
            (artworkBytes?.contentEquals(other.artworkBytes) ?: (other.artworkBytes == null)) &&
            durationMs == other.durationMs && trackNumber == other.trackNumber &&
            genre == other.genre && custom == other.custom
    }

    override fun hashCode(): Int {
        var h = title?.hashCode() ?: 0
        h = 31 * h + (artist?.hashCode() ?: 0)
        h = 31 * h + (album?.hashCode() ?: 0)
        h = 31 * h + (artworkUrl?.hashCode() ?: 0)
        h = 31 * h + (artworkBytes?.contentHashCode() ?: 0)
        h = 31 * h + (durationMs?.hashCode() ?: 0)
        h = 31 * h + (trackNumber ?: 0)
        h = 31 * h + (genre?.hashCode() ?: 0)
        h = 31 * h + custom.hashCode()
        return h
    }

    public companion object {
        public val EMPTY: Metadata = Metadata()
    }
}
