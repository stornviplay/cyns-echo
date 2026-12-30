package com.example.cynsnano

import java.io.ByteArrayInputStream
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioIntegrityHelperTest {

    @Test
    fun inspectStream_healthyFlacPasses() {
        val data = ByteArray(1024) { 0x55 }
        data[0] = 'f'.code.toByte()
        data[1] = 'L'.code.toByte()
        data[2] = 'a'.code.toByte()
        data[3] = 'C'.code.toByte()

        val issue = AudioIntegrityHelper.inspectStream("song.flac", ByteArrayInputStream(data))
        assertNull(issue)
    }

    @Test
    fun inspectStream_flagsEmptyFileAndBadFlacHeader() {
        val emptyIssue = AudioIntegrityHelper.inspectStream("empty.mp3", ByteArrayInputStream(ByteArray(0)))
        assertNotNull(emptyIssue)
        assertTrue(emptyIssue!!.contains("Empty", ignoreCase = true))

        val badFlac = ByteArray(256) { 0x22 }
        val headerIssue = AudioIntegrityHelper.inspectStream("broken.flac", ByteArrayInputStream(badFlac))
        assertNotNull(headerIssue)
        assertTrue(headerIssue!!.contains("FLAC", ignoreCase = true))
    }

    @Test
    fun inspectStream_ignoresHeaderPaddingAndFlagsMidFileZeroHole() {
        // 1) Healthy FLAC with 150 KB legal header padding at the start -> should pass
        val padded = ByteArray(1024 * 1024) { 0x42 }
        padded[0] = 'f'.code.toByte()
        padded[1] = 'L'.code.toByte()
        padded[2] = 'a'.code.toByte()
        padded[3] = 'C'.code.toByte()
        for (i in 1024 until (151 * 1024)) {
            padded[i] = 0
        }
        assertNull(AudioIntegrityHelper.inspectStream("padded.flac", ByteArrayInputStream(padded)))

        // 2) Corrupted FLAC with 140 KB zero hole at 60% (~600 KB into a 1 MB file) -> flagged
        val corrupted = ByteArray(1024 * 1024) { 0x42 }
        corrupted[0] = 'f'.code.toByte()
        corrupted[1] = 'L'.code.toByte()
        corrupted[2] = 'a'.code.toByte()
        corrupted[3] = 'C'.code.toByte()
        for (i in (600 * 1024) until (740 * 1024)) {
            corrupted[i] = 0
        }
        val issue = AudioIntegrityHelper.inspectStream("phalanx.flac", ByteArrayInputStream(corrupted))
        assertNotNull(issue)
        assertTrue(issue!!.contains("140 KB"))
    }
}
