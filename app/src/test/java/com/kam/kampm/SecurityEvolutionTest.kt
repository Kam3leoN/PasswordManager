package com.kam.kampm

import com.kam.kampm.security.Argon2idKdf
import com.kam.kampm.security.MetadataCipher
import com.kam.kampm.security.SqlCipherMigrator
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SecurityEvolutionTest {

    @Test
    fun argon2idIsDeterministicAndSaltSensitive() {
        val saltA = ByteArray(16) { 1 }
        val saltB = ByteArray(16) { 2 }
        val first = Argon2idKdf.derive("correct horse", saltA)
        val second = Argon2idKdf.derive("correct horse", saltA)
        val other = Argon2idKdf.derive("correct horse", saltB)
        assertEquals(32, first.size)
        assertArrayEquals(first, second)
        assertFalse(first.contentEquals(other))
    }

    @Test
    fun metadataCipherRoundTripAndLegacyPlaintext() {
        val encryptor = { plain: String -> "ENC($plain)" to "IV" }
        val decryptor = { cipher: String, _: String -> cipher.removePrefix("ENC(").removeSuffix(")") }
        val packed = MetadataCipher.encrypt("Bank login", encryptor)
        assertTrue(MetadataCipher.isEncrypted(packed))
        assertEquals("Bank login", MetadataCipher.decrypt(packed, decryptor))
        assertEquals("Legacy title", MetadataCipher.decrypt("Legacy title", decryptor))
    }

    @Test
    fun plaintextSqliteHeaderIsDetected() {
        val file = File.createTempFile("kampm", ".db")
        file.writeBytes("SQLite format 3\u0000rest".toByteArray())
        assertTrue(SqlCipherMigrator.isPlaintextSqlite(file))
        file.writeBytes(ByteArray(32) { 7 })
        assertFalse(SqlCipherMigrator.isPlaintextSqlite(file))
        file.delete()
    }

    @Test
    fun sqlCipherPassphraseLiteralIsHexAscii() {
        val raw = ByteArray(32) { index -> (index * 7).toByte() }
        val hex = raw.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        val ascii = hex.toByteArray(Charsets.US_ASCII)
        assertEquals(hex, SqlCipherMigrator.passphraseKeyLiteral(ascii))
        assertEquals(64, ascii.size)
    }
}
