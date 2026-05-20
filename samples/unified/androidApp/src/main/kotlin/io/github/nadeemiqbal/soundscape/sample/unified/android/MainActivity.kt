package io.github.nadeemiqbal.soundscape.sample.unified.android

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import io.github.nadeemiqbal.soundscape.sample.unified.SoundscapeSampleApp

class MainActivity : ComponentActivity() {
    private val requestRecordAudio = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* result is handled by the Recorder when the user retries */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestRecordAudio.launch(Manifest.permission.RECORD_AUDIO)
        }
        setContent { SoundscapeSampleApp() }
    }
}
