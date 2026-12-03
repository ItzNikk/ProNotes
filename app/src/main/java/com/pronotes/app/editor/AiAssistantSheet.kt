package com.pronotes.app.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pronotes.app.ui.AiParticlesOverlay
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppSheet
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.aiAuroraBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class AiTask(val label: String) {
    SUMMARIZE("Summarize"),
    REVISE("Revise Topics"),
    FLASHCARDS("Quiz / Flashcards"),
    ASK("Ask Notes"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantSheet(
    vm: EditorViewModel,
    apiKey: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedTask by remember { mutableStateOf(AiTask.SUMMARIZE) }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf("") }

    fun collectNotebookText(): String {
        val sb = StringBuilder()
        vm.pages.forEachIndexed { idx, p ->
            val texts = p.items.mapNotNull { item ->
                when (item) {
                    is TextItem -> item.text.trim().takeIf { it.isNotBlank() }
                    is StickyItem -> item.allText().trim().takeIf { it.isNotBlank() }
                    is WriteBoxItem -> item.convertedText.trim().takeIf { it.isNotBlank() }
                    else -> null
                }
            }
            if (texts.isNotEmpty()) {
                sb.append("Page ${idx + 1}:\n")
                texts.forEach { sb.append("- ").append(it).append('\n') }
            }
        }
        return sb.toString().trim()
    }

    fun runLocalStudyEngine(task: AiTask, source: String, question: String): String {
        val lines = source.lines().map { it.removePrefix("- ").trim() }.filter { it.length > 4 }
        if (lines.isEmpty()) return "Add some typed text, sticky notes, or converted handwriting first so I can analyze your page."
        return when (task) {
            AiTask.SUMMARIZE -> {
                val top = lines.take(6).joinToString("\n• ", prefix = "• ")
                "Summary (${lines.size} note blocks):\n\n$top"
            }
            AiTask.REVISE -> {
                val keywords = lines
                    .flatMap { it.split(Regex("\\s+")) }
                    .map { it.trim(',', '.', ':', ';', '(', ')') }
                    .filter { it.length >= 5 }
                    .groupingBy { it.lowercase() }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(8)
                    .joinToString(" · ") { it.key.replaceFirstChar { c -> c.uppercase() } }
                "Key Topics to Revise:\n$keywords\n\nFocus Lines:\n• ${lines.take(4).joinToString("\n• ")}"
            }
            AiTask.FLASHCARDS -> {
                val cards = lines.take(5).mapIndexed { i, line ->
                    "Q${i + 1}: What is the key takeaway about \"${line.take(48)}\"?\nA: $line"
                }
                cards.joinToString("\n\n")
            }
            AiTask.ASK -> {
                val qWords = question.lowercase().split(Regex("\\s+")).filter { it.length >= 3 }
                val hits = if (qWords.isEmpty()) lines.take(4)
                else lines.filter { l -> qWords.any { w -> l.lowercase().contains(w) } }.ifEmpty { lines.take(3) }
                "Matching notes for \"$question\":\n\n• ${hits.take(5).joinToString("\n• ")}"
            }
        }
    }

    suspend fun runGeminiIfConfigured(task: AiTask, source: String, question: String): String? {
        val key = apiKey.trim()
        if (key.isBlank()) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val instruction = when (task) {
                    AiTask.SUMMARIZE -> "Summarize these study notes clearly in bullet points."
                    AiTask.REVISE -> "List the most important revision topics and formulas from these notes."
                    AiTask.FLASHCARDS -> "Create 4 concise Q&A flashcards/quiz questions from these notes."
                    AiTask.ASK -> "Answer this question based on the notes: $question"
                }
                val body = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().put("text", "$instruction\n\nNotes:\n${source.take(8000)}"))
                            })
                        })
                    })
                }
                val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$key").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 15000
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                }
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                if (conn.responseCode in 200..299) {
                    val res = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    res.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.takeIf { it.isNotBlank() }
                } else null
            }.getOrNull()
        }
    }

    fun execute() {
        val source = collectNotebookText()
        busy = true
        scope.launch {
            delay(480)
            val cloud = runGeminiIfConfigured(selectedTask, source, prompt)
            output = cloud ?: runLocalStudyEngine(selectedTask, source, prompt)
            busy = false
        }
    }

    AppSheet(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .aiAuroraBorder(active = busy, shape = RoundedCornerShape(24.dp)),
        ) {
            if (busy) {
                AiParticlesOverlay(
                    modifier = Modifier.matchParentSize().clip(RoundedCornerShape(24.dp)),
                    intensity = 0.85f,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (apiKey.isBlank()) "Study AI (On-Device)" else "Study AI (Cloud + On-Device)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiTask.entries.forEach { task ->
                        AppChip(
                            selected = selectedTask == task,
                            onClick = { selectedTask = task },
                            label = task.label,
                        )
                    }
                }

                if (selectedTask == AiTask.ASK) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Ask anything about this notebook") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Button(
                    onClick = { execute() },
                    enabled = !busy,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Text(if (busy) "Generating…" else "Run ${selectedTask.label}")
                }

                if (output.isNotBlank()) {
                    AppSurface(
                        role = SurfaceRole.Card,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    ) {
                        Text(
                            text = output,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                        )
                    }
                }
            }
        }
    }
}
