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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.StreakStats
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.LocalDarkTheme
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
    val isDark = LocalDarkTheme.current
    val cardRadius = RoundedCornerShape(22.dp)
    Surface(
        color = CustomColors.ceramicSurface,
        shape = cardRadius,
        border = BorderStroke(1.dp, CustomColors.ceramicBorder),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 2.dp else 8.dp,
                shape = cardRadius,
                ambientColor = CustomColors.ceramicShadowColor.copy(alpha = 0.10f),
                spotColor = CustomColors.ceramicShadowColor.copy(alpha = 0.14f)
            )
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(Res.string.streak_days_value, streakStats.currentStreak),
                        style = typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(Res.string.streak_current_label),
                        style = typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(CustomColors.ceramicBorder)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(Res.string.streak_days_value, streakStats.longestStreak),
                        style = typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(Res.string.streak_longest_label),
                        style = typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(CustomColors.ceramicBorder)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(Res.string.streak_days_value, streakStats.totalQualifiedDays),
                        style = typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(Res.string.streak_qualified_days_label),
                        style = typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (goalMs > 0L) {
                val targetProgress = (todayFocusMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(240)
                )
                val pct = (targetProgress * 100f).toInt()
                val achieved = todayFocusMs >= goalMs

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            style = typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
                        progress = { animatedProgress },
                        color = colorScheme.primary,
                        trackColor = colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(shapes.small)
                    )
                }
            }
        }
    }
}
