package io.github.nadeemiqbal.soundscape.background

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android audio route controller. Real implementation integrates with
 * `androidx.mediarouter` for Chromecast + Bluetooth + local audio, and with the Google
 * Cast Framework (`com.google.android.gms:play-services-cast-framework`) for Cast
 * sessions.
 *
 * BLIND/UNTESTED in v0.4: this is a stub that returns the local speaker as the only route.
 * The integration that would replace this stub:
 *
 *   1. Pull `com.google.android.gms:play-services-cast-framework:21.5.0` as an
 *      implementation dep on this module.
 *   2. Register a CastOptionsProvider in the consumer's AndroidManifest with the
 *      consumer's Cast App ID (registered at cast.google.com/publish).
 *   3. Acquire `CastContext.getSharedInstance(context)` and subscribe to
 *      `SessionManager.addSessionManagerListener`.
 *   4. Bridge `MediaInfo` building + `RemoteMediaClient.load(...)` so soundscape's queue
 *      switches its output to the Cast receiver when a session starts.
 *   5. Use `MediaRouter.getInstance(context).addCallback` with a custom
 *      `MediaRouteSelector` for Bluetooth/local routes.
 *
 * Doing any of this safely requires a Cast App ID and a real Cast device to test
 * against, neither of which are in scope for this overnight session. The v0.4 ship is
 * the public API + this stub; production wiring is a v0.4.x point release.
 */
public class AndroidRouteController : RouteController {
    private val speakerRoute = RouteDescriptor(
        id = "local-speaker",
        name = "Phone speaker",
        kind = RouteKind.BuiltInSpeaker,
        isSelected = true,
    )
    private val _routes = MutableStateFlow(listOf(speakerRoute))
    private val _current = MutableStateFlow<RouteDescriptor?>(speakerRoute)

    override val availableRoutes: Flow<List<RouteDescriptor>> = _routes.asStateFlow()
    override val currentRoute: Flow<RouteDescriptor?> = _current.asStateFlow()

    override fun presentRoutePicker() {
        println(
            "[soundscape] AndroidRouteController.presentRoutePicker is a v0.4 stub. Real " +
                "implementation requires com.google.android.gms:play-services-cast-framework + " +
                "a Cast App ID + androidx.mediarouter integration. See class kdoc.",
        )
    }

    override fun selectRoute(routeId: String): Boolean = false

    override fun close() {}
}
