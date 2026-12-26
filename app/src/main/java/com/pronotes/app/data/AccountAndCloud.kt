package com.pronotes.app.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class CloudProviderType(val id: String, val label: String) {
    NONE("NONE", "Off"),
    SAF_FOLDER("SAF_FOLDER", "Linked Folder"),
    GOOGLE_DRIVE("GOOGLE_DRIVE", "Google Drive"),
    ONEDRIVE("ONEDRIVE", "OneDrive"),
    WEBDAV("WEBDAV", "WebDAV");

    companion object {
        fun fromId(id: String): CloudProviderType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

@Serializable
data class LocalAccountRecord(
    val email: String,
    val displayName: String,
    val saltB64: String,
    val passwordHashB64: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
data class PairedDevice(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val pairUri: String,
    val lastSyncAt: Long = 0L,
)

@Serializable
data class SyncNoteEntry(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val contentHash: String = "",
    val fileName: String = "",
)

@Serializable
data class SyncManifest(
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val deviceId: String = "",
    val deviceName: String = Build.MODEL ?: "Android Device",
    val notebooks: Map<String, SyncNoteEntry> = emptyMap(),
)

data class SyncResult(
    val success: Boolean,
    val uploaded: Int = 0,
    val downloaded: Int = 0,
    val conflicts: Int = 0,
    val mergedFolders: Int = 0,
    val message: String,
)

/**
 * Optional, local-first account manager backed by PBKDF2WithHmacSHA256 + SecureVault.
 * Users never have to create an account to use ProNotes.
 */
object AccountManager {
    private const val PREFS = "pronotes_account_vault"
    private const val KEY_ACCOUNTS = "accounts_enc"
    private const val KEY_DEVICE_ID = "device_id"
    private const val ITERATIONS = 120_000
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun deviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    fun deviceName(): String {
        val brand = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        return if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model".trim().ifBlank { "Android Device" }
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun pbkdf2(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun loadAccounts(context: Context): MutableList<LocalAccountRecord> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val enc = prefs.getString(KEY_ACCOUNTS, null).orEmpty()
        if (enc.isBlank()) return mutableListOf()
        val raw = SecureVault.decryptStringToken(context, enc)
        if (raw.isBlank()) return mutableListOf()
        return runCatching {
            json.decodeFromString(ListSerializer(LocalAccountRecord.serializer()), raw).toMutableList()
        }.getOrDefault(mutableListOf())
    }

    private fun saveAccounts(context: Context, list: List<LocalAccountRecord>) {
        val raw = json.encodeToString(ListSerializer(LocalAccountRecord.serializer()), list)
        val enc = SecureVault.encryptStringToken(context, raw)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACCOUNTS, enc)
            .apply()
    }

    suspend fun signUp(
        context: Context,
        email: String,
        displayName: String,
        password: String,
    ): Result<LocalAccountRecord> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains('@') || !cleanEmail.contains('.')) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        val accounts = loadAccounts(context)
        if (accounts.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
            return@withContext Result.failure(IllegalStateException("An account with this email already exists on this device. Try signing in."))
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(password, salt)
        val record = LocalAccountRecord(
            email = cleanEmail,
            displayName = displayName.trim().ifBlank { cleanEmail.substringBefore('@') },
            saltB64 = Base64.getEncoder().encodeToString(salt),
            passwordHashB64 = Base64.getEncoder().encodeToString(hash),
        )
        accounts.add(record)
        saveAccounts(context, accounts)
        SettingsStore.get(context).update {
            it.copy(accountEmail = record.email, accountDisplayName = record.displayName)
        }
        Result.success(record)
    }

    suspend fun signIn(
        context: Context,
        email: String,
        password: String,
    ): Result<LocalAccountRecord> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val accounts = loadAccounts(context)
        val match = accounts.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
            ?: return@withContext Result.failure(IllegalArgumentException("No local account found for $cleanEmail. Create one first."))
        val salt = Base64.getDecoder().decode(match.saltB64)
        val expected = Base64.getDecoder().decode(match.passwordHashB64)
        val actual = pbkdf2(password, salt)
        if (!MessageDigest.isEqual(expected, actual)) {
            return@withContext Result.failure(IllegalArgumentException("Incorrect password."))
        }
        SettingsStore.get(context).update {
            it.copy(accountEmail = match.email, accountDisplayName = match.displayName)
        }
        Result.success(match)
    }

    fun signOut(context: Context) {
        SettingsStore.get(context).update {
            it.copy(accountEmail = "", accountDisplayName = "")
        }
    }

    fun saveSecret(context: Context, key: String, value: String) {
        val enc = if (value.isBlank()) "" else SecureVault.encryptStringToken(context, value)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("secret_$key", enc)
            .apply()
    }

    fun readSecret(context: Context, key: String): String {
        val enc = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("secret_$key", null)
            .orEmpty()
        return if (enc.isBlank()) "" else SecureVault.decryptStringToken(context, enc)
    }

    fun parsePairedDevices(raw: String): List<PairedDevice> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(PairedDevice.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun encodePairedDevices(list: List<PairedDevice>): String =
        json.encodeToString(ListSerializer(PairedDevice.serializer()), list)
}

/** Abstraction for real two-way cloud storage backends. */
interface CloudRemoteStore {
    suspend fun readText(fileName: String): String?
    suspend fun writeText(fileName: String, content: String): Boolean
}

/** Two-way SAF folder remote store (Google Drive / OneDrive / Syncthing synced folder or local storage). */
class SafRemoteStore(
    private val context: Context,
    private val treeUri: Uri,
) : CloudRemoteStore {
    private fun findDoc(parentDocId: String, displayName: String): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        return runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    if (c.getString(1) == displayName) {
                        return@use DocumentsContract.buildDocumentUriUsingTree(treeUri, c.getString(0))
                    }
                }
                null
            }
        }.getOrNull()
    }

    override suspend fun readText(fileName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = findDoc(parentDocId, fileName) ?: return@runCatching null
            context.contentResolver.openInputStream(docUri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
        }.getOrNull()
    }

    override suspend fun writeText(fileName: String, content: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val targetUri = findDoc(parentDocId, fileName)
                ?: DocumentsContract.createDocument(context.contentResolver, parentDocUri, "application/json", fileName)
                ?: return@runCatching false
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }
}

/** Real WebDAV HTTP client (Nextcloud, ownCloud, Koofr, Synology, etc.). */
class WebDavRemoteStore(
    baseUrl: String,
    private val username: String,
    private val password: String,
    private val folderPath: String = "ProNotes",
) : CloudRemoteStore {
    private val normalizedBase = baseUrl.trim().trimEnd('/')
    private val normalizedFolder = folderPath.trim().trim('/')

    private fun authHeader(): String {
        val creds = "$username:$password"
        return "Basic " + Base64.getEncoder().encodeToString(creds.toByteArray(Charsets.UTF_8))
    }

    private fun fileUrl(fileName: String): String {
        val encodedName = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
        return if (normalizedFolder.isBlank()) "$normalizedBase/$encodedName"
        else "$normalizedBase/$normalizedFolder/$encodedName"
    }

    private fun ensureFolder() {
        if (normalizedFolder.isBlank()) return
        runCatching {
            val conn = (URL("$normalizedBase/$normalizedFolder/").openConnection() as HttpURLConnection).apply {
                requestMethod = "MKCOL"
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("Authorization", authHeader())
            }
            conn.responseCode
            conn.disconnect()
        }
    }

    override suspend fun readText(fileName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(fileUrl(fileName)).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 15000
                setRequestProperty("Authorization", authHeader())
            }
            val code = conn.responseCode
            val result = if (code in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else null
            conn.disconnect()
            result
        }.getOrNull()
    }

    override suspend fun writeText(fileName: String, content: String): Boolean = withContext(Dispatchers.IO) {
        ensureFolder()
        runCatching {
            val conn = (URL(fileUrl(fileName)).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 8000
                readTimeout = 20000
                setRequestProperty("Authorization", authHeader())
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(content) }
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        }.getOrDefault(false)
    }
}

/** Real Google Drive REST API v3 client (uses user's own OAuth access token). */
class GoogleDriveRemoteStore(
    private val accessToken: String,
    private val folderName: String = "ProNotes",
) : CloudRemoteStore {
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var cachedFolderId: String? = null

    private fun open(url: String, method: String = "GET"): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8000
            readTimeout = 20000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }

    private fun findOrCreateFolder(): String? {
        cachedFolderId?.let { return it }
        val q = URLEncoder.encode(
            "name = '$folderName' and mimeType = 'application/vnd.google-apps.folder' and trashed = false",
            "UTF-8",
        )
        val searchConn = open("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)&pageSize=1")
        val searchBody = if (searchConn.responseCode in 200..299) {
            searchConn.inputStream.bufferedReader().readText()
        } else null
        searchConn.disconnect()
        val found = searchBody?.let {
            runCatching {
                json.parseToJsonElement(it).jsonObject["files"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("id")?.jsonPrimitive?.content
            }.getOrNull()
        }
        if (!found.isNullOrBlank()) {
            cachedFolderId = found
            return found
        }
        val createConn = open("https://www.googleapis.com/drive/v3/files?fields=id", "POST").apply {
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        val meta = """{"name":"$folderName","mimeType":"application/vnd.google-apps.folder"}"""
        createConn.outputStream.use { it.write(meta.toByteArray(Charsets.UTF_8)) }
        val createdBody = if (createConn.responseCode in 200..299) {
            createConn.inputStream.bufferedReader().readText()
        } else null
        createConn.disconnect()
        val createdId = createdBody?.let {
            runCatching { json.parseToJsonElement(it).jsonObject["id"]?.jsonPrimitive?.content }.getOrNull()
        }
        if (!createdId.isNullOrBlank()) cachedFolderId = createdId
        return createdId
    }

    private fun findFileId(folderId: String, fileName: String): String? {
        val safeName = fileName.replace("'", "\\'")
        val q = URLEncoder.encode("name = '$safeName' and '$folderId' in parents and trashed = false", "UTF-8")
        val conn = open("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)&pageSize=1")
        val body = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().readText() else null
        conn.disconnect()
        return body?.let {
            runCatching {
                json.parseToJsonElement(it).jsonObject["files"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("id")?.jsonPrimitive?.content
            }.getOrNull()
        }
    }

    override suspend fun readText(fileName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findOrCreateFolder() ?: return@runCatching null
            val fileId = findFileId(folderId, fileName) ?: return@runCatching null
            val conn = open("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            val text = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else null
            conn.disconnect()
            text
        }.getOrNull()
    }

    override suspend fun writeText(fileName: String, content: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findOrCreateFolder() ?: return@runCatching false
            val existingId = findFileId(folderId, fileName)
            val contentBytes = content.toByteArray(Charsets.UTF_8)
            if (existingId != null) {
                val conn = open(
                    "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media",
                    "PATCH",
                ).apply {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                conn.outputStream.use { it.write(contentBytes) }
                val ok = conn.responseCode in 200..299
                conn.disconnect()
                ok
            } else {
                val boundary = "pronotes_${UUID.randomUUID()}"
                val conn = open(
                    "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id",
                    "POST",
                ).apply {
                    doOutput = true
                    setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                }
                val metaJson = """{"name":"$fileName","parents":["$folderId"]}"""
                val out = ByteArrayOutputStream()
                out.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metaJson\r\n".toByteArray(Charsets.UTF_8))
                out.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray(Charsets.UTF_8))
                out.write(contentBytes)
                out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
                conn.outputStream.use { it.write(out.toByteArray()) }
                val ok = conn.responseCode in 200..299
                conn.disconnect()
                ok
            }
        }.getOrDefault(false)
    }
}

/** Real OneDrive Microsoft Graph REST API client (app root folder). */
class OneDriveRemoteStore(
    private val accessToken: String,
    private val folderName: String = "ProNotes",
) : CloudRemoteStore {
    private fun fileEndpoint(fileName: String): String {
        val safeName = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
        val cleanFolder = folderName.trim().trim('/').ifBlank { "ProNotes" }
        return "https://graph.microsoft.com/v1.0/me/drive/special/approot:/$cleanFolder/$safeName:/content"
    }

    override suspend fun readText(fileName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(fileEndpoint(fileName)).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 15000
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            val text = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else null
            conn.disconnect()
            text
        }.getOrNull()
    }

    override suspend fun writeText(fileName: String, content: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(fileEndpoint(fileName)).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 8000
                readTimeout = 20000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conn.outputStream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        }.getOrDefault(false)
    }
}

/**
 * Full two-way incremental sync engine for ProNotes notebooks, folders, tags, and tombstones.
 * Works identically across SAF folders, Google Drive, OneDrive, and WebDAV.
 */
object CloudSyncEngine {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun noteFileName(title: String, id: String): String {
        val clean = title.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "Notebook" }
        return "${clean}_${id.take(8)}.pronotes.json"
    }

    fun buildRemoteStore(context: Context, settings: AppSettings): CloudRemoteStore? {
        return when (CloudProviderType.fromId(settings.cloudProvider)) {
            CloudProviderType.NONE -> null
            CloudProviderType.SAF_FOLDER -> {
                val uriStr = settings.storageFolderUri
                if (uriStr.isBlank()) null
                else runCatching { SafRemoteStore(context, Uri.parse(uriStr)) }.getOrNull()
            }
            CloudProviderType.WEBDAV -> {
                val pass = AccountManager.readSecret(context, "webdav_pass")
                if (settings.webDavUrl.isBlank() || settings.webDavUsername.isBlank() || pass.isBlank()) null
                else WebDavRemoteStore(settings.webDavUrl, settings.webDavUsername, pass, settings.cloudFolderPath)
            }
            CloudProviderType.GOOGLE_DRIVE -> {
                val token = AccountManager.readSecret(context, "gdrive_token")
                if (token.isBlank()) null
                else GoogleDriveRemoteStore(token, settings.cloudFolderPath.ifBlank { "ProNotes" })
            }
            CloudProviderType.ONEDRIVE -> {
                val token = AccountManager.readSecret(context, "onedrive_token")
                if (token.isBlank()) null
                else OneDriveRemoteStore(token, settings.cloudFolderPath.ifBlank { "ProNotes" })
            }
        }
    }

    suspend fun syncNow(
        context: Context,
        repo: Repository,
        store: CloudRemoteStore,
    ): SyncResult = withContext(Dispatchers.IO) {
        runCatching {
            val localLib = repo.library.value
            val remoteManifestRaw = store.readText("sync-manifest.json")
            val remoteManifest = remoteManifestRaw?.let {
                runCatching { json.decodeFromString(SyncManifest.serializer(), it) }.getOrNull()
            }

            val remoteLibRaw = store.readText("library.json")
            val remoteLib = remoteLibRaw?.let {
                runCatching { json.decodeFromString(LibraryIndex.serializer(), it) }.getOrNull()
            }

            // Merge folders cleanly by ID
            val mergedFolders = LinkedHashMap<String, Folder>()
            localLib.folders.forEach { mergedFolders[it.id] = it }
            var foldersAdded = 0
            remoteLib?.folders?.forEach { rf ->
                if (!mergedFolders.containsKey(rf.id)) {
                    mergedFolders[rf.id] = rf
                    foldersAdded++
                }
            }

            val localNoteMap = localLib.notebooks.associateBy { it.id }
            val remoteNoteMap = remoteLib?.notebooks?.associateBy { it.id } ?: emptyMap()
            val allIds = (localNoteMap.keys + remoteNoteMap.keys + (remoteManifest?.notebooks?.keys ?: emptySet()))

            var uploaded = 0
            var downloaded = 0
            var conflicts = 0
            val nextManifestEntries = mutableMapOf<String, SyncNoteEntry>()

            for (id in allIds) {
                val localMeta = localNoteMap[id]
                val remoteMeta = remoteNoteMap[id]
                val remoteEntry = remoteManifest?.notebooks?.get(id)

                val localUpdated = localMeta?.modified ?: 0L
                val remoteUpdated = remoteEntry?.updatedAt ?: remoteMeta?.modified ?: 0L
                val localDeleted = localMeta?.deletedAt
                val remoteDeleted = remoteEntry?.deletedAt ?: remoteMeta?.deletedAt

                if (localMeta != null && remoteEntry == null && remoteMeta == null) {
                    // Only exists locally -> upload
                    if (localDeleted == null) {
                        val docJson = repo.readSerializedNoteDoc(id)
                        val fn = noteFileName(localMeta.title, id)
                        if (store.writeText(fn, docJson)) {
                            uploaded++
                            nextManifestEntries[id] = SyncNoteEntry(
                                id = id,
                                title = localMeta.title,
                                updatedAt = localUpdated,
                                deletedAt = null,
                                contentHash = AccountManager.sha256Hex(docJson),
                                fileName = fn,
                            )
                        }
                    } else {
                        nextManifestEntries[id] = SyncNoteEntry(id, localMeta.title, localUpdated, localDeleted)
                    }
                    continue
                }

                if (localMeta == null && (remoteMeta != null || remoteEntry != null)) {
                    // Only exists remotely -> download if not deleted
                    if (remoteDeleted == null) {
                        val fn = remoteEntry?.fileName?.ifBlank { null }
                            ?: noteFileName(remoteMeta?.title ?: remoteEntry?.title ?: "Notebook", id)
                        val docJson = store.readText(fn)
                        if (!docJson.isNullOrBlank() && docJson != "{}") {
                            repo.writeSerializedNoteDoc(id, docJson)
                            downloaded++
                            nextManifestEntries[id] = remoteEntry ?: SyncNoteEntry(
                                id = id,
                                title = remoteMeta?.title ?: "Notebook",
                                updatedAt = remoteUpdated,
                                contentHash = AccountManager.sha256Hex(docJson),
                                fileName = fn,
                            )
                        }
                    }
                    continue
                }

                if (localMeta != null) {
                    val localJson = if (localDeleted == null) repo.readSerializedNoteDoc(id) else ""
                    val localHash = if (localJson.isNotBlank()) AccountManager.sha256Hex(localJson) else ""
                    val remoteHash = remoteEntry?.contentHash.orEmpty()
                    val fn = remoteEntry?.fileName?.ifBlank { null } ?: noteFileName(localMeta.title, id)

                    if (localHash.isNotEmpty() && localHash == remoteHash) {
                        // Already identical
                        nextManifestEntries[id] = SyncNoteEntry(
                            id = id,
                            title = localMeta.title,
                            updatedAt = maxOf(localUpdated, remoteUpdated),
                            deletedAt = localDeleted ?: remoteDeleted,
                            contentHash = localHash,
                            fileName = fn,
                        )
                    } else if (remoteUpdated > localUpdated + 1000L && remoteDeleted == null) {
                        // Remote is newer -> pull (save conflict copy if both modified differently)
                        val remoteDoc = store.readText(fn)
                        if (!remoteDoc.isNullOrBlank() && remoteDoc != "{}") {
                            if (localJson.isNotBlank() && localJson != "{}" && remoteHash.isNotEmpty() && localHash != remoteHash) {
                                // Create safe conflict backup copy before updating
                                val conflictId = UUID.randomUUID().toString()
                                repo.writeSerializedNoteDoc(conflictId, localJson)
                                conflicts++
                            }
                            repo.writeSerializedNoteDoc(id, remoteDoc)
                            downloaded++
                            nextManifestEntries[id] = SyncNoteEntry(
                                id = id,
                                title = remoteMeta?.title ?: localMeta.title,
                                updatedAt = remoteUpdated,
                                contentHash = AccountManager.sha256Hex(remoteDoc),
                                fileName = fn,
                            )
                        }
                    } else if (localDeleted == null && localJson.isNotBlank() && localJson != "{}") {
                        // Local is newer -> push
                        if (store.writeText(fn, localJson)) {
                            uploaded++
                            nextManifestEntries[id] = SyncNoteEntry(
                                id = id,
                                title = localMeta.title,
                                updatedAt = localUpdated,
                                contentHash = localHash,
                                fileName = fn,
                            )
                        }
                    }
                }
            }

            // Always publish latest merged library + manifest
            val libJson = repo.readSerializedLibraryIndex()
            val libSaved = store.writeText("library.json", libJson)
            val manifest = SyncManifest(
                version = 1,
                updatedAt = System.currentTimeMillis(),
                deviceId = AccountManager.deviceId(context),
                deviceName = AccountManager.deviceName(),
                notebooks = nextManifestEntries,
            )
            val manifestJson = json.encodeToString(SyncManifest.serializer(), manifest)
            val manifestSaved = store.writeText("sync-manifest.json", manifestJson)

            if (!libSaved && !manifestSaved) {
                return@runCatching SyncResult(
                    success = false,
                    message = "Could not write to cloud storage. Check connection and credentials.",
                )
            }
            SettingsStore.get(context).update { it.copy(cloudLastSyncAt = System.currentTimeMillis()) }
            SyncResult(
                success = true,
                uploaded = uploaded,
                downloaded = downloaded,
                conflicts = conflicts,
                mergedFolders = foldersAdded,
                message = "Synced: $uploaded uploaded, $downloaded downloaded" +
                    (if (conflicts > 0) ", $conflicts conflict backup saved" else ""),
            )
        }.getOrElse { e ->
            SyncResult(
                success = false,
                message = "Sync failed: ${e.message ?: "Unknown error"}",
            )
        }
    }
}
