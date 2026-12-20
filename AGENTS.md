# AGENTS.md — PasswordManager

Instructions for Cursor / LLM agents working on this repository.

## Identity

- Display name: **PasswordManager**
- Author / maintainer: **Kam3leoN · Cédric MALZAT**
- License: Apache 2.0 (`LICENSE` + `NOTICE`)
- Package / applicationId: `com.kam.kampm`
- Room DB file: `kam_password_manager.db`
- Keystore alias: `kam_master_key` (legacy `aipos_master_key` is still readable)
- WebAuthn AAGUID: `3447de01-4b04-5a3e-84a7-89863cc472d3`

## Product rules

1. English is the default UI language. French is opt-in in Settings.
2. New recovery keys use `KAMPM-XXXX-XXXX-XXXX-XXXX`. Verification still accepts `PM-` and `AIPOS-`.
3. Never add `INTERNET` / `BLUETOOTH` / broad storage permissions.
4. Never log secrets, master passwords, TOTP seeds, or key-file bytes.
5. Do not weaken `allowBackup=false`, `FLAG_SECURE`, autofill auth gates, SQLCipher, or Keystore encryption.
6. EncryptedSharedPreferences must fail closed. Do not fall back to plaintext prefs.

## i18n

- Runtime catalog: `app/src/main/java/com/kam/kampm/i18n/`
- Compose / snackbars / ViewModels: `tr("English source")`
- Templates: `trf("Fill %s", value)`
- After adding UI English strings, add the French pair in `scripts/build_french_catalog.py` and regenerate `FrenchCatalog.kt`

## Security / storage

See `docs/LLM_PROGRESS.md` and `docs/DATA_STORAGE.md`.

DAO reads/writes that touch titles, usernames, URLs, categories, or passkey labels must go through `secure*Dao()` wrappers.

## Build

Use JDK 21:

```bat
set JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot
gradlew.bat testDebugUnitTest
gradlew.bat assembleDebug
```

Do not run `testDebugUnitTest` and `assembleRelease` in the same Gradle invocation.

## Tests to keep green

- Existing security / autofill / backup suites
- `I18nAndBrandingTest`
- `RecoveryKeyVerificationTest`
- `SecurityEvolutionTest`
- `KeyFileCryptoTest`
