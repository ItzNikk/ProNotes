package com.pronotes.app.editor

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.ui.AiParticlesOverlay
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppSheet
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.aiAuroraBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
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
    MATH("Solve Math"),
    ASK("Ask Notes"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantSheet(
    vm: EditorViewModel,
    apiKey: String,
    modelName: String = "gemini-2.5-flash",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { OnDeviceAiModelManager.refresh(context) }
    val activeModelId by OnDeviceAiModelManager.activeModelId.collectAsStateWithLifecycle()
    val activePack = remember(activeModelId) { OnDeviceAiModelManager.activePack(context) }
    var showModelsDialog by remember { mutableStateOf(false) }

    var selectedTask by remember { mutableStateOf(AiTask.SUMMARIZE) }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf("") }

    LaunchedEffect(busy) { vm.aiBusy = busy }
    DisposableEffect(Unit) { onDispose { vm.aiBusy = false } }

    suspend fun collectNotebookContext(): String {
        val pagesSnapshot = vm.pages.toList()
        val sb = StringBuilder()
        sb.append("Notebook: ").append(vm.title)
            .append(" (Viewing Page ").append(vm.pageIndex + 1).append(" of ").append(pagesSnapshot.size).append(")\n\n")
        val orderedIndices = listOf(vm.pageIndex).filter { it in pagesSnapshot.indices } +
            pagesSnapshot.indices.filter { it != vm.pageIndex }
        for (idx in orderedIndices) {
            val p = pagesSnapshot[idx]
            val texts = mutableListOf<String>()
            p.items.forEach { item ->
                when (item) {
                    is TextItem -> item.text.trim().takeIf { it.isNotBlank() }?.let { texts += it }
                    is StickyItem -> item.allText().trim().takeIf { it.isNotBlank() }?.let { texts += it }
                    is WriteBoxItem -> item.convertedText.trim().takeIf { it.isNotBlank() }?.let { texts += it }
                    is MindNodeItem -> listOfNotNull(
                        item.label.trim().takeIf { it.isNotBlank() },
                        item.notes.trim().takeIf { it.isNotBlank() },
                    ).joinToString(": ").takeIf { it.isNotBlank() }?.let { texts += it }
                    is TableItem -> item.cells.map { it.trim() }.filter { it.isNotBlank() }
                        .joinToString(" | ").takeIf { it.isNotBlank() }?.let { texts += it }
                    is WebLinkItem -> listOfNotNull(
                        item.title.trim().takeIf { it.isNotBlank() },
                        item.note.trim().takeIf { it.isNotBlank() },
                    ).joinToString(" — ").takeIf { it.isNotBlank() }?.let { texts += it }
                    else -> Unit
                }
            }
            if (idx == vm.pageIndex) {
                val hw = vm.recognizePageHandwriting(p)
                if (hw.isNotBlank()) texts += "[Handwritten]: $hw"
            }
            if (texts.isNotEmpty()) {
                val tag = if (idx == vm.pageIndex) " [Current Page]" else ""
                sb.append("Page ${idx + 1}$tag:\n")
                texts.forEach { sb.append("- ").append(it).append('\n') }
                sb.append('\n')
            }
        }
        return sb.toString().trim()
    }

    fun runLocalStudyEngine(task: AiTask, source: String, question: String): String {
        val stopWords = setOf("about", "after", "again", "among", "because", "could", "every", "first", "found", "great", "other", "should", "since", "still", "their", "there", "these", "thing", "think", "those", "through", "under", "using", "where", "which", "while", "would")
        val rawLines = source.lines().map { it.removePrefix("- ").trim() }.filter { it.length > 4 && !it.startsWith("Page ") }
        if (rawLines.isEmpty()) return "Add some typed text, sticky notes, or converted handwriting first so I can analyze your page."

        val freq = rawLines
            .flatMap { it.lowercase().split(Regex("[^a-z0-9]+")) }
            .filter { it.length >= 4 && it !in stopWords }
            .groupingBy { it }
            .eachCount()

        fun scoreLine(line: String): Int {
            val words = line.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }
            val tf = words.sumOf { freq[it] ?: 0 }
            val formulaBonus = if (line.contains('=') || line.contains('→') || line.contains(':')) 6 else 0
            return tf + formulaBonus
        }

        val ranked = rawLines.distinct().sortedByDescending { scoreLine(it) }
        return when (task) {
            AiTask.SUMMARIZE -> {
                val top = ranked.take(6).joinToString("\n• ", prefix = "• ")
                val wordCount = rawLines.sumOf { it.split(Regex("\\s+")).size }
                "Summary (${rawLines.size} blocks · ~$wordCount words):\n\n$top"
            }
            AiTask.REVISE -> {
                val formulas = rawLines.filter { it.contains('=') || it.contains('→') || Regex("\\d+").containsMatchIn(it) }.distinct().take(4)
                val keywords = freq.entries.sortedByDescending { it.value }.take(8)
                    .joinToString(" · ") { it.key.replaceFirstChar { c -> c.uppercase() } }
                buildString {
                    append("Key Topics:\n$keywords\n\n")
                    if (formulas.isNotEmpty()) {
                        append("Formulas & Key Facts:\n• ${formulas.joinToString("\n• ")}\n\n")
                    }
                    append("High-Priority Lines:\n• ${ranked.take(4).joinToString("\n• ")}")
                }
            }
            AiTask.FLASHCARDS -> {
                val cards = ranked.take(5).mapIndexed { i, line ->
                    val sep = listOf(": ", " = ", " - ", " is ").firstOrNull { line.contains(it) }
                    if (sep != null) {
                        val parts = line.split(sep, limit = 2)
                        "Q${i + 1}: Explain \"${parts[0].trim()}\"\nA: ${parts[1].trim()}"
                    } else {
                        "Q${i + 1}: Explain \"${line.take(44)}\"\nA: $line"
                    }
                }
                cards.joinToString("\n\n")
            }
            AiTask.MATH -> {
                val candidates = (listOf(question) + rawLines)
                    .flatMap { it.removePrefix("[Handwritten]:").trim().lines() }
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                val solved = candidates.mapNotNull { expr -> MathSolver.solveExpression(expr) }.distinct()
                if (solved.isNotEmpty()) {
                    "Solved Math:\n\n• ${solved.joinToString("\n• ")}"
                } else {
                    "No direct arithmetic expression found (e.g. 24 * 7 or sqrt(144)). Write an equation on the page or type it above."
                }
            }
            AiTask.ASK -> {
                val qWords = question.lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
                    .filter { it.length >= 2 && it !in stopWords }.toSet()
                val hits = if (qWords.isEmpty()) ranked.take(4)
                else rawLines
                    .map { line ->
                        val words = line.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).toSet()
                        line to qWords.intersect(words).sumOf { word -> 1.0 / (freq[word] ?: 1) }
                    }
                    .filter { it.second > 0 }
                    .sortedByDescending { it.second }
                    .map { it.first }
                if (hits.isEmpty()) return "The notebook has no matching passage for this question."
                val heading = if (question.isBlank()) "Top Highlights:" else "Best matches for \"$question\":"
                "$heading\n\n• ${hits.distinct().take(5).joinToString("\n• ")}"
            }
        }
    }

    suspend fun runGeminiIfConfigured(task: AiTask, source: String, question: String): Pair<String?, String?> {
        val key = apiKey.trim()
        if (key.isBlank()) return null to null
        return withContext(Dispatchers.IO) {
            runCatching {
                val instruction = when (task) {
                    AiTask.SUMMARIZE -> "Summarize these study notes clearly in concise bullet points."
                    AiTask.REVISE -> "List the most important revision topics, definitions, and formulas from these notes."
                    AiTask.FLASHCARDS -> "Create 5 concise Q&A flashcards/quiz questions from these notes."
                    AiTask.MATH -> "Solve the math equations or problems shown in these notes step by step. ${question.takeIf { it.isNotBlank() } ?: ""}"
                    AiTask.ASK -> "Answer this question clearly based on the notes: $question"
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
                val preferred = modelName.trim().ifBlank { "gemini-2.5-flash" }
                val models = listOf(preferred, "gemini-2.5-flash").distinct()
                var lastErr = "Cloud AI unavailable"
                for (model in models) {
                    val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${java.net.URLEncoder.encode(key, "UTF-8")}").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 10000
                        readTimeout = 25000
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        setRequestProperty("x-goog-api-key", key)
                        doOutput = true
                    }
                    try {
                        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                        if (conn.responseCode in 200..299) {
                            val res = JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                            val text = res.optJSONArray("candidates")
                                ?.optJSONObject(0)
                                ?.optJSONObject("content")
                                ?.optJSONArray("parts")
                                ?.optJSONObject(0)
                                ?.optString("text")
                                ?.takeIf { it.isNotBlank() }
                            if (text != null) return@withContext text to null
                            lastErr = "Cloud AI returned empty response"
                        } else {
                            val errBody = runCatching { conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } }.getOrNull()
                            val apiMsg = errBody?.let { runCatching { JSONObject(it).optJSONObject("error")?.optString("message") }.getOrNull() }
                            lastErr = if (!apiMsg.isNullOrBlank()) "Gemini API: $apiMsg" else "Cloud AI HTTP ${conn.responseCode}"
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                null to "$lastErr — using on-device engine"
            }.getOrElse { null to "Cloud AI offline — using on-device engine" }
        }
    }

    var statusNote by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    fun execute() {
        if (busy) return
        val task = selectedTask
        val question = prompt.trim()
        busy = true
        statusNote = null
        output = ""
        scope.launch {
            try {
                if (task == AiTask.MATH && question.isNotBlank()) {
                    MathSolver.solveExpression(question)?.let {
                        output = it
                        return@launch
                    }
                }
                val source = collectNotebookContext()
                val (cloud, cloudErr) = runGeminiIfConfigured(task, source, question)
                if (cloud != null) {
                    output = cloud
                    busy = false
                    return@launch
                }
                if (!activePack.builtIn && source.isNotBlank()) {
                    val instruction = when (task) {
                        AiTask.SUMMARIZE -> "Summarize these study notes clearly in concise bullet points."
                        AiTask.REVISE -> "List the most important revision topics, definitions, and formulas from these notes."
                        AiTask.FLASHCARDS -> "Create 5 concise Q&A flashcards from these notes."
                        AiTask.MATH -> "Solve the math expressions or problems in these notes step by step. ${prompt.takeIf { it.isNotBlank() } ?: ""}"
                        AiTask.ASK -> question.ifBlank { "Explain the key points of these notes." }
                    }
                    val (llmOut, llmErr) = OnDeviceAiModelManager.generateWithActiveLlm(
                        context = context,
                        systemPrompt = "You are a concise, helpful study assistant inside a note-taking app.",
                        notesContext = source,
                        userPrompt = instruction,
                        onToken = { partial -> scope.launch(Dispatchers.Main) { output = partial } },
                    )
                    if (llmOut != null) {
                        output = llmOut
                        statusNote = cloudErr
                        busy = false
                        return@launch
                    }
                    statusNote = listOfNotNull(cloudErr, llmErr).joinToString(" · ").takeIf { it.isNotBlank() }
                } else {
                    statusNote = cloudErr
                }
                output = withContext(Dispatchers.Default) { runLocalStudyEngine(task, source, question) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Exception) {
                statusNote = "AI error: ${t.message ?: "unexpected error"}"
                if (output.isBlank()) {
                    output = "Switched to safe fallback. Try again or pick another model."
                }
            } finally {
                busy = false
            }
        }
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (busy) Color(0xF20B0716) else MaterialTheme.colorScheme.background.copy(alpha = 0.90f))
            .pointerInput(Unit) {},
    ) {
        if (busy) AiParticlesOverlay(Modifier.fillMaxSize(), intensity = 0.95f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (apiKey.isBlank()) "Study AI · On-Device" else "Study AI · ${modelName.ifBlank { "Gemini" }}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Model: ${activePack.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                IconButton(onClick = { showModelsDialog = true }) {
                    Icon(Icons.Outlined.Memory, contentDescription = "On-Device Models")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (showModelsDialog) {
                AiModelsDialog(onDismiss = { showModelsDialog = false })
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (output.isNotBlank()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppSurface(
                            role = SurfaceRole.Frost,
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .aiAuroraBorder(active = busy, shape = RoundedCornerShape(24.dp)),
                        ) {
                            Text(
                                text = output,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(output)) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                            if (!vm.readOnly) {
                                Button(
                                    onClick = {
                                        vm.insertTextToPage(output)
                                        onDismiss()
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Insert to Page")
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (busy) "Thinking across your notes…" else "Ask or transform this notebook",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Reads text, sticky notes, tables, mind maps & handwriting on Page ${vm.pageIndex + 1}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            statusNote?.let { note ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))

            AppSurface(
                role = SurfaceRole.Frost,
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .aiAuroraBorder(active = busy, shape = RoundedCornerShape(28.dp)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    if (selectedTask == AiTask.ASK || selectedTask == AiTask.MATH) {
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = {
                                Text(
                                    if (selectedTask == AiTask.MATH) "Optional math expression (or leave blank to scan page)"
                                    else "Ask anything about this notebook",
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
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
                }
            }
        }
    }
}
