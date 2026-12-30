package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LibraryHelperTest {

    private fun fakeTrack(
        title: String,
        artist: String = "Artist A",
        album: String = "Album A",
        lastModifiedMs: Long = 1000L,
        discNumber: Int? = null,
        trackNumber: Int? = null
    ): AudioTrack {
        return AudioTrack(
            displayName = "$title.mp3",
            title = title,
            artist = artist,
            album = album,
            durationMs = 180_000L,
            coverArtBytes = null,
            lastModifiedMs = lastModifiedMs,
            discNumber = discNumber,
            trackNumber = trackNumber
        )
    }

    @Test
    fun buildRandomMix_respectsMaxItemsAndIsDeterministicWithSeed() {
        val tracks = (1..15).map { fakeTrack(title = "Song $it") }
        val mix1 = LibraryHelper.buildRandomMix(tracks, maxItems = 5, random = Random(42))
        val mix2 = LibraryHelper.buildRandomMix(tracks, maxItems = 5, random = Random(42))

        assertEquals(5, mix1.size)
        assertEquals(mix1, mix2)
        assertTrue(mix1.all { it in tracks })
    }

    @Test
    fun groupRecentAlbums_ordersByNewestModifiedFirst() {
        val tracks = listOf(
            fakeTrack(title = "Old Song", artist = "Band 1", album = "Old Album", lastModifiedMs = 1000L),
            fakeTrack(title = "Mid Song", artist = "Band 2", album = "Mid Album", lastModifiedMs = 2000L),
            fakeTrack(title = "New Song", artist = "Band 3", album = "New Album", lastModifiedMs = 5000L),
            fakeTrack(title = "Older Track On New Album", artist = "Band 3", album = "New Album", lastModifiedMs = 1500L)
        )

        val recent = LibraryHelper.groupRecentAlbums(tracks)
        assertEquals(listOf("New Album", "Mid Album", "Old Album"), recent.map { it.albumName })
        assertEquals(5000L, recent.first().latestModifiedMs)
        assertEquals(2, recent.first().tracks.size)
    }

    @Test
    fun groupAlbumsAlphabetically_sortsByAlbumNameAndHandlesVariousArtists() {
        val tracks = listOf(
            fakeTrack(title = "Track B", artist = "Artist 1", album = "Zebra"),
            fakeTrack(title = "Track A", artist = "Artist 2", album = "Alpha"),
            fakeTrack(title = "Track C", artist = "Artist 3", album = "Alpha")
        )

        val albums = LibraryHelper.groupAlbumsAlphabetically(tracks)
        assertEquals(listOf("Alpha", "Zebra"), albums.map { it.albumName })
        assertEquals("Various Artists", albums[0].artistName)
        assertEquals("Artist 1", albums[1].artistName)
    }

    @Test
    fun groupArtistsAlphabetically_sortsByArtistAndCountsDistinctAlbums() {
        val tracks = listOf(
            fakeTrack(title = "Song 2", artist = "Beta", album = "Album 1"),
            fakeTrack(title = "Song 1", artist = "Alpha", album = "Album 1"),
            fakeTrack(title = "Song 3", artist = "Alpha", album = "Album 2"),
            fakeTrack(title = "Song 4", artist = "Alpha", album = "Album 2")
        )

        val artists = LibraryHelper.groupArtistsAlphabetically(tracks)
        assertEquals(listOf("Alpha", "Beta"), artists.map { it.artistName })
        assertEquals(3, artists[0].tracks.size)
        assertEquals(2, artists[0].albumCount)
        assertEquals(1, artists[1].albumCount)
    }

    @Test
    fun searchTracks_matchesTitleArtistAndAlbumCaseInsensitively() {
        val tracks = listOf(
            fakeTrack(title = "Midnight Rain", artist = "Taylor", album = "Midnights"),
            fakeTrack(title = "Bohemian Rhapsody", artist = "Queen", album = "A Night at the Opera"),
            fakeTrack(title = "Sakura", artist = "Ikimono", album = "Spring Collection")
        )

        assertEquals(listOf("Midnight Rain"), LibraryHelper.searchTracks(tracks, "midnight").map { it.title })
        assertEquals(listOf("Bohemian Rhapsody"), LibraryHelper.searchTracks(tracks, "QUEEN").map { it.title })
        assertEquals(listOf("Sakura"), LibraryHelper.searchTracks(tracks, "spring").map { it.title })
        assertEquals(3, LibraryHelper.searchTracks(tracks, "   ").size)
        assertTrue(LibraryHelper.searchTracks(tracks, "nonexistent").isEmpty())
    }

    @Test
    fun sortAlbumTracks_ordersByDiscThenTrackNumberWithAlphabeticalFallback() {
        val tracks = listOf(
            fakeTrack(title = "Zebra Intro", album = "Epic", discNumber = 1, trackNumber = 1),
            fakeTrack(title = "Alpha Finale", album = "Epic", discNumber = 2, trackNumber = 2),
            fakeTrack(title = "Hidden Bonus", album = "Epic", discNumber = null, trackNumber = null),
            fakeTrack(title = "Disc 2 Opener", album = "Epic", discNumber = 2, trackNumber = 1),
            fakeTrack(title = "Apple Second", album = "Epic", discNumber = 1, trackNumber = 2),
            fakeTrack(title = "Another Bonus", album = "Epic", discNumber = null, trackNumber = null)
        )

        val album = LibraryHelper.groupAlbumsAlphabetically(tracks).single()
        assertEquals(
            listOf(
                "Zebra Intro",
                "Apple Second",
                "Disc 2 Opener",
                "Alpha Finale",
                "Another Bonus",
                "Hidden Bonus"
            ),
            album.tracks.map { it.title }
        )
    }

    @Test
    fun sortTracksByBpm_ordersAscendingWithUnknownAtEnd() {
        val tracks = listOf(
            AudioTrack(displayName = "unknown.mp3", title = "Unknown Tempo", detectedBpm = null),
            AudioTrack(displayName = "fast.mp3", title = "Fast", detectedBpm = 140),
            AudioTrack(displayName = "slow.mp3", title = "Slow", detectedBpm = 88),
            AudioTrack(displayName = "manual.mp3", title = "Manual Override", detectedBpm = 64, manualBpm = 128),
            AudioTrack(displayName = "mid.mp3", title = "Mid", detectedBpm = 110)
        )

        val sorted = LibraryHelper.sortTracksByBpm(tracks)
        assertEquals(
            listOf("Slow", "Mid", "Manual Override", "Fast", "Unknown Tempo"),
            sorted.map { it.title }
        )
    }

    @Test
    fun filterTracksByTempoMood_respectsBoundariesAndExcludesUnknown() {
        val tracks = listOf(
            AudioTrack(displayName = "a.mp3", title = "Chill 99", detectedBpm = 99),
            AudioTrack(displayName = "b.mp3", title = "Groove 100", detectedBpm = 100),
            AudioTrack(displayName = "c.mp3", title = "Groove 125", detectedBpm = 125),
            AudioTrack(displayName = "d.mp3", title = "High 126", detectedBpm = 126),
            AudioTrack(displayName = "e.mp3", title = "High 150", detectedBpm = 150),
            AudioTrack(displayName = "f.mp3", title = "Overdrive 151", detectedBpm = 151),
            AudioTrack(displayName = "g.mp3", title = "Unknown", detectedBpm = null)
        )

        assertEquals(listOf("Chill 99"), LibraryHelper.filterTracksByTempoMood(tracks, TempoMood.CHILL).map { it.title })
        assertEquals(listOf("Groove 100", "Groove 125"), LibraryHelper.filterTracksByTempoMood(tracks, TempoMood.GROOVE).map { it.title })
        assertEquals(listOf("High 126", "High 150"), LibraryHelper.filterTracksByTempoMood(tracks, TempoMood.HIGH_ENERGY).map { it.title })
        assertEquals(listOf("Overdrive 151"), LibraryHelper.filterTracksByTempoMood(tracks, TempoMood.OVERDRIVE).map { it.title })
    }

    @Test
    fun sortTracks_supportsTitleDateAddedBpmAndDurationInBothDirections() {
        val tracks = listOf(
            AudioTrack(displayName = "b.mp3", title = "Bravo", lastModifiedMs = 200L, durationMs = 180_000L, detectedBpm = 120),
            AudioTrack(displayName = "a.mp3", title = "Alpha", lastModifiedMs = 300L, durationMs = 240_000L, detectedBpm = null),
            AudioTrack(displayName = "c.mp3", title = "Charlie", lastModifiedMs = 100L, durationMs = 120_000L, detectedBpm = 95)
        )

        assertEquals(
            listOf("Alpha", "Bravo", "Charlie"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.TITLE, SortDirection.ASCENDING).map { it.title }
        )
        assertEquals(
            listOf("Charlie", "Bravo", "Alpha"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.TITLE, SortDirection.DESCENDING).map { it.title }
        )

        assertEquals(
            listOf("Charlie", "Bravo", "Alpha"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.DATE_ADDED, SortDirection.ASCENDING).map { it.title }
        )
        assertEquals(
            listOf("Alpha", "Bravo", "Charlie"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.DATE_ADDED, SortDirection.DESCENDING).map { it.title }
        )

        assertEquals(
            listOf("Charlie", "Bravo", "Alpha"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.DURATION, SortDirection.ASCENDING).map { it.title }
        )
        assertEquals(
            listOf("Alpha", "Bravo", "Charlie"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.DURATION, SortDirection.DESCENDING).map { it.title }
        )

        // Unanalyzed BPM tracks always remain at the bottom in both directions
        assertEquals(
            listOf("Charlie", "Bravo", "Alpha"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.BPM, SortDirection.ASCENDING).map { it.title }
        )
        assertEquals(
            listOf("Bravo", "Charlie", "Alpha"),
            LibraryHelper.sortTracks(tracks, TrackSortOption.BPM, SortDirection.DESCENDING).map { it.title }
        )
    }
}
