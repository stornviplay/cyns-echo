package com.example.cynsnano

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class MainTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library")
}

enum class LibraryFilter(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists")
}

@Composable
fun EmptyFolderPrompt(
    hasFolder: Boolean,
    isScanning: Boolean,
    onPickFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when {
                !hasFolder -> "No Music Folder Selected"
                isScanning -> "Scanning your Music folder..."
                else -> "No supported audio files found in this folder."
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (!hasFolder) {
                "Pick your Music folder to load your songs, albums, and artists."
            } else if (isScanning) {
                "Reading song titles, artists, albums, and cover art."
            } else {
                "Supported formats: .mp3, .m4a, .flac, .wav, .ogg"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!hasFolder) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onPickFolder) {
                Text(text = "Pick Music Folder")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionBottomSheet(
    track: AudioTrack,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onGoToAlbum: (() -> Unit)? = null,
    onGoToArtist: (() -> Unit)? = null,
    onEditBpm: (() -> Unit)? = null
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArtImage(
                    coverArtBytes = track.coverArtBytes,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} • ${track.album}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPlayNext)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Play Next",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAddToQueue)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add to Queue",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (onAddToPlaylist != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAddToPlaylist)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add to Playlist",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            if (onRemoveFromPlaylist != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRemoveFromPlaylist)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Remove from Playlist",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (onGoToAlbum != null || onGoToArtist != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            if (onGoToAlbum != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onGoToAlbum)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Go to Album",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            if (onGoToArtist != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onGoToArtist)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Go to Artist",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            if (onEditBpm != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEditBpm)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit BPM (${BpmAnalyzerHelper.formatBpm(track.effectiveBpm)})",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Composable
fun EditBpmDialog(
    track: AudioTrack,
    onDismiss: () -> Unit,
    onSaveManualBpm: (Int) -> Unit,
    onClearManualBpm: () -> Unit
) {
    var inputText by remember(track.uri, track.manualBpm, track.detectedBpm) {
        mutableStateOf(
            track.manualBpm?.toString()
                ?: track.detectedBpm?.toString()
                ?: ""
        )
    }
    val parsed = BpmAnalyzerHelper.parseManualBpm(inputText)
    val showRangeError = inputText.isNotBlank() && parsed == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Edit BPM") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Auto-detected: ${BpmAnalyzerHelper.formatBpm(track.detectedBpm)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { next ->
                        inputText = next.filter { it.isDigit() }.take(3)
                    },
                    label = { Text(text = "Manual BPM (${BpmAnalyzerHelper.MANUAL_MIN_BPM}–${BpmAnalyzerHelper.MANUAL_MAX_BPM})") },
                    singleLine = true,
                    isError = showRangeError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showRangeError) {
                    Text(
                        text = "Enter a number between ${BpmAnalyzerHelper.MANUAL_MIN_BPM} and ${BpmAnalyzerHelper.MANUAL_MAX_BPM}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = "Saved privately in Cyn's Echo — your audio file is never modified.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (track.manualBpm != null) {
                    TextButton(
                        onClick = onClearManualBpm,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(text = "Reset to Auto")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsed != null) onSaveManualBpm(parsed) },
                enabled = parsed != null
            ) {
                Text(text = "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArtImage(
            coverArtBytes = track.coverArtBytes,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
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
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.artist} • ${track.album}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = BpmAnalyzerHelper.formatBpm(track.effectiveBpm),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isCurrent) {
                Text(
                    text = if (isPlaying) "Playing" else "Paused",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    allTracks: List<AudioTrack>,
    randomMix: List<AudioTrack>,
    playlists: List<PlaylistWithEntries>,
    recentAlbums: List<AlbumGroup>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onRefreshRandomMix: () -> Unit,
    onTempoMoodClick: (TempoMood) -> Unit,
    onTrackClick: (AudioTrack, List<AudioTrack>) -> Unit,
    onTrackLongClick: (AudioTrack) -> Unit,
    onCreatePlaylist: () -> Unit,
    onPlaylistClick: (PlaylistEntity) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    navMenu: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val mixPages = remember(randomMix) { randomMix.chunked(5) }
    val pagerState = rememberPagerState(pageCount = { mixPages.size })

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 1. Random Mix (Top — swipeable pages of 5 songs)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Random Mix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (mixPages.size > 1) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${mixPages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefreshRandomMix) {
                        Icon(
                            imageVector = DiceIcon,
                            contentDescription = "Shuffle Random Mix",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    navMenu()
                }
            }
        }
        if (mixPages.isNotEmpty()) {
            item {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) { pageIndex ->
                    val pageTracks = mixPages[pageIndex]
                    Column(modifier = Modifier.fillMaxWidth()) {
                        pageTracks.forEachIndexed { idx, track ->
                            val trackId = track.uri?.toString() ?: track.displayName
                            TrackRow(
                                track = track,
                                isCurrent = trackId == currentTrackId,
                                isPlaying = isPlaying,
                                onClick = { onTrackClick(track, randomMix) },
                                onLongClick = { onTrackLongClick(track) }
                            )
                            if (idx < pageTracks.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }

        // 1b. One-Tap Tempo Moods
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Tempo Moods",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(TempoMood.entries, key = { "mood_${it.name}" }) { mood ->
                    val count = remember(allTracks, mood) {
                        LibraryHelper.filterTracksByTempoMood(allTracks, mood).size
                    }
                    Card(
                        modifier = Modifier
                            .width(136.dp)
                            .clickable { onTempoMoodClick(mood) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = mood.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mood.rangeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$count ${if (count == 1) "song" else "songs"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 2. Your Playlists (Middle)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Your Playlists",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onCreatePlaylist) {
                    Text(text = "+ New")
                }
            }
            if (playlists.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "No playlists yet",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Create a playlist to save your favorite songs, or tap \"+ Playlist\" on any track.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(onClick = onCreatePlaylist) {
                            Text(text = "Create Playlist")
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { "playlist_${it.playlist.id}" }) { item ->
                        Card(
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onPlaylistClick(item.playlist) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = item.playlist.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${item.entries.size} ${if (item.entries.size == 1) "song" else "songs"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Recent Albums (Bottom)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Recent Albums",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recentAlbums, key = { "recent_${it.albumName}" }) { album ->
                    Card(
                        modifier = Modifier
                            .width(148.dp)
                            .clickable { onAlbumClick(album) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            CoverArtImage(
                                coverArtBytes = album.coverArtBytes,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(128.dp),
                                cornerRadius = 8.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = album.albumName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = album.artistName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${album.tracks.size} ${if (album.tracks.size == 1) "song" else "songs"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<AudioTrack>,
    selectedFilter: LibraryFilter,
    onFilterChange: (LibraryFilter) -> Unit,
    tracks: List<AudioTrack>,
    sortOption: TrackSortOption,
    onSortOptionChange: (TrackSortOption) -> Unit,
    sortDirection: SortDirection,
    onToggleSortDirection: () -> Unit,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playlists: List<PlaylistWithEntries> = emptyList(),
    onCreatePlaylist: () -> Unit = {},
    onPlaylistClick: (PlaylistEntity) -> Unit = {},
    currentTrackId: String?,
    isPlaying: Boolean,
    onTrackClick: (AudioTrack, List<AudioTrack>) -> Unit,
    onTrackLongClick: (AudioTrack) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    navMenu: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }
    val albumRows = remember(albums) { albums.chunked(3) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
        item(key = "library_search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(text = "Search songs, artists, albums...") },
                    singleLine = true,
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            TextButton(onClick = { onSearchQueryChange("") }) {
                                Text(text = "Clear")
                            }
                        }
                    } else {
                        null
                    }
                )
                navMenu()
            }
        }

        item(key = "library_filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = searchQuery.isBlank() && selectedFilter == filter,
                        onClick = {
                            if (searchQuery.isNotBlank()) {
                                onSearchQueryChange("")
                            }
                            onFilterChange(filter)
                        },
                        label = { Text(text = filter.label) }
                    )
                }
            }
        }

        if (searchQuery.isBlank() && selectedFilter == LibraryFilter.SONGS) {
            item(key = "library_sort_controls") {
                var sortMenuExpanded by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box {
                        FilterChip(
                            selected = true,
                            onClick = { sortMenuExpanded = true },
                            label = { Text(text = "Sort: ${sortOption.label} ▾") }
                        )
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            TrackSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal,
                                            color = if (option == sortOption) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSortOptionChange(option)
                                    }
                                )
                            }
                        }
                    }

                    FilterChip(
                        selected = false,
                        onClick = onToggleSortDirection,
                        label = { Text(text = "${sortDirection.arrow} ${sortDirection.label}") }
                    )
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            if (searchResults.isEmpty()) {
                item(key = "library_search_empty") {
                    Text(
                        text = "No matching songs found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    )
                }
            } else {
                items(searchResults, key = { "search_${it.uri?.toString() ?: it.displayName}" }) { track ->
                    val trackId = track.uri?.toString() ?: track.displayName
                    TrackRow(
                        track = track,
                        isCurrent = trackId == currentTrackId,
                        isPlaying = isPlaying,
                        onClick = { onTrackClick(track, searchResults) },
                        onLongClick = { onTrackLongClick(track) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        } else {
            when (selectedFilter) {
                LibraryFilter.SONGS -> {
                    items(tracks, key = { "song_${it.uri?.toString() ?: it.displayName}" }) { track ->
                        val trackId = track.uri?.toString() ?: track.displayName
                        TrackRow(
                            track = track,
                            isCurrent = trackId == currentTrackId,
                            isPlaying = isPlaying,
                            onClick = { onTrackClick(track, tracks) },
                            onLongClick = { onTrackLongClick(track) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                LibraryFilter.ALBUMS -> {
                    items(
                        items = albumRows,
                        key = { row -> "album_row_${row.first().albumName}" }
                    ) { rowAlbums ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowAlbums.forEach { album ->
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onAlbumClick(album) },
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(modifier = Modifier.padding(6.dp)) {
                                        CoverArtImage(
                                            coverArtBytes = album.coverArtBytes,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f),
                                            cornerRadius = 8.dp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = album.albumName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = album.artistName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowAlbums.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                LibraryFilter.ARTISTS -> {
                    items(artists, key = { "artist_${it.artistName}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onArtistClick(artist) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArtImage(
                                coverArtBytes = artist.coverArtBytes,
                                modifier = Modifier.size(52.dp),
                                cornerRadius = 26.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.artistName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${artist.albumCount} ${if (artist.albumCount == 1) "album" else "albums"} • ${artist.tracks.size} ${if (artist.tracks.size == 1) "song" else "songs"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                LibraryFilter.PLAYLISTS -> {
                    item(key = "library_playlists_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Your Playlists",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onCreatePlaylist) {
                                Text(text = "+ New")
                            }
                        }
                    }

                    if (playlists.isEmpty()) {
                        item(key = "library_playlists_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No playlists yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap + New above to create your first playlist.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(playlists, key = { "lib_playlist_${it.playlist.id}" }) { item ->
                            val count = item.entries.size
                            val countLabel = if (count == 1) "1 song" else "$count songs"
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 5.dp)
                                    .clickable { onPlaylistClick(item.playlist) },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val isFav = PlaylistHelper.isFavoritesPlaylist(item.playlist.name)
                                        Text(
                                            text = if (isFav) "♥  ${item.playlist.name}" else item.playlist.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = countLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    text = "↑",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TrackCollectionDetailScreen(
    title: String,
    subtitle: String,
    tracks: List<AudioTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onTrackClick: (AudioTrack, List<AudioTrack>) -> Unit,
    onTrackLongClick: (AudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = title,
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
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(tracks, key = { "detail_${it.uri?.toString() ?: it.displayName}" }) { track ->
                val trackId = track.uri?.toString() ?: track.displayName
                TrackRow(
                    track = track,
                    isCurrent = trackId == currentTrackId,
                    isPlaying = isPlaying,
                    onClick = { onTrackClick(track, tracks) },
                    onLongClick = { onTrackLongClick(track) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<AudioTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onTrackClick: (AudioTrack, List<AudioTrack>) -> Unit,
    onTrackLongClick: (AudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text(text = "Search songs, artists, or albums...") },
            singleLine = true,
            trailingIcon = {
                if (query.isNotEmpty()) {
                    TextButton(onClick = { onQueryChange("") }) {
                        Text(text = "Clear")
                    }
                }
            }
        )

        if (results.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No matching songs found",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Try a different song title, artist, or album name.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(results, key = { "search_${it.uri?.toString() ?: it.displayName}" }) { track ->
                    val trackId = track.uri?.toString() ?: track.displayName
                    TrackRow(
                        track = track,
                        isCurrent = trackId == currentTrackId,
                        isPlaying = isPlaying,
                        onClick = { onTrackClick(track, results) },
                        onLongClick = { onTrackLongClick(track) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

private val DiceIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Dice",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Rounded square die outline
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5f, 3f)
            lineTo(19f, 3f)
            quadTo(21f, 3f, 21f, 5f)
            lineTo(21f, 19f)
            quadTo(21f, 21f, 19f, 21f)
            lineTo(5f, 21f)
            quadTo(3f, 21f, 3f, 19f)
            lineTo(3f, 5f)
            quadTo(3f, 3f, 5f, 3f)
            close()
        }
        // Five pips (corners + center)
        val pips = listOf(
            8f to 8f,
            16f to 8f,
            12f to 12f,
            8f to 16f,
            16f to 16f
        )
        for ((cx, cy) in pips) {
            path(fill = SolidColor(Color.Black)) {
                moveTo(cx + 1.4f, cy)
                arcTo(1.4f, 1.4f, 0f, true, true, cx - 1.4f, cy)
                arcTo(1.4f, 1.4f, 0f, true, true, cx + 1.4f, cy)
                close()
            }
        }
    }.build()
}
