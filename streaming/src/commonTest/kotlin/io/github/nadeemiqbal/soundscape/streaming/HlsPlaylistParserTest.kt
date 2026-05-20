package io.github.nadeemiqbal.soundscape.streaming

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class HlsPlaylistParserTest {
    @Test
    fun parsesMasterPlaylistVariants() {
        val manifest = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=128000,CODECS="mp4a.40.2"
            audio-low.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=256000,CODECS="mp4a.40.2"
            audio-high.m3u8
        """.trimIndent()
        val parsed = HlsPlaylistParser.parse(manifest)
        assertEquals(2, parsed.variants.size)
        assertEquals(128_000, parsed.variants[0].bandwidthBps)
        assertEquals(256_000, parsed.variants[1].bandwidthBps)
        assertEquals("mp4a.40.2", parsed.variants[0].codecs)
    }

    @Test
    fun parsesMediaPlaylistSegments() {
        val manifest = """
            #EXTM3U
            #EXT-X-TARGETDURATION:10
            #EXT-X-MEDIA-SEQUENCE:42
            #EXTINF:9.999,
            segment-001.aac
            #EXTINF:8.345,
            segment-002.aac
        """.trimIndent()
        val parsed = HlsPlaylistParser.parse(manifest)
        assertEquals(2, parsed.mediaSegments.size)
        assertEquals(10f, parsed.targetDurationSec)
        assertEquals(42, parsed.mediaSegments[0].sequenceNumber)
        assertEquals(43, parsed.mediaSegments[1].sequenceNumber)
        assertEquals(9.999f, parsed.mediaSegments[0].durationSec)
    }

    @Test
    fun resolvesRelativeSegmentUrls() {
        val manifest = """
            #EXTM3U
            #EXT-X-TARGETDURATION:6
            #EXTINF:6.0,
            chunk.aac
        """.trimIndent()
        val parsed = HlsPlaylistParser.parse(manifest, baseUrl = "https://cdn.example.com/audio/playlist.m3u8")
        assertEquals("https://cdn.example.com/audio/chunk.aac", parsed.mediaSegments[0].url)
    }

    @Test
    fun parsesQuotedAttributes() {
        val attrs = HlsPlaylistParser.parseAttributes("""BANDWIDTH=128000,CODECS="mp4a.40.2",RESOLUTION=1280x720""")
        assertEquals("128000", attrs["BANDWIDTH"])
        assertEquals("\"mp4a.40.2\"", attrs["CODECS"])
        assertEquals("1280x720", attrs["RESOLUTION"])
    }

    @Test
    fun sumsTotalDuration() {
        val manifest = """
            #EXTM3U
            #EXT-X-TARGETDURATION:5
            #EXTINF:5,
            a.aac
            #EXTINF:3,
            b.aac
        """.trimIndent()
        val parsed = HlsPlaylistParser.parse(manifest)
        assertNotNull(parsed.totalDurationSec)
        assertEquals(8f, parsed.totalDurationSec)
    }
}
