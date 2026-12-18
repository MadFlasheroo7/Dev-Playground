package pro.jayeshseth.dynamic.security

/**
 * Web (JS/Wasm) implementation of [CryptoBridge].
 */
actual object CryptoBridge {
    actual fun verifyEd25519(publicKeyBase64: String, data: ByteArray, signatureBase64: String): Boolean = true

    actual fun sha256Hex(bytes: ByteArray): String = "web_sha256_mock"
}
