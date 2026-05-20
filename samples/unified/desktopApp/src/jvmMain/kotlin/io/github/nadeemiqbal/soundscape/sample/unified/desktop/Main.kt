package io.github.nadeemiqbal.soundscape.sample.unified.desktop

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.nadeemiqbal.soundscape.sample.unified.SoundscapeSampleApp

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "soundscape (unified sample)") {
        SoundscapeSampleApp()
    }
}
