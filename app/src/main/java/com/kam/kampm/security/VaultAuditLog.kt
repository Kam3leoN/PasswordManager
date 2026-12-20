package com.kam.kampm.security

import android.content.Context
import com.kam.kampm.data.AppDatabase
import com.kam.kampm.data.AuditEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Writes non-secret vault events to the local Room audit table. */
object VaultAuditLog {
    const val UNLOCK = "unlock"
    const val LOCK = "lock"
    const val UNLOCK_FAILED = "unlock_failed"
    const val BACKUP_EXPORT = "backup_export"
    const val BACKUP_RESTORE = "backup_restore"
    const val RECOVERY = "recovery"
    const val KEYFILE = "keyfile"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun record(context: Context, type: String, detail: String = "") {
        val app = context.applicationContext
        scope.launch {
            runCatching {
                AppDatabase.getInstance(app).auditEventDao().insert(
                    AuditEvent(type = type, detail = detail.take(180))
                )
            }
        }
    }
}
