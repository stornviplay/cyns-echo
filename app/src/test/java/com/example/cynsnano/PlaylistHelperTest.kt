package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistHelperTest {

    @Test
    fun sanitizePlaylistName_trimsAndRejectsBlank() {
        assertEquals("Road Trip", PlaylistHelper.sanitizePlaylistName("  Road Trip  "))
        assertNull(PlaylistHelper.sanitizePlaylistName(""))
        assertNull(PlaylistHelper.sanitizePlaylistName("   "))
    }

    @Test
    fun resolveEntries_matchesAvailableTracksAndMarksMissing() {
        val liveTrack = AudioTrack(
            displayName = "song1.mp3",
            title = "Live Title",
            artist = "Live Artist",
            album = "Live Album"
        )
        val entries = listOf(
            PlaylistEntryEntity(
                id = 1L,
                playlistId = 10L,
                trackUriString = "content://music/song1.mp3",
                displayName = "song1.mp3",
                title = "Old Title",
                artist = "Old Artist",
                album = "Old Album",
                addedAtMs = 100L
            ),
            PlaylistEntryEntity(
                id = 2L,
                playlistId = 10L,
                trackUriString = "content://music/deleted.mp3",
                displayName = "deleted.mp3",
                title = "Deleted Song",
                artist = "Missing Artist",
                album = "Missing Album",
                addedAtMs = 200L
            )
        )

        val resolved = PlaylistHelper.resolveEntries(
            entries = entries,
            availableTracksByUri = mapOf("content://music/song1.mp3" to liveTrack)
        )

        assertEquals(2, resolved.size)
        assertFalse(resolved[0].isMissing)
        assertEquals("Live Title", resolved[0].displayTitle)
        assertEquals("Live Artist", resolved[0].displayArtist)

        assertTrue(resolved[1].isMissing)
        assertNull(resolved[1].track)
        assertEquals("Deleted Song", resolved[1].displayTitle)
        assertEquals("Missing Artist", resolved[1].displayArtist)
    }

    @Test
    fun playableTracks_excludesMissingEntriesAndPreservesOrder() {
        val trackA = AudioTrack(displayName = "a.mp3", title = "A")
        val trackC = AudioTrack(displayName = "c.mp3", title = "C")
        val entries = listOf(
            PlaylistEntryEntity(1L, 1L, "uri://a", "a.mp3", "A", "Art", "Alb", 10L),
            PlaylistEntryEntity(2L, 1L, "uri://b", "b.mp3", "B", "Art", "Alb", 20L),
            PlaylistEntryEntity(3L, 1L, "uri://c", "c.mp3", "C", "Art", "Alb", 30L)
        )

        val resolved = PlaylistHelper.resolveEntries(
            entries = entries,
            availableTracksByUri = mapOf("uri://a" to trackA, "uri://c" to trackC)
        )

        val playable = PlaylistHelper.playableTracks(resolved)
        assertEquals(listOf("A", "C"), playable.map { it.title })
        assertEquals(1, PlaylistHelper.countMissing(resolved))
    }

    @Test
    fun resolveEntries_sortsByAddedTimeThenId() {
        val track1 = AudioTrack(displayName = "first.mp3", title = "First")
        val track2 = AudioTrack(displayName = "second.mp3", title = "Second")
        val entries = listOf(
            PlaylistEntryEntity(2L, 1L, "uri://2", "second.mp3", "Second", "Art", "Alb", 200L),
            PlaylistEntryEntity(1L, 1L, "uri://1", "first.mp3", "First", "Art", "Alb", 100L)
        )

        val resolved = PlaylistHelper.resolveEntries(
            entries = entries,
            availableTracksByUri = mapOf("uri://1" to track1, "uri://2" to track2)
        )

        assertEquals(listOf("First", "Second"), resolved.map { it.displayTitle })
    }

    private fun entry(
        id: Long,
        title: String,
        position: Int = id.toInt() - 1,
        linkToNext: Boolean = false
    ): PlaylistEntryEntity {
        return PlaylistEntryEntity(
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
    }

    @Test
    fun resolveEntries_sortsByPositionBeforeAddedTime() {
        val entries = listOf(
            entry(1L, "A", position = 2),
            entry(2L, "B", position = 0),
            entry(3L, "C", position = 1)
        )
        val resolved = PlaylistHelper.resolveEntries(entries, emptyMap())
        assertEquals(listOf("B", "C", "A"), resolved.map { it.displayTitle })
    }

    @Test
    fun linkTrackToNext_createsTwoAndThreeTrackChainsAndBlocksFourth() {
        val initial = listOf(
            entry(1L, "A", 0),
            entry(2L, "B", 1),
            entry(3L, "C", 2),
            entry(4L, "D", 3)
        )

        val linkedAB = PlaylistHelper.linkTrackToNext(initial, 0)
        assertTrue(linkedAB[0].linkToNext)
        assertFalse(linkedAB[1].linkToNext)

        val linkedABC = PlaylistHelper.linkTrackToNext(linkedAB, 1)
        assertTrue(linkedABC[0].linkToNext)
        assertTrue(linkedABC[1].linkToNext)
        assertFalse(linkedABC[2].linkToNext)

        val info = PlaylistHelper.computeChainInfo(linkedABC)
        assertEquals(3, info[0].chainLength)
        assertEquals(0, info[0].positionInChain)
        assertEquals(3, info[1].chainLength)
        assertEquals(1, info[1].positionInChain)
        assertEquals(3, info[2].chainLength)
        assertEquals(2, info[2].positionInChain)
        assertFalse(info[2].canLinkToNext)
        assertNull(info[3].chainId)

        // Attempting to link C -> D (4th track) is blocked.
        val attemptedABCD = PlaylistHelper.linkTrackToNext(linkedABC, 2)
        assertFalse(attemptedABCD[2].linkToNext)
    }

    @Test
    fun unlinkTrackFromNext_breaksLinkCleanly() {
        val linkedABC = listOf(
            entry(1L, "A", 0, linkToNext = true),
            entry(2L, "B", 1, linkToNext = true),
            entry(3L, "C", 2, linkToNext = false)
        )

        val unlinked = PlaylistHelper.unlinkTrackFromNext(linkedABC, 0)
        assertFalse(unlinked[0].linkToNext)
        assertTrue(unlinked[1].linkToNext)
        val info = PlaylistHelper.computeChainInfo(unlinked)
        assertNull(info[0].chainId)
        assertEquals(2, info[1].chainLength)
        assertEquals(2, info[2].chainLength)
    }

    @Test
    fun reorderEntries_updatesPositionsAndBreaksDisruptedLinks() {
        val linkedABC = listOf(
            entry(1L, "A", 0, linkToNext = true),
            entry(2L, "B", 1, linkToNext = true),
            entry(3L, "C", 2, linkToNext = false),
            entry(4L, "D", 3, linkToNext = false)
        )

        // Move B (index 1) to the end (index 3): A->B and B->C both break.
        val reordered = PlaylistHelper.reorderEntries(linkedABC, fromIndex = 1, toIndex = 3)
        assertEquals(listOf("A", "C", "D", "B"), reordered.map { it.title })
        assertEquals(listOf(0, 1, 2, 3), reordered.map { it.position })
        assertEquals(listOf(false, false, false, false), reordered.map { it.linkToNext })
    }

    @Test
    fun reorderEntries_droppingIntoMiddleOfChainSplitsChain() {
        val entries = listOf(
            entry(1L, "A", 0, linkToNext = true),
            entry(2L, "B", 1, linkToNext = false),
            entry(3L, "C", 2, linkToNext = false)
        )

        // Move C (index 2) to index 1 (between A and B): A->B link breaks.
        val reordered = PlaylistHelper.reorderEntries(entries, fromIndex = 2, toIndex = 1)
        assertEquals(listOf("A", "C", "B"), reordered.map { it.title })
        assertFalse(reordered[0].linkToNext)
        assertFalse(reordered[1].linkToNext)
        assertFalse(reordered[2].linkToNext)
    }

    @Test
    fun removeEntryAndNormalize_removesMiddleTrackAndBreaksIncomingLink() {
        val linkedABC = listOf(
            entry(1L, "A", 0, linkToNext = true),
            entry(2L, "B", 1, linkToNext = true),
            entry(3L, "C", 2, linkToNext = false)
        )

        val afterRemove = PlaylistHelper.removeEntryAndNormalize(linkedABC, entryId = 2L)
        assertEquals(listOf("A", "C"), afterRemove.map { it.title })
        assertEquals(listOf(0, 1), afterRemove.map { it.position })
        assertFalse(afterRemove[0].linkToNext)
        assertFalse(afterRemove[1].linkToNext)
    }

    @Test
    fun favoritesPlaylist_detectionPinningAndMembershipWork() {
        assertTrue(PlaylistHelper.isFavoritesPlaylist("Favorites"))
        assertTrue(PlaylistHelper.isFavoritesPlaylist("  favorites  "))
        assertFalse(PlaylistHelper.isFavoritesPlaylist("Gym Mix"))

        val gym = PlaylistWithEntries(
            playlist = PlaylistEntity(id = 1L, name = "Gym Mix", createdAtMs = 100L),
            entries = emptyList()
        )
        val fav = PlaylistWithEntries(
            playlist = PlaylistEntity(id = 2L, name = "Favorites", createdAtMs = 500L),
            entries = listOf(entry(10L, "Fav Song", 0))
        )

        val sorted = PlaylistHelper.sortPlaylistsWithFavoritesFirst(listOf(gym, fav))
        assertEquals(listOf("Favorites", "Gym Mix"), sorted.map { it.playlist.name })
        assertTrue(PlaylistHelper.isTrackInFavorites(sorted, "uri://10"))
        assertFalse(PlaylistHelper.isTrackInFavorites(sorted, "uri://99"))
    }
}
