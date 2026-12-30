package com.example.cynsnano

import java.util.Calendar
import java.util.TimeZone

data class TrackStatSummary(
    val trackUriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val playCount: Int,
    val totalListenedMs: Long
)

data class ArtistStatSummary(
    val artist: String,
    val playCount: Int,
    val totalListenedMs: Long
)

data class PlaylistedTrackSummary(
    val trackUriString: String,
    val title: String,
    val artist: String,
    val playlistCount: Int
)

data class WrappedSummary(
    val periodLabel: String,
    val totalListenedMs: Long,
    val totalPlays: Int,
    val uniqueTrackCount: Int,
    val topTrack: TrackStatSummary?,
    val topArtist: ArtistStatSummary?,
    val topPlaylistStaple: PlaylistedTrackSummary?,
    val topTracks: List<TrackStatSummary>,
    val topArtists: List<ArtistStatSummary>
)

data class ListeningStatsOverview(
    val allTimeWrapped: WrappedSummary,
    val monthlyWrapped: WrappedSummary,
    val mostPlaylistedTracks: List<PlaylistedTrackSummary>
)

object ListeningStatsHelper {
    const val MEANINGFUL_PLAY_MIN_MS: Long = 30_000L
    const val SHORT_TRACK_THRESHOLD_MS: Long = 60_000L
    const val MIN_LOGGABLE_LISTEN_MS: Long = 1_000L

    /**
     * A track counts as a meaningful play once listened to for at least 30 seconds,
     * or at least 50% of its duration if the track is shorter than 60 seconds.
     */
    fun isMeaningfulPlay(listenedMs: Long, trackDurationMs: Long): Boolean {
        if (listenedMs <= 0L) return false
        if (trackDurationMs in 1L until SHORT_TRACK_THRESHOLD_MS) {
            return listenedMs * 2L >= trackDurationMs
        }
        return listenedMs >= MEANINGFUL_PLAY_MIN_MS
    }

    fun startOfCurrentMonthMs(
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun computeMostPlaylisted(
        playlists: List<PlaylistWithEntries>,
        limit: Int = 10
    ): List<PlaylistedTrackSummary> {
        if (playlists.isEmpty() || limit <= 0) return emptyList()

        data class Accumulator(
            val trackUriString: String,
            var title: String,
            var artist: String,
            val playlistIds: MutableSet<Long> = mutableSetOf()
        )

        val byUri = LinkedHashMap<String, Accumulator>()
        for (playlistWithEntries in playlists) {
            val playlistId = playlistWithEntries.playlist.id
            for (entry in playlistWithEntries.entries) {
                val acc = byUri.getOrPut(entry.trackUriString) {
                    Accumulator(
                        trackUriString = entry.trackUriString,
                        title = entry.title.ifBlank { entry.displayName },
                        artist = entry.artist.ifBlank { TrackMetadataHelper.UNKNOWN_ARTIST }
                    )
                }
                acc.playlistIds.add(playlistId)
            }
        }

        return byUri.values
            .map { acc ->
                PlaylistedTrackSummary(
                    trackUriString = acc.trackUriString,
                    title = acc.title,
                    artist = acc.artist,
                    playlistCount = acc.playlistIds.size
                )
            }
            .sortedWith(
                compareByDescending<PlaylistedTrackSummary> { it.playlistCount }
                    .thenBy { it.title.lowercase() }
            )
            .take(limit)
    }

    fun computeWrapped(
        events: List<ListeningEventEntity>,
        mostPlaylisted: List<PlaylistedTrackSummary>,
        periodLabel: String,
        minPlayedAtMs: Long? = null,
        topLimit: Int = 10
    ): WrappedSummary {
        val filtered = if (minPlayedAtMs != null) {
            events.filter { it.playedAtMs >= minPlayedAtMs && it.listenedMs > 0L }
        } else {
            events.filter { it.listenedMs > 0L }
        }

        val totalListenedMs = filtered.sumOf { it.listenedMs }
        val totalPlays = filtered.count { it.countedAsPlay }

        data class TrackAcc(
            val trackUriString: String,
            var title: String,
            var artist: String,
            var album: String,
            var playCount: Int = 0,
            var totalListenedMs: Long = 0L
        )

        data class ArtistAcc(
            val artist: String,
            var playCount: Int = 0,
            var totalListenedMs: Long = 0L
        )

        val trackMap = LinkedHashMap<String, TrackAcc>()
        val artistMap = LinkedHashMap<String, ArtistAcc>()

        for (event in filtered) {
            val normalizedArtist = event.artist.ifBlank { TrackMetadataHelper.UNKNOWN_ARTIST }
            val trackAcc = trackMap.getOrPut(event.trackUriString) {
                TrackAcc(
                    trackUriString = event.trackUriString,
                    title = event.title.ifBlank { event.trackUriString },
                    artist = normalizedArtist,
                    album = event.album.ifBlank { TrackMetadataHelper.UNKNOWN_ALBUM }
                )
            }
            if (event.countedAsPlay) {
                trackAcc.playCount += 1
            }
            trackAcc.totalListenedMs += event.listenedMs

            val artistKey = normalizedArtist.lowercase()
            val artistAcc = artistMap.getOrPut(artistKey) {
                ArtistAcc(artist = normalizedArtist)
            }
            if (event.countedAsPlay) {
                artistAcc.playCount += 1
            }
            artistAcc.totalListenedMs += event.listenedMs
        }

        val topTracks = trackMap.values
            .filter { it.playCount > 0 || it.totalListenedMs > 0L }
            .map { acc ->
                TrackStatSummary(
                    trackUriString = acc.trackUriString,
                    title = acc.title,
                    artist = acc.artist,
                    album = acc.album,
                    playCount = acc.playCount,
                    totalListenedMs = acc.totalListenedMs
                )
            }
            .sortedWith(
                compareByDescending<TrackStatSummary> { it.playCount }
                    .thenByDescending { it.totalListenedMs }
                    .thenBy { it.title.lowercase() }
            )
            .take(topLimit)

        val topArtists = artistMap.values
            .filter { it.playCount > 0 || it.totalListenedMs > 0L }
            .map { acc ->
                ArtistStatSummary(
                    artist = acc.artist,
                    playCount = acc.playCount,
                    totalListenedMs = acc.totalListenedMs
                )
            }
            .sortedWith(
                compareByDescending<ArtistStatSummary> { it.playCount }
                    .thenByDescending { it.totalListenedMs }
                    .thenBy { it.artist.lowercase() }
            )
            .take(topLimit)

        return WrappedSummary(
            periodLabel = periodLabel,
            totalListenedMs = totalListenedMs,
            totalPlays = totalPlays,
            uniqueTrackCount = trackMap.size,
            topTrack = topTracks.firstOrNull(),
            topArtist = topArtists.firstOrNull(),
            topPlaylistStaple = mostPlaylisted.firstOrNull(),
            topTracks = topTracks,
            topArtists = topArtists
        )
    }

    fun computeOverview(
        events: List<ListeningEventEntity>,
        playlists: List<PlaylistWithEntries>,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        topLimit: Int = 10
    ): ListeningStatsOverview {
        val mostPlaylisted = computeMostPlaylisted(playlists, limit = topLimit)
        val monthStartMs = startOfCurrentMonthMs(nowMs, timeZone)
        val allTime = computeWrapped(
            events = events,
            mostPlaylisted = mostPlaylisted,
            periodLabel = "All Time",
            minPlayedAtMs = null,
            topLimit = topLimit
        )
        val monthly = computeWrapped(
            events = events,
            mostPlaylisted = mostPlaylisted,
            periodLabel = "This Month",
            minPlayedAtMs = monthStartMs,
            topLimit = topLimit
        )
        return ListeningStatsOverview(
            allTimeWrapped = allTime,
            monthlyWrapped = monthly,
            mostPlaylistedTracks = mostPlaylisted
        )
    }

    fun formatListeningDuration(totalMs: Long): String {
        if (totalMs <= 0L) return "0m"
        val totalMinutes = totalMs / 60_000L
        if (totalMinutes <= 0L) return "< 1m"
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            else -> "${minutes}m"
        }
    }
}
