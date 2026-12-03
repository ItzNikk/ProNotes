package com.pronotes.app.editor

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.llamatik.core.platform.LlamaBridge
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.SurfaceRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

data class AiModelPack(
    val id: String,
    val name: String,
    val family: String,
    val description: String,
    val sizeLabel: String,
    val downloadUrl: String = "",
    val builtIn: Boolean = false,
)

object OnDeviceAiModelManager {
    private const val PREFS = "pronotes_ai_models"
    private const val KEY_ACTIVE = "active_model_id"

    val catalog: List<AiModelPack> = listOf(
        AiModelPack(
            id = "builtin_fast",
            name = "Instant Offline Engine",
            family = "Built-in · Zero Download",
            description = "Fast extractive summarizer, formula & keyword matcher built into ProNotes.",
            sizeLabel = "0 MB",
            builtIn = true,
        ),
        AiModelPack(
            id = "smollm2_135m_q4",
            name = "SmolLM2 135M Instruct",
            family = "HuggingFaceTB · Q4_K_M GGUF",
            description = "Ultra-tiny open-source LLM (~92 MB) — runs smoothly on almost any device.",
            sizeLabel = "~92 MB",
            downloadUrl = "https://huggingface.co/unsloth/SmolLM2-135M-Instruct-GGUF/resolve/main/SmolLM2-135M-Instruct-Q4_K_M.gguf",
        ),
        AiModelPack(
            id = "smollm2_360m_q4",
            name = "SmolLM2 360M Instruct",
            family = "HuggingFaceTB · Q4_K_M GGUF",
            description = "Ultra-lightweight open-source LLM for quick summaries & Q&A on any phone.",
            sizeLabel = "~271 MB",
            downloadUrl = "https://huggingface.co/unsloth/SmolLM2-360M-Instruct-GGUF/resolve/main/SmolLM2-360M-Instruct-Q4_K_M.gguf",
        ),
        AiModelPack(
            id = "qwen25_05b_q4",
            name = "Qwen 2.5 0.5B Instruct",
            family = "Alibaba Qwen · Q4_K_M GGUF",
            description = "Fast open-source model with strong reasoning, flashcards & math notes.",
            sizeLabel = "~398 MB",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
        ),
        AiModelPack(
            id = "tinyllama_11b_q4",
            name = "TinyLlama 1.1B Chat",
            family = "TinyLlama · Q4_K_M GGUF",
            description = "Balanced open-source chat & study assistant for tablets and mid-range phones.",
            sizeLabel = "~669 MB",
            downloadUrl = "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf",
        ),
        AiModelPack(
            id = "qwen25_15b_q4",
            name = "Qwen 2.5 1.5B Instruct",
            family = "Alibaba Qwen · Q4_K_M GGUF",
            description = "High-accuracy open-source LLM for deep study notes, quizzes & explanations.",
            sizeLabel = "~986 MB",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
        ),
    )

    private val _installedIds = MutableStateFlow(setOf("builtin_fast"))
    val installedIds: StateFlow<Set<String>> = _installedIds

    private val _activeModelId = MutableStateFlow("builtin_fast")
    val activeModelId: StateFlow<String> = _activeModelId

    private val _downloadingId = MutableStateFlow<String?>(null)
    val downloadingId: StateFlow<String?> = _downloadingId

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress

    private val _downloadStatus = MutableStateFlow("")
    val downloadStatus: StateFlow<String> = _downloadStatus

    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var downloadJob: Job? = null
    private var loadedModelPath: String? = null

    private fun modelsDir(context: Context): File =
        File(context.filesDir, "ai_models").apply { if (!exists()) mkdirs() }

    private fun modelFile(context: Context, id: String): File =
        File(modelsDir(context), "$id.gguf")

    fun refresh(context: Context) {
        val dir = modelsDir(context)
        val onDisk = dir.listFiles()
            ?.filter { it.extension == "gguf" && isModelFile(it) }
            ?.map { it.nameWithoutExtension }
            ?.toSet()
            ?: emptySet()
        val installed = onDisk + "builtin_fast"
        _installedIds.value = installed
        val savedActive = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE, "builtin_fast") ?: "builtin_fast"
        _activeModelId.value = if (savedActive in installed) savedActive else "builtin_fast"
    }

    fun selectModel(context: Context, id: String) {
        if (id !in _installedIds.value) return
        _activeModelId.value = id
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE, id)
            .apply()
    }

    fun deleteModel(context: Context, id: String) {
        if (id == "builtin_fast") return
        val f = modelFile(context, id)
        if (loadedModelPath == f.absolutePath) loadedModelPath = null
        runCatching { f.delete() }
        if (_activeModelId.value == id) {
            selectModel(context, "builtin_fast")
        }
        refresh(context)
    }

    fun cancelDownload() {
        downloadJob?.cancel()
    }

    fun enqueueDownload(context: Context, packs: List<AiModelPack>) {
        if (downloadJob != null) return
        val app = context.applicationContext
        val queue = packs.filter { !it.builtIn && it.id !in _installedIds.value }
        if (queue.isEmpty()) return
        val job = downloadScope.launch(start = CoroutineStart.LAZY) {
            val failures = mutableListOf<String>()
            try {
                for (pack in queue) {
                    _downloadingId.value = pack.id
                    _downloadProgress.value = 0f
                    _downloadStatus.value = "Connecting for ${pack.name}"
                    try {
                        withContext(Dispatchers.IO) { downloadFile(app, pack) }
                        refresh(app)
                        if (queue.size == 1) selectModel(app, pack.id)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        failures += "${pack.name}: ${failure.message ?: "Network error"}"
                    }
                }
                _downloadStatus.value = if (failures.isEmpty()) {
                    if (queue.size == 1) "Downloaded ${queue.first().name}" else "All models downloaded"
                } else failures.joinToString("\n")
            } catch (cancelled: CancellationException) {
                _downloadStatus.value = "Download cancelled"
                throw cancelled
            } finally {
                downloadJob = null
                _downloadingId.value = null
                _downloadProgress.value = 0f
            }
        }
        downloadJob = job
        job.start()
    }

    private suspend fun downloadFile(context: Context, pack: AiModelPack) {
        val target = modelFile(context, pack.id)
        val part = File(target.parentFile, "${target.name}.part")
        val connection = (URL(pack.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "ProNotes-Android")
            setRequestProperty("Accept-Encoding", "identity")
        }
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
            val length = connection.contentLengthLong
            check(length <= target.parentFile!!.usableSpace) { "Not enough free storage" }
            var bytes = 0L
            var reported = 0L
            connection.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        bytes += count
                        if (bytes - reported >= 1024 * 1024) {
                            reported = bytes
                            if (length > 0) _downloadProgress.value = (bytes.toFloat() / length).coerceIn(0f, 1f)
                            _downloadStatus.value = "${bytes / (1024 * 1024)} MB downloaded · ${pack.name}"
                        }
                    }
                    output.fd.sync()
                }
            }
            currentCoroutineContext().ensureActive()
            check(length <= 0 || bytes == length) { "Incomplete download" }
            check(isModelFile(part)) { "Invalid GGUF model" }
            android.system.Os.rename(part.absolutePath, target.absolutePath)
        } finally {
            connection.disconnect()
            part.delete()
        }
    }

    private fun isModelFile(file: File): Boolean =
        file.isFile && file.length() > 1_000_000L && runCatching {
            file.inputStream().buffered().use { input -> "GGUF".all { input.read() == it.code } }
        }.getOrDefault(false)

    fun activePack(context: Context): AiModelPack {
        val id = _activeModelId.value
        return catalog.firstOrNull { it.id == id } ?: catalog.first()
    }

    suspend fun generateWithActiveLlm(
        context: Context,
        systemPrompt: String,
        notesContext: String,
        userPrompt: String,
        onToken: (String) -> Unit,
    ): Pair<String?, String?> {
        val pack = activePack(context)
        if (pack.builtIn) return null to null
        val file = modelFile(context, pack.id)
        if (!file.exists()) return null to "Model file missing — using built-in engine"

        return withContext(Dispatchers.IO) {
            runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                val memInfo = android.app.ActivityManager.MemoryInfo()
                am?.getMemoryInfo(memInfo)
                if (memInfo.availMem > 0L && file.length() > 450_000_000L && memInfo.availMem < 1_200_000_000L) {
                    return@withContext null to "Low free RAM for ${pack.name} — try SmolLM2 135M or Instant Engine"
                }
                if (loadedModelPath != file.absolutePath) {
                    val ok = LlamaBridge.initGenerateModel(file.absolutePath)
                    if (!ok) return@withContext null to "Could not load ${pack.name} — using built-in engine"
                    loadedModelPath = file.absolutePath
                }
                val sb = StringBuilder()
                val errMsg = suspendCancellableCoroutine<String?> { cont ->
                    val finished = java.util.concurrent.atomic.AtomicBoolean(false)
                    try {
                        LlamaBridge.generateWithContextStream(
                            system = systemPrompt,
                            context = notesContext.take(6000),
                            user = userPrompt,
                            onDelta = { token ->
                                sb.append(token)
                                onToken(sb.toString())
                            },
                            onDone = {
                                if (finished.compareAndSet(false, true) && cont.isActive) cont.resume(null)
                            },
                            onError = { msg ->
                                if (finished.compareAndSet(false, true) && cont.isActive) cont.resume(msg)
                            },
                        )
                    } catch (t: Throwable) {
                        if (finished.compareAndSet(false, true) && cont.isActive) {
                            cont.resume(t.message ?: "Native inference failed")
                        }
                    }
                }
                val finalOut = sb.toString().trim()
                if (finalOut.isNotBlank()) finalOut to errMsg
                else null to (errMsg ?: "Empty model output")
            }.getOrElse { e ->
                null to "On-device LLM error: ${e.message ?: "unknown"}"
            }
        }
    }
}

@Composable
fun AiModelsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current

    LaunchedEffect(Unit) { OnDeviceAiModelManager.refresh(context) }

    val installed by OnDeviceAiModelManager.installedIds.collectAsStateWithLifecycle()
    val activeId by OnDeviceAiModelManager.activeModelId.collectAsStateWithLifecycle()
    val downloadingId by OnDeviceAiModelManager.downloadingId.collectAsStateWithLifecycle()
    val progress by OnDeviceAiModelManager.downloadProgress.collectAsStateWithLifecycle()
    val status by OnDeviceAiModelManager.downloadStatus.collectAsStateWithLifecycle()

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Open-Source AI Models")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Download free open-source GGUF models (Qwen 2.5, SmolLM2, TinyLlama) from Hugging Face to run AI completely offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (status.isNotBlank()) {
                    Text(
                        status,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                val missing = OnDeviceAiModelManager.catalog.filter { it.id !in installed && !it.builtIn }
                if (missing.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { OnDeviceAiModelManager.enqueueDownload(context, missing) },
                        enabled = downloadingId == null,
                    ) { Text("Download all missing models") }
                }
                OnDeviceAiModelManager.catalog.forEach { pack ->
                    val isInstalled = pack.id in installed
                    val isActive = pack.id == activeId
                    val isDownloading = pack.id == downloadingId
                    AppSurface(
                        role = SurfaceRole.Frost,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        pack.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "${pack.family} · ${pack.sizeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (isActive) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = "Active",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Text(
                                pack.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (isDownloading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.weight(1f).height(5.dp),
                                    )
                                    IconButton(
                                        onClick = { OnDeviceAiModelManager.cancelDownload() },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Cancel", modifier = Modifier.size(16.dp))
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isInstalled && !pack.builtIn) {
                                        IconButton(
                                            onClick = { OnDeviceAiModelManager.deleteModel(context, pack.id) },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete model",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    if (isInstalled) {
                                        if (isActive) {
                                            OutlinedButton(onClick = {}, enabled = false, shape = CircleShape) {
                                                Text("Active")
                                            }
                                        } else {
                                            Button(
                                                onClick = { OnDeviceAiModelManager.selectModel(context, pack.id) },
                                                shape = CircleShape,
                                            ) {
                                                Text("Use Model")
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                OnDeviceAiModelManager.enqueueDownload(context, listOf(pack))
                                            },
                                            enabled = downloadingId == null,
                                            shape = CircleShape,
                                        ) {
                                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Download")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
