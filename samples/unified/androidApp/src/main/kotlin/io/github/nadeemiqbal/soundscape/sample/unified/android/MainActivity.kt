package io.github.nadeemiqbal.soundscape.sample.unified.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.github.nadeemiqbal.soundscape.sample.unified.SoundscapeSampleApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SoundscapeSampleApp() }
    }
}
