package com.example.cynsnano

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class TempoChangerState(
    val trackMediaId: String? = null,
    val baseBpm: Int? = null,
    val customBpm: Int? = null,
    val isCustomActive: Boolean = false,
    val speedRatio: Float = 1.0f
) {
    val activeBpm: Int?
        get() = if (isCustomActive && customBpm != null) customBpm else baseBpm
}

object TempoChangerHelper {
    const val MIN_SPEED_RATIO = 0.5f
    const val MAX_SPEED_RATIO = 2.0f
    const val MIN_TARGET_BPM = 40
    const val MAX_TARGET_BPM = 240

    const val ACTION_SET_TRACK_TEMPO = "com.example.cynsnano.SET_TRACK_TEMPO"
    const val ACTION_TOGGLE_TRACK_TEMPO = "com.example.cynsnano.TOGGLE_TRACK_TEMPO"
    const val ACTION_CLEAR_TRACK_TEMPO = "com.example.cynsnano.CLEAR_TRACK_TEMPO"

    const val EXTRA_BASE_BPM = "tempo_base_bpm"
    const val EXTRA_CUSTOM_BPM = "tempo_custom_bpm"
    const val EXTRA_CUSTOM_ENABLED = "tempo_custom_enabled"

    fun computeSpeedRatio(baseBpm: Int?, targetBpm: Int?): Float {
        if (baseBpm == null || baseBpm <= 0 || targetBpm == null || targetBpm <= 0) {
            return 1.0f
        }
        val raw = targetBpm.toFloat() / baseBpm.toFloat()
        return raw.coerceIn(MIN_SPEED_RATIO, MAX_SPEED_RATIO)
    }

    fun clampTargetBpm(bpm: Int): Int {
        return bpm.coerceIn(MIN_TARGET_BPM, MAX_TARGET_BPM)
    }

    fun resolveEffectivePlaybackBpm(
        trackBaseBpm: Int?,
        tempoState: TempoChangerState,
        currentTrackId: String?
    ): Int? {
        if (currentTrackId != null &&
            tempoState.trackMediaId == currentTrackId &&
            tempoState.isCustomActive &&
            tempoState.customBpm != null
        ) {
            return tempoState.customBpm
        }
        return trackBaseBpm
    }

    fun formatSpeedPercent(speedRatio: Float): String {
        val pct = (speedRatio * 100f).roundToInt()
        return "$pct%"
    }
}

object TempoChangerStateHolder {
    private val _state = MutableStateFlow(TempoChangerState())
    val state: StateFlow<TempoChangerState> = _state.asStateFlow()

    fun update(newState: TempoChangerState) {
        _state.value = newState
    }

    fun reset() {
        _state.value = TempoChangerState()
    }
}
