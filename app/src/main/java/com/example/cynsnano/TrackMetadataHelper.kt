package com.example.cynsnano

import androidx.media3.common.Player

object TrackMetadataHelper {
    const val UNKNOWN_ARTIST = "Unknown Artist"
    const val UNKNOWN_ALBUM = "Unknown Album"

    fun resolveTitle(rawTitle: String?, displayName: String): String {
        val cleaned = rawTitle?.trim()
        if (!cleaned.isNullOrEmpty()) return cleaned
        return PlaybackQueueHelper.formatNotificationTitle(displayName)
    }

    fun resolveArtist(rawArtist: String?): String {
        val cleaned = rawArtist?.trim()
        return if (!cleaned.isNullOrEmpty()) cleaned else UNKNOWN_ARTIST
    }

    fun resolveAlbum(rawAlbum: String?): String {
        val cleaned = rawAlbum?.trim()
        return if (!cleaned.isNullOrEmpty()) cleaned else UNKNOWN_ALBUM
    }

    fun parseDurationMs(rawDuration: String?): Long {
        val parsed = rawDuration?.trim()?.toLongOrNull() ?: return 0L
        return if (parsed > 0L) parsed else 0L
    }

    fun parsePositiveNumber(rawValue: String?): Int? {
        val cleaned = rawValue?.trim()
        if (cleaned.isNullOrEmpty()) return null
        val numberPart = cleaned.substringBefore('/').trim()
        val parsed = numberPart.toIntOrNull() ?: return null
        return if (parsed > 0) parsed else null
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (if (durationMs > 0L) durationMs else 0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%d:%02d", minutes, seconds)
        }
    }

    fun nextRepeatMode(currentMode: Int): Int {
        return when (currentMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
}
