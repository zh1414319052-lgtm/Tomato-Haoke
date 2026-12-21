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

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.nsh07.pomodoro.data.StateRepository
import org.nsh07.pomodoro.di.ActivityCallbacks
import org.nsh07.pomodoro.service.FlipToFocusController
import org.nsh07.pomodoro.service.TimerManager
import org.nsh07.pomodoro.service.TimerService
import org.nsh07.pomodoro.ui.AppScreen
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsViewModel
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import org.nsh07.pomodoro.updates.AndroidHaokeClientFactory
import org.nsh07.pomodoro.updates.HaokeUpdateCoreController
import org.nsh07.pomodoro.updates.HaokeUpdateHost
import org.nsh07.pomodoro.utils.AppLanguageManager
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by inject()
    private val stateRepository: StateRepository by inject()
    private val activityCallbacks: ActivityCallbacks by inject()

    private val timerManager: TimerManager by inject()
    private val flipToFocusController: FlipToFocusController by inject()
    private val haokeUpdateController: HaokeUpdateCoreController by lazy {
        AndroidHaokeClientFactory.createController(applicationContext)
    }
    private var appliedLocale: Locale? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguageManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        appliedLocale = AppLanguageManager.applyToResources(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        activityCallbacks.activityTurnScreenOn = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(it)
                setTurnScreenOn(it)
            }
        }

        setContent {
            val settingsState by settingsViewModel.settingsState.collectAsStateWithLifecycle()

            val darkTheme = when (settingsState.theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            val seed = settingsState.colorScheme

            TomatoTheme(
                darkTheme = darkTheme,
                seedColor = seed,
                blackTheme = settingsState.blackTheme
            ) {
                val colorScheme = colorScheme
                LaunchedEffect(colorScheme) {
                    stateRepository.colorScheme = colorScheme
                }
                LaunchedEffect(settingsState.flipToFocusEnabled) {
                    flipToFocusController.refresh()
                }

                AppScreen(
                    isAODEnabled = settingsState.aodEnabled,
                    onCheckForUpdates = {
                        haokeUpdateController.triggerManualCheck(lifecycleScope)
                    },
                    updateHost = { isHomeSettled ->
                        HaokeUpdateHost(
                            controller = haokeUpdateController,
                            isHomeSettled = isHomeSettled
                        )
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val expectedLocale = AppLanguageManager.resolveEffectiveLocale(this)
        if (appliedLocale != null && appliedLocale != expectedLocale) {
            recreate()
            return
        }
        AppLanguageManager.applyDefaultLocale(expectedLocale)
        resumeStoredTimer()
    }

    override fun onResume() {
        super.onResume()
        flipToFocusController.acquire()
    }

    override fun onPause() {
        flipToFocusController.release()
        super.onPause()
    }

    /** Restores the stored session, and hands it to [TimerService] if it is still running */
    private fun resumeStoredTimer() = lifecycleScope.launch {
        timerManager.awaitRestore()

        if (!stateRepository.timerState.value.timerRunning || TimerService.isRunning) return@launch

        try {
            startService(
                Intent(this@MainActivity, TimerService::class.java)
                    .setAction(TimerService.Actions.RESUME.toString())
            )
        } catch (e: Exception) {
            Log.e("MainActivity", "Cannot resume the stored timer: ${e.message}")
        }
    }
}
