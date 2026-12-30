package com.example.cynsnano

import androidx.compose.foundation.layout.size
import java.io.File
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    hasFolder: Boolean,
    folderName: String?,
    trackCount: Int,
    isScanning: Boolean,
    statusMessage: String?,
    equalizerAvailable: Boolean,
    equalizerEnabled: Boolean,
    crossfadeSettings: CrossfadeSettings,
    bpmAnalyzedCount: Int,
    isAnalyzingBpm: Boolean,
    bpmAnalysisCompleted: Int,
    bpmAnalysisTotal: Int,
    totalListeningTimeLabel: String,
    totalPlaysCount: Int,
    backupStatusMessage: String?,
    isBackupBusy: Boolean,
    customAvatarFrameFiles: List<File>,
    avatarTransform: AvatarTransform,
    avatarSpeedMultiplier: Float = FlipbookAvatarHelper.DEFAULT_SPEED_MULTIPLIER,
    avatarAnimationSets: List<AvatarAnimationSet> = FlipbookAvatarHelper.BUILT_IN_SETS,
    activeAvatarAnimationId: String = FlipbookAvatarHelper.DEFAULT_ANIMATION_ID,
    avatarStatusMessage: String?,
    onClose: () -> Unit,
    onPickFolder: () -> Unit,
    onRefresh: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenListeningStats: () -> Unit,
    onOpenAvatarSettings: () -> Unit = {},
    onOpenFeaturesGuide: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onOpenGitHub: () -> Unit = {},
    onOpenKofi: () -> Unit = {},
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPickCustomAvatarFrames: () -> Unit,
    onResetAvatarToDefault: () -> Unit,
    onAvatarTransformChange: (AvatarTransform) -> Unit,
    onResetAvatarTransform: () -> Unit,
    onAvatarSpeedMultiplierChange: (Float) -> Unit = {},
    onSelectAvatarAnimation: (String) -> Unit = {},
    onDeleteAvatarAnimation: (String) -> Unit = {},
    onCrossfadeEnabledChange: (Boolean) -> Unit,
    onCrossfadeDurationChange: (Int) -> Unit,
    onAnalyzeRemainingBpm: () -> Unit,
    onReanalyzeAllBpm: () -> Unit,
    isCheckingIntegrity: Boolean = false,
    integrityCheckedCount: Int = 0,
    integrityTotalCount: Int = 0,
    corruptedFileIssues: List<CorruptedFileIssue> = emptyList(),
    hasCompletedIntegrityScan: Boolean = false,
    onRunIntegrityScan: () -> Unit = {},
    scrollToAvatarSection: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(scrollToAvatarSection) {
        if (scrollToAvatarSection) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClose) {
                    Text(text = "←  Back")
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(64.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Music Library",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (hasFolder) (folderName ?: "Selected Folder") else "No Music Folder Selected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val summaryText = when {
                        !hasFolder -> "Pick your Music folder to load local audio files."
                        isScanning -> "Scanning audio files..."
                        else -> "$trackCount ${if (trackCount == 1) "audio file" else "audio files"} found"
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!statusMessage.isNullOrBlank()) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickFolder,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = if (hasFolder) "Change Folder" else "Pick Folder")
                        }
                        if (hasFolder) {
                            OutlinedButton(
                                onClick = onRefresh,
                                enabled = !isScanning,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = if (isScanning) "Scanning..." else "Rescan")
                            }
                        }
                    }
                }
            }

            if (hasFolder) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "File Integrity Check",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val statusText = when {
                                    isCheckingIntegrity -> "Scanning $integrityCheckedCount / $integrityTotalCount files..."
                                    hasCompletedIntegrityScan && corruptedFileIssues.isEmpty() ->
                                        "All $integrityTotalCount audio files passed integrity check."
                                    hasCompletedIntegrityScan ->
                                        "${corruptedFileIssues.size} suspicious file(s) found."
                                    else -> "Runs automatically on folder refresh, or tap Scan."
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (corruptedFileIssues.isNotEmpty() && !isCheckingIntegrity) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            OutlinedButton(
                                onClick = onRunIntegrityScan,
                                enabled = !isCheckingIntegrity && !isScanning && trackCount > 0
                            ) {
                                Text(text = if (isCheckingIntegrity) "Scanning..." else "Scan")
                            }
                        }

                        if (corruptedFileIssues.isNotEmpty()) {
                            HorizontalDivider()
                            corruptedFileIssues.forEach { issue ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = issue.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = issue.reason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Audio",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Equalizer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val eqStatus = when {
                            !equalizerAvailable -> "Unavailable on this device"
                            equalizerEnabled -> "Enabled"
                            else -> "Off"
                        }
                        Text(
                            text = eqStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onOpenEqualizer) {
                        Text(text = "Open")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Crossfade",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (crossfadeSettings.isEnabled) {
                                    "Smoothly fades between tracks (${CrossfadeHelper.formatDurationLabel(crossfadeSettings)})"
                                } else {
                                    "Off"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = crossfadeSettings.isEnabled,
                            onCheckedChange = onCrossfadeEnabledChange
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fade duration",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${CrossfadeHelper.clampDurationSeconds(crossfadeSettings.durationSeconds)}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = CrossfadeHelper.clampDurationSeconds(crossfadeSettings.durationSeconds).toFloat(),
                        onValueChange = { value ->
                            onCrossfadeDurationChange(value.roundToInt())
                        },
                        valueRange = CrossfadeHelper.MIN_DURATION_SECONDS.toFloat()..CrossfadeHelper.MAX_DURATION_SECONDS.toFloat(),
                        steps = CrossfadeHelper.MAX_DURATION_SECONDS - CrossfadeHelper.MIN_DURATION_SECONDS - 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "On-Device BPM Analysis",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val bpmSummary = when {
                        trackCount == 0 -> "Select a music folder to analyze track tempos offline."
                        isAnalyzingBpm && bpmAnalysisTotal > 0 ->
                            "Analyzing BPM ($bpmAnalysisCompleted / $bpmAnalysisTotal)..."
                        bpmAnalyzedCount >= trackCount ->
                            "All $trackCount tracks analyzed offline."
                        else ->
                            "$bpmAnalyzedCount of $trackCount tracks analyzed offline."
                    }
                    Text(
                        text = bpmSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isAnalyzingBpm && bpmAnalysisTotal > 0) {
                        val progress = (bpmAnalysisCompleted.toFloat() / bpmAnalysisTotal.toFloat())
                            .coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (trackCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (bpmAnalyzedCount < trackCount) {
                                Button(
                                    onClick = onAnalyzeRemainingBpm,
                                    enabled = !isAnalyzingBpm && !isScanning,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = if (isAnalyzingBpm) "Analyzing..." else "Analyze Now")
                                }
                            }
                            OutlinedButton(
                                onClick = onReanalyzeAllBpm,
                                enabled = !isAnalyzingBpm && !isScanning,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "Re-analyze All")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Insights & Data",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Listening Stats & Wrapped",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val statsSubtitle = if (totalPlaysCount > 0) {
                            "$totalListeningTimeLabel listened • $totalPlaysCount ${if (totalPlaysCount == 1) "play" else "plays"}"
                        } else {
                            "Offline stats & monthly recap"
                        }
                        Text(
                            text = statsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onOpenListeningStats) {
                        Text(text = "Open")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Local Backup & Restore",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Export or restore playlists, linked tracks, manual BPM overrides, and listening stats as a single local JSON file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!backupStatusMessage.isNullOrBlank()) {
                        Text(
                            text = backupStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportBackup,
                            enabled = !isBackupBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = if (isBackupBusy) "Working..." else "Export Backup")
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            enabled = !isBackupBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Import Backup")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Flipbook Avatar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                val activeSet = avatarAnimationSets.firstOrNull { it.id == activeAvatarAnimationId }
                    ?: FlipbookAvatarHelper.BUILT_IN_SETS.first()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeSet.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${activeSet.frameCount} frames • ${avatarSpeedMultiplier}x speed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = onOpenAvatarSettings) {
                        Text(text = "Open")
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Help & Guide",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Features Explained & Tour",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Learn every gesture, audio tool, playlist feature, and flipbook avatar option.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenFeaturesGuide,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Features Guide")
                        }
                        OutlinedButton(
                            onClick = onReplayOnboarding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Welcome Tour")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "About & Support",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Cyn's Echo v1.1",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Open-source, 100% offline local music player. View the source code on GitHub or support development on Ko-fi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenGitHub,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "GitHub")
                        }
                        Button(
                            onClick = onOpenKofi,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Support on Ko-fi")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AvatarSettingsScreen(
    customAvatarFrameFiles: List<File>,
    avatarTransform: AvatarTransform,
    avatarSpeedMultiplier: Float,
    avatarAnimationSets: List<AvatarAnimationSet>,
    activeAvatarAnimationId: String,
    avatarStatusMessage: String?,
    onClose: () -> Unit,
    onAvatarTransformChange: (AvatarTransform) -> Unit,
    onResetAvatarTransform: () -> Unit,
    onAvatarSpeedMultiplierChange: (Float) -> Unit,
    onSelectAvatarAnimation: (String) -> Unit,
    onDeleteAvatarAnimation: (String) -> Unit,
    onPickCustomAvatarFrames: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val activeSet = avatarAnimationSets.firstOrNull { it.id == activeAvatarAnimationId }
        ?: FlipbookAvatarHelper.BUILT_IN_SETS.first()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClose) {
                    Text(text = "←  Back")
                }
                Text(
                    text = "Avatar Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(64.dp))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlipbookAvatarBox(
                            isPlaying = true,
                            bpm = FlipbookAvatarHelper.DEFAULT_FALLBACK_BPM,
                            customFrameFiles = customAvatarFrameFiles,
                            modifier = Modifier.size(180.dp),
                            cornerRadius = 14.dp,
                            opaqueBackground = true,
                            transform = avatarTransform,
                            speedMultiplier = avatarSpeedMultiplier,
                            assetFolder = activeSet.assetFolder
                        )
                        Text(
                            text = "${activeSet.name} (${activeSet.frameCount} frames)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Adjust speed, zoom, position, and flip below—changes match Now Playing live.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "Animation Speed (Relative to BPM)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlipbookAvatarHelper.SPEED_PRESETS.forEach { preset ->
                            val selected = kotlin.math.abs(avatarSpeedMultiplier - preset) < 0.01f
                            val label = if (preset == preset.toInt().toFloat()) {
                                "${preset.toInt()}x"
                            } else {
                                "${preset}x"
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onAvatarSpeedMultiplierChange(preset) },
                                label = { Text(text = label) }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Zoom",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(avatarTransform.scale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Slider(
                            value = avatarTransform.scale,
                            onValueChange = { newScale ->
                                onAvatarTransformChange(avatarTransform.copy(scale = newScale))
                            },
                            valueRange = FlipbookAvatarHelper.MIN_SCALE..FlipbookAvatarHelper.MAX_SCALE
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Left / Right",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(avatarTransform.offsetX * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Slider(
                            value = avatarTransform.offsetX,
                            onValueChange = { newX ->
                                onAvatarTransformChange(avatarTransform.copy(offsetX = newX))
                            },
                            valueRange = FlipbookAvatarHelper.MIN_OFFSET..FlipbookAvatarHelper.MAX_OFFSET
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Up / Down",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(avatarTransform.offsetY * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Slider(
                            value = avatarTransform.offsetY,
                            onValueChange = { newY ->
                                onAvatarTransformChange(avatarTransform.copy(offsetY = newY))
                            },
                            valueRange = FlipbookAvatarHelper.MIN_OFFSET..FlipbookAvatarHelper.MAX_OFFSET
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Flip Image Horizontally",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = avatarTransform.flipHorizontal,
                                onCheckedChange = { flipped ->
                                    onAvatarTransformChange(avatarTransform.copy(flipHorizontal = flipped))
                                }
                            )
                        }

                        TextButton(
                            onClick = onResetAvatarTransform,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(text = "Reset Framing")
                        }
                    }

                    HorizontalDivider()
                    Text(
                        text = "Animation Library",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    avatarAnimationSets.forEach { animSet ->
                        val isSelected = animSet.id == activeSet.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectAvatarAnimation(animSet.id) },
                                label = {
                                    Text(text = "${animSet.name} (${animSet.frameCount}f)")
                                }
                            )
                            if (!animSet.isBuiltIn) {
                                TextButton(onClick = { onDeleteAvatarAnimation(animSet.id) }) {
                                    Text(
                                        text = "Delete",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    if (!avatarStatusMessage.isNullOrBlank()) {
                        Text(
                            text = avatarStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickCustomAvatarFrames,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "+ Add Animation (2–8 PNGs)")
                        }
                    }
                }
            }
        }
    }
}
