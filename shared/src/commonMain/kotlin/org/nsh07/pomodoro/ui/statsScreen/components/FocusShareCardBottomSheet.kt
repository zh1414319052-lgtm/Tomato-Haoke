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

package org.nsh07.pomodoro.ui.statsScreen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.Stat
import org.nsh07.pomodoro.data.StreakStats
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.data.TopicFocusTotal
import org.nsh07.pomodoro.ui.statsScreen.DayBarShareItem
import org.nsh07.pomodoro.ui.statsScreen.FocusShareCardData
import org.nsh07.pomodoro.ui.statsScreen.TopicShareItem
import org.nsh07.pomodoro.ui.statsScreen.rememberFocusCardActions
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.utils.millisecondsToHoursMinutes
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.app_name
import tomato.shared.generated.resources.focus
import tomato.shared.generated.resources.goal_progress_label
import tomato.shared.generated.resources.last_week
import tomato.shared.generated.resources.share_card_footer
import tomato.shared.generated.resources.share_card_period_today
import tomato.shared.generated.resources.share_card_period_week
import tomato.shared.generated.resources.share_card_save_gallery
import tomato.shared.generated.resources.share_card_sessions_count
import tomato.shared.generated.resources.share_card_share_now
import tomato.shared.generated.resources.share_card_streak_current_compact
import tomato.shared.generated.resources.share_card_streak_longest_compact
import tomato.shared.generated.resources.share_card_title
import tomato.shared.generated.resources.topic_breakdown_title
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusShareCardBottomSheet(
    todayFocusMs: Long,
    weekStats: List<Stat>,
    todayTopicTotals: List<TopicFocusTotal>,
    weekTopicTotals: List<TopicFocusTotal>,
    topicsById: Map<Long, Topic>,
    streakStats: StreakStats,
    todaySessionsCount: Int,
    weekSessionsCount: Int,
    goalMs: Long,
    hoursMinutesFormat: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isWeekly by remember { mutableStateOf(false) }
    val actions = rememberFocusCardActions()
    val isDark = isSystemInDarkTheme()

    val appTitle = stringResource(Res.string.app_name)
    val periodTitle = stringResource(
        if (isWeekly) Res.string.share_card_period_week else Res.string.share_card_period_today
    )
    val focusCaption = stringResource(Res.string.focus)
    val topicSectionTitle = stringResource(Res.string.topic_breakdown_title)
    val chartSectionTitle = stringResource(Res.string.last_week)
    val footerText = stringResource(Res.string.share_card_footer)

    val today = remember { LocalDate.now() }
    val dateSubtitle = remember(isWeekly, today) {
        if (isWeekly) "${today.minusDays(6)} ~ $today" else today.toString()
    }

    val activeFocusMs = remember(isWeekly, todayFocusMs, weekStats) {
        if (isWeekly) weekStats.sumOf { it.totalFocusTime() } else todayFocusMs
    }
    val activeSessionsCount = if (isWeekly) weekSessionsCount else todaySessionsCount
    val activeTopicsRaw = if (isWeekly) weekTopicTotals else todayTopicTotals

    val totalTopicMs = activeTopicsRaw.sumOf { it.totalFocusTime }.coerceAtLeast(1L)
    val primaryArgb = colorScheme.primary.toArgb()

    val topicItems = remember(activeTopicsRaw, topicsById, hoursMinutesFormat, primaryArgb) {
        activeTopicsRaw.take(4).map { entry ->
            val topic = topicsById[entry.topicId]
            val argb = topic?.color?.takeUnless { it == Color.White }?.toArgb() ?: primaryArgb
            TopicShareItem(
                name = topic?.name ?: "#${entry.topicId}",
                colorArgb = argb,
                durationLabel = millisecondsToHoursMinutes(entry.totalFocusTime, hoursMinutesFormat),
                fraction = (entry.totalFocusTime.toFloat() / totalTopicMs.toFloat()).coerceIn(0f, 1f)
            )
        }
    }

    val recentDays = remember(weekStats) {
        val ordered = weekStats.reversed().takeLast(7)
        val maxMs = ordered.maxOfOrNull { it.totalFocusTime() }?.coerceAtLeast(1L) ?: 1L
        ordered.map { stat ->
            val ms = stat.totalFocusTime()
            DayBarShareItem(
                label = stat.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                focusMinutes = (ms / 60_000L).toInt(),
                fraction = (ms.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
            )
        }
    }

    val goalProgressLabel = if (!isWeekly && goalMs > 0L) {
        val pct = ((todayFocusMs.toFloat() / goalMs.toFloat()) * 100f).toInt().coerceAtMost(999)
        stringResource(Res.string.goal_progress_label, pct)
    } else null

    val cardData = FocusShareCardData(
        appTitle = appTitle,
        periodTitle = periodTitle,
        dateSubtitle = dateSubtitle,
        totalFocusLabel = millisecondsToHoursMinutes(activeFocusMs, hoursMinutesFormat),
        totalFocusCaption = focusCaption,
        currentStreakLabel = stringResource(Res.string.share_card_streak_current_compact, streakStats.currentStreak),
        longestStreakLabel = stringResource(Res.string.share_card_streak_longest_compact, streakStats.longestStreak),
        sessionsCountLabel = stringResource(Res.string.share_card_sessions_count, activeSessionsCount),
        goalProgressLabel = goalProgressLabel,
        topicSectionTitle = topicSectionTitle,
        topics = topicItems,
        chartSectionTitle = chartSectionTitle,
        recentDays = recentDays,
        footerText = footerText,
        isDark = isDark,
        backgroundColorArgb = colorScheme.surface.toArgb(),
        cardColorArgb = colorScheme.surfaceContainerLow.toArgb(),
        primaryColorArgb = colorScheme.primary.toArgb(),
        onPrimaryColorArgb = colorScheme.onPrimary.toArgb(),
        primaryContainerColorArgb = colorScheme.primaryContainer.toArgb(),
        onPrimaryContainerColorArgb = colorScheme.onPrimaryContainer.toArgb(),
        onSurfaceColorArgb = colorScheme.onSurface.toArgb(),
        onSurfaceVariantColorArgb = colorScheme.onSurfaceVariant.toArgb()
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CustomColors.ceramicSurface,
        scrimColor = colorScheme.scrim.copy(alpha = 0.34f)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(Res.string.share_card_title),
                style = typography.headlineSmall
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isWeekly,
                    onClick = { isWeekly = false },
                    label = { Text(stringResource(Res.string.share_card_period_today)) }
                )
                FilterChip(
                    selected = isWeekly,
                    onClick = { isWeekly = true },
                    label = { Text(stringResource(Res.string.share_card_period_week)) }
                )
            }

            // Live Compose card preview matching rendered PNG
            Surface(
                color = colorScheme.surfaceContainerLowest,
                shape = shapes.extraLarge,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = cardData.appTitle,
                            style = typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${cardData.periodTitle} · ${cardData.dateSubtitle}",
                            style = typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(cardData.totalFocusCaption, style = typography.labelMedium)
                            Text(
                                text = cardData.totalFocusLabel,
                                style = typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    append(cardData.sessionsCountLabel)
                                    cardData.goalProgressLabel?.let {
                                        append(" · ")
                                        append(it)
                                    }
                                },
                                style = typography.labelMedium
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = colorScheme.surfaceContainerLow,
                            shape = shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = cardData.currentStreakLabel,
                                style = typography.labelLarge,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Surface(
                            color = colorScheme.surfaceContainerLow,
                            shape = shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = cardData.longestStreakLabel,
                                style = typography.labelLarge,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (topicItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = cardData.topicSectionTitle,
                                style = typography.labelLarge
                            )
                            topicItems.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(item.colorArgb))
                                    )
                                    Text(
                                        text = item.name,
                                        style = typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = item.durationLabel,
                                        style = typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { item.fraction },
                                    color = Color(item.colorArgb),
                                    trackColor = colorScheme.surfaceContainerHighest,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(shapes.small)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = { actions.saveToGallery(cardData) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(Res.string.share_card_save_gallery))
                }
                Button(
                    onClick = { actions.shareImage(cardData) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(Res.string.share_card_share_now))
                }
            }
        }
    }
}
