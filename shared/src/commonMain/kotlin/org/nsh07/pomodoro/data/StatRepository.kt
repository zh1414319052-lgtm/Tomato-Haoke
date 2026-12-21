/*
 * Copyright (c) 2025-2026 Nishant Mishra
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

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.nsh07.pomodoro.utils.androidSdkVersionAtLeast
import java.time.LocalDate
import java.time.LocalTime

/**
 * Interface for reading/writing statistics to the app's database. Ideally, writing should be done
 * through the timer screen's ViewModel and reading should be done through the stats screen's
 * ViewModel
 */
interface StatRepository {
    suspend fun insertStat(stat: Stat)

    suspend fun replaceStat(stat: Stat)

    suspend fun addFocusTime(topicId: Long, focusTime: Long)

    suspend fun addFocusTimeOnDate(
        date: LocalDate,
        topicId: Long,
        quarter: Int,
        focusTime: Long
    )

    suspend fun subtractFocusTimeOnDate(
        date: LocalDate,
        topicId: Long,
        quarter: Int,
        focusTime: Long
    )

    suspend fun addBreakTime(topicId: Long, breakTime: Long)

    fun getTodayStat(topicId: Long? = null): Flow<Stat?>

    fun getLastNDaysStats(n: Int, topicId: Long? = null): Flow<List<Stat>>

    fun getLastNDaysAverageFocusTimes(n: Int, topicId: Long? = null): Flow<StatTime?>

    fun getAllTimeTotalFocusTime(topicId: Long? = null): Flow<Long?>

    fun getTopicFocusTotalsSince(startDate: LocalDate): Flow<List<TopicFocusTotal>>

    fun getAllDailyTotals(): Flow<List<DailyFocusTotal>>

    suspend fun getAllDailyStatsSnapshot(): List<Stat>

    suspend fun getLastDate(): LocalDate?

    suspend fun deleteAllStats()
}

/**
 * See [StatRepository] for more details
 */
class AppStatRepository(
    private val statDao: StatDao,
    private val ioDispatcher: CoroutineDispatcher
) : StatRepository {
    override suspend fun insertStat(stat: Stat) = statDao.insertStat(stat)

    override suspend fun replaceStat(stat: Stat) = statDao.replaceStat(stat)

    override suspend fun addFocusTime(topicId: Long, focusTime: Long) =
        addFocusTimeOnDate(
            date = LocalDate.now(),
            topicId = topicId,
            quarter = currentDayQuarter(),
            focusTime = focusTime
        )

    override suspend fun addFocusTimeOnDate(
        date: LocalDate,
        topicId: Long,
        quarter: Int,
        focusTime: Long
    ) = withContext(ioDispatcher) {
        val q = quarter.coerceIn(1, 4)
        addStatTimes(
            date = date,
            topicId = topicId,
            focusTimeQ1 = if (q == 1) focusTime else 0,
            focusTimeQ2 = if (q == 2) focusTime else 0,
            focusTimeQ3 = if (q == 3) focusTime else 0,
            focusTimeQ4 = if (q == 4) focusTime else 0,
            breakTime = 0
        )
    }

    override suspend fun subtractFocusTimeOnDate(
        date: LocalDate,
        topicId: Long,
        quarter: Int,
        focusTime: Long
    ) = withContext(ioDispatcher) {
        val q = quarter.coerceIn(1, 4)
        statDao.subtractFocusTime(
            date = date,
            topicId = topicId,
            focusTimeQ1 = if (q == 1) focusTime else 0,
            focusTimeQ2 = if (q == 2) focusTime else 0,
            focusTimeQ3 = if (q == 3) focusTime else 0,
            focusTimeQ4 = if (q == 4) focusTime else 0
        )
    }

    override suspend fun addBreakTime(topicId: Long, breakTime: Long) =
        withContext(ioDispatcher) {
            addStatTimes(
                date = LocalDate.now(),
                topicId = topicId,
                focusTimeQ1 = 0,
                focusTimeQ2 = 0,
                focusTimeQ3 = 0,
                focusTimeQ4 = 0,
                breakTime = breakTime
            )
        }

    private suspend fun addStatTimes(
        date: LocalDate,
        topicId: Long,
        focusTimeQ1: Long,
        focusTimeQ2: Long,
        focusTimeQ3: Long,
        focusTimeQ4: Long,
        breakTime: Long
    ) {
        if (androidSdkVersionAtLeast(30)) {
            statDao.addStatTimes(
                date = date,
                topicId = topicId,
                focusTimeQ1 = focusTimeQ1,
                focusTimeQ2 = focusTimeQ2,
                focusTimeQ3 = focusTimeQ3,
                focusTimeQ4 = focusTimeQ4,
                breakTime = breakTime
            )
        } else {
            statDao.addStatTimesLegacy(
                date = date,
                topicId = topicId,
                focusTimeQ1 = focusTimeQ1,
                focusTimeQ2 = focusTimeQ2,
                focusTimeQ3 = focusTimeQ3,
                focusTimeQ4 = focusTimeQ4,
                breakTime = breakTime
            )
        }
    }

    override fun getTodayStat(topicId: Long?): Flow<Stat?> {
        val currentDate = LocalDate.now()
        return if (topicId == null) statDao.getStat(currentDate)
        else statDao.getStatForTopic(currentDate, topicId)
    }

    override fun getLastNDaysStats(n: Int, topicId: Long?): Flow<List<Stat>> =
        if (topicId == null) statDao.getLastNDaysStats(n)
        else statDao.getLastNDaysStatsForTopic(n, topicId)

    override fun getLastNDaysAverageFocusTimes(n: Int, topicId: Long?): Flow<StatTime?> =
        if (topicId == null) statDao.getLastNDaysAvgStats(n)
        else statDao.getLastNDaysAvgStatsForTopic(n, topicId)

    override fun getAllTimeTotalFocusTime(topicId: Long?): Flow<Long?> =
        if (topicId == null) statDao.getAllTimeTotalFocusTime()
        else statDao.getAllTimeTotalFocusTimeForTopic(topicId)

    override fun getTopicFocusTotalsSince(startDate: LocalDate): Flow<List<TopicFocusTotal>> =
        statDao.getTopicFocusTotalsSince(startDate)

    override fun getAllDailyTotals(): Flow<List<DailyFocusTotal>> =
        statDao.getAllDailyTotals()

    override suspend fun getAllDailyStatsSnapshot(): List<Stat> = withContext(ioDispatcher) {
        statDao.getAllDailyStatsSnapshot()
    }

    override suspend fun getLastDate(): LocalDate? = statDao.getLastDate()

    override suspend fun deleteAllStats() = statDao.clearAll()
}

fun currentDayQuarter(time: LocalTime = LocalTime.now()): Int {
    val currentTime = time.toSecondOfDay()
    val secondsInDay = 24 * 60 * 60
    return when (currentTime) {
        in 0..(secondsInDay / 4) -> 1
        in (secondsInDay / 4)..(secondsInDay / 2) -> 2
        in (secondsInDay / 2)..(3 * secondsInDay / 4) -> 3
        else -> 4
    }
}
