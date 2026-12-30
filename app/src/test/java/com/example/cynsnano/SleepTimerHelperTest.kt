package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerHelperTest {

    @Test
    fun presetMinutesContainExpectedQuickOptions() {
        assertEquals(listOf(15, 30, 45, 60), SleepTimerHelper.PRESET_MINUTES)
    }

    @Test
    fun minutesToMsConvertsPositiveAndClampsNonPositive() {
        assertEquals(900_000L, SleepTimerHelper.minutesToMs(15))
        assertEquals(3_600_000L, SleepTimerHelper.minutesToMs(60))
        assertEquals(0L, SleepTimerHelper.minutesToMs(0))
        assertEquals(0L, SleepTimerHelper.minutesToMs(-5))
    }

    @Test
    fun computeRemainingMsClampsAtZeroWhenExpired() {
        assertEquals(12_500L, SleepTimerHelper.computeRemainingMs(targetElapsedMs = 50_000L, nowElapsedMs = 37_500L))
        assertEquals(0L, SleepTimerHelper.computeRemainingMs(targetElapsedMs = 50_000L, nowElapsedMs = 50_000L))
        assertEquals(0L, SleepTimerHelper.computeRemainingMs(targetElapsedMs = 50_000L, nowElapsedMs = 62_000L))
    }

    @Test
    fun formatRemainingTimeFormatsMinutesAndHours() {
        assertEquals("0:00", SleepTimerHelper.formatRemainingTime(0L))
        assertEquals("0:01", SleepTimerHelper.formatRemainingTime(1L))
        assertEquals("14:59", SleepTimerHelper.formatRemainingTime(899_000L))
        assertEquals("1:00:00", SleepTimerHelper.formatRemainingTime(3_600_000L))
    }

    @Test
    fun formatBadgeLabelReflectsTimerMode() {
        val off = SleepTimerState()
        assertFalse(off.isActive)
        assertNull(SleepTimerHelper.formatBadgeLabel(off))

        val endOfTrack = SleepTimerState(mode = SleepTimerMode.END_OF_TRACK)
        assertTrue(endOfTrack.isActive)
        assertEquals("End of track", SleepTimerHelper.formatBadgeLabel(endOfTrack))

        val countdown = SleepTimerState(mode = SleepTimerMode.COUNTDOWN, remainingMs = 900_000L)
        assertTrue(countdown.isActive)
        assertEquals("15:00", SleepTimerHelper.formatBadgeLabel(countdown))
    }
}
