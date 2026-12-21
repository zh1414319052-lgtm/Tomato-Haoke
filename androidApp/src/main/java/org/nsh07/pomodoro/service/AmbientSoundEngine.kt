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
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.nsh07.pomodoro.data.AmbientSoundType
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Pure offline procedural ambient sound engine using [AudioTrack].
 * Generates pleasant, low-CPU ambient focus soundscapes without bundled audio blobs or network.
 */
class AmbientSoundEngine(private val context: Context) {

    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    @Volatile
    private var currentType: AmbientSoundType = AmbientSoundType.NONE

    @Volatile
    private var targetVolume: Float = 0.45f

    @Volatile
    private var mixWithMusic: Boolean = true

    @Volatile
    private var playing: Boolean = false

    private var playbackJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    fun sync(
        shouldPlay: Boolean,
        soundType: AmbientSoundType,
        volume: Float,
        mixWithBackgroundMusic: Boolean
    ) {
        val clampedVolume = volume.coerceIn(0f, 1f)
        targetVolume = clampedVolume

        if (!shouldPlay || soundType == AmbientSoundType.NONE || clampedVolume <= 0.001f) {
            stop()
            return
        }

        synchronized(lock) {
            val needRestart = !playing ||
                currentType != soundType ||
                mixWithMusic != mixWithBackgroundMusic ||
                playbackJob?.isActive != true

            currentType = soundType
            mixWithMusic = mixWithBackgroundMusic

            if (needRestart) {
                stopLocked()
                playing = true
                requestAudioFocusIfNeeded(mixWithBackgroundMusic)
                playbackJob = scope.launch {
                    runSynthLoop(soundType)
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            stopLocked()
        }
    }

    private fun stopLocked() {
        playing = false
        playbackJob?.cancel()
        playbackJob = null
        abandonAudioFocus()
    }

    private fun requestAudioFocusIfNeeded(mix: Boolean) {
        if (mix) {
            abandonAudioFocus()
            return
        }
        val am = audioManager ?: return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener { change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS) {
                        stop()
                    }
                }
                .build()
            am.requestAudioFocus(req)
            focusRequest = req
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        focusRequest?.let { req ->
            runCatching { am.abandonAudioFocusRequest(req) }
        }
        focusRequest = null
    }

    private fun runSynthLoop(soundType: AmbientSoundType) {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(CHUNK_SAMPLES * 2)

        var track: AudioTrack? = null
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()

            val buffer = ShortArray(CHUNK_SAMPLES)
            val state = SynthState()
            var smoothedGain = 0f

            while (playing && scope.isActive) {
                val goal = targetVolume.coerceIn(0f, 1f)
                fillBuffer(soundType, buffer, state, smoothedGain, goal) { newGain ->
                    smoothedGain = newGain
                }
                if (!playing) break
                val written = track.write(buffer, 0, buffer.size)
                if (written < 0) break
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ambient audio synthesis error: ${e.message}", e)
        } finally {
            runCatching {
                track?.pause()
                track?.flush()
                track?.stop()
                track?.release()
            }
        }
    }

    private class SynthState {
        val rng = Random(System.nanoTime())
        // Paul Kellet pink-noise filter stages
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        var b3 = 0.0
        var b4 = 0.0
        var b5 = 0.0
        var b6 = 0.0
        // Brown noise integrator & low-pass memory
        var brown = 0.0
        var lp = 0.0
        var lp2 = 0.0
        // Rain droplets & fireplace crackles
        var dropEnv = 0.0
        var dropPhase = 0.0
        var dropFreq = 900.0
        var crackleEnv = 0.0
        var sampleIndex = 0L

        fun nextWhite(): Double = rng.nextDouble() * 2.0 - 1.0

        fun nextPink(): Double {
            val white = nextWhite()
            b0 = 0.99886 * b0 + white * 0.0555179
            b1 = 0.99332 * b1 + white * 0.0750759
            b2 = 0.96900 * b2 + white * 0.1538520
            b3 = 0.86650 * b3 + white * 0.3104856
            b4 = 0.55000 * b4 + white * 0.5329522
            b5 = -0.7616 * b5 - white * 0.0168980
            val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.11
            b6 = white * 0.115926
            return pink
        }

        fun nextBrown(): Double {
            brown = (brown + 0.025 * nextWhite()) * 0.992
            return brown.coerceIn(-1.0, 1.0)
        }
    }

    private inline fun fillBuffer(
        type: AmbientSoundType,
        out: ShortArray,
        s: SynthState,
        startGain: Float,
        goalGain: Float,
        onGainUpdated: (Float) -> Unit
    ) {
        var gain = startGain
        val gainStep = 0.00018f // ~230ms smooth ramp at 24kHz

        for (i in out.indices) {
            gain = when {
                gain < goalGain -> (gain + gainStep).coerceAtMost(goalGain)
                gain > goalGain -> (gain - gainStep).coerceAtLeast(goalGain)
                else -> gain
            }

            val t = s.sampleIndex.toDouble() / SAMPLE_RATE
            val rawSample = when (type) {
                AmbientSoundType.PINK -> s.nextPink() * 0.65

                AmbientSoundType.BROWN -> {
                    val b = s.nextBrown()
                    s.lp += 0.18 * (b - s.lp)
                    s.lp * 0.95
                }

                AmbientSoundType.RAIN -> {
                    val pink = s.nextPink()
                    val swell = 0.78 + 0.22 * sin(2.0 * PI * 0.07 * t)
                    s.lp += 0.32 * (pink - s.lp)
                    if (s.rng.nextDouble() < 0.00045) {
                        s.dropEnv = 0.16 + s.rng.nextDouble() * 0.16
                        s.dropFreq = 700.0 + s.rng.nextDouble() * 1400.0
                        s.dropPhase = 0.0
                    }
                    var drop = 0.0
                    if (s.dropEnv > 0.0005) {
                        drop = sin(s.dropPhase) * s.dropEnv
                        s.dropPhase += 2.0 * PI * s.dropFreq / SAMPLE_RATE
                        s.dropEnv *= 0.988
                    }
                    (s.lp * 0.72 * swell + drop) * 0.85
                }

                AmbientSoundType.OCEAN -> {
                    val waveLfo = 0.5 + 0.5 * sin(2.0 * PI * 0.11 * t)
                    val waveEnv = 0.25 + 0.75 * waveLfo * waveLfo
                    val surf = s.nextPink() * 0.55 + s.nextBrown() * 0.65
                    val cutoff = 0.06 + 0.22 * waveLfo
                    s.lp += cutoff * (surf - s.lp)
                    s.lp * waveEnv * 0.95
                }

                AmbientSoundType.FIREPLACE -> {
                    val rumble = s.nextBrown()
                    s.lp += 0.07 * (rumble - s.lp)
                    if (s.rng.nextDouble() < 0.00035) {
                        s.crackleEnv = 0.30 + s.rng.nextDouble() * 0.45
                    }
                    var crackle = 0.0
                    if (s.crackleEnv > 0.001) {
                        val hp = s.nextWhite() - s.lp2
                        s.lp2 += 0.45 * (hp - s.lp2)
                        crackle = hp * s.crackleEnv * 0.45
                        s.crackleEnv *= 0.965
                    }
                    (s.lp * 0.9 + crackle) * 0.9
                }

                AmbientSoundType.TICK -> {
                    val posInSec = (s.sampleIndex % SAMPLE_RATE).toDouble() / SAMPLE_RATE
                    val warmFloor = s.nextBrown() * 0.06
                    val tick = if (posInSec < 0.045) {
                        val env = exp(-posInSec * 120.0)
                        val isOddSecond = ((s.sampleIndex / SAMPLE_RATE) % 2L) == 1L
                        val freq = if (isOddSecond) 680.0 else 560.0
                        sin(2.0 * PI * freq * posInSec) * env * 0.52
                    } else {
                        0.0
                    }
                    warmFloor + tick
                }

                AmbientSoundType.NONE -> 0.0
            }

            s.sampleIndex++
            val shaped = tanh(rawSample * gain.toDouble()) * Short.MAX_VALUE
            out[i] = shaped.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        onGainUpdated(gain)
    }

    private companion object {
        const val TAG = "AmbientSoundEngine"
        const val SAMPLE_RATE = 24_000
        const val CHUNK_SAMPLES = 2_048
    }
}
