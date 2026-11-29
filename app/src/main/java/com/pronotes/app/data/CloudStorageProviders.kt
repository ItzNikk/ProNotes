package com.pronotes.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.ui.AppDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CloudStorageProvider(
    val id: String,
    val displayName: String,
    val shortName: String,
    val subtitle: String,
    val accentColor: Long,
    val webUrl: String,
    val allowedHost: String,
    val androidPackage: String,
    val supportsSafFolder: Boolean = false,
) {
    GOOGLE_DRIVE(
        id = "gdrive",
        displayName = "Google Drive",
        shortName = "Drive",
        subtitle = "Direct Google OAuth backups, encrypted .pnbak archives & Drive sharing",
        accentColor = 0xFF1A73E8L,
        webUrl = "https://drive.google.com/drive/my-drive",
        allowedHost = "drive.google.com",
        androidPackage = "com.google.android.apps.docs",
    ),
    ICLOUD_DRIVE(
        id = "icloud",
        displayName = "Apple iCloud Drive",
        shortName = "iCloud",
        subtitle = "Save backup archive & upload directly to iCloud Drive web portal",
        accentColor = 0xFF0A84FFL,
        webUrl = "https://www.icloud.com/iclouddrive",
        allowedHost = "www.icloud.com",
        androidPackage = "",
    ),
    ONEDRIVE(
        id = "onedrive",
        displayName = "Microsoft OneDrive",
        shortName = "OneDrive",
        subtitle = "Send full or encrypted backup directly to OneDrive app or save file",
        accentColor = 0xFF0078D4L,
        webUrl = "https://onedrive.live.com/",
        allowedHost = "onedrive.live.com",
        androidPackage = "com.microsoft.skydrive",
    ),
    DROPBOX(
        id = "dropbox",
        displayName = "Dropbox",
        shortName = "Dropbox",
        subtitle = "Send full or encrypted backup directly to Dropbox app or save file",
        accentColor = 0xFF0061FFL,
        webUrl = "https://www.dropbox.com/home",
        allowedHost = "www.dropbox.com",
        androidPackage = "com.dropbox.android",
    ),
    WEBDAV(
        id = "webdav",
        displayName = "WebDAV Cloud (Nextcloud / NAS)",
        shortName = "WebDAV",
        subtitle = "Direct HTTPS PUT/GET encrypted backup to Nextcloud, OwnCloud, Koofr or NAS",
        accentColor = 0xFF10B981L,
        webUrl = "",
        allowedHost = "",
        androidPackage = "",
    ),
    DEVICE_FOLDER(
        id = "device_folder",
        displayName = "Synced Device Folder (SD / Syncthing)",
        shortName = "Folder",
        subtitle = "Auto-sync notebooks & full backup ZIP into any local or Syncthing folder",
        accentColor = 0xFF8B5CF6L,
        webUrl = "",
        allowedHost = "",
        androidPackage = "",
        supportsSafFolder = true,
    ),
}

data class CloudProviderState(
    val provider: CloudStorageProvider,
    val folderUri: String,
    val folderLabel: String,
    val lastSyncedMs: Long,
) {
    val isFolderLinked: Boolean get() = folderUri.isNotBlank()
}

data class WebDavConfig(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val remoteFileName: String = "ProNotes-Backup.zip",
) {
    val isConfigured: Boolean get() = serverUrl.isNotBlank()
}

/**
 * Real multi-provider cloud backup manager for Google Drive, Apple iCloud Drive,
 * Microsoft OneDrive, Dropbox, HTTPS WebDAV (Nextcloud/OwnCloud/NAS), and synced local folders.
 * Credentials are stored encrypted via Android Keystore AES-256-GCM ([SecureVault]).
 */
object CloudStorageStore {
    private fun uriKey(p: CloudStorageProvider) = "cloud_provider_uri_${p.id}"
    private fun labelKey(p: CloudStorageProvider) = "cloud_provider_label_${p.id}"
    private fun tsKey(p: CloudStorageProvider) = "cloud_provider_ts_${p.id}"
    private fun autoKey(p: CloudStorageProvider) = "cloud_provider_auto_${p.id}"

    private fun webDavPrefs(context: Context) =
        context.applicationContext.getSharedPreferences("pronotes_webdav", Context.MODE_PRIVATE)

    fun state(context: Context, provider: CloudStorageProvider): CloudProviderState {
        val store = SettingsStore.get(context)
        return CloudProviderState(
            provider = provider,
            folderUri = store.pref(uriKey(provider), ""),
            folderLabel = store.pref(labelKey(provider), ""),
            lastSyncedMs = store.pref(tsKey(provider), "0").toLongOrNull() ?: 0L,
        )
    }

    fun isAutoSync(context: Context, provider: CloudStorageProvider): Boolean =
        SettingsStore.get(context).pref(autoKey(provider), "true") != "false"

    fun setAutoSync(context: Context, provider: CloudStorageProvider, enabled: Boolean) {
        SettingsStore.get(context).setPref(autoKey(provider), if (enabled) "true" else "false")
    }

    fun linkedFolderUris(context: Context): List<String> {
        val store = SettingsStore.get(context)
        return CloudStorageProvider.entries
            .filter { isAutoSync(context, it) }
            .map { store.pref(uriKey(it), "") }
            .filter { it.isNotBlank() }
            .distinct()
    }

    fun allLinkedStates(context: Context): List<CloudProviderState> =
        CloudStorageProvider.entries.map { state(context, it) }.filter { it.isFolderLinked }

    fun linkFolder(context: Context, provider: CloudStorageProvider, uri: Uri): String {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val label = StorageFolderSync.friendlyFolderName(uri)
        val store = SettingsStore.get(context)
        store.setPref(uriKey(provider), uri.toString())
        store.setPref(labelKey(provider), label)
        return label
    }

    fun unlinkFolder(context: Context, provider: CloudStorageProvider) {
        val store = SettingsStore.get(context)
        store.setPref(uriKey(provider), "")
        store.setPref(labelKey(provider), "")
    }

    fun markSynced(context: Context, provider: CloudStorageProvider, timestampMs: Long = System.currentTimeMillis()) {
        SettingsStore.get(context).setPref(tsKey(provider), timestampMs.toString())
    }

    fun loadWebDavConfig(context: Context): WebDavConfig {
        val app = context.applicationContext
        val p = webDavPrefs(app)
        return WebDavConfig(
            serverUrl = SecureVault.getDecryptedPref(app, p, "url"),
            username = SecureVault.getDecryptedPref(app, p, "user"),
            password = SecureVault.getDecryptedPref(app, p, "pass"),
            remoteFileName = p.getString("filename", "ProNotes-Backup.zip").orEmpty().ifBlank { "ProNotes-Backup.zip" },
        )
    }

    fun saveWebDavConfig(context: Context, config: WebDavConfig) {
        val app = context.applicationContext
        val p = webDavPrefs(app)
        val cleanName = config.remoteFileName.trim()
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "ProNotes-Backup.zip" }
        SecureVault.putEncryptedPref(app, p, "url", config.serverUrl.trim())
        SecureVault.putEncryptedPref(app, p, "user", config.username.trim())
        SecureVault.putEncryptedPref(app, p, "pass", config.password)
        p.edit().putString("filename", cleanName).apply()
    }

    /**
     * Validates a user-supplied WebDAV endpoint: strictly enforces HTTPS and blocks loopback /
     * cloud-metadata SSRF targets (`localhost`, `127.0.0.1`, `::1`, `169.254.169.254`).
     */
    fun validateWebDavUrl(rawUrl: String): Result<URL> = runCatching {
        val trimmed = rawUrl.trim()
        require(trimmed.startsWith("https://", ignoreCase = true)) {
            "WebDAV URL must start with https://"
        }
        val parsed = URL(trimmed)
        val host = parsed.host?.lowercase(Locale.ROOT).orEmpty()
        require(host.isNotBlank()) { "WebDAV URL must include a valid host." }
        require(host != "localhost" && host != "127.0.0.1" && host != "::1" && host != "169.254.169.254") {
            "Loopback and metadata addresses are not allowed."
        }
        val addrs = runCatching { InetAddress.getAllByName(host) }.getOrDefault(emptyArray())
        for (a in addrs) {
            require(!a.isLoopbackAddress && !a.isLinkLocalAddress && !a.isAnyLocalAddress) {
                "Blocked unsafe WebDAV target address."
            }
        }
        parsed
    }

    private fun buildWebDavTargetUrl(config: WebDavConfig, fileName: String): URL {
        val base = validateWebDavUrl(config.serverUrl).getOrThrow().toString().trimEnd('/')
        val safeFile = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "ProNotes-Backup.zip" }
        return URL("$base/$safeFile")
    }

    suspend fun uploadWebDavBackup(
        context: Context,
        repo: Repository,
        config: WebDavConfig,
        passphrase: String? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = !passphrase.isNullOrBlank()
            val baseName = config.remoteFileName.substringBeforeLast('.').ifBlank { "ProNotes-Backup" }
            val fileName = if (encrypted) "$baseName.pnbak" else "$baseName.zip"
            val targetUrl = buildWebDavTargetUrl(config, fileName)

            val baos = ByteArrayOutputStream()
            repo.backupEncrypted(baos, passphrase)
            val payload = baos.toByteArray()

            val conn = (targetUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = false
                setRequestProperty("Content-Type", if (encrypted) "application/octet-stream" else "application/zip")
                if (config.username.isNotBlank() || config.password.isNotBlank()) {
                    val token = Base64.encodeToString("${config.username}:${config.password}".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                    setRequestProperty("Authorization", "Basic $token")
                }
            }
            try {
                conn.outputStream.use { it.write(payload); it.flush() }
                val code = conn.responseCode
                check(code in 200..299) { "WebDAV server returned HTTP $code" }
            } finally {
                conn.disconnect()
            }
            markSynced(context, CloudStorageProvider.WEBDAV)
            "Uploaded $fileName (${(payload.size / 1024).coerceAtLeast(1)} KB) to WebDAV."
        }
    }

    suspend fun restoreWebDavBackup(
        context: Context,
        repo: Repository,
        config: WebDavConfig,
        passphrase: String? = null,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = !passphrase.isNullOrBlank()
            val baseName = config.remoteFileName.substringBeforeLast('.').ifBlank { "ProNotes-Backup" }
            val candidates = if (encrypted) listOf("$baseName.pnbak", config.remoteFileName) else listOf(config.remoteFileName, "$baseName.zip")
            var downloaded: ByteArray? = null
            var lastErr = "File not found on WebDAV"
            for (cand in candidates.distinct()) {
                val url = buildWebDavTargetUrl(config, cand)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    instanceFollowRedirects = false
                    if (config.username.isNotBlank() || config.password.isNotBlank()) {
                        val token = Base64.encodeToString("${config.username}:${config.password}".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                        setRequestProperty("Authorization", "Basic $token")
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code in 200..299) {
                        downloaded = conn.inputStream.use { it.readBytes() }
                        break
                    } else {
                        lastErr = "WebDAV HTTP $code for $cand"
                    }
                } finally {
                    conn.disconnect()
                }
            }
            val bytes = downloaded ?: error(lastErr)
            repo.restoreAuto(ByteArrayInputStream(bytes), passphrase)
        }
    }

    /**
     * Builds a real backup archive (`.zip` or AES-256-GCM `.pnbak`) in `cacheDir/exports/`
     * and returns a FileProvider URI ready to hand off directly to OneDrive, Dropbox, Drive,
     * iCloud (via browser/Files), or any installed cloud app.
     */
    suspend fun createShareableBackup(
        context: Context,
        repo: Repository,
        provider: CloudStorageProvider,
        passphrase: String? = null,
    ): Result<Pair<File, Uri>> = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = !passphrase.isNullOrBlank()
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
            val ext = if (encrypted) "pnbak" else "zip"
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "ProNotes-${provider.shortName}-$stamp.$ext")
            FileOutputStream(file).use { fos ->
                repo.backupEncrypted(fos, passphrase)
                fos.flush()
            }
            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
            file to uri
        }
    }

    /**
     * Shares [uri] directly to [provider]'s Android app when installed, or opens the system
     * Share Sheet so the user can pick any cloud drive target with zero dead ends.
     */
    fun dispatchBackupToAppOrShare(
        context: Context,
        provider: CloudStorageProvider,
        uri: Uri,
        isEncrypted: Boolean,
    ): Boolean {
        val mime = if (isEncrypted) "application/octet-stream" else "application/zip"
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Pro Notes Backup")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (provider.androidPackage.isNotBlank()) {
            val installed = runCatching {
                context.packageManager.getLaunchIntentForPackage(provider.androidPackage) != null
            }.getOrDefault(false)
            if (installed) {
                val targeted = Intent(baseIntent).setPackage(provider.androidPackage).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val sent = runCatching { context.startActivity(targeted); true }.getOrDefault(false)
                if (sent) return true
            }
        }
        val chooser = Intent.createChooser(baseIntent, "Send backup to ${provider.displayName}")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(chooser); true }.getOrDefault(false)
    }

    suspend fun exportAllPdfsToFolder(context: Context, treeUri: Uri, repo: Repository): Int = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return@withContext -1
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

        fun findChild(parentDocId: String, displayName: String): Pair<String, Uri>? {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val cols = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            )
            return runCatching {
                resolver.query(childrenUri, cols, null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        if (c.getString(1) == displayName) {
                            val id = c.getString(0)
                            return@use id to DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                        }
                    }
                    null
                }
            }.getOrNull()
        }

        val pdfDirPair = findChild(rootDocId, "ProNotes PDFs")
            ?: runCatching {
                val created = DocumentsContract.createDocument(
                    resolver,
                    rootDocUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    "ProNotes PDFs",
                )
                created?.let { DocumentsContract.getDocumentId(it) to it }
            }.getOrNull()
            ?: (rootDocId to rootDocUri)

        val (targetParentId, targetParentUri) = pdfDirPair
        val notes = repo.library.value.notebooks.filter { it.deletedAt == null }
        var exported = 0
        for (note in notes) {
            val pages = runCatching { repo.loadPages(note.id) }.getOrNull() ?: continue
            if (pages.isEmpty()) continue
            val safeName = note.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "Notebook" } + ".pdf"
            val docUri = findChild(targetParentId, safeName)?.second
                ?: runCatching {
                    DocumentsContract.createDocument(resolver, targetParentUri, "application/pdf", safeName)
                }.getOrNull()
                ?: continue
            val ok = runCatching {
                resolver.openOutputStream(docUri, "wt")?.use { out ->
                    repo.exportPdf(note.id, pages, out)
                }
                true
            }.getOrDefault(false)
            if (ok) exported++
        }
        exported
    }

    fun suggestedBackupFileName(provider: CloudStorageProvider, encrypted: Boolean = false): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val ext = if (encrypted) "pnbak" else "zip"
        return "ProNotes-${provider.shortName}-$date.$ext"
    }

    fun openProvider(context: Context, provider: CloudStorageProvider): Boolean {
        if (provider.androidPackage.isNotBlank()) {
            val appIntent = runCatching {
                context.packageManager.getLaunchIntentForPackage(provider.androidPackage)
            }.getOrNull()
            if (appIntent != null) {
                appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val opened = runCatching { context.startActivity(appIntent); true }.getOrDefault(false)
                if (opened) return true
            }
        }
        if (provider.webUrl.isBlank()) return false
        val parsed = runCatching { Uri.parse(provider.webUrl) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase(Locale.ROOT)
        val host = parsed.host?.lowercase(Locale.ROOT)
        if (scheme != "https" || host != provider.allowedHost) return false
        return CloudSync.openCustomTab(context, parsed)
    }
}

private enum class WebDavConfirmKind { UPLOAD, RESTORE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudStorageProvidersPanel(
    repo: Repository,
    onImportDocuments: ((List<Uri>) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudUser by CloudSync.user.collectAsStateWithLifecycle()
    var refreshTick by remember { mutableIntStateOf(0) }
    var activeProvider by remember { mutableStateOf(CloudStorageProvider.GOOGLE_DRIVE) }
    var busyProvider by remember { mutableStateOf<CloudStorageProvider?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var encryptBackups by remember { mutableStateOf(false) }
    var backupPassphrase by remember { mutableStateOf("") }

    // Pending restore URI when user selects an encrypted .pnbak archive
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreProvider by remember { mutableStateOf<CloudStorageProvider?>(null) }
    var restorePassInput by remember { mutableStateOf("") }

    // WebDAV configuration & explicit confirmation dialog
    var showWebDavDialog by remember { mutableStateOf(false) }
    var webDavConfirm by remember { mutableStateOf<WebDavConfirmKind?>(null) }
    var webDavCfg by remember(refreshTick) { mutableStateOf(CloudStorageStore.loadWebDavConfig(context)) }

    val linkFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val provider = activeProvider
            val label = CloudStorageStore.linkFolder(context, provider, uri)
            refreshTick++
            busyProvider = provider
            scope.launch {
                val synced = runCatching {
                    StorageFolderSync.syncAllNotebooks(context, uri, repo)
                }.getOrElse { -1 }
                busyProvider = null
                if (synced >= 0) {
                    CloudStorageStore.markSynced(context, provider)
                    refreshTick++
                    statusMessage = "Linked $label · synced $synced notebook(s) + full backup ZIP."
                } else {
                    statusMessage = "Linked $label. Tap Sync Now to retry."
                }
            }
        }
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null) {
            val provider = activeProvider
            val pass = if (encryptBackups) backupPassphrase.ifBlank { null } else null
            busyProvider = provider
            scope.launch {
                val err = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            repo.backupEncrypted(out, pass)
                        } ?: error("Unable to open destination file")
                    }.exceptionOrNull()
                }
                busyProvider = null
                if (err == null) {
                    CloudStorageStore.markSynced(context, provider)
                    refreshTick++
                    if (provider == CloudStorageProvider.ICLOUD_DRIVE) {
                        statusMessage = "Backup saved! Opening iCloud Drive so you can upload it directly."
                        CloudStorageStore.openProvider(context, CloudStorageProvider.ICLOUD_DRIVE)
                    } else {
                        statusMessage = "Saved ${if (pass != null) "encrypted " else ""}backup for ${provider.displayName}."
                    }
                } else {
                    statusMessage = "Could not save backup: ${err.message ?: "write error"}"
                }
            }
        }
    }

    fun executeRestore(uri: Uri, provider: CloudStorageProvider, pass: String?) {
        busyProvider = provider
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        repo.restoreAuto(input, pass)
                    } ?: error("Unable to read backup file")
                }
            }
            busyProvider = null
            result.onSuccess { count ->
                statusMessage = "Restored $count notebook(s) from ${provider.displayName}."
            }.onFailure { err ->
                val msg = err.message.orEmpty()
                if (pass == null && (msg.contains("passphrase", ignoreCase = true) || msg.contains("encrypted", ignoreCase = true) || msg.contains("PNBK", ignoreCase = true))) {
                    pendingRestoreUri = uri
                    pendingRestoreProvider = provider
                    statusMessage = "This backup is encrypted — enter passphrase to restore."
                } else {
                    statusMessage = "Could not restore backup: ${msg.ifBlank { "invalid or wrong passphrase" }}"
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            executeRestore(uri, activeProvider, null)
        }
    }

    val openDocsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val provider = activeProvider
            if (onImportDocuments != null) {
                onImportDocuments(uris)
            } else {
                busyProvider = provider
                scope.launch {
                    val result = runCatching { repo.importFiles(uris, null) }
                    busyProvider = null
                    result.onSuccess {
                        statusMessage = "Imported ${uris.size} document(s) into your Library."
                    }.onFailure { err ->
                        statusMessage = "Could not import document: ${err.message ?: "unsupported file"}"
                    }
                }
            }
        }
    }

    // Encrypted .pnbak restore passphrase dialog
    if (pendingRestoreUri != null && pendingRestoreProvider != null) {
        AppDialog(
            onDismissRequest = {
                pendingRestoreUri = null
                pendingRestoreProvider = null
                restorePassInput = ""
            },
            title = { Text("Decrypt Backup (.pnbak)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the passphrase used when creating this encrypted backup.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = restorePassInput,
                        onValueChange = { restorePassInput = it },
                        label = { Text("Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = restorePassInput.isNotBlank(),
                    onClick = {
                        val u = pendingRestoreUri!!
                        val p = pendingRestoreProvider!!
                        val pass = restorePassInput
                        pendingRestoreUri = null
                        pendingRestoreProvider = null
                        restorePassInput = ""
                        executeRestore(u, p, pass)
                    },
                    shape = CircleShape,
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingRestoreUri = null
                    pendingRestoreProvider = null
                    restorePassInput = ""
                }) { Text("Cancel") }
            },
        )
    }

    // WebDAV configuration dialog
    if (showWebDavDialog) {
        var urlInput by remember { mutableStateOf(webDavCfg.serverUrl) }
        var userInput by remember { mutableStateOf(webDavCfg.username) }
        var passInput by remember { mutableStateOf(webDavCfg.password) }
        var fileInput by remember { mutableStateOf(webDavCfg.remoteFileName) }
        var davError by remember { mutableStateOf("") }

        AppDialog(
            onDismissRequest = { showWebDavDialog = false },
            title = { Text("Configure WebDAV Cloud", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Works with Nextcloud, OwnCloud, Koofr, Synology NAS, or any HTTPS WebDAV server. Credentials are encrypted with Android Keystore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it; davError = "" },
                        label = { Text("HTTPS Folder URL") },
                        placeholder = { Text("https://cloud.example.com/remote.php/dav/files/user/ProNotes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = userInput,
                        onValueChange = { userInput = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = passInput,
                        onValueChange = { passInput = it },
                        label = { Text("App Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = fileInput,
                        onValueChange = { fileInput = it },
                        label = { Text("Backup File Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (davError.isNotBlank()) {
                        Text(davError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val valid = CloudStorageStore.validateWebDavUrl(urlInput)
                        if (valid.isFailure) {
                            davError = valid.exceptionOrNull()?.message ?: "Invalid HTTPS WebDAV URL"
                            return@Button
                        }
                        val next = WebDavConfig(urlInput.trim(), userInput.trim(), passInput, fileInput.trim().ifBlank { "ProNotes-Backup.zip" })
                        CloudStorageStore.saveWebDavConfig(context, next)
                        webDavCfg = next
                        refreshTick++
                        showWebDavDialog = false
                        statusMessage = "WebDAV server saved securely."
                    },
                    shape = CircleShape,
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showWebDavDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Explicit confirmation before WebDAV Upload / Restore
    webDavConfirm?.let { kind ->
        AppDialog(
            onDismissRequest = { webDavConfirm = null },
            title = {
                Text(
                    if (kind == WebDavConfirmKind.UPLOAD) "Confirm WebDAV Backup" else "Restore from WebDAV?",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    if (kind == WebDavConfirmKind.UPLOAD) {
                        "Upload and update '${webDavCfg.remoteFileName}' on ${webDavCfg.serverUrl}?"
                    } else {
                        "Download and merge '${webDavCfg.remoteFileName}' from ${webDavCfg.serverUrl} into your library?"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val act = kind
                        webDavConfirm = null
                        busyProvider = CloudStorageProvider.WEBDAV
                        val pass = if (encryptBackups) backupPassphrase.ifBlank { null } else null
                        scope.launch {
                            if (act == WebDavConfirmKind.UPLOAD) {
                                CloudStorageStore.uploadWebDavBackup(context, repo, webDavCfg, pass)
                                    .onSuccess { statusMessage = it; refreshTick++ }
                                    .onFailure { statusMessage = "WebDAV upload failed: ${it.message}" }
                            } else {
                                CloudStorageStore.restoreWebDavBackup(context, repo, webDavCfg, pass)
                                    .onSuccess { statusMessage = "Restored $it notebook(s) from WebDAV." }
                                    .onFailure { statusMessage = "WebDAV restore failed: ${it.message}" }
                            }
                            busyProvider = null
                        }
                    },
                    shape = CircleShape,
                ) { Text(if (kind == WebDavConfirmKind.UPLOAD) "Upload Now" else "Restore") }
            },
            dismissButton = {
                TextButton(onClick = { webDavConfirm = null }) { Text("Cancel") }
            },
        )
    }

    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Optional AES-256-GCM encryption toggle shared across all backup targets
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = scheme.surfaceContainerLow,
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Lock, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Encrypt cloud backups (.pnbak)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "AES-256-GCM password protection before leaving your device",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = encryptBackups, onCheckedChange = { encryptBackups = it })
                }
                if (encryptBackups) {
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Backup passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (busyProvider != null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
        }

        CloudStorageProvider.entries.forEach { provider ->
            val st = remember(provider, refreshTick) { CloudStorageStore.state(context, provider) }
            val autoSyncOn = remember(provider, refreshTick) { CloudStorageStore.isAutoSync(context, provider) }
            val accent = Color(provider.accentColor)
            val isBusy = busyProvider == provider
            val isConnected = when (provider) {
                CloudStorageProvider.GOOGLE_DRIVE -> cloudUser != null
                CloudStorageProvider.WEBDAV -> webDavCfg.isConfigured
                CloudStorageProvider.DEVICE_FOLDER -> st.isFolderLinked
                else -> st.lastSyncedMs > 0L
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = scheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (isConnected) accent.copy(alpha = 0.42f) else scheme.outlineVariant.copy(alpha = 0.42f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .background(accent.copy(alpha = 0.14f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isConnected) Icons.Rounded.CloudDone else Icons.Rounded.Cloud,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                provider.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = when {
                                provider == CloudStorageProvider.GOOGLE_DRIVE && cloudUser != null ->
                                    "Signed in as ${cloudUser!!.email}"
                                provider == CloudStorageProvider.WEBDAV && webDavCfg.isConfigured ->
                                    webDavCfg.serverUrl.removePrefix("https://")
                                provider == CloudStorageProvider.DEVICE_FOLDER && st.isFolderLinked ->
                                    "Linked: ${st.folderLabel}"
                                else -> provider.subtitle
                            }
                            Text(
                                sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isConnected) accent else scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (st.lastSyncedMs > 0L) {
                                val whenStr = remember(st.lastSyncedMs) {
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                        .format(Date(st.lastSyncedMs))
                                }
                                Text(
                                    "Last backup $whenStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (provider == CloudStorageProvider.DEVICE_FOLDER && st.isFolderLinked) {
                            Switch(
                                checked = autoSyncOn,
                                onCheckedChange = { enabled ->
                                    CloudStorageStore.setAutoSync(context, provider, enabled)
                                    refreshTick++
                                },
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (provider) {
                            CloudStorageProvider.GOOGLE_DRIVE -> {
                                FilledTonalButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        if (cloudUser != null) CloudSync.openSignInDialog()
                                        else CloudSync.launchGoogleSignIn(context)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = accent.copy(alpha = 0.16f),
                                        contentColor = accent,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (cloudUser != null) "Manage Drive Backups" else "Sign in with Google", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        busyProvider = provider
                                        val pass = if (encryptBackups) backupPassphrase.ifBlank { null } else null
                                        scope.launch {
                                            CloudStorageStore.createShareableBackup(context, repo, provider, pass)
                                                .onSuccess { (_, uri) ->
                                                    CloudStorageStore.markSynced(context, provider)
                                                    refreshTick++
                                                    CloudStorageStore.dispatchBackupToAppOrShare(context, provider, uri, pass != null)
                                                    statusMessage = "Prepared backup to send to Google Drive."
                                                }
                                                .onFailure { statusMessage = "Backup failed: ${it.message}" }
                                            busyProvider = null
                                        }
                                    },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Rounded.Share, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Send to Drive App", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        activeProvider = provider
                                        restoreBackupLauncher.launch(arrayOf("*/*"))
                                    },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Rounded.Restore, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Restore", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            CloudStorageProvider.ICLOUD_DRIVE -> {
                                FilledTonalButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        activeProvider = provider
                                        val encrypted = encryptBackups && backupPassphrase.isNotBlank()
                                        saveBackupLauncher.launch(CloudStorageStore.suggestedBackupFileName(provider, encrypted))
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = accent.copy(alpha = 0.16f),
                                        contentColor = accent,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save & Upload to iCloud", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        activeProvider = provider
                                        restoreBackupLauncher.launch(arrayOf("*/*"))
                                    },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Rounded.Restore, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Restore (.zip/.pnbak)", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = {
                                        if (!CloudStorageStore.openProvider(context, provider)) {
                                            Toast.makeText(context, "Could not open iCloud Drive.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open iCloud.com", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            CloudStorageProvider.ONEDRIVE, CloudStorageProvider.DROPBOX -> {
                                FilledTonalButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        busyProvider = provider
                                        val pass = if (encryptBackups) backupPassphrase.ifBlank { null } else null
                                        scope.launch {
                                            CloudStorageStore.createShareableBackup(context, repo, provider, pass)
                                                .onSuccess { (_, uri) ->
                                                    CloudStorageStore.markSynced(context, provider)
                                                    refreshTick++
                                                    CloudStorageStore.dispatchBackupToAppOrShare(context, provider, uri, pass != null)
                                                    statusMessage = "Sending backup archive to ${provider.shortName}…"
                                                }
                                                .onFailure { statusMessage = "Backup failed: ${it.message}" }
                                            busyProvider = null
                                        }
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = accent.copy(alpha = 0.16f),
                                        contentColor = accent,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Back up to ${provider.shortName}", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        activeProvider = provider
                                        val encrypted = encryptBackups && backupPassphrase.isNotBlank()
                                        saveBackupLauncher.launch(CloudStorageStore.suggestedBackupFileName(provider, encrypted))
                                    },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Save File", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        activeProvider = provider
                                        restoreBackupLauncher.launch(arrayOf("*/*"))
                                    },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Rounded.Restore, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Restore", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(onClick = { CloudStorageStore.openProvider(context, provider) }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            CloudStorageProvider.WEBDAV -> {
                                FilledTonalButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        if (webDavCfg.isConfigured) webDavConfirm = WebDavConfirmKind.UPLOAD
                                        else showWebDavDialog = true
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = accent.copy(alpha = 0.16f),
                                        contentColor = accent,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (webDavCfg.isConfigured) "Upload Backup" else "Set Up WebDAV", style = MaterialTheme.typography.labelMedium)
                                }
                                if (webDavCfg.isConfigured) {
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = { webDavConfirm = WebDavConfirmKind.RESTORE },
                                        shape = CircleShape,
                                    ) {
                                        Icon(Icons.Rounded.Restore, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Restore", style = MaterialTheme.typography.labelMedium)
                                    }
                                    TextButton(onClick = { showWebDavDialog = true }) {
                                        Text("Edit Server", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            CloudStorageProvider.DEVICE_FOLDER -> {
                                if (st.isFolderLinked) {
                                    FilledTonalButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            busyProvider = provider
                                            scope.launch {
                                                val synced = runCatching {
                                                    StorageFolderSync.syncAllNotebooks(context, Uri.parse(st.folderUri), repo)
                                                }.getOrElse { -1 }
                                                busyProvider = null
                                                if (synced >= 0) {
                                                    CloudStorageStore.markSynced(context, provider)
                                                    refreshTick++
                                                    statusMessage = "Synced $synced notebook(s) + ProNotes-Latest-Backup.zip."
                                                } else {
                                                    statusMessage = "Folder permission expired. Tap Relink Folder."
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = accent.copy(alpha = 0.16f),
                                            contentColor = accent,
                                        ),
                                    ) {
                                        Icon(Icons.Rounded.Sync, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sync Now", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            busyProvider = provider
                                            scope.launch {
                                                val exported = runCatching {
                                                    CloudStorageStore.exportAllPdfsToFolder(context, Uri.parse(st.folderUri), repo)
                                                }.getOrElse { -1 }
                                                busyProvider = null
                                                if (exported >= 0) {
                                                    CloudStorageStore.markSynced(context, provider)
                                                    refreshTick++
                                                    statusMessage = "Exported $exported PDF(s) to ProNotes PDFs."
                                                } else {
                                                    statusMessage = "Could not export PDFs. Relink folder to refresh access."
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                    ) {
                                        Icon(Icons.Rounded.Backup, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Export PDFs", style = MaterialTheme.typography.labelMedium)
                                    }
                                    TextButton(
                                        onClick = {
                                            CloudStorageStore.unlinkFolder(context, provider)
                                            refreshTick++
                                            statusMessage = "Unlinked device folder."
                                        },
                                    ) {
                                        Icon(Icons.Rounded.LinkOff, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Unlink", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    FilledTonalButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            activeProvider = provider
                                            linkFolderLauncher.launch(null)
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = accent.copy(alpha = 0.16f),
                                            contentColor = accent,
                                        ),
                                    ) {
                                        Icon(Icons.Rounded.FolderSpecial, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Link Local Folder", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        activeProvider = provider
                                        openDocsLauncher.launch(arrayOf("*/*"))
                                    },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Import Docs", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.08f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                Text(
                    msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                )
            }
        }
    }
}

@Composable
fun CloudStorageDialog(
    repo: Repository,
    onImportDocuments: (List<Uri>) -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cloud Backups & Storage") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                CloudStorageProvidersPanel(
                    repo = repo,
                    onImportDocuments = { uris ->
                        onDismiss()
                        onImportDocuments(uris)
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
