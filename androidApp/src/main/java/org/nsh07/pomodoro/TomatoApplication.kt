/*
 * Copyright (c) 2025-2026 Nishant Mishra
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

package org.nsh07.pomodoro

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.service.quicksettings.TileService
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import org.nsh07.pomodoro.billing.initializePurchases
import org.nsh07.pomodoro.di.androidModule
import org.nsh07.pomodoro.di.dbModule
import org.nsh07.pomodoro.di.servicesModule
import org.nsh07.pomodoro.di.viewModels
import org.nsh07.pomodoro.data.StateRepository
import org.nsh07.pomodoro.qsTile.TomatoQSTileService
import org.nsh07.pomodoro.service.DailyReminderController
import org.nsh07.pomodoro.service.DailyReminderReceiver
import org.nsh07.pomodoro.service.TimerManager
import org.nsh07.pomodoro.utils.AppLanguageManager

class TomatoApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguageManager.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        AppLanguageManager.applyToResources(this)

        initializePurchases(this)

        startKoin {
            androidLogger(Level.INFO)

            androidContext(this@TomatoApplication)
            modules(
                dbModule,
                flavorModule,
                flavorUiModule,
                servicesModule,
                androidModule,
                viewModels
            )
        }

        ensureTimerNotificationChannel()

        // created eagerly so that a stored session is restored however the process was started
        val timerManager = get<TimerManager>()

        // The tile keeps whatever it last showed, from before a reboot or a kill, until told to
        // ask again, and asking before the restore has run would only show it a fresh timer
        CoroutineScope(Dispatchers.Default).launch {
            timerManager.awaitRestore()
            TileService.requestListeningState(
                this@TomatoApplication,
                ComponentName(this@TomatoApplication, TomatoQSTileService::class.java)
            )
            val settings = get<StateRepository>().settingsState.value
            if (settings.dailyReminderEnabled) {
                get<DailyReminderController>().updateSchedule(
                    enabled = true,
                    hour = settings.dailyReminderHour,
                    minute = settings.dailyReminderMinute
                )
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLanguageManager.applyToResources(this)
        runCatching { ensureTimerNotificationChannel() }
    }

    private fun ensureTimerNotificationChannel() {
        val localized = AppLanguageManager.localizedContext(this)
        val notificationManager = get<NotificationManagerCompat>()
        val timerChannel = NotificationChannel(
            "timer",
            localized.getString(R.string.timer_progress),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val reminderChannel = NotificationChannel(
            DailyReminderReceiver.CHANNEL_ID,
            localized.getString(R.string.daily_reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        notificationManager.createNotificationChannel(timerChannel)
        notificationManager.createNotificationChannel(reminderChannel)
    }
}
