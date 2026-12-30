package com.example.cynsnano

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.room.withTransaction
import com.example.cynsnano.ui.theme.CynsNanoTheme
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

class MainActivity : ComponentActivity() {

    private lateinit var folderStore: MusicFolderStore
    private lateinit var crossfadeStore: CrossfadeStore
    private lateinit var onboardingStore: OnboardingStore
    private lateinit var playlistDao: PlaylistDao
    private lateinit var trackCacheDao: TrackCacheDao
    private lateinit var listeningStatsDao: ListeningStatsDao
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var selectedFolderUri by mutableStateOf<Uri?>(null)
    private var selectedFolderName by mutableStateOf<String?>(null)
    private var tracks by mutableStateOf<List<AudioTrack>>(emptyList())
    private var isScanning by mutableStateOf(false)
    private var isCheckingIntegrity by mutableStateOf(false)
    private var integrityCheckedCount by mutableStateOf(0)
    private var integrityTotalCount by mutableStateOf(0)
    private var corruptedFileIssues by mutableStateOf<List<CorruptedFileIssue>>(emptyList())
    private var hasCompletedIntegrityScan by mutableStateOf(false)
    private var currentTrackId by mutableStateOf<String?>(null)
    private var fallbackActiveTrack by mutableStateOf<AudioTrack?>(null)
    private var upNextEntries by mutableStateOf<List<QueueEntry>>(emptyList())
    private var previousQueueEntries by mutableStateOf<List<QueueEntry>>(emptyList())
    private var isPlaying by mutableStateOf(false)
    private var currentPositionMs by mutableStateOf(0L)
    private var currentDurationMs by mutableStateOf(0L)
    private var shuffleEnabled by mutableStateOf(false)
    private var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF)
    private var isNowPlayingExpanded by mutableStateOf(false)
    private var statusMessage by mutableStateOf<String?>(null)
    private var snackbarMessage by mutableStateOf<String?>(null)

    private var selectedTab by mutableStateOf(MainTab.HOME)
    private var selectedLibraryFilter by mutableStateOf(LibraryFilter.SONGS)
    private var selectedTrackSort by mutableStateOf(TrackSortOption.TITLE)
    private var selectedSortDirection by mutableStateOf(SortDirection.ASCENDING)
    private var searchQuery by mutableStateOf("")
    private var randomMixSeed by mutableIntStateOf(Random.nextInt())
    private var selectedAlbumDetail by mutableStateOf<AlbumGroup?>(null)
    private var selectedArtistDetail by mutableStateOf<ArtistGroup?>(null)
    private var playlists by mutableStateOf<List<PlaylistWithEntries>>(emptyList())
    private var selectedPlaylistId by mutableStateOf<Long?>(null)
    private var activePlaylistPlaybackId by mutableStateOf<Long?>(null)
    private var unshuffledQueueTracks by mutableStateOf<List<AudioTrack>>(emptyList())
    private var showCreatePlaylistDialog by mutableStateOf(false)
    private var pendingAddToPlaylistTrack by mutableStateOf<AudioTrack?>(null)
    private var pendingTrackAfterCreate by mutableStateOf<AudioTrack?>(null)
    private var pendingDeletePlaylist by mutableStateOf<PlaylistEntity?>(null)
    private var pendingTrackActionTarget by mutableStateOf<AudioTrack?>(null)
    private var pendingPlaylistActionEntry by mutableStateOf<PlaylistEntryEntity?>(null)
    private var pendingEditBpmTrack by mutableStateOf<AudioTrack?>(null)
    private var showSleepTimerDialog by mutableStateOf(false)
    private var showEqualizerScreen by mutableStateOf(false)
    private var showTempoChangerDialog by mutableStateOf(false)
    private var showCrossfadeDialog by mutableStateOf(false)
    private var showSettingsScreen by mutableStateOf(false)
    private var showAvatarSettingsScreen by mutableStateOf(false)
    private var showFeaturesGuideScreen by mutableStateOf(false)
    private var showOnboardingOverlay by mutableStateOf(false)
    private var showListeningStatsScreen by mutableStateOf(false)
    private var listeningEvents by mutableStateOf<List<ListeningEventEntity>>(emptyList())
    private var backupStatusMessage by mutableStateOf<String?>(null)
    private var isBackupBusy by mutableStateOf(false)
    private var pendingRestoreBackup by mutableStateOf<NanoBackupData?>(null)
    private lateinit var flipbookAvatarStore: FlipbookAvatarStore
    private var showFlipbookAvatar by mutableStateOf(false)
    private var customAvatarFrameFiles by mutableStateOf<List<File>>(emptyList())
    private var avatarTransform by mutableStateOf(AvatarTransform())
    private var avatarSpeedMultiplier by mutableStateOf(FlipbookAvatarHelper.DEFAULT_SPEED_MULTIPLIER)
    private var avatarAnimationSets by mutableStateOf(FlipbookAvatarHelper.BUILT_IN_SETS)
    private var activeAvatarAnimationId by mutableStateOf(FlipbookAvatarHelper.DEFAULT_ANIMATION_ID)
    private var avatarStatusMessage by mutableStateOf<String?>(null)
    private var crossfadeSettings by mutableStateOf(CrossfadeSettings())
    private var isAnalyzingBpm by mutableStateOf(false)
    private var bpmAnalysisCompleted by mutableIntStateOf(0)
    private var bpmAnalysisTotal by mutableIntStateOf(0)
    private var bpmAnalysisJob: Job? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Playback works either way; granting allows Android 13+ to show the media notification.
    }

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some providers may not support persistable permissions; still allow scanning this session.
            }
            folderStore.saveFolderUri(treeUri)
            selectedFolderUri = treeUri
            statusMessage = null
            selectedAlbumDetail = null
            selectedArtistDetail = null
            loadTracksFromFolder(treeUri, runIntegrityCheck = true)
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            exportBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            readAndValidateBackupUri(uri)
        }
    }

    private val avatarFramesPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@registerForActivityResult
        lifecycleScope.launch {
            val nextNumber = avatarAnimationSets.count { !it.isBuiltIn } + 1
            val result = withContext(Dispatchers.IO) {
                flipbookAvatarStore.addAnimationSetFromUris("Custom Set $nextNumber", uris)
            }
            result.onSuccess { added ->
                avatarAnimationSets = flipbookAvatarStore.listAnimationSets()
                activeAvatarAnimationId = added.id
                customAvatarFrameFiles = flipbookAvatarStore.loadActiveCustomFrameFiles()
                avatarStatusMessage = "Added \"${added.name}\" (${added.frameCount} frames) to Animation Library."
                snackbarMessage = "Added ${added.name} (${added.frameCount} frames)"
            }.onFailure { err ->
                avatarStatusMessage = err.message ?: "Could not load selected PNG frames."
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            currentTrackId = mediaItem?.mediaId
            fallbackActiveTrack = mediaItem?.let { buildFallbackTrack(it, mediaController?.duration ?: 0L) }
            currentPositionMs = mediaController?.currentPosition?.coerceAtLeast(0L) ?: 0L
            val dur = mediaController?.duration ?: 0L
            currentDurationMs = if (dur > 0L) dur else 0L
            mediaController?.let { refreshUpNextQueue(it) }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            mediaController?.let { refreshUpNextQueue(it) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                isPlaying = false
            }
            val dur = mediaController?.duration ?: 0L
            if (dur > 0L) {
                currentDurationMs = dur
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            shuffleEnabled = shuffleModeEnabled
            mediaController?.let { refreshUpNextQueue(it) }
        }

        override fun onRepeatModeChanged(newRepeatMode: Int) {
            repeatMode = newRepeatMode
            mediaController?.let { refreshUpNextQueue(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        folderStore = MusicFolderStore(this)
        crossfadeStore = CrossfadeStore(this)
        onboardingStore = OnboardingStore(this)
        showOnboardingOverlay = !onboardingStore.hasCompletedOnboarding()
        crossfadeSettings = crossfadeStore.load()
        val database = NanoDatabase.getInstance(this)
        playlistDao = database.playlistDao()
        trackCacheDao = database.trackCacheDao()
        listeningStatsDao = database.listeningStatsDao()
        lifecycleScope.launch {
            playlistDao.observePlaylistsWithEntries().collect { loaded ->
                if (loaded.none { PlaylistHelper.isFavoritesPlaylist(it.playlist.name) }) {
                    withContext(Dispatchers.IO) {
                        playlistDao.insertPlaylist(
                            PlaylistEntity(name = PlaylistHelper.FAVORITES_PLAYLIST_NAME)
                        )
                    }
                }
                playlists = PlaylistHelper.sortPlaylistsWithFavoritesFirst(loaded)
                if (selectedPlaylistId != null && loaded.none { it.playlist.id == selectedPlaylistId }) {
                    selectedPlaylistId = null
                }
            }
        }
        lifecycleScope.launch {
            listeningStatsDao.observeAllEvents().collect { events ->
                listeningEvents = events
            }
        }
        flipbookAvatarStore = FlipbookAvatarStore(this)
        showFlipbookAvatar = flipbookAvatarStore.isAvatarModeEnabled()
        avatarSpeedMultiplier = flipbookAvatarStore.loadSpeedMultiplier()
        avatarAnimationSets = flipbookAvatarStore.listAnimationSets()
        activeAvatarAnimationId = flipbookAvatarStore.getActiveAnimationId()
        customAvatarFrameFiles = flipbookAvatarStore.loadActiveCustomFrameFiles()
        avatarTransform = flipbookAvatarStore.loadTransform()
        requestNotificationPermissionIfNeeded()

        val savedUri = folderStore.getSavedFolderUri()
        if (savedUri != null && folderStore.hasPersistedReadPermission(this, savedUri)) {
            selectedFolderUri = savedUri
            loadTracksFromFolder(savedUri)
        }

        setContent {
            CynsNanoTheme {
                val scannedActiveTrack = tracks.firstOrNull { (it.uri?.toString() ?: it.displayName) == currentTrackId }
                val activeTrack = scannedActiveTrack ?: fallbackActiveTrack

                val randomMix = remember(tracks, randomMixSeed) {
                    LibraryHelper.buildRandomMix(tracks, maxItems = 20, random = Random(randomMixSeed))
                }
                val recentAlbums = remember(tracks) {
                    LibraryHelper.groupRecentAlbums(tracks)
                }
                val alphabeticalAlbums = remember(tracks) {
                    LibraryHelper.groupAlbumsAlphabetically(tracks)
                }
                val alphabeticalArtists = remember(tracks) {
                    LibraryHelper.groupArtistsAlphabetically(tracks)
                }
                val sortedLibraryTracks = remember(tracks, selectedTrackSort, selectedSortDirection) {
                    LibraryHelper.sortTracks(tracks, selectedTrackSort, selectedSortDirection)
                }
                val searchResults = remember(tracks, searchQuery) {
                    LibraryHelper.searchTracks(tracks, searchQuery)
                }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(snackbarMessage) {
                    val msg = snackbarMessage
                    if (msg != null) {
                        snackbarHostState.showSnackbar(
                            message = msg,
                            duration = SnackbarDuration.Short
                        )
                        snackbarMessage = null
                    }
                }

                LaunchedEffect(currentTrackId, isPlaying, isNowPlayingExpanded) {
                    while (currentTrackId != null) {
                        val controller = mediaController
                        if (controller != null) {
                            currentPositionMs = controller.currentPosition.coerceAtLeast(0L)
                            val dur = controller.duration
                            if (dur > 0L) {
                                currentDurationMs = dur
                            }
                        }
                        delay(500L)
                    }
                }

                BackHandler(
                    enabled = isNowPlayingExpanded ||
                        selectedAlbumDetail != null ||
                        selectedArtistDetail != null ||
                        selectedPlaylistId != null
                ) {
                    when {
                        isNowPlayingExpanded -> isNowPlayingExpanded = false
                        selectedPlaylistId != null -> selectedPlaylistId = null
                        selectedAlbumDetail != null -> selectedAlbumDetail = null
                        selectedArtistDetail != null -> selectedArtistDetail = null
                    }
                }

                val navMenuSlot: @Composable () -> Unit = {
                    RotatingNavMenuButton(
                        currentTab = selectedTab,
                        onSelectTab = { tab ->
                            showSettingsScreen = false
                            showListeningStatsScreen = false
                            selectedTab = tab
                            selectedAlbumDetail = null
                            selectedArtistDetail = null
                            selectedPlaylistId = null
                        },
                        onOpenStats = {
                            showSettingsScreen = false
                            showListeningStatsScreen = true
                        },
                        onOpenSettings = {
                            showListeningStatsScreen = false
                            showSettingsScreen = true
                        }
                    )
                }

                val desiredPage = if (selectedTab == MainTab.HOME) {
                    0
                } else {
                    1 + selectedLibraryFilter.ordinal
                }
                val mainPagerState = rememberPagerState(
                    initialPage = desiredPage,
                    pageCount = { 1 + LibraryFilter.entries.size }
                )
                LaunchedEffect(desiredPage) {
                    if (mainPagerState.currentPage != desiredPage) {
                        mainPagerState.animateScrollToPage(desiredPage)
                    }
                }
                LaunchedEffect(mainPagerState.settledPage) {
                    val settled = mainPagerState.settledPage
                    if (settled == 0) {
                        selectedTab = MainTab.HOME
                    } else {
                        selectedTab = MainTab.LIBRARY
                        val filterIndex = (settled - 1).coerceIn(0, LibraryFilter.entries.lastIndex)
                        selectedLibraryFilter = LibraryFilter.entries[filterIndex]
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (activeTrack != null && !isNowPlayingExpanded) {
                                Box(modifier = Modifier.navigationBarsPadding()) {
                                    MiniPlayerBar(
                                        track = activeTrack,
                                        isPlaying = isPlaying,
                                        onPlayPauseClick = { togglePlayPause() },
                                        onClick = { isNowPlayingExpanded = true }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (isScanning) {
                                Text(
                                    text = "Scanning music folder...",
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }

                            when {
                                selectedFolderUri == null || tracks.isEmpty() -> {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        EmptyFolderPrompt(
                                            hasFolder = selectedFolderUri != null,
                                            isScanning = isScanning,
                                            onPickFolder = { folderPickerLauncher.launch(selectedFolderUri) }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            navMenuSlot()
                                        }
                                    }
                                }

                                selectedPlaylistId != null -> {
                                    val selectedPlaylist = playlists.firstOrNull { it.playlist.id == selectedPlaylistId }
                                    if (selectedPlaylist != null) {
                                        val resolvedItems = remember(selectedPlaylist.entries, tracks) {
                                            PlaylistHelper.resolveEntries(selectedPlaylist.entries, tracks)
                                        }
                                        PlaylistDetailScreen(
                                            playlist = selectedPlaylist.playlist,
                                            items = resolvedItems,
                                            currentTrackId = currentTrackId,
                                            isPlaying = isPlaying,
                                            onBack = { selectedPlaylistId = null },
                                            onPlayAll = { _ ->
                                                val queued = PlaybackQueueHelper.flattenBlocks(
                                                    PlaybackQueueHelper.buildPlayableBlocks(resolvedItems)
                                                )
                                                if (queued.isNotEmpty()) {
                                                    playQueuedTracks(
                                                        startTrack = queued.first().track,
                                                        queuedTracks = queued,
                                                        playlistId = selectedPlaylist.playlist.id,
                                                        disablePlayerShuffle = true
                                                    )
                                                }
                                            },
                                            onShufflePlay = { _ ->
                                                val shuffled = PlaybackQueueHelper.shufflePreservingChains(resolvedItems)
                                                if (shuffled.isNotEmpty()) {
                                                    playQueuedTracks(
                                                        startTrack = shuffled.first().track,
                                                        queuedTracks = shuffled,
                                                        playlistId = selectedPlaylist.playlist.id,
                                                        disablePlayerShuffle = true,
                                                        markShuffled = true
                                                    )
                                                }
                                            },
                                            onTrackClick = { track, _ ->
                                                val queued = PlaybackQueueHelper.flattenBlocks(
                                                    PlaybackQueueHelper.buildPlayableBlocks(resolvedItems)
                                                )
                                                if (queued.isNotEmpty()) {
                                                    playQueuedTracks(
                                                        startTrack = track,
                                                        queuedTracks = queued,
                                                        playlistId = selectedPlaylist.playlist.id,
                                                        disablePlayerShuffle = true
                                                    )
                                                }
                                            },
                                            onTrackLongClick = { item ->
                                                if (item.track != null) {
                                                    pendingTrackActionTarget = item.track
                                                    pendingPlaylistActionEntry = item.entry
                                                }
                                            },
                                            onAddToQueue = { track -> addToQueue(track) },
                                            onRemoveEntry = { entry -> removeEntryFromPlaylist(entry) },
                                            onReorder = { fromIndex, toIndex ->
                                                reorderPlaylistEntries(selectedPlaylist.playlist.id, fromIndex, toIndex)
                                            },
                                            onLinkToNext = { index ->
                                                linkPlaylistTrackToNext(selectedPlaylist.playlist.id, index)
                                            },
                                            onUnlinkFromNext = { index ->
                                                unlinkPlaylistTrackFromNext(selectedPlaylist.playlist.id, index)
                                            },
                                            onDeletePlaylist = { pendingDeletePlaylist = selectedPlaylist.playlist }
                                        )
                                    }
                                }

                                selectedAlbumDetail != null -> {
                                    val album = selectedAlbumDetail!!
                                    TrackCollectionDetailScreen(
                                        title = album.albumName,
                                        subtitle = "${album.artistName} • ${album.tracks.size} ${if (album.tracks.size == 1) "song" else "songs"}",
                                        tracks = album.tracks,
                                        currentTrackId = currentTrackId,
                                        isPlaying = isPlaying,
                                        onBack = { selectedAlbumDetail = null },
                                        onTrackClick = { track, queue -> playTrackFromList(track, queue) },
                                        onTrackLongClick = { track ->
                                            pendingTrackActionTarget = track
                                            pendingPlaylistActionEntry = null
                                        }
                                    )
                                }

                                selectedArtistDetail != null -> {
                                    val artist = selectedArtistDetail!!
                                    TrackCollectionDetailScreen(
                                        title = artist.artistName,
                                        subtitle = "${artist.albumCount} ${if (artist.albumCount == 1) "album" else "albums"} • ${artist.tracks.size} ${if (artist.tracks.size == 1) "song" else "songs"}",
                                        tracks = artist.tracks,
                                        currentTrackId = currentTrackId,
                                        isPlaying = isPlaying,
                                        onBack = { selectedArtistDetail = null },
                                        onTrackClick = { track, queue -> playTrackFromList(track, queue) },
                                        onTrackLongClick = { track ->
                                            pendingTrackActionTarget = track
                                            pendingPlaylistActionEntry = null
                                        }
                                    )
                                }

                                else -> {
                                    HorizontalPager(
                                        state = mainPagerState,
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.Top
                                    ) { pageIndex ->
                                        if (pageIndex == 0) {
                                            HomeScreen(
                                                allTracks = tracks,
                                                randomMix = randomMix,
                                                playlists = playlists,
                                                recentAlbums = recentAlbums,
                                                currentTrackId = currentTrackId,
                                                isPlaying = isPlaying,
                                                onRefreshRandomMix = { randomMixSeed = Random.nextInt() },
                                                onTempoMoodClick = { mood -> playTempoMood(mood) },
                                                onTrackClick = { track, queue -> playTrackFromList(track, queue) },
                                                onTrackLongClick = { track ->
                                                    pendingTrackActionTarget = track
                                                    pendingPlaylistActionEntry = null
                                                },
                                                onCreatePlaylist = { showCreatePlaylistDialog = true },
                                                onPlaylistClick = { playlist -> selectedPlaylistId = playlist.id },
                                                onAlbumClick = { album -> selectedAlbumDetail = album },
                                                navMenu = navMenuSlot
                                            )
                                        } else {
                                            val pageFilter = LibraryFilter.entries[pageIndex - 1]
                                            LibraryScreen(
                                                searchQuery = searchQuery,
                                                onSearchQueryChange = { searchQuery = it },
                                                searchResults = searchResults,
                                                selectedFilter = pageFilter,
                                                onFilterChange = { newFilter ->
                                                    selectedTab = MainTab.LIBRARY
                                                    selectedLibraryFilter = newFilter
                                                },
                                                tracks = sortedLibraryTracks,
                                                sortOption = selectedTrackSort,
                                                onSortOptionChange = { selectedTrackSort = it },
                                                sortDirection = selectedSortDirection,
                                                onToggleSortDirection = { selectedSortDirection = selectedSortDirection.toggled() },
                                                albums = alphabeticalAlbums,
                                                artists = alphabeticalArtists,
                                                playlists = playlists,
                                                onCreatePlaylist = { showCreatePlaylistDialog = true },
                                                onPlaylistClick = { playlist -> selectedPlaylistId = playlist.id },
                                                currentTrackId = currentTrackId,
                                                isPlaying = isPlaying,
                                                onTrackClick = { track, queue -> playTrackFromList(track, queue) },
                                                onTrackLongClick = { track ->
                                                    pendingTrackActionTarget = track
                                                    pendingPlaylistActionEntry = null
                                                },
                                                onAlbumClick = { album -> selectedAlbumDetail = album },
                                                onArtistClick = { artist -> selectedArtistDetail = artist },
                                                navMenu = navMenuSlot
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val sleepTimerState by SleepTimerStateHolder.state.collectAsState()
                    val equalizerState by EqualizerStateHolder.state.collectAsState()
                    val liveAudioFormatBadge by AudioFormatStateHolder.badgeLabel.collectAsState()
                    val tempoState by TempoChangerStateHolder.state.collectAsState()
                    val listeningStatsOverview = remember(listeningEvents, playlists) {
                        ListeningStatsHelper.computeOverview(
                            events = listeningEvents,
                            playlists = playlists
                        )
                    }

                    BackHandler(enabled = showSettingsScreen && !showEqualizerScreen && !showListeningStatsScreen && !showAvatarSettingsScreen && !showFeaturesGuideScreen && !showOnboardingOverlay) {
                        showSettingsScreen = false
                    }

                    BackHandler(enabled = showFeaturesGuideScreen && !showOnboardingOverlay) {
                        showFeaturesGuideScreen = false
                    }

                    BackHandler(enabled = showOnboardingOverlay) {
                        onboardingStore.setCompletedOnboarding(true)
                        showOnboardingOverlay = false
                    }

                    BackHandler(enabled = showAvatarSettingsScreen) {
                        showAvatarSettingsScreen = false
                    }

                    BackHandler(enabled = showEqualizerScreen) {
                        showEqualizerScreen = false
                    }

                    BackHandler(enabled = showListeningStatsScreen) {
                        showListeningStatsScreen = false
                    }

                    AnimatedVisibility(
                        visible = isNowPlayingExpanded && activeTrack != null,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        if (activeTrack != null) {
                            NowPlayingScreen(
                                track = activeTrack,
                                isPlaying = isPlaying,
                                positionMs = currentPositionMs,
                                durationMs = currentDurationMs,
                                shuffleEnabled = shuffleEnabled,
                                repeatMode = repeatMode,
                                sleepTimerState = sleepTimerState,
                                equalizerEnabled = equalizerState.isAvailable && equalizerState.isEnabled,
                                crossfadeSettings = crossfadeSettings,
                                audioFormatBadge = liveAudioFormatBadge ?: AudioFormatHelper.formatBadge(
                                    mimeType = null,
                                    sampleRateHz = -1,
                                    bitrateBps = -1,
                                    pcmBitDepth = null,
                                    fileNameFallback = activeTrack.displayName
                                ),
                                isFavorite = PlaylistHelper.isTrackInFavorites(playlists, currentTrackId),
                                onToggleFavorite = if (activeTrack.uri != null) {
                                    { toggleFavoriteTrack(activeTrack) }
                                } else {
                                    null
                                },
                                currentTrackId = currentTrackId,
                                tempoState = tempoState,
                                onToggleCustomTempo = { sendToggleTrackTempoCommand() },
                                onOpenTempoChanger = { showTempoChangerDialog = true },
                                onOpenAvatarSettings = {
                                    showAvatarSettingsScreen = true
                                },
                                showFlipbookAvatar = showFlipbookAvatar,
                                customAvatarFrameFiles = customAvatarFrameFiles,
                                avatarTransform = avatarTransform,
                                avatarSpeedMultiplier = avatarSpeedMultiplier,
                                avatarAssetFolder = avatarAnimationSets
                                    .firstOrNull { it.id == activeAvatarAnimationId }
                                    ?.assetFolder,
                                onToggleFlipbookAvatar = {
                                    val next = !showFlipbookAvatar
                                    showFlipbookAvatar = next
                                    flipbookAvatarStore.setAvatarModeEnabled(next)
                                },
                                upNextEntries = upNextEntries,
                                previousQueueEntries = previousQueueEntries,
                                onCollapse = { isNowPlayingExpanded = false },
                                onPlayPauseClick = { togglePlayPause() },
                                onSkipPrevious = { skipPrevious() },
                                onSkipNext = { skipNext() },
                                onSeekTo = { position -> seekTo(position) },
                                onToggleShuffle = { toggleShuffle() },
                                onCycleRepeat = { cycleRepeatMode() },
                                onOpenSleepTimer = { showSleepTimerDialog = true },
                                onOpenEqualizer = { showEqualizerScreen = true },
                                onToggleCrossfade = {
                                    updateCrossfadeSettings(
                                        crossfadeSettings.copy(isEnabled = !crossfadeSettings.isEnabled)
                                    )
                                },
                                onOpenCrossfadeSettings = { showCrossfadeDialog = true },
                                onAddToPlaylist = if (activeTrack.uri != null) {
                                    { pendingAddToPlaylistTrack = activeTrack }
                                } else {
                                    null
                                },
                                onEditBpm = if (activeTrack.uri != null) {
                                    { pendingEditBpmTrack = activeTrack }
                                } else {
                                    null
                                },
                                onGoToAlbum = alphabeticalAlbums
                                    .firstOrNull { it.albumName == activeTrack.album }
                                    ?.let { targetAlbum ->
                                        {
                                            isNowPlayingExpanded = false
                                            showSettingsScreen = false
                                            showListeningStatsScreen = false
                                            selectedPlaylistId = null
                                            selectedArtistDetail = null
                                            selectedAlbumDetail = targetAlbum
                                        }
                                    },
                                onGoToArtist = alphabeticalArtists
                                    .firstOrNull { it.artistName == activeTrack.artist }
                                    ?.let { targetArtist ->
                                        {
                                            isNowPlayingExpanded = false
                                            showSettingsScreen = false
                                            showListeningStatsScreen = false
                                            selectedPlaylistId = null
                                            selectedAlbumDetail = null
                                            selectedArtistDetail = targetArtist
                                        }
                                    },
                                onJumpToQueueIndex = { index -> jumpToQueueIndex(index) },
                                onRemoveQueueIndex = { index -> removeQueueIndex(index) },
                                onMoveQueueItem = { fromIndex, toIndex -> moveQueueItem(fromIndex, toIndex) },
                                onClearUpNext = { clearUpNext() }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showSettingsScreen,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        SettingsScreen(
                            hasFolder = selectedFolderUri != null,
                            folderName = selectedFolderName,
                            trackCount = tracks.size,
                            isScanning = isScanning,
                            statusMessage = statusMessage,
                            equalizerAvailable = equalizerState.isAvailable,
                            equalizerEnabled = equalizerState.isAvailable && equalizerState.isEnabled,
                            crossfadeSettings = crossfadeSettings,
                            bpmAnalyzedCount = tracks.count { it.bpmAnalyzed },
                            isAnalyzingBpm = isAnalyzingBpm,
                            bpmAnalysisCompleted = bpmAnalysisCompleted,
                            bpmAnalysisTotal = bpmAnalysisTotal,
                            totalListeningTimeLabel = ListeningStatsHelper.formatListeningDuration(
                                listeningStatsOverview.allTimeWrapped.totalListenedMs
                            ),
                            totalPlaysCount = listeningStatsOverview.allTimeWrapped.totalPlays,
                            backupStatusMessage = backupStatusMessage,
                            isBackupBusy = isBackupBusy,
                            customAvatarFrameFiles = customAvatarFrameFiles,
                            avatarTransform = avatarTransform,
                            avatarSpeedMultiplier = avatarSpeedMultiplier,
                            avatarAnimationSets = avatarAnimationSets,
                            activeAvatarAnimationId = activeAvatarAnimationId,
                            avatarStatusMessage = avatarStatusMessage,
                            onClose = {
                                showSettingsScreen = false
                            },
                            onPickFolder = { folderPickerLauncher.launch(selectedFolderUri) },
                            onRefresh = {
                                selectedFolderUri?.let { loadTracksFromFolder(it, runIntegrityCheck = true) }
                            },
                            onOpenEqualizer = { showEqualizerScreen = true },
                            onOpenListeningStats = { showListeningStatsScreen = true },
                            onOpenAvatarSettings = { showAvatarSettingsScreen = true },
                            onOpenFeaturesGuide = { showFeaturesGuideScreen = true },
                            onReplayOnboarding = { showOnboardingOverlay = true },
                            onOpenGitHub = { openExternalUrl("https://github.com/stornviplay/cyns-echo") },
                            onOpenKofi = { openExternalUrl("https://ko-fi.com/storn95236") },
                            onExportBackup = {
                                exportBackupLauncher.launch(BackupHelper.suggestedBackupFileName())
                            },
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onPickCustomAvatarFrames = {
                                avatarFramesPickerLauncher.launch(arrayOf("image/png"))
                            },
                            onResetAvatarToDefault = {
                                flipbookAvatarStore.clearCustomFrames()
                                customAvatarFrameFiles = emptyList()
                                avatarStatusMessage = "Reset to built-in default avatar."
                                snackbarMessage = "Avatar reset to default"
                            },
                            onAvatarTransformChange = { newTransform ->
                                val clamped = FlipbookAvatarHelper.clampTransform(newTransform)
                                avatarTransform = clamped
                                flipbookAvatarStore.saveTransform(clamped)
                            },
                            onResetAvatarTransform = {
                                val defaultTransform = AvatarTransform()
                                avatarTransform = defaultTransform
                                flipbookAvatarStore.saveTransform(defaultTransform)
                            },
                            onAvatarSpeedMultiplierChange = { mult ->
                                val clamped = FlipbookAvatarHelper.clampSpeedMultiplier(mult)
                                avatarSpeedMultiplier = clamped
                                flipbookAvatarStore.saveSpeedMultiplier(clamped)
                            },
                            onSelectAvatarAnimation = { setId ->
                                flipbookAvatarStore.setActiveAnimationId(setId)
                                activeAvatarAnimationId = setId
                                customAvatarFrameFiles = flipbookAvatarStore.loadActiveCustomFrameFiles()
                                val picked = avatarAnimationSets.firstOrNull { it.id == setId }
                                avatarStatusMessage = picked?.let { "Active animation: ${it.name}" }
                            },
                            onDeleteAvatarAnimation = { setId ->
                                flipbookAvatarStore.deleteAnimationSet(setId)
                                avatarAnimationSets = flipbookAvatarStore.listAnimationSets()
                                activeAvatarAnimationId = flipbookAvatarStore.getActiveAnimationId()
                                customAvatarFrameFiles = flipbookAvatarStore.loadActiveCustomFrameFiles()
                                avatarStatusMessage = "Deleted custom animation."
                            },
                            onCrossfadeEnabledChange = { enabled ->
                                updateCrossfadeSettings(crossfadeSettings.copy(isEnabled = enabled))
                            },
                            onCrossfadeDurationChange = { seconds ->
                                updateCrossfadeSettings(
                                    crossfadeSettings.copy(
                                        durationSeconds = CrossfadeHelper.clampDurationSeconds(seconds)
                                    )
                                )
                            },
                            onAnalyzeRemainingBpm = { startBpmAnalysisForPendingTracks() },
                            onReanalyzeAllBpm = { reanalyzeAllTracksBpm() },
                            isCheckingIntegrity = isCheckingIntegrity,
                            integrityCheckedCount = integrityCheckedCount,
                            integrityTotalCount = integrityTotalCount,
                            corruptedFileIssues = corruptedFileIssues,
                            hasCompletedIntegrityScan = hasCompletedIntegrityScan,
                            onRunIntegrityScan = {
                                runFileIntegrityScan(tracks, showHealthySnackbar = true)
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showFeaturesGuideScreen,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        FeaturesGuideScreen(
                            onClose = { showFeaturesGuideScreen = false },
                            onReplayTour = { showOnboardingOverlay = true }
                        )
                    }

                    AnimatedVisibility(
                        visible = showOnboardingOverlay,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        OnboardingOverlay(
                            onFinish = {
                                onboardingStore.setCompletedOnboarding(true)
                                showOnboardingOverlay = false
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showAvatarSettingsScreen,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        AvatarSettingsScreen(
                            customAvatarFrameFiles = customAvatarFrameFiles,
                            avatarTransform = avatarTransform,
                            avatarSpeedMultiplier = avatarSpeedMultiplier,
                            avatarAnimationSets = avatarAnimationSets,
                            activeAvatarAnimationId = activeAvatarAnimationId,
                            avatarStatusMessage = avatarStatusMessage,
                            onClose = { showAvatarSettingsScreen = false },
                            onAvatarTransformChange = { newTransform ->
                                val clamped = FlipbookAvatarHelper.clampTransform(newTransform)
                                avatarTransform = clamped
                                flipbookAvatarStore.saveTransform(clamped)
                            },
                            onResetAvatarTransform = {
                                val defaultTransform = AvatarTransform()
                                avatarTransform = defaultTransform
                                flipbookAvatarStore.saveTransform(defaultTransform)
                            },
                            onAvatarSpeedMultiplierChange = { mult ->
                                val clamped = FlipbookAvatarHelper.clampSpeedMultiplier(mult)
                                avatarSpeedMultiplier = clamped
                                flipbookAvatarStore.saveSpeedMultiplier(clamped)
                            },
                            onSelectAvatarAnimation = { setId ->
                                flipbookAvatarStore.setActiveAnimationId(setId)
                                activeAvatarAnimationId = setId
                                customAvatarFrameFiles = flipbookAvatarStore.loadActiveCustomFrameFiles()
                                val picked = avatarAnimationSets.firstOrNull { it.id == setId }
                                avatarStatusMessage = picked?.let { "Active animation: ${it.name}" }
                            },
                            onDeleteAvatarAnimation = { setId ->
                                flipbookAvatarStore.deleteAnimationSet(setId)
                                avatarAnimationSets = flipbookAvatarStore.listAnimationSets()
                                activeAvatarAnimationId = flipbookAvatarStore.getActiveAnimationId()
                                customAvatarFrameFiles = flipbookAvatarStore.loadActiveCustomFrameFiles()
                                avatarStatusMessage = "Deleted custom animation."
                            },
                            onPickCustomAvatarFrames = {
                                avatarFramesPickerLauncher.launch(arrayOf("image/png"))
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showEqualizerScreen,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        EqualizerScreen(
                            equalizerState = equalizerState,
                            onClose = { showEqualizerScreen = false },
                            onToggleEnabled = { enabled -> setEqualizerEnabled(enabled) },
                            onSelectPreset = { presetIndex -> setEqualizerPreset(presetIndex) },
                            onBandLevelChange = { bandIndex, levelMb ->
                                setEqualizerBandLevel(bandIndex, levelMb)
                            },
                            onSetEditTrackMode = { editTrack -> sendEqualizerEditModeCommand(editTrack) },
                            onResetTrackOverride = { sendClearTrackEqOverrideCommand() }
                        )
                    }

                    AnimatedVisibility(
                        visible = showListeningStatsScreen,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        ListeningStatsScreen(
                            overview = listeningStatsOverview,
                            onClose = { showListeningStatsScreen = false },
                            onShareWrapped = { wrapped ->
                                val ok = WrappedCardRenderer.renderAndShare(this@MainActivity, wrapped)
                                if (!ok) {
                                    snackbarMessage = "Could not share Wrapped card."
                                }
                            },
                            onClearHistory = {
                                lifecycleScope.launch {
                                    withContext(Dispatchers.IO) {
                                        listeningStatsDao.clearAll()
                                    }
                                    snackbarMessage = "Listening stats cleared"
                                }
                            }
                        )
                    }

                    val restoreCandidate = pendingRestoreBackup
                    if (restoreCandidate != null) {
                        AlertDialog(
                            onDismissRequest = { pendingRestoreBackup = null },
                            title = { Text(text = "Restore Backup?") },
                            text = {
                                Text(
                                    text = "This will replace your current playlists, linked tracks, manual BPM overrides, and listening stats with:\n\n${BackupHelper.formatSummary(restoreCandidate)}"
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        val dataToRestore = restoreCandidate
                                        pendingRestoreBackup = null
                                        applyRestoredBackup(dataToRestore)
                                    }
                                ) {
                                    Text(text = "Restore")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { pendingRestoreBackup = null }) {
                                    Text(text = "Cancel")
                                }
                            }
                        )
                    }

                    val actionTrack = pendingTrackActionTarget
                    if (actionTrack != null) {
                        val playlistEntry = pendingPlaylistActionEntry
                        val matchingAlbum = alphabeticalAlbums.firstOrNull { it.albumName == actionTrack.album }
                        val matchingArtist = alphabeticalArtists.firstOrNull { it.artistName == actionTrack.artist }
                        TrackActionBottomSheet(
                            track = actionTrack,
                            onDismiss = {
                                pendingTrackActionTarget = null
                                pendingPlaylistActionEntry = null
                            },
                            onPlayNext = {
                                pendingTrackActionTarget = null
                                pendingPlaylistActionEntry = null
                                playNext(actionTrack)
                            },
                            onAddToQueue = {
                                pendingTrackActionTarget = null
                                pendingPlaylistActionEntry = null
                                addToQueue(actionTrack)
                            },
                            onAddToPlaylist = if (playlistEntry == null) {
                                {
                                    pendingTrackActionTarget = null
                                    pendingAddToPlaylistTrack = actionTrack
                                }
                            } else {
                                null
                            },
                            onRemoveFromPlaylist = if (playlistEntry != null) {
                                {
                                    pendingTrackActionTarget = null
                                    pendingPlaylistActionEntry = null
                                    removeEntryFromPlaylist(playlistEntry)
                                }
                            } else {
                                null
                            },
                            onGoToAlbum = if (matchingAlbum != null) {
                                {
                                    pendingTrackActionTarget = null
                                    pendingPlaylistActionEntry = null
                                    isNowPlayingExpanded = false
                                    showSettingsScreen = false
                                    showListeningStatsScreen = false
                                    selectedPlaylistId = null
                                    selectedArtistDetail = null
                                    selectedAlbumDetail = matchingAlbum
                                }
                            } else {
                                null
                            },
                            onGoToArtist = if (matchingArtist != null) {
                                {
                                    pendingTrackActionTarget = null
                                    pendingPlaylistActionEntry = null
                                    isNowPlayingExpanded = false
                                    showSettingsScreen = false
                                    showListeningStatsScreen = false
                                    selectedPlaylistId = null
                                    selectedAlbumDetail = null
                                    selectedArtistDetail = matchingArtist
                                }
                            } else {
                                null
                            },
                            onEditBpm = if (actionTrack.uri != null) {
                                {
                                    pendingTrackActionTarget = null
                                    pendingPlaylistActionEntry = null
                                    pendingEditBpmTrack = actionTrack
                                }
                            } else {
                                null
                            }
                        )
                    }

                    pendingEditBpmTrack?.let { editTrack ->
                        EditBpmDialog(
                            track = editTrack,
                            onDismiss = { pendingEditBpmTrack = null },
                            onSaveManualBpm = { newBpm ->
                                pendingEditBpmTrack = null
                                updateManualBpm(editTrack, newBpm)
                            },
                            onClearManualBpm = {
                                pendingEditBpmTrack = null
                                updateManualBpm(editTrack, null)
                            }
                        )
                    }

                    if (showCrossfadeDialog) {
                        CrossfadeSettingsDialog(
                            crossfadeSettings = crossfadeSettings,
                            onDismiss = { showCrossfadeDialog = false },
                            onEnabledChange = { enabled ->
                                updateCrossfadeSettings(crossfadeSettings.copy(isEnabled = enabled))
                            },
                            onDurationChange = { seconds ->
                                updateCrossfadeSettings(
                                    crossfadeSettings.copy(
                                        durationSeconds = CrossfadeHelper.clampDurationSeconds(seconds)
                                    )
                                )
                            }
                        )
                    }

                    if (showTempoChangerDialog && activeTrack != null) {
                        LiveTempoDialog(
                            track = activeTrack,
                            currentTrackId = currentTrackId,
                            tempoState = tempoState,
                            onDismiss = { showTempoChangerDialog = false },
                            onApplyCustomBpm = { baseBpm, customBpm ->
                                sendSetTrackTempoCommand(baseBpm, customBpm, true)
                            },
                            onResetToNormal = { sendClearTrackTempoCommand() },
                            onEditBaseBpm = {
                                if (activeTrack.uri != null) {
                                    pendingEditBpmTrack = activeTrack
                                }
                            }
                        )
                    }

                    if (showSleepTimerDialog) {
                        SleepTimerDialog(
                            sleepTimerState = sleepTimerState,
                            onDismiss = { showSleepTimerDialog = false },
                            onSelectMinutes = { minutes ->
                                showSleepTimerDialog = false
                                setSleepTimerMinutes(minutes)
                            },
                            onSelectEndOfTrack = {
                                showSleepTimerDialog = false
                                setSleepTimerEndOfTrack()
                            },
                            onCancelTimer = {
                                showSleepTimerDialog = false
                                cancelSleepTimer()
                            }
                        )
                    }
                    if (showCreatePlaylistDialog) {
                        CreatePlaylistDialog(
                            onDismiss = {
                                showCreatePlaylistDialog = false
                                pendingTrackAfterCreate = null
                            },
                            onCreate = { name ->
                                val trackToAdd = pendingTrackAfterCreate
                                showCreatePlaylistDialog = false
                                pendingTrackAfterCreate = null
                                createPlaylist(name, trackToAdd)
                            }
                        )
                    }

                    pendingAddToPlaylistTrack?.let { track ->
                        AddToPlaylistDialog(
                            track = track,
                            playlists = playlists,
                            onDismiss = { pendingAddToPlaylistTrack = null },
                            onSelectPlaylist = { playlist ->
                                pendingAddToPlaylistTrack = null
                                addTrackToPlaylist(playlist, track)
                            },
                            onCreateNewPlaylist = {
                                pendingTrackAfterCreate = track
                                pendingAddToPlaylistTrack = null
                                showCreatePlaylistDialog = true
                            }
                        )
                    }

                    pendingDeletePlaylist?.let { playlist ->
                        DeletePlaylistDialog(
                            playlistName = playlist.name,
                            onDismiss = { pendingDeletePlaylist = null },
                            onConfirm = {
                                pendingDeletePlaylist = null
                                deletePlaylist(playlist)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncStateFromController(controller)
                } catch (_: Exception) {
                    statusMessage = "Could not connect to background playback service."
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    override fun onStop() {
        mediaController?.removeListener(playerListener)
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onStop()
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            snackbarMessage = "Could not open link: $url"
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun buildFallbackTrack(mediaItem: MediaItem, durationMs: Long): AudioTrack {
        val meta = mediaItem.mediaMetadata
        return PlaybackQueueHelper.buildTrackFromMetadata(
            mediaId = mediaItem.mediaId,
            title = meta.title?.toString(),
            artist = meta.artist?.toString(),
            album = meta.albumTitle?.toString(),
            durationMs = durationMs,
            coverArtBytes = meta.artworkData
        )
    }

    private fun syncStateFromController(controller: MediaController) {
        val currentItem = controller.currentMediaItem
        currentTrackId = currentItem?.mediaId
        val dur = controller.duration
        currentDurationMs = if (dur > 0L) dur else 0L
        fallbackActiveTrack = currentItem?.let { buildFallbackTrack(it, currentDurationMs) }
        isPlaying = controller.isPlaying
        currentPositionMs = controller.currentPosition.coerceAtLeast(0L)
        shuffleEnabled = controller.shuffleModeEnabled
        repeatMode = controller.repeatMode
        refreshUpNextQueue(controller)
    }

    private fun refreshUpNextQueue(controller: MediaController) {
        val timeline = controller.currentTimeline
        val itemCount = controller.mediaItemCount
        val currentIndex = controller.currentMediaItemIndex
        if (timeline.isEmpty || itemCount <= 0 || currentIndex !in 0 until itemCount) {
            upNextEntries = emptyList()
            previousQueueEntries = emptyList()
            return
        }

        val indices = mutableListOf<Int>()
        var cursor = timeline.getNextWindowIndex(
            currentIndex,
            Player.REPEAT_MODE_OFF,
            controller.shuffleModeEnabled
        )
        while (cursor != C.INDEX_UNSET && indices.size < itemCount - 1) {
            indices.add(cursor)
            cursor = timeline.getNextWindowIndex(
                cursor,
                Player.REPEAT_MODE_OFF,
                controller.shuffleModeEnabled
            )
        }

        val prevIndices = mutableListOf<Int>()
        var prevCursor = timeline.getPreviousWindowIndex(
            currentIndex,
            Player.REPEAT_MODE_OFF,
            controller.shuffleModeEnabled
        )
        while (prevCursor != C.INDEX_UNSET && prevIndices.size < itemCount - 1) {
            prevIndices.add(prevCursor)
            prevCursor = timeline.getPreviousWindowIndex(
                prevCursor,
                Player.REPEAT_MODE_OFF,
                controller.shuffleModeEnabled
            )
        }
        prevIndices.reverse()

        fun toQueueEntry(index: Int): QueueEntry {
            val item = controller.getMediaItemAt(index)
            val matchedTrack = tracks.firstOrNull { (it.uri?.toString() ?: it.displayName) == item.mediaId }
            val displayTrack = matchedTrack ?: buildFallbackTrack(item, 0L)
            return QueueEntry(mediaItemIndex = index, track = displayTrack)
        }

        upNextEntries = indices.map(::toQueueEntry)
        previousQueueEntries = prevIndices.map(::toQueueEntry)
    }

    private fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0)
            }
            controller.play()
        }
    }

    private fun skipPrevious() {
        mediaController?.seekToPrevious()
    }

    private fun skipNext() {
        mediaController?.seekToNext()
    }

    private fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        controller.seekTo(clamped)
        currentPositionMs = clamped
    }

    private fun toggleShuffle() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount <= 1) return

        val nextShuffled = !shuffleEnabled
        val currentIndex = controller.currentMediaItemIndex.coerceAtLeast(0)
        val activeId = controller.currentMediaItem?.mediaId ?: currentTrackId

        // Manage shuffle directly in the queue so toggling never interrupts the current song
        // and always produces a fresh random order.
        if (controller.shuffleModeEnabled) {
            controller.shuffleModeEnabled = false
        }

        val activePlaylist = activePlaylistPlaybackId?.let { id ->
            playlists.firstOrNull { it.playlist.id == id }
        }

        // Remove all items after the currently playing track.
        for (i in (controller.mediaItemCount - 1) downTo (currentIndex + 1)) {
            controller.removeMediaItem(i)
        }

        if (activePlaylist != null) {
            val resolved = PlaylistHelper.resolveEntries(activePlaylist.entries, tracks)
            val upcoming = if (nextShuffled) {
                PlaybackQueueHelper.buildShuffledUpNextForPlaylist(resolved, activeId, Random(System.nanoTime()))
            } else {
                PlaybackQueueHelper.buildUnshuffledUpNextForPlaylist(resolved, activeId)
            }
            if (upcoming.isNotEmpty()) {
                controller.addMediaItems(currentIndex + 1, PlaybackQueueHelper.buildMediaItemsFromQueued(upcoming))
            }
        } else {
            val baseTracks = if (unshuffledQueueTracks.isNotEmpty()) {
                unshuffledQueueTracks
            } else {
                tracks
            }
            val upcoming = if (nextShuffled) {
                PlaybackQueueHelper.buildShuffledUpNextForTracks(baseTracks, activeId, Random(System.nanoTime()))
            } else {
                PlaybackQueueHelper.buildUnshuffledUpNextForTracks(baseTracks, activeId)
            }
            if (upcoming.isNotEmpty()) {
                controller.addMediaItems(currentIndex + 1, PlaybackQueueHelper.buildMediaItems(upcoming))
            }
        }

        shuffleEnabled = nextShuffled
        refreshUpNextQueue(controller)
    }

    private fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = TrackMetadataHelper.nextRepeatMode(controller.repeatMode)
    }

    private fun updateCrossfadeSettings(newSettings: CrossfadeSettings) {
        val normalized = newSettings.copy(
            durationSeconds = CrossfadeHelper.clampDurationSeconds(newSettings.durationSeconds)
        )
        crossfadeSettings = normalized
        crossfadeStore.save(normalized)
        val args = Bundle().apply {
            putBoolean(CrossfadeHelper.EXTRA_CROSSFADE_ENABLED, normalized.isEnabled)
            putInt(CrossfadeHelper.EXTRA_CROSSFADE_DURATION_SECONDS, normalized.durationSeconds)
        }
        mediaController?.sendCustomCommand(
            SessionCommand(CrossfadeHelper.ACTION_SET_CROSSFADE_CONFIG, Bundle.EMPTY),
            args
        )
    }

    private fun jumpToQueueIndex(mediaItemIndex: Int) {
        val controller = mediaController ?: return
        if (mediaItemIndex in 0 until controller.mediaItemCount) {
            controller.seekTo(mediaItemIndex, 0L)
            controller.play()
        }
    }

    private fun removeQueueIndex(mediaItemIndex: Int) {
        val controller = mediaController ?: return
        if (mediaItemIndex in 0 until controller.mediaItemCount &&
            mediaItemIndex != controller.currentMediaItemIndex
        ) {
            controller.removeMediaItem(mediaItemIndex)
            refreshUpNextQueue(controller)
        }
    }

    private fun moveQueueItem(fromMediaIndex: Int, toMediaIndex: Int) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (fromMediaIndex !in 0 until count || toMediaIndex !in 0 until count) return
        if (fromMediaIndex == toMediaIndex) return
        controller.moveMediaItem(fromMediaIndex, toMediaIndex)
        refreshUpNextQueue(controller)
    }

    private fun clearUpNext() {
        val controller = mediaController ?: return
        val currentIndex = controller.currentMediaItemIndex
        val indicesToRemove = upNextEntries
            .map { it.mediaItemIndex }
            .filter { it in 0 until controller.mediaItemCount && it != currentIndex }
            .sortedDescending()
        indicesToRemove.forEach { index ->
            controller.removeMediaItem(index)
        }
        refreshUpNextQueue(controller)
    }

    private fun playNext(track: AudioTrack) {
        val controller = mediaController ?: return
        val mediaItem = PlaybackQueueHelper.buildSingleMediaItem(track)
        if (controller.mediaItemCount == 0) {
            controller.setMediaItem(mediaItem)
            currentTrackId = mediaItem.mediaId
            fallbackActiveTrack = track
            controller.prepare()
            controller.play()
        } else {
            val insertIndex = PlaybackQueueHelper.playNextInsertIndex(
                itemCount = controller.mediaItemCount,
                currentIndex = controller.currentMediaItemIndex
            )
            controller.addMediaItem(insertIndex, mediaItem)
            refreshUpNextQueue(controller)
        }
        snackbarMessage = "Playing \"${track.title}\" next"
    }

    private fun addToQueue(track: AudioTrack) {
        val controller = mediaController ?: return
        val mediaItem = PlaybackQueueHelper.buildSingleMediaItem(track)
        if (controller.mediaItemCount == 0) {
            controller.setMediaItem(mediaItem)
            currentTrackId = mediaItem.mediaId
            fallbackActiveTrack = track
            controller.prepare()
            controller.play()
        } else {
            controller.addMediaItem(mediaItem)
            refreshUpNextQueue(controller)
        }
        snackbarMessage = "Added \"${track.title}\" to Up Next"
    }

    private fun loadTracksFromFolder(treeUri: Uri, runIntegrityCheck: Boolean = false) {
        isScanning = true
        statusMessage = null
        lifecycleScope.launch {
            val cachedTracks = withContext(Dispatchers.IO) {
                try {
                    AudioFileScanner.loadCachedTracks(treeUri, trackCacheDao)
                } catch (_: Exception) {
                    emptyList()
                }
            }
            if (cachedTracks.isNotEmpty() && tracks.isEmpty()) {
                tracks = cachedTracks
            }

            val result = withContext(Dispatchers.IO) {
                try {
                    val folderName = AudioFileScanner.getFolderDisplayName(this@MainActivity, treeUri)
                    val scanned = AudioFileScanner.scanAudioFilesIncremental(
                        this@MainActivity,
                        treeUri,
                        trackCacheDao
                    )
                    folderName to scanned
                } catch (_: Exception) {
                    null
                }
            }
            isScanning = false
            if (result == null) {
                if (tracks.isEmpty()) {
                    statusMessage = "Could not read the selected folder. Please pick your music folder again."
                }
            } else {
                selectedFolderName = result.first
                tracks = result.second
                mediaController?.let { refreshUpNextQueue(it) }
                startBpmAnalysisForPendingTracks()
                if (runIntegrityCheck) {
                    runFileIntegrityScan(result.second, showHealthySnackbar = false)
                }
            }
        }
    }

    private fun runFileIntegrityScan(
        tracksToScan: List<AudioTrack>,
        showHealthySnackbar: Boolean
    ) {
        if (isCheckingIntegrity || tracksToScan.isEmpty()) return
        isCheckingIntegrity = true
        integrityCheckedCount = 0
        integrityTotalCount = tracksToScan.size
        corruptedFileIssues = emptyList()
        lifecycleScope.launch(Dispatchers.IO) {
            val found = mutableListOf<CorruptedFileIssue>()
            tracksToScan.forEachIndexed { idx, track ->
                val uri = track.uri
                if (uri != null) {
                    val reason = try {
                        val stream = contentResolver.openInputStream(uri)
                        if (stream == null) {
                            "Could not open file"
                        } else {
                            stream.use { AudioIntegrityHelper.inspectStream(track.displayName, it) }
                        }
                    } catch (_: Throwable) {
                        "Unreadable audio file"
                    }
                    if (reason != null) {
                        found.add(CorruptedFileIssue(displayName = track.displayName, reason = reason))
                    }
                }
                if ((idx + 1) % 5 == 0 || idx == tracksToScan.lastIndex) {
                    val done = idx + 1
                    withContext(Dispatchers.Main) {
                        integrityCheckedCount = done
                    }
                }
            }
            withContext(Dispatchers.Main) {
                corruptedFileIssues = found
                hasCompletedIntegrityScan = true
                isCheckingIntegrity = false
                if (found.isNotEmpty()) {
                    snackbarMessage = "Integrity scan found ${found.size} suspicious file(s). See Settings."
                } else if (showHealthySnackbar) {
                    snackbarMessage = "All ${tracksToScan.size} audio files passed integrity check."
                }
            }
        }
    }

    private fun startBpmAnalysisForPendingTracks() {
        val pending = tracks.filter { !it.bpmAnalyzed && it.uri != null }
        if (pending.isEmpty()) {
            isAnalyzingBpm = false
            bpmAnalysisCompleted = 0
            bpmAnalysisTotal = 0
            return
        }

        bpmAnalysisJob?.cancel()
        isAnalyzingBpm = true
        bpmAnalysisCompleted = 0
        bpmAnalysisTotal = pending.size

        bpmAnalysisJob = lifecycleScope.launch(Dispatchers.Default) {
            var completed = 0
            for (track in pending) {
                if (!isActive) break
                val uri = track.uri ?: continue
                val uriStr = uri.toString()
                val detected = OnDeviceBpmAnalyzer.analyzeTrackBpm(this@MainActivity, uri)
                withContext(Dispatchers.IO) {
                    trackCacheDao.updateDetectedBpm(uriStr, detected, true)
                }
                completed++
                withContext(Dispatchers.Main) {
                    bpmAnalysisCompleted = completed
                    tracks = tracks.map { existing ->
                        if (existing.uri?.toString() == uriStr) {
                            existing.copy(detectedBpm = detected, bpmAnalyzed = true)
                        } else {
                            existing
                        }
                    }
                }
            }
            withContext(Dispatchers.Main) {
                isAnalyzingBpm = false
            }
        }
    }

    private fun reanalyzeAllTracksBpm() {
        val folderUri = selectedFolderUri ?: return
        bpmAnalysisJob?.cancel()
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                trackCacheDao.resetBpmAnalysis(folderUri.toString())
            }
            tracks = tracks.map { it.copy(detectedBpm = null, bpmAnalyzed = false) }
            startBpmAnalysisForPendingTracks()
        }
    }

    private fun updateManualBpm(track: AudioTrack, manualBpm: Int?) {
        val uriStr = track.uri?.toString() ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            trackCacheDao.updateManualBpm(uriStr, manualBpm)
            withContext(Dispatchers.Main) {
                tracks = tracks.map { existing ->
                    if (existing.uri?.toString() == uriStr) {
                        existing.copy(manualBpm = manualBpm)
                    } else {
                        existing
                    }
                }
                snackbarMessage = if (manualBpm != null) {
                    "Saved manual BPM ($manualBpm BPM) for \"${track.title}\""
                } else {
                    "Reset \"${track.title}\" to auto-detected BPM"
                }
            }
        }
    }

    private fun playQueuedTracks(
        startTrack: AudioTrack,
        queuedTracks: List<QueuedPlaylistTrack>,
        playlistId: Long? = null,
        disablePlayerShuffle: Boolean = false,
        markShuffled: Boolean = false
    ) {
        val controller = mediaController ?: return
        val targetId = startTrack.uri?.toString() ?: startTrack.displayName

        if (disablePlayerShuffle && controller.shuffleModeEnabled) {
            controller.shuffleModeEnabled = false
        }

        val trackIds = queuedTracks.map { it.track.uri?.toString() ?: it.track.displayName }
        val startIndex = PlaybackQueueHelper.findTrackIndexById(trackIds, targetId)
        val mediaItems = PlaybackQueueHelper.buildMediaItemsFromQueued(queuedTracks)

        if (startIndex >= 0 && mediaItems.isNotEmpty()) {
            controller.setMediaItems(mediaItems, startIndex, 0L)
        } else {
            controller.setMediaItem(PlaybackQueueHelper.buildSingleMediaItem(startTrack))
        }
        activePlaylistPlaybackId = playlistId
        unshuffledQueueTracks = emptyList()
        shuffleEnabled = markShuffled
        currentTrackId = targetId
        fallbackActiveTrack = startTrack
        statusMessage = null
        controller.prepare()
        controller.play()
        refreshUpNextQueue(controller)
    }

    private fun playTempoMood(mood: TempoMood) {
        val matching = LibraryHelper.filterTracksByTempoMood(tracks, mood)
        if (matching.isEmpty()) {
            snackbarMessage = "No ${mood.label} (${mood.rangeLabel}) songs found yet."
            return
        }
        val shuffled = matching.shuffled()
        playTrackFromList(shuffled.first(), shuffled)
        snackbarMessage = "Playing ${mood.label} mix (${shuffled.size} ${if (shuffled.size == 1) "song" else "songs"})"
    }

    private fun playTrackFromList(
        track: AudioTrack,
        queueTracks: List<AudioTrack>,
        playlistId: Long? = null
    ) {
        val controller = mediaController ?: return
        val targetId = track.uri?.toString() ?: track.displayName

        if (controller.currentMediaItem?.mediaId == targetId) {
            activePlaylistPlaybackId = playlistId
            togglePlayPause()
            return
        }

        if (controller.shuffleModeEnabled) {
            controller.shuffleModeEnabled = false
        }

        val trackIds = queueTracks.map { it.uri?.toString() ?: it.displayName }
        val startIndex = PlaybackQueueHelper.findTrackIndexById(trackIds, targetId)
        val mediaItems = PlaybackQueueHelper.buildMediaItems(queueTracks, startIndex)

        if (startIndex >= 0 && mediaItems.isNotEmpty()) {
            controller.setMediaItems(mediaItems, startIndex, 0L)
        } else {
            controller.setMediaItem(PlaybackQueueHelper.buildSingleMediaItem(track))
        }
        activePlaylistPlaybackId = playlistId
        unshuffledQueueTracks = queueTracks
        shuffleEnabled = false
        currentTrackId = targetId
        fallbackActiveTrack = track
        statusMessage = null
        controller.prepare()
        controller.play()
        refreshUpNextQueue(controller)
    }

    private fun createPlaylist(name: String, initialTrack: AudioTrack? = null) {
        val cleanName = PlaylistHelper.sanitizePlaylistName(name) ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            val newId = playlistDao.insertPlaylist(PlaylistEntity(name = cleanName))
            if (initialTrack != null) {
                val uriStr = initialTrack.uri?.toString() ?: initialTrack.displayName
                playlistDao.insertEntry(
                    PlaylistEntryEntity(
                        playlistId = newId,
                        trackUriString = uriStr,
                        displayName = initialTrack.displayName,
                        title = initialTrack.title,
                        artist = initialTrack.artist,
                        album = initialTrack.album,
                        position = 0,
                        linkToNext = false
                    )
                )
            }
            withContext(Dispatchers.Main) {
                snackbarMessage = if (initialTrack != null) {
                    "Created \"$cleanName\" and added \"${initialTrack.title}\""
                } else {
                    "Created playlist \"$cleanName\""
                }
            }
        }
    }

    private fun deletePlaylist(playlist: PlaylistEntity) {
        if (PlaylistHelper.isFavoritesPlaylist(playlist.name)) {
            snackbarMessage = "Favorites playlist cannot be deleted"
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            playlistDao.deletePlaylistById(playlist.id)
            withContext(Dispatchers.Main) {
                if (selectedPlaylistId == playlist.id) {
                    selectedPlaylistId = null
                }
                if (activePlaylistPlaybackId == playlist.id) {
                    mediaController?.let { controller ->
                        controller.stop()
                        controller.clearMediaItems()
                    }
                    activePlaylistPlaybackId = null
                    currentTrackId = null
                    fallbackActiveTrack = null
                    upNextEntries = emptyList()
                    isPlaying = false
                    isNowPlayingExpanded = false
                }
                snackbarMessage = "Deleted playlist \"${playlist.name}\""
            }
        }
    }

    private fun toggleFavoriteTrack(track: AudioTrack) {
        val uriStr = track.uri?.toString() ?: track.displayName
        lifecycleScope.launch(Dispatchers.IO) {
            val currentPlaylists = playlists
            var fav = currentPlaylists.firstOrNull { PlaylistHelper.isFavoritesPlaylist(it.playlist.name) }
            val favId = if (fav != null) {
                fav.playlist.id
            } else {
                playlistDao.insertPlaylist(PlaylistEntity(name = PlaylistHelper.FAVORITES_PLAYLIST_NAME))
            }
            val existingEntry = fav?.entries?.firstOrNull { it.trackUriString == uriStr }
            if (existingEntry != null) {
                val updated = PlaylistHelper.removeEntryAndNormalize(fav!!.entries, existingEntry.id)
                playlistDao.deleteEntryById(existingEntry.id)
                if (updated.isNotEmpty()) {
                    playlistDao.updateEntries(updated)
                }
                withContext(Dispatchers.Main) {
                    snackbarMessage = "Removed \"${track.title}\" from Favorites"
                }
            } else {
                val nextPosition = playlistDao.getNextPosition(favId)
                playlistDao.insertEntry(
                    PlaylistEntryEntity(
                        playlistId = favId,
                        trackUriString = uriStr,
                        displayName = track.displayName,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        position = nextPosition,
                        linkToNext = false
                    )
                )
                withContext(Dispatchers.Main) {
                    snackbarMessage = "Added \"${track.title}\" to Favorites"
                }
            }
        }
    }

    private fun addTrackToPlaylist(playlist: PlaylistEntity, track: AudioTrack) {
        val uriStr = track.uri?.toString() ?: track.displayName
        lifecycleScope.launch(Dispatchers.IO) {
            val nextPosition = playlistDao.getNextPosition(playlist.id)
            playlistDao.insertEntry(
                PlaylistEntryEntity(
                    playlistId = playlist.id,
                    trackUriString = uriStr,
                    displayName = track.displayName,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    position = nextPosition,
                    linkToNext = false
                )
            )
            withContext(Dispatchers.Main) {
                snackbarMessage = "Added \"${track.title}\" to \"${playlist.name}\""
            }
        }
    }

    private fun removeEntryFromPlaylist(entry: PlaylistEntryEntity) {
        lifecycleScope.launch(Dispatchers.IO) {
            val currentEntries = playlistDao.getEntriesForPlaylist(entry.playlistId)
            val remaining = PlaylistHelper.removeEntryAndNormalize(currentEntries, entry.id)
            playlistDao.deleteEntryById(entry.id)
            if (remaining.isNotEmpty()) {
                playlistDao.updateEntries(remaining)
            }
            withContext(Dispatchers.Main) {
                snackbarMessage = "Removed \"${entry.title}\" from playlist"
            }
        }
    }

    private fun reorderPlaylistEntries(playlistId: Long, fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        lifecycleScope.launch(Dispatchers.IO) {
            val currentEntries = playlistDao.getEntriesForPlaylist(playlistId)
            val updated = PlaylistHelper.reorderEntries(currentEntries, fromIndex, toIndex)
            if (updated.isNotEmpty()) {
                playlistDao.updateEntries(updated)
            }
        }
    }

    private fun linkPlaylistTrackToNext(playlistId: Long, index: Int) {
        lifecycleScope.launch(Dispatchers.IO) {
            val currentEntries = playlistDao.getEntriesForPlaylist(playlistId)
            val updated = PlaylistHelper.linkTrackToNext(currentEntries, index)
            if (updated.isNotEmpty()) {
                playlistDao.updateEntries(updated)
            }
        }
    }

    private fun unlinkPlaylistTrackFromNext(playlistId: Long, index: Int) {
        lifecycleScope.launch(Dispatchers.IO) {
            val currentEntries = playlistDao.getEntriesForPlaylist(playlistId)
            val updated = PlaylistHelper.unlinkTrackFromNext(currentEntries, index)
            if (updated.isNotEmpty()) {
                playlistDao.updateEntries(updated)
            }
        }
    }

    private fun setSleepTimerMinutes(minutes: Int) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putInt(SleepTimerHelper.EXTRA_MINUTES, minutes)
        }
        controller.sendCustomCommand(
            SessionCommand(SleepTimerHelper.ACTION_SET_SLEEP_TIMER_MINUTES, Bundle.EMPTY),
            args
        )
        snackbarMessage = "Sleep timer set for $minutes minutes"
    }

    private fun setSleepTimerEndOfTrack() {
        val controller = mediaController ?: return
        controller.sendCustomCommand(
            SessionCommand(SleepTimerHelper.ACTION_SET_SLEEP_TIMER_END_OF_TRACK, Bundle.EMPTY),
            Bundle.EMPTY
        )
        snackbarMessage = "Sleep timer set for end of current track"
    }

    private fun cancelSleepTimer() {
        val controller = mediaController ?: return
        controller.sendCustomCommand(
            SessionCommand(SleepTimerHelper.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY),
            Bundle.EMPTY
        )
        snackbarMessage = "Sleep timer canceled"
    }

    private fun setEqualizerEnabled(enabled: Boolean) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putBoolean(EqualizerHelper.EXTRA_EQ_ENABLED, enabled)
        }
        controller.sendCustomCommand(
            SessionCommand(EqualizerHelper.ACTION_SET_EQ_ENABLED, Bundle.EMPTY),
            args
        )
    }

    private fun setEqualizerPreset(presetIndex: Int) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putInt(EqualizerHelper.EXTRA_EQ_PRESET_INDEX, presetIndex)
        }
        controller.sendCustomCommand(
            SessionCommand(EqualizerHelper.ACTION_SET_EQ_PRESET, Bundle.EMPTY),
            args
        )
    }

    private fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putInt(EqualizerHelper.EXTRA_EQ_BAND_INDEX, bandIndex)
            putInt(EqualizerHelper.EXTRA_EQ_BAND_LEVEL_MB, levelMb)
        }
        controller.sendCustomCommand(
            SessionCommand(EqualizerHelper.ACTION_SET_EQ_BAND_LEVEL, Bundle.EMPTY),
            args
        )
    }

    private fun sendEqualizerEditModeCommand(editTrackMode: Boolean) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putBoolean(EqualizerHelper.EXTRA_EQ_EDIT_TRACK_MODE, editTrackMode)
        }
        controller.sendCustomCommand(
            SessionCommand(EqualizerHelper.ACTION_SET_EQ_EDIT_MODE, Bundle.EMPTY),
            args
        )
    }

    private fun sendClearTrackEqOverrideCommand() {
        val controller = mediaController ?: return
        controller.sendCustomCommand(
            SessionCommand(EqualizerHelper.ACTION_CLEAR_TRACK_EQ_OVERRIDE, Bundle.EMPTY),
            Bundle.EMPTY
        )
    }

    private fun sendSetTrackTempoCommand(baseBpm: Int, customBpm: Int, enabled: Boolean) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putInt(TempoChangerHelper.EXTRA_BASE_BPM, baseBpm)
            putInt(TempoChangerHelper.EXTRA_CUSTOM_BPM, customBpm)
            putBoolean(TempoChangerHelper.EXTRA_CUSTOM_ENABLED, enabled)
        }
        controller.sendCustomCommand(
            SessionCommand(TempoChangerHelper.ACTION_SET_TRACK_TEMPO, Bundle.EMPTY),
            args
        )
    }

    private fun sendToggleTrackTempoCommand() {
        val controller = mediaController ?: return
        controller.sendCustomCommand(
            SessionCommand(TempoChangerHelper.ACTION_TOGGLE_TRACK_TEMPO, Bundle.EMPTY),
            Bundle.EMPTY
        )
    }

    private fun sendClearTrackTempoCommand() {
        val controller = mediaController ?: return
        controller.sendCustomCommand(
            SessionCommand(TempoChangerHelper.ACTION_CLEAR_TRACK_TEMPO, Bundle.EMPTY),
            Bundle.EMPTY
        )
    }

    private fun exportBackupToUri(uri: Uri) {
        if (isBackupBusy) return
        isBackupBusy = true
        backupStatusMessage = "Exporting backup..."
        lifecycleScope.launch {
            val resultMessage = withContext(Dispatchers.IO) {
                try {
                    val db = NanoDatabase.getInstance(applicationContext)
                    val allPlaylists = playlistDao.getAllPlaylistsWithEntries()
                    val manualBpms = trackCacheDao.getTracksWithManualBpm()
                    val allEvents = listeningStatsDao.getAllEvents()
                    val allEqOverrides = db.trackEqOverrideDao().getAll()
                    val allTempoOverrides = db.trackTempoOverrideDao().getAll()

                    val backupData = NanoBackupData(
                        schemaVersion = BackupHelper.CURRENT_SCHEMA_VERSION,
                        exportedAtMs = System.currentTimeMillis(),
                        playlists = allPlaylists.map { pwe ->
                            BackupPlaylist(
                                name = pwe.playlist.name,
                                createdAtMs = pwe.playlist.createdAtMs,
                                entries = pwe.entries
                                    .sortedWith(compareBy<PlaylistEntryEntity> { it.position }.thenBy { it.addedAtMs }.thenBy { it.id })
                                    .map { entry ->
                                        BackupPlaylistEntry(
                                            trackUriString = entry.trackUriString,
                                            displayName = entry.displayName,
                                            title = entry.title,
                                            artist = entry.artist,
                                            album = entry.album,
                                            addedAtMs = entry.addedAtMs,
                                            position = entry.position,
                                            linkToNext = entry.linkToNext
                                        )
                                    }
                            )
                        },
                        manualBpmOverrides = manualBpms.mapNotNull { track ->
                            track.manualBpm?.let { bpm ->
                                BackupManualBpm(trackUriString = track.uriString, manualBpm = bpm)
                            }
                        },
                        listeningEvents = allEvents.map { ev ->
                            BackupListeningEvent(
                                trackUriString = ev.trackUriString,
                                title = ev.title,
                                artist = ev.artist,
                                album = ev.album,
                                listenedMs = ev.listenedMs,
                                playedAtMs = ev.playedAtMs,
                                countedAsPlay = ev.countedAsPlay
                            )
                        },
                        trackEqOverrides = allEqOverrides.map { eq ->
                            BackupTrackEqOverride(
                                trackUriString = eq.trackUriString,
                                isEnabled = eq.isEnabled,
                                selectedPresetIndex = eq.selectedPresetIndex,
                                customBandLevelsSerialized = eq.customBandLevelsSerialized
                            )
                        },
                        trackTempoOverrides = allTempoOverrides.map { tempo ->
                            BackupTrackTempoOverride(
                                trackUriString = tempo.trackUriString,
                                baseBpm = tempo.baseBpm,
                                customBpm = tempo.customBpm,
                                isEnabled = tempo.isEnabled
                            )
                        }
                    )

                    val json = BackupHelper.toJson(backupData)
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: return@withContext "Could not open the selected file for writing."

                    "Backup exported (${BackupHelper.formatSummary(backupData)})."
                } catch (e: Throwable) {
                    "Backup export failed: ${e.message ?: "unexpected error"}."
                }
            }
            backupStatusMessage = resultMessage
            isBackupBusy = false
        }
    }

    private fun readAndValidateBackupUri(uri: Uri) {
        if (isBackupBusy) return
        isBackupBusy = true
        backupStatusMessage = "Reading backup file..."
        lifecycleScope.launch {
            val parseResult = withContext(Dispatchers.IO) {
                try {
                    val rawJson = contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: return@withContext BackupParseResult.Error("Could not open the selected file.")
                    BackupHelper.parseBackupJson(rawJson)
                } catch (e: Throwable) {
                    BackupParseResult.Error("Could not read backup file: ${e.message ?: "unexpected error"}.")
                }
            }
            isBackupBusy = false
            when (parseResult) {
                is BackupParseResult.Success -> {
                    backupStatusMessage = null
                    pendingRestoreBackup = parseResult.data
                }
                is BackupParseResult.Error -> {
                    backupStatusMessage = parseResult.message
                }
            }
        }
    }

    private fun applyRestoredBackup(data: NanoBackupData) {
        if (isBackupBusy) return
        isBackupBusy = true
        backupStatusMessage = "Restoring backup..."
        lifecycleScope.launch {
            val errorMsg = withContext(Dispatchers.IO) {
                try {
                    val db = NanoDatabase.getInstance(applicationContext)
                    db.withTransaction {
                        playlistDao.clearAllPlaylists()
                        for (playlist in data.playlists) {
                            val newPlaylistId = playlistDao.insertPlaylist(
                                PlaylistEntity(
                                    name = playlist.name,
                                    createdAtMs = playlist.createdAtMs
                                )
                            )
                            playlist.entries.forEachIndexed { idx, entry ->
                                playlistDao.insertEntry(
                                    PlaylistEntryEntity(
                                        playlistId = newPlaylistId,
                                        trackUriString = entry.trackUriString,
                                        displayName = entry.displayName,
                                        title = entry.title,
                                        artist = entry.artist,
                                        album = entry.album,
                                        addedAtMs = entry.addedAtMs,
                                        position = if (entry.position >= 0) entry.position else idx,
                                        linkToNext = entry.linkToNext
                                    )
                                )
                            }
                        }

                        trackCacheDao.clearAllManualBpms()
                        for (bpmOverride in data.manualBpmOverrides) {
                            trackCacheDao.updateManualBpm(
                                uriString = bpmOverride.trackUriString,
                                manualBpm = bpmOverride.manualBpm
                            )
                        }

                        listeningStatsDao.clearAll()
                        if (data.listeningEvents.isNotEmpty()) {
                            listeningStatsDao.insertEvents(
                                data.listeningEvents.map { ev ->
                                    ListeningEventEntity(
                                        trackUriString = ev.trackUriString,
                                        title = ev.title,
                                        artist = ev.artist,
                                        album = ev.album,
                                        listenedMs = ev.listenedMs,
                                        playedAtMs = ev.playedAtMs,
                                        countedAsPlay = ev.countedAsPlay
                                    )
                                }
                            )
                        }

                        db.trackEqOverrideDao().clearAll()
                        for (eq in data.trackEqOverrides) {
                            db.trackEqOverrideDao().upsert(
                                TrackEqOverrideEntity(
                                    trackUriString = eq.trackUriString,
                                    isEnabled = eq.isEnabled,
                                    selectedPresetIndex = eq.selectedPresetIndex,
                                    customBandLevelsSerialized = eq.customBandLevelsSerialized
                                )
                            )
                        }

                        db.trackTempoOverrideDao().clearAll()
                        for (tempo in data.trackTempoOverrides) {
                            db.trackTempoOverrideDao().upsert(
                                TrackTempoOverrideEntity(
                                    trackUriString = tempo.trackUriString,
                                    baseBpm = tempo.baseBpm,
                                    customBpm = tempo.customBpm,
                                    isEnabled = tempo.isEnabled
                                )
                            )
                        }
                    }
                    null
                } catch (e: Throwable) {
                    "Restore failed: ${e.message ?: "unexpected error"}."
                }
            }

            if (errorMsg == null) {
                val manualMap = data.manualBpmOverrides.associate { it.trackUriString to it.manualBpm }
                tracks = tracks.map { track ->
                    val uriKey = track.uri?.toString()
                    val restoredBpm = if (uriKey != null) manualMap[uriKey] else null
                    track.copy(manualBpm = restoredBpm)
                }
                backupStatusMessage = "Backup restored (${BackupHelper.formatSummary(data)})."
            } else {
                backupStatusMessage = errorMsg
            }
            isBackupBusy = false
        }
    }
}
