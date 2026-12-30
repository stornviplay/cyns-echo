package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioFormatHelperTest {

    @Test
    fun formatBadge_losslessFlacIncludesBitDepthAndSampleRate() {
        val badge = AudioFormatHelper.formatBadge(
            mimeType = "audio/flac",
            sampleRateHz = 44100,
            bitrateBps = 950_000,
            pcmBitDepth = 16
        )
        assertEquals("FLAC • 16-bit / 44.1 kHz", badge)

        val hiRes = AudioFormatHelper.formatBadge(
            mimeType = "audio/flac",
            sampleRateHz = 96000,
            bitrateBps = 2_800_000,
            pcmBitDepth = 24
        )
        assertEquals("FLAC • 24-bit / 96 kHz", hiRes)
    }

    @Test
    fun formatBadge_lossyMp3AndAacShowBitrate() {
        val mp3 = AudioFormatHelper.formatBadge(
            mimeType = "audio/mpeg",
            sampleRateHz = 44100,
            bitrateBps = 320_000,
            pcmBitDepth = null
        )
        assertEquals("MP3 • 320 kbps", mp3)

        val aac = AudioFormatHelper.formatBadge(
            mimeType = "audio/mp4a-latm",
            sampleRateHz = 48000,
            bitrateBps = 256_000,
            pcmBitDepth = null
        )
        assertEquals("AAC • 256 kbps", aac)
    }

    @Test
    fun formatBadge_fallsBackGracefullyWhenSpecsMissing() {
        val formatOnly = AudioFormatHelper.formatBadge(
            mimeType = "audio/flac",
            sampleRateHz = -1,
            bitrateBps = -1,
            pcmBitDepth = null
        )
        assertEquals("FLAC", formatOnly)

        val fromExtension = AudioFormatHelper.formatBadge(
            mimeType = null,
            sampleRateHz = -1,
            bitrateBps = -1,
            pcmBitDepth = null,
            fileNameFallback = "01 - Track.opus"
        )
        assertEquals("OPUS", fromExtension)

        val unknown = AudioFormatHelper.formatBadge(
            mimeType = null,
            sampleRateHz = -1,
            bitrateBps = -1,
            pcmBitDepth = null,
            fileNameFallback = "readme.txt"
        )
        assertNull(unknown)
    }
}
