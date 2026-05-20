package io.github.nadeemiqbal.soundscape.sample.unified

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.recorder.Recorder
import io.github.nadeemiqbal.soundscape.sample.unified.screens.BackgroundScreen
import io.github.nadeemiqbal.soundscape.sample.unified.screens.EffectsScreen
import io.github.nadeemiqbal.soundscape.sample.unified.screens.PlayerScreen
import io.github.nadeemiqbal.soundscape.sample.unified.screens.RecorderScreen
import io.github.nadeemiqbal.soundscape.sample.unified.screens.StreamingScreen
import io.github.nadeemiqbal.soundscape.sample.unified.screens.TranscriptionScreen
import io.github.nadeemiqbal.soundscape.sample.unified.screens.VisualizerScreen
import kotlinx.coroutines.launch

private data class SampleTab(val label: String, val content: @Composable () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun SoundscapeSampleApp() {
    MaterialTheme {
        val player = remember { SoundscapePlayer.create() }
        val recorder = remember { Recorder.create() }
        val background = remember { BackgroundController.create().also { it.bind(player) } }

        DisposableEffect(player, recorder, background) {
            onDispose {
                runCatching { player.close() }
                runCatching { recorder.close() }
                runCatching { background.close() }
            }
        }

        val tabs = listOf(
            SampleTab("Player") { PlayerScreen(player) },
            SampleTab("Recorder") { RecorderScreen(recorder) },
            SampleTab("Effects") { EffectsScreen(player) },
            SampleTab("Streaming") { StreamingScreen(player) },
            SampleTab("Background") { BackgroundScreen(background) },
            SampleTab("Transcribe") { TranscriptionScreen(recorder) },
            SampleTab("Visualizer") { VisualizerScreen(recorder) },
        )

        val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
        val scope = rememberCoroutineScope()

        Scaffold(
            topBar = { TopAppBar(title = { Text("soundscape sample") }) },
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                PrimaryScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    edgePadding = 0.dp,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            text = { Text(tab.label) },
                        )
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        tabs[page].content()
                    }
                }
            }
        }
    }
}
