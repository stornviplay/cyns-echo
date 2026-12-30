package com.example.cynsnano

import android.content.Context

class CrossfadeStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CrossfadeSettings {
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val duration = CrossfadeHelper.clampDurationSeconds(
            prefs.getInt(KEY_DURATION_SECONDS, CrossfadeHelper.DEFAULT_DURATION_SECONDS)
        )
        return CrossfadeSettings(
            isEnabled = enabled,
            durationSeconds = duration
        )
    }

    fun save(settings: CrossfadeSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.isEnabled)
            .putInt(KEY_DURATION_SECONDS, CrossfadeHelper.clampDurationSeconds(settings.durationSeconds))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cyns_nano_crossfade_prefs"
        private const val KEY_ENABLED = "crossfade_enabled"
        private const val KEY_DURATION_SECONDS = "crossfade_duration_seconds"
    }
}
