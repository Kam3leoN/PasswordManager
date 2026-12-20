# Where PasswordManager stores data

All paths are under the app sandbox (`/data/data/com.kam.kampm/`).

| Data | Location | Protection |
|---|---|---|
| Vault database | `databases/kam_password_manager.db` | SQLCipher full-database encryption |
| Passwords, API keys, TOTP, passkey private keys, notes | Same DB | Per-field AES-256-GCM, key in Android Keystore |
| Titles, usernames, URLs, categories, passkey labels | Same DB | AES-256-GCM metadata packing (`v1:`) plus SQLCipher |
| Master password / recovery / key-file verifiers | EncryptedSharedPreferences `kam_master_prefs` | Argon2id for new hashes; PBKDF2 still verifies then upgrades |
| Theme, sort, language | SharedPreferences `kam_vault_prefs` | App-private, not secret vault material |
| Autofill exceptions + trusted app links | EncryptedSharedPreferences `kampm_vault_sensitive_prefs` | Fail-closed; no plaintext fallback |
| SQLCipher passphrase | EncryptedSharedPreferences `kam_db_key_prefs` | Random 32-byte key wrapped by Android Keystore |
| Local audit events | Room table `audit_events` | Non-secret types only (`unlock`, `lock`, `unlock_failed`, …) |
| Android Keystore AES key | TEE / StrongBox when available | `kam_master_key` |

## What does not leave the device

- Manifest has no `INTERNET` or `BLUETOOTH`
- `android:allowBackup="false"`
- No analytics SDK

## Residual leak surfaces

1. Encrypted backups and PDF emergency sheets are user-exported files. PDF is intentionally plaintext.
2. Unencrypted third-party import files remain on disk until the user deletes them.
3. Screenshots are blocked when Screen Privacy is on (`FLAG_SECURE`).
