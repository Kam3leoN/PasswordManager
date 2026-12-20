package com.kam.kampm.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Local non-secret audit trail. Never stores passwords, TOTP seeds, or key bytes. */
@Entity(tableName = "audit_events")
data class AuditEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String,
    val detail: String = ""
)
