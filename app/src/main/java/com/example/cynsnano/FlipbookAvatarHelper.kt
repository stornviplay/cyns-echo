package com.example.cynsnano

data class AvatarTransform(
    val scale: Float = FlipbookAvatarHelper.DEFAULT_SCALE,
    val offsetX: Float = FlipbookAvatarHelper.DEFAULT_OFFSET_X,
    val offsetY: Float = FlipbookAvatarHelper.DEFAULT_OFFSET_Y,
    val flipHorizontal: Boolean = false
)

data class AvatarAnimationSet(
    val id: String,
    val name: String,
    val frameCount: Int,
    val isBuiltIn: Boolean,
    val assetFolder: String? = null
)

/**
 * Pure helper for BPM-synced 2D flipbook avatar timing, frame cycling, transform clamping, and validation.
 */
object FlipbookAvatarHelper {

    const val MIN_CUSTOM_FRAMES = 2
    const val MAX_CUSTOM_FRAMES = 8

    const val MIN_SPEED_MULTIPLIER = 0.5f
    const val MAX_SPEED_MULTIPLIER = 2.0f
    const val DEFAULT_SPEED_MULTIPLIER = 1.0f
    val SPEED_PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.5f, 2.0f)

    const val DEFAULT_ANIMATION_ID = "default"
    val BUILT_IN_SETS = listOf(
        AvatarAnimationSet(
            id = DEFAULT_ANIMATION_ID,
            name = "Default Avatar",
            frameCount = 4,
            isBuiltIn = true,
            assetFolder = null
        ),
        AvatarAnimationSet(
            id = "builtin_gym_bench_head_bob",
            name = "Gym Bench Head Bob",
            frameCount = 8,
            isBuiltIn = true,
            assetFolder = "flipbook_sets/gym_bench_head_bob"
        ),
        AvatarAnimationSet(
            id = "builtin_late_night_chill",
            name = "Late Night Chill",
            frameCount = 8,
            isBuiltIn = true,
            assetFolder = "flipbook_sets/late_night_chill"
        ),
        AvatarAnimationSet(
            id = "builtin_leaning_airpods_8frame",
            name = "Leaning AirPods (8-Frame)",
            frameCount = 8,
            isBuiltIn = true,
            assetFolder = "flipbook_sets/leaning_airpods_8frame"
        )
    )

    const val MIN_SCALE = 1.0f
    const val MAX_SCALE = 2.5f
    const val DEFAULT_SCALE = 1.6f

    const val MIN_OFFSET = -1.0f
    const val MAX_OFFSET = 1.0f
    const val DEFAULT_OFFSET_X = 0.0f
    const val DEFAULT_OFFSET_Y = 0.25f

    const val DEFAULT_FALLBACK_BPM = 100
    const val MIN_ANIMATION_BPM = 50
    const val MAX_ANIMATION_BPM = 220

    const val MIN_FRAME_INTERVAL_MS = 180L
    const val MAX_FRAME_INTERVAL_MS = 1500L

    /**
     * Resolves the BPM used for flipbook animation.
     * Unknown or non-positive BPM falls back to a gentle default tempo.
     */
    fun effectiveBpm(bpm: Int?): Int {
        if (bpm == null || bpm <= 0) return DEFAULT_FALLBACK_BPM
        return bpm.coerceIn(MIN_ANIMATION_BPM, MAX_ANIMATION_BPM)
    }

    fun clampSpeedMultiplier(multiplier: Float): Float {
        return multiplier.coerceIn(MIN_SPEED_MULTIPLIER, MAX_SPEED_MULTIPLIER)
    }

    /**
     * Converts a track's BPM and optional speed multiplier into milliseconds per flipbook frame.
     * Higher BPM or higher multiplier produces a shorter interval (faster bopping).
     */
    fun frameIntervalMs(bpm: Int?, speedMultiplier: Float = DEFAULT_SPEED_MULTIPLIER): Long {
        val safeBpm = effectiveBpm(bpm)
        val safeMult = clampSpeedMultiplier(speedMultiplier)
        val rawIntervalMs = (60_000.0 / (safeBpm * safeMult)).toLong()
        return rawIntervalMs.coerceIn(MIN_FRAME_INTERVAL_MS, MAX_FRAME_INTERVAL_MS)
    }

    /**
     * Advances to the next active playing frame index, wrapping cleanly at [activeFrameCount].
     */
    fun nextPlayingFrameIndex(currentIndex: Int, activeFrameCount: Int): Int {
        if (activeFrameCount <= 1) return 0
        val normalized = ((currentIndex % activeFrameCount) + activeFrameCount) % activeFrameCount
        return (normalized + 1) % activeFrameCount
    }

    /**
     * Resolves which frame index should be displayed right now:
     * - While paused/stopped: returns [idleFrameIndex].
     * - While playing: wraps [currentStepIndex] across [activeFrameCount].
     */
    fun resolveFrameIndex(
        isPlaying: Boolean,
        currentStepIndex: Int,
        activeFrameCount: Int,
        idleFrameIndex: Int = 0
    ): Int {
        if (!isPlaying) return idleFrameIndex.coerceAtLeast(0)
        if (activeFrameCount <= 1) return 0
        return ((currentStepIndex % activeFrameCount) + activeFrameCount) % activeFrameCount
    }

    /**
     * Returns true when [count] is within the supported 2–4 custom PNG frame range.
     */
    fun isValidCustomFrameCount(count: Int): Boolean {
        return count in MIN_CUSTOM_FRAMES..MAX_CUSTOM_FRAMES
    }

    /**
     * Clamps scale and offset values to safe display ranges.
     */
    fun clampTransform(transform: AvatarTransform): AvatarTransform {
        return AvatarTransform(
            scale = transform.scale.coerceIn(MIN_SCALE, MAX_SCALE),
            offsetX = transform.offsetX.coerceIn(MIN_OFFSET, MAX_OFFSET),
            offsetY = transform.offsetY.coerceIn(MIN_OFFSET, MAX_OFFSET),
            flipHorizontal = transform.flipHorizontal
        )
    }
}
