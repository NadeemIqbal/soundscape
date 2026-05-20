package io.github.nadeemiqbal.soundscape.core

public sealed interface InterruptionEvent {
    public data object Began : InterruptionEvent
    public data class Ended(val shouldResume: Boolean) : InterruptionEvent
    public data class FocusLost(val transient: Boolean, val canDuck: Boolean) : InterruptionEvent
    public data object FocusGained : InterruptionEvent
    public data class RouteChanged(val newRoute: AudioRoute, val previousRoute: AudioRoute) : InterruptionEvent
    public data object BecameNoisy : InterruptionEvent
}
