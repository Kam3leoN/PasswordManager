package com.kam.kampm.security

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom

/** SQLCipher passphrase wrapped by Android Keystore via EncryptedSharedPreferences. */
object DatabaseKeyManager {
    private const val PREFS = "kam_db_key_prefs"
    private const val KEY = "sqlcipher_passphrase"

    fun getOrCreatePassphrase(context: Context): ByteArray {
        val prefs = open(context)
        val existing = prefs.getString(KEY, null)
        if (!existing.isNullOrBlank()) {
            return Base64.decode(existing, Base64.NO_WRAP)
        }
        val fresh = ByteArray(32).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString(KEY, Base64.encodeToString(fresh, Base64.NO_WRAP)).apply()
        return fresh
    }

    fun passphraseHex(context: Context): String {
        return getOrCreatePassphrase(context).joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    /** ASCII hex bytes passed to SQLCipher / Room so ATTACH KEY and open use the same secret. */
    fun sqlCipherPassphrase(context: Context): ByteArray {
        return passphraseHex(context).toByteArray(Charsets.US_ASCII)
    }

    private fun open(context: Context) = try {
        EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS,
            MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (error: Exception) {
        throw IllegalStateException(
            "EncryptedSharedPreferences is required for the SQLCipher passphrase",
            error
        )
    }
}
