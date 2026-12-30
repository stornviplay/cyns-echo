package com.example.cynsnano

data class LinkedChainInfo(
    val chainId: Int?,
    val positionInChain: Int,
    val chainLength: Int,
    val isLinkedToPrev: Boolean,
    val isLinkedToNext: Boolean,
    val canLinkToNext: Boolean
)

data class ResolvedPlaylistItem(
    val entry: PlaylistEntryEntity,
    val track: AudioTrack?,
    val isMissing: Boolean
) {
    val displayTitle: String
        get() = track?.title ?: entry.title

    val displayArtist: String
        get() = track?.artist ?: entry.artist

    val displayAlbum: String
        get() = track?.album ?: entry.album
}

object PlaylistHelper {
    const val MAX_LINKED_CHAIN_LENGTH = 3

    fun sanitizePlaylistName(raw: String): String? {
        val trimmed = raw.trim()
        return trimmed.ifEmpty { null }
    }

    fun sortEntries(entries: List<PlaylistEntryEntity>): List<PlaylistEntryEntity> {
        return entries.sortedWith(
            compareBy<PlaylistEntryEntity> { it.position }
                .thenBy { it.addedAtMs }
                .thenBy { it.id }
        )
    }

    fun normalizeEntries(entries: List<PlaylistEntryEntity>): List<PlaylistEntryEntity> {
        if (entries.isEmpty()) return emptyList()
        val result = entries.mapIndexed { index, entry ->
            entry.copy(
                position = index,
                linkToNext = if (index == entries.lastIndex) false else entry.linkToNext
            )
        }.toMutableList()

        // Enforce maximum chain length of MAX_LINKED_CHAIN_LENGTH (3).
        var currentChainLength = 1
        for (i in result.indices) {
            if (result[i].linkToNext) {
                if (currentChainLength >= MAX_LINKED_CHAIN_LENGTH || i == result.lastIndex) {
                    result[i] = result[i].copy(linkToNext = false)
                    currentChainLength = 1
                } else {
                    currentChainLength++
                }
            } else {
                currentChainLength = 1
            }
        }
        return result
    }

    fun computeChainInfo(entries: List<PlaylistEntryEntity>): List<LinkedChainInfo> {
        if (entries.isEmpty()) return emptyList()
        val normalized = normalizeEntries(entries)
        val n = normalized.size

        // Group contiguous linked runs into chains.
        val chainIdByIndex = IntArray(n) { -1 }
        val posInChainByIndex = IntArray(n) { 0 }
        val chainLenByIndex = IntArray(n) { 1 }

        var nextChainId = 1
        var i = 0
        while (i < n) {
            var end = i
            while (end < n - 1 && normalized[end].linkToNext) {
                end++
            }
            val len = end - i + 1
            if (len > 1) {
                val cid = nextChainId++
                for (k in i..end) {
                    chainIdByIndex[k] = cid
                    posInChainByIndex[k] = k - i
                    chainLenByIndex[k] = len
                }
            } else {
                chainIdByIndex[i] = -1
                posInChainByIndex[i] = 0
                chainLenByIndex[i] = 1
            }
            i = end + 1
        }

        return List(n) { idx ->
            val isLinkedToPrev = idx > 0 && normalized[idx - 1].linkToNext
            val isLinkedToNext = normalized[idx].linkToNext
            val canLink = idx < n - 1 &&
                !isLinkedToNext &&
                (chainLenByIndex[idx] + chainLenByIndex[idx + 1] <= MAX_LINKED_CHAIN_LENGTH)
            LinkedChainInfo(
                chainId = if (chainIdByIndex[idx] > 0) chainIdByIndex[idx] else null,
                positionInChain = posInChainByIndex[idx],
                chainLength = chainLenByIndex[idx],
                isLinkedToPrev = isLinkedToPrev,
                isLinkedToNext = isLinkedToNext,
                canLinkToNext = canLink
            )
        }
    }

    fun canLinkToNext(entries: List<PlaylistEntryEntity>, index: Int): Boolean {
        val sorted = sortEntries(entries)
        if (index !in 0 until sorted.lastIndex) return false
        return computeChainInfo(sorted)[index].canLinkToNext
    }

    fun linkTrackToNext(entries: List<PlaylistEntryEntity>, index: Int): List<PlaylistEntryEntity> {
        val sorted = normalizeEntries(sortEntries(entries)).toMutableList()
        if (index !in 0 until sorted.lastIndex) return sorted
        val info = computeChainInfo(sorted)[index]
        if (!info.canLinkToNext) return sorted
        sorted[index] = sorted[index].copy(linkToNext = true)
        return normalizeEntries(sorted)
    }

    fun unlinkTrackFromNext(entries: List<PlaylistEntryEntity>, index: Int): List<PlaylistEntryEntity> {
        val sorted = normalizeEntries(sortEntries(entries)).toMutableList()
        if (index !in sorted.indices) return sorted
        sorted[index] = sorted[index].copy(linkToNext = false)
        return normalizeEntries(sorted)
    }

    fun reorderEntries(
        entries: List<PlaylistEntryEntity>,
        fromIndex: Int,
        toIndex: Int
    ): List<PlaylistEntryEntity> {
        val sorted = normalizeEntries(sortEntries(entries)).toMutableList()
        if (fromIndex !in sorted.indices || toIndex !in sorted.indices || fromIndex == toIndex) {
            return sorted
        }
        // Break any link pointing into the moved track.
        if (fromIndex > 0 && sorted[fromIndex - 1].linkToNext) {
            sorted[fromIndex - 1] = sorted[fromIndex - 1].copy(linkToNext = false)
        }
        // Break any outgoing link on the moved track itself.
        val moved = sorted.removeAt(fromIndex).copy(linkToNext = false)
        sorted.add(toIndex, moved)
        // If dropped into the middle of an existing linked pair, break that link.
        if (toIndex > 0 && sorted[toIndex - 1].linkToNext) {
            sorted[toIndex - 1] = sorted[toIndex - 1].copy(linkToNext = false)
        }
        return normalizeEntries(sorted)
    }

    fun removeEntryAndNormalize(
        entries: List<PlaylistEntryEntity>,
        entryId: Long
    ): List<PlaylistEntryEntity> {
        val sorted = normalizeEntries(sortEntries(entries)).toMutableList()
        val removeIndex = sorted.indexOfFirst { it.id == entryId }
        if (removeIndex < 0) return sorted
        if (removeIndex > 0 && sorted[removeIndex - 1].linkToNext) {
            sorted[removeIndex - 1] = sorted[removeIndex - 1].copy(linkToNext = false)
        }
        sorted.removeAt(removeIndex)
        return normalizeEntries(sorted)
    }

    fun resolveEntries(
        entries: List<PlaylistEntryEntity>,
        availableTracksByUri: Map<String, AudioTrack>
    ): List<ResolvedPlaylistItem> {
        return sortEntries(entries).map { entry ->
            val matched = availableTracksByUri[entry.trackUriString]
            ResolvedPlaylistItem(
                entry = entry,
                track = matched,
                isMissing = matched == null
            )
        }
    }

    fun resolveEntries(
        entries: List<PlaylistEntryEntity>,
        availableTracks: List<AudioTrack>
    ): List<ResolvedPlaylistItem> {
        val byUri = buildMap {
            for (track in availableTracks) {
                val uriString = track.uri?.toString()
                if (!uriString.isNullOrBlank()) {
                    put(uriString, track)
                }
            }
        }
        return resolveEntries(entries, byUri)
    }

    fun playableTracks(items: List<ResolvedPlaylistItem>): List<AudioTrack> {
        return items.mapNotNull { item ->
            if (item.isMissing) null else item.track
        }
    }

    fun countMissing(items: List<ResolvedPlaylistItem>): Int {
        return items.count { it.isMissing }
    }

    const val FAVORITES_PLAYLIST_NAME = "Favorites"

    fun isFavoritesPlaylist(name: String): Boolean {
        return name.trim().equals(FAVORITES_PLAYLIST_NAME, ignoreCase = true)
    }

    fun sortPlaylistsWithFavoritesFirst(
        playlists: List<PlaylistWithEntries>
    ): List<PlaylistWithEntries> {
        return playlists.sortedWith(
            compareByDescending<PlaylistWithEntries> { isFavoritesPlaylist(it.playlist.name) }
                .thenBy { it.playlist.createdAtMs }
        )
    }

    fun isTrackInFavorites(
        playlists: List<PlaylistWithEntries>,
        trackId: String?
    ): Boolean {
        if (trackId.isNullOrBlank()) return false
        val favorites = playlists.firstOrNull { isFavoritesPlaylist(it.playlist.name) } ?: return false
        return favorites.entries.any { it.trackUriString == trackId }
    }
}
