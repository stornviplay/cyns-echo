package com.example.cynsnano

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPlaylistEntry(
    val trackUriString: String,
    val displayName: String,
    val title: String,
    val artist: String,
    val album: String,
    val addedAtMs: Long,
    val position: Int,
    val linkToNext: Boolean
)

data class BackupPlaylist(
    val name: String,
    val createdAtMs: Long,
    val entries: List<BackupPlaylistEntry>
)

data class BackupManualBpm(
    val trackUriString: String,
    val manualBpm: Int
)

data class BackupListeningEvent(
    val trackUriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val listenedMs: Long,
    val playedAtMs: Long,
    val countedAsPlay: Boolean
)

data class BackupTrackEqOverride(
    val trackUriString: String,
    val isEnabled: Boolean,
    val selectedPresetIndex: Int,
    val customBandLevelsSerialized: String
)

data class BackupTrackTempoOverride(
    val trackUriString: String,
    val baseBpm: Int,
    val customBpm: Int,
    val isEnabled: Boolean
)

data class NanoBackupData(
    val schemaVersion: Int = BackupHelper.CURRENT_SCHEMA_VERSION,
    val exportedAtMs: Long,
    val playlists: List<BackupPlaylist>,
    val manualBpmOverrides: List<BackupManualBpm>,
    val listeningEvents: List<BackupListeningEvent>,
    val trackEqOverrides: List<BackupTrackEqOverride> = emptyList(),
    val trackTempoOverrides: List<BackupTrackTempoOverride> = emptyList()
)

sealed class BackupParseResult {
    data class Success(val data: NanoBackupData) : BackupParseResult()
    data class Error(val message: String) : BackupParseResult()
}

object BackupHelper {
    const val APP_ID = "cyns_echo"
    private val ACCEPTED_APP_IDS = setOf(APP_ID, "cyns_nano")
    const val CURRENT_SCHEMA_VERSION = 1

    fun suggestedBackupFileName(nowMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return "cyns_echo_backup_${formatter.format(Date(nowMs))}.json"
    }

    fun formatSummary(data: NanoBackupData): String {
        val parts = mutableListOf(
            "${data.playlists.size} ${if (data.playlists.size == 1) "playlist" else "playlists"}",
            "${data.manualBpmOverrides.size} ${if (data.manualBpmOverrides.size == 1) "BPM override" else "BPM overrides"}",
            "${data.listeningEvents.size} ${if (data.listeningEvents.size == 1) "listening event" else "listening events"}"
        )
        if (data.trackEqOverrides.isNotEmpty()) {
            parts.add("${data.trackEqOverrides.size} track EQ")
        }
        if (data.trackTempoOverrides.isNotEmpty()) {
            parts.add("${data.trackTempoOverrides.size} live tempo")
        }
        return parts.joinToString(", ")
    }

    fun toJson(data: NanoBackupData): String {
        val sb = StringBuilder(4096)
        sb.append("{\n")
        sb.append("  \"app\": ").append(quote(APP_ID)).append(",\n")
        sb.append("  \"schemaVersion\": ").append(data.schemaVersion).append(",\n")
        sb.append("  \"exportedAtMs\": ").append(data.exportedAtMs).append(",\n")

        sb.append("  \"playlists\": [")
        if (data.playlists.isNotEmpty()) sb.append("\n")
        data.playlists.forEachIndexed { pIdx, playlist ->
            sb.append("    {\n")
            sb.append("      \"name\": ").append(quote(playlist.name)).append(",\n")
            sb.append("      \"createdAtMs\": ").append(playlist.createdAtMs).append(",\n")
            sb.append("      \"entries\": [")
            if (playlist.entries.isNotEmpty()) sb.append("\n")
            playlist.entries.forEachIndexed { eIdx, entry ->
                sb.append("        {\n")
                sb.append("          \"trackUriString\": ").append(quote(entry.trackUriString)).append(",\n")
                sb.append("          \"displayName\": ").append(quote(entry.displayName)).append(",\n")
                sb.append("          \"title\": ").append(quote(entry.title)).append(",\n")
                sb.append("          \"artist\": ").append(quote(entry.artist)).append(",\n")
                sb.append("          \"album\": ").append(quote(entry.album)).append(",\n")
                sb.append("          \"addedAtMs\": ").append(entry.addedAtMs).append(",\n")
                sb.append("          \"position\": ").append(entry.position).append(",\n")
                sb.append("          \"linkToNext\": ").append(entry.linkToNext).append("\n")
                sb.append("        }")
                if (eIdx < playlist.entries.lastIndex) sb.append(",")
                sb.append("\n")
            }
            if (playlist.entries.isNotEmpty()) sb.append("      ")
            sb.append("]\n")
            sb.append("    }")
            if (pIdx < data.playlists.lastIndex) sb.append(",")
            sb.append("\n")
        }
        if (data.playlists.isNotEmpty()) sb.append("  ")
        sb.append("],\n")

        sb.append("  \"manualBpmOverrides\": [")
        if (data.manualBpmOverrides.isNotEmpty()) sb.append("\n")
        data.manualBpmOverrides.forEachIndexed { bIdx, item ->
            sb.append("    {\"trackUriString\": ").append(quote(item.trackUriString))
                .append(", \"manualBpm\": ").append(item.manualBpm).append("}")
            if (bIdx < data.manualBpmOverrides.lastIndex) sb.append(",")
            sb.append("\n")
        }
        if (data.manualBpmOverrides.isNotEmpty()) sb.append("  ")
        sb.append("],\n")

        sb.append("  \"listeningEvents\": [")
        if (data.listeningEvents.isNotEmpty()) sb.append("\n")
        data.listeningEvents.forEachIndexed { lIdx, ev ->
            sb.append("    {\n")
            sb.append("      \"trackUriString\": ").append(quote(ev.trackUriString)).append(",\n")
            sb.append("      \"title\": ").append(quote(ev.title)).append(",\n")
            sb.append("      \"artist\": ").append(quote(ev.artist)).append(",\n")
            sb.append("      \"album\": ").append(quote(ev.album)).append(",\n")
            sb.append("      \"listenedMs\": ").append(ev.listenedMs).append(",\n")
            sb.append("      \"playedAtMs\": ").append(ev.playedAtMs).append(",\n")
            sb.append("      \"countedAsPlay\": ").append(ev.countedAsPlay).append("\n")
            sb.append("    }")
            if (lIdx < data.listeningEvents.lastIndex) sb.append(",")
            sb.append("\n")
        }
        if (data.listeningEvents.isNotEmpty()) sb.append("  ")
        sb.append("],\n")

        sb.append("  \"trackEqOverrides\": [")
        if (data.trackEqOverrides.isNotEmpty()) sb.append("\n")
        data.trackEqOverrides.forEachIndexed { idx, eq ->
            sb.append("    {\"trackUriString\": ").append(quote(eq.trackUriString))
                .append(", \"isEnabled\": ").append(eq.isEnabled)
                .append(", \"selectedPresetIndex\": ").append(eq.selectedPresetIndex)
                .append(", \"customBandLevelsSerialized\": ").append(quote(eq.customBandLevelsSerialized))
                .append("}")
            if (idx < data.trackEqOverrides.lastIndex) sb.append(",")
            sb.append("\n")
        }
        if (data.trackEqOverrides.isNotEmpty()) sb.append("  ")
        sb.append("],\n")

        sb.append("  \"trackTempoOverrides\": [")
        if (data.trackTempoOverrides.isNotEmpty()) sb.append("\n")
        data.trackTempoOverrides.forEachIndexed { idx, tempo ->
            sb.append("    {\"trackUriString\": ").append(quote(tempo.trackUriString))
                .append(", \"baseBpm\": ").append(tempo.baseBpm)
                .append(", \"customBpm\": ").append(tempo.customBpm)
                .append(", \"isEnabled\": ").append(tempo.isEnabled)
                .append("}")
            if (idx < data.trackTempoOverrides.lastIndex) sb.append(",")
            sb.append("\n")
        }
        if (data.trackTempoOverrides.isNotEmpty()) sb.append("  ")
        sb.append("]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun parseBackupJson(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Error("Backup file is empty.")
        }
        val root = try {
            SimpleJsonParser(rawJson).parseRoot()
        } catch (e: IllegalArgumentException) {
            return BackupParseResult.Error("Invalid JSON file: ${e.message ?: "could not parse"}.")
        }

        val rootObj = root as? Map<*, *>
            ?: return BackupParseResult.Error("Backup file must be a JSON object.")

        val appId = rootObj["app"] as? String
        if (appId !in ACCEPTED_APP_IDS) {
            return BackupParseResult.Error("This file is not a Cyn's Echo backup.")
        }

        val schemaVersion = (rootObj["schemaVersion"] as? Number)?.toInt()
            ?: return BackupParseResult.Error("Backup is missing a valid schemaVersion.")
        if (schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
            return BackupParseResult.Error("Unsupported backup version ($schemaVersion). Please update Cyn's Echo.")
        }

        val exportedAtMs = (rootObj["exportedAtMs"] as? Number)?.toLong() ?: 0L

        val playlistsRaw = rootObj["playlists"] as? List<*>
            ?: return BackupParseResult.Error("Backup is missing the playlists section.")
        val playlists = mutableListOf<BackupPlaylist>()
        for ((pIdx, pNode) in playlistsRaw.withIndex()) {
            val pObj = pNode as? Map<*, *>
                ?: return BackupParseResult.Error("Playlist #${pIdx + 1} is malformed.")
            val name = (pObj["name"] as? String)?.trim()
                ?: return BackupParseResult.Error("Playlist #${pIdx + 1} is missing a name.")
            if (name.isEmpty()) {
                return BackupParseResult.Error("Playlist #${pIdx + 1} has an empty name.")
            }
            val createdAtMs = (pObj["createdAtMs"] as? Number)?.toLong() ?: 0L
            val entriesRaw = pObj["entries"] as? List<*>
                ?: return BackupParseResult.Error("Playlist \"$name\" is missing its entries list.")
            val entries = mutableListOf<BackupPlaylistEntry>()
            for ((eIdx, eNode) in entriesRaw.withIndex()) {
                val eObj = eNode as? Map<*, *>
                    ?: return BackupParseResult.Error("Entry #${eIdx + 1} in \"$name\" is malformed.")
                val uri = eObj["trackUriString"] as? String
                    ?: return BackupParseResult.Error("Entry #${eIdx + 1} in \"$name\" is missing trackUriString.")
                val displayName = (eObj["displayName"] as? String) ?: ""
                val title = (eObj["title"] as? String) ?: displayName
                val artist = (eObj["artist"] as? String) ?: TrackMetadataHelper.UNKNOWN_ARTIST
                val album = (eObj["album"] as? String) ?: TrackMetadataHelper.UNKNOWN_ALBUM
                val addedAtMs = (eObj["addedAtMs"] as? Number)?.toLong() ?: 0L
                val position = (eObj["position"] as? Number)?.toInt() ?: eIdx
                val linkToNext = (eObj["linkToNext"] as? Boolean) ?: false
                entries.add(
                    BackupPlaylistEntry(
                        trackUriString = uri,
                        displayName = displayName,
                        title = title,
                        artist = artist,
                        album = album,
                        addedAtMs = addedAtMs,
                        position = position,
                        linkToNext = linkToNext
                    )
                )
            }
            playlists.add(
                BackupPlaylist(
                    name = name,
                    createdAtMs = createdAtMs,
                    entries = entries
                )
            )
        }

        val bpmsRaw = rootObj["manualBpmOverrides"] as? List<*>
            ?: return BackupParseResult.Error("Backup is missing the manualBpmOverrides section.")
        val manualBpms = mutableListOf<BackupManualBpm>()
        for ((bIdx, bNode) in bpmsRaw.withIndex()) {
            val bObj = bNode as? Map<*, *>
                ?: return BackupParseResult.Error("Manual BPM entry #${bIdx + 1} is malformed.")
            val uri = bObj["trackUriString"] as? String
                ?: return BackupParseResult.Error("Manual BPM entry #${bIdx + 1} is missing trackUriString.")
            val bpm = (bObj["manualBpm"] as? Number)?.toInt()
                ?: return BackupParseResult.Error("Manual BPM entry #${bIdx + 1} is missing manualBpm.")
            if (bpm !in 1..400) {
                return BackupParseResult.Error("Manual BPM entry #${bIdx + 1} has an out-of-range BPM ($bpm).")
            }
            manualBpms.add(BackupManualBpm(trackUriString = uri, manualBpm = bpm))
        }

        val eventsRaw = rootObj["listeningEvents"] as? List<*>
            ?: return BackupParseResult.Error("Backup is missing the listeningEvents section.")
        val listeningEvents = mutableListOf<BackupListeningEvent>()
        for ((lIdx, lNode) in eventsRaw.withIndex()) {
            val lObj = lNode as? Map<*, *>
                ?: return BackupParseResult.Error("Listening event #${lIdx + 1} is malformed.")
            val uri = lObj["trackUriString"] as? String
                ?: return BackupParseResult.Error("Listening event #${lIdx + 1} is missing trackUriString.")
            val title = (lObj["title"] as? String) ?: uri
            val artist = (lObj["artist"] as? String) ?: TrackMetadataHelper.UNKNOWN_ARTIST
            val album = (lObj["album"] as? String) ?: TrackMetadataHelper.UNKNOWN_ALBUM
            val listenedMs = (lObj["listenedMs"] as? Number)?.toLong()
                ?: return BackupParseResult.Error("Listening event #${lIdx + 1} is missing listenedMs.")
            if (listenedMs < 0L) {
                return BackupParseResult.Error("Listening event #${lIdx + 1} has negative listenedMs.")
            }
            val playedAtMs = (lObj["playedAtMs"] as? Number)?.toLong() ?: 0L
            val countedAsPlay = (lObj["countedAsPlay"] as? Boolean) ?: false
            listeningEvents.add(
                BackupListeningEvent(
                    trackUriString = uri,
                    title = title,
                    artist = artist,
                    album = album,
                    listenedMs = listenedMs,
                    playedAtMs = playedAtMs,
                    countedAsPlay = countedAsPlay
                )
            )
        }

        val trackEqOverrides = mutableListOf<BackupTrackEqOverride>()
        val eqRaw = rootObj["trackEqOverrides"] as? List<*>
        eqRaw?.forEach { node ->
            val obj = node as? Map<*, *> ?: return@forEach
            val uri = obj["trackUriString"] as? String ?: return@forEach
            val isEnabled = (obj["isEnabled"] as? Boolean) ?: false
            val preset = (obj["selectedPresetIndex"] as? Number)?.toInt() ?: EqualizerState.PRESET_CUSTOM
            val bands = (obj["customBandLevelsSerialized"] as? String) ?: ""
            trackEqOverrides.add(
                BackupTrackEqOverride(
                    trackUriString = uri,
                    isEnabled = isEnabled,
                    selectedPresetIndex = preset,
                    customBandLevelsSerialized = bands
                )
            )
        }

        val trackTempoOverrides = mutableListOf<BackupTrackTempoOverride>()
        val tempoRaw = rootObj["trackTempoOverrides"] as? List<*>
        tempoRaw?.forEach { node ->
            val obj = node as? Map<*, *> ?: return@forEach
            val uri = obj["trackUriString"] as? String ?: return@forEach
            val baseBpm = (obj["baseBpm"] as? Number)?.toInt() ?: return@forEach
            val customBpm = (obj["customBpm"] as? Number)?.toInt() ?: return@forEach
            val isEnabled = (obj["isEnabled"] as? Boolean) ?: true
            trackTempoOverrides.add(
                BackupTrackTempoOverride(
                    trackUriString = uri,
                    baseBpm = baseBpm,
                    customBpm = customBpm,
                    isEnabled = isEnabled
                )
            )
        }

        return BackupParseResult.Success(
            NanoBackupData(
                schemaVersion = schemaVersion,
                exportedAtMs = exportedAtMs,
                playlists = playlists,
                manualBpmOverrides = manualBpms,
                listeningEvents = listeningEvents,
                trackEqOverrides = trackEqOverrides,
                trackTempoOverrides = trackTempoOverrides
            )
        )
    }

    private fun quote(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class SimpleJsonParser(private val input: String) {
        private var pos = 0

        fun parseRoot(): Any? {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            if (pos != input.length) {
                throw IllegalArgumentException("Unexpected trailing characters at position $pos")
            }
            return value
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) {
                throw IllegalArgumentException("Unexpected end of JSON")
            }
            return when (val ch = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '$ch' at position $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val map = LinkedHashMap<String, Any?>()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') {
                    throw IllegalArgumentException("Expected string key at position $pos")
                }
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at position $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val list = mutableListOf<Any?>()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at position $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) {
                            throw IllegalArgumentException("Unterminated escape sequence")
                        }
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) {
                                    throw IllegalArgumentException("Incomplete unicode escape")
                                }
                                val hex = input.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid unicode escape \\u$hex")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            if (pos >= input.length || input[pos] !in '0'..'9') {
                throw IllegalArgumentException("Invalid number at position $start")
            }
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                if (pos >= input.length || input[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid fractional number at position $start")
                }
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                if (pos >= input.length || input[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid exponent at position $start")
                }
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$token'")
            } else {
                token.toLongOrNull() ?: throw IllegalArgumentException("Invalid integer '$token'")
            }
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (input.startsWith(literal, pos)) {
                pos += literal.length
                return value
            }
            throw IllegalArgumentException("Expected '$literal' at position $pos")
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at position $pos")
            }
            pos++
        }
    }
}
