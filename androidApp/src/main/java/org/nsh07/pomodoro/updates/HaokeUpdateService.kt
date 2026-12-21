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

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.nsh07.pomodoro.BuildConfig
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

class AndroidHaokeUpdateStore(
    context: Context,
    scopeKey: String
) : HaokeUpdateStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val prefix = "${scopeKey}_"

    override fun getIgnoredVersionCode(): Long =
        prefs.getLong(prefix + KEY_IGNORED_VERSION_CODE, -1L)

    override fun setIgnoredVersionCode(versionCode: Long) {
        prefs.edit().putLong(prefix + KEY_IGNORED_VERSION_CODE, versionCode).apply()
    }

    override fun getSnoozedVersionCode(): Long =
        prefs.getLong(prefix + KEY_SNOOZED_VERSION_CODE, -1L)

    override fun getSnoozeUntilEpochMs(): Long =
        prefs.getLong(prefix + KEY_SNOOZE_UNTIL_MS, 0L)

    override fun setSnoozed(versionCode: Long, untilEpochMs: Long) {
        prefs.edit()
            .putLong(prefix + KEY_SNOOZED_VERSION_CODE, versionCode)
            .putLong(prefix + KEY_SNOOZE_UNTIL_MS, untilEpochMs)
            .apply()
    }

    override fun getAcknowledgedVersionCode(): Long =
        prefs.getLong(prefix + KEY_ACKNOWLEDGED_VERSION_CODE, -1L)

    override fun setAcknowledgedVersionCode(versionCode: Long) {
        prefs.edit().putLong(prefix + KEY_ACKNOWLEDGED_VERSION_CODE, versionCode).apply()
    }

    override fun getLastSeenRevision(): Long =
        prefs.getLong(prefix + KEY_LAST_SEEN_REVISION, -1L)

    override fun getLastSeenPayloadSha256(): String? =
        prefs.getString(prefix + KEY_LAST_SEEN_PAYLOAD_SHA256, null)

    override fun setLastSeenCheckpoint(revision: Long, payloadSha256: String) {
        prefs.edit()
            .putLong(prefix + KEY_LAST_SEEN_REVISION, revision)
            .putString(prefix + KEY_LAST_SEEN_PAYLOAD_SHA256, payloadSha256)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "haoke_client_updates_prefs_v1"
        private const val KEY_IGNORED_VERSION_CODE = "ignored_version_code"
        private const val KEY_SNOOZED_VERSION_CODE = "snoozed_version_code"
        private const val KEY_SNOOZE_UNTIL_MS = "snooze_until_ms"
        private const val KEY_ACKNOWLEDGED_VERSION_CODE = "acknowledged_version_code"
        private const val KEY_LAST_SEEN_REVISION = "last_seen_revision"
        private const val KEY_LAST_SEEN_PAYLOAD_SHA256 = "last_seen_payload_sha256"
    }
}

class AndroidHaokeManifestFetcher : HaokeManifestFetcher {
    override suspend fun fetchRawManifest(endpointUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(HaokeUpdateManifestVerifier.isSafeOfficialActionUrl(endpointUrl)) {
                "Blocked non-official update endpoint"
            }
            val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Tomato-Haoke/${BuildConfig.VERSION_NAME}")
            }
            try {
                val status = conn.responseCode
                require(status in 200..299) { "HTTP $status" }
                val stream = conn.inputStream
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    require(total <= MAX_RESPONSE_BYTES) { "Response exceeds 64 KiB cap" }
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            } finally {
                conn.disconnect()
            }
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 12_000
        private const val MAX_RESPONSE_BYTES = 65_536
    }
}

object AndroidHaokeClientFactory {
    fun createController(context: Context): HaokeUpdateCoreController {
        val appContext = context.applicationContext
        val applicationId = BuildConfig.APPLICATION_ID
        val channel = if (BuildConfig.DEBUG || applicationId.endsWith(".debug")) "qa" else "stable"
        val certSha256 = readInstalledSigningCertSha256(appContext)
        val supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val scopeKey = "${applicationId}_${channel}_${certSha256?.take(12) ?: "nocert"}"

        return HaokeUpdateCoreController(
            clientIdentityProvider = {
                HaokeClientIdentity(
                    applicationId = applicationId,
                    channel = channel,
                    currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
                    currentVersionName = BuildConfig.VERSION_NAME,
                    installedCertificateSha256 = certSha256,
                    deviceSdkInt = Build.VERSION.SDK_INT,
                    deviceSupportedAbis = supportedAbis,
                    preferChinese = Locale.getDefault().language.equals("zh", ignoreCase = true)
                )
            },
            fetcher = AndroidHaokeManifestFetcher(),
            store = AndroidHaokeUpdateStore(appContext, scopeKey),
            trustConfig = HaokeUpdateTrustConfig()
        )
    }

    @Suppress("DEPRECATION")
    private fun readInstalledSigningCertSha256(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return null
                val signers = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return null

            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }
}
