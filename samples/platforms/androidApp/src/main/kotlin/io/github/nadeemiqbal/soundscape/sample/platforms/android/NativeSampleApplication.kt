package io.github.nadeemiqbal.soundscape.sample.platforms.android

import android.app.Application
import io.github.nadeemiqbal.soundscape.core.AndroidContextHolder

class NativeSampleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContextHolder.install(this)
    }
}
