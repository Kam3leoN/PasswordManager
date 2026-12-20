package com.kam.kampm.ui.screens

import com.kam.kampm.i18n.tr

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kam.kampm.MainActivity
import com.kam.kampm.autofill.AutofillMatcher
import com.kam.kampm.security.BiometricHelper
import com.kam.kampm.security.ClipboardHelper
import com.kam.kampm.security.KeyFileCrypto
import com.kam.kampm.security.MasterPasswordManager
import com.kam.kampm.security.PdfExportOptions
import com.kam.kampm.ui.theme.semanticColors
import com.kam.kampm.ui.viewmodels.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Self-contained Master-Password-gated dialog for configuring, generating, and verifying
 * Local Key File Unlock (#23). Owning its transient state inside this composable guarantees
 * that all sensitive state (master password input, newly generated key text, diagnostics)
 * is discarded automatically when the dialog is dismissed or the vault locks.
 */
@Composable
internal fun LocalKeyFileDialog(
    authViewModel: AuthViewModel,
    isKeyFileEnabled: Boolean,
    keyFileLabel: String?,
    onDismiss: () -> Unit,
    onCompletedWithMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = MaterialTheme.semanticColors

    var isVerified by remember { mutableStateOf(false) }
    var verifyPassword by remember { mutableStateOf("") }
    var verifyPasswordVisible by remember { mutableStateOf(false) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var newlyGeneratedKeyText by remember { mutableStateOf<String?>(null) }
    var newlyGeneratedKeyVisible by remember { mutableStateOf(false) }
    var copiedKeyTextFeedback by remember { mutableStateOf(false) }
    var inlineSuccessNotice by remember { mutableStateOf<String?>(null) }
    var inlineErrorNotice by remember { mutableStateOf<String?>(null) }
    var diagnosticResult by remember {
        mutableStateOf<MasterPasswordManager.KeyFileDiagnosticResult?>(null)
    }

    LaunchedEffect(copiedKeyTextFeedback) {
        if (copiedKeyTextFeedback) {
            delay(2500L)
            copiedKeyTextFeedback = false
        }
    }

    val generateKeyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(KeyFileCrypto.CREATE_DOCUMENT_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            isBusy = true
            diagnosticResult = null
            newlyGeneratedKeyText = null
            newlyGeneratedKeyVisible = false
            copiedKeyTextFeedback = false
            inlineSuccessNotice = null
            inlineErrorNotice = null
            authViewModel.generateAndEnrollKeyFile(uri) { success, generatedKeyText, err ->
                isBusy = false
                if (success) {
                    newlyGeneratedKeyText = generatedKeyText
                    newlyGeneratedKeyVisible = false
                    inlineSuccessNotice = tr("Key file created and enabled for unlock.")
                } else {
                    inlineErrorNotice = err ?: tr("Failed to create key file.")
                }
            }
        }
    }

    val selectExistingKeyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isBusy = true
            diagnosticResult = null
            newlyGeneratedKeyText = null
            newlyGeneratedKeyVisible = false
            copiedKeyTextFeedback = false
            inlineSuccessNotice = null
            inlineErrorNotice = null
            authViewModel.enrollExistingKeyFile(uri) { success, err ->
                isBusy = false
                if (success) {
                    onCompletedWithMessage(tr("Local key file enabled for unlock"))
                } else {
                    inlineErrorNotice = err ?: tr("Failed to enroll key file.")
                }
            }
        }
    }

    val verifyKeyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isBusy = true
            diagnosticResult = null
            inlineErrorNotice = null
            authViewModel.diagnoseKeyFile(uri) { diagnostic ->
                isBusy = false
                diagnosticResult = diagnostic
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isBusy) onDismiss()
        },
        title = { Text(tr("Local Key File Unlock")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isVerified) {
                    Text(
                        text = tr("Enter your master password to configure or manage Local Key File Unlock."),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = verifyPassword,
                        onValueChange = {
                            verifyPassword = it
                            verifyError = null
                        },
                        label = { Text(tr("Master Password")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        visualTransformation = if (verifyPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { verifyPasswordVisible = !verifyPasswordVisible }) {
                                Icon(
                                    imageVector = if (verifyPasswordVisible) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = null
                                )
                            }
                        },
                        isError = verifyError != null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (verifyError != null) {
                        Text(
                            text = verifyError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Text(
                        text = tr("Unlock PasswordManager by selecting a local key file without typing on any keyboard. ") +
                            tr("PasswordManager hashes the file's exact raw bytes (no trimming or normalization).\n\n") +
                            tr("• Generated file: an opaque 86-character 512-bit UTF-8 secret saved as \"passwordmanager\" (no extension) — back up the file or its text to recreate it later.\n") +
                            tr("• Imported file: any existing local file (e.g. a KeePassDX .keyx file), hashed as raw binary bytes.\n\n") +
                            tr("Your Master Password and Recovery Key recover a lost key file on this device; export an Encrypted Backup to recover on a new phone or after a factory reset."),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (isKeyFileEnabled) {
                        Text(
                            text = "Current key file: ${keyFileLabel ?: "Configured"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    inlineSuccessNotice?.let { notice ->
                        DiagnosticBannerCard(
                            style = DiagnosticBannerStyle(
                                containerColor = semantic.successContainer,
                                contentColor = semantic.onSuccessContainer,
                                title = tr("Key File Ready"),
                                body = notice
                            )
                        )
                    }
                    inlineErrorNotice?.let { err ->
                        DiagnosticBannerCard(
                            style = DiagnosticBannerStyle(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                title = tr("Action Failed"),
                                body = err
                            )
                        )
                    }
                    newlyGeneratedKeyText?.let { generatedSecret ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr("Key File Text Backup (Optional)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (newlyGeneratedKeyVisible) {
                                        generatedSecret
                                    } else {
                                        "••••••••••••••••••••••••••••••••"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tr("To recreate the file manually later, save this exact UTF-8 text with no BOM, no trailing newline, and no spaces. Clipboard is untouched unless you tap Copy."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { newlyGeneratedKeyVisible = !newlyGeneratedKeyVisible }
                                    ) {
                                        Text(if (newlyGeneratedKeyVisible) tr("Hide") else tr("Show"))
                                    }
                                    TextButton(
                                        onClick = {
                                            ClipboardHelper.copyAndScheduleClear(
                                                context,
                                                tr("Key File Text"),
                                                generatedSecret
                                            )
                                            copiedKeyTextFeedback = true
                                        }
                                    ) {
                                        Text(
                                            if (copiedKeyTextFeedback) {
                                                tr("Copied (clears in 30s)")
                                            } else {
                                                tr("Copy Key Text")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    diagnosticResult?.let { diag ->
                        DiagnosticBannerCard(style = diagnosticBannerStyleFor(diag, semantic))
                    }
                    if (isKeyFileEnabled) {
                        FilledTonalButton(
                            onClick = {
                                MainActivity.setExpectingExternalActivity(true)
                                verifyKeyFileLauncher.launch(arrayOf("*/*"))
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (isBusy) tr("Checking...") else tr("Verify Key File"))
                        }
                    }
                    Button(
                        onClick = {
                            MainActivity.setExpectingExternalActivity(true)
                            generateKeyFileLauncher.launch(KeyFileCrypto.DEFAULT_KEY_FILE_NAME)
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (isBusy) tr("Working...")
                            else if (isKeyFileEnabled) tr("Generate New Key File")
                            else tr("Generate & Save Key File")
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            MainActivity.setExpectingExternalActivity(true)
                            selectExistingKeyFileLauncher.launch(arrayOf("*/*"))
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(tr("Choose Existing Local File"))
                    }
                    if (isKeyFileEnabled) {
                        OutlinedButton(
                            onClick = {
                                authViewModel.disableKeyFile()
                                onCompletedWithMessage(tr("Local Key File Unlock disabled"))
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(tr("Disable Key File Unlock"))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isVerified) {
                TextButton(
                    onClick = {
                        if (isBusy) return@TextButton
                        isBusy = true
                        verifyError = null
                        authViewModel.verifyMasterPasswordForAction(verifyPassword) { ok, err ->
                            isBusy = false
                            if (ok) {
                                verifyPassword = ""
                                isVerified = true
                            } else {
                                verifyError = err ?: tr("Incorrect master password")
                            }
                        }
                    },
                    enabled = !isBusy && verifyPassword.isNotBlank()
                ) {
                    Text(if (isBusy) tr("Verifying...") else tr("Continue"))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text(if (isVerified) tr("Close") else tr("Cancel"))
            }
        }
    )
}

/**
 * Post-import security reminder dialog offering 1-tap SAF deletion of unencrypted
 * CSV / Bitwarden JSON export files on device storage (#5).
 */
@Composable
internal fun PostImportCleanupDialog(
    cleanupUri: Uri,
    displayName: String?,
    supportsDelete: Boolean,
    onDismiss: () -> Unit,
    onDeletionResult: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val resolvedName = displayName ?: tr("the imported export file")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Delete Unencrypted Export File?")) },
        text = {
            Text(
                text = if (supportsDelete) {
                    tr("Your credentials are now safely encrypted inside PasswordManager. Because \"$resolvedName\" contains unencrypted secrets on device storage, we recommend deleting it now.")
                } else {
                    tr("Your credentials are now safely encrypted inside PasswordManager. Remember to delete \"$resolvedName\" from your device's Downloads or file manager so unencrypted secrets are not left behind.")
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            if (supportsDelete) {
                TextButton(
                    onClick = {
                        onDismiss()
                        scope.launch {
                            val deleted = withContext(Dispatchers.IO) {
                                try {
                                    DocumentsContract.deleteDocument(context.contentResolver, cleanupUri)
                                } catch (_: Exception) {
                                    false
                                }
                            }
                            onDeletionResult(
                                if (deleted) {
                                    tr("Deleted unencrypted import file")
                                } else {
                                    tr("Could not delete automatically — please remove it in your file manager")
                                }
                            )
                        }
                    }
                ) {
                    Text(tr("Delete Import File"), color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(tr("Got It"))
                }
            }
        },
        dismissButton = if (supportsDelete) {
            {
                TextButton(onClick = onDismiss) {
                    Text(tr("Keep File"))
                }
            }
        } else null
    )
}

internal fun inspectImportedDocumentForDeletion(
    context: Context,
    uri: Uri
): Pair<String?, Boolean> {
    var displayName: String? = null
    var supportsDelete = false
    try {
        val isDoc = DocumentsContract.isDocumentUri(context, uri)
        val projection = if (isDoc) {
            arrayOf(OpenableColumns.DISPLAY_NAME, DocumentsContract.Document.COLUMN_FLAGS)
        } else {
            arrayOf(OpenableColumns.DISPLAY_NAME)
        }
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) {
                    displayName = cursor.getString(nameIdx)
                }
                if (isDoc) {
                    val flagsIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS)
                    if (flagsIdx >= 0) {
                        val flags = cursor.getInt(flagsIdx)
                        supportsDelete = (flags and DocumentsContract.Document.FLAG_SUPPORTS_DELETE) != 0
                    }
                }
            }
        }
    } catch (_: Exception) {
        supportsDelete = false
    }
    return displayName to supportsDelete
}

@Composable
private fun DiagnosticBannerCard(style: DiagnosticBannerStyle) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = style.containerColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = style.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = style.contentColor
            )
            Text(
                text = style.body,
                style = MaterialTheme.typography.bodySmall,
                color = style.contentColor
            )
        }
    }
}

@Composable
private fun diagnosticBannerStyleFor(
    diag: MasterPasswordManager.KeyFileDiagnosticResult,
    semantic: com.kam.kampm.ui.theme.AiposSemanticColors
): DiagnosticBannerStyle = when (diag) {
    is MasterPasswordManager.KeyFileDiagnosticResult.Valid -> {
        val name = diag.label ?: tr("Selected file")
        DiagnosticBannerStyle(
            containerColor = semantic.successContainer,
            contentColor = semantic.onSuccessContainer,
            title = tr("Valid Key File"),
            body = "\"$name\" (${diag.byteCount} bytes) opens your vault."
        )
    }
    is MasterPasswordManager.KeyFileDiagnosticResult.FormattingDrift -> {
        val name = diag.label ?: tr("selected file")
        val artifacts = listOfNotNull(
            if (diag.hasUtf8Bom) tr("UTF-8 BOM") else null,
            if (diag.hasTrailingNewline) tr("trailing newline") else null,
            if (diag.hasEdgeWhitespace) tr("leading/trailing spaces") else null
        ).joinToString(tr(", "))
        DiagnosticBannerStyle(
            containerColor = semantic.warningContainer,
            contentColor = semantic.onWarningContainer,
            title = tr("Formatting Drift — Does Not Open Vault"),
            body = "The secret inside \"$name\" (${diag.byteCount} bytes) matches, " +
                tr("but extra formatting was detected ($artifacts). ") +
                tr("Re-save as exact UTF-8 without BOM, trailing newline, or extra spaces.")
        )
    }
    is MasterPasswordManager.KeyFileDiagnosticResult.WrongFile -> {
        val name = diag.label ?: tr("Selected file")
        val artifactHint = if (diag.hasFormattingArtifacts) {
            tr(" Extra formatting (BOM, newline, or edge spaces) was also detected.")
        } else {
            ""
        }
        DiagnosticBannerStyle(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            title = tr("Wrong Key File"),
            body = "\"$name\" (${diag.byteCount} bytes) is readable, but does not open your vault.$artifactHint"
        )
    }
    is MasterPasswordManager.KeyFileDiagnosticResult.DamagedOrInvalid -> {
        val prefix = diag.label?.let { tr("\"$it\": ") } ?: ""
        DiagnosticBannerStyle(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            title = tr("Damaged or Unreadable File"),
            body = "$prefix${diag.reason}"
        )
    }
}

private data class DiagnosticBannerStyle(
    val containerColor: Color,
    val contentColor: Color,
    val title: String,
    val body: String
)

/**
 * Dialog to view, remove, or manually add excluded sites/apps that will never trigger
 * Android's tr("Save password to PasswordManager?") prompt (#21 Point 5).
 */
@Composable
internal fun SavePromptExceptionsDialog(
    exceptions: Set<String>,
    onAddException: (String) -> Boolean,
    onRemoveException: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var manualInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    val sortedExceptions = remember(exceptions) { exceptions.sorted() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Save Prompt Exceptions")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = tr("PasswordManager will not prompt to save new passwords on these sites or apps. You can also exclude a site or app directly from the Save sheet."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualInput,
                        onValueChange = {
                            manualInput = it
                            inputError = null
                        },
                        label = { Text(tr("Domain or app package")) },
                        placeholder = { Text(tr("e.g. example.com")) },
                        singleLine = true,
                        isError = inputError != null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    FilledTonalButton(
                        onClick = {
                            val added = onAddException(manualInput)
                            if (added) {
                                manualInput = ""
                                inputError = null
                            } else {
                                inputError = tr("Enter a valid domain or package name")
                            }
                        },
                        enabled = manualInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = tr("Add exception"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (inputError != null) {
                    Text(
                        text = inputError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (sortedExceptions.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Text(
                            text = tr("No excluded sites or apps yet."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            sortedExceptions.forEachIndexed { index, origin ->
                                val isApp = origin.startsWith("androidapp://")
                                val pkgName = if (isApp) origin.removePrefix("androidapp://") else null
                                val displayLabel = remember(origin) {
                                    if (pkgName != null) {
                                        AutofillMatcher.resolveAppLabel(context, pkgName) ?: pkgName
                                    } else {
                                        origin
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (pkgName != null && displayLabel != pkgName) {
                                            Text(
                                                text = pkgName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onRemoveException(origin) }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = tr("Remove $displayLabel"),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                if (index < sortedExceptions.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Done"))
            }
        }
    )
}

/**
 * Self-contained dialog for setting the encrypted backup password during Export (#21 Point 6).
 * Supports both a dedicated custom backup password (typed twice) and a single-entry verified
 * tr("Use Master Password") mode so typos can never produce an unopenable backup.
 */
@Composable
internal fun SetBackupPasswordDialog(
    authViewModel: AuthViewModel,
    isBackupInProgress: Boolean,
    onDismiss: () -> Unit,
    onConfirmedForExport: (password: String, includeAppSettings: Boolean) -> Unit
) {
    var useMasterPassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var includeAppSettings by remember { mutableStateOf(true) }
    var isVerifyingMaster by remember { mutableStateOf(false) }
    var masterVerifyError by remember { mutableStateOf<String?>(null) }

    val meetsMinLength = password.length >= 8
    val customPasswordsMatch = meetsMinLength && password == confirmPassword
    val canProceed = if (useMasterPassword) {
        password.isNotBlank() && !isVerifyingMaster && !isBackupInProgress
    } else {
        customPasswordsMatch && !isBackupInProgress
    }

    AlertDialog(
        onDismissRequest = {
            if (!isBackupInProgress && !isVerifyingMaster) onDismiss()
        },
        title = { Text(tr("Set Backup Password")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = if (useMasterPassword) {
                        tr("Enter your Master Password once to verify it and encrypt this backup file.")
                    } else {
                        tr("Enter a password (at least 8 characters) to encrypt your backup file. You will need this password to restore your vault data on any device.")
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !isVerifyingMaster && !isBackupInProgress) {
                            useMasterPassword = !useMasterPassword
                            password = ""
                            confirmPassword = ""
                            masterVerifyError = null
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = useMasterPassword,
                        enabled = !isVerifyingMaster && !isBackupInProgress,
                        onCheckedChange = { checked ->
                            useMasterPassword = checked
                            password = ""
                            confirmPassword = ""
                            masterVerifyError = null
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Use Master Password"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = tr("Type once & verify against your vault Master Password"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        masterVerifyError = null
                    },
                    label = { Text(if (useMasterPassword) tr("Master Password") else tr("Backup Password")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false
                    ),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) tr("Hide password") else tr("Show password")
                            )
                        }
                    },
                    isError = if (useMasterPassword) {
                        masterVerifyError != null
                    } else {
                        password.isNotEmpty() && !meetsMinLength
                    },
                    supportingText = {
                        if (useMasterPassword && masterVerifyError != null) {
                            Text(masterVerifyError!!, color = MaterialTheme.colorScheme.error)
                        } else if (!useMasterPassword && password.isNotEmpty() && !meetsMinLength) {
                            Text(tr("At least 8 characters required"), color = MaterialTheme.colorScheme.error)
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )
                if (!useMasterPassword) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text(tr("Confirm Backup Password")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Icon(
                                    imageVector = if (confirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (confirmPasswordVisible) tr("Hide password") else tr("Show password")
                                )
                            }
                        },
                        isError = confirmPassword.isNotEmpty() && !customPasswordsMatch,
                        supportingText = {
                            if (confirmPassword.isNotEmpty() && !customPasswordsMatch) {
                                Text(tr("Passwords do not match"), color = MaterialTheme.colorScheme.error)
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !isVerifyingMaster && !isBackupInProgress) {
                            includeAppSettings = !includeAppSettings
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeAppSettings,
                        enabled = !isVerifyingMaster && !isBackupInProgress,
                        onCheckedChange = { includeAppSettings = it }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Include app settings"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = tr("Auto-lock, screen privacy, sort order, swipe & autofill"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (useMasterPassword) {
                        if (isVerifyingMaster) return@TextButton
                        val entered = password
                        isVerifyingMaster = true
                        masterVerifyError = null
                        authViewModel.verifyMasterPasswordForAction(entered) { ok, err ->
                            isVerifyingMaster = false
                            if (ok) {
                                onConfirmedForExport(entered, includeAppSettings)
                            } else {
                                masterVerifyError = err ?: tr("Incorrect master password")
                            }
                        }
                    } else if (customPasswordsMatch) {
                        onConfirmedForExport(password, includeAppSettings)
                    }
                },
                enabled = canProceed
            ) {
                Text(if (isVerifyingMaster) tr("Verifying...") else tr("Save to File"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBackupInProgress && !isVerifyingMaster
            ) {
                Text(tr("Cancel"))
            }
        }
    )
}

/**
 * Self-contained KeePass (.kdbx) unlock & import dialog (#30).
 * Keeps password and key-file URI strictly in volatile RAM and zeroes password buffers on submit.
 */
@Composable
internal fun KdbxImportDialog(
    fileName: String?,
    isImporting: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onUnlockAndImport: (passwordChars: CharArray?, keyFileUri: Uri?) -> Unit
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var keyFileUri by remember { mutableStateOf<Uri?>(null) }
    var keyFileName by remember { mutableStateOf<String?>(null) }

    val keyFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            keyFileUri = uri
            keyFileName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) c.getString(idx) else null
                    } else null
                }
            }.getOrNull() ?: tr("Selected key file")
            onClearError()
        }
    }

    val canSubmit = !isImporting && (password.isNotEmpty() || keyFileUri != null)

    AlertDialog(
        onDismissRequest = {
            if (!isImporting) {
                password = ""
                onDismiss()
            }
        },
        title = { Text(tr("Unlock KeePass (.kdbx)")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Decrypt \"${fileName ?: "database.kdbx"}\" directly offline without creating an unencrypted CSV file.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (errorMessage != null) onClearError()
                    },
                    label = { Text(tr("KeePass Master Password")) },
                    placeholder = { Text(tr("Optional if using a key file only")) },
                    singleLine = true,
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false
                    ),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) tr("Hide password") else tr("Show password")
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )

                // Optional KeePass Key File row
                if (keyFileUri == null) {
                    OutlinedButton(
                        onClick = {
                            MainActivity.setExpectingExternalActivity(true)
                            keyFilePickerLauncher.launch(arrayOf("*/*"))
                        },
                        enabled = !isImporting,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Attach Key File (Optional)"))
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = keyFileName ?: tr("Key file attached"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    keyFileUri = null
                                    keyFileName = null
                                },
                                enabled = !isImporting,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Remove key file"),
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                if (isImporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = tr("Decrypting KDBX database (Argon2 / AES-KDF)..."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val chars = if (password.isNotEmpty()) password.toCharArray() else null
                    password = ""
                    onUnlockAndImport(chars, keyFileUri)
                },
                enabled = canSubmit
            ) {
                Text(if (isImporting) tr("Decrypting...") else tr("Unlock & Import"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    password = ""
                    onDismiss()
                },
                enabled = !isImporting
            ) {
                Text(tr("Cancel"))
            }
        }
    )
}

/**
 * Two-stage Printable PDF Emergency Sheet dialog (#31):
 * 1) Vault owner re-authentication (Master Password, Biometric Unlock, or Local Key File).
 * 2) Explicit unencrypted plaintext physical-backup warning + section selection checkboxes.
 */
@Composable
internal fun EmergencyPdfExportDialog(
    authViewModel: AuthViewModel,
    canUseBiometric: Boolean,
    isBiometricEnabled: Boolean,
    isKeyFileEnabled: Boolean,
    isExporting: Boolean,
    onDismiss: () -> Unit,
    onConfirmedForPdfExport: (PdfExportOptions) -> Unit
) {
    val context = LocalContext.current
    val semantic = MaterialTheme.semanticColors

    var isVerified by remember { mutableStateOf(false) }
    var verifyPassword by remember { mutableStateOf("") }
    var verifyPasswordVisible by remember { mutableStateOf(false) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    var includePasswords by remember { mutableStateOf(true) }
    var includeApiKeys by remember { mutableStateOf(true) }
    var includePasskeySummary by remember { mutableStateOf(true) }
    var includeNotes by remember { mutableStateOf(true) }
    var includeTotpSecrets by remember { mutableStateOf(true) }
    var includeTotpQrCodes by remember { mutableStateOf(true) }

    val keyFileAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isVerifying = true
            verifyError = null
            authViewModel.verifyKeyFileForAction(uri) { ok, err ->
                isVerifying = false
                if (ok) {
                    isVerified = true
                    verifyPassword = ""
                    verifyError = null
                } else {
                    verifyError = err ?: tr("Key file did not match.")
                }
            }
        }
    }

    val options = PdfExportOptions(
        includePasswords = includePasswords,
        includeApiKeys = includeApiKeys,
        includePasskeySummary = includePasskeySummary,
        includeNotes = includeNotes,
        includeTotpSecrets = includeTotpSecrets,
        includeTotpQrCodes = includeTotpSecrets && includeTotpQrCodes
    )

    AlertDialog(
        onDismissRequest = { if (!isVerifying && !isExporting) onDismiss() },
        title = {
            Text(if (!isVerified) tr("Verify Identity") else tr("Printable PDF Emergency Sheet"))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isVerified) {
                    Text(
                        text = tr("Because a printable PDF backup is unencrypted, please confirm you are the vault owner before exporting."),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = verifyPassword,
                        onValueChange = {
                            verifyPassword = it
                            verifyError = null
                        },
                        label = { Text(tr("Master Password")) },
                        singleLine = true,
                        enabled = !isVerifying,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (verifyPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            IconButton(onClick = { verifyPasswordVisible = !verifyPasswordVisible }) {
                                Icon(
                                    imageVector = if (verifyPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (verifyPasswordVisible) tr("Hide password") else tr("Show password")
                                )
                            }
                        },
                        isError = verifyError != null,
                        supportingText = verifyError?.let { err ->
                            { Text(err, color = MaterialTheme.colorScheme.error) }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (canUseBiometric && isBiometricEnabled) {
                        val activity = remember(context) { context.findFragmentActivity() }
                        if (activity != null) {
                            FilledTonalButton(
                                onClick = {
                                    verifyError = null
                                    BiometricHelper().authenticate(
                                        activity = activity,
                                        onSuccess = {
                                            isVerified = true
                                            verifyPassword = ""
                                            verifyError = null
                                        },
                                        onError = { err -> verifyError = err }
                                    )
                                },
                                enabled = !isVerifying,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Verify with Biometrics"))
                            }
                        }
                    }

                    if (isKeyFileEnabled) {
                        OutlinedButton(
                            onClick = {
                                MainActivity.setExpectingExternalActivity(true)
                                keyFileAuthLauncher.launch(arrayOf("*/*"))
                            },
                            enabled = !isVerifying,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Verify with Local Key File"))
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = semantic.dangerContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = semantic.onDangerContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Unencrypted File Warning: Anyone who can read this PDF will see your selected secrets in plain text. Print it offline and permanently delete the PDF afterward."),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onDangerContainer
                            )
                        }
                    }

                    Text(
                        text = tr("Sections to Include"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    PdfCheckboxRow(tr("Passwords & Logins"), includePasswords) { includePasswords = it }
                    if (includePasswords) {
                        PdfCheckboxRow(tr("2FA TOTP Secrets (Base32)"), includeTotpSecrets, indent = true) {
                            includeTotpSecrets = it
                        }
                        if (includeTotpSecrets) {
                            PdfCheckboxRow(tr("Scannable 2FA QR Codes"), includeTotpQrCodes, indent = true) {
                                includeTotpQrCodes = it
                            }
                        }
                    }
                    PdfCheckboxRow(tr("API Keys & Tokens"), includeApiKeys) { includeApiKeys = it }
                    PdfCheckboxRow(tr("Encrypted Notes"), includeNotes) { includeNotes = it }
                    PdfCheckboxRow(tr("Passkeys Inventory (Metadata Only)"), includePasskeySummary) {
                        includePasskeySummary = it
                    }
                }
            }
        },
        confirmButton = {
            if (!isVerified) {
                TextButton(
                    onClick = {
                        if (isVerifying) return@TextButton
                        val entered = verifyPassword
                        isVerifying = true
                        verifyError = null
                        authViewModel.verifyMasterPasswordForAction(entered) { ok, err ->
                            isVerifying = false
                            if (ok) {
                                isVerified = true
                                verifyPassword = ""
                                verifyError = null
                            } else {
                                verifyError = err ?: tr("Incorrect master password")
                            }
                        }
                    },
                    enabled = !isVerifying && verifyPassword.isNotBlank()
                ) {
                    Text(if (isVerifying) tr("Verifying...") else tr("Continue"))
                }
            } else {
                TextButton(
                    onClick = { onConfirmedForPdfExport(options) },
                    enabled = !isExporting && options.hasAnyContentSelected
                ) {
                    Text(if (isExporting) tr("Generating...") else tr("Save PDF"))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    verifyPassword = ""
                    onDismiss()
                },
                enabled = !isVerifying && !isExporting
            ) {
                Text(tr("Cancel"))
            }
        }
    )
}

@Composable
private fun PdfCheckboxRow(
    label: String,
    checked: Boolean,
    indent: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(start = if (indent) 20.dp else 0.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun EmergencyPdfPostExportDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Emergency PDF Saved")) },
        text = {
            Text(
                text = tr("Your unencrypted emergency backup sheet has been generated offline.\n\n") +
                    tr("For your security:\n") +
                    tr("1. Print the PDF on a trusted offline/local printer.\n") +
                    tr("2. Store the paper printout in a locked safe or secure physical location.\n") +
                    tr("3. Permanently delete the .pdf file from your device, computer, and Trash right after printing."),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Got It"))
            }
        }
    )
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

/**
 * Dialog for viewing and revoking explicit Native App Autofill Trust Links (Phishing Guard §1.7).
 */
@Composable
internal fun TrustedAutofillAppsDialog(
    trustedLinks: Set<String>,
    entryTitlesById: Map<Int, String>,
    onRemoveLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sortedLinks = remember(trustedLinks) { trustedLinks.sorted() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Trusted Autofill Apps")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = tr("Native Android apps you explicitly trusted to receive 1-tap autofill chips for specific vault entries."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (sortedLinks.isEmpty()) {
                    Text(
                        text = tr("No linked native apps yet. When you autofill a native app that isn't linked by an androidapp:// URL, PasswordManager will ask you to verify its package name first."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    sortedLinks.forEach { linkKey ->
                        val parsed = com.kam.kampm.data.VaultPreferencesManager.parseTrustedAppLinkKey(linkKey)
                        val entryTitle = parsed?.first?.let { entryTitlesById[it] } ?: "Entry #${parsed?.first ?: "?"}"
                        val pkgName = parsed?.second ?: linkKey
                        val appLabel = remember(pkgName) {
                            AutofillMatcher.resolveAppLabel(context, pkgName)
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (!appLabel.isNullOrBlank()) tr("$appLabel → $entryTitle") else entryTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pkgName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveLink(linkKey) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = tr("Revoke app trust"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Done"))
            }
        }
    )
}

