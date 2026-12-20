package com.kam.kampm.security

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kam.kampm.data.AppDatabase

/**
 * Local at-rest hardening that does not change the vault crypto format.
 *
 * Secrets (passwords, API keys, TOTP, passkey private keys, notes) stay in
 * AES-256-GCM. These helpers reduce leftover plaintext in SQLite pages/WAL
 * and wipe the legacy `notes` column after it has been encrypted.
 */
object VaultStorageHardening {

    fun applyOnOpen(db: SupportSQLiteDatabase) {
        db.execSQL("PRAGMA secure_delete = ON")
        wipeEncryptedLegacyNotes(db)
    }

    fun wipeEncryptedLegacyNotes(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE passwords SET notes = '' WHERE notes != '' AND encryptedNotes != '' AND notesIv != ''"
        )
        db.execSQL(
            "UPDATE api_keys SET notes = '' WHERE notes != '' AND encryptedNotes != '' AND notesIv != ''"
        )
    }

    /**
     * Checkpoints the WAL so deleted ciphertext is less likely to linger in
     * `kam_password_manager.db-wal` after lock / process stop.
     */
    fun checkpointWal(context: Context) {
        try {
            val db = AppDatabase.getInstance(context).openHelper.writableDatabase
            db.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
        } catch (_: Exception) {
            // Best-effort: locking the vault must never fail because of a checkpoint.
        }
    }
}
