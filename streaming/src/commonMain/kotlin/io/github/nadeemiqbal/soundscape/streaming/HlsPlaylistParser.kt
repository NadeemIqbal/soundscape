package io.github.nadeemiqbal.soundscape.streaming

public object HlsPlaylistParser {

    public fun parse(manifest: String, baseUrl: String? = null): HlsManifest {
        val lines = manifest.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        require(lines.firstOrNull() == "#EXTM3U") { "Not an HLS manifest (missing #EXTM3U)" }

        val variants = mutableListOf<HlsVariant>()
        val segments = mutableListOf<HlsSegment>()
        var targetDuration: Float? = null
        var sequence = 0
        var pendingVariantAttrs: Map<String, String>? = null
        var pendingSegmentDuration: Float? = null

        for (line in lines.drop(1)) {
            when {
                line.startsWith("#EXT-X-TARGETDURATION:") ->
                    targetDuration = line.substringAfter(":").trim().toFloatOrNull()

                line.startsWith("#EXT-X-MEDIA-SEQUENCE:") ->
                    sequence = line.substringAfter(":").trim().toIntOrNull() ?: 0

                line.startsWith("#EXT-X-STREAM-INF:") ->
                    pendingVariantAttrs = parseAttributes(line.substringAfter(":"))

                line.startsWith("#EXTINF:") -> {
                    val raw = line.substringAfter(":").substringBefore(",").trim()
                    pendingSegmentDuration = raw.toFloatOrNull()
                }

                line.startsWith("#") -> { /* skip other tags in v0.1.0 */ }

                else -> {
                    val absoluteUrl = resolveUrl(line, baseUrl)
                    val attrs = pendingVariantAttrs
                    val segDur = pendingSegmentDuration
                    if (attrs != null) {
                        val (w, h) = parseResolution(attrs["RESOLUTION"])
                        variants += HlsVariant(
                            url = absoluteUrl,
                            bandwidthBps = attrs["BANDWIDTH"]?.toIntOrNull(),
                            codecs = attrs["CODECS"]?.trim('"'),
                            resolutionWidth = w,
                            resolutionHeight = h,
                        )
                        pendingVariantAttrs = null
                    } else if (segDur != null) {
                        segments += HlsSegment(
                            url = absoluteUrl,
                            durationSec = segDur,
                            sequenceNumber = sequence + segments.size,
                        )
                        pendingSegmentDuration = null
                    }
                }
            }
        }

        return HlsManifest(
            variants = variants,
            mediaSegments = segments,
            targetDurationSec = targetDuration,
            totalDurationSec = if (segments.isEmpty()) null else segments.sumOf { it.durationSec.toDouble() }.toFloat(),
        )
    }

    internal fun parseAttributes(input: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        var i = 0
        val s = input.trim()
        while (i < s.length) {
            val eq = s.indexOf('=', i)
            if (eq < 0) break
            val key = s.substring(i, eq).trim()
            var j = eq + 1
            val value = if (j < s.length && s[j] == '"') {
                val end = s.indexOf('"', j + 1)
                if (end < 0) break
                val v = s.substring(j, end + 1)
                j = end + 1
                v
            } else {
                val end = s.indexOf(',', j).let { if (it < 0) s.length else it }
                val v = s.substring(j, end)
                j = end
                v
            }
            map[key] = value
            if (j < s.length && s[j] == ',') j++
            i = j
        }
        return map
    }

    private fun parseResolution(res: String?): Pair<Int?, Int?> {
        if (res == null) return null to null
        val parts = res.split('x', 'X')
        return parts.getOrNull(0)?.toIntOrNull() to parts.getOrNull(1)?.toIntOrNull()
    }

    private fun resolveUrl(line: String, baseUrl: String?): String {
        if (baseUrl == null) return line
        if (line.startsWith("http://") || line.startsWith("https://")) return line
        val base = baseUrl.substringBeforeLast('/', baseUrl)
        return "$base/$line"
    }
}
