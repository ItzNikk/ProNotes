package com.pronotes.app.support

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class OtaPatchState(
    val patchVersion: Int = 0,
    val note: String = "",
    val circleHoldDelayMs: Long? = null,
    val holdToEraseMs: Long? = null,
)

/**
 * Lightweight over-the-air config & micro-patch fetcher so minor tuning tweaks,
 * feature flags, and hotfix notes can ship between full APK releases.
 */
object OtaPatchManager {
    private const val PREFS = "pronotes_ota_patch"
    private const val KEY_JSON = "cached_patch_json"
    private const val PATCH_URL = "https://raw.githubusercontent.com/ItzNikk/ProNotes/main/ota-patch.json"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(OtaPatchState())
    val state: StateFlow<OtaPatchState> = _state.asStateFlow()

    fun syncAsync(context: Context) {
        val appCtx = context.applicationContext
        loadCached(appCtx)
        scope.launch {
            runCatching {
                val conn = (URL(PATCH_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4500
                    readTimeout = 4500
                    useCaches = false
                }
                if (conn.responseCode in 200..299) {
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    if (raw.isNotBlank()) {
                        parse(raw)?.let { parsed ->
                            _state.value = parsed
                            appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit()
                                .putString(KEY_JSON, raw)
                                .apply()
                        }
                    }
                }
                conn.disconnect()
            }
        }
    }

    private fun loadCached(context: Context) {
        val cached = runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_JSON, null)
        }.getOrNull() ?: return
        parse(cached)?.let { _state.value = it }
    }

    private fun parse(raw: String): OtaPatchState? = runCatching {
        val obj = JSONObject(raw)
        OtaPatchState(
            patchVersion = obj.optInt("patchVersion", 0).coerceAtLeast(0),
            note = obj.optString("note", "").take(500),
            circleHoldDelayMs = obj.optLong("circleHoldDelayMs", -1L).takeIf { it > 0L }?.coerceIn(120L, 1200L),
            holdToEraseMs = obj.optLong("holdToEraseMs", -1L).takeIf { it > 0L }?.coerceIn(120L, 1500L),
        )
    }.getOrNull()
}
