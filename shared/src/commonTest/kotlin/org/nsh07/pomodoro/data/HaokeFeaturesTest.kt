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

import org.nsh07.pomodoro.ui.statsScreen.StatsCsvBuilder
import java.time.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HaokeFeaturesTest {

    @Test
    fun streakCountsYesterdayWhenTodayInProgress() {
        val today = LocalDate.of(2026, 12, 21)
        val totals = listOf(
            DailyFocusTotal(today, 10 * 60_000L, 0L),
            DailyFocusTotal(today.minusDays(1), 60 * 60_000L, 0L),
            DailyFocusTotal(today.minusDays(2), 90 * 60_000L, 0L),
            DailyFocusTotal(today.minusDays(4), 60 * 60_000L, 0L),
            DailyFocusTotal(today.minusDays(5), 60 * 60_000L, 0L),
            DailyFocusTotal(today.minusDays(6), 60 * 60_000L, 0L)
        )
        val stats = computeStreakStats(totals, dailyGoalMs = 60 * 60_000L, today = today)
        assertEquals(2, stats.currentStreak)
        assertEquals(3, stats.longestStreak)
        assertEquals(5, stats.totalQualifiedDays)
        assertFalse(stats.todayQualified)
    }

    @Test
    fun streakIncludesTodayOnceGoalReached() {
        val today = LocalDate.of(2026, 12, 21)
        val totals = listOf(
            DailyFocusTotal(today, 60 * 60_000L, 0L),
            DailyFocusTotal(today.minusDays(1), 60 * 60_000L, 0L)
        )
        val stats = computeStreakStats(totals, dailyGoalMs = 60 * 60_000L, today = today)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.longestStreak)
        assertTrue(stats.todayQualified)
    }

    @Test
    fun csvEscapesQuotesCommasAndIncludesBom() {
        val today = LocalDate.of(2026, 12, 21)
        val stat = Stat(today, 1L, 0L, 25 * 60_000L, 0L, 0L, 5 * 60_000L)
        val session = FocusSession(
            id = 1L,
            date = today,
            topicId = 1L,
            durationMs = 25 * 60_000L,
            quarter = 2,
            taskTitle = "Read, \"Ch. 3\"",
            note = "Good focus",
            completedAtEpochMs = 1_797_830_000_000L,
            isManual = true
        )
        val csv = StatsCsvBuilder.buildCsv(
            dailyStats = listOf(stat),
            sessions = listOf(session),
            topicsById = mapOf(1L to Topic.defaultTopic),
            focusGoalMs = 25 * 60_000L,
            locale = Locale.SIMPLIFIED_CHINESE
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Read, \"\"Ch. 3\"\"\""))
        assertTrue(csv.contains("手动补录"))
    }
}
