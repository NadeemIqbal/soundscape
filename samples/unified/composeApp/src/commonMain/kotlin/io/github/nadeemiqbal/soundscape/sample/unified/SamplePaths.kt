package io.github.nadeemiqbal.soundscape.sample.unified

/**
 * Returns a platform-appropriate writable directory for sample recordings and other
 * temporary files. WASM returns an empty string and the recorder/file-using tabs
 * surface "not available" UI instead.
 */
internal expect fun sampleCacheDir(): String
