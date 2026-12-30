package com.example.cynsnano

import kotlin.random.Random

data class AlbumGroup(
    val albumName: String,
    val artistName: String,
    val tracks: List<AudioTrack>,
    val coverArtBytes: ByteArray?,
    val latestModifiedMs: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AlbumGroup) return false
        return albumName == other.albumName &&
            artistName == other.artistName &&
            tracks == other.tracks &&
            coverArtBytes.contentEquals(other.coverArtBytes) &&
            latestModifiedMs == other.latestModifiedMs
    }

    override fun hashCode(): Int {
        var result = albumName.hashCode()
        result = 31 * result + artistName.hashCode()
        result = 31 * result + tracks.hashCode()
        result = 31 * result + (coverArtBytes?.contentHashCode() ?: 0)
        result = 31 * result + latestModifiedMs.hashCode()
        return result
    }
}

data class ArtistGroup(
    val artistName: String,
    val tracks: List<AudioTrack>,
    val albumCount: Int,
    val coverArtBytes: ByteArray?
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ArtistGroup) return false
        return artistName == other.artistName &&
            tracks == other.tracks &&
            albumCount == other.albumCount &&
            coverArtBytes.contentEquals(other.coverArtBytes)
    }

    override fun hashCode(): Int {
        var result = artistName.hashCode()
        result = 31 * result + tracks.hashCode()
        result = 31 * result + albumCount
        result = 31 * result + (coverArtBytes?.contentHashCode() ?: 0)
        return result
    }
}

enum class TempoMood(val label: String, val rangeLabel: String) {
    CHILL("Chill", "<100 BPM"),
    GROOVE("Groove", "100–125 BPM"),
    HIGH_ENERGY("High Energy", "125–150 BPM"),
    OVERDRIVE("Overdrive", "150+ BPM")
}

enum class TrackSortOption(val label: String) {
    TITLE("Title"),
    DATE_ADDED("Date Added"),
    BPM("BPM"),
    DURATION("Length")
}

enum class SortDirection(val label: String, val arrow: String) {
    ASCENDING("Ascending", "↑"),
    DESCENDING("Descending", "↓");

    fun toggled(): SortDirection =
        if (this == ASCENDING) DESCENDING else ASCENDING
}

object LibraryHelper {

    fun buildRandomMix(
        tracks: List<AudioTrack>,
        maxItems: Int = 10,
        random: Random = Random.Default
    ): List<AudioTrack> {
        if (tracks.isEmpty() || maxItems <= 0) return emptyList()
        return tracks.shuffled(random).take(maxItems)
    }

    fun groupRecentAlbums(
        tracks: List<AudioTrack>,
        maxItems: Int = Int.MAX_VALUE
    ): List<AlbumGroup> {
        if (tracks.isEmpty() || maxItems <= 0) return emptyList()
        return buildAlbumGroups(tracks)
            .sortedWith(
                compareByDescending<AlbumGroup> { it.latestModifiedMs }
                    .thenBy { it.albumName.lowercase() }
            )
            .take(maxItems)
    }

    fun groupAlbumsAlphabetically(tracks: List<AudioTrack>): List<AlbumGroup> {
        if (tracks.isEmpty()) return emptyList()
        return buildAlbumGroups(tracks)
            .sortedBy { it.albumName.lowercase() }
    }

    fun groupArtistsAlphabetically(tracks: List<AudioTrack>): List<ArtistGroup> {
        if (tracks.isEmpty()) return emptyList()
        return tracks
            .groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                val sortedTracks = artistTracks.sortedBy { it.title.lowercase() }
                val albumCount = sortedTracks.map { it.album }.distinct().size
                val coverArt = sortedTracks.firstOrNull { it.coverArtBytes != null }?.coverArtBytes
                ArtistGroup(
                    artistName = artistName,
                    tracks = sortedTracks,
                    albumCount = albumCount,
                    coverArtBytes = coverArt
                )
            }
            .sortedBy { it.artistName.lowercase() }
    }

    fun searchTracks(tracks: List<AudioTrack>, query: String): List<AudioTrack> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return tracks
        return tracks.filter { track ->
            track.title.contains(cleaned, ignoreCase = true) ||
                track.artist.contains(cleaned, ignoreCase = true) ||
                track.album.contains(cleaned, ignoreCase = true)
        }
    }

    fun sortAlbumTracks(tracks: List<AudioTrack>): List<AudioTrack> {
        return tracks.sortedWith(
            compareBy<AudioTrack>(
                { it.trackNumber == null },
                { it.discNumber ?: 1 },
                { it.trackNumber ?: Int.MAX_VALUE },
                { it.title.lowercase() },
                { it.displayName.lowercase() }
            )
        )
    }

    fun sortTracksByBpm(tracks: List<AudioTrack>): List<AudioTrack> {
        return sortTracks(tracks, TrackSortOption.BPM, SortDirection.ASCENDING)
    }

    fun sortTracks(
        tracks: List<AudioTrack>,
        option: TrackSortOption,
        direction: SortDirection
    ): List<AudioTrack> {
        if (tracks.size <= 1) return tracks
        return when (option) {
            TrackSortOption.TITLE -> {
                val comparator = compareBy<AudioTrack>(
                    { it.title.lowercase() },
                    { it.displayName.lowercase() }
                )
                tracks.sortedWith(if (direction == SortDirection.ASCENDING) comparator else comparator.reversed())
            }

            TrackSortOption.DATE_ADDED -> {
                val comparator = if (direction == SortDirection.ASCENDING) {
                    compareBy<AudioTrack>({ it.lastModifiedMs }, { it.title.lowercase() })
                } else {
                    compareByDescending<AudioTrack> { it.lastModifiedMs }.thenBy { it.title.lowercase() }
                }
                tracks.sortedWith(comparator)
            }

            TrackSortOption.BPM -> {
                val comparator = if (direction == SortDirection.ASCENDING) {
                    compareBy<AudioTrack>(
                        { it.effectiveBpm == null },
                        { it.effectiveBpm ?: Int.MAX_VALUE },
                        { it.title.lowercase() },
                        { it.displayName.lowercase() }
                    )
                } else {
                    compareBy<AudioTrack> { it.effectiveBpm == null }
                        .thenByDescending { it.effectiveBpm ?: Int.MIN_VALUE }
                        .thenBy { it.title.lowercase() }
                        .thenBy { it.displayName.lowercase() }
                }
                tracks.sortedWith(comparator)
            }

            TrackSortOption.DURATION -> {
                val comparator = if (direction == SortDirection.ASCENDING) {
                    compareBy<AudioTrack>({ it.durationMs }, { it.title.lowercase() })
                } else {
                    compareByDescending<AudioTrack> { it.durationMs }.thenBy { it.title.lowercase() }
                }
                tracks.sortedWith(comparator)
            }
        }
    }

    fun filterTracksByTempoMood(tracks: List<AudioTrack>, mood: TempoMood): List<AudioTrack> {
        return tracks.filter { track ->
            val bpm = track.effectiveBpm ?: return@filter false
            when (mood) {
                TempoMood.CHILL -> bpm < 100
                TempoMood.GROOVE -> bpm in 100..125
                TempoMood.HIGH_ENERGY -> bpm in 126..150
                TempoMood.OVERDRIVE -> bpm > 150
            }
        }
    }

    private fun buildAlbumGroups(tracks: List<AudioTrack>): List<AlbumGroup> {
        return tracks
            .groupBy { it.album }
            .map { (albumName, albumTracks) ->
                val sortedTracks = sortAlbumTracks(albumTracks)
                val distinctArtists = sortedTracks.map { it.artist }.distinct()
                val artistLabel = if (distinctArtists.size == 1) {
                    distinctArtists.first()
                } else {
                    "Various Artists"
                }
                val coverArt = sortedTracks.firstOrNull { it.coverArtBytes != null }?.coverArtBytes
                val latestModified = sortedTracks.maxOfOrNull { it.lastModifiedMs } ?: 0L
                AlbumGroup(
                    albumName = albumName,
                    artistName = artistLabel,
                    tracks = sortedTracks,
                    coverArtBytes = coverArt,
                    latestModifiedMs = latestModified
                )
            }
    }
}
