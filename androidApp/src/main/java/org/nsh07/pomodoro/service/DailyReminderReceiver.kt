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

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.nsh07.pomodoro.MainActivity
import org.nsh07.pomodoro.R
import org.nsh07.pomodoro.data.PreferenceRepository
import org.nsh07.pomodoro.utils.AppLanguageManager

class DailyReminderReceiver : BroadcastReceiver(), KoinComponent {

    private val preferenceRepository: PreferenceRepository by inject()
    private val reminderController: DailyReminderController by inject()

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = preferenceRepository.getBooleanPreference("daily_reminder_enabled") ?: false
                val hour = (preferenceRepository.getIntPreference("daily_reminder_hour") ?: 9).coerceIn(0, 23)
                val minute = (preferenceRepository.getIntPreference("daily_reminder_minute") ?: 0).coerceIn(0, 59)

                if (!enabled) {
                    reminderController.updateSchedule(false, hour, minute)
                    return@launch
                }

                if (action == DailyReminderScheduler.ACTION_DAILY_REMINDER) {
                    postReminderNotification(context)
                }

                // Always schedule the next day's occurrence (or restore after reboot/time change)
                reminderController.updateSchedule(true, hour, minute)
            } catch (e: Exception) {
                Log.e(TAG, "Error handling daily reminder broadcast ($action): ${e.message}", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postReminderNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val localized = AppLanguageManager.localizedContext(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.tomato_logo_notification)
            .setContentTitle(localized.getString(R.string.daily_reminder_notification_title))
            .setContentText(localized.getString(R.string.daily_reminder_notification_body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val TAG = "DailyReminderReceiver"
        const val CHANNEL_ID = "daily_reminder"
        const val NOTIFICATION_ID = 2
    }
}
