package com.pronotes.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/**
 * Zero-server, real local-Wi-Fi peer-to-peer sync server & client paired via QR code.
 * Encodes `pronotes://pair?h=<ip>&p=<port>&t=<token>&n=<name>` so two devices on the
 * same Wi-Fi/hotspot can connect directly and sync notebooks two-way.
 */
object LanPairSync {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var serverJob: Job? = null
    @Volatile private var activeToken: String = ""
    @Volatile var activePairUri: String = ""
        private set

    fun localIpv4(): String? = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
        for (ni in interfaces) {
            if (!ni.isUp || ni.isLoopback) continue
            for (addr in ni.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    return@runCatching addr.hostAddress
                }
            }
        }
        null
    }.getOrNull()

    fun startServer(repo: Repository): String? {
        stopServer()
        val ip = localIpv4() ?: return null
        val token = UUID.randomUUID().toString().replace("-", "").take(16)
        val socket = runCatching { ServerSocket(0) }.getOrNull() ?: return null
        serverSocket = socket
        activeToken = token
        val port = socket.localPort
        val encName = URLEncoder.encode(AccountManager.deviceName(), "UTF-8")
        val uri = "pronotes://pair?h=$ip&p=$port&t=$token&n=$encName"
        activePairUri = uri

        serverJob = scope.launch {
            while (isActive && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                launch { handleClient(client, repo, token) }
            }
        }
        return uri
    }

    fun stopServer() {
        activeToken = ""
        activePairUri = ""
        runCatching { serverJob?.cancel() }
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(socket: Socket, repo: Repository, token: String) {
        socket.use { s ->
            runCatching {
                s.soTimeout = 10_000
                val input = BufferedInputStream(s.getInputStream())
                val out = BufferedOutputStream(s.getOutputStream())
                val headerBytes = ByteArrayOutputStream()
                var prev3 = 0; var prev2 = 0; var prev1 = 0
                while (headerBytes.size() < 16_384) {
                    val b = input.read()
                    if (b == -1) break
                    headerBytes.write(b)
                    if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) break
                    prev3 = prev2; prev2 = prev1; prev1 = b
                }
                val headerText = headerBytes.toString("UTF-8")
                val lines = headerText.split("\r\n")
                val requestLine = lines.firstOrNull().orEmpty()
                val parts = requestLine.split(' ')
                if (parts.size < 2) return
                val method = parts[0]
                val rawTarget = parts[1]
                val uri = Uri.parse("http://localhost$rawTarget")
                if (uri.getQueryParameter("token") != token) {
                    sendHttp(out, 403, "application/json", """{"error":"unauthorized"}""")
                    return
                }
                val contentLength = lines.drop(1)
                    .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
                    ?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0

                val path = uri.path.orEmpty()
                when {
                    method == "GET" && path == "/library" -> {
                        sendHttp(out, 200, "application/json", repo.readSerializedLibraryIndex())
                    }
                    method == "GET" && path.startsWith("/note/") -> {
                        val noteId = path.removePrefix("/note/").trim()
                        if (noteId.isBlank()) {
                            sendHttp(out, 400, "application/json", """{"error":"missing id"}""")
                        } else {
                            sendHttp(out, 200, "application/json", repo.readSerializedNoteDoc(noteId))
                        }
                    }
                    method == "POST" && path.startsWith("/note/") -> {
                        val noteId = path.removePrefix("/note/").trim()
                        val bodyBytes = readFixedBytes(input, contentLength.coerceAtMost(24 * 1024 * 1024))
                        val bodyStr = bodyBytes.toString(Charsets.UTF_8)
                        if (noteId.isNotBlank() && bodyStr.isNotBlank()) {
                            repo.writeSerializedNoteDoc(noteId, bodyStr)
                            sendHttp(out, 200, "application/json", """{"ok":true}""")
                        } else {
                            sendHttp(out, 400, "application/json", """{"error":"bad payload"}""")
                        }
                    }
                    else -> sendHttp(out, 404, "application/json", """{"error":"not found"}""")
                }
            }
        }
    }

    private fun readFixedBytes(input: BufferedInputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(out, offset, length - offset)
            if (read <= 0) break
            offset += read
        }
        return if (offset == length) out else out.copyOf(offset)
    }

    private fun sendHttp(out: BufferedOutputStream, code: Int, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val status = when (code) {
            200 -> "OK"
            400 -> "Bad Request"
            403 -> "Forbidden"
            else -> "Not Found"
        }
        val header = "HTTP/1.1 $code $status\r\nContent-Type: $contentType; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    /** Connects directly to a paired peer over Wi-Fi and performs two-way notebook sync. */
    suspend fun syncWithPeer(
        context: Context,
        repo: Repository,
        pairUriString: String,
    ): SyncResult = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(pairUriString.trim())
            if (uri.scheme != "pronotes" || uri.host != "pair") {
                return@runCatching SyncResult(false, message = "Invalid ProNotes pairing code.")
            }
            val host = uri.getQueryParameter("h").orEmpty()
            val port = uri.getQueryParameter("p")?.toIntOrNull() ?: 0
            val token = uri.getQueryParameter("t").orEmpty()
            val peerName = uri.getQueryParameter("n")?.ifBlank { null } ?: host
            if (host.isBlank() || port <= 0 || token.isBlank()) {
                return@runCatching SyncResult(false, message = "Incomplete pairing details.")
            }

            val base = "http://$host:$port"
            val remoteLibRaw = httpGet("$base/library?token=$token")
                ?: return@runCatching SyncResult(false, message = "Could not reach $peerName. Ensure both devices share the same Wi-Fi and the QR sheet is open.")
            val remoteLib = runCatching { json.decodeFromString(LibraryIndex.serializer(), remoteLibRaw) }.getOrNull()
                ?: return@runCatching SyncResult(false, message = "Invalid response from $peerName.")

            val localLib = repo.library.value
            val localMap = localLib.notebooks.associateBy { it.id }
            val remoteMap = remoteLib.notebooks.associateBy { it.id }
            val allIds = (localMap.keys + remoteMap.keys)

            var uploaded = 0
            var downloaded = 0
            for (id in allIds) {
                val lm = localMap[id]
                val rm = remoteMap[id]
                when {
                    lm != null && rm == null && lm.deletedAt == null -> {
                        val doc = repo.readSerializedNoteDoc(id)
                        if (doc.isNotBlank() && doc != "{}" && httpPost("$base/note/$id?token=$token", doc)) uploaded++
                    }
                    lm == null && rm != null && rm.deletedAt == null -> {
                        val doc = httpGet("$base/note/$id?token=$token")
                        if (!doc.isNullOrBlank() && doc != "{}") {
                            repo.writeSerializedNoteDoc(id, doc)
                            downloaded++
                        }
                    }
                    lm != null && rm != null && lm.deletedAt == null && rm.deletedAt == null -> {
                        if (rm.modified > lm.modified + 1000L) {
                            val doc = httpGet("$base/note/$id?token=$token")
                            if (!doc.isNullOrBlank() && doc != "{}") {
                                repo.writeSerializedNoteDoc(id, doc)
                                downloaded++
                            }
                        } else if (lm.modified > rm.modified + 1000L) {
                            val doc = repo.readSerializedNoteDoc(id)
                            if (doc.isNotBlank() && doc != "{}" && httpPost("$base/note/$id?token=$token", doc)) uploaded++
                        }
                    }
                }
            }

            // Record paired device in Settings
            val store = SettingsStore.get(context)
            val existing = AccountManager.parsePairedDevices(store.settings.value.pairedDevicesJson).toMutableList()
            val idx = existing.indexOfFirst { it.pairUri == pairUriString.trim() || it.name == peerName }
            val updated = PairedDevice(
                id = if (idx >= 0) existing[idx].id else UUID.randomUUID().toString(),
                name = peerName,
                pairUri = pairUriString.trim(),
                lastSyncAt = System.currentTimeMillis(),
            )
            if (idx >= 0) existing[idx] = updated else existing.add(0, updated)
            store.update { it.copy(pairedDevicesJson = AccountManager.encodePairedDevices(existing), cloudLastSyncAt = System.currentTimeMillis()) }

            SyncResult(
                success = true,
                uploaded = uploaded,
                downloaded = downloaded,
                message = "Synced with $peerName: $uploaded sent, $downloaded received",
            )
        }.getOrElse { e ->
            SyncResult(false, message = "Device sync failed: ${e.message ?: "Connection error"}")
        }
    }

    private fun httpGet(url: String): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 10000
        }
        val body = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else null
        conn.disconnect()
        body
    }.getOrNull()

    private fun httpPost(url: String, body: String): Boolean = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5000
            readTimeout = 15000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val ok = conn.responseCode in 200..299
        conn.disconnect()
        ok
    }.getOrDefault(false)
}
