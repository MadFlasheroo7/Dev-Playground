package pro.jayeshseth.dynamic.security

import pro.jayeshseth.dynamic.api.FeatureManifest
import pro.jayeshseth.dynamic.api.SignedReleaseEnvelope

/**
 * Thrown when an authenticity, integrity, or anti-rollback security check fails.
 */
class DynamicSecurityException(message: String) : Exception(message)

/**
 * ================================================================================================
 * BundleVerifier: Cryptographic Pipeline & Anti-Rollback Defense Engine.
 * ================================================================================================
 *
 * THREAT MODEL & MITIGATIONS:
 *
 * 1. Man-in-the-Middle (MITM) & Compromised CDN:
 *    An attacker who intercepts traffic or gains write access to the CDN could upload altered `.dex`
 *    bytecode to steal user tokens or banking credentials.
 *    -> Defense: Asymmetric Ed25519 signature verified against a baked-in public key.
 *
 * 2. Version Downgrade / Rollback Attack:
 *    An attacker might replay a previously valid, signed bundle that contains a known vulnerability.
 *    -> Defense: Anti-Rollback check ensuring [FeatureManifest.version] is strictly greater than
 *       or equal to the minimum trusted version stored on the device.
 *
 * 3. Contract ABI Mismatch:
 *    A bundle built for an older host app could crash at runtime due to missing methods.
 *    -> Defense: [FeatureManifest.requiredContractVersion] must match [FeatureManifest.CONTRACT_ABI_VERSION].
 *
 * 4. File Corruption & Substitution:
 *    -> Defense: SHA-256 hash of the artifact on disk must match [FeatureManifest.artifactSha256] exactly.
 */
class BundleVerifier(
    private val trustedPublicKeyBase64: String,
    private val minAllowedVersionProvider: (featureId: String) -> Int = { 0 },
    private val signatureVerifier: (publicKey: String, data: ByteArray, sig: String) -> Boolean = { pk, d, s ->
        CryptoBridge.verifyEd25519(pk, d, s)
    }
) {
    /**
     * Verifies the authenticity and integrity of a downloaded feature release envelope.
     *
     * @param envelope The signed release envelope containing the manifest and Ed25519 signature.
     * @param artifactBytes The raw bytes of the downloaded archive (.zip or .jar).
     * @throws SecurityException If any verification check fails.
     */
    fun verifyBundle(
        envelope: SignedReleaseEnvelope,
        artifactBytes: ByteArray
    ): FeatureManifest {
        val meta = envelope.metadata

        // Step 1: Anti-Rollback Check
        val minVersion = minAllowedVersionProvider(meta.featureId)
        if (meta.version < minVersion) {
            throw DynamicSecurityException(
                "Rollback attack detected for '${meta.featureId}': " +
                    "Incoming version ${meta.version} < minimum allowed version $minVersion"
            )
        }

        // Step 2: Contract ABI Compatibility Check
        if (meta.requiredContractVersion != FeatureManifest.CONTRACT_ABI_VERSION) {
            throw DynamicSecurityException(
                "ABI mismatch for '${meta.featureId}': " +
                    "Host ABI is ${FeatureManifest.CONTRACT_ABI_VERSION}, but bundle requires ${meta.requiredContractVersion}"
            )
        }

        // Step 3: Ed25519 Asymmetric Signature Verification
        val isSignatureValid = signatureVerifier(
            trustedPublicKeyBase64,
            meta.toCanonicalBytes(),
            envelope.signatureBase64
        )
        if (!isSignatureValid) {
            throw DynamicSecurityException("Ed25519 signature verification failed for '${meta.featureId}'")
        }

        // Step 4: SHA-256 Digest Verification over Artifact Bytes
        val actualSha256 = CryptoBridge.sha256Hex(artifactBytes)
        if (!actualSha256.equals(meta.artifactSha256, ignoreCase = true)) {
            throw DynamicSecurityException(
                "Artifact SHA-256 mismatch for '${meta.featureId}'. " +
                    "Expected: ${meta.artifactSha256.lowercase()}, Actual: $actualSha256"
            )
        }

        return meta
    }
}
