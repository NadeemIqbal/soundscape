package io.github.nadeemiqbal.soundscape.background

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Desktop route controller. Reports the local default output (CoreAudio default on macOS,
 * WASAPI on Windows, PulseAudio/PipeWire on Linux) and provides no route-picker UI -
 * desktop OS audio routing is handled by the system's volume mixer / sound settings.
 *
 * Future v0.4.x: enumerate `javax.sound.sampled.AudioSystem.getMixerInfo()` and let
 * consumers select a specific output mixer. Not in v0.4 scope.
 */
public class DesktopRouteController : RouteController {
    private val local = RouteDescriptor(
        id = "system-default",
        name = "System default output",
        kind = RouteKind.BuiltInSpeaker,
        isSelected = true,
    )
    private val _routes = MutableStateFlow(listOf(local))
    private val _current = MutableStateFlow<RouteDescriptor?>(local)

    override val availableRoutes: Flow<List<RouteDescriptor>> = _routes.asStateFlow()
    override val currentRoute: Flow<RouteDescriptor?> = _current.asStateFlow()

    override fun presentRoutePicker() {
        println(
            "[soundscape] DesktopRouteController.presentRoutePicker is a no-op. Use the OS " +
                "sound settings to pick an output device.",
        )
    }

    override fun selectRoute(routeId: String): Boolean = false
    override fun close() {}
}
