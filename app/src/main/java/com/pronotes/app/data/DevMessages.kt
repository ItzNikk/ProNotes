package com.pronotes.app.data

import android.content.Context
import com.pronotes.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

@Serializable
data class DevMessage(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis(),
    val priority: String = "INFO", // INFO, UPDATE, ALERT
    val actionLabel: String = "",
    val actionUrl: String = "",
)

@Serializable
data class DevMessagesFeed(
    val version: Int = 1,
    val messages: List<DevMessage> = emptyList(),
)

/**
 * Fetches developer broadcast messages from the configured GitHub raw JSON feed
 * and lets the authenticated developer (matching BuildConfig.DEV_ADMIN_EMAIL_HASH)
 * compose and publish new messages directly to the repo via a GitHub PAT stored in SecureVault.
 */
object DevMessages {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }
    private val _activeMessage = MutableStateFlow<DevMessage?>(null)
    val activeMessage: StateFlow<DevMessage?> = _activeMessage

    fun isConfiguredAdmin(email: String): Boolean {
        val expectedHash = BuildConfig.DEV_ADMIN_EMAIL_HASH.trim().lowercase()
        if (expectedHash.isBlank() || email.isBlank()) return false
        val actualHash = AccountManager.sha256Hex(email.trim().lowercase())
        return actualHash.equals(expectedHash, ignoreCase = true)
    }

    suspend fun fetchLatest(context: Context): DevMessage? = withContext(Dispatchers.IO) {
        val feedUrl = BuildConfig.DEV_MESSAGES_URL.trim()
        if (feedUrl.isBlank()) return@withContext null
        val raw = runCatching {
            val conn = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 6000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            val text = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else null
            conn.disconnect()
            text
        }.getOrNull() ?: return@withContext null

        val feed = runCatching {
            json.decodeFromString(DevMessagesFeed.serializer(), raw)
        }.getOrNull() ?: return@withContext null

        val dismissed = SettingsStore.get(context).settings.value.dismissedDevMessageIds
            .split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        val next = feed.messages
            .filter { it.id.isNotBlank() && it.id !in dismissed && (it.title.isNotBlank() || it.body.isNotBlank()) }
            .maxByOrNull { it.createdAt }

        _activeMessage.value = next
        next
    }

    fun dismiss(context: Context, id: String) {
        val store = SettingsStore.get(context)
        val existing = store.settings.value.dismissedDevMessageIds
            .split(',').map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        existing.add(id)
        store.update { it.copy(dismissedDevMessageIds = existing.joinToString(",")) }
        if (_activeMessage.value?.id == id) _activeMessage.value = null
    }

    fun buildSnippetJson(message: DevMessage): String =
        json.encodeToString(DevMessagesFeed.serializer(), DevMessagesFeed(messages = listOf(message)))

    /**
     * Publishes a message directly to `dev-messages.json` in GitHub using a Personal Access Token
     * stored encrypted on the developer's device. Returns a human-readable status.
     */
    suspend fun publishToGitHub(
        repoSlug: String,
        branch: String,
        githubToken: String,
        newMessage: DevMessage,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRepo = repoSlug.trim().trim('/')
            require(cleanRepo.contains('/')) { "Use owner/repo format (e.g. ItzNikk/ProNotes)." }
            require(githubToken.isNotBlank()) { "Add your GitHub token first." }
            val apiUrl = "https://api.github.com/repos/$cleanRepo/contents/dev-messages.json?ref=$branch"

            var existingSha: String? = null
            var existingList = emptyList<DevMessage>()
            val getConn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("Authorization", "Bearer $githubToken")
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (getConn.responseCode in 200..299) {
                val body = getConn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val obj = json.parseToJsonElement(body) as? kotlinx.serialization.json.JsonObject
                existingSha = obj?.get("sha")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                val b64 = obj?.get("content")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                    ?.replace("\n", "")?.replace("\r", "")
                if (!b64.isNullOrBlank()) {
                    val decoded = String(Base64.getDecoder().decode(b64), Charsets.UTF_8)
                    existingList = runCatching {
                        json.decodeFromString(DevMessagesFeed.serializer(), decoded).messages
                    }.getOrDefault(emptyList())
                }
            }
            getConn.disconnect()

            val updatedFeed = DevMessagesFeed(
                version = 1,
                messages = (listOf(newMessage) + existingList).take(25),
            )
            val contentJson = json.encodeToString(DevMessagesFeed.serializer(), updatedFeed)
            val contentB64 = Base64.getEncoder().encodeToString(contentJson.toByteArray(Charsets.UTF_8))

            val shaPart = if (!existingSha.isNullOrBlank()) ""","sha":"$existingSha"""" else ""
            val payload = """{"message":"Broadcast: ${newMessage.title.replace("\"", "'")}","content":"$contentB64","branch":"$branch"$shaPart}"""

            val putConn = (URL("https://api.github.com/repos/$cleanRepo/contents/dev-messages.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 8000
                readTimeout = 15000
                setRequestProperty("Authorization", "Bearer $githubToken")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            OutputStreamWriter(putConn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            val code = putConn.responseCode
            putConn.disconnect()
            if (code !in 200..299) {
                error("GitHub API returned HTTP $code")
            }
            "Broadcast published! Users will see it shortly."
        }
    }
}
