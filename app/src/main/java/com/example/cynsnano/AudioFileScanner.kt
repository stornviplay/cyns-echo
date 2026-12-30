package com.example.cynsnano

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File

data class AudioTrack(
    val displayName: String,
    val uri: Uri? = null,
    val title: String = TrackMetadataHelper.resolveTitle(null, displayName),
    val artist: String = TrackMetadataHelper.UNKNOWN_ARTIST,
    val album: String = TrackMetadataHelper.UNKNOWN_ALBUM,
    val durationMs: Long = 0L,
    val coverArtBytes: ByteArray? = null,
    val lastModifiedMs: Long = 0L,
    val discNumber: Int? = null,
    val trackNumber: Int? = null,
    val detectedBpm: Int? = null,
    val manualBpm: Int? = null,
    val bpmAnalyzed: Boolean = false
) {
    val effectiveBpm: Int?
        get() = TrackCacheHelper.resolveEffectiveBpm(detectedBpm, manualBpm)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioTrack) return false
        return displayName == other.displayName &&
            uri == other.uri &&
            title == other.title &&
            artist == other.artist &&
            album == other.album &&
            durationMs == other.durationMs &&
            coverArtBytes.contentEquals(other.coverArtBytes) &&
            lastModifiedMs == other.lastModifiedMs &&
            discNumber == other.discNumber &&
            trackNumber == other.trackNumber &&
            detectedBpm == other.detectedBpm &&
            manualBpm == other.manualBpm &&
            bpmAnalyzed == other.bpmAnalyzed
    }

    override fun hashCode(): Int {
        var result = displayName.hashCode()
        result = 31 * result + (uri?.hashCode() ?: 0)
        result = 31 * result + title.hashCode()
        result = 31 * result + artist.hashCode()
        result = 31 * result + album.hashCode()
        result = 31 * result + durationMs.hashCode()
        result = 31 * result + (coverArtBytes?.contentHashCode() ?: 0)
        result = 31 * result + lastModifiedMs.hashCode()
        result = 31 * result + (discNumber ?: 0)
        result = 31 * result + (trackNumber ?: 0)
        result = 31 * result + (detectedBpm ?: 0)
        result = 31 * result + (manualBpm ?: 0)
        result = 31 * result + bpmAnalyzed.hashCode()
        return result
    }
}

object AudioFileScanner {
    val SUPPORTED_EXTENSIONS: Set<String> = setOf("mp3", "m4a", "flac", "wav", "ogg")

    fun isSupportedAudioFile(displayName: String?): Boolean {
        if (displayName.isNullOrBlank()) return false
        val dotIndex = displayName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex == displayName.lastIndex) return false
        val extension = displayName.substring(dotIndex + 1).lowercase()
        return extension in SUPPORTED_EXTENSIONS
    }

    fun extractFolderNameFromDocumentId(documentId: String?): String {
        if (documentId.isNullOrBlank()) return "Selected Folder"
        val afterColon = documentId.substringAfterLast(':')
        val trimmed = afterColon.trimEnd('/')
        if (trimmed.isBlank()) return documentId
        return trimmed.substringAfterLast('/')
    }

    fun getFolderDisplayName(context: Context, treeUri: Uri): String {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        try {
            context.contentResolver.query(rootDocUri, projection, null, null, null)?.use { cursor ->
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                if (nameCol >= 0 && cursor.moveToFirst()) {
                    val name = cursor.getString(nameCol)
                    if (!name.isNullOrBlank()) return name
                }
            }
        } catch (_: Exception) {
            // Fall back to parsing the document ID below.
        }
        return extractFolderNameFromDocumentId(rootDocId)
    }

    fun scanAudioFiles(context: Context, treeUri: Uri): List<AudioTrack> {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val results = mutableListOf<AudioTrack>()
        scanDirectory(context, treeUri, rootDocId, results)
        return results.sortedBy { it.title.lowercase() }
    }

    suspend fun loadCachedTracks(
        treeUri: Uri,
        trackCacheDao: TrackCacheDao
    ): List<AudioTrack> {
        val cached = trackCacheDao.getTracksForFolder(treeUri.toString())
        return cached.map { entityToAudioTrack(it) }.sortedBy { it.title.lowercase() }
    }

    suspend fun scanAudioFilesIncremental(
        context: Context,
        treeUri: Uri,
        trackCacheDao: TrackCacheDao
    ): List<AudioTrack> {
        val folderKey = treeUri.toString()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val scannedFiles = mutableListOf<ScannedAudioFile>()
        scanDirectoryFilesOnly(context, treeUri, rootDocId, scannedFiles)

        val existingCached = trackCacheDao.getTracksForFolder(folderKey)
        val existingByUri = existingCached.associateBy { it.uriString }
        val diff = TrackCacheHelper.computeCacheDiff(scannedFiles, existingCached)

        val coverArtDir = File(context.cacheDir, "cover_art").apply { mkdirs() }
        val extractedEntities = mutableListOf<CachedTrackEntity>()
        val extractedTracks = mutableListOf<AudioTrack>()

        for (file in diff.toExtract) {
            val fileUri = Uri.parse(file.uriString)
            val rawTrack = extractTrackMetadata(context, fileUri, file.displayName, file.lastModifiedMs)
            val previous = existingByUri[file.uriString]
            val artPath = saveCoverArtToCache(coverArtDir, file.uriString, rawTrack.coverArtBytes)

            val entity = CachedTrackEntity(
                uriString = file.uriString,
                folderTreeUriString = folderKey,
                displayName = rawTrack.displayName,
                title = rawTrack.title,
                artist = rawTrack.artist,
                album = rawTrack.album,
                durationMs = rawTrack.durationMs,
                lastModifiedMs = rawTrack.lastModifiedMs,
                discNumber = rawTrack.discNumber,
                trackNumber = rawTrack.trackNumber,
                coverArtPath = artPath,
                detectedBpm = null,
                manualBpm = previous?.manualBpm,
                bpmAnalyzed = false
            )
            extractedEntities.add(entity)
            extractedTracks.add(
                rawTrack.copy(
                    detectedBpm = entity.detectedBpm,
                    manualBpm = entity.manualBpm,
                    bpmAnalyzed = entity.bpmAnalyzed
                )
            )
        }

        if (extractedEntities.isNotEmpty()) {
            trackCacheDao.upsertTracks(extractedEntities)
        }
        if (diff.toDeleteUriStrings.isNotEmpty()) {
            for (deletedUri in diff.toDeleteUriStrings) {
                val oldPath = existingByUri[deletedUri]?.coverArtPath
                if (oldPath != null) {
                    try {
                        File(oldPath).delete()
                    } catch (_: Exception) {
                        // Ignore cleanup failures.
                    }
                }
            }
            diff.toDeleteUriStrings.chunked(500).forEach { chunk ->
                trackCacheDao.deleteByUris(chunk)
            }
        }
        trackCacheDao.deleteForOtherFolders(folderKey)

        val unchangedTracks = diff.unchanged.map { entityToAudioTrack(it) }
        return (unchangedTracks + extractedTracks).sortedBy { it.title.lowercase() }
    }

    private fun entityToAudioTrack(entity: CachedTrackEntity): AudioTrack {
        val artBytes = entity.coverArtPath?.let { path ->
            try {
                val file = File(path)
                if (file.exists()) file.readBytes() else null
            } catch (_: Exception) {
                null
            }
        }
        return AudioTrack(
            displayName = entity.displayName,
            uri = Uri.parse(entity.uriString),
            title = entity.title,
            artist = entity.artist,
            album = entity.album,
            durationMs = entity.durationMs,
            coverArtBytes = artBytes,
            lastModifiedMs = entity.lastModifiedMs,
            discNumber = entity.discNumber,
            trackNumber = entity.trackNumber,
            detectedBpm = entity.detectedBpm,
            manualBpm = entity.manualBpm,
            bpmAnalyzed = entity.bpmAnalyzed
        )
    }

    private fun saveCoverArtToCache(
        coverArtDir: File,
        uriString: String,
        coverArtBytes: ByteArray?
    ): String? {
        val file = File(coverArtDir, TrackCacheHelper.coverArtCacheFileName(uriString))
        if (coverArtBytes == null || coverArtBytes.isEmpty()) {
            if (file.exists()) {
                try {
                    file.delete()
                } catch (_: Exception) {
                    // Ignore cleanup failures.
                }
            }
            return null
        }
        return try {
            file.writeBytes(coverArtBytes)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun scanDirectoryFilesOnly(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String,
        results: MutableList<ScannedAudioFile>
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            parentDocumentId
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modifiedCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

            while (cursor.moveToNext()) {
                if (idCol < 0 || nameCol < 0 || mimeCol < 0) continue
                val docId = cursor.getString(idCol) ?: continue
                val displayName = cursor.getString(nameCol)
                val mimeType = cursor.getString(mimeCol)
                val lastModifiedMs = if (modifiedCol >= 0 && !cursor.isNull(modifiedCol)) {
                    cursor.getLong(modifiedCol)
                } else {
                    0L
                }

                if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    scanDirectoryFilesOnly(context, treeUri, docId, results)
                } else if (isSupportedAudioFile(displayName)) {
                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    results.add(
                        ScannedAudioFile(
                            uriString = fileUri.toString(),
                            displayName = displayName!!,
                            lastModifiedMs = lastModifiedMs
                        )
                    )
                }
            }
        }
    }

    private fun extractTrackMetadata(
        context: Context,
        uri: Uri,
        displayName: String,
        lastModifiedMs: Long
    ): AudioTrack {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val rawTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val rawArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val rawAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val rawDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val rawDiscNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
            val rawTrackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
            val artwork = retriever.embeddedPicture

            AudioTrack(
                displayName = displayName,
                uri = uri,
                title = TrackMetadataHelper.resolveTitle(rawTitle, displayName),
                artist = TrackMetadataHelper.resolveArtist(rawArtist),
                album = TrackMetadataHelper.resolveAlbum(rawAlbum),
                durationMs = TrackMetadataHelper.parseDurationMs(rawDuration),
                coverArtBytes = artwork,
                lastModifiedMs = lastModifiedMs,
                discNumber = TrackMetadataHelper.parsePositiveNumber(rawDiscNumber),
                trackNumber = TrackMetadataHelper.parsePositiveNumber(rawTrackNumber)
            )
        } catch (_: Exception) {
            AudioTrack(
                displayName = displayName,
                uri = uri,
                lastModifiedMs = lastModifiedMs
            )
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
                // Ignore release errors on malformed files.
            }
        }
    }

    private fun scanDirectory(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String,
        results: MutableList<AudioTrack>
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            parentDocumentId
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modifiedCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

            while (cursor.moveToNext()) {
                if (idCol < 0 || nameCol < 0 || mimeCol < 0) continue
                val docId = cursor.getString(idCol) ?: continue
                val displayName = cursor.getString(nameCol)
                val mimeType = cursor.getString(mimeCol)
                val lastModifiedMs = if (modifiedCol >= 0 && !cursor.isNull(modifiedCol)) {
                    cursor.getLong(modifiedCol)
                } else {
                    0L
                }

                if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    scanDirectory(context, treeUri, docId, results)
                } else if (isSupportedAudioFile(displayName)) {
                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    results.add(
                        extractTrackMetadata(context, fileUri, displayName!!, lastModifiedMs)
                    )
                }
            }
        }
    }
}
