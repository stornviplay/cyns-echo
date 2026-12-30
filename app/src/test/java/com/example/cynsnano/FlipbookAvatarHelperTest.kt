package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlipbookAvatarHelperTest {

    @Test
    fun frameIntervalMs_usesFallbackTempoWhenBpmUnknownOrInvalid() {
        val expectedFallbackMs = 60_000L / FlipbookAvatarHelper.DEFAULT_FALLBACK_BPM
        assertEquals(expectedFallbackMs, FlipbookAvatarHelper.frameIntervalMs(null))
        assertEquals(expectedFallbackMs, FlipbookAvatarHelper.frameIntervalMs(0))
        assertEquals(expectedFallbackMs, FlipbookAvatarHelper.frameIntervalMs(-120))
    }

    @Test
    fun frameIntervalMs_bopsFasterOnHighBpmAndSlowerOnChillBpm() {
        val chillMs = FlipbookAvatarHelper.frameIntervalMs(75)
        val grooveMs = FlipbookAvatarHelper.frameIntervalMs(120)
        val overdriveMs = FlipbookAvatarHelper.frameIntervalMs(160)

        assertEquals(800L, chillMs)
        assertEquals(500L, grooveMs)
        assertEquals(375L, overdriveMs)
        assertTrue(overdriveMs < grooveMs && grooveMs < chillMs)
    }

    @Test
    fun frameIntervalMs_clampsExtremeBpmsToSafeRange() {
        val verySlowMs = FlipbookAvatarHelper.frameIntervalMs(10)
        val veryFastMs = FlipbookAvatarHelper.frameIntervalMs(500)

        assertEquals(60_000L / FlipbookAvatarHelper.MIN_ANIMATION_BPM, verySlowMs)
        assertEquals(60_000L / FlipbookAvatarHelper.MAX_ANIMATION_BPM, veryFastMs)
    }

    @Test
    fun nextPlayingFrameIndex_cyclesCleanlyForTwoThreeAndFourFrames() {
        // 2-frame cycle: 0 -> 1 -> 0
        assertEquals(1, FlipbookAvatarHelper.nextPlayingFrameIndex(0, 2))
        assertEquals(0, FlipbookAvatarHelper.nextPlayingFrameIndex(1, 2))

        // 3-frame cycle (built-in default playing frames): 0 -> 1 -> 2 -> 0
        assertEquals(1, FlipbookAvatarHelper.nextPlayingFrameIndex(0, 3))
        assertEquals(2, FlipbookAvatarHelper.nextPlayingFrameIndex(1, 3))
        assertEquals(0, FlipbookAvatarHelper.nextPlayingFrameIndex(2, 3))

        // 4-frame cycle: 0 -> 1 -> 2 -> 3 -> 0
        assertEquals(3, FlipbookAvatarHelper.nextPlayingFrameIndex(2, 4))
        assertEquals(0, FlipbookAvatarHelper.nextPlayingFrameIndex(3, 4))
    }

    @Test
    fun resolveFrameIndex_returnsIdleFrameWhenPausedAndCyclesWhenPlaying() {
        // Paused always returns idle frame index
        assertEquals(3, FlipbookAvatarHelper.resolveFrameIndex(isPlaying = false, currentStepIndex = 2, activeFrameCount = 3, idleFrameIndex = 3))
        assertEquals(0, FlipbookAvatarHelper.resolveFrameIndex(isPlaying = false, currentStepIndex = 1, activeFrameCount = 4, idleFrameIndex = 0))

        // Playing wraps step index across active frames
        assertEquals(0, FlipbookAvatarHelper.resolveFrameIndex(isPlaying = true, currentStepIndex = 0, activeFrameCount = 3, idleFrameIndex = 3))
        assertEquals(2, FlipbookAvatarHelper.resolveFrameIndex(isPlaying = true, currentStepIndex = 5, activeFrameCount = 3, idleFrameIndex = 3))
    }

    @Test
    fun isValidCustomFrameCount_acceptsTwoToEightOnly() {
        assertFalse(FlipbookAvatarHelper.isValidCustomFrameCount(0))
        assertFalse(FlipbookAvatarHelper.isValidCustomFrameCount(1))
        assertTrue(FlipbookAvatarHelper.isValidCustomFrameCount(2))
        assertTrue(FlipbookAvatarHelper.isValidCustomFrameCount(4))
        assertTrue(FlipbookAvatarHelper.isValidCustomFrameCount(8))
        assertFalse(FlipbookAvatarHelper.isValidCustomFrameCount(9))
    }

    @Test
    fun frameIntervalMs_scalesWithSpeedMultiplierAndClampsSafely() {
        assertEquals(500L, FlipbookAvatarHelper.frameIntervalMs(120, 1.0f))
        assertEquals(1000L, FlipbookAvatarHelper.frameIntervalMs(120, 0.5f))
        assertEquals(250L, FlipbookAvatarHelper.frameIntervalMs(120, 2.0f))
    }

    @Test
    fun clampTransform_keepsValuesWithinSafeBounds() {
        val clampedLow = FlipbookAvatarHelper.clampTransform(
            AvatarTransform(scale = 0.2f, offsetX = -3.0f, offsetY = -2.5f)
        )
        assertEquals(FlipbookAvatarHelper.MIN_SCALE, clampedLow.scale, 0.0001f)
        assertEquals(FlipbookAvatarHelper.MIN_OFFSET, clampedLow.offsetX, 0.0001f)
        assertEquals(FlipbookAvatarHelper.MIN_OFFSET, clampedLow.offsetY, 0.0001f)

        val clampedHigh = FlipbookAvatarHelper.clampTransform(
            AvatarTransform(scale = 5.0f, offsetX = 2.0f, offsetY = 4.0f)
        )
        assertEquals(FlipbookAvatarHelper.MAX_SCALE, clampedHigh.scale, 0.0001f)
        assertEquals(FlipbookAvatarHelper.MAX_OFFSET, clampedHigh.offsetX, 0.0001f)
        assertEquals(FlipbookAvatarHelper.MAX_OFFSET, clampedHigh.offsetY, 0.0001f)
    }
}
