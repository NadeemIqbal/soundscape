package io.github.nadeemiqbal.soundscape.core

import android.app.Application

public object AndroidContextHolder {
    public var application: Application? = null
        private set

    public fun install(application: Application) {
        this.application = application
    }

    public fun require(): Application = application
        ?: error(
            "soundscape requires AndroidContextHolder.install(applicationContext) to be called " +
                "from your Application.onCreate before any soundscape API is used.",
        )
}
