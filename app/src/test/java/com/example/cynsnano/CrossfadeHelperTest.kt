package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossfadeHelperTest {

    @Test
    fun clampDurationSeconds_enforcesBounds() {
        assertEquals(CrossfadeHelper.MIN_DURATION_SECONDS, CrossfadeHelper.clampDurationSeconds(0))
        assertEquals(CrossfadeHelper.MIN_DURATION_SECONDS, CrossfadeHelper.clampDurationSeconds(1))
        assertEquals(5, CrossfadeHelper.clampDurationSeconds(5))
        assertEquals(CrossfadeHelper.MAX_DURATION_SECONDS, CrossfadeHelper.clampDurationSeconds(15))
    }

    @Test
    fun effectiveDurationMs_respectsEnabledAndShortTracks() {
        val off = CrossfadeSettings(isEnabled = false, durationSeconds = 5)
        assertEquals(0L, CrossfadeHelper.effectiveDurationMs(off, 180_000L))

        val on = CrossfadeSettings(isEnabled = true, durationSeconds = 6)
        assertEquals(6_000L, CrossfadeHelper.effectiveDurationMs(on, 180_000L))
        // Short 8-second track caps fade at half (4 seconds).
        assertEquals(4_000L, CrossfadeHelper.effectiveDurationMs(on, 8_000L))
        // Ultra-short 1.5-second clip skips crossfade.
        assertEquals(0L, CrossfadeHelper.effectiveDurationMs(on, 1_500L))
    }

    @Test
    fun shouldStartCrossfade_checksWindowAndGuards() {
        val on = CrossfadeSettings(isEnabled = true, durationSeconds = 5)

        // Not yet in fade window (10s remaining).
        assertFalse(
            CrossfadeHelper.shouldStartCrossfade(
                settings = on,
                hasNextTrack = true,
                repeatOneEnabled = false,
                sleepTimerEndOfTrack = false,
                trackDurationMs = 100_000L,
                currentPositionMs = 90_000L
            )
        )

        // Inside 5s fade window (4s remaining).
        assertTrue(
            CrossfadeHelper.shouldStartCrossfade(
                settings = on,
                hasNextTrack = true,
                repeatOneEnabled = false,
                sleepTimerEndOfTrack = false,
                trackDurationMs = 100_000L,
                currentPositionMs = 96_000L
            )
        )

        // Repeat One allows crossfade into the looped track.
        assertTrue(
            CrossfadeHelper.shouldStartCrossfade(
                settings = on,
                hasNextTrack = true,
                repeatOneEnabled = true,
                sleepTimerEndOfTrack = false,
                trackDurationMs = 100_000L,
                currentPositionMs = 96_000L
            )
        )

        // Sleep timer "End of track" skips crossfade.
        assertFalse(
            CrossfadeHelper.shouldStartCrossfade(
                settings = on,
                hasNextTrack = true,
                repeatOneEnabled = false,
                sleepTimerEndOfTrack = true,
                trackDurationMs = 100_000L,
                currentPositionMs = 96_000L
            )
        )

        // No next track skips crossfade.
        assertFalse(
            CrossfadeHelper.shouldStartCrossfade(
                settings = on,
                hasNextTrack = false,
                repeatOneEnabled = false,
                sleepTimerEndOfTrack = false,
                trackDurationMs = 100_000L,
                currentPositionMs = 96_000L
            )
        )
    }

    @Test
    fun computeFadeVolumes_followsEqualPowerCurve() {
        val (startOut, startIn) = CrossfadeHelper.computeFadeVolumes(0f)
        assertEquals(1f, startOut, 0.001f)
        assertEquals(0f, startIn, 0.001f)

        val (midOut, midIn) = CrossfadeHelper.computeFadeVolumes(0.5f)
        assertEquals(0.707f, midOut, 0.01f)
        assertEquals(0.707f, midIn, 0.01f)

        val (endOut, endIn) = CrossfadeHelper.computeFadeVolumes(1f)
        assertEquals(0f, endOut, 0.001f)
        assertEquals(1f, endIn, 0.001f)
    }

    @Test
    fun formatDurationLabel_returnsExpectedText() {
        assertEquals("Off", CrossfadeHelper.formatDurationLabel(CrossfadeSettings(false, 5)))
        assertEquals("6s", CrossfadeHelper.formatDurationLabel(CrossfadeSettings(true, 6)))
    }
}
