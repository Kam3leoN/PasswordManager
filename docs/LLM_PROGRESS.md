# LLM / Cursor progress — PasswordManager

Last updated: 2026-12-20  
Maintainer: Kam3leoN · Cédric MALZAT

## Done

- Package `com.kam.kampm`, database `kam_password_manager.db`, Keystore `kam_master_key`, new AAGUID
- Legacy file/pref/keystore names still migrate when present in the same sandbox
- Recovery keys issued as `KAMPM-…` (`PM-` / `AIPOS-` still verify)
- SQLCipher full-database encryption with plaintext-to-SQLCipher export
- AES-GCM metadata encryption for titles, usernames, URLs, categories, passkey labels
- Argon2id for new master password, recovery, key-file, and backup KDFs (PBKDF2 dual-read + upgrade)
- EncryptedSharedPreferences fail-closed for autofill secrets
- Local non-secret audit log
- Template i18n via `trf("%s")` for selected interpolated strings
- GitHub / F-Droid / Obtainium / Sponsors links for Kam3leoN/PasswordManager

## How to continue

1. Read `AGENTS.md`
2. Run unit tests on JDK 21
3. Do not bump crypto parameters without a dual-read migration
4. Add French entries when adding English UI copy
5. Use `secure*Dao()` for vault metadata
