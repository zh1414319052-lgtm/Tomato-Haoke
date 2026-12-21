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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.data.TopicFocusTotal
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.cardShape
import org.nsh07.pomodoro.utils.millisecondsToHoursMinutes
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.last_month
import tomato.shared.generated.resources.last_week
import tomato.shared.generated.resources.last_year
import tomato.shared.generated.resources.today
import tomato.shared.generated.resources.topic_breakdown_empty
import tomato.shared.generated.resources.topic_breakdown_title

enum class TopicBreakdownPeriod(val days: Int, val labelRes: StringResource) {
    TODAY(1, Res.string.today),
    WEEK(7, Res.string.last_week),
    MONTH(30, Res.string.last_month),
    YEAR(365, Res.string.last_year)
}

@Composable
fun TopicBreakdownCard(
    period: TopicBreakdownPeriod,
    onSelectPeriod: (TopicBreakdownPeriod) -> Unit,
    totals: List<TopicFocusTotal>,
    topicsById: Map<Long, Topic>,
    selectedTopicId: Long?,
    onSelectTopicFilter: (Long?) -> Unit,
    hoursMinutesFormat: String,
    modifier: Modifier = Modifier
) {
    val totalFocus = totals.sumOf { it.totalFocusTime }.coerceAtLeast(1L)
    val ceramicRadius = RoundedCornerShape(22.dp)
    val ceramicBorder = CustomColors.ceramicBorder

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(ceramicRadius)
            .background(listItemColors.containerColor)
            .border(1.dp, ceramicBorder, ceramicRadius)
            .padding(20.dp)
    ) {
        Text(
            text = stringResource(Res.string.topic_breakdown_title),
            style = typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            fontFamily = LocalAppFonts.current.topBarTitle
        )

        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = CustomColors.ceramicSurface,
            labelColor = colorScheme.onSurfaceVariant,
            selectedContainerColor = colorScheme.primaryContainer,
            selectedLabelColor = colorScheme.primary
        )
        val chipBorder = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = false,
            borderColor = ceramicBorder,
            selectedBorderColor = Color.Transparent
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TopicBreakdownPeriod.entries) { item ->
                val sel = period == item
                FilterChip(
                    selected = sel,
                    onClick = { onSelectPeriod(item) },
                    shape = CircleShape,
                    colors = chipColors,
                    border = if (sel) null else chipBorder,
                    label = {
                        Text(
                            stringResource(item.labelRes),
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        if (totals.isEmpty()) {
            Text(
                text = stringResource(Res.string.topic_breakdown_empty),
                style = typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                totals.forEach { entry ->
                    val topic = topicsById[entry.topicId]
                    val topicColor = topic?.color?.takeUnless { it == Color.White } ?: colorScheme.primary
                    val fraction = (entry.totalFocusTime.toFloat() / totalFocus.toFloat()).coerceIn(0f, 1f)
                    val animatedFraction by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = tween(220)
                    )
                    val pct = (fraction * 100f).toInt()
                    val isSelected = selectedTopicId == entry.topicId

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.medium)
                            .background(
                                if (isSelected) colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                else Color.Transparent
                            )
                            .clickable {
                                onSelectTopicFilter(if (isSelected) null else entry.topicId)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(topicColor)
                            )
                            Text(
                                text = topic?.name ?: "#${entry.topicId}",
                                style = typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$pct% · ${millisecondsToHoursMinutes(entry.totalFocusTime, hoursMinutesFormat)}",
                                style = typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedFraction },
                            color = topicColor,
                            trackColor = colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(shapes.small)
                        )
                    }
                }
            }
        }
    }
}
