package com.example.cynsnano

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Persists the Now Playing Artwork/Avatar toggle preference and manages
 * user-picked 2–4 custom PNG flipbook frames in private app storage.
 */
class FlipbookAvatarStore(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val framesDir: File
        get() = File(context.filesDir, FRAMES_DIR_NAME)

    private val libraryDir: File
        get() = File(context.filesDir, LIBRARY_DIR_NAME)

    fun isAvatarModeEnabled(): Boolean {
        return prefs.getBoolean(KEY_SHOW_AVATAR, false)
    }

    fun setAvatarModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_AVATAR, enabled).apply()
    }

    fun loadSpeedMultiplier(): Float {
        val raw = prefs.getFloat(KEY_SPEED_MULTIPLIER, FlipbookAvatarHelper.DEFAULT_SPEED_MULTIPLIER)
        return FlipbookAvatarHelper.clampSpeedMultiplier(raw)
    }

    fun saveSpeedMultiplier(multiplier: Float) {
        prefs.edit()
            .putFloat(KEY_SPEED_MULTIPLIER, FlipbookAvatarHelper.clampSpeedMultiplier(multiplier))
            .apply()
    }

    fun getActiveAnimationId(): String {
        migrateLegacyCustomFramesIfNeeded()
        return prefs.getString(KEY_ACTIVE_ANIMATION_ID, FlipbookAvatarHelper.DEFAULT_ANIMATION_ID)
            ?: FlipbookAvatarHelper.DEFAULT_ANIMATION_ID
    }

    fun setActiveAnimationId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_ANIMATION_ID, id).apply()
    }

    fun listAnimationSets(): List<AvatarAnimationSet> {
        migrateLegacyCustomFramesIfNeeded()
        val customSets = loadCustomSetMetadata().mapNotNull { (id, name) ->
            val files = loadCustomFrameFilesForSet(id)
            if (FlipbookAvatarHelper.isValidCustomFrameCount(files.size)) {
                AvatarAnimationSet(
                    id = id,
                    name = name,
                    frameCount = files.size,
                    isBuiltIn = false,
                    assetFolder = null
                )
            } else {
                null
            }
        }
        return FlipbookAvatarHelper.BUILT_IN_SETS + customSets
    }

    fun getActiveAnimationSet(): AvatarAnimationSet {
        val activeId = getActiveAnimationId()
        return listAnimationSets().firstOrNull { it.id == activeId }
            ?: FlipbookAvatarHelper.BUILT_IN_SETS.first()
    }

    fun loadActiveCustomFrameFiles(): List<File> {
        val active = getActiveAnimationSet()
        if (active.isBuiltIn) return emptyList()
        return loadCustomFrameFilesForSet(active.id)
    }

    fun addAnimationSetFromUris(name: String, uris: List<Uri>): Result<AvatarAnimationSet> {
        if (!FlipbookAvatarHelper.isValidCustomFrameCount(uris.size)) {
            return Result.failure(
                IllegalArgumentException(
                    "Please pick between ${FlipbookAvatarHelper.MIN_CUSTOM_FRAMES} and ${FlipbookAvatarHelper.MAX_CUSTOM_FRAMES} PNG images."
                )
            )
        }
        val cleanName = name.trim().ifEmpty { "Custom Animation" }
        val setId = "custom_${System.currentTimeMillis()}"
        val decodedBitmaps = mutableListOf<Bitmap>()
        try {
            for (uri in uris) {
                val bitmap = decodeScaledBitmap(uri, MAX_FRAME_DIMENSION_PX)
                    ?: return Result.failure(
                        IllegalArgumentException("One or more selected files could not be read as an image.")
                    )
                decodedBitmaps.add(bitmap)
            }
            val setDir = File(libraryDir, setId)
            if (!setDir.exists()) setDir.mkdirs()
            decodedBitmaps.forEachIndexed { index, bitmap ->
                val outFile = File(setDir, "${FRAME_PREFIX}${index}.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
            }
            val updated = loadCustomSetMetadata().toMutableList()
            updated.add(setId to cleanName)
            saveCustomSetMetadata(updated)
            setActiveAnimationId(setId)
            return Result.success(
                AvatarAnimationSet(
                    id = setId,
                    name = cleanName,
                    frameCount = decodedBitmaps.size,
                    isBuiltIn = false,
                    assetFolder = null
                )
            )
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            decodedBitmaps.forEach { it.recycle() }
        }
    }

    fun deleteAnimationSet(id: String) {
        if (FlipbookAvatarHelper.BUILT_IN_SETS.any { it.id == id }) return
        val setDir = File(libraryDir, id)
        if (setDir.exists()) {
            setDir.deleteRecursively()
        }
        val updated = loadCustomSetMetadata().filterNot { it.first == id }
        saveCustomSetMetadata(updated)
        if (getActiveAnimationId() == id) {
            setActiveAnimationId(FlipbookAvatarHelper.DEFAULT_ANIMATION_ID)
        }
    }

    private fun loadCustomFrameFilesForSet(setId: String): List<File> {
        val dir = File(libraryDir, setId)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { file ->
            file.isFile && file.name.startsWith(FRAME_PREFIX) && file.name.endsWith(".png")
        }?.sortedBy { it.name } ?: emptyList()
    }

    private fun migrateLegacyCustomFramesIfNeeded() {
        val legacyDir = framesDir
        if (!legacyDir.exists() || !legacyDir.isDirectory) return
        val legacyFiles = legacyDir.listFiles { file ->
            file.isFile && file.name.startsWith(FRAME_PREFIX) && file.name.endsWith(".png")
        }?.sortedBy { it.name } ?: emptyList()
        if (!FlipbookAvatarHelper.isValidCustomFrameCount(legacyFiles.size)) return
        val setId = "custom_migrated"
        val targetDir = File(libraryDir, setId)
        if (!targetDir.exists()) targetDir.mkdirs()
        legacyFiles.forEachIndexed { idx, file ->
            file.copyTo(File(targetDir, "${FRAME_PREFIX}${idx}.png"), overwrite = true)
            file.delete()
        }
        val meta = loadCustomSetMetadata().toMutableList()
        if (meta.none { it.first == setId }) {
            meta.add(setId to "Saved Custom Avatar")
            saveCustomSetMetadata(meta)
        }
        if (!prefs.contains(KEY_ACTIVE_ANIMATION_ID)) {
            setActiveAnimationId(setId)
        }
    }

    private fun loadCustomSetMetadata(): List<Pair<String, String>> {
        val raw = prefs.getString(KEY_CUSTOM_SETS_META, null) ?: return emptyList()
        return raw.split("\n")
            .mapNotNull { line ->
                val parts = line.split("\t", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    parts[0] to parts[1]
                } else {
                    null
                }
            }
    }

    private fun saveCustomSetMetadata(items: List<Pair<String, String>>) {
        val serialized = items.joinToString("\n") { (id, name) ->
            "${id.replace("\t", "")}\t${name.replace("\n", " ").replace("\t", " ")}"
        }
        prefs.edit().putString(KEY_CUSTOM_SETS_META, serialized).apply()
    }

    fun loadTransform(): AvatarTransform {
        val raw = AvatarTransform(
            scale = prefs.getFloat(KEY_SCALE, FlipbookAvatarHelper.DEFAULT_SCALE),
            offsetX = prefs.getFloat(KEY_OFFSET_X, FlipbookAvatarHelper.DEFAULT_OFFSET_X),
            offsetY = prefs.getFloat(KEY_OFFSET_Y, FlipbookAvatarHelper.DEFAULT_OFFSET_Y),
            flipHorizontal = prefs.getBoolean(KEY_FLIP_HORIZONTAL, false)
        )
        return FlipbookAvatarHelper.clampTransform(raw)
    }

    fun saveTransform(transform: AvatarTransform) {
        val safe = FlipbookAvatarHelper.clampTransform(transform)
        prefs.edit()
            .putFloat(KEY_SCALE, safe.scale)
            .putFloat(KEY_OFFSET_X, safe.offsetX)
            .putFloat(KEY_OFFSET_Y, safe.offsetY)
            .putBoolean(KEY_FLIP_HORIZONTAL, safe.flipHorizontal)
            .apply()
    }

    /**
     * Returns the saved custom PNG frame files in order if a valid 2–4 frame set exists.
     */
    fun loadCustomFrameFiles(): List<File> {
        val dir = framesDir
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val files = dir.listFiles { file ->
            file.isFile && file.name.startsWith(FRAME_PREFIX) && file.name.endsWith(".png")
        }?.sortedBy { it.name } ?: emptyList()

        return if (FlipbookAvatarHelper.isValidCustomFrameCount(files.size)) {
            files
        } else {
            emptyList()
        }
    }

    /**
     * Decodes and saves 2–4 user-picked PNG frames into private app storage,
     * downscaling oversized images so they stay crisp and memory-friendly.
     */
    fun saveCustomFramesFromUris(uris: List<Uri>): Result<Int> {
        if (!FlipbookAvatarHelper.isValidCustomFrameCount(uris.size)) {
            return Result.failure(
                IllegalArgumentException(
                    "Please pick between ${FlipbookAvatarHelper.MIN_CUSTOM_FRAMES} and ${FlipbookAvatarHelper.MAX_CUSTOM_FRAMES} PNG images."
                )
            )
        }

        val decodedBitmaps = mutableListOf<Bitmap>()
        try {
            for (uri in uris) {
                val bitmap = decodeScaledBitmap(uri, MAX_FRAME_DIMENSION_PX)
                    ?: return Result.failure(
                        IllegalArgumentException("One or more selected files could not be read as an image.")
                    )
                decodedBitmaps.add(bitmap)
            }

            val dir = framesDir
            if (!dir.exists()) {
                dir.mkdirs()
            }
            // Remove any previous custom frames before writing the new set.
            dir.listFiles()?.forEach { it.delete() }

            decodedBitmaps.forEachIndexed { index, bitmap ->
                val outFile = File(dir, "${FRAME_PREFIX}${index}.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
            }

            return Result.success(decodedBitmaps.size)
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            decodedBitmaps.forEach { it.recycle() }
        }
    }

    /**
     * Deletes all custom avatar frames so the app returns to the built-in default avatar.
     */
    fun clearCustomFrames() {
        val dir = framesDir
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxDimensionPx: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: return null

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) return null

        var sampleSize = 1
        while (srcWidth / (sampleSize * 2) >= maxDimensionPx &&
            srcHeight / (sampleSize * 2) >= maxDimensionPx
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide <= maxDimensionPx) return decoded

        val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
        val targetWidth = max(1, (decoded.width * scale).toInt())
        val targetHeight = max(1, (decoded.height * scale).toInt())
        val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }

    companion object {
        private const val PREFS_NAME = "cyns_nano_flipbook_avatar_prefs"
        private const val KEY_SHOW_AVATAR = "show_flipbook_avatar"
        private const val KEY_SCALE = "avatar_scale"
        private const val KEY_OFFSET_X = "avatar_offset_x"
        private const val KEY_OFFSET_Y = "avatar_offset_y"
        private const val KEY_FLIP_HORIZONTAL = "avatar_flip_horizontal"
        private const val KEY_SPEED_MULTIPLIER = "avatar_speed_multiplier"
        private const val KEY_ACTIVE_ANIMATION_ID = "avatar_active_animation_id"
        private const val KEY_CUSTOM_SETS_META = "avatar_custom_sets_meta"
        private const val FRAMES_DIR_NAME = "flipbook_avatar_frames"
        private const val LIBRARY_DIR_NAME = "flipbook_avatar_library"
        private const val FRAME_PREFIX = "frame_"
        private const val MAX_FRAME_DIMENSION_PX = 2048
    }
}
