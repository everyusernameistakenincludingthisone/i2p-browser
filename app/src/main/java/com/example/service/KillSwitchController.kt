package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates the App-Wide Emergency Kill Switch across in-app UI panic buttons,
 * the persistent foreground notification button, and the Android Quick Settings Tile.
 */
object KillSwitchController {
    private val _killEventCounter = MutableStateFlow(0L)
    val killEventCounter: StateFlow<Long> = _killEventCounter.asStateFlow()

    private val _lastKilledAtMs = MutableStateFlow(0L)
    val lastKilledAtMs: StateFlow<Long> = _lastKilledAtMs.asStateFlow()

    private var onKillCallback: (() -> Unit)? = null

    fun registerHandler(handler: () -> Unit) {
        onKillCallback = handler
    }

    fun triggerKillSwitch() {
        _lastKilledAtMs.value = System.currentTimeMillis()
        _killEventCounter.value += 1L
        onKillCallback?.invoke()
    }
}
