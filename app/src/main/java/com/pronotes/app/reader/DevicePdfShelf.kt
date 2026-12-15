package com.pronotes.app.reader

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.pronotes.app.data.Repository
import com.pronotes.app.ui.NaturalPalette
import kotlinx.coroutines.*
import java.io.File
import java.util.Locale

private fun canBrowse(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
    else context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

private suspend fun discover(context: Context): List<DeviceBook> = withContext(Dispatchers.IO) {
    if (!canBrowse(context)) return@withContext emptyList()
    val roots = if (Build.VERSION.SDK_INT >= 30) {
        requireNotNull(context.getSystemService(StorageManager::class.java)).storageVolumes.mapNotNull { it.directory }
    } else {
        context.getExternalFilesDirs(null).mapNotNull { it?.path?.substringBefore("/Android/")?.let(::File) }
    }
    indexDeviceBooks(roots) { ensureActive() }
}

internal class DeviceShelfState {
    var enabled by mutableStateOf(false)
    var scanning by mutableStateOf(false)
    var opening by mutableStateOf<String?>(null)
    var books by mutableStateOf(emptyList<DeviceBook>())
    var refresh by mutableIntStateOf(0)
}

@Composable
internal fun rememberDeviceShelf(): DeviceShelfState {
    val context = LocalContext.current
    val state = remember { DeviceShelfState() }
    val prefs = remember(context) { context.getSharedPreferences("device_shelf", Context.MODE_PRIVATE) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        state.enabled = prefs.getBoolean("enabled", false) && canBrowse(context)
        state.refresh++
    }
    LaunchedEffect(state.enabled, state.refresh) {
        if (!state.enabled) {
            state.books = emptyList()
            return@LaunchedEffect
        }
        state.scanning = true
        try {
            state.books = discover(context)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            state.books = emptyList()
            Toast.makeText(context, "Could not scan storage. Check file access.", Toast.LENGTH_SHORT).show()
        } finally {
            state.scanning = false
        }
    }
    return state
}

@Composable
internal fun DevicePdfShelf(state: DeviceShelfState, query: String, repo: Repository, scope: CoroutineScope, askTitle: suspend (String) -> String, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("device_shelf", Context.MODE_PRIVATE) }
    val colors = MaterialTheme.colorScheme
    var explain by remember { mutableStateOf(false) }
    fun setEnabled(value: Boolean) {
        prefs.edit().putBoolean("enabled", value).apply()
        state.enabled = value
    }
    fun afterRequest() {
        setEnabled(canBrowse(context))
        if (!state.enabled) Toast.makeText(context, "Access declined. Manual import is still available.", Toast.LENGTH_SHORT).show()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { afterRequest() }
    val manage = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { afterRequest() }
    if (explain) AlertDialog(
        onDismissRequest = { explain = false },
        title = { Text("Find PDFs on this device?") },
        text = { Text("Android grants broad file access. ProNotes scans shared storage for PDFs when you open Reading Room. Hidden folders and Android app storage are skipped. Only books you open are copied into your library. Turn scanning off here and revoke access in Android Settings anytime.") },
        dismissButton = { TextButton(onClick = { explain = false }) { Text("Cancel") } },
        confirmButton = {
            TextButton(onClick = {
                explain = false
                when {
                    canBrowse(context) -> setEnabled(true)
                    Build.VERSION.SDK_INT >= 30 -> {
                        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName))
                        runCatching { manage.launch(intent) }.onFailure {
                            Toast.makeText(context, "Open Android Settings and allow All files access for ProNotes.", Toast.LENGTH_LONG).show()
                        }
                    }
                    else -> permission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }) { Text("Allow scan") }
        },
    )
    val source = state.books
    val books by produceState(source, source, query) {
        val needle = query.trim()
        value = if (needle.isEmpty()) source else withContext(Dispatchers.Default) {
            source.filter { it.title.contains(needle, ignoreCase = true) }
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (state.enabled) "On this device · " + books.size else "Device PDFs",
                Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            if (state.enabled) TextButton(onClick = { state.refresh++ }, enabled = !state.scanning) { Text("Refresh") }
            TextButton(onClick = { if (state.enabled) setEnabled(false) else explain = true }) {
                Text(if (state.enabled) "Turn off" else "Find PDFs")
            }
        }
        if (!state.enabled) return@Column
        if (state.scanning || state.opening != null) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (books.isEmpty()) {
            if (!state.scanning) Text("No matching PDFs on this device.", color = colors.onSurfaceVariant)
            return@Column
        }
        LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
            itemsIndexed(books, key = { _, book -> book.file.path }) { _, book ->
                val index = book.title.lowercase(Locale.ROOT).hashCode()
                val ink = NaturalPalette.accent(index)
                val paper = NaturalPalette.card(index)
                Column(Modifier.size(116.dp, 154.dp).shadow(3.dp, RoundedCornerShape(4.dp,12.dp,12.dp,4.dp))
                    .background(Brush.horizontalGradient(0f to ink, .055f to ink, .07f to paper, .95f to paper, 1f to Color.White))
                    .clickable(enabled = state.opening == null) {
                        if (state.opening != null) return@clickable
                        state.opening = book.identity
                        scope.launch {
                            try {
                                if (!canBrowse(context)) { setEnabled(false); return@launch }
                                val cached = prefs.getString(book.identity, null)
                                val id = cached?.takeIf { key -> repo.library.value.notebooks.any { it.id == key && it.deletedAt == null } }
                                    ?: repo.importPdf(Uri.fromFile(book.file), null, "Device PDFs", preferredTitle = askTitle(book.title)).also {
                                        prefs.edit().putString(book.identity, it).apply()
                                    }
                                ensureActive()
                                onOpen(id)
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) { Toast.makeText(context, "Unable to open this PDF.", Toast.LENGTH_SHORT).show() }
                            finally { state.opening = null }
                        }
                    }.padding(start = 15.dp, end = 9.dp, top = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween) {
                    Text("PDF", color = ink, style = MaterialTheme.typography.labelSmall)
                    Text(book.title, maxLines = 4, overflow = TextOverflow.Ellipsis, color = NaturalPalette.ink,
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(book.file.parentFile?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall, color = ink)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(3.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFEDC18B), Color(0xFFB47649), Color(0xFF734734)))))
    }
}
