package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class BpmAnalyzerHelperTest {

    private fun buildSyntheticBeatPcm(
        bpm: Double,
        sampleRate: Int = 22050,
        durationSeconds: Int = 12
    ): FloatArray {
        val totalSamples = sampleRate * durationSeconds
        val samples = FloatArray(totalSamples)
        val beatIntervalSamples = (60.0 / bpm) * sampleRate
        val pulseLength = (sampleRate * 0.06).toInt() // 60ms percussive hit

        var beatStart = 0.0
        while (beatStart < totalSamples) {
            val startIdx = beatStart.toInt()
            for (i in 0 until pulseLength) {
                val idx = startIdx + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / sampleRate
                val envelope = exp(-t * 45.0)
                samples[idx] += (envelope * sin(2.0 * PI * 120.0 * t)).toFloat()
            }
            beatStart += beatIntervalSamples
        }
        return samples
    }

    @Test
    fun estimateBpmFromPcm_detects90Bpm() {
        val pcm = buildSyntheticBeatPcm(90.0)
        val detected = BpmAnalyzerHelper.estimateBpmFromPcm(pcm, 22050)
        assertNotNull(detected)
        assertTrue("Expected ~90 BPM, got $detected", detected!! in 88..92)
    }

    @Test
    fun estimateBpmFromPcm_detects120Bpm() {
        val pcm = buildSyntheticBeatPcm(120.0)
        val detected = BpmAnalyzerHelper.estimateBpmFromPcm(pcm, 22050)
        assertNotNull(detected)
        assertTrue("Expected ~120 BPM, got $detected", detected!! in 118..122)
    }

    @Test
    fun estimateBpmFromPcm_detects140Bpm() {
        val pcm = buildSyntheticBeatPcm(140.0)
        val detected = BpmAnalyzerHelper.estimateBpmFromPcm(pcm, 22050)
        assertNotNull(detected)
        assertTrue("Expected ~140 BPM, got $detected", detected!! in 138..142)
    }

    @Test
    fun estimateBpmFromPcm_returnsNullForSilenceOrTooShort() {
        val silence = FloatArray(22050 * 8) { 0f }
        assertNull(BpmAnalyzerHelper.estimateBpmFromPcm(silence, 22050))

        val tooShort = buildSyntheticBeatPcm(120.0, durationSeconds = 2)
        assertNull(BpmAnalyzerHelper.estimateBpmFromPcm(tooShort, 22050))
    }

    @Test
    fun formatBpm_andParseManualBpm_behaveCorrectly() {
        assertEquals("124 BPM", BpmAnalyzerHelper.formatBpm(124))
        assertEquals("-- BPM", BpmAnalyzerHelper.formatBpm(null))
        assertEquals("-- BPM", BpmAnalyzerHelper.formatBpm(0))

        assertEquals(128, BpmAnalyzerHelper.parseManualBpm("128"))
        assertEquals(95, BpmAnalyzerHelper.parseManualBpm("  95 "))
        assertNull(BpmAnalyzerHelper.parseManualBpm(""))
        assertNull(BpmAnalyzerHelper.parseManualBpm("abc"))
        assertNull(BpmAnalyzerHelper.parseManualBpm("10"))
        assertNull(BpmAnalyzerHelper.parseManualBpm("500"))
    }

    @Test
    fun effectiveBpm_manualOverrideWinsAndClearingFallsBack() {
        val base = AudioTrack(
            displayName = "song.mp3",
            detectedBpm = 64,
            manualBpm = null,
            bpmAnalyzed = true
        )
        assertEquals(64, base.effectiveBpm)

        val overridden = base.copy(manualBpm = 128)
        assertEquals(128, overridden.effectiveBpm)

        val cleared = overridden.copy(manualBpm = null)
        assertEquals(64, cleared.effectiveBpm)
    }
}
