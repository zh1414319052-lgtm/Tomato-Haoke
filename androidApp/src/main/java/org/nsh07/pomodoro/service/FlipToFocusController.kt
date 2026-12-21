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

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import org.nsh07.pomodoro.data.StateRepository
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerAction
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode
import kotlin.math.hypot

/**
 * Battery-safe Flip-to-Focus sensor monitor using gravity/accelerometer (zero extra permissions).
 *
 * Placing the phone face-down stably (~1.2s) starts/resumes focus; flipping it face-up (~0.9s)
 * pauses an active focus session.
 */
class FlipToFocusController(
    private val context: Context,
    private val stateRepository: StateRepository,
    private val timerHelper: TimerHelper
) : SensorEventListener {

    private val sensorManager by lazy {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    private val vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val lock = Any()
    private var activeClients = 0
    private var registered = false

    private var smoothX = 0f
    private var smoothY = 0f
    private var smoothZ = 9.8f
    private var initialized = false

    private var faceDownSinceMs = 0L
    private var faceUpSinceMs = 0L
    private var lastTriggerMs = 0L
    private var wasFaceDownState = false

    fun acquire() {
        synchronized(lock) {
            activeClients++
            refreshRegistrationLocked()
        }
    }

    fun release() {
        synchronized(lock) {
            activeClients = (activeClients - 1).coerceAtLeast(0)
            refreshRegistrationLocked()
        }
    }

    fun refresh() {
        synchronized(lock) {
            refreshRegistrationLocked()
        }
    }

    private fun refreshRegistrationLocked() {
        val shouldListen = activeClients > 0 && stateRepository.settingsState.value.flipToFocusEnabled
        if (shouldListen && !registered) {
            val sm = sensorManager ?: return
            val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                ?: return
            initialized = false
            faceDownSinceMs = 0L
            faceUpSinceMs = 0L
            wasFaceDownState = false
            registered = sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        } else if (!shouldListen && registered) {
            sensorManager?.unregisterListener(this)
            registered = false
            faceDownSinceMs = 0L
            faceUpSinceMs = 0L
            wasFaceDownState = false
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!stateRepository.settingsState.value.flipToFocusEnabled) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        if (!initialized) {
            smoothX = x
            smoothY = y
            smoothZ = z
            initialized = true
            wasFaceDownState = z < FACE_DOWN_Z_THRESHOLD
            return
        }

        val alpha = 0.25f
        smoothX += alpha * (x - smoothX)
        smoothY += alpha * (y - smoothY)
        smoothZ += alpha * (z - smoothZ)

        val tiltXY = hypot(smoothX.toDouble(), smoothY.toDouble()).toFloat()
        val now = SystemClock.elapsedRealtime()
        val timerState = stateRepository.timerState.value

        if (timerState.alarmRinging || timerState.timerMode != TimerMode.FOCUS) {
            faceDownSinceMs = 0L
            faceUpSinceMs = 0L
            return
        }

        val isFaceDown = smoothZ < FACE_DOWN_Z_THRESHOLD && tiltXY < MAX_FLAT_TILT
        val isFaceUp = smoothZ > FACE_UP_Z_THRESHOLD && tiltXY < MAX_FLAT_TILT

        if (isFaceDown) {
            faceUpSinceMs = 0L
            if (!wasFaceDownState) {
                if (faceDownSinceMs == 0L) {
                    faceDownSinceMs = now
                } else if (now - faceDownSinceMs >= FACE_DOWN_HOLD_MS && now - lastTriggerMs >= COOLDOWN_MS) {
                    wasFaceDownState = true
                    faceDownSinceMs = 0L
                    lastTriggerMs = now
                    if (!timerState.timerRunning) {
                        pulseFeedback()
                        timerHelper.onAction(TimerAction.ToggleTimer)
                    }
                }
            }
        } else if (isFaceUp) {
            faceDownSinceMs = 0L
            if (wasFaceDownState) {
                if (faceUpSinceMs == 0L) {
                    faceUpSinceMs = now
                } else if (now - faceUpSinceMs >= FACE_UP_HOLD_MS && now - lastTriggerMs >= COOLDOWN_MS) {
                    wasFaceDownState = false
                    faceUpSinceMs = 0L
                    lastTriggerMs = now
                    if (timerState.timerRunning) {
                        pulseFeedback()
                        timerHelper.onAction(TimerAction.ToggleTimer)
                    }
                }
            }
        } else {
            faceDownSinceMs = 0L
            faceUpSinceMs = 0L
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun pulseFeedback() {
        runCatching {
            val v = vibrator ?: return
            if (v.hasVibrator()) {
                v.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private companion object {
        const val FACE_DOWN_Z_THRESHOLD = -8.3f
        const val FACE_UP_Z_THRESHOLD = 7.5f
        const val MAX_FLAT_TILT = 4.8f
        const val FACE_DOWN_HOLD_MS = 1_200L
        const val FACE_UP_HOLD_MS = 900L
        const val COOLDOWN_MS = 2_000L
    }
}
