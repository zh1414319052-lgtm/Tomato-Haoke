/*
 * Copyright (c) 2026 Haoke Tools Community Contributors
 *
 * This file is part of Tomato - a minimalist pomodoro timer for Android.
 *
 * Tomato is free software: you can redistribute it and/or modify it under the terms of the GNU
 * General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * Tomato is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Tomato.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package org.nsh07.pomodoro.ui.statsScreen

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.csv_export_failed
import tomato.shared.generated.resources.csv_export_success
import tomato.shared.generated.resources.share_card_chooser_title
import tomato.shared.generated.resources.share_card_save_failed
import tomato.shared.generated.resources.share_card_saved
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

@Composable
actual fun rememberCsvExportLauncher(buildCsv: suspend () -> String): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val successMsg = stringResource(Res.string.csv_export_success)
    val failedMsg = stringResource(Res.string.csv_export_failed)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = buildCsv()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IOException("Unable to open CSV output stream")
                }
            }
            val message = if (result.isSuccess) successMsg else failedMsg
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    return remember(launcher, failedMsg) {
        {
            runCatching {
                launcher.launch(StatsCsvBuilder.defaultCsvFilename())
            }.onFailure {
                Log.e("StatsCsvExport", "Failed launching CSV saver: ${it.message}")
                Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
actual fun rememberFocusCardActions(): FocusCardActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Res.string.share_card_saved)
    val failedMsg = stringResource(Res.string.share_card_save_failed)
    val chooserTitle = stringResource(Res.string.share_card_chooser_title)

    var pendingLegacySaveData by remember { mutableStateOf<FocusShareCardData?>(null) }

    val legacySaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val data = pendingLegacySaveData
        pendingLegacySaveData = null
        if (uri == null || data == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = FocusShareCardRenderer.renderToBitmap(data)
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                                throw IOException("PNG compress failed")
                            }
                            out.flush()
                        } ?: throw IOException("Unable to open PNG stream")
                    } finally {
                        bitmap.recycle()
                    }
                }.isSuccess
            }
            Toast.makeText(context, if (ok) savedMsg else failedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    return remember(context, savedMsg, failedMsg, chooserTitle) {
        FocusCardActions(
            saveToGallery = { data ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            savePngToMediaStore(context, data)
                        }
                        Toast.makeText(context, if (ok) savedMsg else failedMsg, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    pendingLegacySaveData = data
                    runCatching {
                        legacySaveLauncher.launch(StatsCsvBuilder.defaultCardFilename())
                    }.onFailure {
                        pendingLegacySaveData = null
                        Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            shareImage = { data ->
                scope.launch {
                    val shareFile = withContext(Dispatchers.IO) {
                        runCatching {
                            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                            val file = File(dir, "tomato-focus-card.png")
                            val bitmap = FocusShareCardRenderer.renderToBitmap(data)
                            try {
                                FileOutputStream(file).use { out ->
                                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                                        throw IOException("PNG compress failed")
                                    }
                                    out.flush()
                                }
                            } finally {
                                bitmap.recycle()
                            }
                            file
                        }.getOrNull()
                    }

                    if (shareFile == null) {
                        Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    runCatching {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            shareFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
                    }.onFailure {
                        Log.e("FocusShareCard", "Unable to share card: ${it.message}")
                        Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

private fun savePngToMediaStore(context: Context, data: FocusShareCardData): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    val resolver = context.contentResolver
    val filename = StatsCsvBuilder.defaultCardFilename()
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Tomato")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }

    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    return try {
        val bitmap = FocusShareCardRenderer.renderToBitmap(data)
        try {
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IOException("PNG compress failed")
                }
                out.flush()
            } ?: throw IOException("Unable to open MediaStore output stream")
        } finally {
            bitmap.recycle()
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
    } catch (e: Exception) {
        Log.e("FocusShareCard", "MediaStore save failed: ${e.message}", e)
        runCatching { resolver.delete(uri, null, null) }
        false
    }
}

private object FocusShareCardRenderer {
    fun renderToBitmap(data: FocusShareCardData): Bitmap {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = data.backgroundColorArgb }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = data.cardColorArgb }
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = data.primaryContainerColorArgb }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = data.primaryColorArgb }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.onSurfaceColorArgb
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.onSurfaceVariantColorArgb
            textSize = 32f
        }
        val heroNumberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.onPrimaryContainerColorArgb
            textSize = 112f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val heroSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.onPrimaryContainerColorArgb
            textSize = 34f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.onSurfaceColorArgb
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.onSurfaceColorArgb
            textSize = 30f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.onSurfaceVariantColorArgb
            textSize = 26f
        }

        val pad = 72f
        val contentW = width - pad * 2

        // Header
        canvas.drawText(data.appTitle, pad, 128f, titlePaint)
        canvas.drawText("${data.periodTitle}  ·  ${data.dateSubtitle}", pad, 178f, subtitlePaint)

        // Hero card
        val heroTop = 224f
        val heroRect = RectF(pad, heroTop, width - pad, heroTop + 310f)
        canvas.drawRoundRect(heroRect, 48f, 48f, heroPaint)
        canvas.drawText(data.totalFocusCaption, pad + 44f, heroTop + 78f, heroSubPaint)
        canvas.drawText(data.totalFocusLabel, pad + 44f, heroTop + 206f, heroNumberPaint)

        val metaLine = buildString {
            append(data.sessionsCountLabel)
            data.goalProgressLabel?.let {
                append("   ·   ")
                append(it)
            }
        }
        canvas.drawText(metaLine, pad + 44f, heroTop + 272f, heroSubPaint)

        // Streak pills row
        val streakTop = heroRect.bottom + 28f
        val pillGap = 24f
        val pillW = (contentW - pillGap) / 2f
        val pillH = 112f
        val leftPill = RectF(pad, streakTop, pad + pillW, streakTop + pillH)
        val rightPill = RectF(pad + pillW + pillGap, streakTop, width - pad, streakTop + pillH)
        canvas.drawRoundRect(leftPill, 36f, 36f, cardPaint)
        canvas.drawRoundRect(rightPill, 36f, 36f, cardPaint)

        canvas.drawText(data.currentStreakLabel, leftPill.left + 32f, leftPill.top + 68f, sectionPaint)
        canvas.drawText(data.longestStreakLabel, rightPill.left + 32f, rightPill.top + 68f, sectionPaint)

        // Topic distribution card
        var cursorY = leftPill.bottom + 28f
        val topicsShown = data.topics.take(4)
        val topicCardH = if (topicsShown.isEmpty()) 136f else 92f + topicsShown.size * 72f + 24f
        val topicRect = RectF(pad, cursorY, width - pad, cursorY + topicCardH)
        canvas.drawRoundRect(topicRect, 40f, 40f, cardPaint)
        canvas.drawText(data.topicSectionTitle, pad + 36f, cursorY + 62f, sectionPaint)

        if (topicsShown.isEmpty()) {
            canvas.drawText("—", pad + 36f, cursorY + 110f, mutedPaint)
        } else {
            var rowY = cursorY + 114f
            val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = data.backgroundColorArgb
            }
            topicsShown.forEach { item ->
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.colorArgb }
                canvas.drawCircle(pad + 48f, rowY - 10f, 11f, dotPaint)

                val pctText = "${(item.fraction * 100).toInt()}%  ${item.durationLabel}"
                val pctWidth = mutedPaint.measureText(pctText)
                val maxNameW = contentW - 140f - pctWidth
                val ellipsizedName = ellipsize(item.name, bodyPaint, maxNameW)
                canvas.drawText(ellipsizedName, pad + 74f, rowY, bodyPaint)
                canvas.drawText(pctText, width - pad - 36f - pctWidth, rowY, mutedPaint)

                val barTop = rowY + 14f
                val barLeft = pad + 36f
                val barRight = width - pad - 36f
                canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + 14f), 7f, 7f, barTrackPaint)
                val fillW = ((barRight - barLeft) * item.fraction.coerceIn(0.03f, 1f))
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + fillW, barTop + 14f), 7f, 7f, dotPaint)

                rowY += 72f
            }
        }

        // 7-day bar chart card
        cursorY = topicRect.bottom + 28f
        val chartBottom = height - 110f
        if (chartBottom - cursorY >= 200f && data.recentDays.isNotEmpty()) {
            val chartRect = RectF(pad, cursorY, width - pad, chartBottom)
            canvas.drawRoundRect(chartRect, 40f, 40f, cardPaint)
            canvas.drawText(data.chartSectionTitle, pad + 36f, cursorY + 60f, sectionPaint)

            val days = data.recentDays.takeLast(7)
            val areaLeft = pad + 44f
            val areaRight = width - pad - 44f
            val areaTop = cursorY + 96f
            val areaBottom = chartBottom - 62f
            val maxBarH = (areaBottom - areaTop).coerceAtLeast(40f)
            val slotW = (areaRight - areaLeft) / days.size.coerceAtLeast(1)
            val barW = (slotW * 0.46f).coerceAtMost(64f)

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = data.backgroundColorArgb }
            days.forEachIndexed { idx, day ->
                val cx = areaLeft + slotW * idx + slotW / 2f
                val left = cx - barW / 2f
                val right = cx + barW / 2f
                canvas.drawRoundRect(RectF(left, areaTop, right, areaBottom), barW / 2f, barW / 2f, trackPaint)
                if (day.fraction > 0f) {
                    val h = (maxBarH * day.fraction.coerceIn(0.08f, 1f))
                    canvas.drawRoundRect(
                        RectF(left, areaBottom - h, right, areaBottom),
                        barW / 2f,
                        barW / 2f,
                        accentPaint
                    )
                }
                val lw = mutedPaint.measureText(day.label)
                canvas.drawText(day.label, cx - lw / 2f, areaBottom + 38f, mutedPaint)
            }
        }

        // Footer
        val footerW = mutedPaint.measureText(data.footerText)
        canvas.drawText(data.footerText, (width - footerW) / 2f, height - 44f, mutedPaint)

        return bitmap
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 0f || paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
