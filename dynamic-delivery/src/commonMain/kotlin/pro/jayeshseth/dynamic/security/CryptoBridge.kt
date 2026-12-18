package pro.jayeshseth.dynamic.security

/**
 * ================================================================================================
 * CryptoBridge: Multiplatform Cryptographic Signature & Hash Verification Interface.
 * ================================================================================================
 *
 * Why Ed25519 is chosen:
 * 1. High Performance: Extremely fast on mobile CPUs (10x faster than RSA-2048 with smaller 64-byte signatures).
 * 2. Strong Security: 128-bit security level resilient against timing attacks and weak RNG flaws.
 * 3. Modern Standard: Native support in Java 15+ (JEP 339) and modern Android Conscrypt providers.
 */
expect object CryptoBridge {
    /**
     * Verifies an Ed25519 digital signature over [data] using [publicKeyBase64].
     *
     * @param publicKeyBase64 Base64-encoded X.509 or raw 32-byte Ed25519 public key.
     * @param data The canonical payload bytes that were signed.
     * @param signatureBase64 Base64-encoded 64-byte Ed25519 signature.
     * @return True if and only if the signature is authentic and untampered.
     */
    fun verifyEd25519(publicKeyBase64: String, data: ByteArray, signatureBase64: String): Boolean

    /**
     * Computes the lowercase hex-encoded SHA-256 digest of [bytes].
     */
    fun sha256Hex(bytes: ByteArray): String
}
