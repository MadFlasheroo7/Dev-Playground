package pro.jayeshseth.dynamic.security

import pro.jayeshseth.dynamic.api.FeatureManifest
import pro.jayeshseth.dynamic.api.SignedReleaseEnvelope
import kotlin.test.*

/**
 * ================================================================================================
 * BundleVerifierTest: Unit Tests for Cryptographic Integrity & Anti-Rollback Protections.
 * ================================================================================================
 */
class BundleVerifierTest {

    private val sampleData = "SAMPLE_FEATURE_BYTECODE".encodeToByteArray()
    private val expectedSha256 = CryptoBridge.sha256Hex(sampleData)

    @Test
    fun testValidBundle_passesVerification() {
        val manifest = FeatureManifest(
            featureId = "test_feature",
            displayName = "Test Feature",
            version = 100,
            entryClass = "com.test.Plugin",
            artifactSha256 = expectedSha256
        )

        val envelope = SignedReleaseEnvelope(
            metadata = manifest,
            signatureBase64 = "valid_sig"
        )

        val verifier = BundleVerifier(
            trustedPublicKeyBase64 = "valid_pubkey",
            signatureVerifier = { _, _, _ -> true }
        )

        val result = verifier.verifyBundle(envelope, sampleData)
        assertEquals("test_feature", result.featureId)
        assertEquals(100, result.version)
    }

    @Test
    fun testSignatureFailure_throwsSecurityException() {
        val manifest = FeatureManifest(
            featureId = "test_feature",
            displayName = "Test Feature",
            version = 100,
            entryClass = "com.test.Plugin",
            artifactSha256 = expectedSha256
        )

        val envelope = SignedReleaseEnvelope(
            metadata = manifest,
            signatureBase64 = "invalid_sig"
        )

        val verifier = BundleVerifier(
            trustedPublicKeyBase64 = "valid_pubkey",
            signatureVerifier = { _, _, _ -> false } // Simulate invalid signature
        )

        val exception = assertFailsWith<DynamicSecurityException> {
            verifier.verifyBundle(envelope, sampleData)
        }
        assertTrue(exception.message?.contains("signature verification failed") == true)
    }

    @Test
    fun testSha256Mismatch_throwsSecurityException() {
        val manifest = FeatureManifest(
            featureId = "test_feature",
            displayName = "Test Feature",
            version = 100,
            entryClass = "com.test.Plugin",
            artifactSha256 = expectedSha256
        )

        val envelope = SignedReleaseEnvelope(
            metadata = manifest,
            signatureBase64 = "valid_sig"
        )

        val verifier = BundleVerifier(
            trustedPublicKeyBase64 = "valid_pubkey",
            signatureVerifier = { _, _, _ -> true }
        )

        val tamperedBytes = "TAMPERED_BYTECODE".encodeToByteArray()

        val exception = assertFailsWith<DynamicSecurityException> {
            verifier.verifyBundle(envelope, tamperedBytes)
        }
        assertTrue(exception.message?.contains("Artifact SHA-256 mismatch") == true)
    }

    @Test
    fun testRollbackAttack_throwsSecurityException() {
        val manifest = FeatureManifest(
            featureId = "test_feature",
            displayName = "Test Feature",
            version = 90, // Version 90 is older than minimum allowed 100
            entryClass = "com.test.Plugin",
            artifactSha256 = expectedSha256
        )

        val envelope = SignedReleaseEnvelope(
            metadata = manifest,
            signatureBase64 = "valid_sig"
        )

        val verifier = BundleVerifier(
            trustedPublicKeyBase64 = "valid_pubkey",
            minAllowedVersionProvider = { 100 },
            signatureVerifier = { _, _, _ -> true }
        )

        val exception = assertFailsWith<DynamicSecurityException> {
            verifier.verifyBundle(envelope, sampleData)
        }
        assertTrue(exception.message?.contains("Rollback attack detected") == true)
    }

    @Test
    fun testAbiMismatch_throwsSecurityException() {
        val manifest = FeatureManifest(
            featureId = "test_feature",
            displayName = "Test Feature",
            version = 100,
            requiredContractVersion = FeatureManifest.CONTRACT_ABI_VERSION + 99, // Mismatched ABI
            entryClass = "com.test.Plugin",
            artifactSha256 = expectedSha256
        )

        val envelope = SignedReleaseEnvelope(
            metadata = manifest,
            signatureBase64 = "valid_sig"
        )

        val verifier = BundleVerifier(
            trustedPublicKeyBase64 = "valid_pubkey",
            signatureVerifier = { _, _, _ -> true }
        )

        val exception = assertFailsWith<DynamicSecurityException> {
            verifier.verifyBundle(envelope, sampleData)
        }
        assertTrue(exception.message?.contains("ABI mismatch") == true)
    }
}
