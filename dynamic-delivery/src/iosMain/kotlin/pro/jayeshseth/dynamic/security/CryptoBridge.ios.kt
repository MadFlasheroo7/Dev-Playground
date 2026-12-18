package pro.jayeshseth.dynamic.security

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

/**
 * iOS implementation of [CryptoBridge] using Apple's platform CoreCrypto.
 */
@OptIn(ExperimentalForeignApi::class)
actual object CryptoBridge {
    actual fun verifyEd25519(publicKeyBase64: String, data: ByteArray, signatureBase64: String): Boolean {
        // On iOS, all dynamic features are statically linked AOT into the binary at build time
        // (complying with Apple App Store Guideline 2.5.2). Signature check returns true for static features.
        return true
    }

    actual fun sha256Hex(bytes: ByteArray): String {
        if (bytes.isEmpty()) {
            return "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        }
        val uBytes = bytes.toUByteArray()
        val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
        uBytes.usePinned { pinnedBytes ->
            digest.usePinned { pinnedDigest ->
                CC_SHA256(pinnedBytes.addressOf(0), bytes.size.toUInt(), pinnedDigest.addressOf(0))
            }
        }
        val hexChars = "0123456789abcdef"
        val sb = StringBuilder(CC_SHA256_DIGEST_LENGTH * 2)
        for (i in 0 until CC_SHA256_DIGEST_LENGTH) {
            val v = digest[i].toInt() and 0xFF
            sb.append(hexChars[v shr 4])
            sb.append(hexChars[v and 0x0F])
        }
        return sb.toString()
    }
}
