package com.example.cynsnano

import android.content.Context

data class SavedEqualizerSettings(
    val isEnabled: Boolean = false,
    val selectedPresetIndex: Int = EqualizerState.PRESET_CUSTOM,
    val customBandLevelsMb: List<Int> = emptyList()
)

class EqualizerStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): SavedEqualizerSettings = loadForDevice(EqualizerHelper.DEVICE_KEY_SPEAKER)

    fun loadForDevice(deviceKey: String): SavedEqualizerSettings {
        val enabledKey = "${KEY_EQ_ENABLED}_$deviceKey"
        val presetKey = "${KEY_EQ_PRESET}_$deviceKey"
        val bandsKey = "${KEY_EQ_BAND_LEVELS}_$deviceKey"
        val hasDeviceProfile = prefs.contains(enabledKey) || prefs.contains(presetKey) || prefs.contains(bandsKey)
        if (hasDeviceProfile) {
            return SavedEqualizerSettings(
                isEnabled = prefs.getBoolean(enabledKey, false),
                selectedPresetIndex = prefs.getInt(presetKey, EqualizerState.PRESET_CUSTOM),
                customBandLevelsMb = EqualizerHelper.deserializeBandLevels(
                    prefs.getString(bandsKey, null)
                )
            )
        }
        return SavedEqualizerSettings(
            isEnabled = prefs.getBoolean(KEY_EQ_ENABLED, false),
            selectedPresetIndex = prefs.getInt(KEY_EQ_PRESET, EqualizerState.PRESET_CUSTOM),
            customBandLevelsMb = EqualizerHelper.deserializeBandLevels(
                prefs.getString(KEY_EQ_BAND_LEVELS, null)
            )
        )
    }

    fun saveForDevice(deviceKey: String, settings: SavedEqualizerSettings) {
        prefs.edit()
            .putBoolean("${KEY_EQ_ENABLED}_$deviceKey", settings.isEnabled)
            .putInt("${KEY_EQ_PRESET}_$deviceKey", settings.selectedPresetIndex)
            .putString(
                "${KEY_EQ_BAND_LEVELS}_$deviceKey",
                EqualizerHelper.serializeBandLevels(settings.customBandLevelsMb)
            )
            .apply()
    }

    fun saveEnabled(enabled: Boolean, deviceKey: String = EqualizerHelper.DEVICE_KEY_SPEAKER) {
        val current = loadForDevice(deviceKey)
        saveForDevice(deviceKey, current.copy(isEnabled = enabled))
    }

    fun savePreset(presetIndex: Int, deviceKey: String = EqualizerHelper.DEVICE_KEY_SPEAKER) {
        val current = loadForDevice(deviceKey)
        saveForDevice(deviceKey, current.copy(selectedPresetIndex = presetIndex))
    }

    fun saveCustomBandLevels(levelsMb: List<Int>, deviceKey: String = EqualizerHelper.DEVICE_KEY_SPEAKER) {
        val current = loadForDevice(deviceKey)
        saveForDevice(
            deviceKey,
            current.copy(
                selectedPresetIndex = EqualizerState.PRESET_CUSTOM,
                customBandLevelsMb = levelsMb
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "cyns_nano_prefs"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset_index"
        private const val KEY_EQ_BAND_LEVELS = "eq_band_levels_mb"
    }
}
