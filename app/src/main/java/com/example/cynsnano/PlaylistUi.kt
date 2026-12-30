package com.example.cynsnano

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    val validName = PlaylistHelper.sanitizePlaylistName(nameInput)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "New Playlist") },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text(text = "Playlist name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { validName?.let(onCreate) },
                enabled = validName != null
            ) {
                Text(text = "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

@Composable
fun DeletePlaylistDialog(
    playlistName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Delete Playlist?") },
        text = {
            Text(
                text = "Delete \"$playlistName\"? The song files in your Music folder will not be deleted."
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(text = "Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: AudioTrack,
    playlists: List<PlaylistWithEntries>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistEntity) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Add to Playlist") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCreateNewPlaylist,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "+ New Playlist")
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet. Create one above to add this song.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                    ) {
                        items(playlists, key = { it.playlist.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectPlaylist(item.playlist) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.playlist.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${item.entries.size} ${if (item.entries.size == 1) "song" else "songs"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Close")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistEntity,
    items: List<ResolvedPlaylistItem>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: (List<AudioTrack>) -> Unit,
    onShufflePlay: (List<AudioTrack>) -> Unit,
    onTrackClick: (AudioTrack, List<AudioTrack>) -> Unit,
    onTrackLongClick: (ResolvedPlaylistItem) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onRemoveEntry: (PlaylistEntryEntity) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onLinkToNext: (Int) -> Unit,
    onUnlinkFromNext: (Int) -> Unit,
    onDeletePlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    var localItems by remember { mutableStateOf(items) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragStartIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(items) {
        if (draggingIndex == null) {
            localItems = items
        }
    }

    val playableTracks = remember(localItems) { PlaylistHelper.playableTracks(localItems) }
    val missingCount = remember(localItems) { PlaylistHelper.countMissing(localItems) }
    val chainInfos = remember(localItems) { PlaylistHelper.computeChainInfo(localItems.map { it.entry }) }
    val subtitle = buildString {
        append("${localItems.size} ${if (localItems.size == 1) "song" else "songs"}")
        if (missingCount > 0) {
            append(" • $missingCount missing")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text(text = "← Back")
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!PlaylistHelper.isFavoritesPlaylist(playlist.name)) {
                TextButton(onClick = onDeletePlaylist) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onPlayAll(playableTracks) },
                enabled = playableTracks.isNotEmpty()
            ) {
                Text(text = "Play")
            }
            OutlinedButton(
                onClick = { onShufflePlay(playableTracks) },
                enabled = playableTracks.isNotEmpty()
            ) {
                Text(text = "Shuffle")
            }
            Spacer(modifier = Modifier.weight(1f))
            if (localItems.size > 1) {
                Text(
                    text = "Drag ≡ to reorder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        if (localItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "This playlist is empty",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Long-press any song in Home, Library, or Search to add it here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(localItems, key = { _, item -> "entry_${item.entry.id}" }) { index, item ->
                    val chainInfo = chainInfos.getOrNull(index)
                    val isDragging = draggingIndex == index
                    val isLinked = chainInfo?.chainId != null
                    val nextIsMissing = localItems.getOrNull(index + 1)?.isMissing == true
                    val canLinkHere = (chainInfo?.canLinkToNext == true) && !item.isMissing && !nextIsMissing

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                if (isDragging) {
                                    translationY = dragOffsetY
                                    shadowElevation = 10f
                                }
                            }
                            .background(
                                if (isDragging) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    Color.Transparent
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLinked) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(44.dp)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Spacer(modifier = Modifier.width(10.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .pointerInput(item.entry.id) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                val startIdx = localItems.indexOfFirst { it.entry.id == item.entry.id }
                                                if (startIdx >= 0) {
                                                    dragStartIndex = startIdx
                                                    draggingIndex = startIdx
                                                    dragOffsetY = 0f
                                                }
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                val currentIdx = draggingIndex ?: return@detectVerticalDragGestures
                                                dragOffsetY += dragAmount
                                                val visibleInfo = lazyListState.layoutInfo.visibleItemsInfo
                                                    .firstOrNull { it.index == currentIdx }
                                                val itemHeight = visibleInfo?.size?.toFloat() ?: 160f
                                                val threshold = itemHeight * 0.6f
                                                if (dragOffsetY > threshold && currentIdx < localItems.lastIndex) {
                                                    val mutable = localItems.toMutableList()
                                                    val moved = mutable.removeAt(currentIdx)
                                                    mutable.add(currentIdx + 1, moved)
                                                    localItems = mutable
                                                    draggingIndex = currentIdx + 1
                                                    dragOffsetY -= itemHeight
                                                } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                                    val mutable = localItems.toMutableList()
                                                    val moved = mutable.removeAt(currentIdx)
                                                    mutable.add(currentIdx - 1, moved)
                                                    localItems = mutable
                                                    draggingIndex = currentIdx - 1
                                                    dragOffsetY += itemHeight
                                                }
                                                // Auto-scroll when dragging near the top or bottom viewport edges.
                                                if (visibleInfo != null) {
                                                    val viewportEnd = lazyListState.layoutInfo.viewportEndOffset
                                                    val viewportStart = lazyListState.layoutInfo.viewportStartOffset
                                                    val edgeZone = itemHeight * 0.75f
                                                    val visualTop = visibleInfo.offset + dragOffsetY
                                                    val visualBottom = visualTop + itemHeight
                                                    if (visualBottom > viewportEnd - edgeZone && currentIdx < localItems.lastIndex) {
                                                        coroutineScope.launch { lazyListState.scrollBy(28f) }
                                                    } else if (visualTop < viewportStart + edgeZone && currentIdx > 0) {
                                                        coroutineScope.launch { lazyListState.scrollBy(-28f) }
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val start = dragStartIndex
                                                val end = draggingIndex
                                                draggingIndex = null
                                                dragStartIndex = null
                                                dragOffsetY = 0f
                                                if (start != null && end != null && start != end) {
                                                    onReorder(start, end)
                                                }
                                            },
                                            onDragCancel = {
                                                draggingIndex = null
                                                dragStartIndex = null
                                                dragOffsetY = 0f
                                                localItems = items
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "≡",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            if (item.isMissing || item.track == null) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .alpha(0.45f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverArtImage(
                                        coverArtBytes = null,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.displayTitle,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.displayArtist} • Missing file",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (chainInfo?.isLinkedToNext == true) {
                                    TextButton(
                                        onClick = { onUnlinkFromNext(index) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Unlink",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { onRemoveEntry(item.entry) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                val track = item.track
                                val trackId = track.uri?.toString() ?: track.displayName
                                val isCurrent = trackId == currentTrackId
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .combinedClickable(
                                            onClick = { onTrackClick(track, playableTracks) },
                                            onLongClick = { onTrackLongClick(item) }
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverArtImage(
                                        coverArtBytes = track.coverArtBytes,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCurrent) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (chainInfo != null && chainInfo.chainId != null) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "🔗 ${chainInfo.positionInChain + 1}/${chainInfo.chainLength}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${track.artist} • ${track.album}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                if (isCurrent) {
                                    Text(
                                        text = if (isPlaying) "Playing" else "Paused",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                var menuExpanded by remember(item.entry.id) { mutableStateOf(false) }
                                Box {
                                    TextButton(
                                        onClick = { menuExpanded = true },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "⋮",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        if (chainInfo?.isLinkedToNext == true) {
                                            DropdownMenuItem(
                                                text = { Text(text = "Unlink from next track") },
                                                onClick = {
                                                    menuExpanded = false
                                                    onUnlinkFromNext(index)
                                                }
                                            )
                                        } else if (canLinkHere) {
                                            DropdownMenuItem(
                                                text = { Text(text = "Link to next track") },
                                                onClick = {
                                                    menuExpanded = false
                                                    onLinkToNext(index)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(text = "Add to Queue") },
                                            onClick = {
                                                menuExpanded = false
                                                onAddToQueue(track)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Remove from playlist",
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onRemoveEntry(item.entry)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (chainInfo?.isLinkedToNext == true) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 16.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "│ 🔗 Linked to next track",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}
