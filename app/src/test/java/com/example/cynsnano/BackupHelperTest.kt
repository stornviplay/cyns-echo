package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupHelperTest {

    @Test
    fun roundTrip_preservesPlaylistsLinksManualBpmsAndStats() {
        val original = NanoBackupData(
            schemaVersion = BackupHelper.CURRENT_SCHEMA_VERSION,
            exportedAtMs = 1_766_700_000_000L,
            playlists = listOf(
                BackupPlaylist(
                    name = "Night \"Drive\" 日本語",
                    createdAtMs = 1_766_600_000_000L,
                    entries = listOf(
                        BackupPlaylistEntry(
                            trackUriString = "content://music/1",
                            displayName = "track_1.mp3",
                            title = "Intro \\ Track",
                            artist = "Artist A",
                            album = "Album 1",
                            addedAtMs = 1_766_600_001_000L,
                            position = 0,
                            linkToNext = true
                        ),
                        BackupPlaylistEntry(
                            trackUriString = "content://music/2",
                            displayName = "track_2.mp3",
                            title = "Main Song",
                            artist = "Artist A",
                            album = "Album 1",
                            addedAtMs = 1_766_600_002_000L,
                            position = 1,
                            linkToNext = false
                        )
                    )
                )
            ),
            manualBpmOverrides = listOf(
                BackupManualBpm(trackUriString = "content://music/1", manualBpm = 124)
            ),
            listeningEvents = listOf(
                BackupListeningEvent(
                    trackUriString = "content://music/1",
                    title = "Intro \\ Track",
                    artist = "Artist A",
                    album = "Album 1",
                    listenedMs = 195_000L,
                    playedAtMs = 1_766_650_000_000L,
                    countedAsPlay = true
                )
            )
        )

        val json = BackupHelper.toJson(original)
        val parsed = BackupHelper.parseBackupJson(json)
        assertTrue("Expected Success but got $parsed", parsed is BackupParseResult.Success)
        val restored = (parsed as BackupParseResult.Success).data
        assertEquals(original, restored)
    }

    @Test
    fun roundTrip_handlesEmptyBackupCleanly() {
        val empty = NanoBackupData(
            exportedAtMs = 1000L,
            playlists = emptyList(),
            manualBpmOverrides = emptyList(),
            listeningEvents = emptyList()
        )
        val json = BackupHelper.toJson(empty)
        val parsed = BackupHelper.parseBackupJson(json)
        assertTrue(parsed is BackupParseResult.Success)
        assertEquals(empty, (parsed as BackupParseResult.Success).data)
    }

    @Test
    fun parseBackupJson_acceptsLegacyCynsNanoBackup() {
        val legacyJson = """
            {
              "app": "cyns_nano",
              "schemaVersion": 1,
              "exportedAtMs": 12345,
              "playlists": [],
              "manualBpmOverrides": [{"trackUriString": "uri://legacy", "manualBpm": 128}],
              "listeningEvents": []
            }
        """.trimIndent()
        val parsed = BackupHelper.parseBackupJson(legacyJson)
        assertTrue(parsed is BackupParseResult.Success)
        val data = (parsed as BackupParseResult.Success).data
        assertEquals(1, data.manualBpmOverrides.size)
        assertEquals(128, data.manualBpmOverrides[0].manualBpm)
    }

    @Test
    fun parseBackupJson_rejectsCorruptedOrWrongAppJson() {
        assertTrue(BackupHelper.parseBackupJson("") is BackupParseResult.Error)
        assertTrue(BackupHelper.parseBackupJson("{not valid json") is BackupParseResult.Error)
        assertTrue(BackupHelper.parseBackupJson("{\"app\":\"other_app\",\"schemaVersion\":1}") is BackupParseResult.Error)
        assertTrue(
            BackupHelper.parseBackupJson(
                "{\"app\":\"cyns_nano\",\"schemaVersion\":99,\"playlists\":[],\"manualBpmOverrides\":[],\"listeningEvents\":[]}"
            ) is BackupParseResult.Error
        )
    }

    @Test
    fun parseBackupJson_rejectsInvalidBpmOrNegativeDuration() {
        val badBpm = """
            {
              "app": "cyns_nano",
              "schemaVersion": 1,
              "exportedAtMs": 1,
              "playlists": [],
              "manualBpmOverrides": [{"trackUriString": "uri://1", "manualBpm": 999}],
              "listeningEvents": []
            }
        """.trimIndent()
        assertTrue(BackupHelper.parseBackupJson(badBpm) is BackupParseResult.Error)

        val badDuration = """
            {
              "app": "cyns_nano",
              "schemaVersion": 1,
              "exportedAtMs": 1,
              "playlists": [],
              "manualBpmOverrides": [],
              "listeningEvents": [{"trackUriString": "uri://1", "title": "A", "artist": "B", "album": "C", "listenedMs": -5, "playedAtMs": 1, "countedAsPlay": false}]
            }
        """.trimIndent()
        assertTrue(BackupHelper.parseBackupJson(badDuration) is BackupParseResult.Error)
    }

    @Test
    fun formatSummary_pluralizesCorrectly() {
        val single = NanoBackupData(
            exportedAtMs = 1L,
            playlists = listOf(BackupPlaylist("Favs", 1L, emptyList())),
            manualBpmOverrides = listOf(BackupManualBpm("uri://1", 120)),
            listeningEvents = listOf(BackupListeningEvent("uri://1", "A", "B", "C", 60_000L, 1L, true))
        )
        assertEquals("1 playlist, 1 BPM override, 1 listening event", BackupHelper.formatSummary(single))
    }

    @Test
    fun roundTripJson_preservesTrackEqAndTempoOverrides() {
        val original = NanoBackupData(
            exportedAtMs = 12345L,
            playlists = emptyList(),
            manualBpmOverrides = emptyList(),
            listeningEvents = emptyList(),
            trackEqOverrides = listOf(
                BackupTrackEqOverride("uri://song1", isEnabled = true, selectedPresetIndex = 2, customBandLevelsSerialized = "100,0,-100")
            ),
            trackTempoOverrides = listOf(
                BackupTrackTempoOverride("uri://song1", baseBpm = 120, customBpm = 135, isEnabled = true)
            )
        )
        val json = BackupHelper.toJson(original)
        val parsed = BackupHelper.parseBackupJson(json)
        assertTrue(parsed is BackupParseResult.Success)
        val restored = (parsed as BackupParseResult.Success).data
        assertEquals(original.trackEqOverrides, restored.trackEqOverrides)
        assertEquals(original.trackTempoOverrides, restored.trackTempoOverrides)
    }
}
