package io.github.nadeemiqbal.soundscape.sample.unified

import io.github.nadeemiqbal.soundscape.core.AndroidContextHolder

internal actual fun sampleCacheDir(): String =
    AndroidContextHolder.application?.cacheDir?.absolutePath ?: "/data/local/tmp"
