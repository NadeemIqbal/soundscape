package io.github.nadeemiqbal.soundscape.background

import kotlinx.coroutines.flow.Flow

/**
 * Audio output route picker hooks for AirPlay (Apple), Chromecast (cross-platform), and
 * Bluetooth/HDMI/USB (per-platform). The interface keeps the surface minimal because the
 * actual UI (e.g. AVRoutePickerView, MediaRouter dialog) is owned by the host platform.
 */
public interface RouteController : AutoCloseable {
    public val availableRoutes: Flow<List<RouteDescriptor>>
    public val currentRoute: Flow<RouteDescriptor?>

    /** Presents the platform's native route picker UI. No-op on platforms that lack one. */
    public fun presentRoutePicker()

    /** Selects [routeId] if the host platform exposes a programmatic API. */
    public fun selectRoute(routeId: String): Boolean
}

public data class RouteDescriptor(
    val id: String,
    val name: String,
    val kind: RouteKind,
    val isSelected: Boolean,
)

public enum class RouteKind {
    BuiltInSpeaker,
    WiredHeadphones,
    BluetoothA2dp,
    BluetoothLe,
    UsbAudio,
    Hdmi,
    AirPlay,
    Cast,
    Unknown,
}
