package com.example.cynsnano

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackMetadataHelperTest {

    @Test
    fun resolveTitle_usesMetadataWhenPresentAndFallsBackToFileName() {
        assertEquals("Midnight City", TrackMetadataHelper.resolveTitle("  Midnight City  ", "01_track.mp3"))
        assertEquals("01_track", TrackMetadataHelper.resolveTitle(null, "01_track.mp3"))
        assertEquals("01_track", TrackMetadataHelper.resolveTitle("   ", "01_track.flac"))
    }

    @Test
    fun resolveArtistAndAlbum_applyFallbacksWhenMissingOrBlank() {
        assertEquals("Daft Punk", TrackMetadataHelper.resolveArtist(" Daft Punk "))
        assertEquals("Unknown Artist", TrackMetadataHelper.resolveArtist(null))
        assertEquals("Unknown Artist", TrackMetadataHelper.resolveArtist("   "))

        assertEquals("Discovery", TrackMetadataHelper.resolveAlbum(" Discovery "))
        assertEquals("Unknown Album", TrackMetadataHelper.resolveAlbum(null))
        assertEquals("Unknown Album", TrackMetadataHelper.resolveAlbum(""))
    }

    @Test
    fun parseDurationMs_handlesValidInvalidAndNegativeInputs() {
        assertEquals(185000L, TrackMetadataHelper.parseDurationMs("185000"))
        assertEquals(0L, TrackMetadataHelper.parseDurationMs("-500"))
        assertEquals(0L, TrackMetadataHelper.parseDurationMs("not-a-number"))
        assertEquals(0L, TrackMetadataHelper.parseDurationMs(null))
    }

    @Test
    fun formatDuration_formatsMinutesSecondsAndHours() {
        assertEquals("0:00", TrackMetadataHelper.formatDuration(0L))
        assertEquals("0:00", TrackMetadataHelper.formatDuration(-1000L))
        assertEquals("0:09", TrackMetadataHelper.formatDuration(9_000L))
        assertEquals("3:45", TrackMetadataHelper.formatDuration(225_000L))
        assertEquals("1:05:09", TrackMetadataHelper.formatDuration(3_909_000L))
    }

    @Test
    fun nextRepeatMode_cyclesOffToAllToOneToOff() {
        assertEquals(Player.REPEAT_MODE_ALL, TrackMetadataHelper.nextRepeatMode(Player.REPEAT_MODE_OFF))
        assertEquals(Player.REPEAT_MODE_ONE, TrackMetadataHelper.nextRepeatMode(Player.REPEAT_MODE_ALL))
        assertEquals(Player.REPEAT_MODE_OFF, TrackMetadataHelper.nextRepeatMode(Player.REPEAT_MODE_ONE))
    }

    @Test
    fun parsePositiveNumber_handlesPlainSlashPaddedAndInvalidValues() {
        assertEquals(3, TrackMetadataHelper.parsePositiveNumber("3"))
        assertEquals(3, TrackMetadataHelper.parsePositiveNumber("03"))
        assertEquals(3, TrackMetadataHelper.parsePositiveNumber("3/12"))
        assertEquals(2, TrackMetadataHelper.parsePositiveNumber(" 2 / 2 "))
        assertEquals(null, TrackMetadataHelper.parsePositiveNumber("0"))
        assertEquals(null, TrackMetadataHelper.parsePositiveNumber("0/10"))
        assertEquals(null, TrackMetadataHelper.parsePositiveNumber("-1"))
        assertEquals(null, TrackMetadataHelper.parsePositiveNumber("abc"))
        assertEquals(null, TrackMetadataHelper.parsePositiveNumber("   "))
        assertEquals(null, TrackMetadataHelper.parsePositiveNumber(null))
    }
}
