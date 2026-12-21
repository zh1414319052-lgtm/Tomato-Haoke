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

import kotlinx.coroutines.runBlocking
import java.security.KeyPairGenerator
import java.security.Signature
import java.time.Instant
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HaokeUpdateVerifierTest {

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.replace(" ", "").replace("\n", "")
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    @Test
    fun rfc8032TestVectors1And2VerifyAndTamperFails() {
        // RFC 8032 Section 7.1 TEST 1 (empty message)
        val pk1 = hexToBytes("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a")
        val sig1 = hexToBytes(
            "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e06522490155" +
                "5fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b"
        )
        assertTrue(Ed25519Verifier.verify(ByteArray(0), sig1, pk1))

        val tamperedSig = sig1.copyOf()
        tamperedSig[0] = (tamperedSig[0].toInt() xor 0x01).toByte()
        assertFalse(Ed25519Verifier.verify(ByteArray(0), tamperedSig, pk1))
        assertFalse(Ed25519Verifier.verify(byteArrayOf(0x01), sig1, pk1))

        // RFC 8032 Section 7.1 TEST 2 (1-byte message 0x72)
        val pk2 = hexToBytes("3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c")
        val sig2 = hexToBytes(
            "92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da" +
                "085ac1e43e15996e458f3613d0f11d8c387b2eaeb4302aeeb00d291612bb0c00"
        )
        assertTrue(Ed25519Verifier.verify(byteArrayOf(0x72), sig2, pk2))
        assertFalse(Ed25519Verifier.verify(byteArrayOf(0x73), sig2, pk2))
    }

    @Test
    fun pinnedKeyFormatIsValid32ByteEd25519Key() {
        val raw = Base64.getDecoder().decode(HaokeUpdateTrustConfig.DEFAULT_TRUSTED_PUBLIC_KEY_BASE64)
        assertEquals(32, raw.size)
        assertEquals(
            "https://haoke.org/api/client-updates/v1/org.nsh07.pomodoro/stable",
            HaokeUpdateManifestVerifier.buildEndpointUrl("org.nsh07.pomodoro", "stable")
        )
    }

    @Test
    fun realHaokeServerNoneEnvelopeInteroperatesWithPinnedProductionKey() {
        // Exact live Ed25519-signed envelope returned by https://haoke.org/api/client-updates/v1/org.nsh07.pomodoro/stable
        val liveNoneEnvelope = """{"algorithm":"Ed25519","keyId":"haoke-updates-000ef7a45a5a58d5","payload":"eyJzY2hlbWFWZXJzaW9uIjoxLCJhcHBsaWNhdGlvbklkIjoib3JnLm5zaDA3LnBvbW9kb3JvIiwiY2hhbm5lbCI6InN0YWJsZSIsInJldmlzaW9uIjowLCJpc3N1ZWRBdCI6IjIwMjYtMTItMjFUMDc6MDA6MDAuMDAwWiIsImV4cGlyZXNBdCI6IjIwMjYtMTItMjJUMDc6MDA6MDAuMDAwWiIsInN0YXR1cyI6Im5vbmUiLCJyZWxlYXNlIjpudWxsfQ==","signature":"axhjl+XJHkE7vaOJyjAiqxKwi2s+tsDfH4wCZpymGT0v+XhyXhIDyJ96dXRBNEbtwkUIvAVHybslL4DbDnuiAA=="}"""
        val res = HaokeUpdateManifestVerifier.verify(
            rawJson = liveNoneEnvelope,
            client = testClient,
            trust = HaokeUpdateTrustConfig(),
            now = Instant.parse("2026-12-21T08:00:00Z")
        )
        val upToDate = assertIs<HaokeManifestVerificationResult.UpToDate>(res)
        assertEquals("status_none", upToDate.reason)
        assertEquals(0L, upToDate.feedRevision)
    }

    @Test
    fun realHaokeServerPublishedEnvelopeInteroperatesWithPinnedProductionKey() {
        // Exact live Ed25519-signed published v1 envelope from haoke.org (cross-app isolation & wire-format interop check)
        val livePublishedEnvelope = """{"algorithm":"Ed25519","keyId":"haoke-updates-000ef7a45a5a58d5","payload":"eyJzY2hlbWFWZXJzaW9uIjoxLCJhcHBsaWNhdGlvbklkIjoiY29tLmp1bmtmb29kLnNlYWwuaGFva2UiLCJjaGFubmVsIjoic3RhYmxlIiwicmV2aXNpb24iOjIsImlzc3VlZEF0IjoiMjAyNi0xMi0yMVQwNzowMDowMC4wMDBaIiwiZXhwaXJlc0F0IjoiMjAyNi0xMi0yMlQwNzowMDowMC4wMDBaIiwic3RhdHVzIjoicHVibGlzaGVkIiwicmVsZWFzZSI6eyJyZWxlYXNlSWQiOiJzZWFsLTItMC0wLWFscGhhLTUtaGFva2UtOCIsInNvZnR3YXJlSWQiOiIxN2IxMWIxYTJlZGY2MzViIiwidmVyc2lvbkNvZGUiOjIwMDAwMDIyMiwidmVyc2lvbk5hbWUiOiIyLjAuMC1hbHBoYS41LWhhb2tlLjgiLCJwdWJsaXNoZWRBdCI6IjIwMjYtMTItMTlUMDU6MzQ6NTcuNjk3WiIsIm5vdGVzIjp7InpoIjoi5rW36LG56KeG6aKR5LiL6L29IDIuMC4wLWFscGhhLjUtaGFva2UuOFxuMS4g6L+b5YWl5LiL6L296Zif5YiX6aaW6aG15pe277yM5rW36LG55Lya6Ieq5Yqo5qOA5p+l5rWp56eR54mI5pu05paw44CC5Y+R546w5YW85a6555qE5paw54mI5pys5ZCO5Lya5o+Q6YaS5L2g77yM5Y+v6YCJ5oup5p+l55yL44CB56iN5ZCO5o+Q6YaS5oiW5b+955Wl6K+l54mI5pys44CCXG4yLiDlnKjjgIzorr7nva4g4oaSIOWFs+S6jiDihpIg6Ieq5Yqo5pu05paw44CN5Lit5Y+v5p+l55yL5pyA6L+R5LiA5qyh5qOA5p+l55qE5pe26Ze044CB5pa55byP5ZKM57uT5p6c77yM5Lmf6IO95omL5Yqo5qOA5p+l44CC5L+u5aSN5LqG5rex6Imy5qih5byP5LiL5pu05paw6K+05piO55yL5LiN5riF55qE6Zeu6aKY44CCXG4zLiDku44gaGFva2UuNyDljYfnuqfvvIzor7flhYjkuIvovb3mnKzniYggQVBLIOW5tuaJi+WKqOimhuebluWuieijhe+8jOaXoOmcgOWNuOi9veaXp+eJiOOAguatpOWQjuacieaWsOeJiOaXtuWGjeaMieaPkOekuuS4i+i9veWuieijheOAgiIsImVuIjoiU2VhbCAyLjAuMC1hbHBoYS41LWhhb2tlLjhcbjEuIFNlYWwgY2hlY2tzIGZvciBzaWduZWQgSGFva2UgdXBkYXRlcyB3aGVuIHlvdSBvcGVuIHRoZSBkb3dubG9hZCBxdWV1ZS4gRm9yIGNvbXBhdGlibGUgdXBkYXRlcywgeW91IGNhbiB2aWV3IHRoZSByZWxlYXNlLCBhc2sgZm9yIGEgcmVtaW5kZXIgbGF0ZXIsIG9yIHNraXAgdGhhdCB2ZXJzaW9uLlxuMi4gU2V0dGluZ3Mg4oaSIEFib3V0IOKGkiBBdXRvIHVwZGF0ZSBzaG93cyB3aGVuIGFuZCBob3cgdGhlIGxhc3QgY2hlY2sgcmFuIGFuZCBpdHMgcmVzdWx0LiBZb3UgY2FuIGFsc28gY2hlY2sgbWFudWFsbHkuIFVwZGF0ZSBpbnN0cnVjdGlvbnMgYXJlIG5vdyBlYXNpZXIgdG8gcmVhZCBpbiBkYXJrIG1vZGUuXG4zLiBVcGdyYWRpbmcgZnJvbSBoYW9rZS43PyBEb3dubG9hZCB0aGlzIEFQSyBhbmQgaW5zdGFsbCBpdCBvdmVyIHlvdXIgZXhpc3RpbmcgY29weSBvbmNlLiBLZWVwIHRoZSBvbGQgYXBwIGluc3RhbGxlZCB0byByZXRhaW4geW91ciBkYXRhLiBGdXR1cmUgdXBkYXRlcyB3aWxsIHByb21wdCB5b3UgYmVmb3JlIGluc3RhbGxhdGlvbi4ifSwicGFnZVVybCI6Imh0dHBzOi8vaGFva2Uub3JnL3NvZnR3YXJlLzE3YjExYjFhMmVkZjYzNWIvcmVsZWFzZXMvc2VhbC0yLTAtMC1hbHBoYS01LWhhb2tlLTgiLCJhcGtTaGEyNTYiOiJjNjRhN2JmMWFjN2YyNDJlMGRjZjM4MDRiZDI1NjI0ODAyYTBhMzZkNzNmMDE2Nzc2NTM1YmZlMmU4NTcxM2ZmIiwiY2VydGlmaWNhdGVTaGEyNTYiOiIxOWI3Yjc3OTJlN2NkZWFjZjczOGQwMjI5OWE3ZmUzMTc0YTdhODBmMThhZTY2YzRmNmQ3NzU0OWZlNWE5M2UwIiwic2l6ZUJ5dGVzIjo2NjUwNjQ5NSwibWluU2RrIjoyNCwiYWJpcyI6WyJhcm02NC12OGEiXX19","signature":"+DzGVP7dXjqHH9e528YmNYmwk2Y0ZouhK0LjBD6ZYbtHTy5Mf2WNdj6yVc2x8rMIkaD20oJayRaDGzFyKJ4PAA=="}"""

        // Tomato MUST reject another product's genuinely signed feed!
        val crossProduct = HaokeUpdateManifestVerifier.verify(
            rawJson = livePublishedEnvelope,
            client = testClient,
            trust = HaokeUpdateTrustConfig(),
            now = Instant.parse("2026-12-21T08:00:00Z")
        )
        assertEquals("application_id_mismatch", assertIs<HaokeManifestVerificationResult.Rejected>(crossProduct).reason)

        // With matching product identity, real Ed25519 signature + published payload verifies cleanly in ZH & EN!
        val sealTrust = HaokeUpdateTrustConfig(
            softwareId = "17b11b1a2edf635b",
            stableApplicationId = "com.junkfood.seal.haoke",
            stableCertificateSha256 = "19b7b7792e7cdeacf738d02299a7fe3174a7a80f18ae66c4f6d77549fe5a93e0"
        )
        val sealClientZh = HaokeClientIdentity(
            applicationId = "com.junkfood.seal.haoke",
            channel = "stable",
            currentVersionCode = 200000220L,
            currentVersionName = "2.0.0-alpha.5-haoke.7",
            installedCertificateSha256 = sealTrust.stableCertificateSha256,
            deviceSdkInt = 31,
            deviceSupportedAbis = listOf("arm64-v8a"),
            preferChinese = true
        )
        val okZh = assertIs<HaokeManifestVerificationResult.UpdateAvailable>(
            HaokeUpdateManifestVerifier.verify(livePublishedEnvelope, sealClientZh, sealTrust, Instant.parse("2026-12-21T08:00:00Z"))
        )
        assertEquals("2.0.0-alpha.5-haoke.8", okZh.release.versionName)
        assertEquals(2L, okZh.feedRevision)
        assertTrue(okZh.release.releaseNotes.contains("海豹视频下载"))
        assertEquals("https://haoke.org/software/17b11b1a2edf635b/releases/seal-2-0-0-alpha-5-haoke-8", okZh.release.actionUrl)

        val okEn = assertIs<HaokeManifestVerificationResult.UpdateAvailable>(
            HaokeUpdateManifestVerifier.verify(livePublishedEnvelope, sealClientZh.copy(preferChinese = false), sealTrust, Instant.parse("2026-12-21T08:00:00Z"))
        )
        assertTrue(okEn.release.releaseNotes.contains("Seal 2.0.0-alpha.5-haoke.8"))
    }

    private fun generateJcaEd25519Pair(): Pair<ByteArray, java.security.PrivateKey> {
        val kpg = KeyPairGenerator.getInstance("Ed25519")
        val kp = kpg.generateKeyPair()
        val x509 = kp.public.encoded
        val rawPub = x509.copyOfRange(x509.size - 32, x509.size)
        return rawPub to kp.private
    }

    private fun signV1Envelope(
        payloadJson: String,
        privateKey: java.security.PrivateKey,
        keyId: String = "haoke-updates-testkey",
        algorithm: String = "Ed25519"
    ): String {
        val payloadBytes = payloadJson.toByteArray(Charsets.UTF_8)
        val sigEngine = Signature.getInstance("Ed25519")
        sigEngine.initSign(privateKey)
        sigEngine.update(payloadBytes)
        val payloadB64 = Base64.getEncoder().encodeToString(payloadBytes)
        val sigB64 = Base64.getEncoder().encodeToString(sigEngine.sign())
        return """{"algorithm":"$algorithm","keyId":"$keyId","payload":"$payloadB64","signature":"$sigB64"}"""
    }

    private val testCertSha = HaokeUpdateTrustConfig.STABLE_CERTIFICATE_SHA256
    private val testApkSha = "f15e86d60c7b7c18836e5b3996c144bec9d974495cb920ea52639717800ce689"
    private val testClient = HaokeClientIdentity(
        applicationId = "org.nsh07.pomodoro",
        channel = "stable",
        currentVersionCode = 44L,
        currentVersionName = "2.0.1-haoke.4",
        installedCertificateSha256 = testCertSha,
        deviceSdkInt = 31,
        deviceSupportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
        preferChinese = true
    )

    private fun buildPayload(
        status: String = "published",
        revision: Long = 1L,
        versionCode: Long = 45L,
        versionName: String = "2.0.1-haoke.5",
        applicationId: String = "org.nsh07.pomodoro",
        channel: String = "stable",
        softwareId: String = HaokeUpdateTrustConfig.DEFAULT_SOFTWARE_ID,
        certificateSha256: String = testCertSha,
        pageUrl: String = "https://haoke.org/software/4acc0f0a8c5eb0d0/releases/tomato-2-0-1-haoke-5",
        issuedAt: String = "2026-12-21T07:00:00.000Z",
        expiresAt: String = "2026-12-22T07:00:00.000Z",
        minSdk: Int = 26,
        abisJson: String = """["arm64-v8a","armeabi-v7a","x86","x86_64"]""",
        zhNotes: String = "性能优化与问题修复",
        enNotes: String = "Performance improvements and fixes",
        forceReleaseObject: Boolean = false
    ): String {
        val releaseJson = if (status == "published" || forceReleaseObject) {
            """{"releaseId":"tomato-2-0-1-haoke-5","softwareId":"$softwareId","versionCode":$versionCode,"versionName":"$versionName","publishedAt":"2026-12-21T07:05:00.000Z","notes":{"zh":"$zhNotes","en":"$enNotes"},"pageUrl":"$pageUrl","apkSha256":"$testApkSha","certificateSha256":"$certificateSha256","sizeBytes":6077581,"minSdk":$minSdk,"abis":$abisJson}"""
        } else {
            "null"
        }
        return """{"schemaVersion":1,"applicationId":"$applicationId","channel":"$channel","revision":$revision,"issuedAt":"$issuedAt","expiresAt":"$expiresAt","status":"$status","release":$releaseJson}"""
    }

    @Test
    fun manifestVerificationEnforcesAllV1SecurityInvariants() {
        val (rawPub, priv) = generateJcaEd25519Pair()
        val trust = HaokeUpdateTrustConfig(
            trustedKeyId = "haoke-updates-testkey",
            trustedPublicKeyBase64 = Base64.getEncoder().encodeToString(rawPub)
        )
        val now = Instant.parse("2026-12-21T12:00:00Z")

        // 1. Valid published update
        val validEnv = signV1Envelope(buildPayload(), priv)
        val available = assertIs<HaokeManifestVerificationResult.UpdateAvailable>(
            HaokeUpdateManifestVerifier.verify(validEnv, testClient, trust, now)
        )
        assertEquals(45L, available.release.versionCode)
        assertEquals("2.0.1-haoke.5", available.release.versionName)
        assertEquals("性能优化与问题修复", available.release.releaseNotes)
        assertEquals(1L, available.feedRevision)

        // 2. Tampered base64 payload after signing -> rejected
        val tamperedPayload = Base64.getEncoder().encodeToString(buildPayload(zhNotes = "恶意篡改").toByteArray())
        val originalPayload = Base64.getEncoder().encodeToString(buildPayload().toByteArray())
        val tamperedEnv = validEnv.replace(originalPayload, tamperedPayload)
        assertEquals(
            "invalid_ed25519_signature",
            assertIs<HaokeManifestVerificationResult.Rejected>(
                HaokeUpdateManifestVerifier.verify(tamperedEnv, testClient, trust, now)
            ).reason
        )

        // 3. Wrong algorithm & wrong keyId
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(), priv, algorithm = "RS256"), testClient, trust, now)
        )
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(), priv, keyId = "unknown"), testClient, trust, now)
        )

        // 4. Wrong appId, channel, softwareId, certificate
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(applicationId = "com.other.app"), priv), testClient, trust, now)
        )
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(channel = "qa"), priv), testClient, trust, now)
        )
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(softwareId = "otherid"), priv), testClient, trust, now)
        )
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(certificateSha256 = "0".repeat(64)), priv), testClient, trust, now)
        )

        // 5. Expired, >48h validity window, issuedAt >5min in future
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(expiresAt = "2026-12-21T11:59:59Z"), priv), testClient, trust, now)
        )
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(expiresAt = "2026-12-24T07:00:00Z"), priv), testClient, trust, now)
        )
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(issuedAt = "2026-12-21T12:06:00Z"), priv), testClient, trust, now)
        )

        // 6. Revision rollback & same-revision changed content
        assertEquals(
            "revision_rollback",
            assertIs<HaokeManifestVerificationResult.Rejected>(
                HaokeUpdateManifestVerifier.verify(validEnv, testClient, trust, now, lastSeenRevision = 2L, lastSeenPayloadSha256 = available.payloadSha256)
            ).reason
        )
        assertEquals(
            "same_revision_content_changed",
            assertIs<HaokeManifestVerificationResult.Rejected>(
                HaokeUpdateManifestVerifier.verify(validEnv, testClient, trust, now, lastSeenRevision = 1L, lastSeenPayloadSha256 = "0".repeat(64))
            ).reason
        )

        // 7. Unsafe pageUrl rejected
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(pageUrl = "https://evil.example.com/apk"), priv), testClient, trust, now)
        )

        // 8. Non-null release on none/withdrawn rejected; null release returns UpToDate
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(status = "none", forceReleaseObject = true), priv), testClient, trust, now)
        )
        assertEquals(
            "status_withdrawn",
            assertIs<HaokeManifestVerificationResult.UpToDate>(
                HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(status = "withdrawn"), priv), testClient, trust, now)
            ).reason
        )
        assertEquals(
            "status_none",
            assertIs<HaokeManifestVerificationResult.UpToDate>(
                HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(status = "none"), priv), testClient, trust, now)
            ).reason
        )

        // 9. Incompatible minSdk / ABI / downgrade versionCode -> UpToDate (no prompt)
        assertEquals(
            "incompatible_min_sdk",
            assertIs<HaokeManifestVerificationResult.UpToDate>(
                HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(minSdk = 35), priv), testClient, trust, now)
            ).reason
        )
        assertEquals(
            "incompatible_abi",
            assertIs<HaokeManifestVerificationResult.UpToDate>(
                HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(abisJson = """["x86_64"]"""), priv), testClient, trust, now)
            ).reason
        )
        assertEquals(
            "already_latest",
            assertIs<HaokeManifestVerificationResult.UpToDate>(
                HaokeUpdateManifestVerifier.verify(signV1Envelope(buildPayload(versionCode = 44L), priv), testClient, trust, now)
            ).reason
        )
    }

    @Test
    fun controllerHandlesSnooze24hIgnoreAckRollbackAndManualBypass() = runBlocking {
        val (rawPub, priv) = generateJcaEd25519Pair()
        val trust = HaokeUpdateTrustConfig(
            trustedKeyId = "haoke-updates-testkey",
            trustedPublicKeyBase64 = Base64.getEncoder().encodeToString(rawPub)
        )
        var currentEnv = signV1Envelope(buildPayload(revision = 1L, versionCode = 45L, versionName = "2.0.1-haoke.5"), priv)
        var fakeNowMs = 1_000_000L

        val store = object : HaokeUpdateStore {
            private var ignored = -1L
            private var snoozedCode = -1L
            private var snoozeUntil = 0L
            private var ackCode = -1L
            private var rev = -1L
            private var sha: String? = null
            override fun getIgnoredVersionCode(): Long = ignored
            override fun setIgnoredVersionCode(versionCode: Long) { ignored = versionCode }
            override fun getSnoozedVersionCode(): Long = snoozedCode
            override fun getSnoozeUntilEpochMs(): Long = snoozeUntil
            override fun setSnoozed(versionCode: Long, untilEpochMs: Long) { snoozedCode = versionCode; snoozeUntil = untilEpochMs }
            override fun getAcknowledgedVersionCode(): Long = ackCode
            override fun setAcknowledgedVersionCode(versionCode: Long) { ackCode = versionCode }
            override fun getLastSeenRevision(): Long = rev
            override fun getLastSeenPayloadSha256(): String? = sha
            override fun setLastSeenCheckpoint(revision: Long, payloadSha256: String) { rev = revision; sha = payloadSha256 }
        }

        val controller = HaokeUpdateCoreController(
            clientIdentity = testClient,
            fetcher = object : HaokeManifestFetcher {
                override suspend fun fetchRawManifest(endpointUrl: String): Result<String> = Result.success(currentEnv)
            },
            store = store,
            trustConfig = trust,
            clockMillis = { fakeNowMs },
            nowInstant = { Instant.parse("2026-12-21T12:00:00Z") },
            retryDelaysMs = emptyList()
        )

        // 1. Auto check prompts and persists revision checkpoint
        controller.runCheck(manual = false)
        assertEquals(45L, controller.uiState.value.pendingPrompt?.versionCode)
        assertEquals(1L, store.getLastSeenRevision())

        // 2. Presentation rollback clears prompt without suppressing next auto check
        controller.onPresentationRollback()
        assertNull(controller.uiState.value.pendingPrompt)
        controller.runCheck(manual = false)
        assertEquals(45L, controller.uiState.value.pendingPrompt?.versionCode)

        // 3. Later snoozes for 24h; after 24h elapses, auto check prompts again
        controller.onLater()
        assertNull(controller.uiState.value.pendingPrompt)
        controller.runCheck(manual = false)
        assertNull(controller.uiState.value.pendingPrompt)
        fakeNowMs += 24L * 3600L * 1000L + 1L
        controller.runCheck(manual = false)
        assertEquals(45L, controller.uiState.value.pendingPrompt?.versionCode)

        // 4. Ignore suppresses 45 forever on auto check, but manual bypasses and newer version 46 prompts automatically
        controller.onIgnoreVersion()
        assertEquals(45L, store.getIgnoredVersionCode())
        controller.runCheck(manual = false)
        assertNull(controller.uiState.value.pendingPrompt)
        controller.runCheck(manual = true)
        assertEquals(45L, controller.uiState.value.pendingPrompt?.versionCode)

        currentEnv = signV1Envelope(buildPayload(revision = 2L, versionCode = 46L, versionName = "2.0.1-haoke.6"), priv)
        controller.runCheck(manual = false)
        assertEquals(46L, controller.uiState.value.pendingPrompt?.versionCode)

        // 5. Rollback to revision 1 is rejected!
        currentEnv = signV1Envelope(buildPayload(revision = 1L, versionCode = 45L, versionName = "2.0.1-haoke.5"), priv)
        val rollback = controller.runCheck(manual = true)
        assertEquals("revision_rollback", assertIs<HaokeManifestVerificationResult.Rejected>(rollback).reason)
    }
}
