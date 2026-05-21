package io.github.nadeemiqbal.soundscape.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class PlayerQueue {
    private val _items = MutableStateFlow<List<MediaItem>>(emptyList())
    public val items: StateFlow<List<MediaItem>> = _items.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    public val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    public val current: MediaItem? get() = _items.value.getOrNull(_currentIndex.value)
    public val nextItem: MediaItem? get() = _items.value.getOrNull(_currentIndex.value + 1)
    public val prevItem: MediaItem? get() = _items.value.getOrNull(_currentIndex.value - 1)
    public val hasNext: Boolean get() = _currentIndex.value < _items.value.lastIndex
    public val hasPrev: Boolean get() = _currentIndex.value > 0

    public fun set(items: List<MediaItem>, startAt: Int = 0) {
        _items.value = items
        _currentIndex.value = if (items.isEmpty()) -1 else startAt.coerceIn(0, items.lastIndex)
    }

    public fun next(): MediaItem? {
        if (!hasNext) return null
        _currentIndex.value = _currentIndex.value + 1
        return current
    }

    public fun prev(): MediaItem? {
        if (!hasPrev) return null
        _currentIndex.value = _currentIndex.value - 1
        return current
    }

    public fun jumpTo(index: Int): MediaItem? {
        val items = _items.value
        if (items.isEmpty() || index !in items.indices) return null
        _currentIndex.value = index
        return current
    }

    public fun clear() {
        _items.value = emptyList()
        _currentIndex.value = -1
    }
}
