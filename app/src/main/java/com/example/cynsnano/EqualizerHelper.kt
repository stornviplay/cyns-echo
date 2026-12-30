package com.example.cynsnano

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class EqualizerBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int
)

data class EqualizerState(
    val isAvailable: Boolean = false,
    val isEnabled: Boolean = false,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int = PRESET_CUSTOM,
    val bands: List<EqualizerBandInfo> = emptyList(),
    val unavailableReason: String? = null,
    val activeDeviceKey: String = EqualizerHelper.DEVICE_KEY_SPEAKER,
    val activeDeviceLabel: String = "Phone Speaker",
    val activeTrackTitle: String? = null,
    val hasTrackOverride: Boolean = false,
    val isEditingTrackOverride: Boolean = false
) {
    companion object {
        const val PRESET_CUSTOM = -1
    }
}

object EqualizerHelper {
    const val ACTION_SET_EQ_ENABLED = "com.example.cynsnano.SET_EQ_ENABLED"
    const val ACTION_SET_EQ_PRESET = "com.example.cynsnano.SET_EQ_PRESET"
    const val ACTION_SET_EQ_BAND_LEVEL = "com.example.cynsnano.SET_EQ_BAND_LEVEL"
    const val ACTION_SET_EQ_EDIT_MODE = "com.example.cynsnano.SET_EQ_EDIT_MODE"
    const val ACTION_CLEAR_TRACK_EQ_OVERRIDE = "com.example.cynsnano.CLEAR_TRACK_EQ_OVERRIDE"

    const val EXTRA_EQ_ENABLED = "eq_enabled"
    const val EXTRA_EQ_PRESET_INDEX = "eq_preset_index"
    const val EXTRA_EQ_BAND_INDEX = "eq_band_index"
    const val EXTRA_EQ_BAND_LEVEL_MB = "eq_band_level_mb"
    const val EXTRA_EQ_EDIT_TRACK_MODE = "eq_edit_track_mode"

    const val DEVICE_KEY_SPEAKER = "phone_speaker"
    const val DEVICE_KEY_WIRED = "wired_headphones"

    fun bluetoothDeviceKey(deviceName: String?): String {
        val cleaned = deviceName
            ?.trim()
            ?.lowercase(Locale.US)
            ?.replace(Regex("[^a-z0-9]+"), "_")
            ?.trim('_')
            .orEmpty()
        return if (cleaned.isNotEmpty()) "bt_$cleaned" else "bt_audio"
    }

    fun bluetoothDeviceLabel(deviceName: String?): String {
        val trimmed = deviceName?.trim().orEmpty()
        return if (trimmed.isNotEmpty()) "Bluetooth: $trimmed" else "Bluetooth Audio"
    }

    fun resolveEffectiveSettings(
        deviceSettings: SavedEqualizerSettings,
        trackOverride: SavedEqualizerSettings?
    ): SavedEqualizerSettings {
        return trackOverride ?: deviceSettings
    }

    fun clampBandLevel(levelMb: Int, minLevelMb: Int, maxLevelMb: Int): Int {
        if (minLevelMb > maxLevelMb) return levelMb
        return levelMb.coerceIn(minLevelMb, maxLevelMb)
    }

    fun formatFrequency(freqHz: Int): String {
        val safeHz = freqHz.coerceAtLeast(0)
        return if (safeHz >= 1000) {
            val khz = safeHz / 1000.0
            if (safeHz % 1000 == 0) {
                "${safeHz / 1000} kHz"
            } else {
                String.format(Locale.US, "%.1f kHz", khz)
            }
        } else {
            "$safeHz Hz"
        }
    }

    fun formatDecibels(levelMb: Int): String {
        val db = levelMb / 100.0
        return when {
            levelMb > 0 -> String.format(Locale.US, "+%.1f dB", db)
            levelMb < 0 -> String.format(Locale.US, "%.1f dB", db)
            else -> "0.0 dB"
        }
    }

    fun serializeBandLevels(levels: List<Int>): String {
        return levels.joinToString(",")
    }

    fun deserializeBandLevels(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }
    }
}

object EqualizerStateHolder {
    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun update(newState: EqualizerState) {
        _state.value = newState
    }

    fun reset() {
        _state.value = EqualizerState()
    }
}
