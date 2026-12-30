package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ListeningStatsHelperTest {

    @Test
    fun isMeaningfulPlay_respects30SecondRuleForNormalTracks() {
        assertFalse(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 0L, trackDurationMs = 180_000L))
        assertFalse(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 29_999L, trackDurationMs = 180_000L))
        assertTrue(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 30_000L, trackDurationMs = 180_000L))
        assertTrue(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 120_000L, trackDurationMs = 180_000L))
    }

    @Test
    fun isMeaningfulPlay_respectsHalfDurationRuleForShortTracks() {
        // 40-second track: needs >= 20 seconds
        assertFalse(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 19_999L, trackDurationMs = 40_000L))
        assertTrue(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 20_000L, trackDurationMs = 40_000L))
        // Unknown duration falls back to 30-second rule
        assertFalse(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 20_000L, trackDurationMs = 0L))
        assertTrue(ListeningStatsHelper.isMeaningfulPlay(listenedMs = 30_000L, trackDurationMs = 0L))
    }

    @Test
    fun computeOverview_ranksTopTracksArtistsAndMonthlyFilter() {
        val utc = TimeZone.getTimeZone("UTC")
        val nowCal = Calendar.getInstance(utc).apply {
            set(2026, Calendar.DECEMBER, 20, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val prevMonthCal = Calendar.getInstance(utc).apply {
            set(2026, Calendar.NOVEMBER, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val events = listOf(
            ListeningEventEntity(
                id = 1,
                trackUriString = "content://track/1",
                title = "Alpha",
                artist = "Artist A",
                album = "Album 1",
                listenedMs = 180_000L,
                playedAtMs = prevMonthCal.timeInMillis,
                countedAsPlay = true
            ),
            ListeningEventEntity(
                id = 2,
                trackUriString = "content://track/1",
                title = "Alpha",
                artist = "Artist A",
                album = "Album 1",
                listenedMs = 180_000L,
                playedAtMs = prevMonthCal.timeInMillis + 1000L,
                countedAsPlay = true
            ),
            ListeningEventEntity(
                id = 3,
                trackUriString = "content://track/2",
                title = "Beta",
                artist = "Artist B",
                album = "Album 2",
                listenedMs = 200_000L,
                playedAtMs = nowCal.timeInMillis - 60_000L,
                countedAsPlay = true
            ),
            ListeningEventEntity(
                id = 4,
                trackUriString = "content://track/3",
                title = "Skip Me",
                artist = "Artist C",
                album = "Album 3",
                listenedMs = 10_000L,
                playedAtMs = nowCal.timeInMillis - 30_000L,
                countedAsPlay = false
            )
        )

        val overview = ListeningStatsHelper.computeOverview(
            events = events,
            playlists = emptyList(),
            nowMs = nowCal.timeInMillis,
            timeZone = utc
        )

        // All-time: 3 meaningful plays, 570_000 ms total, top track Alpha (2 plays)
        assertEquals(3, overview.allTimeWrapped.totalPlays)
        assertEquals(570_000L, overview.allTimeWrapped.totalListenedMs)
        assertEquals("Alpha", overview.allTimeWrapped.topTrack?.title)
        assertEquals(2, overview.allTimeWrapped.topTrack?.playCount)
        assertEquals("Artist A", overview.allTimeWrapped.topArtist?.artist)

        // This month: 1 meaningful play (Beta), 210_000 ms total (Beta + 10s of Skip Me)
        assertEquals(1, overview.monthlyWrapped.totalPlays)
        assertEquals(210_000L, overview.monthlyWrapped.totalListenedMs)
        assertEquals("Beta", overview.monthlyWrapped.topTrack?.title)
        assertEquals("Artist B", overview.monthlyWrapped.topArtist?.artist)
        assertNull(overview.monthlyWrapped.topPlaylistStaple)
    }

    @Test
    fun computeMostPlaylisted_countsDistinctPlaylistsPerTrack() {
        val p1 = PlaylistWithEntries(
            playlist = PlaylistEntity(id = 1L, name = "Chill"),
            entries = listOf(
                PlaylistEntryEntity(id = 1, playlistId = 1L, trackUriString = "uri://a", displayName = "a.mp3", title = "Song A", artist = "Art 1", album = "Alb 1"),
                // Duplicate in same playlist should still count as 1 playlist
                PlaylistEntryEntity(id = 2, playlistId = 1L, trackUriString = "uri://a", displayName = "a.mp3", title = "Song A", artist = "Art 1", album = "Alb 1"),
                PlaylistEntryEntity(id = 3, playlistId = 1L, trackUriString = "uri://b", displayName = "b.mp3", title = "Song B", artist = "Art 2", album = "Alb 2")
            )
        )
        val p2 = PlaylistWithEntries(
            playlist = PlaylistEntity(id = 2L, name = "Drive"),
            entries = listOf(
                PlaylistEntryEntity(id = 4, playlistId = 2L, trackUriString = "uri://a", displayName = "a.mp3", title = "Song A", artist = "Art 1", album = "Alb 1")
            )
        )

        val result = ListeningStatsHelper.computeMostPlaylisted(listOf(p1, p2))
        assertEquals(2, result.size)
        assertEquals("Song A", result[0].title)
        assertEquals(2, result[0].playlistCount)
        assertEquals("Song B", result[1].title)
        assertEquals(1, result[1].playlistCount)
    }

    @Test
    fun formatListeningDuration_formatsZeroMinutesAndHoursCleanly() {
        assertEquals("0m", ListeningStatsHelper.formatListeningDuration(0L))
        assertEquals("< 1m", ListeningStatsHelper.formatListeningDuration(45_000L))
        assertEquals("12m", ListeningStatsHelper.formatListeningDuration(12 * 60_000L))
        assertEquals("2h", ListeningStatsHelper.formatListeningDuration(120 * 60_000L))
        assertEquals("2h 15m", ListeningStatsHelper.formatListeningDuration(135 * 60_000L))
    }
}
