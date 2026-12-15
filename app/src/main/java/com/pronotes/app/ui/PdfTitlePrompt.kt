package com.pronotes.app.ui

import androidx.compose.runtime.*
import androidx.compose.material3.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Composable
internal fun rememberPdfTitlePrompt(): suspend (String) -> String {
    val lock = remember { Mutex() }
    var request by remember { mutableStateOf<Pair<String, CompletableDeferred<String>>?>(null) }
    request?.let { (original, result) ->
        var title by remember(result) { mutableStateOf(original) }
        AlertDialog(
            onDismissRequest = { result.complete(original) },
            title = { Text("Name this PDF") },
            text = { OutlinedTextField(title, { title = it.take(160) }, singleLine = true, label = { Text("Document name") }) },
            confirmButton = { TextButton(onClick = { result.complete(title.trim().ifBlank { original }) }) { Text("Import") } },
            dismissButton = { TextButton(onClick = { result.complete(original) }) { Text("Keep name") } }
        )
    }
    return { original ->
        withContext(Dispatchers.Main.immediate) {
            lock.withLock {
                val answer = CompletableDeferred<String>()
                request = original to answer
                try { answer.await() } finally { request = null }
            }
        }
    }
}
