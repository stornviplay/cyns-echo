package com.example.cynsnano

import android.graphics.BitmapFactory
import java.io.File
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

private val PlayIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Play",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(8f, 5f)
            verticalLineTo(19f)
            lineTo(19f, 12f)
            close()
        }
    }.build()
}

private val PauseIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Pause",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 19f)
            horizontalLineTo(10f)
            verticalLineTo(5f)
            horizontalLineTo(6f)
            close()
            moveTo(14f, 5f)
            verticalLineTo(19f)
            horizontalLineTo(18f)
            verticalLineTo(5f)
            close()
        }
    }.build()
}

private val SkipPreviousIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SkipPrevious",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 6f)
            horizontalLineTo(8f)
            verticalLineTo(18f)
            horizontalLineTo(6f)
            close()
            moveTo(9.5f, 12f)
            lineTo(18f, 18f)
            verticalLineTo(6f)
            close()
        }
    }.build()
}

private val SkipNextIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SkipNext",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 18f)
            lineTo(14.5f, 12f)
            lineTo(6f, 6f)
            close()
            moveTo(16f, 6f)
            verticalLineTo(18f)
            horizontalLineTo(18f)
            verticalLineTo(6f)
            close()
        }
    }.build()
}

private val ShuffleIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Shuffle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(10.59f, 9.17f)
            lineTo(5.41f, 4f)
            lineTo(4f, 5.41f)
            lineTo(9.17f, 10.58f)
            close()
            moveTo(14.5f, 4f)
            lineTo(16.54f, 6.04f)
            lineTo(4f, 18.59f)
            lineTo(5.41f, 20f)
            lineTo(17.96f, 7.46f)
            lineTo(20f, 9.5f)
            verticalLineTo(4f)
            close()
            moveTo(14.83f, 13.41f)
            lineTo(13.42f, 14.82f)
            lineTo(16.55f, 17.95f)
            lineTo(14.5f, 20f)
            horizontalLineTo(20f)
            verticalLineTo(14.5f)
            lineTo(17.96f, 16.54f)
            close()
        }
    }.build()
}

private val RepeatIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Repeat",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(7f, 7f)
            horizontalLineTo(17f)
            verticalLineTo(10f)
            lineTo(21f, 6f)
            lineTo(17f, 2f)
            verticalLineTo(5f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(7f)
            close()
            moveTo(17f, 17f)
            horizontalLineTo(7f)
            verticalLineTo(14f)
            lineTo(3f, 18f)
            lineTo(7f, 22f)
            verticalLineTo(19f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            horizontalLineTo(17f)
            close()
        }
    }.build()
}

private val RepeatOneIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "RepeatOne",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(7f, 7f)
            horizontalLineTo(17f)
            verticalLineTo(10f)
            lineTo(21f, 6f)
            lineTo(17f, 2f)
            verticalLineTo(5f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(7f)
            close()
            moveTo(17f, 17f)
            horizontalLineTo(7f)
            verticalLineTo(14f)
            lineTo(3f, 18f)
            lineTo(7f, 22f)
            verticalLineTo(19f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            horizontalLineTo(17f)
            close()
            moveTo(13f, 15f)
            verticalLineTo(9f)
            horizontalLineTo(12f)
            lineTo(10f, 10f)
            verticalLineTo(11.5f)
            horizontalLineTo(11.5f)
            verticalLineTo(15f)
            close()
        }
    }.build()
}

private val SleepTimerIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SleepTimer",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12.34f, 2.02f)
            curveTo(6.59f, 1.82f, 2f, 6.42f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(15.71f, 22f, 18.94f, 19.98f, 20.66f, 16.97f)
            curveTo(20.99f, 16.4f, 20.53f, 15.7f, 19.88f, 15.83f)
            curveTo(19.16f, 15.97f, 18.42f, 16.03f, 17.65f, 16f)
            curveTo(13.26f, 15.82f, 9.75f, 12.14f, 9.93f, 7.75f)
            curveTo(10f, 6.08f, 10.6f, 4.55f, 11.55f, 3.32f)
            curveTo(11.95f, 2.8f, 11.6f, 2.04f, 12.34f, 2.02f)
            close()
        }
    }.build()
}

private val EqualizerIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Equalizer",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(10f, 20f)
            horizontalLineTo(14f)
            verticalLineTo(4f)
            horizontalLineTo(10f)
            verticalLineTo(20f)
            close()
            moveTo(4f, 20f)
            horizontalLineTo(8f)
            verticalLineTo(12f)
            horizontalLineTo(4f)
            verticalLineTo(20f)
            close()
            moveTo(16f, 9f)
            verticalLineTo(20f)
            horizontalLineTo(20f)
            verticalLineTo(9f)
            horizontalLineTo(16f)
            close()
        }
    }.build()
}

private val CrossfadeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Crossfade",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 6f)
            horizontalLineTo(7.5f)
            lineTo(14.5f, 16f)
            horizontalLineTo(21f)
            verticalLineTo(18f)
            horizontalLineTo(13.5f)
            lineTo(6.5f, 8f)
            horizontalLineTo(3f)
            verticalLineTo(6f)
            close()
            moveTo(3f, 18f)
            verticalLineTo(16f)
            horizontalLineTo(6.5f)
            lineTo(9.2f, 12.1f)
            lineTo(10.5f, 13.9f)
            lineTo(7.5f, 18f)
            horizontalLineTo(3f)
            close()
            moveTo(14.5f, 8f)
            lineTo(11.8f, 11.9f)
            lineTo(10.5f, 10.1f)
            lineTo(13.5f, 6f)
            horizontalLineTo(21f)
            verticalLineTo(8f)
            horizontalLineTo(14.5f)
            close()
        }
    }.build()
}

@Composable
fun CoverArtImage(
    coverArtBytes: ByteArray?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    placeholderTextStyle: TextStyle = MaterialTheme.typography.titleLarge
) {
    val bitmap = remember(coverArtBytes) {
        coverArtBytes?.let { bytes ->
            try {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Album cover art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "♪",
                style = placeholderTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: AudioTrack,
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 6.dp,
        shadowElevation = 4.dp
    ) {
        Column {
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(onClick = onPlayPauseClick) {
                    Icon(
                        imageVector = if (isPlaying) PauseIcon else PlayIcon,
                        contentDescription = if (isPlaying) "Pause" else "Play"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    track: AudioTrack,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    sleepTimerState: SleepTimerState,
    equalizerEnabled: Boolean,
    crossfadeSettings: CrossfadeSettings,
    audioFormatBadge: String? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    currentTrackId: String? = null,
    tempoState: TempoChangerState = TempoChangerState(),
    onToggleCustomTempo: (() -> Unit)? = null,
    onOpenTempoChanger: (() -> Unit)? = null,
    onOpenAvatarSettings: (() -> Unit)? = null,
    showFlipbookAvatar: Boolean = false,
    customAvatarFrameFiles: List<File> = emptyList(),
    avatarTransform: AvatarTransform = AvatarTransform(),
    avatarSpeedMultiplier: Float = FlipbookAvatarHelper.DEFAULT_SPEED_MULTIPLIER,
    avatarAssetFolder: String? = null,
    onToggleFlipbookAvatar: () -> Unit = {},
    upNextEntries: List<QueueEntry>,
    previousQueueEntries: List<QueueEntry> = emptyList(),
    onCollapse: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleCrossfade: () -> Unit,
    onOpenCrossfadeSettings: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onEditBpm: (() -> Unit)? = null,
    onGoToAlbum: (() -> Unit)? = null,
    onGoToArtist: (() -> Unit)? = null,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onClearUpNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveDurationMs = when {
        durationMs > 0L -> durationMs
        track.durationMs > 0L -> track.durationMs
        else -> 0L
    }

    var isScrubbing by remember(track.uri) { mutableStateOf(false) }
    var scrubPositionMs by remember(track.uri) { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    var showFullQueueSequence by remember { mutableStateOf(false) }
    var showTrackInfoMenu by remember(track.uri) { mutableStateOf(false) }
    var localUpNext by remember(upNextEntries) { mutableStateOf(upNextEntries) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOriginMediaIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { 58.dp.toPx() }

    val nestedScrollConnection = remember(listState, onCollapse) {
        object : NestedScrollConnection {
            var dragDownAccumulated = 0f

            private fun isAtTop(): Boolean =
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && isAtTop() && available.y > 0f) {
                    dragDownAccumulated += available.y
                    if (dragDownAccumulated > 140f) {
                        dragDownAccumulated = 0f
                        onCollapse()
                    }
                } else if (available.y < 0f || !isAtTop()) {
                    dragDownAccumulated = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (isAtTop() && available.y > 600f) {
                    dragDownAccumulated = 0f
                    onCollapse()
                } else {
                    dragDownAccumulated = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val displayPositionMs = if (isScrubbing) {
        scrubPositionMs.toLong()
    } else {
        positionMs.coerceIn(0L, effectiveDurationMs.coerceAtLeast(0L))
    }

    val repeatContentDescription = when (repeatMode) {
        Player.REPEAT_MODE_ALL -> "Repeat All"
        Player.REPEAT_MODE_ONE -> "Repeat One"
        else -> "Repeat Off"
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            item(key = "now_playing_controls") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                CoverArtImage(
                    coverArtBytes = track.coverArtBytes,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 16.dp,
                    placeholderTextStyle = MaterialTheme.typography.displayLarge
                )

                if (showFlipbookAvatar) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                    )
                    FlipbookAvatarBox(
                        isPlaying = isPlaying,
                        bpm = TempoChangerHelper.resolveEffectivePlaybackBpm(
                            trackBaseBpm = track.effectiveBpm,
                            tempoState = tempoState,
                            currentTrackId = currentTrackId ?: track.uri?.toString() ?: track.displayName
                        ),
                        customFrameFiles = customAvatarFrameFiles,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 16.dp,
                        opaqueBackground = false,
                        transform = avatarTransform,
                        speedMultiplier = avatarSpeedMultiplier,
                        assetFolder = avatarAssetFolder
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val hasTrackInfoMenu = onGoToAlbum != null || onGoToArtist != null
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .padding(vertical = 2.dp)
                    .then(
                        if (hasTrackInfoMenu) {
                            Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = { showTrackInfoMenu = true }
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.album,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!audioFormatBadge.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = audioFormatBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val sleepBadge = SleepTimerHelper.formatBadgeLabel(sleepTimerState)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onToggleFavorite != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isFavorite) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .clickable(onClick = onToggleFavorite)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "♥",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isFavorite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (sleepBadge != null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .clickable(onClick = onOpenSleepTimer)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = SleepTimerIcon,
                        contentDescription = "Sleep Timer",
                        tint = if (sleepBadge != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    if (sleepBadge != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = sleepBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (equalizerEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .clickable(onClick = onOpenEqualizer)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = EqualizerIcon,
                        contentDescription = "Equalizer",
                        tint = if (equalizerEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (crossfadeSettings.isEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .combinedClickable(
                            onClick = onToggleCrossfade,
                            onLongClick = { onOpenCrossfadeSettings?.invoke() }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = CrossfadeIcon,
                        contentDescription = if (crossfadeSettings.isEnabled) {
                            "Crossfade On"
                        } else {
                            "Crossfade Off"
                        },
                        tint = if (crossfadeSettings.isEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    if (crossfadeSettings.isEnabled) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = CrossfadeHelper.formatDurationLabel(crossfadeSettings),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (onAddToPlaylist != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(onClick = onAddToPlaylist)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = AddToPlaylistIcon,
                            contentDescription = "Add to Playlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                val trackKey = currentTrackId ?: track.uri?.toString() ?: track.displayName
                val isTempoMatch = tempoState.trackMediaId == trackKey && tempoState.customBpm != null
                val isCustomTempoActive = isTempoMatch && tempoState.isCustomActive
                val displayedBpm = TempoChangerHelper.resolveEffectivePlaybackBpm(
                    trackBaseBpm = track.effectiveBpm,
                    tempoState = tempoState,
                    currentTrackId = trackKey
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isCustomTempoActive || track.manualBpm != null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .combinedClickable(
                            onClick = {
                                if (isTempoMatch) {
                                    onToggleCustomTempo?.invoke()
                                } else {
                                    onOpenTempoChanger?.invoke()
                                }
                            },
                            onLongClick = { onOpenTempoChanger?.invoke() ?: onEditBpm?.invoke() }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isCustomTempoActive) {
                            "${BpmAnalyzerHelper.formatBpm(displayedBpm)} ⚡"
                        } else {
                            BpmAnalyzerHelper.formatBpm(displayedBpm)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCustomTempoActive || track.manualBpm != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (showFlipbookAvatar) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .combinedClickable(
                            onClick = onToggleFlipbookAvatar,
                            onLongClick = { onOpenAvatarSettings?.invoke() }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Avatar",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showFlipbookAvatar) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Slider(
                value = if (effectiveDurationMs > 0L) {
                    displayPositionMs.toFloat().coerceIn(0f, effectiveDurationMs.toFloat())
                } else {
                    0f
                },
                onValueChange = { newValue ->
                    isScrubbing = true
                    scrubPositionMs = newValue
                },
                onValueChangeFinished = {
                    if (effectiveDurationMs > 0L) {
                        onSeekTo(scrubPositionMs.toLong())
                    }
                    isScrubbing = false
                },
                valueRange = 0f..effectiveDurationMs.coerceAtLeast(1L).toFloat(),
                enabled = effectiveDurationMs > 0L,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = TrackMetadataHelper.formatDuration(displayPositionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = TrackMetadataHelper.formatDuration(effectiveDurationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = ShuffleIcon,
                            contentDescription = if (shuffleEnabled) "Shuffle On" else "Shuffle Off",
                            tint = if (shuffleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (shuffleEnabled) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                    )
                }

                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = SkipPreviousIcon,
                        contentDescription = "Previous",
                        modifier = Modifier.size(34.dp)
                    )
                }

                FilledIconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (isPlaying) PauseIcon else PlayIcon,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = SkipNextIcon,
                        contentDescription = "Next",
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) {
                                RepeatOneIcon
                            } else {
                                RepeatIcon
                            },
                            contentDescription = repeatContentDescription,
                            tint = if (repeatMode != Player.REPEAT_MODE_OFF) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (repeatMode != Player.REPEAT_MODE_OFF) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                }
                            )
                    )
                }
            }

            if (showTrackInfoMenu && hasTrackInfoMenu) {
                AlertDialog(
                    onDismissRequest = { showTrackInfoMenu = false },
                    title = {
                        Text(
                            text = track.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onGoToAlbum != null) {
                                OutlinedButton(
                                    onClick = {
                                        showTrackInfoMenu = false
                                        onGoToAlbum()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = "Go to Album (${track.album})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (onGoToArtist != null) {
                                OutlinedButton(
                                    onClick = {
                                        showTrackInfoMenu = false
                                        onGoToArtist()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = "Go to Artist (${track.artist})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showTrackInfoMenu = false }) {
                            Text(text = "Close")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))
                }
            }

            item(key = "up_next_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (showFullQueueSequence) {
                                    "Queue (${previousQueueEntries.size + 1 + localUpNext.size})"
                                } else {
                                    "Up Next (${localUpNext.size})"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (showFullQueueSequence) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                    .clickable { showFullQueueSequence = !showFullQueueSequence }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (showFullQueueSequence) "Full Queue" else "Up Next",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (showFullQueueSequence) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (localUpNext.isNotEmpty()) {
                            TextButton(onClick = onClearUpNext) {
                                Text(text = "Clear")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (showFullQueueSequence && previousQueueEntries.isNotEmpty()) {
                item(key = "queue_previous_label") {
                    Text(
                        text = "Previously Played (${previousQueueEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                items(
                    items = previousQueueEntries,
                    key = { "prev_${it.mediaItemIndex}_${it.track.uri?.toString() ?: it.track.displayName}" }
                ) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(0.72f)
                            .clickable { onJumpToQueueIndex(entry.mediaItemIndex) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArtImage(
                            coverArtBytes = entry.track.coverArtBytes,
                            modifier = Modifier.size(38.dp),
                            cornerRadius = 6.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.track.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }

            if (showFullQueueSequence) {
                item(key = "queue_current_track") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArtImage(
                            coverArtBytes = track.coverArtBytes,
                            modifier = Modifier.size(40.dp),
                            cornerRadius = 6.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isPlaying) "Playing" else "Paused",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (localUpNext.isNotEmpty()) {
                        Text(
                            text = "Up Next (${localUpNext.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                }
            }

            if (localUpNext.isEmpty()) {
                item(key = "up_next_empty") {
                    Text(
                        text = "No upcoming songs in the queue. Long-press any song to line it up.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                itemsIndexed(
                    items = localUpNext,
                    key = { _, it -> "upnext_${it.mediaItemIndex}_${it.track.uri?.toString() ?: it.track.displayName}" }
                ) { index, entry ->
                    val isDragging = draggingIndex == index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                            }
                            .background(
                                if (isDragging) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable { onJumpToQueueIndex(entry.mediaItemIndex) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .pointerInput(entry.mediaItemIndex, localUpNext.size) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingIndex = localUpNext.indexOfFirst {
                                                it.mediaItemIndex == entry.mediaItemIndex
                                            }.takeIf { it >= 0 }
                                            dragOriginMediaIndex = entry.mediaItemIndex
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val currentIdx = draggingIndex ?: return@detectDragGestures
                                            dragOffsetY += dragAmount.y
                                            if (dragOffsetY > rowHeightPx && currentIdx < localUpNext.lastIndex) {
                                                val mutable = localUpNext.toMutableList()
                                                val moved = mutable.removeAt(currentIdx)
                                                mutable.add(currentIdx + 1, moved)
                                                localUpNext = mutable
                                                draggingIndex = currentIdx + 1
                                                dragOffsetY -= rowHeightPx
                                            } else if (dragOffsetY < -rowHeightPx && currentIdx > 0) {
                                                val mutable = localUpNext.toMutableList()
                                                val moved = mutable.removeAt(currentIdx)
                                                mutable.add(currentIdx - 1, moved)
                                                localUpNext = mutable
                                                draggingIndex = currentIdx - 1
                                                dragOffsetY += rowHeightPx
                                            }
                                        },
                                        onDragEnd = {
                                            val finalIdx = draggingIndex
                                            val originMedia = dragOriginMediaIndex
                                            if (finalIdx != null && originMedia != null && finalIdx in upNextEntries.indices) {
                                                val targetMedia = upNextEntries[finalIdx].mediaItemIndex
                                                if (originMedia != targetMedia) {
                                                    onMoveQueueItem(originMedia, targetMedia)
                                                }
                                            }
                                            draggingIndex = null
                                            dragOriginMediaIndex = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            localUpNext = upNextEntries
                                            draggingIndex = null
                                            dragOriginMediaIndex = null
                                            dragOffsetY = 0f
                                        }
                                    )
                                }
                        ) {
                            Text(
                                text = "≡",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        CoverArtImage(
                            coverArtBytes = entry.track.coverArtBytes,
                            modifier = Modifier.size(40.dp),
                            cornerRadius = 6.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.track.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { onRemoveQueueIndex(entry.mediaItemIndex) }) {
                            Text(text = "✕")
                        }
                    }
                    HorizontalDivider()
                }
            }

            item(key = "up_next_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun CrossfadeSettingsDialog(
    crossfadeSettings: CrossfadeSettings,
    onDismiss: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onDurationChange: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Crossfader Settings") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Automatic Crossfade",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = crossfadeSettings.isEnabled,
                        onCheckedChange = onEnabledChange
                    )
                }
                Text(
                    text = "Fade Duration: ${crossfadeSettings.durationSeconds}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = crossfadeSettings.durationSeconds.toFloat(),
                    onValueChange = { onDurationChange(kotlin.math.round(it).toInt()) },
                    valueRange = CrossfadeHelper.MIN_DURATION_SECONDS.toFloat()..CrossfadeHelper.MAX_DURATION_SECONDS.toFloat(),
                    steps = (CrossfadeHelper.MAX_DURATION_SECONDS - CrossfadeHelper.MIN_DURATION_SECONDS - 1).coerceAtLeast(0),
                    enabled = crossfadeSettings.isEnabled,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = onDismiss) {
                Text(text = "Done")
            }
        }
    )
}

@Composable
fun LiveTempoDialog(
    track: AudioTrack,
    currentTrackId: String? = null,
    tempoState: TempoChangerState,
    onDismiss: () -> Unit,
    onApplyCustomBpm: (baseBpm: Int, customBpm: Int) -> Unit,
    onResetToNormal: () -> Unit,
    onEditBaseBpm: () -> Unit
) {
    val baseBpm = (track.effectiveBpm ?: tempoState.baseBpm ?: 120)
        .coerceIn(TempoChangerHelper.MIN_TARGET_BPM, TempoChangerHelper.MAX_TARGET_BPM)
    val trackKey = currentTrackId ?: track.uri?.toString() ?: track.displayName
    val initialCustom = if (tempoState.trackMediaId == trackKey && tempoState.customBpm != null) {
        tempoState.customBpm
    } else {
        baseBpm
    }
    val fineMin = (baseBpm - 20).coerceAtLeast(TempoChangerHelper.MIN_TARGET_BPM)
    val fineMax = (baseBpm + 20).coerceAtMost(TempoChangerHelper.MAX_TARGET_BPM)
    var showAdvancedRange by remember(trackKey, initialCustom) {
        mutableStateOf(initialCustom < fineMin || initialCustom > fineMax)
    }
    var sliderBpm by remember(trackKey, initialCustom) { mutableFloatStateOf(initialCustom.toFloat()) }
    val activeMin = if (showAdvancedRange) TempoChangerHelper.MIN_TARGET_BPM else fineMin
    val activeMax = if (showAdvancedRange) TempoChangerHelper.MAX_TARGET_BPM else fineMax
    val clampedSliderBpm = sliderBpm.coerceIn(activeMin.toFloat(), activeMax.toFloat())
    val targetBpm = kotlin.math.round(clampedSliderBpm).toInt()
    val deltaBpm = targetBpm - baseBpm
    val deltaLabel = when {
        deltaBpm > 0 -> "+$deltaBpm"
        deltaBpm < 0 -> "$deltaBpm"
        else -> "0"
    }
    val previewRatio = TempoChangerHelper.computeSpeedRatio(baseBpm, targetBpm)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Live Tempo (Key Lock)") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Original: $baseBpm BPM",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = {
                        onDismiss()
                        onEditBaseBpm()
                    }) {
                        Text(text = "Edit Base BPM")
                    }
                }
                Text(
                    text = "Target: $targetBpm BPM ($deltaLabel)  •  ${TempoChangerHelper.formatSpeedPercent(previewRatio)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            sliderBpm = (targetBpm - 1).coerceAtLeast(activeMin).toFloat()
                        }
                    ) {
                        Text(text = "-1")
                    }
                    Slider(
                        value = clampedSliderBpm,
                        onValueChange = { sliderBpm = kotlin.math.round(it) },
                        valueRange = activeMin.toFloat()..activeMax.toFloat(),
                        steps = if (!showAdvancedRange) (activeMax - activeMin - 1).coerceAtLeast(0) else 0,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            sliderBpm = (targetBpm + 1).coerceAtMost(activeMax).toFloat()
                        }
                    ) {
                        Text(text = "+1")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showAdvancedRange) {
                            "Advanced: 40–240 BPM"
                        } else {
                            "Fine Range: $fineMin–$fineMax BPM (±20)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = {
                        showAdvancedRange = !showAdvancedRange
                        if (!showAdvancedRange) {
                            sliderBpm = targetBpm.coerceIn(fineMin, fineMax).toFloat()
                        }
                    }) {
                        Text(text = if (showAdvancedRange) "Fine (±20)" else "Advanced")
                    }
                }
                if (tempoState.trackMediaId == trackKey && tempoState.customBpm != null) {
                    OutlinedButton(
                        onClick = {
                            onResetToNormal()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Reset to Normal ($baseBpm BPM)")
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    onApplyCustomBpm(baseBpm, targetBpm)
                    onDismiss()
                }
            ) {
                Text(text = "Apply")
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
fun SleepTimerDialog(
    sleepTimerState: SleepTimerState,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit
) {
    val activeLabel = SleepTimerHelper.formatBadgeLabel(sleepTimerState)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Sleep Timer") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeLabel != null) {
                    Text(
                        text = "Active: $activeLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Pause music automatically after:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SleepTimerHelper.PRESET_MINUTES.forEach { minutes ->
                    OutlinedButton(
                        onClick = { onSelectMinutes(minutes) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "$minutes minutes")
                    }
                }

                OutlinedButton(
                    onClick = onSelectEndOfTrack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "End of current track")
                }

                if (sleepTimerState.isActive) {
                    FilledTonalButton(
                        onClick = onCancelTimer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Cancel Sleep Timer")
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

private val AddToPlaylistIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "AddToPlaylist",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 6f)
            lineTo(15f, 6f)
            moveTo(3f, 11f)
            lineTo(15f, 11f)
            moveTo(3f, 16f)
            lineTo(11f, 16f)
            moveTo(17f, 13f)
            lineTo(17f, 21f)
            moveTo(13f, 17f)
            lineTo(21f, 17f)
        }
    }.build()
}
