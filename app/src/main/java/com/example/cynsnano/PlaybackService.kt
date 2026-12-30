package com.example.cynsnano

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var activePlayer: ExoPlayer
    private lateinit var incomingPlayer: ExoPlayer
    private lateinit var musicAudioAttributes: AudioAttributes

    private lateinit var equalizerStore: EqualizerStore
    private lateinit var crossfadeStore: CrossfadeStore
    private var crossfadeSettings: CrossfadeSettings = CrossfadeSettings()

    private var equalizer: Equalizer? = null
    private var incomingEqualizer: Equalizer? = null
    private var attachedAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var activeDeviceKey: String = EqualizerHelper.DEVICE_KEY_SPEAKER
    private var activeDeviceLabel: String = "Phone Speaker"
    private var activeTrackMediaId: String? = null
    private var activeTrackTitle: String? = null
    private var activeTrackEqOverride: SavedEqualizerSettings? = null
    private var isEditingTrackOverride: Boolean = false
    private var audioManager: AudioManager? = null
    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshActiveAudioDevice()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshActiveAudioDevice()
        }
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private var sleepTimerMode: SleepTimerMode = SleepTimerMode.OFF
    private var sleepTimerTargetElapsedMs: Long = 0L

    private var isCrossfading: Boolean = false
    private var crossfadeStartElapsedMs: Long = 0L
    private var crossfadeDurationMs: Long = 0L

    private val statsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class ActiveListeningSession(
        val trackUriString: String,
        val title: String,
        val artist: String,
        val album: String,
        var trackDurationMs: Long,
        var accumulatedPlayMs: Long = 0L,
        var playResumedElapsedMs: Long? = null
    )

    private var activeListeningSession: ActiveListeningSession? = null

    private val sleepTimerTicker = object : Runnable {
        override fun run() {
            if (sleepTimerMode != SleepTimerMode.COUNTDOWN) return
            val remainingMs = SleepTimerHelper.computeRemainingMs(
                targetElapsedMs = sleepTimerTargetElapsedMs,
                nowElapsedMs = SystemClock.elapsedRealtime()
            )
            if (remainingMs <= 0L) {
                cancelCrossfade()
                mediaSession?.player?.pause()
                cancelSleepTimer()
            } else {
                SleepTimerStateHolder.update(
                    SleepTimerState(
                        mode = SleepTimerMode.COUNTDOWN,
                        remainingMs = remainingMs,
                        targetElapsedMs = sleepTimerTargetElapsedMs
                    )
                )
                mainHandler.postDelayed(this, minOf(1000L, remainingMs))
            }
        }
    }

    private val crossfadeMonitorTicker = object : Runnable {
        override fun run() {
            if (!::activePlayer.isInitialized) return
            if (!crossfadeSettings.isEnabled || isCrossfading || !activePlayer.isPlaying) {
                return
            }

            val repeatOneEnabled = activePlayer.repeatMode == Player.REPEAT_MODE_ONE
            val targetIndex = if (repeatOneEnabled) {
                activePlayer.currentMediaItemIndex
            } else {
                activePlayer.nextMediaItemIndex
            }
            val hasNextTrack = targetIndex != C.INDEX_UNSET && targetIndex in 0 until activePlayer.mediaItemCount
            val durationMs = activePlayer.duration
            val positionMs = activePlayer.currentPosition

            val shouldStart = CrossfadeHelper.shouldStartCrossfade(
                settings = crossfadeSettings,
                hasNextTrack = hasNextTrack,
                repeatOneEnabled = repeatOneEnabled,
                sleepTimerEndOfTrack = sleepTimerMode == SleepTimerMode.END_OF_TRACK,
                trackDurationMs = durationMs,
                currentPositionMs = positionMs
            )

            if (shouldStart && hasNextTrack) {
                val effectiveMs = CrossfadeHelper.effectiveDurationMs(crossfadeSettings, durationMs)
                val safeRemainingMs = (durationMs - positionMs - CROSSFADE_END_SAFETY_MARGIN_MS)
                    .coerceAtLeast(CrossfadeHelper.MIN_EFFECTIVE_FADE_MS)
                val fadeMs = minOf(effectiveMs, safeRemainingMs)
                if (fadeMs >= CrossfadeHelper.MIN_EFFECTIVE_FADE_MS) {
                    startCrossfade(targetIndex, fadeMs)
                    return
                }
            }

            mainHandler.postDelayed(this, CROSSFADE_MONITOR_INTERVAL_MS)
        }
    }

    private val crossfadeStepTicker = object : Runnable {
        override fun run() {
            if (!isCrossfading || !::activePlayer.isInitialized || !::incomingPlayer.isInitialized) {
                return
            }
            if (!activePlayer.isPlaying) {
                cancelCrossfade()
                return
            }

            val elapsedMs = (SystemClock.elapsedRealtime() - crossfadeStartElapsedMs).coerceAtLeast(0L)
            val progress = if (crossfadeDurationMs > 0L) {
                (elapsedMs.toFloat() / crossfadeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                1f
            }

            val (outVolume, inVolume) = CrossfadeHelper.computeFadeVolumes(progress)
            activePlayer.volume = outVolume
            incomingPlayer.volume = inVolume

            if (progress >= 1f) {
                completeCrossfadeSwap()
            } else {
                mainHandler.postDelayed(this, CROSSFADE_STEP_INTERVAL_MS)
            }
        }
    }

    private val servicePlayerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (isCrossfading) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    completeCrossfadeSwap()
                    return
                } else {
                    cancelCrossfade()
                }
            }
            flushActiveListeningSession()
            if (mediaItem != null) {
                startActiveListeningSession(
                    mediaItem = mediaItem,
                    durationMs = activePlayer.duration,
                    isCurrentlyPlaying = activePlayer.isPlaying
                )
                onActiveTrackChangedForEq(
                    mediaId = mediaItem.mediaId,
                    title = mediaItem.mediaMetadata.title?.toString()
                )
                onActiveTrackChangedForTempo(mediaId = mediaItem.mediaId)
            } else {
                AudioFormatStateHolder.reset()
                onActiveTrackChangedForEq(mediaId = null, title = null)
                onActiveTrackChangedForTempo(mediaId = null)
            }
            if (sleepTimerMode == SleepTimerMode.END_OF_TRACK &&
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
            ) {
                mediaSession?.player?.pause()
                cancelSleepTimer()
            }
            scheduleCrossfadeMonitor()
        }

        override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
            val audioFormat = tracks.groups
                .firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
                ?.takeIf { it.length > 0 }
                ?.getTrackFormat(0)
            val fallbackName = activePlayer.currentMediaItem?.mediaId
            val badge = if (audioFormat != null) {
                val effectiveBitrate = when {
                    audioFormat.bitrate > 0 -> audioFormat.bitrate
                    audioFormat.averageBitrate > 0 -> audioFormat.averageBitrate
                    else -> -1
                }
                AudioFormatHelper.formatBadge(
                    mimeType = audioFormat.sampleMimeType ?: audioFormat.containerMimeType,
                    sampleRateHz = audioFormat.sampleRate,
                    bitrateBps = effectiveBitrate,
                    pcmBitDepth = AudioFormatHelper.pcmEncodingToBitDepth(audioFormat.pcmEncoding),
                    fileNameFallback = fallbackName
                )
            } else {
                AudioFormatHelper.formatBadge(
                    mimeType = null,
                    sampleRateHz = -1,
                    bitrateBps = -1,
                    pcmBitDepth = null,
                    fileNameFallback = fallbackName
                )
            }
            AudioFormatStateHolder.update(badge)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (isCrossfading &&
                (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT ||
                    reason == Player.DISCONTINUITY_REASON_SKIP ||
                    reason == Player.DISCONTINUITY_REASON_REMOVE)
            ) {
                cancelCrossfade()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                val current = activeListeningSession
                if (current == null) {
                    activePlayer.currentMediaItem?.let { item ->
                        startActiveListeningSession(
                            mediaItem = item,
                            durationMs = activePlayer.duration,
                            isCurrentlyPlaying = true
                        )
                    }
                } else {
                    resumeActiveListeningSession()
                }
            } else {
                pauseActiveListeningSession()
            }
            if (!isPlaying && isCrossfading) {
                cancelCrossfade()
            } else if (isPlaying) {
                scheduleCrossfadeMonitor()
            } else {
                mainHandler.removeCallbacks(crossfadeMonitorTicker)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                val duration = activePlayer.duration
                if (duration > 0L) {
                    activeListeningSession?.let { session ->
                        if (session.trackDurationMs <= 0L) {
                            session.trackDurationMs = duration
                        }
                    }
                }
            } else if (playbackState == Player.STATE_ENDED) {
                if (isCrossfading) {
                    completeCrossfadeSwap()
                    return
                }
                flushActiveListeningSession()
            } else if (playbackState == Player.STATE_IDLE) {
                if (isCrossfading) {
                    cancelCrossfade()
                }
                flushActiveListeningSession()
            }
            if (sleepTimerMode == SleepTimerMode.END_OF_TRACK && playbackState == Player.STATE_ENDED) {
                mediaSession?.player?.pause()
                cancelSleepTimer()
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            attachEqualizerIfNeeded(audioSessionId)
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(SessionCommand(SleepTimerHelper.ACTION_SET_SLEEP_TIMER_MINUTES, Bundle.EMPTY))
                .add(SessionCommand(SleepTimerHelper.ACTION_SET_SLEEP_TIMER_END_OF_TRACK, Bundle.EMPTY))
                .add(SessionCommand(SleepTimerHelper.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(EqualizerHelper.ACTION_SET_EQ_ENABLED, Bundle.EMPTY))
                .add(SessionCommand(EqualizerHelper.ACTION_SET_EQ_PRESET, Bundle.EMPTY))
                .add(SessionCommand(EqualizerHelper.ACTION_SET_EQ_BAND_LEVEL, Bundle.EMPTY))
                .add(SessionCommand(EqualizerHelper.ACTION_SET_EQ_EDIT_MODE, Bundle.EMPTY))
                .add(SessionCommand(EqualizerHelper.ACTION_CLEAR_TRACK_EQ_OVERRIDE, Bundle.EMPTY))
                .add(SessionCommand(TempoChangerHelper.ACTION_SET_TRACK_TEMPO, Bundle.EMPTY))
                .add(SessionCommand(TempoChangerHelper.ACTION_TOGGLE_TRACK_TEMPO, Bundle.EMPTY))
                .add(SessionCommand(TempoChangerHelper.ACTION_CLEAR_TRACK_TEMPO, Bundle.EMPTY))
                .add(SessionCommand(CrossfadeHelper.ACTION_SET_CROSSFADE_CONFIG, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.accept(
                sessionCommands,
                MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
            )
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                SleepTimerHelper.ACTION_SET_SLEEP_TIMER_MINUTES -> {
                    val minutes = args.getInt(SleepTimerHelper.EXTRA_MINUTES, 0)
                    startCountdownSleepTimer(minutes)
                }
                SleepTimerHelper.ACTION_SET_SLEEP_TIMER_END_OF_TRACK -> {
                    startEndOfTrackSleepTimer()
                }
                SleepTimerHelper.ACTION_CANCEL_SLEEP_TIMER -> {
                    cancelSleepTimer()
                }
                EqualizerHelper.ACTION_SET_EQ_ENABLED -> {
                    val enabled = args.getBoolean(EqualizerHelper.EXTRA_EQ_ENABLED, false)
                    applyEqualizerEnabled(enabled)
                }
                EqualizerHelper.ACTION_SET_EQ_PRESET -> {
                    val presetIndex = args.getInt(
                        EqualizerHelper.EXTRA_EQ_PRESET_INDEX,
                        EqualizerState.PRESET_CUSTOM
                    )
                    applyEqualizerPreset(presetIndex)
                }
                EqualizerHelper.ACTION_SET_EQ_BAND_LEVEL -> {
                    val bandIndex = args.getInt(EqualizerHelper.EXTRA_EQ_BAND_INDEX, -1)
                    val levelMb = args.getInt(EqualizerHelper.EXTRA_EQ_BAND_LEVEL_MB, 0)
                    applyEqualizerBandLevel(bandIndex, levelMb)
                }
                EqualizerHelper.ACTION_SET_EQ_EDIT_MODE -> {
                    val editTrack = args.getBoolean(EqualizerHelper.EXTRA_EQ_EDIT_TRACK_MODE, false)
                    setEqualizerEditMode(editTrack)
                }
                EqualizerHelper.ACTION_CLEAR_TRACK_EQ_OVERRIDE -> {
                    clearActiveTrackEqOverride()
                }
                TempoChangerHelper.ACTION_SET_TRACK_TEMPO -> {
                    val baseBpm = args.getInt(TempoChangerHelper.EXTRA_BASE_BPM, 120)
                    val customBpm = args.getInt(TempoChangerHelper.EXTRA_CUSTOM_BPM, baseBpm)
                    val enabled = args.getBoolean(TempoChangerHelper.EXTRA_CUSTOM_ENABLED, true)
                    applyTrackTempo(baseBpm, customBpm, enabled)
                }
                TempoChangerHelper.ACTION_TOGGLE_TRACK_TEMPO -> {
                    toggleActiveTrackTempo()
                }
                TempoChangerHelper.ACTION_CLEAR_TRACK_TEMPO -> {
                    clearActiveTrackTempo()
                }
                CrossfadeHelper.ACTION_SET_CROSSFADE_CONFIG -> {
                    val enabled = args.getBoolean(CrossfadeHelper.EXTRA_CROSSFADE_ENABLED, false)
                    val durationSeconds = args.getInt(
                        CrossfadeHelper.EXTRA_CROSSFADE_DURATION_SECONDS,
                        CrossfadeHelper.DEFAULT_DURATION_SECONDS
                    )
                    applyCrossfadeSettings(
                        CrossfadeSettings(
                            isEnabled = enabled,
                            durationSeconds = CrossfadeHelper.clampDurationSeconds(durationSeconds)
                        )
                    )
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onCreate() {
        super.onCreate()
        equalizerStore = EqualizerStore(this)
        crossfadeStore = CrossfadeStore(this)
        crossfadeSettings = crossfadeStore.load()

        musicAudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        activePlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(musicAudioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        activePlayer.addListener(servicePlayerListener)

        incomingPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(musicAudioAttributes, /* handleAudioFocus= */ false)
            .setHandleAudioBecomingNoisy(false)
            .build()

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, activePlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .build()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        refreshActiveAudioDevice()
        attachEqualizerIfNeeded(activePlayer.audioSessionId)
    }

    private fun applyCrossfadeSettings(settings: CrossfadeSettings) {
        crossfadeSettings = settings
        crossfadeStore.save(settings)
        if (!settings.isEnabled) {
            cancelCrossfade()
            mainHandler.removeCallbacks(crossfadeMonitorTicker)
        } else {
            scheduleCrossfadeMonitor()
        }
    }

    private fun scheduleCrossfadeMonitor() {
        mainHandler.removeCallbacks(crossfadeMonitorTicker)
        if (!::activePlayer.isInitialized) return
        if (crossfadeSettings.isEnabled && !isCrossfading && activePlayer.isPlaying) {
            mainHandler.postDelayed(crossfadeMonitorTicker, CROSSFADE_MONITOR_INTERVAL_MS)
        }
    }

    private fun startCrossfade(nextIndex: Int, fadeDurationMs: Long) {
        if (isCrossfading || !::activePlayer.isInitialized || !::incomingPlayer.isInitialized) return
        val itemCount = activePlayer.mediaItemCount
        if (nextIndex !in 0 until itemCount) return

        val queueItems = (0 until itemCount).map { activePlayer.getMediaItemAt(it) }
        mainHandler.removeCallbacks(crossfadeMonitorTicker)

        incomingPlayer.stop()
        incomingPlayer.clearMediaItems()
        incomingPlayer.repeatMode = activePlayer.repeatMode
        incomingPlayer.shuffleModeEnabled = activePlayer.shuffleModeEnabled
        incomingPlayer.setMediaItems(queueItems, nextIndex, 0L)
        incomingPlayer.volume = 0f
        incomingPlayer.prepare()
        attachIncomingEqualizer(incomingPlayer.audioSessionId)
        incomingPlayer.play()

        isCrossfading = true
        crossfadeStartElapsedMs = SystemClock.elapsedRealtime()
        crossfadeDurationMs = fadeDurationMs
        mainHandler.removeCallbacks(crossfadeStepTicker)
        mainHandler.post(crossfadeStepTicker)
    }

    private fun completeCrossfadeSwap() {
        mainHandler.removeCallbacks(crossfadeStepTicker)
        val crossfadeElapsedMs = if (crossfadeStartElapsedMs > 0L) {
            (SystemClock.elapsedRealtime() - crossfadeStartElapsedMs).coerceAtLeast(0L)
        } else {
            0L
        }
        isCrossfading = false

        // Finalize the outgoing track once before handing off to the incoming player.
        flushActiveListeningSession()

        val outgoing = activePlayer
        val incoming = incomingPlayer

        outgoing.removeListener(servicePlayerListener)
        outgoing.stop()
        outgoing.clearMediaItems()
        outgoing.volume = 1f
        outgoing.setAudioAttributes(musicAudioAttributes, /* handleAudioFocus= */ false)
        outgoing.setHandleAudioBecomingNoisy(false)

        incoming.volume = 1f
        incoming.setAudioAttributes(musicAudioAttributes, /* handleAudioFocus= */ true)
        incoming.setHandleAudioBecomingNoisy(true)
        incoming.addListener(servicePlayerListener)

        activePlayer = incoming
        incomingPlayer = outgoing

        mediaSession?.setPlayer(activePlayer)
        if (incomingEqualizer != null) {
            try {
                equalizer?.release()
            } catch (_: Throwable) {
            }
            equalizer = incomingEqualizer
            incomingEqualizer = null
            attachedAudioSessionId = activePlayer.audioSessionId
            publishEqualizerState()
        } else {
            attachEqualizerIfNeeded(activePlayer.audioSessionId)
        }
        activePlayer.currentMediaItem?.let { item ->
            startActiveListeningSession(
                mediaItem = item,
                durationMs = activePlayer.duration,
                isCurrentlyPlaying = activePlayer.isPlaying,
                initialAccumulatedMs = crossfadeElapsedMs
            )
            onActiveTrackChangedForEq(
                mediaId = item.mediaId,
                title = item.mediaMetadata.title?.toString()
            )
            onActiveTrackChangedForTempo(mediaId = item.mediaId)
        }
        scheduleCrossfadeMonitor()
    }

    private fun attachIncomingEqualizer(audioSessionId: Int) {
        releaseIncomingEqualizer()
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
        try {
            val eq = Equalizer(0, audioSessionId)
            applySettingsToHardware(eq, equalizerStore.loadForDevice(activeDeviceKey))
            incomingEqualizer = eq
        } catch (_: Throwable) {
            incomingEqualizer = null
        }
    }

    private fun releaseIncomingEqualizer() {
        try {
            incomingEqualizer?.release()
        } catch (_: Throwable) {
        }
        incomingEqualizer = null
    }

    private fun cancelCrossfade() {
        val wasCrossfading = isCrossfading
        isCrossfading = false
        mainHandler.removeCallbacks(crossfadeStepTicker)
        releaseIncomingEqualizer()
        if (::incomingPlayer.isInitialized) {
            if (wasCrossfading || incomingPlayer.mediaItemCount > 0) {
                incomingPlayer.stop()
                incomingPlayer.clearMediaItems()
            }
            incomingPlayer.volume = 1f
        }
        if (::activePlayer.isInitialized) {
            activePlayer.volume = 1f
        }
    }

    private fun startCountdownSleepTimer(minutes: Int) {
        val durationMs = SleepTimerHelper.minutesToMs(minutes)
        if (durationMs <= 0L) {
            cancelSleepTimer()
            return
        }
        mainHandler.removeCallbacks(sleepTimerTicker)
        sleepTimerMode = SleepTimerMode.COUNTDOWN
        sleepTimerTargetElapsedMs = SystemClock.elapsedRealtime() + durationMs
        SleepTimerStateHolder.update(
            SleepTimerState(
                mode = SleepTimerMode.COUNTDOWN,
                remainingMs = durationMs,
                targetElapsedMs = sleepTimerTargetElapsedMs
            )
        )
        mainHandler.postDelayed(sleepTimerTicker, minOf(1000L, durationMs))
    }

    private fun startEndOfTrackSleepTimer() {
        mainHandler.removeCallbacks(sleepTimerTicker)
        sleepTimerMode = SleepTimerMode.END_OF_TRACK
        sleepTimerTargetElapsedMs = 0L
        if (isCrossfading) {
            cancelCrossfade()
        }
        SleepTimerStateHolder.update(
            SleepTimerState(mode = SleepTimerMode.END_OF_TRACK)
        )
    }

    private fun cancelSleepTimer() {
        mainHandler.removeCallbacks(sleepTimerTicker)
        sleepTimerMode = SleepTimerMode.OFF
        sleepTimerTargetElapsedMs = 0L
        SleepTimerStateHolder.reset()
        scheduleCrossfadeMonitor()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        flushActiveListeningSession()
        cancelCrossfade()
        mainHandler.removeCallbacks(crossfadeMonitorTicker)
        cancelSleepTimer()
        releaseEqualizer()
        mediaSession?.player?.let { player ->
            player.stop()
            player.clearMediaItems()
        }
        stopSelf()
    }

    override fun onDestroy() {
        flushActiveListeningSession()
        cancelCrossfade()
        mainHandler.removeCallbacks(crossfadeMonitorTicker)
        cancelSleepTimer()
        releaseEqualizer()
        if (::activePlayer.isInitialized) {
            activePlayer.removeListener(servicePlayerListener)
            activePlayer.release()
        }
        if (::incomingPlayer.isInitialized) {
            incomingPlayer.release()
        }
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun startActiveListeningSession(
        mediaItem: MediaItem,
        durationMs: Long,
        isCurrentlyPlaying: Boolean,
        initialAccumulatedMs: Long = 0L
    ) {
        val uriString = mediaItem.localConfiguration?.uri?.toString()
            ?: mediaItem.mediaId.takeIf { it.isNotBlank() }
            ?: return
        val metadata = mediaItem.mediaMetadata
        val title = metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: uriString
        val artist = metadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: TrackMetadataHelper.UNKNOWN_ARTIST
        val album = metadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }
            ?: TrackMetadataHelper.UNKNOWN_ALBUM

        activeListeningSession = ActiveListeningSession(
            trackUriString = uriString,
            title = title,
            artist = artist,
            album = album,
            trackDurationMs = if (durationMs > 0L) durationMs else 0L,
            accumulatedPlayMs = initialAccumulatedMs.coerceAtLeast(0L),
            playResumedElapsedMs = if (isCurrentlyPlaying) SystemClock.elapsedRealtime() else null
        )
    }

    private fun resumeActiveListeningSession() {
        val session = activeListeningSession ?: return
        if (session.playResumedElapsedMs == null) {
            session.playResumedElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    private fun pauseActiveListeningSession() {
        val session = activeListeningSession ?: return
        val resumedAt = session.playResumedElapsedMs ?: return
        val deltaMs = (SystemClock.elapsedRealtime() - resumedAt).coerceAtLeast(0L)
        session.accumulatedPlayMs += deltaMs
        session.playResumedElapsedMs = null
    }

    private fun flushActiveListeningSession() {
        pauseActiveListeningSession()
        val session = activeListeningSession ?: return
        activeListeningSession = null

        val listenedMs = session.accumulatedPlayMs
        if (listenedMs < ListeningStatsHelper.MIN_LOGGABLE_LISTEN_MS) {
            return
        }
        val countedAsPlay = ListeningStatsHelper.isMeaningfulPlay(
            listenedMs = listenedMs,
            trackDurationMs = session.trackDurationMs
        )
        val event = ListeningEventEntity(
            trackUriString = session.trackUriString,
            title = session.title,
            artist = session.artist,
            album = session.album,
            listenedMs = listenedMs,
            playedAtMs = System.currentTimeMillis(),
            countedAsPlay = countedAsPlay
        )
        val db = NanoDatabase.getInstance(applicationContext)
        statsScope.launch {
            try {
                db.listeningStatsDao().insertEvent(event)
            } catch (_: Throwable) {
                // Never disrupt audio playback if local stats persistence fails.
            }
        }
    }

    private fun attachEqualizerIfNeeded(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) {
            return
        }
        if (equalizer != null && attachedAudioSessionId == audioSessionId) {
            publishEqualizerState()
            return
        }
        releaseEqualizer()
        try {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            attachedAudioSessionId = audioSessionId
            restoreSavedEqualizerSettings(eq)
            publishEqualizerState()
        } catch (_: Throwable) {
            equalizer = null
            attachedAudioSessionId = C.AUDIO_SESSION_ID_UNSET
            EqualizerStateHolder.update(
                EqualizerState(
                    isAvailable = false,
                    unavailableReason = "Audio equalizer is not supported on this device."
                )
            )
        }
    }

    private fun refreshActiveAudioDevice() {
        val manager = audioManager
        val outputs = manager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        val btDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                it.type == AudioDeviceInfo.TYPE_HEARING_AID
        }
        val wiredDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        val (newKey, newLabel) = when {
            btDevice != null -> {
                val name = btDevice.productName?.toString()
                EqualizerHelper.bluetoothDeviceKey(name) to EqualizerHelper.bluetoothDeviceLabel(name)
            }
            wiredDevice != null -> {
                EqualizerHelper.DEVICE_KEY_WIRED to "Wired Headphones"
            }
            else -> {
                EqualizerHelper.DEVICE_KEY_SPEAKER to "Phone Speaker"
            }
        }
        val changed = newKey != activeDeviceKey || newLabel != activeDeviceLabel
        activeDeviceKey = newKey
        activeDeviceLabel = newLabel
        if (changed) {
            equalizer?.let { eq ->
                restoreSavedEqualizerSettings(eq)
                publishEqualizerState()
            }
        }
    }

    private fun onActiveTrackChangedForEq(mediaId: String?, title: String?) {
        activeTrackMediaId = mediaId
        activeTrackTitle = title
        if (mediaId.isNullOrBlank()) {
            activeTrackEqOverride = null
            isEditingTrackOverride = false
            equalizer?.let { eq ->
                restoreSavedEqualizerSettings(eq)
                publishEqualizerState()
            }
            return
        }
        val db = NanoDatabase.getInstance(applicationContext)
        statsScope.launch {
            val entity = try {
                db.trackEqOverrideDao().getByUri(mediaId)
            } catch (_: Throwable) {
                null
            }
            val loadedOverride = entity?.let {
                SavedEqualizerSettings(
                    isEnabled = it.isEnabled,
                    selectedPresetIndex = it.selectedPresetIndex,
                    customBandLevelsMb = EqualizerHelper.deserializeBandLevels(it.customBandLevelsSerialized)
                )
            }
            mainHandler.post {
                if (activeTrackMediaId != mediaId) return@post
                activeTrackEqOverride = loadedOverride
                isEditingTrackOverride = loadedOverride != null
                equalizer?.let { eq ->
                    restoreSavedEqualizerSettings(eq)
                    publishEqualizerState()
                }
            }
        }
    }

    private fun setEqualizerEditMode(editTrack: Boolean) {
        if (activeTrackMediaId.isNullOrBlank()) {
            isEditingTrackOverride = false
            publishEqualizerState()
            return
        }
        isEditingTrackOverride = editTrack
        equalizer?.let { eq ->
            val target = if (editTrack) {
                activeTrackEqOverride ?: equalizerStore.loadForDevice(activeDeviceKey)
            } else {
                equalizerStore.loadForDevice(activeDeviceKey)
            }
            applySettingsToHardware(eq, target)
            publishEqualizerState(selectedPresetOverride = target.selectedPresetIndex)
        }
    }

    private fun clearActiveTrackEqOverride() {
        val mediaId = activeTrackMediaId ?: return
        activeTrackEqOverride = null
        isEditingTrackOverride = false
        val db = NanoDatabase.getInstance(applicationContext)
        statsScope.launch {
            try {
                db.trackEqOverrideDao().deleteByUri(mediaId)
            } catch (_: Throwable) {
                // Ignore Room errors to keep playback smooth
            }
        }
        equalizer?.let { eq ->
            restoreSavedEqualizerSettings(eq)
            publishEqualizerState()
        }
    }

    private fun currentEffectiveEqSettings(): SavedEqualizerSettings {
        val deviceSettings = equalizerStore.loadForDevice(activeDeviceKey)
        return EqualizerHelper.resolveEffectiveSettings(deviceSettings, activeTrackEqOverride)
    }

    private fun saveCurrentEqSettings(updated: SavedEqualizerSettings) {
        val mediaId = activeTrackMediaId
        if (isEditingTrackOverride && !mediaId.isNullOrBlank()) {
            activeTrackEqOverride = updated
            val entity = TrackEqOverrideEntity(
                trackUriString = mediaId,
                isEnabled = updated.isEnabled,
                selectedPresetIndex = updated.selectedPresetIndex,
                customBandLevelsSerialized = EqualizerHelper.serializeBandLevels(updated.customBandLevelsMb)
            )
            val db = NanoDatabase.getInstance(applicationContext)
            statsScope.launch {
                try {
                    db.trackEqOverrideDao().upsert(entity)
                } catch (_: Throwable) {
                    // Ignore Room errors
                }
            }
        } else {
            equalizerStore.saveForDevice(activeDeviceKey, updated)
        }
    }

    private fun applySettingsToHardware(eq: Equalizer, saved: SavedEqualizerSettings) {
        val bandCount = eq.numberOfBands.toInt()
        val range = eq.bandLevelRange
        val minMb = range[0].toInt()
        val maxMb = range[1].toInt()
        val presetCount = eq.numberOfPresets.toInt()

        if (saved.selectedPresetIndex in 0 until presetCount) {
            eq.usePreset(saved.selectedPresetIndex.toShort())
        } else if (saved.customBandLevelsMb.isNotEmpty()) {
            for (band in 0 until minOf(bandCount, saved.customBandLevelsMb.size)) {
                val clamped = EqualizerHelper.clampBandLevel(
                    saved.customBandLevelsMb[band],
                    minMb,
                    maxMb
                )
                eq.setBandLevel(band.toShort(), clamped.toShort())
            }
        }
        eq.enabled = saved.isEnabled
    }

    private fun restoreSavedEqualizerSettings(eq: Equalizer) {
        applySettingsToHardware(eq, currentEffectiveEqSettings())
    }

    private fun applyEqualizerEnabled(enabled: Boolean) {
        val base = if (isEditingTrackOverride) {
            activeTrackEqOverride ?: equalizerStore.loadForDevice(activeDeviceKey)
        } else {
            equalizerStore.loadForDevice(activeDeviceKey)
        }
        saveCurrentEqSettings(base.copy(isEnabled = enabled))
        try {
            equalizer?.enabled = enabled
            publishEqualizerState()
        } catch (_: Throwable) {
            handleEqualizerFailure()
        }
    }

    private fun applyEqualizerPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        try {
            val presetCount = eq.numberOfPresets.toInt()
            if (presetIndex in 0 until presetCount) {
                eq.usePreset(presetIndex.toShort())
                val base = if (isEditingTrackOverride) {
                    activeTrackEqOverride ?: equalizerStore.loadForDevice(activeDeviceKey)
                } else {
                    equalizerStore.loadForDevice(activeDeviceKey)
                }
                saveCurrentEqSettings(base.copy(selectedPresetIndex = presetIndex))
                publishEqualizerState(selectedPresetOverride = presetIndex)
            }
        } catch (_: Throwable) {
            handleEqualizerFailure()
        }
    }

    private fun applyEqualizerBandLevel(bandIndex: Int, levelMb: Int) {
        val eq = equalizer ?: return
        try {
            val bandCount = eq.numberOfBands.toInt()
            if (bandIndex !in 0 until bandCount) return
            val range = eq.bandLevelRange
            val clamped = EqualizerHelper.clampBandLevel(levelMb, range[0].toInt(), range[1].toInt())
            eq.setBandLevel(bandIndex.toShort(), clamped.toShort())
            val allLevels = (0 until bandCount).map { eq.getBandLevel(it.toShort()).toInt() }
            val base = if (isEditingTrackOverride) {
                activeTrackEqOverride ?: equalizerStore.loadForDevice(activeDeviceKey)
            } else {
                equalizerStore.loadForDevice(activeDeviceKey)
            }
            saveCurrentEqSettings(
                base.copy(
                    selectedPresetIndex = EqualizerState.PRESET_CUSTOM,
                    customBandLevelsMb = allLevels
                )
            )
            publishEqualizerState(selectedPresetOverride = EqualizerState.PRESET_CUSTOM)
        } catch (_: Throwable) {
            handleEqualizerFailure()
        }
    }

    private fun publishEqualizerState(selectedPresetOverride: Int? = null) {
        val eq = equalizer
        if (eq == null) {
            EqualizerStateHolder.update(
                EqualizerState(
                    isAvailable = false,
                    unavailableReason = "Start playing a track to initialize the equalizer."
                )
            )
            return
        }
        try {
            val bandCount = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val presetCount = eq.numberOfPresets.toInt()
            val presets = (0 until presetCount).map { eq.getPresetName(it.toShort()) }
            val bands = (0 until bandCount).map { index ->
                EqualizerBandInfo(
                    index = index,
                    centerFreqHz = eq.getCenterFreq(index.toShort()) / 1000,
                    levelMb = eq.getBandLevel(index.toShort()).toInt()
                )
            }
            val savedPreset = selectedPresetOverride ?: currentEffectiveEqSettings().selectedPresetIndex
            val effectivePreset = if (savedPreset in 0 until presetCount) {
                savedPreset
            } else {
                EqualizerState.PRESET_CUSTOM
            }
            EqualizerStateHolder.update(
                EqualizerState(
                    isAvailable = true,
                    isEnabled = eq.enabled,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb,
                    presets = presets,
                    selectedPresetIndex = effectivePreset,
                    bands = bands,
                    unavailableReason = null,
                    activeDeviceKey = activeDeviceKey,
                    activeDeviceLabel = activeDeviceLabel,
                    activeTrackTitle = activeTrackTitle,
                    hasTrackOverride = activeTrackEqOverride != null,
                    isEditingTrackOverride = isEditingTrackOverride
                )
            )
        } catch (_: Throwable) {
            handleEqualizerFailure()
        }
    }

    private fun handleEqualizerFailure() {
        releaseEqualizer()
        EqualizerStateHolder.update(
            EqualizerState(
                isAvailable = false,
                unavailableReason = "Audio equalizer is currently unavailable on this device."
            )
        )
    }

    private fun onActiveTrackChangedForTempo(mediaId: String?) {
        // Always reset playback speed immediately so custom tempo never carries over.
        if (::activePlayer.isInitialized) {
            activePlayer.playbackParameters = PlaybackParameters(1.0f, 1.0f)
        }
        if (mediaId.isNullOrBlank()) {
            TempoChangerStateHolder.reset()
            return
        }
        TempoChangerStateHolder.update(TempoChangerState(trackMediaId = mediaId))
        val db = NanoDatabase.getInstance(applicationContext)
        statsScope.launch {
            val saved = try {
                db.trackTempoOverrideDao().getByUri(mediaId)
            } catch (_: Throwable) {
                null
            }
            mainHandler.post {
                if (activeTrackMediaId != mediaId) return@post
                if (saved != null) {
                    val ratio = if (saved.isEnabled) {
                        TempoChangerHelper.computeSpeedRatio(saved.baseBpm, saved.customBpm)
                    } else {
                        1.0f
                    }
                    if (::activePlayer.isInitialized) {
                        activePlayer.playbackParameters = PlaybackParameters(ratio, 1.0f)
                    }
                    TempoChangerStateHolder.update(
                        TempoChangerState(
                            trackMediaId = mediaId,
                            baseBpm = saved.baseBpm,
                            customBpm = saved.customBpm,
                            isCustomActive = saved.isEnabled,
                            speedRatio = ratio
                        )
                    )
                }
            }
        }
    }

    private fun currentMediaId(): String? {
        return activeTrackMediaId
            ?: if (::activePlayer.isInitialized) activePlayer.currentMediaItem?.mediaId else null
    }

    private fun applyTrackTempo(baseBpm: Int, customBpm: Int, enabled: Boolean) {
        val mediaId = currentMediaId() ?: return
        activeTrackMediaId = mediaId
        val safeBase = baseBpm.coerceIn(TempoChangerHelper.MIN_TARGET_BPM, TempoChangerHelper.MAX_TARGET_BPM)
        val safeCustom = TempoChangerHelper.clampTargetBpm(customBpm)
        val ratio = if (enabled) TempoChangerHelper.computeSpeedRatio(safeBase, safeCustom) else 1.0f
        if (::activePlayer.isInitialized) {
            activePlayer.playbackParameters = PlaybackParameters(ratio, 1.0f)
        }
        TempoChangerStateHolder.update(
            TempoChangerState(
                trackMediaId = mediaId,
                baseBpm = safeBase,
                customBpm = safeCustom,
                isCustomActive = enabled,
                speedRatio = ratio
            )
        )
        val db = NanoDatabase.getInstance(applicationContext)
        statsScope.launch {
            try {
                db.trackTempoOverrideDao().upsert(
                    TrackTempoOverrideEntity(
                        trackUriString = mediaId,
                        baseBpm = safeBase,
                        customBpm = safeCustom,
                        isEnabled = enabled
                    )
                )
            } catch (_: Throwable) {
                // Keep audio playback smooth
            }
        }
    }

    private fun toggleActiveTrackTempo() {
        val current = TempoChangerStateHolder.state.value
        val mediaId = currentMediaId() ?: return
        if (current.trackMediaId != mediaId || current.baseBpm == null || current.customBpm == null) {
            return
        }
        applyTrackTempo(current.baseBpm, current.customBpm, !current.isCustomActive)
    }

    private fun clearActiveTrackTempo() {
        val mediaId = currentMediaId() ?: return
        if (::activePlayer.isInitialized) {
            activePlayer.playbackParameters = PlaybackParameters(1.0f, 1.0f)
        }
        TempoChangerStateHolder.update(TempoChangerState(trackMediaId = mediaId))
        val db = NanoDatabase.getInstance(applicationContext)
        statsScope.launch {
            try {
                db.trackTempoOverrideDao().deleteByUri(mediaId)
            } catch (_: Throwable) {
                // Keep audio playback smooth
            }
        }
    }

    private fun releaseEqualizer() {
        releaseIncomingEqualizer()
        try {
            equalizer?.release()
        } catch (_: Throwable) {
            // Ignore release errors on shutdown.
        }
        equalizer = null
        attachedAudioSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    companion object {
        private const val CROSSFADE_MONITOR_INTERVAL_MS = 250L
        private const val CROSSFADE_STEP_INTERVAL_MS = 50L
        private const val CROSSFADE_END_SAFETY_MARGIN_MS = 150L
    }
}
