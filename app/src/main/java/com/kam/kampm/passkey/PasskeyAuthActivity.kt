package com.kam.kampm.passkey

import com.kam.kampm.i18n.tr

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CreatePasswordResponse
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.GetCredentialResponse
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PasswordCredential
import androidx.credentials.PublicKeyCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.provider.CallingAppInfo
import androidx.credentials.provider.PendingIntentHandler
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.kam.kampm.autofill.AutofillMatcher
import com.kam.kampm.autofill.AutofillTotpNotifier
import com.kam.kampm.data.AppDatabase
import com.kam.kampm.data.PasskeyEntry
import com.kam.kampm.data.PasswordEntry
import com.kam.kampm.data.VaultPreferencesManager
import com.kam.kampm.security.CryptoManager
import com.kam.kampm.security.MasterPasswordManager
import com.kam.kampm.security.WindowSecurityHelper
import com.kam.kampm.ui.theme.PasswordManagerTheme
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Pure validator enforcing strict caller and relying-party binding before returning
 * decrypted credentials or WebAuthn assertions from [PasskeyAuthActivity].
 */
internal object CredentialRequestValidator {

    /**
     * Ensures a native Android PasswordCredential request comes from a non-origin native app
     * whose package matches the selected [PasswordEntry].
     */
    fun isPasswordCallerAuthorized(
        entry: PasswordEntry,
        callingPackageName: String?,
        isOriginPopulated: Boolean
    ): Boolean {
        if (isOriginPopulated || callingPackageName.isNullOrBlank()) return false
        return AutofillMatcher.findMatches(
            entries = listOf(entry),
            webDomain = null,
            packageName = callingPackageName
        ).isNotEmpty()
    }

    private val VALID_RP_ID_REGEX = Regex(
        "^(?:localhost|(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z0-9][a-z0-9-]{0,61}[a-z0-9])$"
    )

    /**
     * Validates that a WebAuthn Relying Party ID is a clean domain/host identifier with no
     * scheme, path, port, userinfo, whitespace, or control characters.
     */
    fun isValidWebAuthnRpId(rpId: String?): Boolean {
        val clean = rpId?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (clean.isEmpty() || clean.length > 253) return false
        return VALID_RP_ID_REGEX.matches(clean)
    }

    /**
     * Ensures the requested WebAuthn rpId is non-blank and matches the stored passkey's rpId
     * (case-insensitive) before signing an assertion.
     */
    fun isPasskeyRpIdAuthorized(
        requestedRpId: String?,
        storedRpId: String
    ): Boolean {
        val cleanRequested = requestedRpId?.trim().orEmpty()
        val cleanStored = storedRpId.trim()
        if (cleanRequested.isEmpty() || cleanStored.isEmpty()) return false
        if (!isValidWebAuthnRpId(cleanRequested)) return false
        return cleanRequested.equals(cleanStored, ignoreCase = true)
    }

    /**
     * Enforces Android 14+ CredentialManager caller and origin binding for WebAuthn passkeys:
     * - Rejects self-package requests and malformed rpIds.
     * - Allows `clientDataHash` / web origin ONLY when the OS confirmed `isOriginPopulated == true`
     *   (CREDENTIAL_MANAGER_SET_ORIGIN) AND the caller is in [AutofillMatcher.TRUSTED_BROWSER_PACKAGES].
     * - For native app callers (`isOriginPopulated == false`), strictly rejects any supplied
     *   `clientDataHash` and requires a valid APK signing certificate (`android:apk-key-hash:...`),
     *   never falling back to `"https://$rpId"`.
     */
    fun validateAndResolveWebAuthnOrigin(
        callingPackageName: String?,
        ownPackageName: String,
        isOriginPopulated: Boolean,
        rpId: String?,
        clientDataHash: ByteArray?,
        signingCertBytes: ByteArray?
    ): String {
        val cleanPkg = callingPackageName?.trim().orEmpty()
        if (cleanPkg.isEmpty() || cleanPkg == ownPackageName) {
            throw SecurityException(tr("Unauthorized passkey caller"))
        }
        if (!isValidWebAuthnRpId(rpId)) {
            throw SecurityException(tr("Invalid WebAuthn rpId"))
        }
        val normalizedRpId = rpId!!.trim().lowercase(Locale.ROOT)

        if (clientDataHash != null || isOriginPopulated) {
            if (!isOriginPopulated) {
                throw SecurityException(tr("Unprivileged caller cannot supply clientDataHash"))
            }
            if (cleanPkg !in AutofillMatcher.TRUSTED_BROWSER_PACKAGES) {
                throw SecurityException(tr("Untrusted browser cannot supply web origin or clientDataHash"))
            }
            return "https://$normalizedRpId"
        }

        if (signingCertBytes == null || signingCertBytes.isEmpty()) {
            throw SecurityException(tr("Unable to verify calling app signing certificate"))
        }
        return WebAuthnCrypto.computeAndroidApkOrigin(signingCertBytes)
    }
}

/**
 * Overlay authentication activity invoked by Android 14+ CredentialManager when creating
 * or signing in with an PasswordManager Passkey or Saved Password. Enforces FLAG_SECURE and
 * BIOMETRIC_STRONG / Master Password verification before generating or decrypting credentials.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class PasskeyAuthActivity : FragmentActivity() {

    companion object {
        const val ACTION_CREATE_PASSKEY = "com.kam.kampm.passkey.CREATE_PASSKEY"
        const val ACTION_GET_PASSKEY = "com.kam.kampm.passkey.GET_PASSKEY"
        const val ACTION_CREATE_PASSWORD = "com.kam.kampm.passkey.CREATE_PASSWORD"
        const val ACTION_GET_PASSWORD = "com.kam.kampm.passkey.GET_PASSWORD"
        const val EXTRA_PASSKEY_ID = "com.kam.kampm.passkey.PASSKEY_ID"
        const val EXTRA_PASSWORD_ENTRY_ID = "com.kam.kampm.passkey.PASSWORD_ENTRY_ID"
    }

    private val masterPasswordManager by lazy { MasterPasswordManager.getInstance(this) }
    private val cryptoManager by lazy { CryptoManager.shared }
    private val database by lazy { AppDatabase.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowSecurityHelper.applyOverlayProtection(this)

        if (WindowSecurityHelper.shouldProtectWindow(
                isScreenSecurityEnabled = masterPasswordManager.isScreenSecurityEnabled(),
                isProtectLockScreenEnabled = masterPasswordManager.isProtectLockScreenEnabled(),
                isLockOrAuthScreen = true
            )
        ) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }

        val action = intent.action
        val isPasswordFlow = action == ACTION_GET_PASSWORD || action == ACTION_CREATE_PASSWORD ||
            PendingIntentHandler.retrieveProviderCreateCredentialRequest(intent)?.callingRequest is CreatePasswordRequest
        val isCreateFlow = action == ACTION_CREATE_PASSKEY || action == ACTION_CREATE_PASSWORD ||
            PendingIntentHandler.retrieveProviderCreateCredentialRequest(intent) != null

        val passkeyId = intent.getIntExtra(EXTRA_PASSKEY_ID, -1)
        val passwordEntryId = intent.getIntExtra(EXTRA_PASSWORD_ENTRY_ID, -1)

        setContent {
            PasswordManagerTheme {
                CredentialAuthSheet(
                    isCreateFlow = isCreateFlow,
                    isPasswordFlow = isPasswordFlow,
                    onAuthenticated = {
                        lifecycleScope.launch {
                            when {
                                isPasswordFlow && isCreateFlow -> handleCreatePassword()
                                isPasswordFlow && !isCreateFlow -> handleGetPassword(passwordEntryId)
                                isCreateFlow -> handleCreatePasskey()
                                else -> handleGetPasskey(passkeyId)
                            }
                        }
                    },
                    onCancel = {
                        finishWithCancellation(isCreateFlow)
                    }
                )
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun CredentialAuthSheet(
        isCreateFlow: Boolean,
        isPasswordFlow: Boolean,
        onAuthenticated: () -> Unit,
        onCancel: () -> Unit
    ) {
        var showPasswordPrompt by remember { mutableStateOf(false) }
        var masterPasswordInput by remember { mutableStateOf("") }
        var masterPasswordVisible by remember { mutableStateOf(false) }
        var isVerifying by remember { mutableStateOf(false) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        val isKeyFileEnabled = remember { masterPasswordManager.isKeyFileEnabled() }

        val keyFileLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri == null || isVerifying) return@rememberLauncherForActivityResult
            isVerifying = true
            errorMessage = null
            lifecycleScope.launch {
                val verifyResult = masterPasswordManager.verifyKeyFileUri(contentResolver, uri)
                isVerifying = false
                when (verifyResult) {
                    is MasterPasswordManager.KeyFileVerifyResult.Success -> {
                        masterPasswordInput = ""
                        onAuthenticated()
                    }
                    is MasterPasswordManager.KeyFileVerifyResult.Error -> {
                        errorMessage = verifyResult.message
                    }
                }
            }
        }

        val promptTitle = when {
            isPasswordFlow && isCreateFlow -> tr("Save Password to PasswordManager")
            isPasswordFlow -> tr("Sign in with PasswordManager")
            isCreateFlow -> tr("Create PasswordManager Passkey")
            else -> tr("Sign in with PasswordManager Passkey")
        }

        val promptSubtitle = when {
            isPasswordFlow && isCreateFlow -> tr("Verify your identity to save this password")
            isPasswordFlow -> tr("Verify your identity to fill saved password")
            else -> tr("Verify your identity to authorize PasswordManager Passkey")
        }

        LaunchedEffect(Unit) {
            val biometricAvailable = BiometricManager.from(this@PasskeyAuthActivity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
            if (masterPasswordManager.isBiometricEnabled() && biometricAvailable) {
                promptBiometric(
                    title = promptTitle,
                    subtitle = promptSubtitle,
                    onSuccess = onAuthenticated,
                    onUsePassword = { showPasswordPrompt = true },
                    onCancel = onCancel,
                    onError = { err ->
                        errorMessage = err
                        showPasswordPrompt = true
                    }
                )
            } else {
                showPasswordPrompt = true
            }
        }

        if (showPasswordPrompt) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = onCancel,
                sheetState = sheetState,
                scrimColor = Color.Transparent,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPasswordFlow) Icons.Default.Key else Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = promptTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr("PasswordManager"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onCancel, enabled = !isVerifying) {
                            Icon(Icons.Default.Close, contentDescription = tr("Close"))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = promptSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = masterPasswordInput,
                        onValueChange = {
                            masterPasswordInput = it
                            errorMessage = null
                        },
                        label = { Text(tr("Master Password")) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { masterPasswordVisible = !masterPasswordVisible }) {
                                Icon(
                                    imageVector = if (masterPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (masterPasswordVisible) tr("Hide password") else tr("Show password")
                                )
                            }
                        },
                        visualTransformation = if (masterPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        isError = errorMessage != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isKeyFileEnabled) {
                            TextButton(
                                onClick = { keyFileLauncher.launch(arrayOf("*/*")) },
                                enabled = !isVerifying
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Key File"))
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onCancel, enabled = !isVerifying) {
                                Text(tr("Cancel"))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (isVerifying) return@Button
                                    val input = masterPasswordInput
                                    isVerifying = true
                                    errorMessage = null
                                    lifecycleScope.launch {
                                        val lockoutSec = masterPasswordManager.getRemainingLockoutSeconds()
                                        if (lockoutSec > 0L) {
                                            isVerifying = false
                                            errorMessage = "Too many attempts. Try again in ${lockoutSec}s."
                                            return@launch
                                        }
                                        val valid = withContext(Dispatchers.Default) {
                                            masterPasswordManager.verifyMasterPassword(input)
                                        }
                                        isVerifying = false
                                        if (valid) {
                                            masterPasswordInput = ""
                                            onAuthenticated()
                                        } else {
                                            val remaining = masterPasswordManager.getRemainingLockoutSeconds()
                                            errorMessage = if (remaining > 0L) {
                                                "Too many attempts. Try again in ${remaining}s."
                                            } else {
                                                tr("Incorrect master password")
                                            }
                                        }
                                    }
                                },
                                enabled = !isVerifying && masterPasswordInput.isNotBlank(),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Text(
                                    when {
                                        isVerifying -> tr("Verifying...")
                                        isPasswordFlow && isCreateFlow -> tr("Save Password")
                                        isPasswordFlow -> tr("Sign In")
                                        isCreateFlow -> tr("Create Passkey")
                                        else -> tr("Sign In")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun handleCreatePassword() {
        val providerRequest = PendingIntentHandler.retrieveProviderCreateCredentialRequest(intent)
        val createRequest = providerRequest?.callingRequest as? CreatePasswordRequest
        if (providerRequest == null || createRequest == null) {
            finishWithCreateError(tr("Missing password creation request"))
            return
        }

        try {
            withContext(Dispatchers.IO) {
                val targetPackage = providerRequest.callingAppInfo.packageName
                if (targetPackage == this@PasskeyAuthActivity.packageName) {
                    throw SecurityException(tr("Cannot save credentials from PasswordManager itself"))
                }
                val vaultPrefs = VaultPreferencesManager.getInstance(this@PasskeyAuthActivity)
                if (vaultPrefs.isAutofillSaveExcepted(null, targetPackage)) {
                    throw SecurityException(tr("Saving passwords is excluded for this app"))
                }
                val appLabel = AutofillMatcher.resolveAppLabel(this@PasskeyAuthActivity, targetPackage)
                val title = AutofillMatcher.deriveDefaultTitle(
                    webDomain = null,
                    packageName = targetPackage,
                    appLabel = appLabel
                )
                val (encrypted, iv) = cryptoManager.encrypt(createRequest.password)
                val now = System.currentTimeMillis()

                val activePasswords = database.securePasswordDao().getActivePasswordsList()
                val matches = AutofillMatcher.findMatches(activePasswords, null, targetPackage)
                val existing = matches.firstOrNull { it.username.equals(createRequest.id, ignoreCase = true) }

                if (existing != null) {
                    database.securePasswordDao().updatePassword(
                        existing.copy(
                            encryptedPassword = encrypted,
                            iv = iv,
                            updatedAt = now
                        )
                    )
                } else {
                    database.securePasswordDao().insertPassword(
                        PasswordEntry(
                            title = title,
                            username = createRequest.id,
                            encryptedPassword = encrypted,
                            iv = iv,
                            url = "androidapp://$targetPackage",
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }

            val replyIntent = Intent()
            PendingIntentHandler.setCreateCredentialResponse(replyIntent, CreatePasswordResponse())
            setResult(Activity.RESULT_OK, replyIntent)
            finish()
        } catch (e: Exception) {
            finishWithCreateError(e.message ?: tr("Failed to save password"))
        }
    }

    private suspend fun handleGetPassword(passwordEntryId: Int) {
        val providerRequest = PendingIntentHandler.retrieveProviderGetCredentialRequest(intent)
        if (providerRequest == null || passwordEntryId <= 0) {
            finishWithGetError(tr("Missing selected password entry"))
            return
        }

        try {
            val entry = withContext(Dispatchers.IO) {
                database.securePasswordDao().getActivePasswordByIdSync(passwordEntryId)
            } ?: throw IllegalStateException(tr("Selected password is no longer available"))

            val callingApp = providerRequest.callingAppInfo
            if (callingApp.packageName == this@PasskeyAuthActivity.packageName ||
                !CredentialRequestValidator.isPasswordCallerAuthorized(
                    entry = entry,
                    callingPackageName = callingApp.packageName,
                    isOriginPopulated = callingApp.isOriginPopulated()
                )
            ) {
                throw SecurityException(tr("Selected password does not match requesting app"))
            }

            val decryptedPassword = withContext(Dispatchers.Default) {
                cryptoManager.decrypt(entry.encryptedPassword, entry.iv)
            }

            // Copy 6-digit 2FA TOTP code automatically if configured
            AutofillTotpNotifier.copyTotpIfConfigured(
                context = applicationContext,
                entry = entry,
                cryptoManager = cryptoManager
            )

            val replyIntent = Intent()
            PendingIntentHandler.setGetCredentialResponse(
                replyIntent,
                GetCredentialResponse(PasswordCredential(entry.username, decryptedPassword))
            )
            setResult(Activity.RESULT_OK, replyIntent)
            finish()
        } catch (e: Exception) {
            finishWithGetError(e.message ?: tr("Failed to retrieve saved password"))
        }
    }

    private suspend fun handleCreatePasskey() {
        val providerRequest = PendingIntentHandler.retrieveProviderCreateCredentialRequest(intent)
        val createRequest = providerRequest?.callingRequest as? CreatePublicKeyCredentialRequest
        if (providerRequest == null || createRequest == null) {
            finishWithCreateError(tr("Missing passkey creation request"))
            return
        }

        try {
            val registrationJson = withContext(Dispatchers.Default) {
                val requestObj = JsonParser.parseString(createRequest.requestJson).asJsonObject
                val rpObj = requestObj.getAsJsonObject("rp")
                val userObj = requestObj.getAsJsonObject("user")

                val rpId = rpObj?.getStringOrNull("id")?.trim()
                    ?: throw IllegalArgumentException(tr("Missing rp.id in WebAuthn request"))
                val origin = resolveOrigin(providerRequest.callingAppInfo, rpId, createRequest.clientDataHash)
                val rpName = rpObj.getStringOrNull("name")?.trim().orEmpty().ifBlank { rpId }
                val userId = userObj?.getStringOrNull("id")?.trim()
                    ?: throw IllegalArgumentException(tr("Missing user.id in WebAuthn request"))
                val userName = userObj.getStringOrNull("name")?.trim().orEmpty()
                val userDisplayName = userObj.getStringOrNull("displayName")?.trim().orEmpty()
                val challenge = requestObj.getStringOrNull("challenge")?.trim()
                    ?: throw IllegalArgumentException(tr("Missing challenge in WebAuthn request"))

                val generated = WebAuthnCrypto.generatePasskeyKeyPair()
                val (encryptedKey, iv) = cryptoManager.encrypt(generated.pkcs8PrivateKeyBase64)

                val responseJson = WebAuthnCrypto.createRegistrationResponseJson(
                    generated = generated,
                    rpId = rpId,
                    challengeBase64Url = challenge,
                    origin = origin,
                    packageName = providerRequest.callingAppInfo.packageName,
                    providedClientDataHash = createRequest.clientDataHash
                )

                val now = System.currentTimeMillis()
                val entry = PasskeyEntry(
                    credentialId = generated.credentialIdBase64Url,
                    rpId = rpId,
                    rpName = rpName,
                    userHandle = userId,
                    userName = userName,
                    userDisplayName = userDisplayName,
                    encryptedPrivateKey = encryptedKey,
                    privateKeyIv = iv,
                    publicKeyCose = generated.cosePublicKeyBase64Url,
                    signCount = 0L,
                    createdAt = now,
                    lastUsedAt = now
                )
                database.securePasskeyDao().insertPasskey(entry)
                responseJson
            }

            val replyIntent = Intent()
            PendingIntentHandler.setCreateCredentialResponse(
                replyIntent,
                CreatePublicKeyCredentialResponse(registrationJson)
            )
            setResult(Activity.RESULT_OK, replyIntent)
            finish()
        } catch (e: Exception) {
            finishWithCreateError(e.message ?: tr("Failed to create passkey"))
        }
    }

    private suspend fun handleGetPasskey(passkeyId: Int) {
        val providerRequest = PendingIntentHandler.retrieveProviderGetCredentialRequest(intent)
        val getOption = providerRequest?.credentialOptions
            ?.filterIsInstance<GetPublicKeyCredentialOption>()
            ?.firstOrNull()

        if (providerRequest == null || getOption == null || passkeyId <= 0) {
            finishWithGetError(tr("Missing passkey sign-in request"))
            return
        }

        try {
            val assertionJson = withContext(Dispatchers.Default) {
                val entry = database.securePasskeyDao().getPasskeyByIdSync(passkeyId)
                    ?.takeIf { !it.isDeleted }
                    ?: throw IllegalStateException(tr("Selected passkey is no longer available"))

                val requestObj = JsonParser.parseString(getOption.requestJson).asJsonObject
                val requestedRpId = requestObj.getStringOrNull("rpId")?.trim()
                if (!CredentialRequestValidator.isPasskeyRpIdAuthorized(requestedRpId, entry.rpId)) {
                    throw SecurityException(tr("Passkey relying party mismatch"))
                }
                val rpId = entry.rpId.trim()
                val challenge = requestObj.getStringOrNull("challenge")?.trim()
                    ?: throw IllegalArgumentException(tr("Missing challenge in WebAuthn request"))

                val pkcs8PrivateKey = cryptoManager.decrypt(entry.encryptedPrivateKey, entry.privateKeyIv)
                val nextSignCount = entry.signCount + 1L
                val origin = resolveOrigin(providerRequest.callingAppInfo, rpId, getOption.clientDataHash)

                val responseJson = WebAuthnCrypto.createAssertionResponseJson(
                    credentialIdBase64Url = entry.credentialId,
                    userHandleBase64Url = entry.userHandle,
                    pkcs8PrivateKeyBase64 = pkcs8PrivateKey,
                    rpId = rpId,
                    signCount = nextSignCount,
                    challengeBase64Url = challenge,
                    origin = origin,
                    packageName = providerRequest.callingAppInfo.packageName,
                    providedClientDataHash = getOption.clientDataHash
                )

                database.securePasskeyDao().recordPasskeyUsage(entry.id)
                responseJson
            }

            val replyIntent = Intent()
            PendingIntentHandler.setGetCredentialResponse(
                replyIntent,
                GetCredentialResponse(PublicKeyCredential(assertionJson))
            )
            setResult(Activity.RESULT_OK, replyIntent)
            finish()
        } catch (e: Exception) {
            finishWithGetError(e.message ?: tr("Failed to sign in with passkey"))
        }
    }

    private fun resolveOrigin(
        callingAppInfo: CallingAppInfo,
        rpId: String,
        clientDataHash: ByteArray?
    ): String {
        val signingInfo = callingAppInfo.signingInfo
        val signers = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory ?: signingInfo.apkContentsSigners
        }
        val firstCert = signers?.firstOrNull()?.toByteArray()
        return CredentialRequestValidator.validateAndResolveWebAuthnOrigin(
            callingPackageName = callingAppInfo.packageName,
            ownPackageName = packageName,
            isOriginPopulated = callingAppInfo.isOriginPopulated(),
            rpId = rpId,
            clientDataHash = clientDataHash,
            signingCertBytes = firstCert
        )
    }

    private fun promptBiometric(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onUsePassword: () -> Unit,
        onCancel: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onUsePassword()
                    BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED -> onCancel()
                    else -> onError(errString.toString())
                }
            }
        })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(tr("Use Password"))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setConfirmationRequired(false)
            .build()

        prompt.authenticate(promptInfo)
    }

    private fun finishWithCancellation(isCreateFlow: Boolean) {
        val replyIntent = Intent()
        if (isCreateFlow) {
            PendingIntentHandler.setCreateCredentialException(
                replyIntent,
                CreateCredentialCancellationException(tr("User cancelled credential creation"))
            )
        } else {
            PendingIntentHandler.setGetCredentialException(
                replyIntent,
                GetCredentialCancellationException(tr("User cancelled sign-in"))
            )
        }
        setResult(Activity.RESULT_OK, replyIntent)
        finish()
    }

    private fun finishWithCreateError(message: String) {
        val replyIntent = Intent()
        PendingIntentHandler.setCreateCredentialException(
            replyIntent,
            CreateCredentialUnknownException(message)
        )
        setResult(Activity.RESULT_OK, replyIntent)
        finish()
    }

    private fun finishWithGetError(message: String) {
        val replyIntent = Intent()
        PendingIntentHandler.setGetCredentialException(
            replyIntent,
            GetCredentialUnknownException(message)
        )
        setResult(Activity.RESULT_OK, replyIntent)
        finish()
    }

    private fun JsonObject.getStringOrNull(key: String): String? {
        val el = get(key) ?: return null
        if (el.isJsonNull || !el.isJsonPrimitive) return null
        return try {
            el.asString
        } catch (_: Exception) {
            null
        }
    }
}
