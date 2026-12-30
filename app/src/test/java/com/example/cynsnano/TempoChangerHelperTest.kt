package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Test

class TempoChangerHelperTest {

    @Test
    fun computeSpeedRatio_calculatesAndClampsSafely() {
        assertEquals(1.0f, TempoChangerHelper.computeSpeedRatio(120, 120), 0.001f)
        assertEquals(1.25f, TempoChangerHelper.computeSpeedRatio(120, 150), 0.001f)
        assertEquals(0.75f, TempoChangerHelper.computeSpeedRatio(120, 90), 0.001f)
        assertEquals(2.0f, TempoChangerHelper.computeSpeedRatio(80, 240), 0.001f)
        assertEquals(0.5f, TempoChangerHelper.computeSpeedRatio(180, 60), 0.001f)
        assertEquals(1.0f, TempoChangerHelper.computeSpeedRatio(null, 130), 0.001f)
    }

    @Test
    fun resolveEffectivePlaybackBpm_usesCustomOnlyForMatchingActiveTrack() {
        val customState = TempoChangerState(
            trackMediaId = "uri://songA",
            baseBpm = 120,
            customBpm = 135,
            isCustomActive = true,
            speedRatio = 1.125f
        )

        assertEquals(
            135,
            TempoChangerHelper.resolveEffectivePlaybackBpm(120, customState, "uri://songA")
        )
        assertEquals(
            100,
            TempoChangerHelper.resolveEffectivePlaybackBpm(100, customState, "uri://songB")
        )
        assertEquals(
            120,
            TempoChangerHelper.resolveEffectivePlaybackBpm(
                120,
                customState.copy(isCustomActive = false),
                "uri://songA"
            )
        )
    }
}
