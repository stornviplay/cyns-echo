package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlaybackQueueHelperTest {

    @Test
    fun formatNotificationTitle_stripsCommonAudioExtension() {
        assertEquals("01_Test_Song", PlaybackQueueHelper.formatNotificationTitle("01_Test_Song.mp3"))
        assertEquals("My.Favorite.Track", PlaybackQueueHelper.formatNotificationTitle("My.Favorite.Track.flac"))
    }

    @Test
    fun formatNotificationTitle_handlesNoExtensionAndBlankNames() {
        assertEquals("AmbientLoop", PlaybackQueueHelper.formatNotificationTitle("AmbientLoop"))
        assertEquals("Unknown Track", PlaybackQueueHelper.formatNotificationTitle("   "))
    }

    @Test
    fun findTrackIndexById_returnsMatchingIndexOrMinusOne() {
        val ids = listOf("content://music/1", "content://music/2", "content://music/3")
        assertEquals(1, PlaybackQueueHelper.findTrackIndexById(ids, "content://music/2"))
        assertEquals(-1, PlaybackQueueHelper.findTrackIndexById(ids, "content://music/99"))
        assertEquals(-1, PlaybackQueueHelper.findTrackIndexById(ids, null))
    }

    @Test
    fun buildTrackFromMetadata_usesProvidedValuesAndAppliesFallbacks() {
        val full = PlaybackQueueHelper.buildTrackFromMetadata(
            mediaId = "content://music/song1.mp3",
            title = "Neon Skyline",
            artist = "Synth Wave",
            album = "Night Drive",
            durationMs = 215_000L
        )
        assertEquals("Neon Skyline", full.title)
        assertEquals("Synth Wave", full.artist)
        assertEquals("Night Drive", full.album)
        assertEquals(215_000L, full.durationMs)

        val fallback = PlaybackQueueHelper.buildTrackFromMetadata(
            mediaId = "content://music/demo_track.mp3",
            title = null,
            artist = "   ",
            album = null,
            durationMs = -5L
        )
        assertEquals("demo_track", fallback.title)
        assertEquals(TrackMetadataHelper.UNKNOWN_ARTIST, fallback.artist)
        assertEquals(TrackMetadataHelper.UNKNOWN_ALBUM, fallback.album)
        assertEquals(0L, fallback.durationMs)
    }

    @Test
    fun extractUpNextIndices_returnsUpcomingItemsAfterCurrent() {
        assertEquals(listOf(2, 3, 4), PlaybackQueueHelper.extractUpNextIndices(itemCount = 5, currentIndex = 1))
        assertEquals(emptyList<Int>(), PlaybackQueueHelper.extractUpNextIndices(itemCount = 5, currentIndex = 4))
        assertEquals(emptyList<Int>(), PlaybackQueueHelper.extractUpNextIndices(itemCount = 0, currentIndex = 0))
        assertEquals(emptyList<Int>(), PlaybackQueueHelper.extractUpNextIndices(itemCount = 3, currentIndex = -1))
    }

    private fun resolvedItem(
        id: Long,
        title: String,
        position: Int,
        linkToNext: Boolean = false,
        isMissing: Boolean = false
    ): ResolvedPlaylistItem {
        val entry = PlaylistEntryEntity(
            id = id,
            playlistId = 1L,
            trackUriString = "uri://$id",
            displayName = "$title.mp3",
            title = title,
            artist = "Art",
            album = "Alb",
            addedAtMs = id * 100L,
            position = position,
            linkToNext = linkToNext
        )
        val track = if (isMissing) null else AudioTrack(displayName = "$title.mp3", title = title)
        return ResolvedPlaylistItem(entry = entry, track = track, isMissing = isMissing)
    }

    @Test
    fun shufflePreservingChains_keepsTwoAndThreeTrackChainsInExactOrderAcross50Shuffles() {
        val items = listOf(
            resolvedItem(1L, "A", 0, linkToNext = true),
            resolvedItem(2L, "B", 1, linkToNext = true),
            resolvedItem(3L, "C", 2, linkToNext = false),
            resolvedItem(4L, "D", 3, linkToNext = false),
            resolvedItem(5L, "E", 4, linkToNext = true),
            resolvedItem(6L, "F", 5, linkToNext = false),
            resolvedItem(7L, "G", 6, linkToNext = false)
        )

        for (seed in 1..50) {
            val shuffled = PlaybackQueueHelper.shufflePreservingChains(items, Random(seed))
            val titles = shuffled.map { it.track.title }
            assertEquals(7, titles.size)

            val idxA = titles.indexOf("A")
            assertEquals("B", titles[idxA + 1])
            assertEquals("C", titles[idxA + 2])
            assertTrue(PlaybackQueueHelper.areAdjacentTracksLinked(shuffled[idxA], shuffled[idxA + 1]))
            assertTrue(PlaybackQueueHelper.areAdjacentTracksLinked(shuffled[idxA + 1], shuffled[idxA + 2]))

            val idxE = titles.indexOf("E")
            assertEquals("F", titles[idxE + 1])
            assertTrue(PlaybackQueueHelper.areAdjacentTracksLinked(shuffled[idxE], shuffled[idxE + 1]))

            val idxD = titles.indexOf("D")
            assertNull(shuffled[idxD].linkedChainId)
        }
    }

    @Test
    fun buildPlayableBlocks_splitsChainCleanlyWhenMiddleTrackIsMissing() {
        val items = listOf(
            resolvedItem(1L, "A", 0, linkToNext = true, isMissing = false),
            resolvedItem(2L, "B", 1, linkToNext = true, isMissing = true),
            resolvedItem(3L, "C", 2, linkToNext = false, isMissing = false)
        )

        val blocks = PlaybackQueueHelper.buildPlayableBlocks(items)
        assertEquals(2, blocks.size)
        assertEquals(listOf("A"), blocks[0].map { it.track.title })
        assertEquals(listOf("C"), blocks[1].map { it.track.title })
        assertNull(blocks[0][0].linkedChainId)
        assertNull(blocks[1][0].linkedChainId)
        assertFalse(PlaybackQueueHelper.areAdjacentTracksLinked(blocks[0][0], blocks[1][0]))
    }

    @Test
    fun areAdjacentTracksLinked_distinguishesDifferentChainsAndUnlinkedTracks() {
        val items = listOf(
            resolvedItem(1L, "A", 0, linkToNext = true),
            resolvedItem(2L, "B", 1, linkToNext = false),
            resolvedItem(3L, "C", 2, linkToNext = true),
            resolvedItem(4L, "D", 3, linkToNext = false)
        )

        val flat = PlaybackQueueHelper.flattenBlocks(PlaybackQueueHelper.buildPlayableBlocks(items))
        assertNotNull(flat[0].linkedChainId)
        assertTrue(PlaybackQueueHelper.areAdjacentTracksLinked(flat[0], flat[1]))
        assertFalse(PlaybackQueueHelper.areAdjacentTracksLinked(flat[1], flat[2]))
        assertTrue(PlaybackQueueHelper.areAdjacentTracksLinked(flat[2], flat[3]))
    }

    @Test
    fun playNextInsertIndex_placesTrackImmediatelyAfterCurrentItem() {
        assertEquals(0, PlaybackQueueHelper.playNextInsertIndex(itemCount = 0, currentIndex = -1))
        assertEquals(0, PlaybackQueueHelper.playNextInsertIndex(itemCount = 3, currentIndex = -1))
        assertEquals(1, PlaybackQueueHelper.playNextInsertIndex(itemCount = 5, currentIndex = 0))
        assertEquals(3, PlaybackQueueHelper.playNextInsertIndex(itemCount = 5, currentIndex = 2))
        assertEquals(5, PlaybackQueueHelper.playNextInsertIndex(itemCount = 5, currentIndex = 4))
    }

    @Test
    fun buildShuffledUpNextForPlaylist_keepsRestOfCurrentChainFirstAndPreservesOtherChains() {
        val items = listOf(
            resolvedItem(1L, "A", 0, linkToNext = true),
            resolvedItem(2L, "B", 1, linkToNext = false),
            resolvedItem(3L, "C", 2, linkToNext = true),
            resolvedItem(4L, "D", 3, linkToNext = false),
            resolvedItem(5L, "E", 4, linkToNext = false)
        )

        val currentId = items[0].track!!.displayName // "A"
        val shuffled = PlaybackQueueHelper.buildShuffledUpNextForPlaylist(items, currentId, Random(7))
        val titles = shuffled.map { it.track.title }

        assertEquals("B", titles.first())
        assertEquals(4, titles.size)
        val cIndex = titles.indexOf("C")
        assertEquals("D", titles[cIndex + 1])

        val restored = PlaybackQueueHelper.buildUnshuffledUpNextForPlaylist(items, currentId)
        assertEquals(listOf("B", "C", "D", "E"), restored.map { it.track.title })
    }

    @Test
    fun buildShuffledUpNextForTracks_excludesCurrentTrackAndRestoresOriginalOrder() {
        val tracks = listOf("T1", "T2", "T3", "T4", "T5").map {
            AudioTrack(displayName = "$it.mp3", title = it)
        }
        val currentId = "T2.mp3"

        val shuffled = PlaybackQueueHelper.buildShuffledUpNextForTracks(tracks, currentId, Random(99))
        assertEquals(4, shuffled.size)
        assertFalse(shuffled.any { it.displayName == currentId })

        val restored = PlaybackQueueHelper.buildUnshuffledUpNextForTracks(tracks, currentId)
        assertEquals(listOf("T3", "T4", "T5"), restored.map { it.title })
    }

    @Test
    fun extractPreviousIndices_returnsTracksBeforeCurrentIndex() {
        assertEquals(emptyList<Int>(), PlaybackQueueHelper.extractPreviousIndices(itemCount = 0, currentIndex = 0))
        assertEquals(emptyList<Int>(), PlaybackQueueHelper.extractPreviousIndices(itemCount = 5, currentIndex = 0))
        assertEquals(listOf(0, 1), PlaybackQueueHelper.extractPreviousIndices(itemCount = 5, currentIndex = 2))
        assertEquals(listOf(0, 1, 2, 3), PlaybackQueueHelper.extractPreviousIndices(itemCount = 5, currentIndex = 4))
    }
}
