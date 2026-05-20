package io.github.nadeemiqbal.soundscape.sample.unified

import platform.Foundation.NSTemporaryDirectory

internal actual fun sampleCacheDir(): String = NSTemporaryDirectory()
