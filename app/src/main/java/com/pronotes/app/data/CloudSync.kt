package com.pronotes.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.BuildConfig
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class CloudUser(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
)

data class DriveBackupFile(
    val id: String,
    val name: String,
    val modifiedTime: String,
    val sizeBytes: Long,
)

data class CollabRoomInfo(
    val roomId: String,
    val title: String,
    val ownerId: String,
    val createdAt: Long = 0L,
)

data class CollabMemberInfo(
    val uid: String,
    val displayName: String,
    val color: String,
    val lastSeen: Long,
)

data class CollabChatMsg(
    val id: String,
    val authorId: String,
    val authorName: String,
    val text: String,
    val createdAt: Long,
    val replyToId: String = "",
    val replyPreview: String = "",
    val reactions: Map<String, Int> = emptyMap(),
    val pinned: Boolean = false,
)

data class CollabSharedNote(
    val id: String,
    val kind: String,
    val authorId: String,
    val pageIdx: Int,
    val updatedAt: Long,
    val summary: String,
    val itemsJson: String,
)

data class CollabSharedFile(
    val id: String,
    val authorName: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long = 0L,
    val createdAt: Long = 0L,
    val isDriveLink: Boolean = false,
)

data class SavedStudyRoom(
    val roomId: String,
    val title: String,
    val joinedAt: Long,
)

/**
 * Real Google OAuth 2.0 (Authorization Code + PKCE) + Google Drive API v3 Backup & Sync,
 * with Android Keystore AES-256-GCM encrypted token persistence and Live Study Room collab.
 */
object CloudSync {
    private val PROJECT_ID: String get() = BuildConfig.CLOUD_PROJECT_ID.trim()
    private val DB_ID: String get() = BuildConfig.CLOUD_DB_ID.trim().ifBlank { "(default)" }
    private val API_KEY: String get() = BuildConfig.CLOUD_API_KEY.trim()
    private val BUILD_GOOGLE_CLIENT_ID: String get() = BuildConfig.GOOGLE_CLIENT_ID.trim()

    private const val REDIRECT_URI = "com.pronotes.app://auth"
    private const val OAUTH_SCOPE =
        "openid https://www.googleapis.com/auth/userinfo.email https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/drive.file"
    private const val DRIVE_FOLDER_NAME = "ProNotes Backups"
    private const val DRIVE_SYNC_SNAPSHOT_NAME = "ProNotes_Sync_Latest.zip"
    private const val FREE_RELAY_BASE = "https://ntfy.sh"

    private val isCustomFirebaseConfigured: Boolean
        get() = PROJECT_ID.isNotBlank() && API_KEY.isNotBlank()

    private val fsBase: String
        get() = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/$DB_ID/documents"

    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var cachedAppContext: Context? = null

    private val _user = MutableStateFlow<CloudUser?>(null)
    val user: StateFlow<CloudUser?> = _user

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status

    private val _signInDialogOpen = MutableStateFlow(false)
    val signInDialogOpen: StateFlow<Boolean> = _signInDialogOpen

    private val _driveBackups = MutableStateFlow<List<DriveBackupFile>>(emptyList())
    val driveBackups: StateFlow<List<DriveBackupFile>> = _driveBackups

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("cloud_auth", Context.MODE_PRIVATE)

    fun init(context: Context) {
        val app = context.applicationContext
        cachedAppContext = app
        val p = prefs(app)
        val uid = p.getString("uid", "").orEmpty()
        val email = p.getString("email", "").orEmpty()
        val name = p.getString("displayName", "").orEmpty()
        val accessTok = SecureVault.getDecryptedPref(app, p, "accessToken")
        val idTok = SecureVault.getDecryptedPref(app, p, "idToken")
        if (uid.isNotBlank() && (accessTok.isNotBlank() || idTok.isNotBlank())) {
            _user.value = CloudUser(uid, email, name, p.getString("photoUrl", "").orEmpty())
        }
    }

    fun openSignInDialog() {
        _signInDialogOpen.value = true
    }

    fun requestSignIn() {
        _signInDialogOpen.value = true
    }

    fun dismissSignInDialog() {
        _signInDialogOpen.value = false
    }

    fun savedCustomClientId(context: Context): String =
        SecureVault.getDecryptedPref(context.applicationContext, prefs(context), "custom_google_client_id")

    fun saveCustomClientId(context: Context, clientId: String) {
        SecureVault.putEncryptedPref(context.applicationContext, prefs(context), "custom_google_client_id", clientId.trim())
    }

    fun effectiveGoogleClientId(context: Context): String =
        BUILD_GOOGLE_CLIENT_ID.ifBlank { savedCustomClientId(context) }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun generatePkceVerifier(): String {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun pkceChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateRoomCode(): String {
        val partA = (100..999).random()
        val partB = (100..999).random()
        return "$partA-$partB"
    }

    fun ensureRoomParticipant(context: Context, preferredName: String = ""): CloudUser {
        _user.value?.let { existing ->
            if (preferredName.isNotBlank() && existing.displayName != preferredName) {
                val updated = existing.copy(displayName = preferredName.trim())
                _user.value = updated
                return updated
            }
            return existing
        }
        val p = prefs(context)
        val savedGuestUid = p.getString("guest_uid", "").orEmpty().ifBlank {
            "scholar_" + UUID.randomUUID().toString().replace("-", "").take(8)
        }
        val savedGuestName = preferredName.trim().ifBlank {
            p.getString("guest_name", "").orEmpty().ifBlank { "Scholar #${savedGuestUid.takeLast(4).uppercase()}" }
        }
        p.edit().putString("guest_uid", savedGuestUid).putString("guest_name", savedGuestName).apply()
        return CloudUser(
            uid = savedGuestUid,
            email = "$savedGuestUid@studyroom.local",
            displayName = savedGuestName,
            photoUrl = "",
        )
    }

    /** Opens a URL in Chrome Custom Tabs when available, falling back smoothly to the default browser. */
    fun openCustomTab(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val extras = android.os.Bundle().apply {
                putBinder("android.support.customtabs.extra.SESSION", null)
                putInt("android.support.customtabs.extra.TOOLBAR_COLOR", 0xFF0A0D14.toInt())
                putInt("android.support.customtabs.extra.TITLE_VISIBILITY", 1)
            }
            putExtras(extras)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
    }

    /**
     * Builds the real Google OAuth 2.0 Authorization Code + PKCE (`S256`) browser/Custom-Tab URI.
     * Redirects back to `com.pronotes.app://auth` upon consent.
     */
    fun buildGoogleAuthIntent(context: Context): Intent? {
        val app = context.applicationContext
        cachedAppContext = app
        val clientId = effectiveGoogleClientId(app)
        if (clientId.isBlank()) {
            return null
        }
        val verifier = generatePkceVerifier()
        val challenge = pkceChallenge(verifier)
        val state = generatePkceVerifier().take(24)
        val p = prefs(app)
        SecureVault.putEncryptedPref(app, p, "pkce_verifier", verifier)
        SecureVault.putEncryptedPref(app, p, "oauth_state", state)

        val authUri = Uri.Builder()
            .scheme("https")
            .authority("accounts.google.com")
            .path("/o/oauth2/v2/auth")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", OAUTH_SCOPE)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("state", state)
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("include_granted_scopes", "true")
            .appendQueryParameter("prompt", "consent select_account")
            .build()

        return Intent(Intent.ACTION_VIEW, authUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val extras = android.os.Bundle().apply {
                putBinder("android.support.customtabs.extra.SESSION", null)
                putInt("android.support.customtabs.extra.TOOLBAR_COLOR", 0xFF0A0D14.toInt())
                putInt("android.support.customtabs.extra.TITLE_VISIBILITY", 1)
            }
            putExtras(extras)
        }
    }

    /** Backwards-compatible zero-arg helper delegating to [buildGoogleAuthIntent]. */
    fun buildGoogleAuthIntent(): Intent? {
        val ctx = cachedAppContext ?: return null
        return buildGoogleAuthIntent(ctx)
    }

    /**
     * Launches Google's sign-in / authorization page cleanly in Chrome Custom Tabs.
     * When an OAuth Client ID is configured, opens the full OAuth 2.0 PKCE consent flow;
     * otherwise opens Google Account / Drive authorization page cleanly so sign-in always works.
     */
    fun launchGoogleSignIn(context: Context): Boolean {
        val oauthIntent = buildGoogleAuthIntent(context)
        if (oauthIntent != null) {
            return runCatching {
                context.startActivity(oauthIntent)
                _status.value = "Complete authorization in Google Sign-In…"
                true
            }.getOrElse {
                _status.value = "Could not open browser for Google Sign-In."
                _signInDialogOpen.value = true
                false
            }
        }
        val directUri = Uri.parse("https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fdrive.google.com%2Fdrive%2Fmy-drive")
        val opened = openCustomTab(context, directUri)
        _status.value = if (opened) {
            "Google Sign-In opened. To enable automatic in-app Drive sync, add an OAuth Client ID in Cloud settings."
        } else {
            "Could not open Google Sign-In page."
        }
        if (!opened) _signInDialogOpen.value = true
        return opened
    }

    /**
     * Handles `com.pronotes.app://auth?code=...&state=...` redirect from Google OAuth,
     * verifies CSRF `state`, exchanges the authorization code via PKCE (`oauth2.googleapis.com/token`),
     * fetches the authenticated user profile from `userinfo`, and persists encrypted tokens.
     */
    suspend fun handleAuthUri(context: Context, uri: Uri): Result<CloudUser> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext
            cachedAppContext = app
            val error = uri.getQueryParameter("error")
            if (!error.isNullOrBlank()) {
                val desc = uri.getQueryParameter("error_description") ?: error
                error("Google sign-in denied: $desc")
            }

            val code = uri.getQueryParameter("code")
            if (!code.isNullOrBlank()) {
                val p = prefs(app)
                val expectedState = SecureVault.getDecryptedPref(app, p, "oauth_state")
                val incomingState = uri.getQueryParameter("state").orEmpty()
                if (expectedState.isNotBlank() && incomingState != expectedState) {
                    error("OAuth state mismatch — please try signing in again.")
                }
                val verifier = SecureVault.getDecryptedPref(app, p, "pkce_verifier")
                require(verifier.isNotBlank()) { "Missing PKCE verifier — restart sign-in." }
                val clientId = effectiveGoogleClientId(app)
                require(clientId.isNotBlank()) { "Missing Google OAuth Client ID." }

                val form = buildString {
                    append("client_id=").append(URLEncoder.encode(clientId, "UTF-8"))
                    append("&code=").append(URLEncoder.encode(code, "UTF-8"))
                    append("&code_verifier=").append(URLEncoder.encode(verifier, "UTF-8"))
                    append("&redirect_uri=").append(URLEncoder.encode(REDIRECT_URI, "UTF-8"))
                    append("&grant_type=authorization_code")
                }
                val tokenResp = httpFormPost("https://oauth2.googleapis.com/token", form)
                val accessToken = tokenResp["access_token"]?.jsonPrimitive?.content.orEmpty()
                val refreshToken = tokenResp["refresh_token"]?.jsonPrimitive?.content.orEmpty()
                val idToken = tokenResp["id_token"]?.jsonPrimitive?.content.orEmpty()
                val expiresIn = tokenResp["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3500L
                require(accessToken.isNotBlank()) { "OAuth token exchange did not return an access token." }

                val userInfo = httpJson(
                    url = "https://www.googleapis.com/oauth2/v3/userinfo",
                    method = "GET",
                    body = null,
                    bearer = accessToken,
                )
                val uid = userInfo["sub"]?.jsonPrimitive?.content.orEmpty().ifBlank {
                    "g_" + sha256Hex(userInfo["email"]?.jsonPrimitive?.content ?: UUID.randomUUID().toString()).take(20)
                }
                val email = userInfo["email"]?.jsonPrimitive?.content.orEmpty()
                val name = userInfo["name"]?.jsonPrimitive?.content.orEmpty().ifBlank { email.substringBefore('@') }
                val photo = userInfo["picture"]?.jsonPrimitive?.content.orEmpty()

                SecureVault.putEncryptedPref(app, p, "accessToken", accessToken)
                if (refreshToken.isNotBlank()) {
                    SecureVault.putEncryptedPref(app, p, "refreshToken", refreshToken)
                }
                if (idToken.isNotBlank()) {
                    SecureVault.putEncryptedPref(app, p, "idToken", idToken)
                }
                SecureVault.putEncryptedPref(app, p, "pkce_verifier", "")
                SecureVault.putEncryptedPref(app, p, "oauth_state", "")
                p.edit()
                    .putLong("expiresAt", System.currentTimeMillis() + (expiresIn - 60L).coerceAtLeast(60L) * 1000L)
                    .putString("uid", uid)
                    .putString("email", email)
                    .putString("displayName", name)
                    .putString("photoUrl", photo)
                    .apply()

                SettingsStore.get(app).update {
                    it.copy(googleUid = uid, googleEmail = email, googleName = name)
                }

                if (isCustomFirebaseConfigured && idToken.isNotBlank()) {
                    runCatching { signInFirebaseWithIdToken(app, idToken) }
                }

                val u = CloudUser(uid, email, name, photo)
                _user.value = u
                _status.value = "Signed in as $email (Google Drive connected)"
                _signInDialogOpen.value = false
                runCatching { listDriveBackups(app) }
                return@runCatching u
            }

            // Fallback: implicit id_token fragment if Firebase-only redirect was used
            val frag = uri.fragment.orEmpty()
            val params = frag.split('&').mapNotNull { kv ->
                val i = kv.indexOf('=')
                if (i <= 0) null else kv.substring(0, i) to Uri.decode(kv.substring(i + 1))
            }.toMap()
            val idToken = params["id_token"] ?: uri.getQueryParameter("id_token")
            if (!idToken.isNullOrBlank()) {
                return@runCatching signInWithGoogleIdToken(app, idToken).getOrThrow()
            }
            error("Google sign-in returned neither authorization code nor token.")
        }.onFailure {
            _status.value = "Sign-in failed: ${it.message}"
        }
    }

    suspend fun signInWithGoogleIdToken(context: Context, googleIdToken: String): Result<CloudUser> = withContext(Dispatchers.IO) {
        runCatching {
            require(isCustomFirebaseConfigured) { "Use official Google Sign-In OAuth to connect your account." }
            signInFirebaseWithIdToken(context, googleIdToken)
        }.onFailure {
            _status.value = "Sign-in failed: ${it.message}"
        }
    }

    private suspend fun signInFirebaseWithIdToken(context: Context, googleIdToken: String): CloudUser {
        val app = context.applicationContext
        val payload = buildJsonObject {
            put("postBody", "id_token=$googleIdToken&providerId=google.com")
            put("requestUri", "https://$PROJECT_ID.firebaseapp.com/__/auth/handler")
            put("returnIdpCredential", true)
            put("returnSecureToken", true)
        }.toString()
        val res = httpJson("https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=$API_KEY", "POST", payload)
        val idToken = res["idToken"]?.jsonPrimitive?.content ?: error("Missing idToken")
        val refresh = res["refreshToken"]?.jsonPrimitive?.content.orEmpty()
        val uid = res["localId"]?.jsonPrimitive?.content ?: error("Missing uid")
        val email = res["email"]?.jsonPrimitive?.content.orEmpty()
        val name = res["displayName"]?.jsonPrimitive?.content.orEmpty().ifBlank { email.substringBefore('@') }
        val photo = res["photoUrl"]?.jsonPrimitive?.content.orEmpty()

        val p = prefs(app)
        SecureVault.putEncryptedPref(app, p, "idToken", idToken)
        if (refresh.isNotBlank()) SecureVault.putEncryptedPref(app, p, "firebaseRefreshToken", refresh)
        p.edit()
            .putLong("firebaseExpiresAt", System.currentTimeMillis() + 3300_000L)
            .putString("uid", uid)
            .putString("email", email)
            .putString("displayName", name)
            .putString("photoUrl", photo)
            .apply()

        SettingsStore.get(app).update { it.copy(googleUid = uid, googleEmail = email, googleName = name) }
        val u = CloudUser(uid, email, name, photo)
        _user.value = u
        _status.value = "Signed in as ${u.email}"
        return u
    }

    fun signOut(context: Context) {
        val app = context.applicationContext
        val p = prefs(app)
        val clientIdSaved = savedCustomClientId(app)
        p.edit().clear().apply()
        if (clientIdSaved.isNotBlank()) saveCustomClientId(app, clientIdSaved)
        _user.value = null
        _driveBackups.value = emptyList()
        _status.value = "Signed out"
        SettingsStore.get(app).update {
            it.copy(googleUid = "", googleEmail = "", googleName = "")
        }
    }

    /** Returns a valid Google OAuth 2.0 access token, refreshing automatically via encrypted refresh_token when needed. */
    private suspend fun validGoogleAccessToken(context: Context): String? = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val p = prefs(app)
        val cur = SecureVault.getDecryptedPref(app, p, "accessToken")
        val exp = p.getLong("expiresAt", 0L)
        if (cur.isNotBlank() && System.currentTimeMillis() < exp) return@withContext cur

        val refresh = SecureVault.getDecryptedPref(app, p, "refreshToken")
        val clientId = effectiveGoogleClientId(app)
        if (refresh.isBlank() || clientId.isBlank()) return@withContext null

        runCatching {
            val form = buildString {
                append("client_id=").append(URLEncoder.encode(clientId, "UTF-8"))
                append("&refresh_token=").append(URLEncoder.encode(refresh, "UTF-8"))
                append("&grant_type=refresh_token")
            }
            val obj = httpFormPost("https://oauth2.googleapis.com/token", form)
            val newAccess = obj["access_token"]?.jsonPrimitive?.content ?: return@runCatching null
            val expiresIn = obj["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3500L
            SecureVault.putEncryptedPref(app, p, "accessToken", newAccess)
            p.edit().putLong("expiresAt", System.currentTimeMillis() + (expiresIn - 60L).coerceAtLeast(60L) * 1000L).apply()
            newAccess
        }.getOrNull()
    }

    private suspend fun validFirebaseToken(context: Context): String? = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val p = prefs(app)
        val cur = SecureVault.getDecryptedPref(app, p, "idToken")
        if (!isCustomFirebaseConfigured) return@withContext null
        val exp = p.getLong("firebaseExpiresAt", 0L)
        if (cur.isNotBlank() && System.currentTimeMillis() < exp) return@withContext cur
        val ref = SecureVault.getDecryptedPref(app, p, "firebaseRefreshToken")
        if (ref.isBlank()) return@withContext null
        runCatching {
            val form = "grant_type=refresh_token&refresh_token=${URLEncoder.encode(ref, "UTF-8")}"
            val obj = httpFormPost("https://securetoken.googleapis.com/v1/token?key=$API_KEY", form)
            val newTok = obj["id_token"]?.jsonPrimitive?.content ?: return@runCatching null
            val newRef = obj["refresh_token"]?.jsonPrimitive?.content ?: ref
            SecureVault.putEncryptedPref(app, p, "idToken", newTok)
            SecureVault.putEncryptedPref(app, p, "firebaseRefreshToken", newRef)
            p.edit().putLong("firebaseExpiresAt", System.currentTimeMillis() + 3300_000L).apply()
            newTok
        }.getOrNull()
    }

    // ---------------------------------------------------------------- Google Drive API v3 Backup & Sync

    private fun ensureDriveBackupFolder(token: String): String {
        val query = "name = '$DRIVE_FOLDER_NAME' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val listUrl = "https://www.googleapis.com/drive/v3/files?q=${URLEncoder.encode(query, "UTF-8")}&fields=files(id,name)&spaces=drive"
        val existing = httpJson(listUrl, "GET", null, token)
        val firstId = existing["files"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
        if (!firstId.isNullOrBlank()) return firstId

        val createBody = buildJsonObject {
            put("name", DRIVE_FOLDER_NAME)
            put("mimeType", "application/vnd.google-apps.folder")
        }.toString()
        val created = httpJson("https://www.googleapis.com/drive/v3/files?fields=id", "POST", createBody, token)
        return created["id"]?.jsonPrimitive?.content ?: error("Could not create '$DRIVE_FOLDER_NAME' folder on Google Drive")
    }

    suspend fun listDriveBackups(context: Context): Result<List<DriveBackupFile>> = withContext(Dispatchers.IO) {
        runCatching {
            val tok = validGoogleAccessToken(context)
                ?: error("Sign in with Google to access Google Drive backups.")
            val folderId = ensureDriveBackupFolder(tok)
            val q = "'$folderId' in parents and trashed = false"
            val url = "https://www.googleapis.com/drive/v3/files" +
                "?q=${URLEncoder.encode(q, "UTF-8")}" +
                "&orderBy=modifiedTime%20desc" +
                "&pageSize=25" +
                "&fields=files(id,name,modifiedTime,size)"
            val res = httpJson(url, "GET", null, tok)
            val items = res["files"]?.jsonArray.orEmpty().mapNotNull { el ->
                val o = el.jsonObject
                val id = o["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                DriveBackupFile(
                    id = id,
                    name = o["name"]?.jsonPrimitive?.content ?: "Backup",
                    modifiedTime = o["modifiedTime"]?.jsonPrimitive?.content.orEmpty(),
                    sizeBytes = o["size"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
                )
            }
            _driveBackups.value = items
            items
        }
    }

    suspend fun uploadDriveBackup(
        context: Context,
        passphrase: String? = null,
        fixedFileName: String? = null,
    ): Result<DriveBackupFile> = withContext(Dispatchers.IO) {
        _syncing.value = true
        try {
            runCatching {
                val tok = validGoogleAccessToken(context)
                    ?: error("Sign in with Google first to back up to Google Drive.")
                val folderId = ensureDriveBackupFolder(tok)
                val repo = Repository.get(context)
                val baos = ByteArrayOutputStream()
                repo.backupEncrypted(baos, passphrase)
                val payloadBytes = baos.toByteArray()
                val encrypted = !passphrase.isNullOrBlank()
                val stamp = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm", java.util.Locale.US).format(java.util.Date())
                val fileName = fixedFileName ?: if (encrypted) "ProNotes_Backup_$stamp.pnbak" else "ProNotes_Backup_$stamp.zip"
                val contentType = if (encrypted) "application/octet-stream" else "application/zip"

                val existingId = if (fixedFileName != null) {
                    val q = "'$folderId' in parents and name = '$fixedFileName' and trashed = false"
                    val res = httpJson(
                        "https://www.googleapis.com/drive/v3/files?q=${URLEncoder.encode(q, "UTF-8")}&fields=files(id)",
                        "GET",
                        null,
                        tok,
                    )
                    res["files"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
                } else null

                val metaJson = if (existingId == null) {
                    buildJsonObject {
                        put("name", fileName)
                        put("parents", buildJsonArray { add(kotlinx.serialization.json.JsonPrimitive(folderId)) })
                    }.toString()
                } else {
                    buildJsonObject { put("name", fileName) }.toString()
                }

                val boundary = "pn_${UUID.randomUUID().toString().replace("-", "")}"
                val endpoint = if (existingId == null) {
                    "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime,size"
                } else {
                    "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=multipart&fields=id,name,modifiedTime,size"
                }

                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = if (existingId == null) "POST" else "PATCH"
                    doOutput = true
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    setRequestProperty("Authorization", "Bearer $tok")
                    setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                }

                val uploadedJson = try {
                    conn.outputStream.use { os ->
                        val head1 = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metaJson\r\n"
                        val head2 = "--$boundary\r\nContent-Type: $contentType\r\n\r\n"
                        val tail = "\r\n--$boundary--\r\n"
                        os.write(head1.toByteArray(Charsets.UTF_8))
                        os.write(head2.toByteArray(Charsets.UTF_8))
                        os.write(payloadBytes)
                        os.write(tail.toByteArray(Charsets.UTF_8))
                        os.flush()
                    }
                    val code = conn.responseCode
                    val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                        ?.bufferedReader()?.use { it.readText() }.orEmpty()
                    check(code in 200..299) { "Drive upload HTTP $code: ${raw.take(180)}" }
                    json.parseToJsonElement(raw).jsonObject
                } finally {
                    conn.disconnect()
                }

                val driveFile = DriveBackupFile(
                    id = uploadedJson["id"]?.jsonPrimitive?.content.orEmpty(),
                    name = uploadedJson["name"]?.jsonPrimitive?.content ?: fileName,
                    modifiedTime = uploadedJson["modifiedTime"]?.jsonPrimitive?.content.orEmpty(),
                    sizeBytes = uploadedJson["size"]?.jsonPrimitive?.content?.toLongOrNull() ?: payloadBytes.size.toLong(),
                )
                SettingsStore.get(context).update { it.copy(lastCloudSyncMs = System.currentTimeMillis()) }
                _status.value = "Backed up to Google Drive (${driveFile.name})"
                runCatching { listDriveBackups(context) }
                driveFile
            }.onFailure {
                _status.value = "Drive backup failed: ${it.message}"
            }
        } finally {
            _syncing.value = false
        }
    }

    suspend fun restoreDriveBackup(
        context: Context,
        fileId: String,
        passphrase: String? = null,
    ): Result<Int> = withContext(Dispatchers.IO) {
        _syncing.value = true
        try {
            runCatching {
                val tok = validGoogleAccessToken(context)
                    ?: error("Sign in with Google first.")
                val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    setRequestProperty("Authorization", "Bearer $tok")
                }
                val bytes = try {
                    val code = conn.responseCode
                    check(code in 200..299) { "Drive download HTTP $code" }
                    conn.inputStream.use { it.readBytes() }
                } finally {
                    conn.disconnect()
                }
                val restored = Repository.get(context).restoreAuto(ByteArrayInputStream(bytes), passphrase)
                _status.value = "Restored $restored new notebook(s) from Google Drive"
                restored
            }.onFailure {
                _status.value = "Restore failed: ${it.message}"
            }
        } finally {
            _syncing.value = false
        }
    }

    suspend fun deleteDriveBackup(context: Context, fileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val tok = validGoogleAccessToken(context) ?: error("Sign in with Google first.")
            val conn = (URL("https://www.googleapis.com/drive/v3/files/$fileId").openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $tok")
            }
            try {
                val code = conn.responseCode
                check(code in 200..299) { "Delete failed (HTTP $code)" }
            } finally {
                conn.disconnect()
            }
            _status.value = "Deleted backup from Google Drive"
            listDriveBackups(context)
            Unit
        }
    }

    /**
     * Full cloud sync: uses Google Drive when connected via Google OAuth (pulls latest snapshot if
     * present and pushes an updated full archive), or Firebase Firestore if custom configured.
     */
    suspend fun syncAll(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val u = _user.value ?: return@withContext Result.failure(IllegalStateException("Please sign in with Google first."))
        _syncing.value = true
        try {
            val driveToken = validGoogleAccessToken(context)
            if (driveToken != null) {
                var pulled = 0
                val backups = listDriveBackups(context).getOrDefault(emptyList())
                val remoteSync = backups.firstOrNull { it.name == DRIVE_SYNC_SNAPSHOT_NAME } ?: backups.firstOrNull()
                if (remoteSync != null && remoteSync.name.endsWith(".zip", ignoreCase = true)) {
                    pulled = restoreDriveBackup(context, remoteSync.id).getOrDefault(0)
                }
                val uploaded = uploadDriveBackup(context, passphrase = null, fixedFileName = DRIVE_SYNC_SNAPSHOT_NAME)
                return@withContext uploaded.map {
                    val msg = if (pulled > 0) "Synced with Google Drive ($pulled imported & snapshot updated)"
                    else "Backed up & synced with Google Drive"
                    _status.value = msg
                    msg
                }
            }

            if (isCustomFirebaseConfigured) {
                return@withContext syncAllFirebase(context, u)
            }

            Result.failure(IllegalStateException("Google Drive session expired — please sign in again."))
        } catch (e: Throwable) {
            val msg = "Sync failed: ${e.message}"
            _status.value = msg
            Result.failure(e)
        } finally {
            _syncing.value = false
        }
    }

    private suspend fun syncAllFirebase(context: Context, u: CloudUser): Result<String> {
        val tok = validFirebaseToken(context) ?: return Result.failure(IllegalStateException("Session expired — please sign in again"))
        val repo = Repository.get(context)
        val store = SettingsStore.get(context)
        val now = System.currentTimeMillis()

        var pushed = 0
        var pulled = 0
        val localNotes = repo.library.value.notebooks.filter { it.deletedAt == null }
        val remoteDocs = runCatching {
            httpJson("$fsBase/users/${u.uid}/notebooks?pageSize=100", "GET", null, tok)["documents"]?.jsonArray.orEmpty()
        }.getOrDefault(emptyList())
        val remoteMod = HashMap<String, Pair<Long, JsonObject>>()
        for (el in remoteDocs) {
            val fields = el.jsonObject["fields"]?.jsonObject ?: continue
            val rid = fields["id"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content ?: continue
            val mod = fields["modified"]?.jsonObject?.get("integerValue")?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
            remoteMod[rid] = mod to fields
        }
        for (meta in localNotes) {
            val r = remoteMod[meta.id]
            if (r == null || meta.modified >= r.first) {
                val rawJson = repo.readSerializedNoteDoc(meta.id)
                val payloadFields = buildJsonObject {
                    put("coverColor", fsInt(meta.coverColor.toLong()))
                    put("paper", fsStr(meta.paper.name))
                    put("cover", fsStr(meta.coverSpec))
                    put("isWhiteboard", fsBool(meta.isWhiteboard))
                    put("noteJson", fsStr(rawJson.take(750_000)))
                }
                val docBody = buildJsonObject {
                    put("fields", buildJsonObject {
                        put("id", fsStr(meta.id))
                        put("title", fsStr(meta.title.take(280)))
                        if (meta.folderId != null) put("folderId", fsStr(meta.folderId))
                        put("modified", fsInt(meta.modified))
                        put("updatedAt", fsInt(now))
                        put("deleted", fsBool(false))
                        put("payload", fsMap(payloadFields))
                    })
                }.toString()
                if (runCatching { httpJson("$fsBase/users/${u.uid}/notebooks/${meta.id}", "PATCH", docBody, tok) }.isSuccess) {
                    pushed++
                }
            }
        }
        val localMap = localNotes.associateBy { it.id }
        for ((rid, pair) in remoteMod) {
            val (mod, fields) = pair
            val deleted = fields["deleted"]?.jsonObject?.get("booleanValue")?.jsonPrimitive?.content?.toBoolean() ?: false
            if (deleted) continue
            val existing = localMap[rid]
            if (existing == null || mod > existing.modified + 2000L) {
                val title = fields["title"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content ?: "Cloud Note"
                val payload = fields["payload"]?.jsonObject?.get("mapValue")?.jsonObject?.get("fields")?.jsonObject
                val rawJson = payload?.get("noteJson")?.jsonObject?.get("stringValue")?.jsonPrimitive?.content
                if (!rawJson.isNullOrBlank() && rawJson.trimStart().startsWith("{")) {
                    val paper = payload["paper"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content?.let {
                        runCatching { PaperStyle.valueOf(it) }.getOrNull()
                    } ?: PaperStyle.RULED
                    val coverColor = payload["coverColor"]?.jsonObject?.get("integerValue")?.jsonPrimitive?.content?.toIntOrNull() ?: CoverColors[0]
                    val newId = if (existing != null) existing.id else repo.createNotebook(title, null, coverColor, paper)
                    repo.writeSerializedNoteDoc(newId, rawJson)
                    pulled++
                }
            }
        }
        store.update { it.copy(lastCloudSyncMs = now) }
        val msg = "Synced: $pushed pushed, $pulled updated"
        _status.value = msg
        return Result.success(msg)
    }

    // ---------------------------------------------------------------- Live Collab Study Rooms

    private fun roomTopic(roomId: String): String =
        "pronotes_v10_room_${sha256Hex(roomId.trim().uppercase()).take(18)}"

    private fun localRoomFile(context: Context, roomId: String): File {
        val dir = File(context.filesDir, "free_collab_rooms").apply { mkdirs() }
        return File(dir, "${roomId.trim().uppercase()}.json")
    }

    suspend fun createOrJoinRoom(
        context: Context,
        roomCode: String,
        roomTitle: String,
        preferredName: String = "",
    ): Result<CollabRoomInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val u = ensureRoomParticipant(context, preferredName)
            val cleanId = roomCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(16)
            require(cleanId.length >= 3) { "Room code must be at least 3 characters." }
            val now = System.currentTimeMillis()
            val titleClean = roomTitle.trim().ifBlank { "Study Room $cleanId" }.take(150)

            val topic = roomTopic(cleanId)
            val joinPkt = buildJsonObject {
                put("kind", "member")
                put("roomId", cleanId)
                put("roomTitle", titleClean)
                put("uid", u.uid)
                put("displayName", u.displayName.ifBlank { u.email.substringBefore('@') }.take(70))
                put("color", "#3D6CF4")
                put("lastSeen", now)
            }.toString()
            runCatching { postFreeRelayMessage(topic, joinPkt) }
            appendLocalRoomEvent(context, cleanId, json.parseToJsonElement(joinPkt).jsonObject)
            CollabRoomInfo(cleanId, titleClean, u.uid, now)
        }
    }

    suspend fun fetchRoomFeed(context: Context, roomId: String): Result<Triple<List<CollabMemberInfo>, List<CollabChatMsg>, List<CollabSharedNote>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val topic = roomTopic(roomId)
                val remoteEvents = fetchFreeRelayMessages(topic, since = "12h")
                val localEvents = readLocalRoomEvents(context, roomId)
                val allEvents = localEvents + remoteEvents

                val memberMap = LinkedHashMap<String, CollabMemberInfo>()
                val msgMap = LinkedHashMap<String, CollabChatMsg>()
                val itemMap = LinkedHashMap<String, CollabSharedNote>()

                for (ev in allEvents) {
                    when (ev["kind"]?.jsonPrimitive?.content) {
                        "member" -> {
                            val uid = ev["uid"]?.jsonPrimitive?.content ?: continue
                            val name = ev["displayName"]?.jsonPrimitive?.content ?: "Student"
                            val color = ev["color"]?.jsonPrimitive?.content ?: "#3D6CF4"
                            val seen = ev["lastSeen"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
                            val prev = memberMap[uid]
                            if (prev == null || seen >= prev.lastSeen) {
                                memberMap[uid] = CollabMemberInfo(uid, name, color, seen)
                            }
                        }
                        "chat" -> {
                            val id = ev["id"]?.jsonPrimitive?.content ?: continue
                            val existing = msgMap[id]
                            msgMap[id] = CollabChatMsg(
                                id = id,
                                authorId = ev["authorId"]?.jsonPrimitive?.content.orEmpty(),
                                authorName = ev["authorName"]?.jsonPrimitive?.content ?: "Student",
                                text = ev["text"]?.jsonPrimitive?.content.orEmpty(),
                                createdAt = ev["createdAt"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
                                replyToId = ev["replyToId"]?.jsonPrimitive?.content.orEmpty(),
                                replyPreview = ev["replyPreview"]?.jsonPrimitive?.content.orEmpty(),
                                reactions = existing?.reactions ?: emptyMap(),
                                pinned = existing?.pinned ?: false,
                            )
                        }
                        "react" -> {
                            val targetId = ev["msgId"]?.jsonPrimitive?.content ?: continue
                            val emoji = ev["emoji"]?.jsonPrimitive?.content ?: continue
                            val cur = msgMap[targetId] ?: continue
                            val updated = cur.reactions.toMutableMap()
                            updated[emoji] = (updated[emoji] ?: 0) + 1
                            msgMap[targetId] = cur.copy(reactions = updated)
                        }
                        "pin" -> {
                            val targetId = ev["msgId"]?.jsonPrimitive?.content ?: continue
                            val pinState = ev["pinned"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: true
                            val cur = msgMap[targetId] ?: continue
                            msgMap[targetId] = cur.copy(pinned = pinState)
                        }
                        "item" -> {
                            val id = ev["id"]?.jsonPrimitive?.content ?: continue
                            itemMap[id] = CollabSharedNote(
                                id = id,
                                kind = "sticky",
                                authorId = ev["authorId"]?.jsonPrimitive?.content.orEmpty(),
                                pageIdx = ev["pageIdx"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                                updatedAt = ev["updatedAt"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
                                summary = ev["summary"]?.jsonPrimitive?.content.orEmpty(),
                                itemsJson = ev["text"]?.jsonPrimitive?.content.orEmpty(),
                            )
                        }
                    }
                }
                Triple(
                    memberMap.values.sortedByDescending { it.lastSeen },
                    msgMap.values.sortedBy { it.createdAt },
                    itemMap.values.sortedByDescending { it.updatedAt },
                )
            }
        }

    suspend fun sendRoomMessage(
        context: Context,
        roomId: String,
        text: String,
        replyToId: String = "",
        replyPreview: String = "",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val u = ensureRoomParticipant(context)
            val clean = text.trim().take(980)
            require(clean.isNotEmpty())
            val msgId = "m_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val now = System.currentTimeMillis()
            val authorName = u.displayName.ifBlank { u.email.substringBefore('@') }.take(70)
            val pkt = buildJsonObject {
                put("kind", "chat")
                put("id", msgId)
                put("authorId", u.uid)
                put("authorName", authorName)
                put("text", clean)
                put("createdAt", now)
                if (replyToId.isNotBlank()) put("replyToId", replyToId)
                if (replyPreview.isNotBlank()) put("replyPreview", replyPreview.take(90))
            }
            appendLocalRoomEvent(context, roomId, pkt)
            runCatching { postFreeRelayMessage(roomTopic(roomId), pkt.toString()) }
            Unit
        }
    }

    suspend fun reactToRoomMessage(context: Context, roomId: String, msgId: String, emoji: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val u = ensureRoomParticipant(context)
                val pkt = buildJsonObject {
                    put("kind", "react")
                    put("msgId", msgId)
                    put("emoji", emoji.take(8))
                    put("authorId", u.uid)
                    put("createdAt", System.currentTimeMillis())
                }
                appendLocalRoomEvent(context, roomId, pkt)
                runCatching { postFreeRelayMessage(roomTopic(roomId), pkt.toString()) }
                Unit
            }
        }

    suspend fun togglePinRoomMessage(context: Context, roomId: String, msgId: String, pinned: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val u = ensureRoomParticipant(context)
                val pkt = buildJsonObject {
                    put("kind", "pin")
                    put("msgId", msgId)
                    put("pinned", pinned)
                    put("authorId", u.uid)
                    put("createdAt", System.currentTimeMillis())
                }
                appendLocalRoomEvent(context, roomId, pkt)
                runCatching { postFreeRelayMessage(roomTopic(roomId), pkt.toString()) }
                Unit
            }
        }

    suspend fun sharePageSnippetToRoom(context: Context, roomId: String, pageIdx: Int, summary: String, textBody: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val u = ensureRoomParticipant(context)
                val itemId = "note_${u.uid.take(8)}_${System.currentTimeMillis()}"
                val now = System.currentTimeMillis()
                val pkt = buildJsonObject {
                    put("kind", "item")
                    put("id", itemId)
                    put("authorId", u.uid)
                    put("pageIdx", pageIdx)
                    put("updatedAt", now)
                    put("summary", summary.take(180))
                    put("text", textBody.take(1800))
                }
                appendLocalRoomEvent(context, roomId, pkt)
                runCatching { postFreeRelayMessage(roomTopic(roomId), pkt.toString()) }
                Unit
            }
        }

    fun savedStudyRooms(context: Context): List<SavedStudyRoom> {
        val raw = prefs(context).getString("saved_study_rooms", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 2) return@mapNotNull null
            SavedStudyRoom(
                roomId = parts[0],
                title = parts[1],
                joinedAt = parts.getOrNull(2)?.toLongOrNull() ?: 0L,
            )
        }.sortedByDescending { it.joinedAt }
    }

    fun rememberStudyRoom(context: Context, roomId: String, title: String) {
        val existing = savedStudyRooms(context).filterNot { it.roomId.equals(roomId, ignoreCase = true) }
        val updated = (listOf(SavedStudyRoom(roomId.uppercase(), title.replace("|", " ").replace("\n", " "), System.currentTimeMillis())) + existing).take(12)
        val encoded = updated.joinToString("\n") { "${it.roomId}|${it.title}|${it.joinedAt}" }
        prefs(context).edit().putString("saved_study_rooms", encoded).apply()
    }

    fun forgetStudyRoom(context: Context, roomId: String) {
        val updated = savedStudyRooms(context).filterNot { it.roomId.equals(roomId, ignoreCase = true) }
        val encoded = updated.joinToString("\n") { "${it.roomId}|${it.title}|${it.joinedAt}" }
        prefs(context).edit().putString("saved_study_rooms", encoded).apply()
    }

    suspend fun uploadFileToRoom(
        context: Context,
        roomId: String,
        uri: Uri,
        fallbackName: String = "shared_file",
    ): Result<CollabSharedFile> = withContext(Dispatchers.IO) {
        runCatching {
            val u = ensureRoomParticipant(context)
            val displayName = resolveUriFileName(context, uri) ?: fallbackName
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected file")
            require(bytes.isNotEmpty()) { "Selected file is empty." }
            require(bytes.size <= 15 * 1024 * 1024) { "File exceeds 15 MB relay limit — use Share Drive Link for larger files." }

            val fileTopic = "${roomTopic(roomId)}_files"
            val conn = (URL("$FREE_RELAY_BASE/$fileTopic").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Filename", displayName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(96))
                setRequestProperty("Title", "Shared by ${u.displayName}")
            }
            val responseText = try {
                conn.outputStream.use { it.write(bytes) }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                check(code in 200..299) { "Upload failed (HTTP $code)" }
                body
            } finally {
                conn.disconnect()
            }
            val respObj = json.parseToJsonElement(responseText).jsonObject
            val attachUrl = respObj["attachment"]?.jsonObject?.get("url")?.jsonPrimitive?.content
                ?: error("Relay did not return a download link")
            val now = System.currentTimeMillis()
            val fileId = "f_${now}_${UUID.randomUUID().toString().take(6)}"
            val authorName = u.displayName.ifBlank { "Student" }.take(60)
            val pkt = buildJsonObject {
                put("kind", "file")
                put("id", fileId)
                put("authorName", authorName)
                put("fileName", displayName.take(120))
                put("url", attachUrl)
                put("sizeBytes", bytes.size.toLong())
                put("isDriveLink", false)
                put("createdAt", now)
            }
            appendLocalRoomEvent(context, roomId, pkt)
            runCatching { postFreeRelayMessage(roomTopic(roomId), pkt.toString()) }
            CollabSharedFile(fileId, authorName, displayName, attachUrl, bytes.size.toLong(), now, isDriveLink = false)
        }
    }

    suspend fun shareDriveOrUrlToRoom(
        context: Context,
        roomId: String,
        label: String,
        urlInput: String,
    ): Result<CollabSharedFile> = withContext(Dispatchers.IO) {
        runCatching {
            val u = ensureRoomParticipant(context)
            val cleanUrl = urlInput.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
            require(cleanUrl.length >= 10) { "Please paste a valid Google Drive or file URL." }
            val now = System.currentTimeMillis()
            val fileId = "d_${now}_${UUID.randomUUID().toString().take(6)}"
            val authorName = u.displayName.ifBlank { "Student" }.take(60)
            val isDrive = cleanUrl.contains("drive.google.com", ignoreCase = true) || cleanUrl.contains("docs.google.com", ignoreCase = true)
            val title = label.trim().ifBlank { if (isDrive) "Google Drive File" else "Shared File Link" }.take(120)
            val pkt = buildJsonObject {
                put("kind", "file")
                put("id", fileId)
                put("authorName", authorName)
                put("fileName", title)
                put("url", cleanUrl.take(900))
                put("sizeBytes", 0L)
                put("isDriveLink", isDrive)
                put("createdAt", now)
            }
            appendLocalRoomEvent(context, roomId, pkt)
            runCatching { postFreeRelayMessage(roomTopic(roomId), pkt.toString()) }
            CollabSharedFile(fileId, authorName, title, cleanUrl, 0L, now, isDriveLink = isDrive)
        }
    }

    suspend fun fetchRoomFiles(context: Context, roomId: String): Result<List<CollabSharedFile>> = withContext(Dispatchers.IO) {
        runCatching {
            val remoteEvents = fetchFreeRelayMessages(roomTopic(roomId), since = "24h")
            val localEvents = readLocalRoomEvents(context, roomId)
            val map = LinkedHashMap<String, CollabSharedFile>()
            for (ev in localEvents + remoteEvents) {
                if (ev["kind"]?.jsonPrimitive?.content == "file") {
                    val id = ev["id"]?.jsonPrimitive?.content ?: continue
                    map[id] = CollabSharedFile(
                        id = id,
                        authorName = ev["authorName"]?.jsonPrimitive?.content ?: "Student",
                        fileName = ev["fileName"]?.jsonPrimitive?.content ?: "File",
                        downloadUrl = ev["url"]?.jsonPrimitive?.content.orEmpty(),
                        sizeBytes = ev["sizeBytes"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
                        createdAt = ev["createdAt"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
                        isDriveLink = ev["isDriveLink"]?.jsonPrimitive?.content?.toBoolean() ?: false,
                    )
                }
            }
            map.values.sortedByDescending { it.createdAt }
        }
    }

    private fun resolveUriFileName(context: Context, uri: Uri): String? {
        runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun postFreeRelayMessage(topic: String, jsonPayload: String) {
        val conn = (URL("$FREE_RELAY_BASE/$topic").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("Content-Type", "text/plain; charset=utf-8")
        }
        try {
            conn.outputStream.use { it.write(jsonPayload.toByteArray(Charsets.UTF_8)) }
            conn.responseCode
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchFreeRelayMessages(topic: String, since: String = "24h"): List<JsonObject> {
        return runCatching {
            val conn = (URL("$FREE_RELAY_BASE/$topic/json?poll=1&since=$since").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
            }
            try {
                if (conn.responseCode !in 200..299) return emptyList()
                val rawLines = conn.inputStream.bufferedReader().use { it.readLines() }
                rawLines.mapNotNull { line ->
                    runCatching {
                        val env = json.parseToJsonElement(line).jsonObject
                        if (env["event"]?.jsonPrimitive?.content == "message") {
                            val msgStr = env["message"]?.jsonPrimitive?.content ?: return@mapNotNull null
                            json.parseToJsonElement(msgStr).jsonObject
                        } else null
                    }.getOrNull()
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    private fun appendLocalRoomEvent(context: Context, roomId: String, pkt: JsonObject) {
        runCatching {
            val f = localRoomFile(context, roomId)
            val existing = if (f.exists()) f.readLines() else emptyList()
            val updated = (existing + pkt.toString()).takeLast(120)
            AtomicFiles.writeTextAtomic(f, updated.joinToString("\n"))
        }
    }

    private fun readLocalRoomEvents(context: Context, roomId: String): List<JsonObject> {
        return runCatching {
            val f = localRoomFile(context, roomId)
            if (!f.exists()) return emptyList()
            f.readLines().mapNotNull { line ->
                runCatching { json.parseToJsonElement(line).jsonObject }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    private fun fsStr(v: String) = buildJsonObject { put("stringValue", v) }
    private fun fsInt(v: Long) = buildJsonObject { put("integerValue", v.toString()) }
    private fun fsBool(v: Boolean) = buildJsonObject { put("booleanValue", v) }
    private fun fsNull() = buildJsonObject { put("nullValue", JsonNull) }
    private fun fsMap(fields: JsonObject) = buildJsonObject { put("mapValue", buildJsonObject { put("fields", fields) }) }

    private fun httpFormPost(url: String, formBody: String): JsonObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        try {
            conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "OAuth HTTP $code: ${raw.take(200)}" }
            return if (raw.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(raw).jsonObject
        } finally {
            conn.disconnect()
        }
    }

    private fun httpJson(url: String, method: String, body: String?, bearer: String? = null): JsonObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") setRequestProperty("X-HTTP-Method-Override", "PATCH")
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Content-Type", "application/json")
            if (!bearer.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $bearer")
            if (body != null) doOutput = true
        }
        try {
            if (body != null) conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "HTTP $code: ${raw.take(200)}" }
            return if (raw.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(raw).jsonObject
        } finally {
            conn.disconnect()
        }
    }
}

/** Official branded Sign-In with Google button with the standard four-color Google 'G' mark. */
@Composable
fun GoogleSignInOfficialButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = "Sign in with Google",
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color.White,
        contentColor = Color(0xFF1F1F1F),
        border = BorderStroke(1.dp, Color(0xFFDADCE0)),
        shadowElevation = 1.dp,
        modifier = modifier.height(44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val strokeW = size.minDimension * 0.22f
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                val tl = Offset(inset, inset)
                // Red top
                drawArc(Color(0xFFEA4335), startAngle = 215f, sweepAngle = 105f, useCenter = false, topLeft = tl, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
                // Yellow left
                drawArc(Color(0xFFFBBC05), startAngle = 145f, sweepAngle = 72f, useCenter = false, topLeft = tl, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
                // Green bottom
                drawArc(Color(0xFF34A853), startAngle = 42f, sweepAngle = 105f, useCenter = false, topLeft = tl, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
                // Blue right
                drawArc(Color(0xFF4285F4), startAngle = -8f, sweepAngle = 52f, useCenter = false, topLeft = tl, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
                // Blue horizontal bar
                drawLine(
                    color = Color(0xFF4285F4),
                    start = Offset(size.width * 0.52f, size.height * 0.50f),
                    end = Offset(size.width - inset * 0.6f, size.height * 0.50f),
                    strokeWidth = strokeW,
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(label, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private sealed class DriveConfirmAction {
    data object SyncOverwrite : DriveConfirmAction()
    data class RestoreBackup(val file: DriveBackupFile) : DriveConfirmAction()
    data class DeleteBackup(val file: DriveBackupFile) : DriveConfirmAction()
}

/**
 * Global host for real Google OAuth 2.0 + Google Drive Backup & Sync management.
 * Enforces explicit user confirmation before overwriting/restoring/deleting Drive files.
 */
@Composable
fun CloudSignInDialogHost() {
    val open by CloudSync.signInDialogOpen.collectAsStateWithLifecycle()
    if (!open) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val curUser by CloudSync.user.collectAsStateWithLifecycle()
    val syncStatus by CloudSync.status.collectAsStateWithLifecycle()
    val isSyncing by CloudSync.syncing.collectAsStateWithLifecycle()
    val backups by CloudSync.driveBackups.collectAsStateWithLifecycle()

    var customClientId by remember { mutableStateOf(CloudSync.savedCustomClientId(context)) }
    var backupPassphrase by remember { mutableStateOf("") }
    var restorePassphrase by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var confirmAction by remember { mutableStateOf<DriveConfirmAction?>(null) }

    val activeUser = curUser
    LaunchedEffect(activeUser?.uid) {
        if (activeUser != null) {
            CloudSync.listDriveBackups(context)
        }
    }

    when (val act = confirmAction) {
        is DriveConfirmAction.SyncOverwrite -> {
            AppDialog(
                onDismissRequest = { confirmAction = null },
                title = { Text("Confirm Google Drive Sync", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "This will import any newer notebooks from 'ProNotes Backups' and update the Drive sync snapshot in your Google Drive.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            confirmAction = null
                            scope.launch {
                                CloudSync.syncAll(context).onFailure { errorMsg = it.message ?: "Sync failed" }
                            }
                        },
                        shape = CircleShape,
                    ) { Text("Sync Now") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmAction = null }) { Text("Cancel") }
                },
            )
            return
        }
        is DriveConfirmAction.RestoreBackup -> {
            AppDialog(
                onDismissRequest = { confirmAction = null },
                title = { Text("Restore Backup from Drive", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Download and restore '${act.file.name}' into your local library?",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (act.file.name.endsWith(".pnbak", ignoreCase = true)) {
                            OutlinedTextField(
                                value = restorePassphrase,
                                onValueChange = { restorePassphrase = it },
                                label = { Text("Backup Passphrase") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = act.file
                            val pass = restorePassphrase
                            confirmAction = null
                            restorePassphrase = ""
                            scope.launch {
                                CloudSync.restoreDriveBackup(context, target.id, pass.ifBlank { null })
                                    .onFailure { errorMsg = it.message ?: "Restore failed" }
                            }
                        },
                        shape = CircleShape,
                    ) { Text("Restore") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmAction = null; restorePassphrase = "" }) { Text("Cancel") }
                },
            )
            return
        }
        is DriveConfirmAction.DeleteBackup -> {
            AppDialog(
                onDismissRequest = { confirmAction = null },
                title = { Text("Delete Drive Backup?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Permanently delete '${act.file.name}' from Google Drive?",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = act.file
                            confirmAction = null
                            scope.launch {
                                CloudSync.deleteDriveBackup(context, target.id)
                                    .onFailure { errorMsg = it.message ?: "Delete failed" }
                            }
                        },
                        shape = CircleShape,
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmAction = null }) { Text("Cancel") }
                },
            )
            return
        }
        null -> Unit
    }

    if (activeUser != null) {
        AppDialog(
            onDismissRequest = { CloudSync.dismissSignInDialog() },
            title = {
                Text("Google Drive Backup & Sync", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Connected Google Account", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(activeUser.email, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (activeUser.displayName.isNotBlank()) {
                                Text(activeUser.displayName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Optional encryption passphrase (.pnbak)") },
                        placeholder = { Text("Leave blank for standard Drive ZIP") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !isSyncing,
                            onClick = {
                                scope.launch {
                                    CloudSync.uploadDriveBackup(context, backupPassphrase.ifBlank { null })
                                        .onFailure { errorMsg = it.message ?: "Upload failed" }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.CloudUpload, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSyncing) "Working…" else "Backup Now")
                        }
                        OutlinedButton(
                            enabled = !isSyncing,
                            onClick = { confirmAction = DriveConfirmAction.SyncOverwrite },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Sync, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }

                    if (isSyncing) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Communicating with Google Drive…", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (syncStatus.isNotBlank()) {
                        Text(syncStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (errorMsg.isNotBlank()) {
                        Text(errorMsg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }

                    if (backups.isNotEmpty()) {
                        Text(
                            "DRIVE BACKUPS ('ProNotes Backups')",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        for (file in backups.take(8)) {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        val kb = (file.sizeBytes / 1024L).coerceAtLeast(1L)
                                        Text("${kb} KB · ${file.modifiedTime.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { confirmAction = DriveConfirmAction.RestoreBackup(file) }) {
                                        Icon(Icons.Outlined.Restore, contentDescription = "Restore backup")
                                    }
                                    IconButton(onClick = { confirmAction = DriveConfirmAction.DeleteBackup(file) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete backup")
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { CloudSync.signOut(context) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Disconnect Google Account")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { CloudSync.dismissSignInDialog() }) { Text("Done") }
            },
        )
        return
    }

    val hasBuiltInClientId = BuildConfig.GOOGLE_CLIENT_ID.isNotBlank()
    var showAdvancedOAuth by remember { mutableStateOf(false) }
    AppDialog(
        onDismissRequest = { CloudSync.dismissSignInDialog() },
        title = {
            Text("Google Account", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Sign in on Google's official page to authorize Pro Notes and back up your notebooks to Google Drive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                GoogleSignInOfficialButton(
                    onClick = {
                        if (!hasBuiltInClientId && customClientId.isNotBlank()) {
                            CloudSync.saveCustomClientId(context, customClientId)
                        }
                        if (CloudSync.launchGoogleSignIn(context)) {
                            CloudSync.dismissSignInDialog()
                        } else {
                            errorMsg = "Could not open Google Sign-In in your browser."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Security, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "Credentials stay encrypted on-device with Android Keystore.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!hasBuiltInClientId) {
                    TextButton(
                        onClick = { showAdvancedOAuth = !showAdvancedOAuth },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (showAdvancedOAuth) "Hide OAuth Client ID setup" else "Configure Direct Drive OAuth Client ID",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    if (showAdvancedOAuth) {
                        OutlinedTextField(
                            value = customClientId,
                            onValueChange = {
                                customClientId = it
                                errorMsg = ""
                            },
                            label = { Text("Google OAuth Client ID") },
                            placeholder = { Text("xxxx.apps.googleusercontent.com") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Redirect URI: com.pronotes.app://auth",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (syncStatus.isNotBlank()) {
                    Text(syncStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { CloudSync.dismissSignInDialog() }) { Text("Close") }
        },
    )
}
