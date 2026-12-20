# PasswordManager — Security Specifications & Threat Model

## 1. Security Architecture Principles

PasswordManager is engineered around three core security tenets:
1. **Zero-Trust Local-First**: 100% offline data retention. No external servers, no analytics, no telemetry, and zero network or storage permissions (`INTERNET`, `BLUETOOTH`, and external storage permissions are all omitted from the merged release manifest).
2. **Hardware-Backed Cryptography**: All vault secrets stored on device—passwords, API keys, 2FA TOTP secrets, Passkey private keys, and entry notes—are encrypted individually with keys backed by the hardware **Android Keystore** (TEE / StrongBox when available).
3. **Defense in Depth**: SQLCipher vault encryption, Argon2id authentication hashing, persisted brute-force exponential backoff, zero-plaintext ephemeral HMAC audit caching, hardware `BIOMETRIC_STRONG` verification, Local Key File unlock, `FLAG_SECURE` true-black screen privacy, overlay/tapjacking protection, incognito keyboard flags, auto-clearing sensitive clipboards, and portable encrypted backups.

---

## 2. Cryptographic Specifications

| Security Domain | Algorithm / Parameter | Implementation Details |
|---|---|---|
| **Vault Encryption at Rest** | SQLCipher + AES-256-GCM | Full-database SQLCipher plus 256-bit Keystore AES-GCM (`kam_master_key`). 12-byte random IV per field/entry, 128-bit authentication tag. Protects passwords, API keys, TOTP secrets, Passkey private keys, notes, and metadata (titles, usernames, URLs, categories, passkey labels) on Room schema v9. |
| **Master Password & Recovery Key Hashing** | Argon2id | New verifiers use Argon2id (19456 KiB, 2 iterations, parallelism 1) + 32-byte salt and constant-time comparison. Legacy PBKDF2 verifiers still unlock, then upgrade to Argon2id. Recovery keys are issued as `KAMPM-XXXX-XXXX-XXXX-XXXX`. |
| **Local Key File Unlock** | Streaming SHA-256 → Argon2id | Exact raw bytes of the selected file (no trimming or Unicode/newline normalization) are streamed into SHA-256, then stretched with Argon2id + 32-byte random salt and stored in `EncryptedSharedPreferences`. Generated key files contain 512 bits of CSPRNG entropy encoded as 86 printable URL-safe Base64 UTF-8 characters (no BOM, no trailing newline) saved as extensionless `passwordmanager`. |
| **Brute-Force Lockout** | Persisted Exponential Backoff | Failed Master Password and Key File unlock attempts persist in `EncryptedSharedPreferences` across app restarts and device reboots (`5s` → `10s` → `20s` → `40s` → `80s` cap). |
| **Audit Cache Memory Hygiene** | Ephemeral HMAC-SHA256 | `SessionAuditCache` caches only boolean breach verdicts and HMAC-SHA256 reuse fingerprints keyed under a random 256-bit ephemeral session key—never plaintext secrets. Wiped and key-rotated on `onStop()`, manual lock, auto-lock, and imports/restores. |
| **Portable Backup Encryption (v8)** | Argon2id + AES-256-GCM | New backups derive the key with Argon2id; legacy 100,000- and 210,000-iteration PBKDF2 backups still decrypt. Decoupled from hardware Keystore keys for cross-device restoration. |
| **Offline Passkeys (WebAuthn / FIDO2)** | ES256 (ECDSA P-256 / `secp256r1`) | Local keypair generation (`SHA256withECDSA`), COSE/CBOR attestation & assertion signing, AAGUID `3447de01-4b04-5a3e-84a7-89863cc472d3`, private keys encrypted at rest via `CryptoManager`, strict `CredentialManager` caller & `rpId` verification. |
| **Metadata & Preferences** | `EncryptedSharedPreferences` | Keys encrypted using `AES256_SIV`, values using `AES256_GCM`. Stores auth salts, verifier hashes, lockout state, and security toggles. |
| **Biometric Authentication** | AndroidX Biometric API | Enforces `BIOMETRIC_STRONG` (hardware fingerprint or Class 3 / 3D face unlock). |
| **Offline Passphrase Wordlist** | EFF Large Wordlist (`7,776` words, CC-BY-3.0) | Bundled offline in `assets/eff_large_wordlist.txt` (~24.6 KB compressed); sampled uniformly via `SecureRandom` (`12.925 bits/word`) up to 26 words with zero network calls. Only non-secret generator settings are persisted in preferences; generated secrets/history stay strictly in RAM. |
| **Encrypted KeePass Import** | KDBX 3.1 / 4.0 / 4.1 (`kotpass:0.13.0`) | Pure-Kotlin/JVM decryption (zero JNI `.so` binaries, zero extra permissions) with upfront TLV header safety caps (`≤ 64 MiB` file, `≤ 1 MiB` KDF dict, Argon2 `≤ 256 MiB` RAM / `≤ 64` iterations / `≤ 16` parallelism, AES-KDF `≤ 10M` rounds), XXE-free pure-Kotlin `.keyx`/`.key` parser (verifying XML v2.0 SHA-256 `Hash` headers), and `finally` buffer wiping. |
| **AliasVault Import** | `.avux` (ZIP + JSON v1.0.0) / FIDO CXF / CSV | Zero new dependencies; `32 MiB` uncompressed zip-bomb cap, strict EC P-256 private scalar bounds (`0 < d < n`), PKCS#8 DER + COSE EC2 public key derivation, and passkey deduplication. |
| **Printable PDF Emergency Sheet** | Android `PdfDocument` + ZXing QR | Zero new dependencies; gated behind Master Password / Biometric / Key File verification and `authState.isAuthenticated`, written via SAF `"wt"` mode with explicit plaintext warnings, Passkey metadata-only export (private keys are never printed), and post-export deletion reminder. |

---

## 3. Data Flow & Encryption Pipeline

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as Jetpack Compose UI
    participant VM as PasswordViewModel
    participant CM as CryptoManager
    participant KS as Android Keystore
    participant DB as Room SQLite DB (v8)

    Note over User, DB: Encryption Flow (Saving a Credential & Note)
    User->>UI: Enter title, username, password, notes
    UI->>VM: savePassword(title, username, plaintextPassword, plaintextNotes)
    VM->>CM: encrypt(plaintextPassword) & encrypt(plaintextNotes)
    CM->>KS: Request AES-256 SecretKey ("kam_master_key")
    KS-->>CM: Return Hardware Key Handle
    CM->>CM: Cipher.getInstance("AES/GCM/NoPadding") + 12-byte IV per field
    CM-->>VM: Return Pair(Base64 Ciphertext, Base64 IV) per field
    VM->>DB: Insert PasswordEntry(encryptedPassword, iv, encryptedNotes, notesIv)
    DB-->>UI: Reactive Flow updated (lists show neutral "Encrypted note" preview)

    Note over User, DB: Decryption Flow (Viewing Credential)
    User->>UI: Select item detail page
    UI->>VM: getPasswordById(id)
    VM->>DB: Query PasswordEntry
    DB-->>VM: Return PasswordEntry(encryptedPassword, iv, encryptedNotes, notesIv)
    VM->>CM: decrypt(encryptedPassword, iv) & decrypt(encryptedNotes, notesIv)
    CM->>KS: Retrieve SecretKey
    CM->>CM: Init Cipher DECRYPT_MODE with per-field IV
    CM-->>VM: Return Decrypted Fields
    VM-->>UI: Display in Detail Screen / copy via ClipboardHelper
```

---

## 4. Threat Model & Mitigations

### 4.1 Threat: Device Loss, Brute Force, or Unauthorized Physical Access
- **Encryption & KDF**: Passwords, API keys, TOTP secrets, Passkey private keys, and entry notes are encrypted individually with hardware-backed AES-256-GCM. Unlocking requires the Master Password (Argon2id, with legacy PBKDF2 upgrade), `BIOMETRIC_STRONG`, or an enrolled Local Key File.
- **Persisted Lockout**: Failed unlock attempts enforce exponential backoff (`5s`–`80s`) persisted in `EncryptedSharedPreferences`, defeating force-stop / reboot lockout bypasses.
- **Auto-Lock & 1-Tap Manual Lock**: Users can lock immediately via the Home top-bar Lock button or rely on configurable monotonic inactivity timers (`Immediately`, `1m`, `5m`, `10m`, `Never`). Static background timestamp tracking resists configuration-change bypasses, while scoped external-activity suppression keeps SAF file pickers and biometric/permission dialogs uninterrupted.
- **Keystore Portability Scope**: Because the on-device AES-256 key is hardware-bound to Android Keystore (TEE/StrongBox), **Master Password and Emergency Recovery Key** recover a lost Local Key File *on the same device*, whereas **Encrypted Backups (`.bin`)** are the recovery path for a lost phone, new device, or factory reset.

### 4.2 Threat: Keyloggers & Keyboard Personalization Leaks
- **Local Key File Unlock**: Allows unlocking the vault, Autofill sheets, and Passkey prompts via Android's Storage Access Framework document picker with zero keyboard typing and zero broad storage permissions. Generated `passwordmanager` files carry no recognizable `.key`/`.kdbx` extension, and the non-lockout **Verify Key File** diagnostic tool verifies regenerated/backed-up files without risking brute-force lockout.
- **Incognito Keyboard (`IME_FLAG_NO_PERSONALIZED_LEARNING`)**: Applied across text inputs alongside `KeyboardType.Password` and disabled autocorrect on secret fields so keyboards (such as HeliBoard and AOSP Keyboard) never learn or suggest vault secrets.
- **Zero Plaintext in Saved Instance State**: Sensitive fields are never serialized into Android `savedInstanceState` bundles.

### 4.3 Threat: Memory Inspection & Clipboard Snooping
- **Zero-Plaintext Audit Cache (`SessionAuditCache`)**: Vault health audits evaluate breached passwords at the byte level (`PasswordBreachChecker`) and store only boolean breach flags plus ephemeral HMAC-SHA256 reuse fingerprints under a random 256-bit per-session key—never retaining decrypted plaintext passwords in RAM. The cache is wiped and its HMAC key rotated on `onStop()`, lock, and restore/import.
- **Sensitive Auto-Clearing Clipboard**: `ClipboardHelper` marks copied secrets with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) to hide OS clipboard previews, auto-clears standard credentials after **30 seconds**, and auto-clears copied 2FA TOTP codes after **60 seconds** (accounting for TOTP window rollover). Sequential copies cancel and reschedule prior clear timers cleanly.

### 4.4 Threat: Screen Scraping, Recent Apps Exposure & Tapjacking Overlays
- **Screen Privacy (`FLAG_SECURE`), Granular Lock Screen Protection, One-Way Shield & Theme-Matched Recent Apps**: Enabled by default via `WindowSecurityHelper`. Applies `FLAG_SECURE`, sets a theme-matched window background and `ActivityManager.TaskDescription` (primary + background colors: true-black `#000000` in Dark mode and clean white `#FFFFFF` in Light mode), and uses transparent system bars so Recent Apps hides all vault contents without jarring color flashes. When general Screen Privacy is switched OFF in Settings, an **"Always Protect Lock Screen"** sub-toggle (default **ON**, stored in `EncryptedSharedPreferences` and backed up in v8 `AppSettingsBackup`) continues protecting `MainActivity` whenever locked (`!isAuthenticated`, `Auth`, `Setup`—including synchronously inside `lockVault()` on `ACTION_SCREEN_OFF`) as well as `AutofillAuthActivity`, `PasskeyAuthActivity`, and `AutofillSaveActivity` unless explicitly disabled. On `AuthScreen`, when general Screen Privacy is OFF, a compact **"Screen Privacy Off • Enable"** shield chip permits **strictly one-way re-hardening (`OFF → ON` only)** so an unauthenticated party holding a locked device can never weaken `FLAG_SECURE`.
- **Overlay & Tapjacking Protection**: Declares `android.permission.HIDE_OVERLAY_WINDOWS` (hiding non-system overlay windows on Android 12+ / API 31+) and enforces `filterTouchesWhenObscured = true` across `MainActivity`, `AutofillAuthActivity`, `AutofillSaveActivity`, `PasskeyAuthActivity`, and modal full-screen windows such as `FullScreenNotesDialog` (which also inherits `FLAG_SECURE`, renders edge-to-edge themed bars, wraps inputs in `IncognitoInputContainer`, and keeps draft notes strictly in volatile RAM).

### 4.5 Threat: Malicious App Phishing & Unauthorized Autofill / Passkey Interception
- **Authenticated Autofill Datasets**: `KampmAutofillService` never returns plaintext decrypted credentials in unauthenticated `FillResponse` datasets. Every suggestion requires biometric, Master Password, or Local Key File authentication via `AutofillAuthActivity` (or a strictly domain-scoped **45-second** 2-step session grace cache in `AutofillSessionCache` that auto-expires and clears on lock).
- **Native App Autofill Phishing Guard (`MatchTrustLevel`)**: Because PasswordManager is 100% offline and cannot fetch `/.well-known/assetlinks.json`, `AutofillMatcher` classifies matches as `VERIFIED` (browser `webDomain`, exact `androidapp://<package>`, or explicitly trusted app links) vs. `UNVERIFIED_APP_HEURISTIC`. Only `VERIFIED` matches receive automatic 1-tap inline credential chips or `AutofillSessionCache` carry-over. Filling an unverified native Android app requires explicit user confirmation (**Verify Native App** displaying the calling `packageName` with **Trust & Link App**, **Fill Once**, or **Cancel**) across both picker and direct-fill flows, with revocation controls in **Settings → Security → Trusted Autofill Apps**.
- **Self-Package Exclusion & Save Prompt Controls**: Both `KampmAutofillService` and `KampmCredentialProviderService` unconditionally exclude `com.kam.kampm` and honor per-site/per-app **Save Prompt Exceptions**.
- **Strict Passkey Origin & Caller Verification**: `PasskeyAuthActivity` and `CredentialRequestValidator` enforce `callingAppInfo.isOriginPopulated()` + `TRUSTED_BROWSER_PACKAGES` membership whenever a caller supplies `clientDataHash` (preventing unprivileged native apps from spoofing web origins), validate `rpId` host syntax, and require a verified APK signing certificate (`android:apk-key-hash:...`) for native app passkeys without ever falling back to `"https://$rpId"`.

### 4.6 Threat: Malicious Imports, Plaintext Leftovers & Physical Emergency Sheets
- **Hardened Third-Party Importers**:
  - **KeePass `.kdbx` (`KdbxHeaderSafetyValidator` & `KdbxVaultImporter`)**: Validates outer TLV header bounds before KDF execution (refusing files `> 64 MiB`, KDF dictionaries `> 1 MiB`, Argon2 memory `> 256 MiB`, iterations `> 64`, parallelism `> 16`, or AES-KDF rounds `> 10M` to block OOM/CPU DoS), parses `.keyx`/`.key` files with an XXE-free pure-Kotlin parser (never invoking unhardened `DocumentBuilderFactory`), skips Recycle Bin and entry history, and zeroes password/key-file byte buffers in `finally`.
  - **AliasVault `.avux` (`AliasVaultImporter`)**: Enforces a `32 MiB` uncompressed ZIP limit to prevent zip bombs and validates EC P-256 private scalar ranges (`0 < d < n`) before importing passkeys.
- **Post-Import Cleanup Prompt**: Immediately after importing an unencrypted Bitwarden JSON, AliasVault `.avux`/CXF, or CSV export, PasswordManager prompts the user with 1-tap SAF deletion of the source file (when supported by the provider) or reminds them to delete the plaintext export manually. Encrypted `.kdbx` imports suppress this nag because the source vault stays encrypted on disk.
- **Printable PDF Emergency Sheet Guardrails (`EmergencyPdfExporter`)**: Requires explicit owner verification (Master Password, Biometrics, or Local Key File) plus an active authenticated session before writing via SAF `"wt"` mode, presents a plaintext warning with section opt-in toggles, never exports Passkey private keys (metadata inventory only), and displays a post-export reminder to print offline and permanently delete the PDF file.
- **Safe File Truncation on Export**: Key file, encrypted backup, and printable PDF writes open SAF streams in `"wt"` (write + truncate) mode so overwriting an existing file never leaves trailing bytes behind.

### 4.7 Threat: Weak Master Passwords, Breached & Reused Credentials
- **Offline Breach & Reuse Auditing**: `PasswordBreachChecker` evaluates passwords 100% offline against a bundled dataset of weak/breached passwords, while single-pass HMAC fingerprinting identifies reused passwords across entries. Blank passwords and non-weak 4–5 digit PINs are excluded from false-positive compromise flags, and users can mark intentional exceptions with per-entry **Ignore security warnings**.

---

## 5. APK Signature Verification

Release APKs are signed with the maintainer key. Verify with `apksigner verify --print-certs`. Certificate SHA-256: `8ec574331332686eb295c40855fc1f97a4ad63be2aa6007eba3e0309fb779ec3`. Package name: `com.kam.kampm`.
