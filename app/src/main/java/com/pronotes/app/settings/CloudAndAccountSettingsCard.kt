package com.pronotes.app.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.data.AccountManager
import com.pronotes.app.data.CloudProviderType
import com.pronotes.app.data.CloudSyncEngine
import com.pronotes.app.data.DevMessage
import com.pronotes.app.data.DevMessages
import com.pronotes.app.data.LanPairSync
import com.pronotes.app.data.PairedDevice
import com.pronotes.app.data.QrCodeGenerator
import com.pronotes.app.data.Repository
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.ui.animatedAiBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/** Switches the launcher icon between Default and Snowfall safely. */
fun applySnowfallAppIcon(context: Context, enableSnowfall: Boolean) {
    val pm = context.packageManager
    val pkg = context.packageName
    val defaultComp = ComponentName(pkg, "$pkg.LauncherDefault")
    val snowComp = ComponentName(pkg, "$pkg.LauncherSnowfall")
    runCatching {
        pm.setComponentEnabledSetting(
            snowComp,
            if (enableSnowfall) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
        pm.setComponentEnabledSetting(
            defaultComp,
            if (enableSnowfall) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}

@Composable
fun CloudAndAccountSettingsSection(
    onPickSafFolder: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { SettingsStore.get(context) }
    val repo = remember(context) { Repository.get(context) }
    val settings by store.settings.collectAsStateWithLifecycle()

    var showAuthDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDevComposer by remember { mutableStateOf(false) }
    var syncBusy by remember { mutableStateOf(false) }
    var syncStatus by remember { mutableStateOf("") }

    val selectedProvider = CloudProviderType.fromId(settings.cloudProvider)
    var webDavUrl by remember(settings.webDavUrl) { mutableStateOf(settings.webDavUrl) }
    var webDavUser by remember(settings.webDavUsername) { mutableStateOf(settings.webDavUsername) }
    var webDavPass by remember { mutableStateOf(AccountManager.readSecret(context, "webdav_pass")) }
    var gdriveToken by remember { mutableStateOf(AccountManager.readSecret(context, "gdrive_token")) }
    var onedriveToken by remember { mutableStateOf(AccountManager.readSecret(context, "onedrive_token")) }
    var folderPath by remember(settings.cloudFolderPath) { mutableStateOf(settings.cloudFolderPath.ifBlank { "ProNotes" }) }

    val pairedDevices = remember(settings.pairedDevicesJson) {
        AccountManager.parsePairedDevices(settings.pairedDevicesJson)
    }
    val isDevAdmin = remember(settings.accountEmail) {
        DevMessages.isConfiguredAdmin(settings.accountEmail)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // --- Optional Account Card ---
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .animatedAiBorder(cornerRadius = 22.dp, strokeWidth = 1.4.dp, alpha = 0.65f),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Account (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (settings.accountEmail.isBlank()) {
                    Text(
                        "ProNotes works 100% offline with no login required. Sign in or create a local profile to manage sync and unlock optional tools.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { showAuthDialog = true },
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Sign In / Create Account")
                    }
                } else {
                    Text(
                        "${settings.accountDisplayName.ifBlank { "Member" }} · ${settings.accountEmail}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { AccountManager.signOut(context) }, shape = RoundedCornerShape(14.dp)) {
                            Text("Sign Out")
                        }
                        if (isDevAdmin) {
                            Button(onClick = { showDevComposer = true }, shape = RoundedCornerShape(14.dp)) {
                                Text("Developer Broadcast")
                            }
                        }
                    }
                }
            }
        }

        // --- Real Cloud Sync Card ---
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Cloud Sync & Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Store and sync notebooks across devices using your own cloud — always free, zero ProNotes server storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CloudProviderType.entries.forEach { p ->
                        FilterChip(
                            selected = selectedProvider == p,
                            onClick = { store.update { it.copy(cloudProvider = p.id) } },
                            label = { Text(p.label) },
                        )
                    }
                }

                when (selectedProvider) {
                    CloudProviderType.SAF_FOLDER -> {
                        val label = settings.storageFolderLabel.ifBlank { "No folder selected" }
                        Text("Folder: $label", style = MaterialTheme.typography.bodySmall)
                        if (onPickSafFolder != null) {
                            OutlinedButton(onClick = onPickSafFolder, shape = RoundedCornerShape(14.dp)) {
                                Text("Choose Sync Folder")
                            }
                        }
                    }
                    CloudProviderType.WEBDAV -> {
                        OutlinedTextField(
                            value = webDavUrl,
                            onValueChange = { webDavUrl = it; store.update { s -> s.copy(webDavUrl = it) } },
                            label = { Text("WebDAV URL (Nextcloud / Koofr)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = webDavUser,
                            onValueChange = { webDavUser = it; store.update { s -> s.copy(webDavUsername = it) } },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = webDavPass,
                            onValueChange = { webDavPass = it; AccountManager.saveSecret(context, "webdav_pass", it) },
                            label = { Text("App Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    CloudProviderType.GOOGLE_DRIVE -> {
                        OutlinedTextField(
                            value = folderPath,
                            onValueChange = { folderPath = it; store.update { s -> s.copy(cloudFolderPath = it) } },
                            label = { Text("Google Drive Folder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = gdriveToken,
                            onValueChange = { gdriveToken = it; AccountManager.saveSecret(context, "gdrive_token", it) },
                            label = { Text("OAuth Access Token (encrypted locally)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    CloudProviderType.ONEDRIVE -> {
                        OutlinedTextField(
                            value = folderPath,
                            onValueChange = { folderPath = it; store.update { s -> s.copy(cloudFolderPath = it) } },
                            label = { Text("OneDrive Folder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = onedriveToken,
                            onValueChange = { onedriveToken = it; AccountManager.saveSecret(context, "onedrive_token", it) },
                            label = { Text("Microsoft Graph Token (encrypted locally)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    CloudProviderType.NONE -> Unit
                }

                if (selectedProvider != CloudProviderType.NONE) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            enabled = !syncBusy,
                            onClick = {
                                val remote = CloudSyncEngine.buildRemoteStore(context, store.settings.value)
                                if (remote == null) {
                                    syncStatus = "Please complete the ${selectedProvider.label} connection details first."
                                    return@Button
                                }
                                syncBusy = true
                                syncStatus = "Syncing..."
                                scope.launch {
                                    val res = CloudSyncEngine.syncNow(context, repo, remote)
                                    syncStatus = res.message
                                    syncBusy = false
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (syncBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Sync Now")
                        }
                        if (settings.cloudLastSyncAt > 0L) {
                            Text(
                                "Last: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(settings.cloudLastSyncAt))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (syncStatus.isNotBlank()) {
                    Text(syncStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // --- Connect Devices via QR ---
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Connect Devices (QR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Pair another phone or tablet on the same Wi-Fi to sync all notebooks directly with no cloud account needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { showQrDialog = true }, shape = RoundedCornerShape(14.dp)) {
                    Text("Open QR Pairing & Devices")
                }
                if (pairedDevices.isNotEmpty()) {
                    Text(
                        "${pairedDevices.size} paired device(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // --- Seasonal Appearance (Optional) ---
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Seasonal Effects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gentle snowfall", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Optional animated snow across workspace screens.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.snowfallEnabled,
                        onCheckedChange = { enabled -> store.update { it.copy(snowfallEnabled = enabled) } },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Snowfall app icon", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Switch launcher icon to the winter snowfall edition.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.snowfallAppIcon,
                        onCheckedChange = { enabled ->
                            store.update { it.copy(snowfallAppIcon = enabled) }
                            applySnowfallAppIcon(context, enabled)
                        },
                    )
                }
            }
        }

        // --- Privacy Notice ---
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPrivacyDialog = true },
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy Notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Local-first storage, encrypted tokens, zero ads or tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { showPrivacyDialog = true }) { Text("View") }
            }
        }
    }

    if (showAuthDialog) {
        AccountAuthDialog(onDismiss = { showAuthDialog = false })
    }
    if (showQrDialog) {
        QrDevicePairingDialog(
            repo = repo,
            pairedDevices = pairedDevices,
            onDismiss = { showQrDialog = false },
        )
    }
    if (showPrivacyDialog) {
        PrivacyNoticeDialog(onDismiss = { showPrivacyDialog = false })
    }
    if (showDevComposer) {
        DevBroadcastComposerDialog(onDismiss = { showDevComposer = false })
    }
}

@Composable
private fun AccountAuthDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isSignUp) "Create Account" else "Sign In", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Optional local profile secured with PBKDF2 + Android Keystore encryption.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isSignUp) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { isSignUp = !isSignUp; error = "" }) {
                        Text(if (isSignUp) "Have an account?" else "New here? Sign up")
                    }
                    Button(
                        enabled = !busy,
                        onClick = {
                            busy = true; error = ""
                            scope.launch {
                                val res = if (isSignUp) AccountManager.signUp(context, email, name, password)
                                else AccountManager.signIn(context, email, password)
                                busy = false
                                res.onSuccess { onDismiss() }.onFailure { error = it.message ?: "Failed" }
                            }
                        },
                    ) {
                        Text(if (isSignUp) "Create" else "Sign In")
                    }
                }
            }
        }
    }
}

@Composable
private fun QrDevicePairingDialog(
    repo: Repository,
    pairedDevices: List<PairedDevice>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { SettingsStore.get(context) }
    var pairUri by remember { mutableStateOf("") }
    var remoteCodeInput by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Waiting for another device on the same Wi-Fi...") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        pairUri = withContext(Dispatchers.IO) { LanPairSync.startServer(repo).orEmpty() }
        if (pairUri.isBlank()) {
            status = "Connect to a Wi-Fi network or hotspot to generate a live pairing QR code."
        }
    }
    DisposableEffect(Unit) {
        onDispose { LanPairSync.stopServer() }
    }

    val qrBitmap = remember(pairUri) {
        if (pairUri.isBlank()) null else QrCodeGenerator.toBitmap(pairUri, scale = 8, quietZone = 3)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.animatedAiBorder(cornerRadius = 26.dp, strokeWidth = 1.8.dp, alpha = 0.8f),
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Pair Devices via QR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(8.dp),
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Device pairing QR code",
                            modifier = Modifier.size(196.dp),
                        )
                    }
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("ProNotes Pair Code", pairUri))
                        status = "Pairing code copied!"
                    }) {
                        Text("Copy Pairing Code")
                    }
                }
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedTextField(
                    value = remoteCodeInput,
                    onValueChange = { remoteCodeInput = it },
                    label = { Text("Paste pairing code from other device") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = !busy && remoteCodeInput.isNotBlank(),
                    onClick = {
                        busy = true; status = "Syncing notebooks..."
                        scope.launch {
                            val res = LanPairSync.syncWithPeer(context, repo, remoteCodeInput)
                            status = res.message
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (busy) "Syncing..." else "Connect & Sync All Notes")
                }

                if (pairedDevices.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Connected Devices", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    pairedDevices.forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    if (dev.lastSyncAt > 0L) "Last: ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(dev.lastSyncAt))}" else "Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    status = "Syncing with ${dev.name}..."
                                    status = LanPairSync.syncWithPeer(context, repo, dev.pairUri).message
                                }
                            }) { Text("Sync") }
                            TextButton(onClick = {
                                val next = pairedDevices.filterNot { it.id == dev.id }
                                store.update { it.copy(pairedDevicesJson = AccountManager.encodePairedDevices(next)) }
                            }) { Text("Remove") }
                        }
                    }
                }
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        }
    }
}

@Composable
fun PrivacyNoticeDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Privacy Notice") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Local-first by default: Your notebooks, ink strokes, PDFs, and recordings stay on your device encrypted with Android Keystore AES-256-GCM when enabled.")
                Text("2. Optional cloud sync: When you connect Google Drive, OneDrive, WebDAV, or a linked folder, notes are uploaded directly to your chosen storage. ProNotes never stores your notes on developer servers.")
                Text("3. QR device pairing: Direct device sync happens strictly over your local Wi-Fi network using a temporary per-session token.")
                Text("4. Accounts & tokens: Accounts are completely optional. Passwords use salted PBKDF2-HMAC-SHA256 hashing; cloud tokens and secrets are encrypted in SecureVault.")
                Text("5. Developer messages & quotes: The app optionally checks a public static JSON feed for announcements and fetches inspirational quotes with zero personal tracking, ads, or analytics.")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Understood") }
        },
    )
}

@Composable
private fun DevBroadcastComposerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("INFO") }
    var repoSlug by remember { mutableStateOf("ItzNikk/ProNotes") }
    var ghToken by remember { mutableStateOf(AccountManager.readSecret(context, "dev_gh_token")) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Developer Broadcast", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INFO", "UPDATE", "ALERT").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                OutlinedTextField(value = repoSlug, onValueChange = { repoSlug = it }, label = { Text("GitHub Repo (owner/repo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = ghToken,
                    onValueChange = { ghToken = it; AccountManager.saveSecret(context, "dev_gh_token", it) },
                    label = { Text("GitHub PAT (contents:write, encrypted)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val msg = DevMessage(id = UUID.randomUUID().toString(), title = title, body = body, priority = priority)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("dev-messages.json", DevMessages.buildSnippetJson(msg)))
                        status = "JSON copied to clipboard."
                    }, modifier = Modifier.weight(1f)) { Text("Copy JSON") }
                    Button(
                        enabled = !busy && title.isNotBlank() && body.isNotBlank(),
                        onClick = {
                            busy = true; status = "Publishing..."
                            val msg = DevMessage(id = UUID.randomUUID().toString(), title = title, body = body, priority = priority)
                            scope.launch {
                                val res = DevMessages.publishToGitHub(repoSlug, "main", ghToken, msg)
                                busy = false
                                status = res.getOrElse { "Error: ${it.message}" }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Publish") }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Close") }
            }
        }
    }
}
