package io.github.nadeemiqbal.soundscape.player

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive

@OptIn(ExperimentalForeignApi::class)
internal actual fun configurePlaybackAudioSession() {
    val session = AVAudioSession.sharedInstance()
    try {
        session.setCategory(AVAudioSessionCategoryPlayback, null)
        session.setActive(true, null)
    } catch (t: Throwable) {
        // Silent failure here would mask the muted-output bug; surface to stderr so simulator
        // log shows the problem if it ever recurs.
        println("[soundscape] AVAudioSession setup failed: ${t.message}")
    }
}
