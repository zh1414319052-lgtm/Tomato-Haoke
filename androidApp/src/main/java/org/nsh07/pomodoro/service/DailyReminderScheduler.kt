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

package org.nsh07.pomodoro.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Schedules a lightweight daily local notification reminder via [AlarmManager].
 * Zero persistent background services or extra permissions required.
 */
class DailyReminderScheduler(private val context: Context) : DailyReminderController {

    private val alarmManager by lazy { context.getSystemService(AlarmManager::class.java) }

    private fun buildPendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    override fun updateSchedule(enabled: Boolean, hour: Int, minute: Int) {
        val pendingIntent = buildPendingIntent()
        if (!enabled) {
            alarmManager?.cancel(pendingIntent)
            return
        }

        val triggerAtMillis = computeNextTriggerMillis(
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59)
        )

        val am = alarmManager ?: return
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm unavailable for daily reminder, falling back to inexact: ${e.message}")
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule daily focus reminder: ${e.message}", e)
        }
    }

    companion object {
        private const val TAG = "DailyReminderScheduler"
        private const val REQUEST_CODE = 2041
        const val ACTION_DAILY_REMINDER = "org.nsh07.pomodoro.action.DAILY_FOCUS_REMINDER"

        fun computeNextTriggerMillis(
            hour: Int,
            minute: Int,
            now: LocalDateTime = LocalDateTime.now(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            var target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
            if (!target.isAfter(now)) {
                target = target.plusDays(1)
            }
            return target.atZone(zoneId).toInstant().toEpochMilli()
        }
    }
}
