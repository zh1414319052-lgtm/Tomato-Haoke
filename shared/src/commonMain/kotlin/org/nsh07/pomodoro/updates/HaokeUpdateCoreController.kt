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

package org.nsh07.pomodoro.updates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.time.Instant

interface HaokeUpdateStore {
    fun getIgnoredVersionCode(): Long
    fun setIgnoredVersionCode(versionCode: Long)

    fun getSnoozedVersionCode(): Long = -1L
    fun getSnoozeUntilEpochMs(): Long = 0L
    fun setSnoozed(versionCode: Long, untilEpochMs: Long) {}

    fun getAcknowledgedVersionCode(): Long = -1L
    fun setAcknowledgedVersionCode(versionCode: Long) {}

    fun getLastSeenRevision(): Long = -1L
    fun getLastSeenPayloadSha256(): String? = null
    fun setLastSeenCheckpoint(revision: Long, payloadSha256: String) {}
}

interface HaokeManifestFetcher {
    suspend fun fetchRawManifest(endpointUrl: String): Result<String>
}

sealed interface HaokeUpdateUiEvent {
    data object CheckingManual : HaokeUpdateUiEvent
    data class UpToDateManual(val currentVersionName: String) : HaokeUpdateUiEvent
    data object FailedManual : HaokeUpdateUiEvent
}

data class HaokeUpdateUiState(
    val pendingPrompt: HaokeReleaseInfo? = null,
    val isChecking: Boolean = false
)

/**
 * Single-flight Haoke update coordinator:
 * - Quiet automatic foreground checks with 60s debounce & max 2 bounded retries (60s, 300s default)
 * - Manual checks bypass debounce, snooze, acknowledgement & ignore without bypassing security validation
 * - Persists feed revision + payload digest anti-rollback checkpoints, 24h Later snooze, Ignore, and Ack
 */
class HaokeUpdateCoreController(
    private val clientIdentityProvider: () -> HaokeClientIdentity,
    private val fetcher: HaokeManifestFetcher,
    private val store: HaokeUpdateStore,
    private val trustConfig: HaokeUpdateTrustConfig = HaokeUpdateTrustConfig(),
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val nowInstant: () -> Instant = { Instant.now() },
    private val autoCheckDebounceMs: Long = 60_000L,
    private val snoozeDurationMs: Long = 24L * 3600L * 1000L,
    private val retryDelaysMs: List<Long> = listOf(60_000L, 300_000L)
) {
    constructor(
        clientIdentity: HaokeClientIdentity,
        fetcher: HaokeManifestFetcher,
        store: HaokeUpdateStore,
        trustConfig: HaokeUpdateTrustConfig = HaokeUpdateTrustConfig(),
        clockMillis: () -> Long = { System.currentTimeMillis() },
        nowInstant: () -> Instant = { Instant.now() },
        autoCheckDebounceMs: Long = 60_000L,
        snoozeDurationMs: Long = 24L * 3600L * 1000L,
        retryDelaysMs: List<Long> = listOf(60_000L, 300_000L)
    ) : this(
        clientIdentityProvider = { clientIdentity },
        fetcher = fetcher,
        store = store,
        trustConfig = trustConfig,
        clockMillis = clockMillis,
        nowInstant = nowInstant,
        autoCheckDebounceMs = autoCheckDebounceMs,
        snoozeDurationMs = snoozeDurationMs,
        retryDelaysMs = retryDelaysMs
    )

    private val checkMutex = Mutex()
    private val _uiState = MutableStateFlow(HaokeUpdateUiState())
    val uiState: StateFlow<HaokeUpdateUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<HaokeUpdateUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<HaokeUpdateUiEvent> = _events.asSharedFlow()

    private var lastAutoCheckAtMs: Long = -1L
    private var activeJob: Job? = null

    fun triggerAutoCheck(scope: CoroutineScope) {
        val nowMs = clockMillis()
        if (lastAutoCheckAtMs >= 0L && nowMs - lastAutoCheckAtMs < autoCheckDebounceMs) {
            return
        }
        if (activeJob?.isActive == true) return
        lastAutoCheckAtMs = nowMs
        activeJob = scope.launch {
            runCheck(manual = false)
        }
    }

    fun triggerManualCheck(scope: CoroutineScope) {
        if (activeJob?.isActive == true) return
        _events.tryEmit(HaokeUpdateUiEvent.CheckingManual)
        activeJob = scope.launch {
            runCheck(manual = true)
        }
    }

    fun cancelPendingChecks() {
        activeJob?.cancel()
        activeJob = null
    }

    suspend fun runCheck(manual: Boolean): HaokeManifestVerificationResult {
        if (!checkMutex.tryLock()) {
            return HaokeManifestVerificationResult.UpToDate("already_in_flight")
        }
        try {
            _uiState.value = _uiState.value.copy(isChecking = true)
            val clientIdentity = clientIdentityProvider()
            val endpoint = HaokeUpdateManifestVerifier.buildEndpointUrl(
                applicationId = clientIdentity.applicationId,
                channel = clientIdentity.channel,
                baseOrigin = trustConfig.baseOrigin
            )

            val maxAttempts = if (manual) 1 else (1 + retryDelaysMs.size)
            var lastError = "network_error"

            for (attempt in 0 until maxAttempts) {
                val fetchResult = fetcher.fetchRawManifest(endpoint)
                if (fetchResult.isSuccess) {
                    val raw = fetchResult.getOrThrow()
                    val verified = HaokeUpdateManifestVerifier.verify(
                        rawJson = raw,
                        client = clientIdentity,
                        trust = trustConfig,
                        now = nowInstant(),
                        lastSeenRevision = store.getLastSeenRevision(),
                        lastSeenPayloadSha256 = store.getLastSeenPayloadSha256()
                    )
                    handleVerificationResult(verified, clientIdentity, manual)
                    return verified
                } else {
                    lastError = fetchResult.exceptionOrNull()?.message ?: "network_error"
                    if (!manual && attempt < retryDelaysMs.size) {
                        delay(retryDelaysMs[attempt])
                    }
                }
            }

            if (manual) {
                _events.tryEmit(HaokeUpdateUiEvent.FailedManual)
            }
            return HaokeManifestVerificationResult.Rejected(lastError)
        } finally {
            _uiState.value = _uiState.value.copy(isChecking = false)
            checkMutex.unlock()
        }
    }

    private fun handleVerificationResult(
        result: HaokeManifestVerificationResult,
        clientIdentity: HaokeClientIdentity,
        manual: Boolean
    ) {
        when (result) {
            is HaokeManifestVerificationResult.UpdateAvailable -> {
                runCatching {
                    store.setLastSeenCheckpoint(result.feedRevision, result.payloadSha256)
                }
                val versionCode = result.release.versionCode
                val nowMs = clockMillis()
                val ignored = store.getIgnoredVersionCode() == versionCode
                val acknowledged = store.getAcknowledgedVersionCode() == versionCode
                val snoozed = store.getSnoozedVersionCode() == versionCode &&
                    nowMs < store.getSnoozeUntilEpochMs()
                val suppressedByAutoRules = !manual && (ignored || acknowledged || snoozed)
                if (!suppressedByAutoRules) {
                    _uiState.value = _uiState.value.copy(pendingPrompt = result.release)
                }
            }
            is HaokeManifestVerificationResult.UpToDate -> {
                if (result.feedRevision != null && result.payloadSha256 != null) {
                    runCatching {
                        store.setLastSeenCheckpoint(result.feedRevision, result.payloadSha256)
                    }
                }
                // Never keep a stale cached prompt alive if server withdrew or no update applies.
                if (_uiState.value.pendingPrompt != null) {
                    _uiState.value = _uiState.value.copy(pendingPrompt = null)
                }
                if (manual) {
                    _events.tryEmit(HaokeUpdateUiEvent.UpToDateManual(clientIdentity.currentVersionName))
                }
            }
            is HaokeManifestVerificationResult.Rejected -> {
                if (manual) {
                    _events.tryEmit(HaokeUpdateUiEvent.FailedManual)
                }
            }
        }
    }

    fun onLater() {
        val current = _uiState.value.pendingPrompt
        if (current != null) {
            runCatching {
                store.setSnoozed(current.versionCode, clockMillis() + snoozeDurationMs)
            }
        }
        _uiState.value = _uiState.value.copy(pendingPrompt = null)
    }

    fun onIgnoreVersion() {
        val current = _uiState.value.pendingPrompt
        if (current != null) {
            runCatching {
                store.setIgnoredVersionCode(current.versionCode)
            }
        }
        _uiState.value = _uiState.value.copy(pendingPrompt = null)
    }

    fun onOpenedExternalLink() {
        val current = _uiState.value.pendingPrompt
        if (current != null) {
            runCatching {
                store.setAcknowledgedVersionCode(current.versionCode)
            }
        }
        _uiState.value = _uiState.value.copy(pendingPrompt = null)
    }

    fun onDismissedByBack() {
        val current = _uiState.value.pendingPrompt
        if (current != null) {
            runCatching {
                store.setAcknowledgedVersionCode(current.versionCode)
            }
        }
        _uiState.value = _uiState.value.copy(pendingPrompt = null)
    }

    fun onPresentationRollback() {
        // Route became unsafe before user saw prompt: clear prompt without consuming reminder state.
        _uiState.value = _uiState.value.copy(pendingPrompt = null)
    }
}
