package com.kam.kampm.security

import android.content.Context
import java.io.File

/**
 * Moves leftover vault files from the previous identifier set into the current
 * names when they are still present in this app sandbox.
 */
object LegacyVaultMigrator {
    private const val LEGACY_DB = "aipos_password_manager.db"
    const val CURRENT_DB = "kam_password_manager.db"

    fun migrateDatabaseFiles(context: Context) {
        val current = context.getDatabasePath(CURRENT_DB)
        val dir = current.parentFile ?: return
        dir.mkdirs()
        val legacy = File(dir, LEGACY_DB)
        if (!current.exists() && legacy.exists()) {
            legacy.copyTo(current, overwrite = false)
            File(dir, "$LEGACY_DB-wal").takeIf { it.exists() }?.copyTo(File(dir, "$CURRENT_DB-wal"), overwrite = false)
            File(dir, "$LEGACY_DB-shm").takeIf { it.exists() }?.copyTo(File(dir, "$CURRENT_DB-shm"), overwrite = false)
        }
    }

    fun migrateSharedPreferences(context: Context) {
        copyPrefs(context, "aipos_master_prefs", "kam_master_prefs")
        copyPrefs(context, "aipos_vault_prefs", "kam_vault_prefs")
        copyPrefs(context, "passwordmanager_vault_sensitive_prefs", "kampm_vault_sensitive_prefs")
    }

    private fun copyPrefs(context: Context, from: String, to: String) {
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        val source = File(prefsDir, "$from.xml")
        val target = File(prefsDir, "$to.xml")
        if (source.exists() && !target.exists()) {
            source.copyTo(target, overwrite = false)
        }
    }
}
