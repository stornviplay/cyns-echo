package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackCacheHelperTest {

    private fun cached(
        uri: String,
        name: String,
        modified: Long,
        detectedBpm: Int? = null,
        manualBpm: Int? = null
    ) = CachedTrackEntity(
        uriString = uri,
        folderTreeUriString = "content://tree/music",
        displayName = name,
        title = name.substringBeforeLast('.'),
        artist = "Artist",
        album = "Album",
        durationMs = 180_000L,
        lastModifiedMs = modified,
        discNumber = 1,
        trackNumber = 1,
        coverArtPath = null,
        detectedBpm = detectedBpm,
        manualBpm = manualBpm,
        bpmAnalyzed = detectedBpm != null
    )

    @Test
    fun computeCacheDiff_keepsUnchangedAndExtractsNewOrModified() {
        val existing = listOf(
            cached("content://1", "song1.mp3", 1000L, detectedBpm = 120),
            cached("content://2", "song2.mp3", 2000L),
            cached("content://3", "deleted.mp3", 3000L)
        )
        val scanned = listOf(
            ScannedAudioFile("content://1", "song1.mp3", 1000L),
            ScannedAudioFile("content://2", "song2.mp3", 2500L),
            ScannedAudioFile("content://4", "new.mp3", 4000L)
        )

        val diff = TrackCacheHelper.computeCacheDiff(scanned, existing)

        assertEquals(listOf("content://1"), diff.unchanged.map { it.uriString })
        assertEquals(listOf("content://2", "content://4"), diff.toExtract.map { it.uriString })
        assertEquals(listOf("content://3"), diff.toDeleteUriStrings)
    }

    @Test
    fun computeCacheDiff_reExtractsWhenDisplayNameChanges() {
        val existing = listOf(
            cached("content://1", "old_name.mp3", 1000L)
        )
        val scanned = listOf(
            ScannedAudioFile("content://1", "new_name.mp3", 1000L)
        )

        val diff = TrackCacheHelper.computeCacheDiff(scanned, existing)

        assertTrue(diff.unchanged.isEmpty())
        assertEquals(listOf("content://1"), diff.toExtract.map { it.uriString })
        assertTrue(diff.toDeleteUriStrings.isEmpty())
    }

    @Test
    fun coverArtCacheFileName_isDeterministicAndSafe() {
        val nameA1 = TrackCacheHelper.coverArtCacheFileName("content://tree/music/track 1.mp3")
        val nameA2 = TrackCacheHelper.coverArtCacheFileName("content://tree/music/track 1.mp3")
        val nameB = TrackCacheHelper.coverArtCacheFileName("content://tree/music/track 2.mp3")

        assertEquals(nameA1, nameA2)
        assertNotEquals(nameA1, nameB)
        assertTrue(nameA1.endsWith(".img"))
        assertTrue(nameA1.none { it == '/' || it == ':' || it == ' ' })
    }

    @Test
    fun resolveEffectiveBpm_prefersManualOverDetected() {
        assertEquals(128, TrackCacheHelper.resolveEffectiveBpm(detectedBpm = 64, manualBpm = 128))
        assertEquals(95, TrackCacheHelper.resolveEffectiveBpm(detectedBpm = 95, manualBpm = null))
        assertNull(TrackCacheHelper.resolveEffectiveBpm(detectedBpm = null, manualBpm = null))
    }
}
