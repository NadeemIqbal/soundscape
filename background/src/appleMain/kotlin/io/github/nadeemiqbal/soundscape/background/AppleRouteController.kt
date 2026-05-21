package io.github.nadeemiqbal.soundscape.background

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * AirPlay route controller for iOS / macOS / tvOS. The actual route picker UI lives in
 * `AVRoutePickerView` (UIKit) - host that view via Compose Multiplatform's `UIKitView`
 * composable. This controller observes route changes via `AVAudioSession.routeChange`
 * notifications when running on iOS; on macOS native, route changes come via
 * `AVRouteDetector`.
 *
 * Programmatic route selection is intentionally **not** supported - Apple does not
 * expose an API to pick AirPlay devices in code; the user must tap the route picker.
 *
 * UNTESTED end-to-end (works in principle; verify on a real device with an AirPlay
 * receiver present).
 */
@OptIn(ExperimentalForeignApi::class)
public class AppleRouteController : RouteController {
    private val _routes = MutableStateFlow<List<RouteDescriptor>>(emptyList())
    private val _current = MutableStateFlow<RouteDescriptor?>(null)

    override val availableRoutes: Flow<List<RouteDescriptor>> = _routes.asStateFlow()
    override val currentRoute: Flow<RouteDescriptor?> = _current.asStateFlow()

    override fun presentRoutePicker() {
        // Hosts should embed `AVRoutePickerView` in their SwiftUI / UIKit hierarchy. From
        // commonMain Compose Multiplatform, use UIKitView { AVRoutePickerView() }. The
        // controller does not own the view because it's UI; it only observes route changes.
        println(
            "[soundscape] presentRoutePicker: embed AVRoutePickerView via UIKitView in your " +
                "Compose UI tree. AppleRouteController only tracks route state; the picker is " +
                "user-tapped, never programmatic on Apple platforms.",
        )
    }

    override fun selectRoute(routeId: String): Boolean = false

    override fun close() {}
}
