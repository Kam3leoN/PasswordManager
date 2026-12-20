package com.kam.kampm.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kam.kampm.security.CryptoManager
import com.kam.kampm.security.DatabaseKeyManager
import com.kam.kampm.security.LegacyVaultMigrator
import com.kam.kampm.security.MetadataCipher
import com.kam.kampm.security.SqlCipherMigrator
import com.kam.kampm.security.VaultStorageHardening
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        PasswordEntry::class,
        ApiKeyEntry::class,
        Category::class,
        PasskeyEntry::class,
        AuditEvent::class
    ],
    version = 9,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7)
    ]
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun passwordDao(): PasswordDao
    abstract fun apiKeyDao(): ApiKeyDao
    abstract fun categoryDao(): CategoryDao
    abstract fun passkeyDao(): PasskeyDao
    abstract fun auditEventDao(): AuditEventDao

    fun securePasswordDao(): PasswordDao = MetadataPasswordDao(passwordDao())
    fun secureApiKeyDao(): ApiKeyDao = MetadataApiKeyDao(apiKeyDao())
    fun secureCategoryDao(): CategoryDao = MetadataCategoryDao(categoryDao())
    fun securePasskeyDao(): PasskeyDao = MetadataPasskeyDao(passkeyDao())

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        internal val MIGRATION_7_8: Migration = createMigration7To8()
        internal val MIGRATION_8_9: Migration = createMigration8To9()

        internal fun createMigration7To8(
            encryptor: (String) -> Pair<String, String> = { CryptoManager.shared.encrypt(it) }
        ): Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE passwords ADD COLUMN encryptedNotes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE passwords ADD COLUMN notesIv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE api_keys ADD COLUMN encryptedNotes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE api_keys ADD COLUMN notesIv TEXT NOT NULL DEFAULT ''")

                migratePlaintextNotesTable(db, "passwords", encryptor)
                migratePlaintextNotesTable(db, "api_keys", encryptor)
            }
        }

        internal fun createMigration8To9(
            encryptor: (String) -> String = { MetadataCipher.encrypt(it) }
        ): Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS audit_events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        detail TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                encryptColumn(db, "passwords", "title", encryptor)
                encryptColumn(db, "passwords", "username", encryptor)
                encryptColumn(db, "passwords", "url", encryptor)
                encryptColumn(db, "api_keys", "serviceName", encryptor)
                encryptColumn(db, "categories", "name", encryptor)
                encryptColumn(db, "passkeys", "rpId", encryptor)
                encryptColumn(db, "passkeys", "rpName", encryptor)
                encryptColumn(db, "passkeys", "userName", encryptor)
                encryptColumn(db, "passkeys", "userDisplayName", encryptor)
            }
        }

        internal fun migratePlaintextNotesTable(
            db: SupportSQLiteDatabase,
            tableName: String,
            encryptor: (String) -> Pair<String, String>
        ): Int {
            require(tableName == "passwords" || tableName == "api_keys") {
                "Unexpected table name for notes migration: $tableName"
            }
            val legacyRows = mutableListOf<Pair<Int, String>>()
            db.query("SELECT id, notes FROM $tableName WHERE notes != ''").use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getInt(0)
                    val plainNotes = cursor.getString(1) ?: ""
                    if (plainNotes.isNotEmpty()) {
                        legacyRows.add(id to plainNotes)
                    }
                }
            }
            for ((id, plainNotes) in legacyRows) {
                val (encNotes, notesIv) = encryptor(plainNotes)
                db.execSQL(
                    "UPDATE $tableName SET encryptedNotes = ?, notesIv = ?, notes = '' WHERE id = ?",
                    arrayOf<Any>(encNotes, notesIv, id)
                )
            }
            return legacyRows.size
        }

        internal fun encryptColumn(
            db: SupportSQLiteDatabase,
            table: String,
            column: String,
            encryptor: (String) -> String
        ) {
            val rows = mutableListOf<Pair<Long, String>>()
            db.query("SELECT id, $column FROM $table").use { cursor ->
                while (cursor.moveToNext()) {
                    rows.add(cursor.getLong(0) to (cursor.getString(1) ?: ""))
                }
            }
            for ((id, value) in rows) {
                if (value.isNotEmpty() && !MetadataCipher.isEncrypted(value)) {
                    db.execSQL(
                        "UPDATE $table SET $column = ? WHERE id = ?",
                        arrayOf<Any>(encryptor(value), id)
                    )
                }
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val app = context.applicationContext
                LegacyVaultMigrator.migrateSharedPreferences(app)
                LegacyVaultMigrator.migrateDatabaseFiles(app)
                System.loadLibrary("sqlcipher")
                val passphrase = DatabaseKeyManager.sqlCipherPassphrase(app)
                val dbFile = app.getDatabasePath(LegacyVaultMigrator.CURRENT_DB)
                SqlCipherMigrator.ensureEncrypted(dbFile, passphrase)
                val factory = SupportOpenHelperFactory(passphrase.copyOf())
                val instance = Room.databaseBuilder(
                    app,
                    AppDatabase::class.java,
                    LegacyVaultMigrator.CURRENT_DB
                )
                    .openHelperFactory(factory)
                    .addMigrations(MIGRATION_7_8, MIGRATION_8_9)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            VaultStorageHardening.applyOnOpen(db)
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
