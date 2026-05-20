package io.github.nadeemiqbal.soundscape.sample.unified

internal actual fun sampleCacheDir(): String =
    System.getProperty("java.io.tmpdir") ?: "/tmp"
