package com.example.cynsnano

import java.security.MessageDigest

data class ScannedAudioFile(
    val uriString: String,
    val displayName: String,
    val lastModifiedMs: Long
)

data class CacheDiffResult(
    val unchanged: List<CachedTrackEntity>,
    val toExtract: List<ScannedAudioFile>,
    val toDeleteUriStrings: List<String>
)

object TrackCacheHelper {

    fun computeCacheDiff(
        scannedFiles: List<ScannedAudioFile>,
        cachedEntries: List<CachedTrackEntity>
    ): CacheDiffResult {
        val cachedByUri = cachedEntries.associateBy { it.uriString }
        val scannedUris = HashSet<String>(scannedFiles.size)

        val unchanged = mutableListOf<CachedTrackEntity>()
        val toExtract = mutableListOf<ScannedAudioFile>()

        for (file in scannedFiles) {
            scannedUris.add(file.uriString)
            val existing = cachedByUri[file.uriString]
            if (existing != null &&
                existing.lastModifiedMs == file.lastModifiedMs &&
                existing.displayName == file.displayName
            ) {
                unchanged.add(existing)
            } else {
                toExtract.add(file)
            }
        }

        val toDeleteUriStrings = cachedEntries
            .filter { it.uriString !in scannedUris }
            .map { it.uriString }

        return CacheDiffResult(
            unchanged = unchanged,
            toExtract = toExtract,
            toDeleteUriStrings = toDeleteUriStrings
        )
    }

    fun coverArtCacheFileName(uriString: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uriString.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "$hex.img"
    }

    fun resolveEffectiveBpm(detectedBpm: Int?, manualBpm: Int?): Int? {
        return manualBpm ?: detectedBpm
    }
}
