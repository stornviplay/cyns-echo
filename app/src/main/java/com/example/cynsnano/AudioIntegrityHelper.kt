package com.example.cynsnano

import java.io.InputStream
import java.util.Locale

data class CorruptedFileIssue(
    val displayName: String,
    val reason: String
)

object AudioIntegrityHelper {

    const val ZERO_HOLE_THRESHOLD_BYTES = 128 * 1024
    private const val HEADER_PADDING_SKIP_BYTES = 512 * 1024L
    private const val BUFFER_SIZE = 64 * 1024

    /**
     * Streams an audio file and returns a plain-English corruption reason if a serious defect
     * is detected (empty file, broken FLAC/WAV header, or >= 128 KB consecutive zero-byte hole
     * inside the audio payload after the header/padding region), or null when intact.
     */
    fun inspectStream(displayName: String, input: InputStream): String? {
        val buffer = ByteArray(BUFFER_SIZE)
        val header = ByteArray(4)
        var headerBytesRead = 0
        var totalBytes = 0L

        var currentZeroRun = 0L
        var currentZeroStart = 0L
        var maxPayloadZeroRun = 0L
        var maxPayloadZeroStart = 0L

        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break

            if (headerBytesRead < 4) {
                val toCopy = minOf(4 - headerBytesRead, read)
                System.arraycopy(buffer, 0, header, headerBytesRead, toCopy)
                headerBytesRead += toCopy
            }

            for (i in 0 until read) {
                val offset = totalBytes + i
                if (buffer[i].toInt() == 0) {
                    if (currentZeroRun == 0L) {
                        currentZeroStart = offset
                    }
                    currentZeroRun++
                    if (currentZeroStart >= HEADER_PADDING_SKIP_BYTES && currentZeroRun > maxPayloadZeroRun) {
                        maxPayloadZeroRun = currentZeroRun
                        maxPayloadZeroStart = currentZeroStart
                    }
                } else {
                    currentZeroRun = 0L
                }
            }

            totalBytes += read
        }

        if (totalBytes == 0L) {
            return "Empty file (0 bytes)"
        }

        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        if (headerBytesRead >= 4) {
            val h0 = header[0].toInt() and 0xFF
            val h1 = header[1].toInt() and 0xFF
            val h2 = header[2].toInt() and 0xFF
            val h3 = header[3].toInt() and 0xFF
            val isId3 = h0 == 'I'.code && h1 == 'D'.code && h2 == '3'.code

            if (ext == "flac") {
                val isFlac = h0 == 'f'.code && h1 == 'L'.code && h2 == 'a'.code && h3 == 'C'.code
                if (!isFlac && !isId3) {
                    return "Invalid FLAC header (file may be damaged or misnamed)"
                }
            } else if (ext == "wav") {
                val isRiff = h0 == 'R'.code && h1 == 'I'.code && h2 == 'F'.code && h3 == 'F'.code
                if (!isRiff) {
                    return "Invalid WAV header (file may be damaged or misnamed)"
                }
            }
        }

        if (maxPayloadZeroRun >= ZERO_HOLE_THRESHOLD_BYTES) {
            val kb = maxPayloadZeroRun / 1024L
            val pct = ((maxPayloadZeroStart * 100.0) / totalBytes.toDouble()).toInt().coerceIn(0, 100)
            if (pct >= 15) {
                return "Corrupted blank section (${kb} KB of zeroes at ${pct}%)"
            }
        }

        return null
    }
}
