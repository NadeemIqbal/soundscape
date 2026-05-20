package io.github.nadeemiqbal.soundscape.sample.unified.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.github.nadeemiqbal.soundscape.sample.unified.SoundscapeSampleApp
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(document.body!!) {
        SoundscapeSampleApp()
    }
}
