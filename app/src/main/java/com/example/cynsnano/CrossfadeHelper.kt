package com.example.cynsnano

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class CrossfadeSettings(
    val isEnabled: Boolean = false,
    val durationSeconds: Int = CrossfadeHelper.DEFAULT_DURATION_SECONDS
)

object CrossfadeHelper {

    const val MIN_DURATION_SECONDS = 2
    const val MAX_DURATION_SECONDS = 10
    const val DEFAULT_DURATION_SECONDS = 5
    const val MIN_EFFECTIVE_FADE_MS = 1000L

    const val ACTION_SET_CROSSFADE_CONFIG = "com.example.cynsnano.ACTION_SET_CROSSFADE_CONFIG"
    const val EXTRA_CROSSFADE_ENABLED = "com.example.cynsnano.EXTRA_CROSSFADE_ENABLED"
    const val EXTRA_CROSSFADE_DURATION_SECONDS = "com.example.cynsnano.EXTRA_CROSSFADE_DURATION_SECONDS"

    fun clampDurationSeconds(seconds: Int): Int {
        return seconds.coerceIn(MIN_DURATION_SECONDS, MAX_DURATION_SECONDS)
    }

    fun effectiveDurationMs(settings: CrossfadeSettings, trackDurationMs: Long): Long {
        if (!settings.isEnabled || trackDurationMs <= 0L) return 0L
        val requestedMs = clampDurationSeconds(settings.durationSeconds) * 1000L
        val maxForTrackMs = trackDurationMs / 2L
        val effectiveMs = minOf(requestedMs, maxForTrackMs)
        return if (effectiveMs >= MIN_EFFECTIVE_FADE_MS) effectiveMs else 0L
    }

    fun shouldStartCrossfade(
        settings: CrossfadeSettings,
        hasNextTrack: Boolean,
        repeatOneEnabled: Boolean,
        sleepTimerEndOfTrack: Boolean,
        trackDurationMs: Long,
        currentPositionMs: Long
    ): Boolean {
        if (!settings.isEnabled || (!hasNextTrack && !repeatOneEnabled) || sleepTimerEndOfTrack) {
            return false
        }
        val fadeMs = effectiveDurationMs(settings, trackDurationMs)
        if (fadeMs <= 0L) return false
        val remainingMs = trackDurationMs - currentPositionMs
        return remainingMs in 1L..fadeMs
    }

    /**
     * Equal-power crossfade curve so perceived loudness stays steady through the overlap.
     * Returns Pair(outgoingVolume, incomingVolume) in 0f..1f.
     */
    fun computeFadeVolumes(progress: Float): Pair<Float, Float> {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped <= 0f) return 1f to 0f
        if (clamped >= 1f) return 0f to 1f
        val angle = clamped * (PI / 2.0)
        val outgoing = cos(angle).toFloat().coerceIn(0f, 1f)
        val incoming = sin(angle).toFloat().coerceIn(0f, 1f)
        return outgoing to incoming
    }

    fun formatDurationLabel(settings: CrossfadeSettings): String {
        return if (!settings.isEnabled) {
            "Off"
        } else {
            "${clampDurationSeconds(settings.durationSeconds)}s"
        }
    }
}
