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

    private fun generateJcaEd25519Pair(): Pair<ByteArray, java.security.PrivateKey> {
        val kpg = KeyPairGenerator.getInstance("Ed25519")
        val kp = kpg.generateKeyPair()
        val x509 = kp.public.encoded
        // SubjectPublicKeyInfo for Ed25519 ends with the exact 32-byte raw public key
        val rawPub = x509.copyOfRange(x509.size - 32, x509.size)
        return rawPub to kp.private
    }

    private fun signEnvelope(
        manifestJson: String,
        privateKey: java.security.PrivateKey,
        keyId: String = "haoke-updates-testkey"
    ): String {
        val parsed = SimpleJsonParser.parse(manifestJson)
        val canonical = JcsCanonicalizer.canonicalize(parsed).toByteArray(Charsets.UTF_8)
        val sigEngine = Signature.getInstance("Ed25519")
        sigEngine.initSign(privateKey)
        sigEngine.update(canonical)
        val sigB64 = Base64.getEncoder().encodeToString(sigEngine.sign())
        return """{"schemaVersion":1,"keyId":"$keyId","signature":"$sigB64","manifest":$manifestJson}"""
    }

    private val testCertSha = HaokeUpdateTrustConfig.STABLE_CERTIFICATE_SHA256
    private val testClient = HaokeClientIdentity(
        applicationId = "org.nsh07.pomodoro",
        channel = "stable",
        currentVersionCode = 43,
        currentVersionName = "2.0.1-haoke.3",
        installedCertificateSha256 = testCertSha
    )

    private fun buildManifest(
        status: String = "available",
        versionCode: Long = 44,
        versionName: String = "2.0.1-haoke.4",
        applicationId: String = "org.nsh07.pomodoro",
        softwareId: String = HaokeUpdateTrustConfig.DEFAULT_SOFTWARE_ID,
        signerSha256: String = testCertSha,
        actionUrl: String = "https://haoke.org/software/4acc0f0a8c5eb0d0",
        issuedAt: String = "2026-12-20T00:00:00Z",
        expiresAt: String = "2026-12-28T00:00:00Z"
    ): String {
        val releaseBlock = if (status == "available") {
            ""","latestRelease":{"versionCode":$versionCode,"versionName":"$versionName","title":"新版本","releaseNotes":"性能优化","actionUrl":"$actionUrl","signerSha256":"$signerSha256"}"""
        } else {
            ""
        }
        // Deliberately unsorted key order to verify RFC 8785 JCS canonicalization!
        return """{"status":"$status","channel":"stable","applicationId":"$applicationId","softwareId":"$softwareId","platform":"android","schemaVersion":1,"expiresAt":"$expiresAt","issuedAt":"$issuedAt"$releaseBlock}"""
    }

    @Test
    fun manifestVerificationEnforcesAllSecurityInvariants() {
        val (rawPub, priv) = generateJcaEd25519Pair()
        val trust = HaokeUpdateTrustConfig(
            trustedKeyId = "haoke-updates-testkey",
            trustedPublicKeyBase64 = Base64.getEncoder().encodeToString(rawPub)
        )
        val now = Instant.parse("2026-12-21T12:00:00Z")

        // 1. Valid update available
        val valid = HaokeUpdateManifestVerifier.verify(
            signEnvelope(buildManifest(), priv),
            testClient, trust, now
        )
        val available = assertIs<HaokeManifestVerificationResult.UpdateAvailable>(valid)
        assertEquals(44L, available.release.versionCode)
        assertEquals("2.0.1-haoke.4", available.release.versionName)

        // 2. Tampered manifest after signing -> rejected
        val tampered = signEnvelope(buildManifest(), priv).replace("性能优化", "恶意篡改")
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(tampered, testClient, trust, now)
        )

        // 3. Wrong keyId -> rejected
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signEnvelope(buildManifest(), priv, keyId = "unknown"), testClient, trust, now)
        )

        // 4. Wrong applicationId -> rejected
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(signEnvelope(buildManifest(applicationId = "com.other.app"), priv), testClient, trust, now)
        )

        // 5. Wrong signerSha256 -> rejected
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(
                signEnvelope(buildManifest(signerSha256 = "0".repeat(64)), priv),
                testClient, trust, now
            )
        )

        // 6. Expired manifest -> rejected
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(
                signEnvelope(buildManifest(expiresAt = "2026-12-21T11:59:59Z"), priv),
                testClient, trust, now
            )
        )

        // 7. Same or downgrade version -> UpToDate (no prompt)
        assertIs<HaokeManifestVerificationResult.UpToDate>(
            HaokeUpdateManifestVerifier.verify(
                signEnvelope(buildManifest(versionCode = 43), priv),
                testClient, trust, now
            )
        )

        // 8. Non-haoke.org actionUrl -> rejected
        assertIs<HaokeManifestVerificationResult.Rejected>(
            HaokeUpdateManifestVerifier.verify(
                signEnvelope(buildManifest(actionUrl = "https://evil.example.com/apk"), priv),
                testClient, trust, now
            )
        )

        // 9. Withdrawn / none status -> UpToDate (no prompt)
        assertIs<HaokeManifestVerificationResult.UpToDate>(
            HaokeUpdateManifestVerifier.verify(
                signEnvelope(buildManifest(status = "withdrawn"), priv),
                testClient, trust, now
            )
        )
        assertIs<HaokeManifestVerificationResult.UpToDate>(
            HaokeUpdateManifestVerifier.verify(
                signEnvelope(buildManifest(status = "none"), priv),
                testClient, trust, now
            )
        )
    }

    @Test
    fun controllerHandlesLaterIgnoreManualBypassAndRollback() = runBlocking {
        val (rawPub, priv) = generateJcaEd25519Pair()
        val trust = HaokeUpdateTrustConfig(
            trustedKeyId = "haoke-updates-testkey",
            trustedPublicKeyBase64 = Base64.getEncoder().encodeToString(rawPub)
        )
        val env = signEnvelope(buildManifest(versionCode = 44), priv)
        val store = object : HaokeUpdateStore {
            private var ignored = -1L
            override fun getIgnoredVersionCode(): Long = ignored
            override fun setIgnoredVersionCode(versionCode: Long) { ignored = versionCode }
        }
        val controller = HaokeUpdateCoreController(
            clientIdentity = testClient,
            fetcher = object : HaokeManifestFetcher {
                override suspend fun fetchRawManifest(endpointUrl: String): Result<String> = Result.success(env)
            },
            store = store,
            trustConfig = trust,
            nowInstant = { Instant.parse("2026-12-21T12:00:00Z") },
            retryDelaysMs = emptyList()
        )

        // Auto check prompts
        controller.runCheck(manual = false)
        assertEquals(44L, controller.uiState.value.pendingPrompt?.versionCode)

        // Presentation rollback clears prompt without suppressing next auto check
        controller.onPresentationRollback()
        assertNull(controller.uiState.value.pendingPrompt)
        controller.runCheck(manual = false)
        assertEquals(44L, controller.uiState.value.pendingPrompt?.versionCode)

        // Later suppresses auto check for current session
        controller.onLater()
        assertNull(controller.uiState.value.pendingPrompt)
        controller.runCheck(manual = false)
        assertNull(controller.uiState.value.pendingPrompt)

        // Manual check bypasses Later/Ignore
        controller.runCheck(manual = true)
        assertEquals(44L, controller.uiState.value.pendingPrompt?.versionCode)

        // Ignore persists version code and suppresses future auto check
        controller.onIgnoreVersion()
        assertEquals(44L, store.getIgnoredVersionCode())
        controller.runCheck(manual = false)
        assertNull(controller.uiState.value.pendingPrompt)

        // Manual check still displays ignored version when user explicitly clicks Check for Updates
        controller.runCheck(manual = true)
        assertEquals(44L, controller.uiState.value.pendingPrompt?.versionCode)
    }
}
