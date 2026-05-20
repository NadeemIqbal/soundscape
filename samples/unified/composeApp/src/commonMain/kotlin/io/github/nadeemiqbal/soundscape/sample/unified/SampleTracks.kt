package io.github.nadeemiqbal.soundscape.sample.unified

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.player.MediaItem

/**
 * Demo songs for the sample app. SoundHelix tracks are CC-BY licensed by Thomas Rosenau
 * (https://www.soundhelix.com) and are the canonical demo audio used across the audio-library
 * ecosystem. Swap these for your own URLs in a real consumer.
 */
public object SampleTracks {
    public val queue: List<MediaItem> = listOf(
        MediaItem(
            id = "soundhelix-1",
            source = AudioSource.Url("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"),
            metadata = Metadata(
                title = "SoundHelix Song 1",
                artist = "Thomas Rosenau (SoundHelix)",
                album = "SoundHelix Demo",
                durationMs = 379_000L, // 6:19
            ),
        ),
        MediaItem(
            id = "soundhelix-2",
            source = AudioSource.Url("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3"),
            metadata = Metadata(
                title = "SoundHelix Song 2",
                artist = "Thomas Rosenau (SoundHelix)",
                album = "SoundHelix Demo",
                durationMs = 407_000L, // 6:47
            ),
        ),
        MediaItem(
            id = "soundhelix-3",
            source = AudioSource.Url("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3"),
            metadata = Metadata(
                title = "SoundHelix Song 3",
                artist = "Thomas Rosenau (SoundHelix)",
                album = "SoundHelix Demo",
                durationMs = 508_000L, // 8:28
            ),
        ),
    )
}
