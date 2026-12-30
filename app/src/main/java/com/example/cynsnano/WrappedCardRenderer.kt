package com.example.cynsnano

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object WrappedCardRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun renderAndShare(context: Context, wrapped: WrappedSummary): Boolean {
        return try {
            val bitmap = renderBitmap(wrapped)
            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val outFile = File(sharedDir, "cyns_echo_wrapped.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Cyn's Echo — Offline Wrapped (${wrapped.periodLabel})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Offline Wrapped")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun renderBitmap(wrapped: WrappedSummary): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(
                    Color.parseColor("#141926"),
                    Color.parseColor("#1F2A44"),
                    Color.parseColor("#2A1F3D")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Inner card container
        val cardRect = RectF(64f, 64f, WIDTH - 64f, HEIGHT - 64f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22FFFFFF")
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#44FFFFFF")
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val padX = 120f
        val maxTextWidth = WIDTH - (padX * 2f)

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#90CAF9")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("CYN'S ECHO", padX, 160f, brandPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Offline Wrapped", padX, 248f, titlePaint)

        val periodPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFFFFFF")
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(wrapped.periodLabel, padX, 306f, periodPaint)

        // Metrics row
        val metricValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metricLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B3FFFFFF")
            textSize = 30f
        }

        val timeText = ListeningStatsHelper.formatListeningDuration(wrapped.totalListenedMs)
        canvas.drawText(timeText, padX, 440f, metricValuePaint)
        canvas.drawText("Listening Time", padX, 486f, metricLabelPaint)

        val col2X = WIDTH / 2f + 20f
        canvas.drawText(wrapped.totalPlays.toString(), col2X, 440f, metricValuePaint)
        canvas.drawText("Completed Plays", col2X, 486f, metricLabelPaint)

        // Divider
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33FFFFFF")
            strokeWidth = 2f
        }
        canvas.drawLine(padX, 540f, WIDTH - padX, 540f, dividerPaint)

        val sectionLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#90CAF9")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val highlightValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val highlightSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFFFFFF")
            textSize = 32f
        }

        var y = 620f
        y = drawHighlight(
            canvas = canvas,
            x = padX,
            y = y,
            maxWidth = maxTextWidth,
            label = "TOP TRACK",
            primary = wrapped.topTrack?.title ?: "—",
            secondary = wrapped.topTrack?.let {
                "${it.artist}  •  ${it.playCount} ${if (it.playCount == 1) "play" else "plays"}"
            },
            labelPaint = sectionLabelPaint,
            primaryPaint = highlightValuePaint,
            secondaryPaint = highlightSubPaint
        )

        y += 56f
        y = drawHighlight(
            canvas = canvas,
            x = padX,
            y = y,
            maxWidth = maxTextWidth,
            label = "TOP ARTIST",
            primary = wrapped.topArtist?.artist ?: "—",
            secondary = wrapped.topArtist?.let {
                "${it.playCount} ${if (it.playCount == 1) "play" else "plays"}  •  ${ListeningStatsHelper.formatListeningDuration(it.totalListenedMs)}"
            },
            labelPaint = sectionLabelPaint,
            primaryPaint = highlightValuePaint,
            secondaryPaint = highlightSubPaint
        )

        y += 56f
        drawHighlight(
            canvas = canvas,
            x = padX,
            y = y,
            maxWidth = maxTextWidth,
            label = "PLAYLIST STAPLE",
            primary = wrapped.topPlaylistStaple?.title ?: "—",
            secondary = wrapped.topPlaylistStaple?.let {
                "${it.artist}  •  ${it.playlistCount} ${if (it.playlistCount == 1) "playlist" else "playlists"}"
            },
            labelPaint = sectionLabelPaint,
            primaryPaint = highlightValuePaint,
            secondaryPaint = highlightSubPaint
        )

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#88FFFFFF")
            textSize = 26f
        }
        canvas.drawText("Generated 100% offline on device", padX, HEIGHT - 120f, footerPaint)

        return bitmap
    }

    private fun drawHighlight(
        canvas: Canvas,
        x: Float,
        y: Float,
        maxWidth: Float,
        label: String,
        primary: String,
        secondary: String?,
        labelPaint: TextPaint,
        primaryPaint: TextPaint,
        secondaryPaint: TextPaint
    ): Float {
        canvas.drawText(label, x, y, labelPaint)
        val ellipsizedPrimary = TextUtils.ellipsize(primary, primaryPaint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedPrimary, x, y + 54f, primaryPaint)
        if (!secondary.isNullOrBlank()) {
            val ellipsizedSecondary = TextUtils.ellipsize(secondary, secondaryPaint, maxWidth, TextUtils.TruncateAt.END).toString()
            canvas.drawText(ellipsizedSecondary, x, y + 100f, secondaryPaint)
            return y + 120f
        }
        return y + 76f
    }
}
