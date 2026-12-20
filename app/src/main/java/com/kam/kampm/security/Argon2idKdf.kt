package com.kam.kampm.security

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters

/**
 * Argon2id password hashing used for new master-password, recovery, key-file,
 * and backup verifiers. Legacy PBKDF2 hashes remain readable and are upgraded
 * after a successful unlock / restore.
 */
object Argon2idKdf {
    const val ALGORITHM_ID = "argon2id"
    const val MEMORY_KIB = 19_456
    const val ITERATIONS = 2
    const val PARALLELISM = 1
    const val KEY_LENGTH = 32

    fun derive(secret: CharArray, salt: ByteArray): ByteArray {
        val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withSalt(salt)
            .withMemoryAsKB(MEMORY_KIB)
            .withIterations(ITERATIONS)
            .withParallelism(PARALLELISM)
            .build()
        val generator = Argon2BytesGenerator()
        generator.init(params)
        val out = ByteArray(KEY_LENGTH)
        generator.generateBytes(secret, out)
        return out
    }

    fun derive(secret: String, salt: ByteArray): ByteArray {
        val chars = secret.toCharArray()
        return try {
            derive(chars, salt)
        } finally {
            chars.fill('\u0000')
        }
    }
}
