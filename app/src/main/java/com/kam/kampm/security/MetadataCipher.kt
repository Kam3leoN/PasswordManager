package com.kam.kampm.security

/**
 * Packs AES-GCM metadata (titles, usernames, URLs, category names) into a
 * single Room TEXT column. Legacy plaintext values stay readable until the
 * v9 migration rewrites them.
 */
object MetadataCipher {
    const val PREFIX = "v1:"

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    fun pack(ivBase64: String, ciphertextBase64: String): String =
        "$PREFIX$ivBase64:$ciphertextBase64"

    fun unpack(value: String): Pair<String, String>? {
        if (!isEncrypted(value)) return null
        val body = value.removePrefix(PREFIX)
        val split = body.indexOf(':')
        if (split <= 0 || split == body.lastIndex) return null
        return body.substring(0, split) to body.substring(split + 1)
    }

    fun encrypt(plain: String, encryptor: (String) -> Pair<String, String> = { CryptoManager.shared.encrypt(it) }): String {
        if (plain.isEmpty() || isEncrypted(plain)) return plain
        val (ciphertext, iv) = encryptor(plain)
        return pack(iv, ciphertext)
    }

    fun decrypt(
        stored: String,
        decryptor: (String, String) -> String = { cipher, iv -> CryptoManager.shared.decrypt(cipher, iv) }
    ): String {
        val parts = unpack(stored) ?: return stored
        return decryptor(parts.second, parts.first)
    }
}
