package com.example.cynsnano

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_entries",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playlistId"])]
)
data class PlaylistEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistId: Long,
    val trackUriString: String,
    val displayName: String,
    val title: String,
    val artist: String,
    val album: String,
    val addedAtMs: Long = System.currentTimeMillis(),
    val position: Int = 0,
    val linkToNext: Boolean = false
)

data class PlaylistWithEntries(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val entries: List<PlaylistEntryEntity>
)

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC, id DESC")
    fun observePlaylistsWithEntries(): Flow<List<PlaylistWithEntries>>

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAtMs ASC, id ASC")
    suspend fun getAllPlaylistsWithEntries(): List<PlaylistWithEntries>

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY position ASC, addedAtMs ASC, id ASC")
    suspend fun getEntriesForPlaylist(playlistId: Long): List<PlaylistEntryEntity>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun getNextPosition(playlistId: Long): Int

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Insert
    suspend fun insertEntry(entry: PlaylistEntryEntity): Long

    @Update
    suspend fun updateEntries(entries: List<PlaylistEntryEntity>)

    @Query("DELETE FROM playlist_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Long)
}

@Entity(
    tableName = "cached_tracks",
    indices = [Index(value = ["folderTreeUriString"])]
)
data class CachedTrackEntity(
    @PrimaryKey val uriString: String,
    val folderTreeUriString: String,
    val displayName: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val lastModifiedMs: Long,
    val discNumber: Int? = null,
    val trackNumber: Int? = null,
    val coverArtPath: String? = null,
    val detectedBpm: Int? = null,
    val manualBpm: Int? = null,
    val bpmAnalyzed: Boolean = false
)

@Dao
interface TrackCacheDao {
    @Query("SELECT * FROM cached_tracks WHERE folderTreeUriString = :folderTreeUriString")
    suspend fun getTracksForFolder(folderTreeUriString: String): List<CachedTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<CachedTrackEntity>)

    @Query("DELETE FROM cached_tracks WHERE uriString IN (:uriStrings)")
    suspend fun deleteByUris(uriStrings: List<String>)

    @Query("DELETE FROM cached_tracks WHERE folderTreeUriString != :folderTreeUriString")
    suspend fun deleteForOtherFolders(folderTreeUriString: String)

    @Query("UPDATE cached_tracks SET detectedBpm = :detectedBpm, bpmAnalyzed = :analyzed WHERE uriString = :uriString")
    suspend fun updateDetectedBpm(uriString: String, detectedBpm: Int?, analyzed: Boolean)

    @Query("UPDATE cached_tracks SET manualBpm = :manualBpm WHERE uriString = :uriString")
    suspend fun updateManualBpm(uriString: String, manualBpm: Int?)

    @Query("SELECT * FROM cached_tracks WHERE manualBpm IS NOT NULL")
    suspend fun getTracksWithManualBpm(): List<CachedTrackEntity>

    @Query("UPDATE cached_tracks SET manualBpm = NULL")
    suspend fun clearAllManualBpms()

    @Query("UPDATE cached_tracks SET detectedBpm = NULL, bpmAnalyzed = 0 WHERE folderTreeUriString = :folderTreeUriString")
    suspend fun resetBpmAnalysis(folderTreeUriString: String)
}

@Entity(
    tableName = "listening_events",
    indices = [
        Index(value = ["playedAtMs"]),
        Index(value = ["trackUriString"])
    ]
)
data class ListeningEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackUriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val listenedMs: Long,
    val playedAtMs: Long,
    val countedAsPlay: Boolean
)

@Dao
interface ListeningStatsDao {
    @Query("SELECT * FROM listening_events ORDER BY playedAtMs DESC, id DESC")
    fun observeAllEvents(): Flow<List<ListeningEventEntity>>

    @Query("SELECT * FROM listening_events ORDER BY playedAtMs ASC, id ASC")
    suspend fun getAllEvents(): List<ListeningEventEntity>

    @Insert
    suspend fun insertEvent(event: ListeningEventEntity): Long

    @Insert
    suspend fun insertEvents(events: List<ListeningEventEntity>)

    @Query("DELETE FROM listening_events")
    suspend fun clearAll()
}

@Entity(tableName = "track_eq_overrides")
data class TrackEqOverrideEntity(
    @PrimaryKey
    val trackUriString: String,
    val isEnabled: Boolean,
    val selectedPresetIndex: Int,
    val customBandLevelsSerialized: String
)

@Dao
interface TrackEqOverrideDao {
    @Query("SELECT * FROM track_eq_overrides WHERE trackUriString = :trackUriString LIMIT 1")
    suspend fun getByUri(trackUriString: String): TrackEqOverrideEntity?

    @Query("SELECT * FROM track_eq_overrides")
    suspend fun getAll(): List<TrackEqOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: TrackEqOverrideEntity)

    @Query("DELETE FROM track_eq_overrides WHERE trackUriString = :trackUriString")
    suspend fun deleteByUri(trackUriString: String)

    @Query("DELETE FROM track_eq_overrides")
    suspend fun clearAll()
}

@Entity(tableName = "track_tempo_overrides")
data class TrackTempoOverrideEntity(
    @PrimaryKey
    val trackUriString: String,
    val baseBpm: Int,
    val customBpm: Int,
    val isEnabled: Boolean
)

@Dao
interface TrackTempoOverrideDao {
    @Query("SELECT * FROM track_tempo_overrides WHERE trackUriString = :trackUriString LIMIT 1")
    suspend fun getByUri(trackUriString: String): TrackTempoOverrideEntity?

    @Query("SELECT * FROM track_tempo_overrides")
    suspend fun getAll(): List<TrackTempoOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: TrackTempoOverrideEntity)

    @Query("DELETE FROM track_tempo_overrides WHERE trackUriString = :trackUriString")
    suspend fun deleteByUri(trackUriString: String)

    @Query("DELETE FROM track_tempo_overrides")
    suspend fun clearAll()
}

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        CachedTrackEntity::class,
        ListeningEventEntity::class,
        TrackEqOverrideEntity::class,
        TrackTempoOverrideEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class NanoDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun trackCacheDao(): TrackCacheDao
    abstract fun listeningStatsDao(): ListeningStatsDao
    abstract fun trackEqOverrideDao(): TrackEqOverrideDao
    abstract fun trackTempoOverrideDao(): TrackTempoOverrideDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE playlist_entries ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE playlist_entries ADD COLUMN linkToNext INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE playlist_entries
                    SET position = (
                        SELECT COUNT(*)
                        FROM playlist_entries AS earlier
                        WHERE earlier.playlistId = playlist_entries.playlistId
                          AND (
                            earlier.addedAtMs < playlist_entries.addedAtMs
                            OR (earlier.addedAtMs = playlist_entries.addedAtMs AND earlier.id < playlist_entries.id)
                          )
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_tracks` (
                        `uriString` TEXT NOT NULL,
                        `folderTreeUriString` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `lastModifiedMs` INTEGER NOT NULL,
                        `discNumber` INTEGER,
                        `trackNumber` INTEGER,
                        `coverArtPath` TEXT,
                        `detectedBpm` INTEGER,
                        `manualBpm` INTEGER,
                        `bpmAnalyzed` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`uriString`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cached_tracks_folderTreeUriString` ON `cached_tracks` (`folderTreeUriString`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `listening_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackUriString` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `listenedMs` INTEGER NOT NULL,
                        `playedAtMs` INTEGER NOT NULL,
                        `countedAsPlay` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_listening_events_playedAtMs` ON `listening_events` (`playedAtMs`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_listening_events_trackUriString` ON `listening_events` (`trackUriString`)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_eq_overrides` (
                        `trackUriString` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `selectedPresetIndex` INTEGER NOT NULL,
                        `customBandLevelsSerialized` TEXT NOT NULL,
                        PRIMARY KEY(`trackUriString`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_tempo_overrides` (
                        `trackUriString` TEXT NOT NULL,
                        `baseBpm` INTEGER NOT NULL,
                        `customBpm` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        PRIMARY KEY(`trackUriString`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: NanoDatabase? = null

        fun getInstance(context: Context): NanoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NanoDatabase::class.java,
                    "cyns_nano.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
