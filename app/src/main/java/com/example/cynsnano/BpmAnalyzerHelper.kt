package com.example.cynsnano

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

object BpmAnalyzerHelper {
    const val MIN_BPM = 60
    const val MAX_BPM = 180
    const val MANUAL_MIN_BPM = 30
    const val MANUAL_MAX_BPM = 300
    const val UNKNOWN_BPM_LABEL = "-- BPM"

    private const val MIN_AUDIO_SECONDS = 4.0
    private const val SILENCE_RMS_THRESHOLD = 0.005f
    private const val MIN_CONFIDENCE_RATIO = 1.25f

    fun formatBpm(bpm: Int?): String {
        return if (bpm != null && bpm > 0) "$bpm BPM" else UNKNOWN_BPM_LABEL
    }

    fun parseManualBpm(input: String): Int? {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toIntOrNull() ?: return null
        return if (parsed in MANUAL_MIN_BPM..MANUAL_MAX_BPM) parsed else null
    }

    /**
     * Estimates tempo (BPM) from mono PCM samples normalized to [-1f, 1f].
     * Uses short-time RMS energy onset envelope + autocorrelation in [MIN_BPM, MAX_BPM].
     * Returns null if audio is too short, silent, or lacks a clear rhythmic pulse.
     */
    fun estimateBpmFromPcm(monoSamples: FloatArray, sampleRate: Int): Int? {
        if (sampleRate <= 0) return null
        val minSamples = (sampleRate * MIN_AUDIO_SECONDS).toInt()
        if (monoSamples.size < minSamples) return null

        // Check overall signal level to reject silence.
        var totalSq = 0.0
        for (s in monoSamples) {
            totalSq += s * s
        }
        val overallRms = sqrt(totalSq / monoSamples.size).toFloat()
        if (overallRms < SILENCE_RMS_THRESHOLD) return null

        // ~11.6 ms hop (~86 frames/sec at 44.1 kHz), ~23.2 ms frame
        val hopSize = (sampleRate * 0.0116).toInt().coerceAtLeast(1)
        val frameSize = hopSize * 2
        val frameCount = (monoSamples.size - frameSize) / hopSize
        if (frameCount < 64) return null

        val energies = FloatArray(frameCount)
        for (i in 0 until frameCount) {
            val start = i * hopSize
            var sumSq = 0.0
            for (j in 0 until frameSize) {
                val sample = monoSamples[start + j]
                sumSq += sample * sample
            }
            energies[i] = sqrt(sumSq / frameSize).toFloat()
        }

        // Half-wave rectified first-order difference (onset strength).
        val rawOnset = FloatArray(frameCount)
        for (i in 1 until frameCount) {
            val diff = energies[i] - energies[i - 1]
            rawOnset[i] = if (diff > 0f) diff else 0f
        }

        // Subtract local moving average to emphasize rhythmic transients.
        val smoothRadius = 8
        val onset = FloatArray(frameCount)
        var sumOnset = 0f
        for (i in 0 until frameCount) {
            val lo = max(0, i - smoothRadius)
            val hi = (i + smoothRadius).coerceAtMost(frameCount - 1)
            var localSum = 0f
            for (k in lo..hi) {
                localSum += rawOnset[k]
            }
            val localMean = localSum / (hi - lo + 1)
            val value = (rawOnset[i] - localMean).coerceAtLeast(0f)
            onset[i] = value
            sumOnset += value
        }
        if (sumOnset <= 1e-6f) return null

        val envRate = sampleRate.toDouble() / hopSize.toDouble()
        val minLag = ((60.0 / MAX_BPM) * envRate).toInt().coerceAtLeast(1)
        val maxLag = ((60.0 / MIN_BPM) * envRate).toInt().coerceAtMost(frameCount / 2)
        if (minLag >= maxLag) return null

        var bestLag = -1
        var bestWeightedScore = 0.0
        var bestRawScore = 0.0
        var rawScoreSum = 0.0
        var lagCount = 0

        for (lag in minLag..maxLag) {
            var corr = 0.0
            val limit = frameCount - lag
            for (i in 0 until limit) {
                corr += onset[i] * onset[i + lag]
            }
            val normalized = corr / limit
            rawScoreSum += normalized
            lagCount++

            // Gentle perceptual prior centered near 118 BPM (log-normal) to reduce octave errors.
            val candidateBpm = (60.0 * envRate) / lag
            val logRatio = ln(candidateBpm / 118.0)
            val prior = exp(-0.5 * (logRatio / 0.55) * (logRatio / 0.55))
            val weighted = normalized * (0.75 + 0.25 * prior)

            if (weighted > bestWeightedScore) {
                bestWeightedScore = weighted
                bestRawScore = normalized
                bestLag = lag
            }
        }

        if (bestLag <= 0 || lagCount == 0) return null
        val meanScore = rawScoreSum / lagCount
        if (meanScore <= 0.0 || (bestRawScore / meanScore) < MIN_CONFIDENCE_RATIO) {
            return null
        }

        val estimatedBpm = ((60.0 * envRate) / bestLag).roundToInt()
        return estimatedBpm.coerceIn(MIN_BPM, MAX_BPM)
    }
}
