package com.example.cynsnano

import androidx.media3.common.C
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

object AudioFormatHelper {

    private val losslessFormats = setOf("FLAC", "WAV", "ALAC", "AIFF", "PCM")

    fun resolveFormatName(mimeType: String?, fileNameFallback: String? = null): String? {
        val mime = mimeType?.lowercase(Locale.US)?.trim()
        val fromMime = when {
            mime == null -> null
            mime.contains("flac") -> "FLAC"
            mime.contains("mpeg") || mime.contains("mp3") -> "MP3"
            mime.contains("mp4a") || mime.contains("aac") -> "AAC"
            mime.contains("opus") -> "OPUS"
            mime.contains("vorbis") -> "OGG"
            mime.contains("alac") -> "ALAC"
            mime.contains("wav") || mime.contains("x-wav") -> "WAV"
            mime.contains("raw") || mime.contains("pcm") -> {
                val ext = extensionLabel(fileNameFallback)
                ext ?: "WAV"
            }
            else -> null
        }
        return fromMime ?: extensionLabel(fileNameFallback)
    }

    fun pcmEncodingToBitDepth(pcmEncoding: Int): Int? = when (pcmEncoding) {
        C.ENCODING_PCM_8BIT -> 8
        C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> 16
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 24
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN, C.ENCODING_PCM_FLOAT -> 32
        else -> null
    }

    fun formatSampleRateKhz(sampleRateHz: Int): String? {
        if (sampleRateHz <= 0) return null
        val khz = sampleRateHz / 1000.0
        return if (sampleRateHz % 1000 == 0) {
            "${sampleRateHz / 1000} kHz"
        } else {
            String.format(Locale.US, "%.1f kHz", khz)
        }
    }

    fun formatBadge(
        mimeType: String?,
        sampleRateHz: Int,
        bitrateBps: Int,
        pcmBitDepth: Int?,
        fileNameFallback: String? = null
    ): String? {
        val formatName = resolveFormatName(mimeType, fileNameFallback) ?: return null
        val khzLabel = formatSampleRateKhz(sampleRateHz)
        val kbps = if (bitrateBps > 0) (bitrateBps + 500) / 1000 else 0

        if (formatName in losslessFormats) {
            val spec = when {
                pcmBitDepth != null && khzLabel != null -> "${pcmBitDepth}-bit / $khzLabel"
                khzLabel != null -> khzLabel
                pcmBitDepth != null -> "${pcmBitDepth}-bit"
                kbps > 0 -> "$kbps kbps"
                else -> null
            }
            return if (spec != null) "$formatName • $spec" else formatName
        }

        val spec = when {
            kbps > 0 -> "$kbps kbps"
            khzLabel != null -> khzLabel
            else -> null
        }
        return if (spec != null) "$formatName • $spec" else formatName
    }

    private fun extensionLabel(fileName: String?): String? {
        val ext = fileName
            ?.substringAfterLast('.', "")
            ?.trim()
            ?.lowercase(Locale.US)
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        return when (ext) {
            "flac" -> "FLAC"
            "mp3" -> "MP3"
            "m4a", "aac" -> "AAC"
            "wav" -> "WAV"
            "ogg" -> "OGG"
            "opus" -> "OPUS"
            "aiff", "aif" -> "AIFF"
            else -> null
        }
    }
}

object AudioFormatStateHolder {
    private val _badgeLabel = MutableStateFlow<String?>(null)
    val badgeLabel: StateFlow<String?> = _badgeLabel.asStateFlow()

    fun update(label: String?) {
        _badgeLabel.value = label
    }

    fun reset() {
        _badgeLabel.value = null
    }
}
