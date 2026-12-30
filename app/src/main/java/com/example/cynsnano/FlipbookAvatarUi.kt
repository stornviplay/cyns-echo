package com.example.cynsnano

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.delay

private val DEFAULT_PLAYING_DRAWABLES = listOf(
    R.drawable.avatar_default_01_upbeat,
    R.drawable.avatar_default_02_downbeat,
    R.drawable.avatar_default_03_vibing
)
private val DEFAULT_IDLE_DRAWABLE = R.drawable.avatar_default_04_idle

/**
 * Displays the BPM-synced 2D flipbook avatar inside the Now Playing artwork box.
 * - Uses user-supplied 2–4 custom PNG frames when present (resting on frame 0 when paused).
 * - Falls back to the built-in 4-frame avatar (3 upbeat/downbeat/vibing frames + dedicated idle frame).
 */
@Composable
fun FlipbookAvatarBox(
    isPlaying: Boolean,
    bpm: Int?,
    customFrameFiles: List<File>,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    opaqueBackground: Boolean = true,
    transform: AvatarTransform = AvatarTransform(),
    speedMultiplier: Float = FlipbookAvatarHelper.DEFAULT_SPEED_MULTIPLIER,
    assetFolder: String? = null
) {
    val context = LocalContext.current
    val assetBitmaps: List<ImageBitmap> = remember(assetFolder) {
        if (assetFolder.isNullOrBlank()) {
            emptyList()
        } else {
            try {
                val names = context.assets.list(assetFolder)
                    ?.filter { it.endsWith(".png", ignoreCase = true) }
                    ?.sorted()
                    .orEmpty()
                names.mapNotNull { fileName ->
                    try {
                        context.assets.open("$assetFolder/$fileName").use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    val customKey = remember(customFrameFiles) {
        customFrameFiles.joinToString("|") { "${it.absolutePath}:${it.lastModified()}:${it.length()}" }
    }
    val customBitmaps: List<ImageBitmap> = remember(customKey, assetFolder) {
        if (!assetFolder.isNullOrBlank() || !FlipbookAvatarHelper.isValidCustomFrameCount(customFrameFiles.size)) {
            emptyList()
        } else {
            customFrameFiles.mapNotNull { file ->
                try {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val usingAssetSet = FlipbookAvatarHelper.isValidCustomFrameCount(assetBitmaps.size)
    val usingCustom = !usingAssetSet && FlipbookAvatarHelper.isValidCustomFrameCount(customBitmaps.size)
    val activeFrameCount = when {
        usingAssetSet -> (assetBitmaps.size - 1).coerceAtLeast(1)
        usingCustom -> customBitmaps.size
        else -> DEFAULT_PLAYING_DRAWABLES.size
    }
    val intervalMs = FlipbookAvatarHelper.frameIntervalMs(bpm, speedMultiplier)

    var stepIndex by remember(usingAssetSet, usingCustom, activeFrameCount) { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, intervalMs, activeFrameCount) {
        if (!isPlaying || activeFrameCount <= 1) return@LaunchedEffect
        while (true) {
            delay(intervalMs)
            stepIndex = FlipbookAvatarHelper.nextPlayingFrameIndex(stepIndex, activeFrameCount)
        }
    }

    val safeTransform = FlipbookAvatarHelper.clampTransform(transform)
    var boxSize by remember { mutableIntStateOf(0) }

    val boxModifier = if (opaqueBackground) {
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .onSizeChanged { size: IntSize -> boxSize = size.width }
    } else {
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .onSizeChanged { size: IntSize -> boxSize = size.width }
    }

    val imageModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = if (safeTransform.flipHorizontal) -safeTransform.scale else safeTransform.scale
            scaleY = safeTransform.scale
            translationX = safeTransform.offsetX * boxSize * 0.5f
            translationY = safeTransform.offsetY * boxSize * 0.5f
        }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        if (usingAssetSet) {
            val bitmap = if (isPlaying) {
                val frameIdx = FlipbookAvatarHelper.resolveFrameIndex(
                    isPlaying = true,
                    currentStepIndex = stepIndex,
                    activeFrameCount = activeFrameCount,
                    idleFrameIndex = 0
                )
                assetBitmaps[frameIdx]
            } else {
                assetBitmaps.last()
            }
            Image(
                bitmap = bitmap,
                contentDescription = "Flipbook avatar",
                contentScale = ContentScale.Fit,
                modifier = imageModifier
            )
        } else if (usingCustom) {
            val frameIndex = FlipbookAvatarHelper.resolveFrameIndex(
                isPlaying = isPlaying,
                currentStepIndex = stepIndex,
                activeFrameCount = customBitmaps.size,
                idleFrameIndex = 0
            )
            Image(
                bitmap = customBitmaps[frameIndex],
                contentDescription = if (isPlaying) "Flipbook Avatar Bopping" else "Flipbook Avatar Idle",
                contentScale = ContentScale.Fit,
                modifier = imageModifier
            )
        } else {
            val drawableRes = if (!isPlaying) {
                DEFAULT_IDLE_DRAWABLE
            } else {
                val frameIndex = FlipbookAvatarHelper.resolveFrameIndex(
                    isPlaying = true,
                    currentStepIndex = stepIndex,
                    activeFrameCount = DEFAULT_PLAYING_DRAWABLES.size,
                    idleFrameIndex = 0
                )
                DEFAULT_PLAYING_DRAWABLES[frameIndex]
            }
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = if (isPlaying) "Flipbook Avatar Bopping" else "Flipbook Avatar Idle",
                contentScale = ContentScale.Fit,
                modifier = imageModifier
            )
        }
    }
}
