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

package org.nsh07.pomodoro.data

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class StreakStats(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalQualifiedDays: Int = 0,
    val todayQualified: Boolean = false
)

/**
 * Computes current streak, longest streak, and qualified day counts from daily focus totals.
 *
 * A day qualifies when its total focus time is >= [dailyGoalMs] (if [dailyGoalMs] > 0) or > 0
 * when no daily goal is configured. If today is not yet qualified, the active streak still
 * counts unbroken days ending yesterday so the user's streak is not prematurely broken mid-day.
 */
fun computeStreakStats(
    dailyTotals: List<DailyFocusTotal>,
    dailyGoalMs: Long,
    today: LocalDate = LocalDate.now()
): StreakStats {
    val threshold = if (dailyGoalMs > 0L) dailyGoalMs else 1L
    val qualifiedDates = dailyTotals
        .asSequence()
        .filter { !it.date.isAfter(today) && it.totalFocusTime >= threshold }
        .map { it.date }
        .toSet()

    if (qualifiedDates.isEmpty()) {
        return StreakStats()
    }

    val todayQualified = today in qualifiedDates
    var cursor = if (todayQualified) today else today.minusDays(1)
    var currentStreak = 0
    while (cursor in qualifiedDates) {
        currentStreak++
        cursor = cursor.minusDays(1)
    }

    val sortedDates = qualifiedDates.sorted()
    var longestStreak = 0
    var runningStreak = 0
    var prevDate: LocalDate? = null
    for (date in sortedDates) {
        runningStreak = if (prevDate != null && prevDate.plusDays(1) == date) {
            runningStreak + 1
        } else {
            1
        }
        if (runningStreak > longestStreak) {
            longestStreak = runningStreak
        }
        prevDate = date
    }

    return StreakStats(
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        totalQualifiedDays = qualifiedDates.size,
        todayQualified = todayQualified
    )
}
