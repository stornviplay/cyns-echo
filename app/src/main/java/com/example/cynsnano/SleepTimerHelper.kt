package com.example.cynsnano

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SleepTimerMode {
    OFF,
    COUNTDOWN,
    END_OF_TRACK
}

data class SleepTimerState(
    val mode: SleepTimerMode = SleepTimerMode.OFF,
    val remainingMs: Long = 0L,
    val targetElapsedMs: Long = 0L
) {
    val isActive: Boolean
        get() = mode != SleepTimerMode.OFF
}

object SleepTimerHelper {
    val PRESET_MINUTES: List<Int> = listOf(15, 30, 45, 60)

    const val ACTION_SET_SLEEP_TIMER_MINUTES = "com.example.cynsnano.SET_SLEEP_TIMER_MINUTES"
    const val ACTION_SET_SLEEP_TIMER_END_OF_TRACK = "com.example.cynsnano.SET_SLEEP_TIMER_END_OF_TRACK"
    const val ACTION_CANCEL_SLEEP_TIMER = "com.example.cynsnano.CANCEL_SLEEP_TIMER"
    const val EXTRA_MINUTES = "minutes"

    fun minutesToMs(minutes: Int): Long {
        if (minutes <= 0) return 0L
        return minutes * 60_000L
    }

    fun computeRemainingMs(targetElapsedMs: Long, nowElapsedMs: Long): Long {
        return (targetElapsedMs - nowElapsedMs).coerceAtLeast(0L)
    }

    fun formatRemainingTime(remainingMs: Long): String {
        val totalSeconds = ((remainingMs.coerceAtLeast(0L)) + 999L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    fun formatBadgeLabel(state: SleepTimerState): String? {
        return when (state.mode) {
            SleepTimerMode.OFF -> null
            SleepTimerMode.END_OF_TRACK -> "End of track"
            SleepTimerMode.COUNTDOWN -> formatRemainingTime(state.remainingMs)
        }
    }
}

object SleepTimerStateHolder {
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    fun update(newState: SleepTimerState) {
        _state.value = newState
    }

    fun reset() {
        _state.value = SleepTimerState()
    }
}
