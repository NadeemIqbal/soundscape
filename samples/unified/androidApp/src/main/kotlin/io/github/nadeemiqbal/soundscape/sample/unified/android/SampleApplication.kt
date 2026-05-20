package io.github.nadeemiqbal.soundscape.sample.unified.android

import android.app.Application
import io.github.nadeemiqbal.soundscape.core.AndroidContextHolder

class SampleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContextHolder.install(this)
    }
}
