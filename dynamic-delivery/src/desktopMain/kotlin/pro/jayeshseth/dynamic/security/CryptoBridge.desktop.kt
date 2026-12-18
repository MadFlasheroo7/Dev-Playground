package pro.jayeshseth.dynamic.security

import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Desktop JVM implementation using standard Java 17+ JCA Ed25519 support.
 */
actual object CryptoBridge {
    actual fun verifyEd25519(publicKeyBase64: String, data: ByteArray, signatureBase64: String): Boolean {
        return runCatching {
            val keyBytes = Base64.getDecoder().decode(publicKeyBase64.trim())
            val sigBytes = Base64.getDecoder().decode(signatureBase64.trim())
            val keySpec = X509EncodedKeySpec(keyBytes)
            val publicKey = KeyFactory.getInstance("Ed25519").generatePublic(keySpec)

            Signature.getInstance("Ed25519").run {
                initVerify(publicKey)
                update(data)
                verify(sigBytes)
            }
        }.getOrDefault(false)
    }

    actual fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
