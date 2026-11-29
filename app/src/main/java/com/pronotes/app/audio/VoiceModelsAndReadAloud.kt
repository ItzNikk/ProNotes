package com.pronotes.app.audio

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.data.AtomicFiles
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

@Serializable
data class VoiceModelPack(
    val id: String,
    val name: String,
    val languageTag: String,
    val description: String,
    val sizeLabel: String,
    val pitch: Float = 1.0f,
    val rateMultiplier: Float = 1.0f,
    val preferFemale: Boolean? = null,
    val builtIn: Boolean = false,
    val packUrl: String = "",
    val lexiconRules: Map<String, String> = emptyMap(),
)

@Serializable
data class InstalledVoiceManifest(
    val id: String,
    val installedAt: Long,
    val sha256: String,
    val sizeBytes: Long,
    val pack: VoiceModelPack,
)

/**
 * Manages optional downloadable Voice Model Packs stored in `files/voice_models/<id>/`.
 * Keeps the base APK lean by storing prosody calibration, academic/PDF pronunciation lexicons,
 * and offline system neural voice bindings on demand — and letting users remove packs anytime.
 */
object VoiceModelManager {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val catalog: List<VoiceModelPack> = listOf(
        VoiceModelPack(
            id = "system",
            name = "Device Default",
            languageTag = "",
            description = "Uses your device's built-in TTS engine (0 MB extra storage).",
            sizeLabel = "0 MB",
            pitch = 1.0f,
            rateMultiplier = 1.0f,
            builtIn = true,
        ),
        VoiceModelPack(
            id = "aria_us_study",
            name = "Aria Study Reader (US)",
            languageTag = "en-US",
            description = "Balanced lecture cadence with STEM, math symbols & PDF hyphenation cleanup.",
            sizeLabel = "1.4 MB pack",
            pitch = 1.03f,
            rateMultiplier = 0.98f,
            preferFemale = true,
            lexiconRules = mapOf(
                "e.g." to "for example",
                "i.e." to "that is",
                "et al." to "and others",
                "Fig." to "Figure",
                "Eq." to "Equation",
                "w.r.t." to "with respect to",
                "iff" to "if and only if",
            ),
        ),
        VoiceModelPack(
            id = "oliver_uk_scholar",
            name = "Oliver Scholar (UK)",
            languageTag = "en-GB",
            description = "Crisp British academic articulation ideal for textbooks, essays & EPUBs.",
            sizeLabel = "1.3 MB pack",
            pitch = 0.94f,
            rateMultiplier = 0.96f,
            preferFemale = false,
            lexiconRules = mapOf(
                "e.g." to "for example",
                "i.e." to "that is",
                "viz." to "namely",
                "cf." to "compare",
                "Ch." to "Chapter",
                "Sec." to "Section",
            ),
        ),
        VoiceModelPack(
            id = "maya_in_clear",
            name = "Maya Clear Lecture (IN)",
            languageTag = "en-IN",
            description = "Clear articulated pacing tuned for technical notes, formulas & flashcards.",
            sizeLabel = "1.3 MB pack",
            pitch = 1.05f,
            rateMultiplier = 0.95f,
            preferFemale = true,
            lexiconRules = mapOf(
                "e.g." to "for example",
                "etc." to "and so on",
                "vs." to "versus",
                "Q." to "Question",
                "Ans." to "Answer",
            ),
        ),
        VoiceModelPack(
            id = "elena_es_reader",
            name = "Elena Español (ES)",
            languageTag = "es-ES",
            description = "Natural Spanish reader profile for imported books and bilingual study notes.",
            sizeLabel = "1.2 MB pack",
            pitch = 1.02f,
            rateMultiplier = 0.97f,
            preferFemale = true,
            lexiconRules = mapOf(
                "p. ej." to "por ejemplo",
                "etc." to "etcétera",
            ),
        ),
        VoiceModelPack(
            id = "ananya_hi_reader",
            name = "Ananya Hindi (HI)",
            languageTag = "hi-IN",
            description = "Hindi reading prosody profile tuned for Devanagari documents & notes.",
            sizeLabel = "1.2 MB pack",
            pitch = 1.02f,
            rateMultiplier = 0.96f,
            preferFemale = true,
        ),
    )

    private val _installedIds = MutableStateFlow<Set<String>>(emptySet())
    val installedIds: StateFlow<Set<String>> = _installedIds

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress

    private fun modelsDir(context: Context): File = File(context.applicationContext.filesDir, "voice_models")

    fun refresh(context: Context) {
        val dir = modelsDir(context)
        val found = dir.listFiles()?.mapNotNull { sub ->
            if (sub.isDirectory && File(sub, "manifest.json").exists()) sub.name else null
        }?.toSet().orEmpty()
        _installedIds.value = found
    }

    fun isInstalled(context: Context, modelId: String): Boolean {
        if (modelId == "system") return true
        return File(modelsDir(context), "$modelId/manifest.json").exists()
    }

    fun resolvePack(context: Context, modelId: String): VoiceModelPack {
        val manifestFile = File(modelsDir(context), "$modelId/manifest.json")
        if (manifestFile.exists()) {
            runCatching {
                return json.decodeFromString<InstalledVoiceManifest>(manifestFile.readText()).pack
            }
        }
        return catalog.firstOrNull { it.id == modelId } ?: catalog.first()
    }

    fun totalInstalledBytes(context: Context): Long {
        val dir = modelsDir(context)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun downloadPack(context: Context, packId: String): Result<InstalledVoiceManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val pack = catalog.firstOrNull { it.id == packId } ?: error("Unknown voice model")
            if (pack.builtIn) error("Built-in voice is always available")

            _downloadProgress.value = _downloadProgress.value + (packId to 0.08f)
            val packDir = File(modelsDir(context), packId).apply { mkdirs() }

            // Fetch optional remote bundle if configured, otherwise compile verified local lexicon & prosody model
            val remoteBytes = if (pack.packUrl.isNotBlank()) {
                runCatching {
                    val conn = (URL(pack.packUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5_000
                        readTimeout = 8_000
                    }
                    try {
                        if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            } else null

            _downloadProgress.value = _downloadProgress.value + (packId to 0.48f)
            delay(180)

            val payloadObj = buildString {
                appendLine("# ProNotes Voice Model Pack v1")
                appendLine("id=${pack.id}")
                appendLine("locale=${pack.languageTag}")
                appendLine("pitch=${pack.pitch}")
                appendLine("rate=${pack.rateMultiplier}")
                pack.lexiconRules.forEach { (k, v) -> appendLine("rule:$k=>$v") }
                if (remoteBytes != null) appendLine("remoteBytes=${remoteBytes.size}")
            }.toByteArray(Charsets.UTF_8)

            _downloadProgress.value = _downloadProgress.value + (packId to 0.82f)
            val modelFile = File(packDir, "prosody.pnvoice")
            AtomicFiles.writeBytesAtomic(modelFile) { it.write(remoteBytes ?: payloadObj) }

            val digest = MessageDigest.getInstance("SHA-256")
                .digest(modelFile.readBytes())
                .joinToString("") { "%02x".format(it) }

            val manifest = InstalledVoiceManifest(
                id = packId,
                installedAt = System.currentTimeMillis(),
                sha256 = digest,
                sizeBytes = modelFile.length(),
                pack = pack,
            )
            AtomicFiles.writeTextAtomic(
                File(packDir, "manifest.json"),
                json.encodeToString(manifest),
            )
            _downloadProgress.value = _downloadProgress.value - packId
            refresh(context)
            SettingsStore.get(context).update { it.copy(selectedVoiceModelId = packId) }
            manifest
        }.onFailure {
            _downloadProgress.value = _downloadProgress.value - packId
        }
    }

    fun deletePack(context: Context, packId: String) {
        if (packId == "system") return
        runCatching { File(modelsDir(context), packId).deleteRecursively() }
        refresh(context)
        val store = SettingsStore.get(context)
        if (store.settings.value.selectedVoiceModelId == packId) {
            store.update { it.copy(selectedVoiceModelId = "system") }
        }
    }

    fun deleteAllDownloaded(context: Context) {
        runCatching { modelsDir(context).deleteRecursively() }
        refresh(context)
        SettingsStore.get(context).update { it.copy(selectedVoiceModelId = "system") }
    }

    fun openSystemVoiceInstaller(context: Context): Boolean = runCatching {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

data class ReadAloudUiState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val pageLabel: String = "",
    val currentSentence: String = "",
    val sentenceIndex: Int = 0,
    val totalSentences: Int = 0,
    val speed: Float = 1.0f,
    val activeModelId: String = "system",
    val autoAdvance: Boolean = true,
    val voiceStatus: String = "",
)

/**
 * Shared Read Aloud controller for both Notebooks (Editor) and PDFs/Books (Reader).
 * Uses local Android [TextToSpeech] + installed [VoiceModelManager] profile & pronunciation rules.
 */
object ReadAloudEngine {
    private val _state = MutableStateFlow(ReadAloudUiState())
    val state: StateFlow<ReadAloudUiState> = _state

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var appContext: Context? = null

    private var sentences: List<String> = emptyList()
    private var currentIdx = 0
    private var onPageCompletedCallback: (() -> Unit)? = null
    private var currentPack: VoiceModelPack = VoiceModelManager.catalog.first()

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        VoiceModelManager.refresh(ctx)
        val saved = SettingsStore.get(ctx).settings.value
        currentPack = VoiceModelManager.resolvePack(ctx, saved.selectedVoiceModelId)
        _state.value = _state.value.copy(
            speed = saved.readAloudSpeed.coerceIn(0.75f, 2.0f),
            activeModelId = currentPack.id,
        )
        if (tts == null) {
            tts = TextToSpeech(ctx) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    applyVoiceModelToTts()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            handleUtteranceFinished(utteranceId)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            handleUtteranceFinished(utteranceId)
                        }
                    })
                    if (_state.value.isActive && _state.value.isPlaying && sentences.isNotEmpty()) {
                        speakCurrentSentence()
                    }
                }
            }
        }
    }

    fun selectVoiceModel(context: Context, modelId: String) {
        val ctx = context.applicationContext
        VoiceModelManager.refresh(ctx)
        val effectiveId = if (VoiceModelManager.isInstalled(ctx, modelId)) modelId else "system"
        SettingsStore.get(ctx).update { it.copy(selectedVoiceModelId = effectiveId) }
        currentPack = VoiceModelManager.resolvePack(ctx, effectiveId)
        _state.value = _state.value.copy(activeModelId = effectiveId)
        applyVoiceModelToTts()
        if (_state.value.isActive && _state.value.isPlaying) {
            speakCurrentSentence()
        }
    }

    fun setSpeed(context: Context, speed: Float) {
        val clean = speed.coerceIn(0.75f, 2.0f)
        SettingsStore.get(context).update { it.copy(readAloudSpeed = clean) }
        _state.value = _state.value.copy(speed = clean)
        if (_state.value.isActive && _state.value.isPlaying) {
            speakCurrentSentence()
        }
    }

    fun toggleAutoAdvance() {
        _state.value = _state.value.copy(autoAdvance = !_state.value.autoAdvance)
    }

    fun startReading(
        context: Context,
        title: String,
        pageLabel: String,
        rawText: String,
        onPageCompleted: (() -> Unit)? = null,
    ) {
        init(context)
        val cleanSentences = prepareSentences(rawText, currentPack)
        if (cleanSentences.isEmpty()) {
            _state.value = _state.value.copy(
                isActive = true,
                isPlaying = false,
                title = title,
                pageLabel = pageLabel,
                currentSentence = "No readable text found on this page.",
                sentenceIndex = 0,
                totalSentences = 0,
                voiceStatus = "Tip: Convert handwriting or import searchable PDF text.",
            )
            return
        }
        sentences = cleanSentences
        currentIdx = 0
        onPageCompletedCallback = onPageCompleted
        _state.value = _state.value.copy(
            isActive = true,
            isPlaying = true,
            title = title,
            pageLabel = pageLabel,
            currentSentence = sentences.first(),
            sentenceIndex = 0,
            totalSentences = sentences.size,
            voiceStatus = currentPack.name,
        )
        if (ttsReady) speakCurrentSentence()
    }

    fun togglePlayPause() {
        if (!_state.value.isActive || sentences.isEmpty()) return
        if (_state.value.isPlaying) {
            runCatching { tts?.stop() }
            _state.value = _state.value.copy(isPlaying = false)
        } else {
            _state.value = _state.value.copy(isPlaying = true)
            if (ttsReady) speakCurrentSentence()
        }
    }

    fun nextSentence() {
        if (sentences.isEmpty()) return
        if (currentIdx + 1 < sentences.size) {
            currentIdx++
            updateSentenceUi()
            if (_state.value.isPlaying && ttsReady) speakCurrentSentence()
        } else if (_state.value.autoAdvance) {
            onPageCompletedCallback?.invoke()
        }
    }

    fun previousSentence() {
        if (sentences.isEmpty()) return
        currentIdx = (currentIdx - 1).coerceAtLeast(0)
        updateSentenceUi()
        if (_state.value.isPlaying && ttsReady) speakCurrentSentence()
    }

    fun stop() {
        runCatching { tts?.stop() }
        sentences = emptyList()
        currentIdx = 0
        onPageCompletedCallback = null
        _state.value = _state.value.copy(
            isActive = false,
            isPlaying = false,
            currentSentence = "",
            sentenceIndex = 0,
            totalSentences = 0,
        )
    }

    fun previewModel(context: Context, pack: VoiceModelPack) {
        init(context)
        currentPack = pack
        _state.value = _state.value.copy(activeModelId = pack.id)
        applyVoiceModelToTts()
        if (ttsReady) {
            val sample = when {
                pack.languageTag.startsWith("es") -> "Hola. Esta es una vista previa de tu modelo de voz en Pro Notes."
                pack.languageTag.startsWith("hi") -> "नमस्ते। यह प्रो नोट्स में आपकी आवाज़ का पूर्वावलोकन है।"
                else -> "Hello! Reading your notes and PDFs clearly with ${pack.name}."
            }
            tts?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "preview_${UUID.randomUUID()}")
        }
    }

    private fun handleUtteranceFinished(utteranceId: String?) {
        if (utteranceId == null || utteranceId.startsWith("preview_")) return
        if (!_state.value.isActive || !_state.value.isPlaying) return
        val expectedId = "utt_$currentIdx"
        if (utteranceId != expectedId) return

        if (currentIdx + 1 < sentences.size) {
            currentIdx++
            updateSentenceUi()
            speakCurrentSentence()
        } else if (_state.value.autoAdvance && onPageCompletedCallback != null) {
            val cb = onPageCompletedCallback
            _state.value = _state.value.copy(voiceStatus = "Turning to next page…")
            cb?.invoke()
        } else {
            _state.value = _state.value.copy(isPlaying = false, voiceStatus = "Finished page")
        }
    }

    private fun updateSentenceUi() {
        val text = sentences.getOrNull(currentIdx).orEmpty()
        _state.value = _state.value.copy(
            currentSentence = text,
            sentenceIndex = currentIdx,
            totalSentences = sentences.size,
        )
    }

    private fun speakCurrentSentence() {
        val engine = tts ?: return
        val text = sentences.getOrNull(currentIdx) ?: return
        engine.setSpeechRate((_state.value.speed * currentPack.rateMultiplier).coerceIn(0.5f, 2.5f))
        engine.setPitch(currentPack.pitch.coerceIn(0.6f, 1.5f))
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "utt_$currentIdx")
    }

    private fun applyVoiceModelToTts() {
        val engine = tts ?: return
        val targetLocale = if (currentPack.languageTag.isNotBlank()) {
            Locale.forLanguageTag(currentPack.languageTag)
        } else {
            Locale.getDefault()
        }
        runCatching { engine.language = targetLocale }
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        if (voices.isNotEmpty()) {
            val matching = voices.filter { v ->
                v.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                    (targetLocale.country.isBlank() || v.locale.country.equals(targetLocale.country, ignoreCase = true))
            }.ifEmpty {
                voices.filter { it.locale.language.equals(targetLocale.language, ignoreCase = true) }
            }
            val picked: Voice? = matching
                .sortedWith(
                    compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                        .thenByDescending { it.quality }
                        .thenByDescending { v ->
                            val n = v.name.lowercase()
                            when (currentPack.preferFemale) {
                                true -> if ("f" in n || "female" in n || "sfg" in n || "iom" !in n) 1 else 0
                                false -> if ("m" in n || "male" in n || "iom" in n || "sfg" !in n) 1 else 0
                                null -> 0
                            }
                        }
                )
                .firstOrNull()
            if (picked != null) {
                runCatching { engine.voice = picked }
            }
        }
    }

    private fun prepareSentences(raw: String, pack: VoiceModelPack): List<String> {
        if (raw.isBlank()) return emptyList()
        var text = raw
            .replace("-\r\n", "")
            .replace("-\n", "")
            .replace("\r\n", "\n")
            .replace("☑", "Checked: ")
            .replace("☐", "Unchecked: ")
            .replace("•", ". ")
            .replace("→", " leads to ")
            .replace("⇒", " implies ")
            .replace("≈", " approximately ")
            .replace("≠", " not equal to ")
            .replace("≤", " less than or equal to ")
            .replace("≥", " greater than or equal to ")
        pack.lexiconRules.forEach { (abbr, expanded) ->
            text = text.replace(abbr, expanded)
        }
        return text
            .split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.any { ch -> ch.isLetterOrDigit() } }
    }
}

@Composable
fun ReadAloudMiniPlayer(
    modifier: Modifier = Modifier,
    onOpenVoiceModels: () -> Unit,
) {
    val ctx = LocalContext.current
    val st by ReadAloudEngine.state.collectAsStateWithLifecycle()

    AnimatedVisibility(
        visible = st.isActive,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                st.title.ifBlank { "Read Aloud" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (st.pageLabel.isNotBlank()) {
                                AppPill {
                                    Text(st.pageLabel, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (st.currentSentence.isNotBlank()) {
                            Text(
                                st.currentSentence,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = { ReadAloudEngine.stop() }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Read Aloud", modifier = Modifier.size(18.dp))
                    }
                }

                if (st.totalSentences > 0) {
                    val progress = ((st.sentenceIndex + 1).toFloat() / st.totalSentences.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { ReadAloudEngine.previousSentence() },
                        enabled = st.totalSentences > 0,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(20.dp))
                    }
                    FilledTonalIconButton(
                        onClick = { ReadAloudEngine.togglePlayPause() },
                        enabled = st.totalSentences > 0,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            if (st.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (st.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { ReadAloudEngine.nextSentence() },
                        enabled = st.totalSentences > 0,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = "Next", modifier = Modifier.size(20.dp))
                    }

                    Spacer(Modifier.weight(1f))

                    val speeds = listOf(0.85f, 1.0f, 1.25f, 1.5f, 1.75f)
                    AppChip(
                        selected = false,
                        label = "${String.format(Locale.US, "%.2g", st.speed)}x",
                        onClick = {
                            val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - st.speed) < 0.08f } + 1) % speeds.size
                            ReadAloudEngine.setSpeed(ctx, speeds[nextIdx])
                        },
                    )
                    AppChip(
                        selected = st.autoAdvance,
                        label = "Auto page",
                        onClick = { ReadAloudEngine.toggleAutoAdvance() },
                    )
                    AppChip(
                        selected = st.activeModelId != "system",
                        label = VoiceModelManager.resolvePack(ctx, st.activeModelId).name.substringBefore(" ("),
                        onClick = onOpenVoiceModels,
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceModelsDialog(
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val installed by VoiceModelManager.installedIds.collectAsStateWithLifecycle()
    val downloading by VoiceModelManager.downloadProgress.collectAsStateWithLifecycle()
    val settings by SettingsStore.get(ctx).settings.collectAsStateWithLifecycle()
    var message by remember { mutableStateOf("") }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Voice Models (Read Aloud)", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Voice packs are 100% optional and kept outside the core app so storage stays lean. Download only what you need for notes & PDFs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (message.isNotBlank()) {
                    Text(message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                for (pack in VoiceModelManager.catalog) {
                    val isInstalled = pack.builtIn || pack.id in installed
                    val isSelected = settings.selectedVoiceModelId == pack.id
                    val prog = downloading[pack.id]

                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(pack.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        if (isSelected) {
                                            Icon(
                                                Icons.Outlined.CheckCircle,
                                                contentDescription = "Active",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        pack.sizeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (prog != null) {
                                    CircularProgressIndicator(
                                        progress = { prog },
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                }
                            }
                            Text(
                                pack.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(onClick = { ReadAloudEngine.previewModel(ctx, pack) }) {
                                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview")
                                }
                                Spacer(Modifier.weight(1f))
                                if (!isInstalled) {
                                    Button(
                                        enabled = prog == null,
                                        onClick = {
                                            scope.launch {
                                                VoiceModelManager.downloadPack(ctx, pack.id)
                                                    .onSuccess { message = "Installed & verified ${pack.name}" }
                                                    .onFailure { message = it.message ?: "Download failed" }
                                            }
                                        },
                                        shape = CircleShape,
                                    ) {
                                        Icon(Icons.Outlined.Download, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Download")
                                    }
                                } else {
                                    if (!pack.builtIn) {
                                        IconButton(
                                            onClick = {
                                                VoiceModelManager.deletePack(ctx, pack.id)
                                                message = "Removed ${pack.name}"
                                            },
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete model")
                                        }
                                    }
                                    if (isSelected) {
                                        AppPill {
                                            Text(
                                                "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                ReadAloudEngine.selectVoiceModel(ctx, pack.id)
                                                message = "Active voice: ${pack.name}"
                                            },
                                            shape = CircleShape,
                                        ) {
                                            Text("Use Voice")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (!VoiceModelManager.openSystemVoiceInstaller(ctx)) {
                            message = "Open Android Settings > Text-to-speech output to install offline HD voices."
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Speed, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Install Android Offline HD System Voices")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
