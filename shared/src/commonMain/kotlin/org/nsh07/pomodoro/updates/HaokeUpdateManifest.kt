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

import java.math.BigDecimal
import java.net.URI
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
    val installedCertificateSha256: String?
)

data class HaokeReleaseInfo(
    val versionName: String,
    val versionCode: Long,
    val title: String,
    val releaseNotes: String,
    val actionUrl: String,
    val publishedAt: String?,
    val signerSha256: String?
)

sealed interface HaokeManifestVerificationResult {
    data class UpdateAvailable(val release: HaokeReleaseInfo) : HaokeManifestVerificationResult
    data class UpToDate(val reason: String) : HaokeManifestVerificationResult
    data class Rejected(val reason: String) : HaokeManifestVerificationResult
}

/**
 * Verifies Haoke Android v1 Ed25519-signed client update manifests using RFC 8785 JCS
 * canonicalization and strict fail-closed validation.
 */
object HaokeUpdateManifestVerifier {
    private val ALLOWED_HOSTS = setOf("haoke.org", "www.haoke.org")
    private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")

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
        now: Instant = Instant.now()
    ): HaokeManifestVerificationResult {
        val root = runCatching { SimpleJsonParser.parse(rawJson) }.getOrNull() as? JsonVal.Obj
            ?: return HaokeManifestVerificationResult.Rejected("invalid_json")

        val envelopeVersion = root.intField("schemaVersion")
        if (envelopeVersion != 1) {
            return HaokeManifestVerificationResult.Rejected("unsupported_envelope_schema")
        }

        val keyId = root.stringField("keyId")
            ?: return HaokeManifestVerificationResult.Rejected("missing_key_id")
        if (keyId != trust.trustedKeyId) {
            return HaokeManifestVerificationResult.Rejected("untrusted_key_id")
        }

        val signatureB64 = root.stringField("signature")
            ?: return HaokeManifestVerificationResult.Rejected("missing_signature")
        val signatureBytes = decodeBase64Flexible(signatureB64)
            ?: return HaokeManifestVerificationResult.Rejected("invalid_signature_base64")
        val publicKeyBytes = decodeBase64Flexible(trust.trustedPublicKeyBase64)
            ?: return HaokeManifestVerificationResult.Rejected("invalid_pinned_public_key")

        val manifestObj = root.fields["manifest"] as? JsonVal.Obj
            ?: return HaokeManifestVerificationResult.Rejected("missing_manifest")

        // Canonicalize manifest via RFC 8785 JCS and verify Ed25519 signature before trusting any field.
        val canonicalBytes = JcsCanonicalizer.canonicalize(manifestObj).toByteArray(Charsets.UTF_8)
        if (!Ed25519Verifier.verify(canonicalBytes, signatureBytes, publicKeyBytes)) {
            return HaokeManifestVerificationResult.Rejected("invalid_ed25519_signature")
        }

        // Validate manifest schema & identity bindings.
        if (manifestObj.intField("schemaVersion") != 1) {
            return HaokeManifestVerificationResult.Rejected("unsupported_manifest_schema")
        }
        val platform = manifestObj.stringField("platform")?.lowercase()
        if (platform != "android") {
            return HaokeManifestVerificationResult.Rejected("platform_mismatch")
        }
        val softwareId = manifestObj.stringField("softwareId")
        if (softwareId != trust.softwareId) {
            return HaokeManifestVerificationResult.Rejected("software_id_mismatch")
        }
        val manifestAppId = manifestObj.stringField("applicationId")
        if (manifestAppId != client.applicationId) {
            return HaokeManifestVerificationResult.Rejected("application_id_mismatch")
        }
        val manifestChannel = manifestObj.stringField("channel")?.lowercase()
        if (manifestChannel != client.channel.lowercase()) {
            return HaokeManifestVerificationResult.Rejected("channel_mismatch")
        }

        // Validate temporal window (issuedAt / expiresAt).
        val issuedAtStr = manifestObj.stringField("issuedAt")
            ?: return HaokeManifestVerificationResult.Rejected("missing_issued_at")
        val expiresAtStr = manifestObj.stringField("expiresAt")
            ?: return HaokeManifestVerificationResult.Rejected("missing_expires_at")
        val issuedAt = runCatching { Instant.parse(issuedAtStr) }.getOrNull()
            ?: return HaokeManifestVerificationResult.Rejected("invalid_issued_at")
        val expiresAt = runCatching { Instant.parse(expiresAtStr) }.getOrNull()
            ?: return HaokeManifestVerificationResult.Rejected("invalid_expires_at")
        if (!expiresAt.isAfter(issuedAt)) {
            return HaokeManifestVerificationResult.Rejected("invalid_time_window")
        }
        if (now.isAfter(expiresAt)) {
            return HaokeManifestVerificationResult.Rejected("manifest_expired")
        }

        val status = manifestObj.stringField("status")?.lowercase()
            ?: return HaokeManifestVerificationResult.Rejected("missing_status")
        if (status == "none" || status == "withdrawn") {
            return HaokeManifestVerificationResult.UpToDate("status_$status")
        }
        if (status != "available") {
            return HaokeManifestVerificationResult.Rejected("unknown_status")
        }

        val latest = manifestObj.fields["latestRelease"] as? JsonVal.Obj
            ?: return HaokeManifestVerificationResult.Rejected("missing_latest_release")

        val releaseVersionCode = latest.longField("versionCode")
            ?: return HaokeManifestVerificationResult.Rejected("missing_version_code")
        val releaseVersionName = latest.stringField("versionName")?.trim()?.takeIf { it.isNotEmpty() }
            ?: return HaokeManifestVerificationResult.Rejected("missing_version_name")

        // Verify APK signing certificate continuity (fail closed on stable release channel).
        val expectedCert = when {
            client.channel.equals("stable", ignoreCase = true) -> trust.stableCertificateSha256.lowercase()
            else -> client.installedCertificateSha256?.lowercase()
        }
        val manifestSigner = latest.stringField("signerSha256")
            ?.replace(":", "")
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }

        if (expectedCert != null) {
            if (manifestSigner == null || !SHA256_REGEX.matches(manifestSigner)) {
                return HaokeManifestVerificationResult.Rejected("missing_or_invalid_signer_sha256")
            }
            if (manifestSigner != expectedCert) {
                return HaokeManifestVerificationResult.Rejected("signer_sha256_mismatch")
            }
            val installedCert = client.installedCertificateSha256?.replace(":", "")?.trim()?.lowercase()
            if (installedCert != null && client.channel.equals("stable", ignoreCase = true) && installedCert != expectedCert) {
                return HaokeManifestVerificationResult.Rejected("installed_cert_mismatch")
            }
        }

        // Prevent downgrade or same-version prompting.
        if (releaseVersionCode <= client.currentVersionCode) {
            return HaokeManifestVerificationResult.UpToDate("already_latest")
        }

        val actionUrl = (latest.stringField("actionUrl")
            ?: latest.stringField("pageUrl")
            ?: latest.stringField("downloadPageUrl"))
            ?.trim()
            ?: return HaokeManifestVerificationResult.Rejected("missing_action_url")

        if (!isSafeOfficialActionUrl(actionUrl)) {
            return HaokeManifestVerificationResult.Rejected("unsafe_action_url")
        }

        val title = latest.stringField("title")?.trim().orEmpty()
        val releaseNotes = (latest.stringField("releaseNotes")
            ?: latest.stringField("notes")
            ?: latest.stringField("changelog"))
            ?.trim()
            .orEmpty()
        val publishedAt = latest.stringField("publishedAt")?.trim()

        return HaokeManifestVerificationResult.UpdateAvailable(
            HaokeReleaseInfo(
                versionName = releaseVersionName,
                versionCode = releaseVersionCode,
                title = title,
                releaseNotes = releaseNotes,
                actionUrl = actionUrl,
                publishedAt = publishedAt,
                signerSha256 = manifestSigner
            )
        )
    }

    private fun decodeBase64Flexible(raw: String): ByteArray? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        return runCatching { Base64.getDecoder().decode(cleaned) }.getOrNull()
            ?: runCatching { Base64.getUrlDecoder().decode(cleaned) }.getOrNull()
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
            pos++ // '"'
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
                            else -> error("Invalid escape \\$esc")
                        }
                    }
                    else -> {
                        require(c.code >= 0x20) { "Unescaped control char in string" }
                        sb.append(c)
                    }
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): JsonVal.Num {
            val start = pos
            if (s[pos] == '-') pos++
            require(!eof() && s[pos] in '0'..'9') { "Invalid number at $pos" }
            if (s[pos] == '0') {
                pos++
            } else {
                while (!eof() && s[pos] in '0'..'9') pos++
            }
            if (!eof() && s[pos] == '.') {
                pos++
                require(!eof() && s[pos] in '0'..'9') { "Invalid fraction at $pos" }
                while (!eof() && s[pos] in '0'..'9') pos++
            }
            if (!eof() && (s[pos] == 'e' || s[pos] == 'E')) {
                pos++
                if (!eof() && (s[pos] == '+' || s[pos] == '-')) pos++
                require(!eof() && s[pos] in '0'..'9') { "Invalid exponent at $pos" }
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

/**
 * RFC 8785 JSON Canonicalization Scheme (JCS).
 */
internal object JcsCanonicalizer {
    fun canonicalize(value: JsonVal): String {
        val sb = StringBuilder()
        write(value, sb)
        return sb.toString()
    }

    private fun write(v: JsonVal, sb: StringBuilder) {
        when (v) {
            is JsonVal.Null -> sb.append("null")
            is JsonVal.Bool -> sb.append(if (v.value) "true" else "false")
            is JsonVal.Str -> writeString(v.value, sb)
            is JsonVal.Num -> writeNumber(v.raw, sb)
            is JsonVal.Arr -> {
                sb.append('[')
                v.items.forEachIndexed { idx, item ->
                    if (idx > 0) sb.append(',')
                    write(item, sb)
                }
                sb.append(']')
            }
            is JsonVal.Obj -> {
                sb.append('{')
                val sortedKeys = v.fields.keys.sortedWith(UTF16_COMPARATOR)
                sortedKeys.forEachIndexed { idx, key ->
                    if (idx > 0) sb.append(',')
                    writeString(key, sb)
                    sb.append(':')
                    write(v.fields.getValue(key), sb)
                }
                sb.append('}')
            }
        }
    }

    private fun writeString(str: String, sb: StringBuilder) {
        sb.append('"')
        for (c in str) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (c.code < 0x20) {
                        sb.append(String.format("\\u%04x", c.code))
                    } else {
                        sb.append(c)
                    }
                }
            }
        }
        sb.append('"')
    }

    private fun writeNumber(raw: String, sb: StringBuilder) {
        val d = raw.toDouble()
        if (d == 0.0) {
            sb.append('0')
            return
        }
        val bd = BigDecimal(raw).stripTrailingZeros()
        if (bd.scale() <= 0 && bd.abs() < BigDecimal("1e21")) {
            sb.append(bd.toPlainString())
        } else {
            sb.append(d.toString().lowercase())
        }
    }

    private val UTF16_COMPARATOR = Comparator<String> { a, b ->
        val minLen = minOf(a.length, b.length)
        for (i in 0 until minLen) {
            val diff = a[i].code - b[i].code
            if (diff != 0) return@Comparator diff
        }
        a.length - b.length
    }
}
