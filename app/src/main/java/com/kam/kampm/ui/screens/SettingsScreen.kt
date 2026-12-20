package com.kam.kampm.ui.screens

import com.kam.kampm.i18n.tr

import android.content.Intent
import android.net.Uri
import com.kam.kampm.MainActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.kam.kampm.ui.components.bounceClick
import com.kam.kampm.ui.components.pressScale
import android.os.Build
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kam.kampm.data.AppThemeMode
import com.kam.kampm.data.ReleaseChangelogCatalog
import com.kam.kampm.data.VaultPreferencesManager
import com.kam.kampm.security.ClipboardHelper
import com.kam.kampm.ui.components.AdaptiveCenteredBox
import com.kam.kampm.ui.components.SettingsGroupDivider
import com.kam.kampm.ui.components.SettingsNavigationRow
import com.kam.kampm.ui.components.SettingsSectionGroup
import com.kam.kampm.ui.components.SettingsSectionHeader
import com.kam.kampm.ui.components.SettingsSwitchRow
import com.kam.kampm.ui.components.WhatsNewBottomSheet
import com.kam.kampm.ui.theme.semanticColors
import com.kam.kampm.ui.theme.DangerRed
import com.kam.kampm.ui.theme.SecurityGreen
import com.kam.kampm.ui.theme.WarningAmber
import com.kam.kampm.ui.viewmodels.ApiKeyViewModel
import com.kam.kampm.ui.viewmodels.AuthViewModel
import com.kam.kampm.ui.viewmodels.CategoryViewModel
import com.kam.kampm.ui.viewmodels.PasskeyViewModel
import com.kam.kampm.ui.viewmodels.PasswordViewModel
import com.kam.kampm.ui.viewmodels.VaultImportResult
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    authViewModel: AuthViewModel,
    passwordViewModel: PasswordViewModel,
    apiKeyViewModel: ApiKeyViewModel? = null,
    categoryViewModel: CategoryViewModel,
    passkeyViewModel: PasskeyViewModel? = null,
    canUseBiometric: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToManageCategories: () -> Unit,
    onNavigateToTrash: () -> Unit = {}
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val deletedPasswordCount by passwordViewModel.deletedPasswordCount.collectAsStateWithLifecycle()
    val deletedApiKeyCount by (apiKeyViewModel?.deletedApiKeyCount ?: remember { kotlinx.coroutines.flow.MutableStateFlow(0) }).collectAsStateWithLifecycle()
    val deletedPasskeyCount by (passkeyViewModel?.deletedPasskeyCount ?: remember { kotlinx.coroutines.flow.MutableStateFlow(0) }).collectAsStateWithLifecycle()
    val totalDeletedCount = deletedPasswordCount + deletedApiKeyCount + deletedPasskeyCount
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val vaultPrefs = remember(context) { VaultPreferencesManager.getInstance(context) }
    val swipeToDeleteEnabled by vaultPrefs.swipeToDeleteEnabled.collectAsStateWithLifecycle()
    val autofillSavePromptEnabled by vaultPrefs.autofillSavePromptEnabled.collectAsStateWithLifecycle()
    val autofillSaveExceptions by vaultPrefs.autofillSaveExceptions.collectAsStateWithLifecycle()
    val trustedAutofillAppLinks by vaultPrefs.trustedAutofillAppLinks.collectAsStateWithLifecycle()
    val allPasswordsForTrustLabels by passwordViewModel.passwords.collectAsStateWithLifecycle()
    val themeMode by vaultPrefs.themeMode.collectAsStateWithLifecycle()
    val dynamicColorEnabled by vaultPrefs.dynamicColorEnabled.collectAsStateWithLifecycle()
    val startupSplashEnabled by vaultPrefs.startupSplashEnabled.collectAsStateWithLifecycle()
    val appLanguage by vaultPrefs.appLanguage.collectAsStateWithLifecycle()
    var showWhatsNewSheet by remember { mutableStateOf(false) }

    fun checkPasskeyProviderEnabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                val cm = context.getSystemService(android.credentials.CredentialManager::class.java)
                val component = android.content.ComponentName(
                    context,
                    com.kam.kampm.passkey.KampmCredentialProviderService::class.java
                )
                cm != null && cm.isEnabledCredentialProviderService(component)
            } catch (_: Exception) {
                false
            }
        } else false
    }

    var isAutofillEnabled by remember { mutableStateOf(false) }
    var isPasskeyProviderEnabled by remember { mutableStateOf(false) }

    fun refreshSystemProviderStatus() {
        scope.launch {
            val (autofillActive, passkeyActive) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val autofill = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        val am = context.getSystemService(android.view.autofill.AutofillManager::class.java)
                        am != null && am.isAutofillSupported && am.hasEnabledAutofillServices()
                    } catch (_: Exception) {
                        false
                    }
                } else false
                autofill to checkPasskeyProviderEnabled()
            }
            isAutofillEnabled = autofillActive
            isPasskeyProviderEnabled = passkeyActive
        }
    }

    LaunchedEffect(Unit) {
        refreshSystemProviderStatus()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSystemProviderStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(authState.error) {
        authState.error?.let {
            snackbarHostState.showSnackbar(it)
            authViewModel.clearError()
        }
    }

    var showChangePassword by rememberSaveable { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var currentPasswordVisible by remember { mutableStateOf(false) }
    var newPasswordVisible by remember { mutableStateOf(false) }

    val isBiometricEnabled = authState.isBiometricEnabled

    // Backup states (kept in memory only — never serialized to instance state Bundle)
    var showSetBackupPasswordDialog by remember { mutableStateOf(false) }
    var pendingExportPassword by remember { mutableStateOf("") }
    var pendingIncludeSettings by remember { mutableStateOf(true) }
    var isBackupInProgress by remember { mutableStateOf(false) }
    var showSaveExceptionsDialog by remember { mutableStateOf(false) }
    var showTrustedAppsDialog by remember { mutableStateOf(false) }

    // Printable PDF Emergency Backup states (#31)
    var showPdfExportDialog by remember { mutableStateOf(false) }
    var pendingPdfOptions by remember { mutableStateOf<com.kam.kampm.security.PdfExportOptions?>(null) }
    var isPdfExportInProgress by remember { mutableStateOf(false) }
    var showPdfPostExportDialog by remember { mutableStateOf(false) }

    // Direct KeePass .kdbx import states (#30)
    var pendingKdbxUri by remember { mutableStateOf<Uri?>(null) }
    var pendingKdbxFileName by remember { mutableStateOf<String?>(null) }
    var isKdbxImporting by remember { mutableStateOf(false) }
    var kdbxImportError by remember { mutableStateOf<String?>(null) }

    var backupPasswordToEnter by remember { mutableStateOf("") }
    var backupPasswordToEnterVisible by remember { mutableStateOf(false) }
    var showEnterBackupPasswordDialog by remember { mutableStateOf(false) }
    var importUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val importUri = remember(importUriString) { importUriString?.let { android.net.Uri.parse(it) } }

    // Recovery Key states (kept in memory only)
    var showViewKeyPasswordDialog by remember { mutableStateOf(false) }
    var showRecoveryKeyDialog by remember { mutableStateOf(false) }
    var decryptedRecoveryKey by remember { mutableStateOf("") }

    // Third-party vault import feedback dialog state
    var isVaultImportInProgress by remember { mutableStateOf(false) }
    var vaultImportAlertTitle by remember { mutableStateOf<String?>(null) }
    var vaultImportAlertMessage by remember { mutableStateOf<String?>(null) }
    var pendingCleanupImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCleanupImportName by remember { mutableStateOf<String?>(null) }
    var pendingCleanupSupportsDelete by remember { mutableStateOf(false) }

    var showKeyFileDialog by remember { mutableStateOf(false) }

    fun handleVaultImportSuccess(uri: Uri, result: VaultImportResult.Success) {
        val credLabel = if (result.count == 1) "credential" else "credentials"
        val pkLabel = if (result.passkeyCount == 1) "passkey" else "passkeys"
        val baseSummary = when {
            result.count > 0 && result.passkeyCount > 0 ->
                "Successfully imported ${result.count} $credLabel and ${result.passkeyCount} $pkLabel"
            result.passkeyCount > 0 ->
                "Successfully imported ${result.passkeyCount} $pkLabel"
            result.count == 0 && result.skippedPasskeyCount > 0 -> {
                val skipLabel = if (result.skippedPasskeyCount == 1) tr("passkey is") else tr("passkeys are")
                "All ${result.skippedPasskeyCount} $skipLabel already in your vault"
            }
            else ->
                "Successfully imported ${result.count} $credLabel"
        }
        val summary = if (result.unsupportedPasskeyCount > 0) {
            "$baseSummary (${result.unsupportedPasskeyCount} non-ES256 passkey skipped)"
        } else {
            baseSummary
        }
        scope.launch {
            snackbarHostState.showSnackbar(summary)
        }
        // Only prompt to delete unencrypted plaintext files (never nag for encrypted .kdbx vaults)
        if (!result.isEncryptedSource) {
            scope.launch {
                val (fileName, canDelete) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    inspectImportedDocumentForDeletion(context, uri)
                }
                pendingCleanupImportUri = uri
                pendingCleanupImportName = fileName
                pendingCleanupSupportsDelete = canDelete
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val options = pendingPdfOptions
        pendingPdfOptions = null
        if (uri != null && options != null && authState.isAuthenticated) {
            isPdfExportInProgress = true
            passwordViewModel.exportEmergencyPdf(
                uri = uri,
                options = options,
                onSuccess = {
                    isPdfExportInProgress = false
                    showPdfPostExportDialog = true
                },
                onError = { err ->
                    isPdfExportInProgress = false
                    scope.launch {
                        snackbarHostState.showSnackbar(tr("PDF export failed: $err"))
                    }
                }
            )
        }
    }

    val vaultImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {}

            isVaultImportInProgress = true
            passwordViewModel.importVaultFile(uri = uri) { result ->
                isVaultImportInProgress = false
                when (result) {
                    is VaultImportResult.Success -> handleVaultImportSuccess(uri, result)
                    is VaultImportResult.NeedsKdbxCredentials -> {
                        pendingKdbxUri = result.uri
                        pendingKdbxFileName = result.fileName
                        kdbxImportError = null
                    }
                    is VaultImportResult.EncryptedExport -> {
                        vaultImportAlertTitle = tr("Encrypted Export Detected")
                        vaultImportAlertMessage = result.message
                    }
                    is VaultImportResult.Empty -> {
                        vaultImportAlertTitle = tr("No Credentials Imported")
                        vaultImportAlertMessage = result.message
                    }
                    is VaultImportResult.Error -> {
                        vaultImportAlertTitle = tr("Import Failed")
                        vaultImportAlertMessage = result.message
                    }
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pwd = pendingExportPassword
        pendingExportPassword = ""
        if (uri != null && pwd.isNotEmpty()) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { /* Some providers don't support persistable permissions — that's OK */ }

            isBackupInProgress = true
            passwordViewModel.exportBackup(
                uri = uri,
                password = pwd,
                includeAppSettings = pendingIncludeSettings,
                onSuccess = {
                    isBackupInProgress = false
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (pendingIncludeSettings) tr("Backup & app settings exported") else tr("Backup exported successfully")
                        )
                    }
                },
                onError = { error ->
                    isBackupInProgress = false
                    scope.launch {
                        snackbarHostState.showSnackbar(tr("Export failed: $error"))
                    }
                }
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { /* Some providers don't support persistable permissions — that's OK */ }
            importUriString = uri.toString()
            backupPasswordToEnter = ""
            backupPasswordToEnterVisible = false
            showEnterBackupPasswordDialog = true
        }
    }

    // Set Backup Password Dialog (for export)
    if (showSetBackupPasswordDialog) {
        SetBackupPasswordDialog(
            authViewModel = authViewModel,
            isBackupInProgress = isBackupInProgress,
            onDismiss = { showSetBackupPasswordDialog = false },
            onConfirmedForExport = { exportPassword, includeSettings ->
                pendingExportPassword = exportPassword
                pendingIncludeSettings = includeSettings
                showSetBackupPasswordDialog = false
                MainActivity.setExpectingExternalActivity(true)
                exportLauncher.launch("passwordmanager_backup.bin")
            }
        )
    }

    if (showSaveExceptionsDialog) {
        SavePromptExceptionsDialog(
            exceptions = autofillSaveExceptions,
            onAddException = { raw -> vaultPrefs.addAutofillSaveException(raw) },
            onRemoveException = { origin -> vaultPrefs.removeAutofillSaveException(origin) },
            onDismiss = { showSaveExceptionsDialog = false }
        )
    }

    if (showTrustedAppsDialog) {
        val entryTitlesById = remember(allPasswordsForTrustLabels) {
            allPasswordsForTrustLabels.associate { it.id to it.title }
        }
        TrustedAutofillAppsDialog(
            trustedLinks = trustedAutofillAppLinks,
            entryTitlesById = entryTitlesById,
            onRemoveLink = { linkKey -> vaultPrefs.removeTrustedAutofillAppLink(linkKey) },
            onDismiss = { showTrustedAppsDialog = false }
        )
    }

    val activeKdbxUri = pendingKdbxUri
    if (activeKdbxUri != null) {
        KdbxImportDialog(
            fileName = pendingKdbxFileName,
            isImporting = isKdbxImporting,
            errorMessage = kdbxImportError,
            onClearError = { kdbxImportError = null },
            onDismiss = {
                pendingKdbxUri = null
                pendingKdbxFileName = null
                kdbxImportError = null
            },
            onUnlockAndImport = { passwordChars, keyFileUri ->
                isKdbxImporting = true
                kdbxImportError = null
                passwordViewModel.importKdbxFile(
                    uri = activeKdbxUri,
                    passwordChars = passwordChars,
                    keyFileUri = keyFileUri
                ) { result ->
                    isKdbxImporting = false
                    when (result) {
                        is VaultImportResult.Success -> {
                            pendingKdbxUri = null
                            pendingKdbxFileName = null
                            kdbxImportError = null
                            handleVaultImportSuccess(activeKdbxUri, result)
                        }
                        is VaultImportResult.Empty -> {
                            pendingKdbxUri = null
                            pendingKdbxFileName = null
                            vaultImportAlertTitle = tr("No Credentials Imported")
                            vaultImportAlertMessage = result.message
                        }
                        is VaultImportResult.Error -> {
                            kdbxImportError = result.message
                        }
                        is VaultImportResult.EncryptedExport -> {
                            kdbxImportError = result.message
                        }
                        is VaultImportResult.NeedsKdbxCredentials -> {
                            kdbxImportError = tr("Please enter the KeePass master password or attach a key file.")
                        }
                    }
                }
            }
        )
    }

    if (showPdfExportDialog) {
        EmergencyPdfExportDialog(
            authViewModel = authViewModel,
            canUseBiometric = canUseBiometric,
            isBiometricEnabled = isBiometricEnabled,
            isKeyFileEnabled = authState.isKeyFileEnabled,
            isExporting = isPdfExportInProgress,
            onDismiss = { showPdfExportDialog = false },
            onConfirmedForPdfExport = { options ->
                pendingPdfOptions = options
                showPdfExportDialog = false
                val dateSuffix = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
                    .format(java.util.Date())
                MainActivity.setExpectingExternalActivity(true)
                pdfExportLauncher.launch("kampm_emergency_backup_$dateSuffix.pdf")
            }
        )
    }

    if (showPdfPostExportDialog) {
        EmergencyPdfPostExportDialog(
            onDismiss = { showPdfPostExportDialog = false }
        )
    }

    // Enter Backup Password Dialog (for import)
    if (showEnterBackupPasswordDialog) {
        AlertDialog(
            onDismissRequest = { if (!isBackupInProgress) showEnterBackupPasswordDialog = false },
            title = { Text(tr("Enter Backup Password")) },
            text = {
                Column {
                    Text(
                        text = tr("Enter the password that was used to encrypt this backup file to restore your database."),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = backupPasswordToEnter,
                        onValueChange = { backupPasswordToEnter = it },
                        label = { Text(tr("Backup Password")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (backupPasswordToEnterVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            IconButton(onClick = { backupPasswordToEnterVisible = !backupPasswordToEnterVisible }) {
                                Icon(
                                    imageVector = if (backupPasswordToEnterVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (backupPasswordToEnterVisible) tr("Hide password") else tr("Show password")
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = importUri
                        if (uri != null && backupPasswordToEnter.isNotEmpty()) {
                            isBackupInProgress = true
                            showEnterBackupPasswordDialog = false
                            val pwd = backupPasswordToEnter
                            backupPasswordToEnter = ""
                            passwordViewModel.importBackup(
                                uri = uri,
                                password = pwd,
                                onSuccess = {
                                    isBackupInProgress = false
                                    importUriString = null
                                    authViewModel.refreshSettingsFromStorage()
                                    apiKeyViewModel?.refreshPreferencesFromStorage()
                                    scope.launch {
                                        snackbarHostState.showSnackbar(tr("Database & settings restored successfully"))
                                    }
                                },
                                onError = { error ->
                                    isBackupInProgress = false
                                    importUriString = null
                                    scope.launch {
                                        snackbarHostState.showSnackbar(tr("Restore failed: $error"))
                                    }
                                }
                            )
                        }
                    },
                    enabled = backupPasswordToEnter.isNotEmpty() && !isBackupInProgress
                ) {
                    Text(tr("Restore"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEnterBackupPasswordDialog = false
                        importUriString = null
                        backupPasswordToEnter = ""
                    },
                    enabled = !isBackupInProgress
                ) {
                    Text(tr("Cancel"))
                }
            }
        )
    }

    val semantic = MaterialTheme.semanticColors
    val topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(tr("Settings"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
                    }
                },
                scrollBehavior = topBarScrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        AdaptiveCenteredBox(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
            maxWidth = 640.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                // Appearance Section (Material 3 Theme & Material You Dynamic Color)
                SettingsSectionHeader(title = tr("Appearance"), icon = Icons.Default.Palette)
                SettingsSectionGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = tr("Theme"),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = tr("Follow device appearance or lock Light / Dark mode"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val modes = AppThemeMode.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = themeMode == mode,
                                    onClick = {
                                        vaultPrefs.setThemeMode(mode)
                                        com.kam.kampm.security.WindowSecurityHelper.applySystemNightMode(context, mode)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = modes.size
                                    )
                                ) {
                                    Text(mode.displayName)
                                }
                            }
                        }
                    }

                    SettingsGroupDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = tr("Language"),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = tr("English is the default. French is available in Settings."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val languages = com.kam.kampm.i18n.AppLanguage.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            languages.forEachIndexed { index, language ->
                                SegmentedButton(
                                    selected = appLanguage == language,
                                    onClick = { vaultPrefs.setAppLanguage(language) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = languages.size
                                    )
                                ) {
                                    Text(language.nativeLabel)
                                }
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsGroupDivider()
                        SettingsSwitchRow(
                            title = tr("Dynamic Color (Material You)"),
                            subtitle = tr("Adapt app accents from your device wallpaper, or turn off for PasswordManager Teal & Obsidian"),
                            checked = dynamicColorEnabled,
                            onCheckedChange = { vaultPrefs.setDynamicColorEnabled(it) }
                        )
                        SettingsGroupDivider()
                        SettingsSwitchRow(
                            title = tr("Startup Splash Screen"),
                            subtitle = tr("Show the themed PasswordManager logo on launch, or turn off for an instant blank launch without splash animation"),
                            checked = startupSplashEnabled,
                            onCheckedChange = { enabled ->
                                vaultPrefs.setStartupSplashEnabled(enabled)
                                com.kam.kampm.security.WindowSecurityHelper.findActivity(context)?.let { act ->
                                    com.kam.kampm.security.WindowSecurityHelper.applyStartupSplashPreference(act, enabled)
                                }
                            }
                        )
                    }
                }

                // Security Section
                SettingsSectionHeader(title = tr("Security"), icon = Icons.Default.Security)

                var timeoutMenuExpanded by remember { mutableStateOf(false) }
                val timeoutOptions = listOf(
                    Pair(tr("Immediately"), 0),
                    Pair(tr("1 Minute"), 1),
                    Pair(tr("5 Minutes"), 5),
                    Pair(tr("10 Minutes"), 10),
                    Pair(tr("Never"), -1)
                )
                val currentTimeoutLabel = timeoutOptions.firstOrNull { it.second == authState.autoLockTimeout }?.first ?: tr("Never")
                val supportsPasskeys = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

                SettingsSectionGroup {
                    if (canUseBiometric) {
                        SettingsSwitchRow(
                            title = tr("Biometric Unlock"),
                            subtitle = tr("Use fingerprint or face to unlock the vault"),
                            checked = isBiometricEnabled,
                            onCheckedChange = { authViewModel.setBiometricEnabled(it) }
                        )
                        SettingsGroupDivider()
                    }

                    SettingsNavigationRow(
                        title = tr("Local Key File Unlock"),
                        subtitle = if (authState.isKeyFileEnabled) {
                            val label = authState.keyFileLabel ?: tr("Configured")
                            tr("Active ($label) — unlock without typing on keyboard")
                        } else {
                            tr("Unlock vault with a local key file (immune to keyloggers)")
                        },
                        badgeText = if (authState.isKeyFileEnabled) tr("Active") else tr("Off"),
                        badgeContainerColor = if (authState.isKeyFileEnabled) semantic.successContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        badgeContentColor = if (authState.isKeyFileEnabled) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = {
                            showKeyFileDialog = true
                        },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    SettingsGroupDivider()

                    // Auto-Lock Timeout row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { timeoutMenuExpanded = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Auto-Lock Timeout"),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = tr("Lock app after backgrounding"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box {
                            TextButton(onClick = { timeoutMenuExpanded = true }) {
                                Text(currentTimeoutLabel)
                            }
                            DropdownMenu(
                                expanded = timeoutMenuExpanded,
                                onDismissRequest = { timeoutMenuExpanded = false }
                            ) {
                                timeoutOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.first) },
                                        trailingIcon = if (option.second == authState.autoLockTimeout) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = tr("Selected"),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            authViewModel.setAutoLockTimeout(option.second)
                                            timeoutMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    SettingsGroupDivider()

                    SettingsSwitchRow(
                        title = tr("Screen Privacy"),
                        subtitle = tr("Block screenshots and hide content in recent apps switcher"),
                        checked = authState.isScreenSecurityEnabled,
                        onCheckedChange = { authViewModel.setScreenSecurity(it) }
                    )

                    AnimatedVisibility(
                        visible = !authState.isScreenSecurityEnabled,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupDivider()
                            SettingsSwitchRow(
                                title = tr("Always Protect Lock Screen"),
                                subtitle = tr("Keep screenshots blocked and Recent Apps hidden on lock, setup, and unlock screens"),
                                checked = authState.isProtectLockScreenEnabled,
                                onCheckedChange = { authViewModel.setProtectLockScreen(it) },
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Autofill Service"),
                        subtitle = if (isAutofillEnabled)
                            tr("Inline keyboard chips, 2-step continuity & 2FA autofill active")
                        else
                            tr("Tap to enable PasswordManager as your device's Autofill Provider"),
                        badgeText = if (isAutofillEnabled) tr("Active") else tr("Disabled"),
                        badgeContainerColor = if (isAutofillEnabled) semantic.successContainer else semantic.warningContainer,
                        badgeContentColor = if (isAutofillEnabled) semantic.onSuccessContainer else semantic.onWarningContainer,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                MainActivity.setExpectingExternalActivity(true)
                                try {
                                    val intent = Intent(android.provider.Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                                        data = android.net.Uri.parse("package:com.kam.kampm")
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                                    } catch (_: Exception) {
                                        MainActivity.setExpectingExternalActivity(false)
                                    }
                                }
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar(tr("Autofill requires Android 8.0 or higher"))
                                }
                            }
                        },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    SettingsGroupDivider()

                    SettingsSwitchRow(
                        title = tr("Prompt to Save New Passwords"),
                        subtitle = tr("Ask to save credentials after sign-in when not already stored in your vault"),
                        checked = autofillSavePromptEnabled,
                        onCheckedChange = { vaultPrefs.setAutofillSavePromptEnabled(it) }
                    )

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Save Prompt Exceptions"),
                        subtitle = if (autofillSaveExceptions.isEmpty()) {
                            tr("Manage sites and apps that never ask to save passwords")
                        } else {
                            val count = autofillSaveExceptions.size
                            "$count excluded ${if (count == 1) "site or app" else "sites or apps"} — tap to manage"
                        },
                        badgeText = if (autofillSaveExceptions.isNotEmpty()) "${autofillSaveExceptions.size}" else null,
                        badgeContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        badgeContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showSaveExceptionsDialog = true },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Trusted Autofill Apps"),
                        subtitle = if (trustedAutofillAppLinks.isEmpty()) {
                            tr("Review and revoke linked native Android apps (Phishing Guard)")
                        } else {
                            val count = trustedAutofillAppLinks.size
                            "$count linked native ${if (count == 1) "app" else "apps"} — tap to manage"
                        },
                        badgeText = if (trustedAutofillAppLinks.isNotEmpty()) "${trustedAutofillAppLinks.size}" else null,
                        badgeContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        badgeContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showTrustedAppsDialog = true },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Passkey Provider"),
                        subtitle = when {
                            !supportsPasskeys -> tr("Upgrade to Android 14+ to enable system-wide offline Passwords & Passkeys")
                            isPasskeyProviderEnabled -> tr("PasswordManager is active as an offline Passwords & Passkeys provider")
                            else -> tr("Tap to enable PasswordManager under Passwords, passkeys & accounts")
                        },
                        badgeText = when {
                            !supportsPasskeys -> tr("Requires Android 14")
                            isPasskeyProviderEnabled -> tr("Active")
                            else -> tr("Disabled")
                        },
                        badgeContainerColor = if (supportsPasskeys && isPasskeyProviderEnabled) semantic.successContainer else semantic.warningContainer,
                        badgeContentColor = if (supportsPasskeys && isPasskeyProviderEnabled) semantic.onSuccessContainer else semantic.onWarningContainer,
                        onClick = {
                            if (supportsPasskeys) {
                                MainActivity.setExpectingExternalActivity(true)
                                if (!com.kam.kampm.security.WindowSecurityHelper.openPasskeyProviderSettings(context)) {
                                    MainActivity.setExpectingExternalActivity(false)
                                }
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar(tr("System Passkey Provider requires Android 14 (API 34) or higher"))
                                }
                            }
                        },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    SettingsGroupDivider()

                    // Expandable Change Master Password row
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsNavigationRow(
                            title = tr("Change Master Password"),
                            subtitle = tr("Update your vault master password"),
                            onClick = { showChangePassword = !showChangePassword },
                            trailing = {
                                Icon(
                                    imageVector = if (showChangePassword) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showChangePassword) tr("Collapse") else tr("Expand"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )

                        if (showChangePassword) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            ) {
                                OutlinedTextField(
                                    value = currentPassword,
                                    onValueChange = { currentPassword = it },
                                    label = { Text(tr("Current Password")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    visualTransformation = if (currentPasswordVisible) VisualTransformation.None
                                    else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        autoCorrectEnabled = false
                                    ),
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            currentPasswordVisible = !currentPasswordVisible
                                        }) {
                                            Icon(
                                                imageVector = if (currentPasswordVisible) Icons.Default.VisibilityOff
                                                else Icons.Default.Visibility,
                                                contentDescription = if (currentPasswordVisible) tr("Hide password") else tr("Show password")
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = newPassword,
                                    onValueChange = { newPassword = it },
                                    label = { Text(tr("New Password")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    visualTransformation = if (newPasswordVisible) VisualTransformation.None
                                    else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        autoCorrectEnabled = false
                                    ),
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            newPasswordVisible = !newPasswordVisible
                                        }) {
                                            Icon(
                                                imageVector = if (newPasswordVisible) Icons.Default.VisibilityOff
                                                else Icons.Default.Visibility,
                                                contentDescription = if (newPasswordVisible) tr("Hide password") else tr("Show password")
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = confirmNewPassword,
                                    onValueChange = { confirmNewPassword = it },
                                    label = { Text(tr("Confirm New Password")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        autoCorrectEnabled = false
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                val changePasswordBtnInteractionSource = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        authViewModel.changeMasterPassword(
                                            currentPassword, newPassword, confirmNewPassword
                                        ) { success ->
                                            if (success) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(tr("Password changed successfully"))
                                                }
                                                currentPassword = ""
                                                newPassword = ""
                                                confirmNewPassword = ""
                                                showChangePassword = false
                                            }
                                        }
                                    },
                                    interactionSource = changePasswordBtnInteractionSource,
                                    modifier = Modifier.fillMaxWidth().pressScale(changePasswordBtnInteractionSource),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !authState.isLoading && currentPassword.isNotBlank() && newPassword.isNotBlank() && confirmNewPassword.isNotBlank()
                                ) {
                                    Text(if (authState.isLoading) tr("Updating...") else tr("Change Password"))
                                }
                            }
                        }
                    }

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Emergency Recovery Key"),
                        subtitle = tr("View or copy your emergency recovery key"),
                        onClick = { showViewKeyPasswordDialog = true },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }

                // General Section
                SettingsSectionHeader(title = tr("General"), icon = Icons.Default.Settings)
                SettingsSectionGroup {
                    SettingsNavigationRow(
                        title = tr("Manage Categories"),
                        subtitle = tr("Create and organize custom folders"),
                        onClick = onNavigateToManageCategories,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Trash"),
                        subtitle = tr("Restore or permanently delete items (30-day auto purge)"),
                        badgeText = if (totalDeletedCount > 0) "$totalDeletedCount" else null,
                        badgeContainerColor = semantic.dangerContainer,
                        badgeContentColor = semantic.onDangerContainer,
                        onClick = onNavigateToTrash,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    SettingsGroupDivider()

                    SettingsSwitchRow(
                        title = tr("Swipe Left to Delete"),
                        subtitle = tr("Allow swiping left on entries to move them to Trash (off by default)"),
                        checked = swipeToDeleteEnabled,
                        onCheckedChange = { vaultPrefs.setSwipeToDeleteEnabled(it) }
                    )
                }

                // Backup & Restore Section (one dominant primary action + tonal/outlined secondary actions)
                SettingsSectionHeader(title = tr("Backup & Restore"), icon = Icons.Default.Backup)
                SettingsSectionGroup {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = tr("Encrypted Local Backups"),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = tr("Export your vault and app settings to a password-encrypted .bin file, or restore from a previous backup."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        val exportBtnInteractionSource = remember { MutableInteractionSource() }
                        val importBtnInteractionSource = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    showSetBackupPasswordDialog = true
                                },
                                interactionSource = exportBtnInteractionSource,
                                modifier = Modifier.weight(1f).pressScale(exportBtnInteractionSource),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !isBackupInProgress
                            ) {
                                Text(if (isBackupInProgress) tr("Working...") else tr("Export Backup"))
                            }
                            FilledTonalButton(
                                onClick = {
                                    MainActivity.setExpectingExternalActivity(true)
                                    importLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                },
                                interactionSource = importBtnInteractionSource,
                                modifier = Modifier.weight(1f).pressScale(importBtnInteractionSource),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !isBackupInProgress
                            ) {
                                Text(if (isBackupInProgress) tr("Working...") else tr("Import Backup"))
                            }
                        }
                    }

                    SettingsGroupDivider()

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = tr("Import Third-Party Vaults"),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr("Import encrypted KeePass (.kdbx) databases directly, AliasVault (.avux / JSON / CSV) credentials & passkeys, Bitwarden (JSON / CSV), or 1Password CSV—processed 100% offline."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        val vaultImportBtnInteractionSource = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                MainActivity.setExpectingExternalActivity(true)
                                vaultImportLauncher.launch(arrayOf("*/*"))
                            },
                            interactionSource = vaultImportBtnInteractionSource,
                            modifier = Modifier.fillMaxWidth().pressScale(vaultImportBtnInteractionSource),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isVaultImportInProgress && !isBackupInProgress && !isKdbxImporting
                        ) {
                            Text(if (isVaultImportInProgress || isKdbxImporting) tr("Importing...") else tr("Import Vault (.kdbx, .avux, JSON, CSV)"))
                        }
                    }

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Printable PDF Emergency Sheet"),
                        subtitle = if (isPdfExportInProgress) {
                            tr("Generating offline A4 PDF backup...")
                        } else {
                            tr("Export a print-ready paper backup with optional 2FA QR codes (unencrypted)")
                        },
                        onClick = {
                            if (!isPdfExportInProgress && !isBackupInProgress) {
                                showPdfExportDialog = true
                            }
                        },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }

                val versionInfo = remember(context) {
                    VaultPreferencesManager.resolveAppVersionInfo(context)
                }
                val appVersion = "v${versionInfo.second}"

                fun openExternalUrl(url: String, fallbackUrl: String? = null) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        if (fallbackUrl != null) {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(fallbackUrl)))
                            } catch (_: Exception) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(tr("No browser found to open link"))
                                }
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar(tr("No browser found to open link"))
                            }
                        }
                    }
                }

                // Updates & Release Notes Section (clean Material 3 grouped list rows — no stacked button borders)
                SettingsSectionHeader(title = tr("Updates & Release Notes"), icon = Icons.Default.SystemUpdateAlt)
                SettingsSectionGroup {
                    SettingsNavigationRow(
                        title = tr("What's New"),
                        subtitle = tr("View offline release highlights & changelog"),
                        badgeText = appVersion,
                        badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { showWhatsNewSheet = true },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    if (ReleaseChangelogCatalog.hasPublicReleaseChannel()) {
                        SettingsGroupDivider()

                        SettingsNavigationRow(
                            title = tr("GitHub Releases"),
                            subtitle = tr("Check for the latest APKs and pre-releases"),
                            onClick = { openExternalUrl(ReleaseChangelogCatalog.GITHUB_RELEASES_URL) },
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = tr("Open GitHub Releases"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )

                        SettingsGroupDivider()

                        SettingsNavigationRow(
                            title = tr("Open on F-Droid"),
                            subtitle = tr("Browse verified FOSS builds on F-Droid"),
                            onClick = { openExternalUrl(ReleaseChangelogCatalog.FDROID_URL) },
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = tr("Open on F-Droid"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )

                        SettingsGroupDivider()

                        SettingsNavigationRow(
                            title = tr("Auto-Notify with Obtainium"),
                            subtitle = tr("Track GitHub releases automatically while PasswordManager stays offline"),
                            onClick = {
                                openExternalUrl(
                                    url = ReleaseChangelogCatalog.OBTAINIUM_DEEPLINK_URL,
                                    fallbackUrl = ReleaseChangelogCatalog.OBTAINIUM_FALLBACK_URL
                                )
                            },
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = tr("Open in Obtainium"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }

                Text(
                    text = tr("PasswordManager stays 100% offline. Release notes are stored in the app."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )

                // About Section
                SettingsSectionHeader(title = tr("About"), icon = Icons.Default.Info)
                SettingsSectionGroup {
                    Column(modifier = Modifier.padding(16.dp)) {
                        InfoRow(tr("App Name"), com.kam.kampm.AppBranding.APP_NAME)
                        InfoRow(tr("Version"), appVersion)
                        InfoRow(tr("Developed by"), com.kam.kampm.AppBranding.AUTHOR_DISPLAY)
                        InfoRow(tr("License"), tr("Apache License 2.0 (FOSS)"))
                        InfoRow(tr("Security"), tr("AES-256-GCM Encryption"))
                        InfoRow(tr("Storage"), tr("Fully Offline (Local Only)"))
                    }

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("GitHub"),
                        subtitle = tr("Open the PasswordManager project page"),
                        onClick = { openExternalUrl("https://github.com/Kam3leoN/PasswordManager") },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = tr("Open GitHub"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    SettingsGroupDivider()

                    SettingsNavigationRow(
                        title = tr("Sponsor on GitHub"),
                        subtitle = tr("Support independent open-source development (opens in browser)"),
                        onClick = { openExternalUrl(ReleaseChangelogCatalog.GITHUB_SPONSORS_URL) },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = tr("Open GitHub Sponsors"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    if (ReleaseChangelogCatalog.BUY_ME_A_COFFEE_URL.isNotBlank()) {
                        SettingsGroupDivider()
                        SettingsNavigationRow(
                            title = tr("Buy Me a Coffee"),
                            subtitle = tr("Support independent open-source development (opens in browser)"),
                            onClick = { openExternalUrl(ReleaseChangelogCatalog.BUY_ME_A_COFFEE_URL) },
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = tr("Open Buy Me a Coffee"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showWhatsNewSheet) {
        val currentVersionName = remember(context) {
            VaultPreferencesManager.resolveAppVersionInfo(context).second
        }
        WhatsNewBottomSheet(
            currentVersionName = currentVersionName,
            onDismiss = { showWhatsNewSheet = false },
            onOpenGitHubReleases = if (ReleaseChangelogCatalog.hasPublicReleaseChannel()) {
                {
                    showWhatsNewSheet = false
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(ReleaseChangelogCatalog.GITHUB_RELEASES_URL))
                        )
                    } catch (_: Exception) {
                        scope.launch {
                            snackbarHostState.showSnackbar(tr("No browser found to open link"))
                        }
                    }
                }
            } else {
                null
            }
        )
    }

    if (showViewKeyPasswordDialog) {
        var verifyPasswordInput by remember { mutableStateOf("") }
        var verifyPasswordVisible by remember { mutableStateOf(false) }
        var verifyError by remember { mutableStateOf<String?>(null) }
        var isVerifyingKey by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { 
                if (!isVerifyingKey) {
                    showViewKeyPasswordDialog = false 
                    verifyPasswordInput = ""
                    verifyError = null
                }
            },
            title = { Text(tr("Confirm Master Password")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = tr("To view your emergency recovery key, please verify your master password."),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = verifyPasswordInput,
                        onValueChange = { verifyPasswordInput = it },
                        label = { Text(tr("Master Password")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (verifyPasswordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            IconButton(onClick = { verifyPasswordVisible = !verifyPasswordVisible }) {
                                Icon(
                                    imageVector = if (verifyPasswordVisible) Icons.Default.VisibilityOff
                                    else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (verifyError != null) {
                        Text(
                            text = verifyError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isVerifyingKey) return@TextButton
                        isVerifyingKey = true
                        verifyError = null
                        authViewModel.verifyMasterPasswordForAction(verifyPasswordInput) { isCorrect, errMsg ->
                            if (isCorrect) {
                                authViewModel.getDecryptedRecoveryKeyAsync { key ->
                                    isVerifyingKey = false
                                    if (key != null) {
                                        decryptedRecoveryKey = key
                                        showRecoveryKeyDialog = true
                                        showViewKeyPasswordDialog = false
                                        verifyPasswordInput = ""
                                        verifyError = null
                                    } else {
                                        verifyError = tr("Recovery key not found. Please set a new password to generate one.")
                                    }
                                }
                            } else {
                                isVerifyingKey = false
                                verifyError = errMsg ?: tr("Incorrect master password")
                            }
                        }
                    },
                    enabled = !isVerifyingKey && verifyPasswordInput.isNotBlank()
                ) {
                    Text(if (isVerifyingKey) tr("Verifying...") else tr("Confirm"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showViewKeyPasswordDialog = false
                        verifyPasswordInput = ""
                        verifyError = null
                    },
                    enabled = !isVerifyingKey
                ) {
                    Text(tr("Cancel"))
                }
            }
        )
    }

    if (showRecoveryKeyDialog) {
        AlertDialog(
            onDismissRequest = {
                showRecoveryKeyDialog = false
                decryptedRecoveryKey = ""
            },
            title = { Text(tr("Emergency Recovery Key")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = tr("Write down this key or save it in a secure offline location."),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Text(
                            text = decryptedRecoveryKey,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ClipboardHelper.copyAndScheduleClear(context, tr("Recovery Key"), decryptedRecoveryKey)
                    }
                ) {
                    Text(tr("Copy"))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRecoveryKeyDialog = false
                    decryptedRecoveryKey = ""
                }) {
                    Text(tr("Close"))
                }
            }
        )
    }

    if (showKeyFileDialog) {
        LocalKeyFileDialog(
            authViewModel = authViewModel,
            isKeyFileEnabled = authState.isKeyFileEnabled,
            keyFileLabel = authState.keyFileLabel,
            onDismiss = { showKeyFileDialog = false },
            onCompletedWithMessage = { msg ->
                showKeyFileDialog = false
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    pendingCleanupImportUri?.let { cleanupUri ->
        PostImportCleanupDialog(
            cleanupUri = cleanupUri,
            displayName = pendingCleanupImportName,
            supportsDelete = pendingCleanupSupportsDelete,
            onDismiss = {
                pendingCleanupImportUri = null
                pendingCleanupImportName = null
                pendingCleanupSupportsDelete = false
            },
            onDeletionResult = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    if (vaultImportAlertTitle != null && vaultImportAlertMessage != null) {
        AlertDialog(
            onDismissRequest = {
                vaultImportAlertTitle = null
                vaultImportAlertMessage = null
            },
            title = { Text(vaultImportAlertTitle!!) },
            text = {
                Text(
                    text = vaultImportAlertMessage!!,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vaultImportAlertTitle = null
                        vaultImportAlertMessage = null
                    }
                ) {
                    Text(tr("OK"))
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = com.kam.kampm.i18n.tr(label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
