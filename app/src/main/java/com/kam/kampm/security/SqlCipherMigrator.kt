package com.kam.kampm.security

import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File

/** Encrypts a plaintext SQLite vault with SQLCipher the first time it is opened. */
object SqlCipherMigrator {
    fun ensureEncrypted(dbFile: File, passphrase: ByteArray) {
        if (!dbFile.exists()) return
        if (!isPlaintextSqlite(dbFile)) return
        System.loadLibrary("sqlcipher")
        val encrypted = File(dbFile.parentFile, "${dbFile.name}.sqlcipher")
        if (encrypted.exists()) encrypted.delete()
        val plain = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            "",
            null,
            SQLiteDatabase.OPEN_READWRITE,
            null
        )
        try {
            val keyLiteral = passphraseKeyLiteral(passphrase)
            val attachedPath = encrypted.absolutePath.replace("'", "''")
            plain.rawExecSQL("ATTACH DATABASE '$attachedPath' AS encrypted KEY '$keyLiteral'")
            plain.rawExecSQL("SELECT sqlcipher_export('encrypted')")
            plain.rawExecSQL("DETACH DATABASE encrypted")
        } finally {
            plain.close()
        }
        val wal = File(dbFile.path + "-wal")
        val shm = File(dbFile.path + "-shm")
        dbFile.delete()
        wal.delete()
        shm.delete()
        encrypted.renameTo(dbFile)
    }

    fun isPlaintextSqlite(file: File): Boolean {
        if (!file.exists() || file.length() < 16) return false
        val header = ByteArray(16)
        file.inputStream().use { it.read(header) }
        return header.decodeToString().startsWith("SQLite format 3")
    }

    /**
     * Hex ASCII passphrase used by both [ensureEncrypted] and Room's SQLCipher factory.
     * Random 32-byte secrets are expanded so ATTACH KEY can quote a stable literal.
     */
    fun passphraseKeyLiteral(passphrase: ByteArray): String {
        require(passphrase.isNotEmpty()) { "SQLCipher passphrase must not be empty" }
        val literal = passphrase.decodeToString()
        require(literal.all { it in '0'..'9' || it in 'a'..'f' }) {
            "SQLCipher passphrase must be lowercase hex ASCII"
        }
        return literal
    }
}
