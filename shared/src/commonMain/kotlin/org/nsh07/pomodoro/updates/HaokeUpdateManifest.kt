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

import java.net.URI
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.Base64

data class HaokeUpdateTrustConfig(
    val softwareId: String = DEFAULT_SOFTWARE_ID,
    val trustedKeyId: String = DEFAULT_TRUSTED_KEY_ID,
    val trustedPublicKeyBase64: String = DEFAULT_TRUSTED_PUBLIC_KEY_BASE64,
    val stableApplicationId: String = STABLE_APPLICATION_ID,
    val qaApplicationId: String = QA_APPLICATION_ID,
    val stableCertificateSha256: String = STABLE_CERTIFICATE_SHA256,
    val baseOrigin: String = OFFICIAL_BASE_ORIGIN
) {
    companion object {
        const val OFFICIAL_BASE_ORIGIN = "https://haoke.org"
        const val API_PATH_PREFIX = "/api/client-updates/v1/"
        const val DEFAULT_SOFTWARE_ID = "4acc0f0a8c5eb0d0"
        const val DEFAULT_TRUSTED_KEY_ID = "haoke-updates-000ef7a45a5a58d5"
        const val DEFAULT_TRUSTED_PUBLIC_KEY_BASE64 = "+8cSV1C+t+6GipgPi3a2zjZ4T3W/Z+tZDKzzO4tQXOY="
        const val STABLE_APPLICATION_ID = "org.nsh07.pomodoro"
        const val QA_APPLICATION_ID = "org.nsh07.pomodoro.debug"
        const val STABLE_CERTIFICATE_SHA256 =
            "4509aaa0dffd7b480ee47372269e5fe5f5795ec5995fe18f9bbf03fb4223569b"
    }
}

data class HaokeClientIdentity(
    val applicationId: String,
    val channel: String,
    val currentVersionCode: Long,
    val currentVersionName: String,
    val installedCertificateSha256: String?,
    val deviceSdkInt: Int = 26,
    val deviceSupportedAbis: List<String> = emptyList(),
    val preferChinese: Boolean = true
)

data class HaokeReleaseInfo(
    val releaseId: String,
    val versionName: String,
    val versionCode: Long,
    val title: String,
    val releaseNotes: String,
    val actionUrl: String,
    val publishedAt: String?,
    val signerSha256: String,
    val apkSha256: String,
    val sizeBytes: Long,
    val minSdk: Int,
    val abis: List<String>
)

sealed interface HaokeManifestVerificationResult {
    data class UpdateAvailable(
        val release: HaokeReleaseInfo,
        val feedRevision: Long,
        val payloadSha256: String
    ) : HaokeManifestVerificationResult

    data class UpToDate(
        val reason: String,
        val feedRevision: Long? = null,
        val payloadSha256: String? = null
    ) : HaokeManifestVerificationResult

    data class Rejected(val reason: String) : HaokeManifestVerificationResult
}

/**
 * Verifies Haoke Android v1 Ed25519-signed client update envelopes over exact decoded payload bytes
 * with strict fail-closed validation (signature, identity, certificate, window, rollback, ABI/SDK).
 */
object HaokeUpdateManifestVerifier {
    private val ALLOWED_HOSTS = setOf("haoke.org", "www.haoke.org")
    private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")
    private const val MAX_ENVELOPE_BYTES = 65_536
    private const val MAX_PAYLOAD_BYTES = 32_768
    private const val MAX_VALIDITY_SECONDS = 48L * 3600L
    private const val MAX_ISSUED_AT_CLOCK_SKEW_SECONDS = 5L * 60L

    fun buildEndpointUrl(
        applicationId: String,
        channel: String,
        baseOrigin: String = HaokeUpdateTrustConfig.OFFICIAL_BASE_ORIGIN
    ): String {
        val origin = baseOrigin.trimEnd('/')
        return "$origin${HaokeUpdateTrustConfig.API_PATH_PREFIX}$applicationId/$channel"
    }

    fun isSafeOfficialActionUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        val host = uri.host?.lowercase() ?: return false
        if (scheme != "https") return false
        if (host !in ALLOWED_HOSTS) return false
        if (uri.userInfo != null) return false
        if (uri.port != -1 && uri.port != 443) return false
        return true
    }

    fun verify(
        rawJson: String,
        client: HaokeClientIdentity,
        trust: HaokeUpdateTrustConfig = HaokeUpdateTrustConfig(),
        now: Instant = Instant.now(),
        lastSeenRevision: Long = -1L,
        lastSeenPayloadSha256: String? = null
    ): HaokeManifestVerificationResult {
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_ENVELOPE_BYTES) {
            return HaokeManifestVerificationResult.Rejected("envelope_too_large")
        }

        val root = runCatching { SimpleJsonParser.parse(rawJson) }.getOrNull() as? JsonVal.Obj
            ?: return HaokeManifestVerificationResult.Rejected("invalid_json")

        val algorithm = root.stringField("algorithm")
            ?: return HaokeManifestVerificationResult.Rejected("missing_algorithm")
        if (algorithm != "Ed25519") {
            return HaokeManifestVerificationResult.Rejected("unsupported_algorithm")
        }

        val keyId = root.stringField("keyId")
            ?: return HaokeManifestVerificationResult.Rejected("missing_key_id")
        if (keyId != trust.trustedKeyId) {
            return HaokeManifestVerificationResult.Rejected("untrusted_key_id")
        }

        val payloadB64 = root.stringField("payload")
            ?: return HaokeManifestVerificationResult.Rejected("missing_payload")
        val payloadBytes = decodeStandardBase64(payloadB64)
            ?: return HaokeManifestVerificationResult.Rejected("invalid_payload_base64")
        if (payloadBytes.isEmpty() || payloadBytes.size > MAX_PAYLOAD_BYTES) {
            return HaokeManifestVerificationResult.Rejected("invalid_payload_size")
        }

        val signatureB64 = root.stringField("signature")
            ?: return HaokeManifestVerificationResult.Rejected("missing_signature")
        val signatureBytes = decodeStandardBase64(signatureB64)
            ?: return HaokeManifestVerificationResult.Rejected("invalid_signature_base64")
        if (signatureBytes.size != 64) {
            return HaokeManifestVerificationResult.Rejected("invalid_signature_length")
        }

        val publicKeyBytes = decodeStandardBase64(trust.trustedPublicKeyBase64)
            ?: return HaokeManifestVerificationResult.Rejected("invalid_pinned_public_key")
        if (publicKeyBytes.size != 32) {
            return HaokeManifestVerificationResult.Rejected("invalid_pinned_public_key")
        }

        // Verify Ed25519 signature over the exact decoded payload bytes BEFORE parsing or trusting JSON.
        if (!Ed25519Verifier.verify(payloadBytes, signatureBytes, publicKeyBytes)) {
            return HaokeManifestVerificationResult.Rejected("invalid_ed25519_signature")
        }

        val payloadSha256 = sha256Hex(payloadBytes)
        val payloadText = runCatching { payloadBytes.toString(Charsets.UTF_8) }.getOrNull()
            ?: return HaokeManifestVerificationResult.Rejected("invalid_payload_utf8")
        val payloadObj = runCatching { SimpleJsonParser.parse(payloadText) }.getOrNull() as? JsonVal.Obj
            ?: return HaokeManifestVerificationResult.Rejected("invalid_payload_json")

        // Validate payload schema, identity & monotonic revision.
        if (payloadObj.intField("schemaVersion") != 1) {
            return HaokeManifestVerificationResult.Rejected("unsupported_payload_schema")
        }
        val manifestAppId = payloadObj.stringField("applicationId")
        if (manifestAppId != client.applicationId) {
            return HaokeManifestVerificationResult.Rejected("application_id_mismatch")
        }
        val manifestChannel = payloadObj.stringField("channel")
        if (manifestChannel == null || manifestChannel != client.channel.lowercase()) {
            return HaokeManifestVerificationResult.Rejected("channel_mismatch")
        }
        val revision = payloadObj.longField("revision")
        if (revision == null || revision < 0L) {
            return HaokeManifestVerificationResult.Rejected("invalid_revision")
        }
        if (lastSeenRevision >= 0L) {
            if (revision < lastSeenRevision) {
                return HaokeManifestVerificationResult.Rejected("revision_rollback")
            }
            if (revision == lastSeenRevision &&
                !lastSeenPayloadSha256.isNullOrBlank() &&
                payloadSha256 != lastSeenPayloadSha256
            ) {
                return HaokeManifestVerificationResult.Rejected("same_revision_content_changed")
            }
        }

        // Validate temporal window (max 48h validity, max 5min future issuedAt skew).
        val issuedAtStr = payloadObj.stringField("issuedAt")
            ?: return HaokeManifestVerificationResult.Rejected("missing_issued_at")
        val expiresAtStr = payloadObj.stringField("expiresAt")
            ?: return HaokeManifestVerificationResult.Rejected("missing_expires_at")
        val issuedAt = runCatching { Instant.parse(issuedAtStr) }.getOrNull()
            ?: return HaokeManifestVerificationResult.Rejected("invalid_issued_at")
        val expiresAt = runCatching { Instant.parse(expiresAtStr) }.getOrNull()
            ?: return HaokeManifestVerificationResult.Rejected("invalid_expires_at")
        if (!expiresAt.isAfter(issuedAt)) {
            return HaokeManifestVerificationResult.Rejected("invalid_time_window")
        }
        if (Duration.between(issuedAt, expiresAt).seconds > MAX_VALIDITY_SECONDS) {
            return HaokeManifestVerificationResult.Rejected("validity_window_too_long")
        }
        if (issuedAt.isAfter(now.plusSeconds(MAX_ISSUED_AT_CLOCK_SKEW_SECONDS))) {
            return HaokeManifestVerificationResult.Rejected("issued_at_in_future")
        }
        if (now.isAfter(expiresAt)) {
            return HaokeManifestVerificationResult.Rejected("manifest_expired")
        }

        val status = payloadObj.stringField("status")
            ?: return HaokeManifestVerificationResult.Rejected("missing_status")
        val releaseField = payloadObj.fields["release"]

        if (status == "none" || status == "withdrawn") {
            if (releaseField != null && releaseField !== JsonVal.Null) {
                return HaokeManifestVerificationResult.Rejected("non_null_release_for_inactive_status")
            }
            return HaokeManifestVerificationResult.UpToDate("status_$status", revision, payloadSha256)
        }
        if (status != "published") {
            return HaokeManifestVerificationResult.Rejected("unknown_status")
        }

        val release = releaseField as? JsonVal.Obj
            ?: return HaokeManifestVerificationResult.Rejected("missing_release")

        val releaseId = release.stringField("releaseId")?.trim()?.takeIf { it.isNotEmpty() }
            ?: return HaokeManifestVerificationResult.Rejected("missing_release_id")
        val softwareId = release.stringField("softwareId")
        if (softwareId != trust.softwareId) {
            return HaokeManifestVerificationResult.Rejected("software_id_mismatch")
        }
        val releaseVersionCode = release.longField("versionCode")?.takeIf { it > 0L }
            ?: return HaokeManifestVerificationResult.Rejected("missing_version_code")
        val releaseVersionName = release.stringField("versionName")?.trim()?.takeIf { it.isNotEmpty() }
            ?: return HaokeManifestVerificationResult.Rejected("missing_version_name")
        val publishedAt = release.stringField("publishedAt")?.trim()
            ?.takeIf { runCatching { Instant.parse(it) }.isSuccess }
            ?: return HaokeManifestVerificationResult.Rejected("invalid_published_at")

        val apkSha256 = release.stringField("apkSha256")?.trim()?.lowercase()
        if (apkSha256 == null || !SHA256_REGEX.matches(apkSha256)) {
            return HaokeManifestVerificationResult.Rejected("invalid_apk_sha256")
        }
        val sizeBytes = release.longField("sizeBytes")?.takeIf { it > 0L }
            ?: return HaokeManifestVerificationResult.Rejected("invalid_size_bytes")

        // Verify APK signing certificate continuity (fail closed on stable release channel).
        val expectedCert = when {
            client.channel.equals("stable", ignoreCase = true) -> trust.stableCertificateSha256.lowercase()
            else -> client.installedCertificateSha256?.lowercase()
        }
        val manifestCert = release.stringField("certificateSha256")
            ?.replace(":", "")
            ?.trim()
            ?.lowercase()
            ?.takeIf { SHA256_REGEX.matches(it) }
            ?: return HaokeManifestVerificationResult.Rejected("missing_or_invalid_certificate_sha256")

        if (expectedCert != null) {
            if (manifestCert != expectedCert) {
                return HaokeManifestVerificationResult.Rejected("certificate_sha256_mismatch")
            }
            val installedCert = client.installedCertificateSha256?.replace(":", "")?.trim()?.lowercase()
            if (installedCert != null && client.channel.equals("stable", ignoreCase = true) && installedCert != expectedCert) {
                return HaokeManifestVerificationResult.Rejected("installed_cert_mismatch")
            }
        }

        val pageUrl = release.stringField("pageUrl")?.trim()
            ?: return HaokeManifestVerificationResult.Rejected("missing_page_url")
        if (!isSafeOfficialActionUrl(pageUrl)) {
            return HaokeManifestVerificationResult.Rejected("unsafe_page_url")
        }

        val minSdk = release.intField("minSdk")?.takeIf { it > 0 }
            ?: return HaokeManifestVerificationResult.Rejected("invalid_min_sdk")
        val abisArr = release.fields["abis"] as? JsonVal.Arr
            ?: return HaokeManifestVerificationResult.Rejected("missing_abis")
        val abis = abisArr.items.mapNotNull { (it as? JsonVal.Str)?.value?.trim()?.takeIf { s -> s.isNotEmpty() } }
        if (abis.isEmpty() || abis.size != abisArr.items.size) {
            return HaokeManifestVerificationResult.Rejected("invalid_abis")
        }

        // Localized release notes ({ "zh": "...", "en": "..." }).
        val notesVal = release.fields["notes"]
        val releaseNotes = when (notesVal) {
            is JsonVal.Obj -> {
                val zh = notesVal.stringField("zh")?.trim().orEmpty()
                val en = notesVal.stringField("en")?.trim().orEmpty()
                if (client.preferChinese) {
                    zh.ifBlank { en }
                } else {
                    en.ifBlank { zh }
                }
            }
            is JsonVal.Str -> notesVal.value.trim()
            else -> ""
        }

        // Device compatibility & monotonic version checks.
        if (client.deviceSdkInt < minSdk) {
            return HaokeManifestVerificationResult.UpToDate("incompatible_min_sdk", revision, payloadSha256)
        }
        if (client.deviceSupportedAbis.isNotEmpty() && client.deviceSupportedAbis.none { it in abis }) {
            return HaokeManifestVerificationResult.UpToDate("incompatible_abi", revision, payloadSha256)
        }
        if (releaseVersionCode <= client.currentVersionCode) {
            return HaokeManifestVerificationResult.UpToDate("already_latest", revision, payloadSha256)
        }

        val title = release.stringField("title")?.trim().orEmpty()

        return HaokeManifestVerificationResult.UpdateAvailable(
            release = HaokeReleaseInfo(
                releaseId = releaseId,
                versionName = releaseVersionName,
                versionCode = releaseVersionCode,
                title = title,
                releaseNotes = releaseNotes,
                actionUrl = pageUrl,
                publishedAt = publishedAt,
                signerSha256 = manifestCert,
                apkSha256 = apkSha256,
                sizeBytes = sizeBytes,
                minSdk = minSdk,
                abis = abis
            ),
            feedRevision = revision,
            payloadSha256 = payloadSha256
        )
    }

    private fun decodeStandardBase64(raw: String): ByteArray? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        return runCatching { Base64.getDecoder().decode(cleaned) }.getOrNull()
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Strict RFC 8259 JSON AST & parser (zero org.json dependency).
 */
internal sealed interface JsonVal {
    data class Obj(val fields: Map<String, JsonVal>) : JsonVal {
        fun stringField(key: String): String? = (fields[key] as? Str)?.value
        fun intField(key: String): Int? = (fields[key] as? Num)?.toLongOrNull()?.toInt()
        fun longField(key: String): Long? = (fields[key] as? Num)?.toLongOrNull()
    }
    data class Arr(val items: List<JsonVal>) : JsonVal
    data class Str(val value: String) : JsonVal
    data class Num(val raw: String) : JsonVal {
        fun toLongOrNull(): Long? {
            if (raw.contains('.') || raw.contains('e') || raw.contains('E')) return null
            return raw.toLongOrNull()
        }
    }
    data class Bool(val value: Boolean) : JsonVal
    data object Null : JsonVal
}

internal object SimpleJsonParser {
    fun parse(input: String): JsonVal {
        val p = Parser(input)
        val v = p.parseValue()
        p.skipWs()
        require(p.eof()) { "Trailing characters in JSON" }
        return v
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun eof(): Boolean = pos >= s.length

        fun skipWs() {
            while (pos < s.length) {
                when (s[pos]) {
                    ' ', '\t', '\r', '\n' -> pos++
                    else -> return
                }
            }
        }

        fun parseValue(): JsonVal {
            skipWs()
            require(!eof()) { "Unexpected EOF" }
            return when (s[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonVal.Str(parseString())
                't' -> { consumeLiteral("true"); JsonVal.Bool(true) }
                'f' -> { consumeLiteral("false"); JsonVal.Bool(false) }
                'n' -> { consumeLiteral("null"); JsonVal.Null }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '${s[pos]}' at $pos")
            }
        }

        private fun parseObject(): JsonVal.Obj {
            pos++ // '{'
            skipWs()
            val map = LinkedHashMap<String, JsonVal>()
            if (!eof() && s[pos] == '}') {
                pos++
                return JsonVal.Obj(map)
            }
            while (true) {
                skipWs()
                require(!eof() && s[pos] == '"') { "Expected string key at $pos" }
                val key = parseString()
                skipWs()
                require(!eof() && s[pos] == ':') { "Expected ':' at $pos" }
                pos++
                val value = parseValue()
                map[key] = value
                skipWs()
                require(!eof()) { "Unterminated object" }
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return JsonVal.Obj(map) }
                    else -> error("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): JsonVal.Arr {
            pos++ // '['
            skipWs()
            val list = ArrayList<JsonVal>()
            if (!eof() && s[pos] == ']') {
                pos++
                return JsonVal.Arr(list)
            }
            while (true) {
                list.add(parseValue())
                skipWs()
                require(!eof()) { "Unterminated array" }
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return JsonVal.Arr(list) }
                    else -> error("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // opening '"'
            val sb = StringBuilder()
            while (!eof()) {
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(!eof()) { "Unterminated escape" }
                        when (val esc = s[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                require(pos + 4 <= s.length) { "Truncated unicode escape" }
                                val code = s.substring(pos, pos + 4).toInt(16)
                                pos += 4
                                sb.append(code.toChar())
                            }
                            else -> error("Invalid escape '\\$esc'")
                        }
                    }
                    else -> {
                        require(c.code >= 0x20) { "Unescaped control char" }
                        sb.append(c)
                    }
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): JsonVal.Num {
            val start = pos
            if (s[pos] == '-') pos++
            require(!eof()) { "Invalid number" }
            if (s[pos] == '0') {
                pos++
            } else {
                require(s[pos] in '1'..'9') { "Invalid number digit" }
                while (!eof() && s[pos] in '0'..'9') pos++
            }
            if (!eof() && s[pos] == '.') {
                pos++
                require(!eof() && s[pos] in '0'..'9') { "Invalid fraction" }
                while (!eof() && s[pos] in '0'..'9') pos++
            }
            if (!eof() && (s[pos] == 'e' || s[pos] == 'E')) {
                pos++
                if (!eof() && (s[pos] == '+' || s[pos] == '-')) pos++
                require(!eof() && s[pos] in '0'..'9') { "Invalid exponent" }
                while (!eof() && s[pos] in '0'..'9') pos++
            }
            return JsonVal.Num(s.substring(start, pos))
        }

        private fun consumeLiteral(lit: String) {
            require(s.startsWith(lit, pos)) { "Expected $lit at $pos" }
            pos += lit.length
        }
    }
}
