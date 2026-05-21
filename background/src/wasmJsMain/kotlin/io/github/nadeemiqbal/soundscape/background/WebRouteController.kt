package io.github.nadeemiqbal.soundscape.background

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Web route controller. The Web platform exposes the Cast Web SDK and the Remote
 * Playback API (`HTMLMediaElement.remote`). The latter is supported in Chrome/Edge for
 * Chromecast targets when the user installs the Cast browser extension.
 *
 * BLIND/UNTESTED in v0.4: the public API surface is in place; the JS interop calling
 * `audio.remote.prompt()` / observing `audio.remote.state` is a follow-up. The v0.4 ship
 * is the public API only; production wiring is a v0.4.x point release.
 */
public class WebRouteController : RouteController {
    private val local = RouteDescriptor(
        id = "browser-default",
        name = "Browser default output",
        kind = RouteKind.BuiltInSpeaker,
        isSelected = true,
    )
    private val _routes = MutableStateFlow(listOf(local))
    private val _current = MutableStateFlow<RouteDescriptor?>(local)

    override val availableRoutes: Flow<List<RouteDescriptor>> = _routes.asStateFlow()
    override val currentRoute: Flow<RouteDescriptor?> = _current.asStateFlow()

    override fun presentRoutePicker() {
        jsPromptRemotePlayback()
    }

    override fun selectRoute(routeId: String): Boolean = false

    override fun close() {}
}

private fun jsPromptRemotePlayback(): Unit =
    js(
        """{
            var els = document.querySelectorAll('audio,video');
            if (els.length > 0 && els[0].remote && typeof els[0].remote.prompt === 'function') {
                els[0].remote.prompt().catch(function() {});
            } else {
                console.log('[soundscape] HTMLMediaElement.remote.prompt is not available in this browser; install the Cast extension for Chromecast targets.');
            }
        }""",
    )
