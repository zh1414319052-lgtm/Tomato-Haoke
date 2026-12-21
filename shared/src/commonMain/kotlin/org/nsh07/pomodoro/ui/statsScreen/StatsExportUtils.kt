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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import org.nsh07.pomodoro.data.FocusSession
import org.nsh07.pomodoro.data.Stat
import org.nsh07.pomodoro.data.Topic
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class TopicShareItem(
    val name: String,
    val colorArgb: Int,
    val durationLabel: String,
    val fraction: Float
)

@Immutable
data class DayBarShareItem(
    val label: String,
    val focusMinutes: Int,
    val fraction: Float
)

@Immutable
data class FocusShareCardData(
    val appTitle: String,
    val periodTitle: String,
    val dateSubtitle: String,
    val totalFocusLabel: String,
    val totalFocusCaption: String,
    val currentStreakLabel: String,
    val longestStreakLabel: String,
    val sessionsCountLabel: String,
    val goalProgressLabel: String?,
    val topicSectionTitle: String,
    val topics: List<TopicShareItem>,
    val chartSectionTitle: String,
    val recentDays: List<DayBarShareItem>,
    val footerText: String,
    val isDark: Boolean,
    val backgroundColorArgb: Int,
    val cardColorArgb: Int,
    val primaryColorArgb: Int,
    val onPrimaryColorArgb: Int,
    val primaryContainerColorArgb: Int,
    val onPrimaryContainerColorArgb: Int,
    val onSurfaceColorArgb: Int,
    val onSurfaceVariantColorArgb: Int
)

data class FocusCardActions(
    val saveToGallery: (FocusShareCardData) -> Unit,
    val shareImage: (FocusShareCardData) -> Unit
)

@Composable
expect fun rememberCsvExportLauncher(buildCsv: suspend () -> String): () -> Unit

@Composable
expect fun rememberFocusCardActions(): FocusCardActions

object StatsCsvBuilder {
    private val fileTimestampFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)

    private val sessionTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    fun defaultCsvFilename(now: LocalDateTime = LocalDateTime.now()): String =
        "tomato-stats-${now.format(fileTimestampFormatter)}.csv"

    fun defaultCardFilename(now: LocalDateTime = LocalDateTime.now()): String =
        "tomato-focus-card-${now.format(fileTimestampFormatter)}.png"

    fun buildCsv(
        dailyStats: List<Stat>,
        sessions: List<FocusSession>,
        topicsById: Map<Long, Topic>,
        focusGoalMs: Long,
        locale: Locale = Locale.getDefault()
    ): String {
        val isZh = locale.language.equals("zh", ignoreCase = true)
        val sb = StringBuilder()
        // UTF-8 BOM so Excel opens Chinese headers without mojibake
        sb.append('\uFEFF')

        if (isZh) {
            sb.appendLine("# 每日专注汇总")
            sb.appendLine("日期,总专注(分钟),00-06点(分钟),06-12点(分钟),12-18点(分钟),18-24点(分钟),休息(分钟),是否达标")
        } else {
            sb.appendLine("# Daily Focus Summary")
            sb.appendLine("Date,Total Focus (min),00-06 (min),06-12 (min),12-18 (min),18-24 (min),Break (min),Goal Met")
        }

        dailyStats.forEach { stat ->
            val totalFocus = stat.totalFocusTime()
            val goalMet = when {
                focusGoalMs <= 0L -> if (totalFocus > 0L) "Y" else "N"
                totalFocus >= focusGoalMs -> "Y"
                else -> "N"
            }
            sb.append(csvField(stat.date.toString())).append(',')
            sb.append(msToMinutes(totalFocus)).append(',')
            sb.append(msToMinutes(stat.focusTimeQ1)).append(',')
            sb.append(msToMinutes(stat.focusTimeQ2)).append(',')
            sb.append(msToMinutes(stat.focusTimeQ3)).append(',')
            sb.append(msToMinutes(stat.focusTimeQ4)).append(',')
            sb.append(msToMinutes(stat.breakTime)).append(',')
            sb.appendLine(goalMet)
        }

        if (sessions.isNotEmpty()) {
            sb.appendLine()
            if (isZh) {
                sb.appendLine("# 专注记录明细")
                sb.appendLine("完成时间,日期,主题,时长(分钟),任务,备注,来源")
            } else {
                sb.appendLine("# Focus Session Log")
                sb.appendLine("Completed At,Date,Topic,Duration (min),Task,Note,Source")
            }
            val zone = ZoneId.systemDefault()
            sessions.forEach { s ->
                val completedStr = Instant.ofEpochMilli(s.completedAtEpochMs)
                    .atZone(zone)
                    .toLocalDateTime()
                    .format(sessionTimeFormatter)
                val topicName = topicsById[s.topicId]?.name ?: "#${s.topicId}"
                val source = if (s.isManual) {
                    if (isZh) "手动补录" else "Manual"
                } else {
                    if (isZh) "计时器" else "Timer"
                }
                sb.append(csvField(completedStr)).append(',')
                sb.append(csvField(s.date.toString())).append(',')
                sb.append(csvField(topicName)).append(',')
                sb.append(msToMinutes(s.durationMs)).append(',')
                sb.append(csvField(s.taskTitle)).append(',')
                sb.append(csvField(s.note)).append(',')
                sb.appendLine(csvField(source))
            }
        }

        return sb.toString()
    }

    private fun msToMinutes(ms: Long): Long = (ms / 60_000L).coerceAtLeast(0L)

    fun csvField(raw: String): String {
        val needsQuotes = raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return raw
        return "\"" + raw.replace("\"", "\"\"") + "\""
    }
}
