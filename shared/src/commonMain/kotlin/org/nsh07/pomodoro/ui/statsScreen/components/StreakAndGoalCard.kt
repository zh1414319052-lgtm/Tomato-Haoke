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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.StreakStats
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.cardShape
import org.nsh07.pomodoro.utils.millisecondsToHoursMinutes
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.flag
import tomato.shared.generated.resources.goal_achieved_short
import tomato.shared.generated.resources.goal_progress_label
import tomato.shared.generated.resources.streak_current_label
import tomato.shared.generated.resources.streak_days_value
import tomato.shared.generated.resources.streak_longest_label
import tomato.shared.generated.resources.streak_qualified_days_label

@Composable
fun StreakAndGoalCard(
    streakStats: StreakStats,
    todayFocusMs: Long,
    goalMs: Long,
    hoursMinutesFormat: String,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(listItemColors.containerColor)
            .padding(20.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.streak_current_label),
                    style = typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(Res.string.streak_days_value, streakStats.currentStreak),
                    style = typography.headlineSmall,
                    color = colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.streak_longest_label),
                    style = typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(Res.string.streak_days_value, streakStats.longestStreak),
                    style = typography.headlineSmall
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.streak_qualified_days_label),
                    style = typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(Res.string.streak_days_value, streakStats.totalQualifiedDays),
                    style = typography.headlineSmall
                )
            }
        }

        if (goalMs > 0L) {
            val progress = (todayFocusMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
            val pct = (progress * 100f).toInt()
            val achieved = todayFocusMs >= goalMs

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.flag),
                        contentDescription = null,
                        tint = if (achieved) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (achieved) {
                            stringResource(Res.string.goal_achieved_short)
                        } else {
                            stringResource(Res.string.goal_progress_label, pct)
                        },
                        style = typography.labelLarge,
                        color = if (achieved) colorScheme.primary else colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${millisecondsToHoursMinutes(todayFocusMs, hoursMinutesFormat)} / ${
                            millisecondsToHoursMinutes(goalMs, hoursMinutesFormat)
                        }",
                        style = typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(shapes.small)
                )
                Spacer(Modifier.height(0.dp))
            }
        }
    }
}
