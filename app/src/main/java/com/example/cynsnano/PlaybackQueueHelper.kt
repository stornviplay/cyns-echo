package com.example.cynsnano

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlin.random.Random

data class QueueEntry(
    val mediaItemIndex: Int,
    val track: AudioTrack
)

data class QueuedPlaylistTrack(
    val track: AudioTrack,
    val linkedChainId: Int? = null
)

object PlaybackQueueHelper {

    const val EXTRA_LINKED_CHAIN_ID = "com.example.cynsnano.EXTRA_LINKED_CHAIN_ID"

    fun formatNotificationTitle(displayName: String): String {
        val trimmed = displayName.trim()
        if (trimmed.isEmpty()) return "Unknown Track"
        val dotIndex = trimmed.lastIndexOf('.')
        return if (dotIndex > 0) trimmed.substring(0, dotIndex) else trimmed
    }

    fun findTrackIndexById(trackIds: List<String>, targetId: String?): Int {
        if (targetId == null) return -1
        return trackIds.indexOf(targetId)
    }

    fun buildPlayableBlocks(items: List<ResolvedPlaylistItem>): List<List<QueuedPlaylistTrack>> {
        if (items.isEmpty()) return emptyList()
        val normalizedEntries = PlaylistHelper.normalizeEntries(items.map { it.entry })
        val rawBlocks = mutableListOf<MutableList<AudioTrack>>()
        var currentBlock = mutableListOf<AudioTrack>()

        for (i in items.indices) {
            val item = items[i]
            val track = if (item.isMissing) null else item.track
            if (track == null) {
                if (currentBlock.isNotEmpty()) {
                    rawBlocks.add(currentBlock)
                    currentBlock = mutableListOf()
                }
                continue
            }

            val linkedFromPrev = i > 0 &&
                normalizedEntries[i - 1].linkToNext &&
                !items[i - 1].isMissing &&
                items[i - 1].track != null

            if (linkedFromPrev && currentBlock.isNotEmpty() && currentBlock.size < PlaylistHelper.MAX_LINKED_CHAIN_LENGTH) {
                currentBlock.add(track)
            } else {
                if (currentBlock.isNotEmpty()) {
                    rawBlocks.add(currentBlock)
                }
                currentBlock = mutableListOf(track)
            }
        }
        if (currentBlock.isNotEmpty()) {
            rawBlocks.add(currentBlock)
        }

        var nextChainId = 1
        return rawBlocks.map { block ->
            val chainId = if (block.size > 1) nextChainId++ else null
            block.map { track -> QueuedPlaylistTrack(track = track, linkedChainId = chainId) }
        }
    }

    fun flattenBlocks(blocks: List<List<QueuedPlaylistTrack>>): List<QueuedPlaylistTrack> {
        return blocks.flatten()
    }

    fun shufflePreservingChains(
        items: List<ResolvedPlaylistItem>,
        random: Random = Random.Default
    ): List<QueuedPlaylistTrack> {
        val blocks = buildPlayableBlocks(items)
        if (blocks.size <= 1) return blocks.flatten()
        return blocks.shuffled(random).flatten()
    }

    fun areAdjacentTracksLinked(
        first: QueuedPlaylistTrack?,
        second: QueuedPlaylistTrack?
    ): Boolean {
        if (first == null || second == null) return false
        val firstChain = first.linkedChainId ?: return false
        return firstChain == second.linkedChainId
    }

    private const val MAX_INLINE_ARTWORK_QUEUE_SIZE = 10

    fun buildSingleMediaItem(
        track: AudioTrack,
        linkedChainId: Int? = null,
        includeArtwork: Boolean = true
    ): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
        if (includeArtwork && track.coverArtBytes != null) {
            metadataBuilder.setArtworkData(
                track.coverArtBytes,
                MediaMetadata.PICTURE_TYPE_FRONT_COVER
            )
        }
        if (linkedChainId != null) {
            val extras = Bundle().apply {
                putInt(EXTRA_LINKED_CHAIN_ID, linkedChainId)
            }
            metadataBuilder.setExtras(extras)
        }
        return MediaItem.Builder()
            .setMediaId(track.uri?.toString() ?: track.displayName)
            .setUri(track.uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    fun buildMediaItems(
        tracks: List<AudioTrack>,
        startIndex: Int = -1
    ): List<MediaItem> {
        val includeAll = tracks.size <= MAX_INLINE_ARTWORK_QUEUE_SIZE
        return tracks.mapIndexed { index, track ->
            buildSingleMediaItem(
                track = track,
                includeArtwork = includeAll || index == startIndex
            )
        }
    }

    fun buildMediaItemsFromQueued(
        queuedTracks: List<QueuedPlaylistTrack>,
        startIndex: Int = -1
    ): List<MediaItem> {
        val includeAll = queuedTracks.size <= MAX_INLINE_ARTWORK_QUEUE_SIZE
        return queuedTracks.mapIndexed { index, item ->
            buildSingleMediaItem(
                track = item.track,
                linkedChainId = item.linkedChainId,
                includeArtwork = includeAll || index == startIndex
            )
        }
    }

    fun buildTrackFromMetadata(
        mediaId: String?,
        title: String?,
        artist: String?,
        album: String?,
        durationMs: Long = 0L,
        coverArtBytes: ByteArray? = null
    ): AudioTrack {
        val fallbackName = mediaId?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Unknown Track"
        return AudioTrack(
            displayName = fallbackName,
            uri = null,
            title = TrackMetadataHelper.resolveTitle(title, fallbackName),
            artist = TrackMetadataHelper.resolveArtist(artist),
            album = TrackMetadataHelper.resolveAlbum(album),
            durationMs = if (durationMs > 0L) durationMs else 0L,
            coverArtBytes = coverArtBytes
        )
    }

    fun extractUpNextIndices(itemCount: Int, currentIndex: Int): List<Int> {
        if (itemCount <= 0 || currentIndex < 0 || currentIndex >= itemCount - 1) {
            return emptyList()
        }
        return ((currentIndex + 1) until itemCount).toList()
    }

    fun extractPreviousIndices(itemCount: Int, currentIndex: Int): List<Int> {
        if (itemCount <= 0 || currentIndex <= 0 || currentIndex >= itemCount) {
            return emptyList()
        }
        return (0 until currentIndex).toList()
    }

    fun playNextInsertIndex(itemCount: Int, currentIndex: Int): Int {
        if (itemCount <= 0 || currentIndex < 0) return 0
        return (currentIndex + 1).coerceAtMost(itemCount)
    }

    fun buildShuffledUpNextForPlaylist(
        items: List<ResolvedPlaylistItem>,
        currentTrackId: String?,
        random: Random = Random.Default
    ): List<QueuedPlaylistTrack> {
        val blocks = buildPlayableBlocks(items)
        if (blocks.isEmpty()) return emptyList()
        if (currentTrackId == null) return blocks.shuffled(random).flatten()

        var currentBlockIndex = -1
        var indexInBlock = -1
        for (bIdx in blocks.indices) {
            val found = blocks[bIdx].indexOfFirst {
                (it.track.uri?.toString() ?: it.track.displayName) == currentTrackId
            }
            if (found >= 0) {
                currentBlockIndex = bIdx
                indexInBlock = found
                break
            }
        }
        if (currentBlockIndex < 0) return blocks.shuffled(random).flatten()

        val remainingInCurrentChain = blocks[currentBlockIndex].drop(indexInBlock + 1)
        val otherBlocks = blocks.filterIndexed { idx, _ -> idx != currentBlockIndex }
        return remainingInCurrentChain + otherBlocks.shuffled(random).flatten()
    }

    fun buildUnshuffledUpNextForPlaylist(
        items: List<ResolvedPlaylistItem>,
        currentTrackId: String?
    ): List<QueuedPlaylistTrack> {
        val flat = buildPlayableBlocks(items).flatten()
        if (flat.isEmpty() || currentTrackId == null) return flat
        val idx = flat.indexOfFirst {
            (it.track.uri?.toString() ?: it.track.displayName) == currentTrackId
        }
        return if (idx >= 0) flat.drop(idx + 1) else flat
    }

    fun buildShuffledUpNextForTracks(
        allTracks: List<AudioTrack>,
        currentTrackId: String?,
        random: Random = Random.Default
    ): List<AudioTrack> {
        if (allTracks.isEmpty()) return emptyList()
        if (currentTrackId == null) return allTracks.shuffled(random)
        var removedCurrent = false
        val remaining = allTracks.filter { track ->
            val id = track.uri?.toString() ?: track.displayName
            if (!removedCurrent && id == currentTrackId) {
                removedCurrent = true
                false
            } else {
                true
            }
        }
        return remaining.shuffled(random)
    }

    fun buildUnshuffledUpNextForTracks(
        allTracks: List<AudioTrack>,
        currentTrackId: String?
    ): List<AudioTrack> {
        if (allTracks.isEmpty() || currentTrackId == null) return allTracks
        val idx = allTracks.indexOfFirst {
            (it.uri?.toString() ?: it.displayName) == currentTrackId
        }
        return if (idx >= 0) allTracks.drop(idx + 1) else allTracks
    }
}
