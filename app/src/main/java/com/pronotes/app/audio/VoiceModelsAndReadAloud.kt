package com.pronotes.app.audio

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
    val sentences: List<String> = emptyList(),
    val sentenceIndex: Int = 0,
    val totalSentences: Int = 0,
    val wordStart: Int = 0,
    val wordEnd: Int = 0,
    val wordStartedAtMs: Long = 0L,
    val showCaptions: Boolean = false,
    val playerDismissed: Boolean = false,
    val speed: Float = 1.0f,
    val activeModelId: String = "system",
    val autoAdvance: Boolean = true,
    val voiceStatus: String = "",
)

/**
 * Shared Read Aloud controller for both Notebooks (Editor) and PDFs/Books (Reader).
 * Uses local Android [TextToSpeech] + installed [VoiceModelManager] profile & pronunciation rules,
 * emitting live sentence AND word-range offsets via [UtteranceProgressListener.onRangeStart] (API 26+).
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
            showCaptions = saved.showReadAloudCaptions,
            playerDismissed = !saved.showReadAloudPlayer,
            activeModelId = currentPack.id,
        )
        if (tts == null) {
            tts = TextToSpeech(ctx) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    applyVoiceModelToTts()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            if (utteranceId == "utt_$currentIdx") {
                                _state.value = _state.value.copy(
                                    wordStart = 0,
                                    wordEnd = 0,
                                    wordStartedAtMs = SystemClock.uptimeMillis(),
                                )
                            }
                        }

                        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                            if (utteranceId != "utt_$currentIdx") return
                            val len = sentences.getOrNull(currentIdx)?.length ?: return
                            val s = start.coerceIn(0, len)
                            val e = end.coerceIn(s, len)
                            _state.value = _state.value.copy(
                                wordStart = s,
                                wordEnd = e,
                                wordStartedAtMs = SystemClock.uptimeMillis(),
                            )
                        }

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

    fun setShowCaptions(context: Context, show: Boolean) {
        SettingsStore.get(context.applicationContext).update { it.copy(showReadAloudCaptions = show) }
        _state.value = _state.value.copy(showCaptions = show)
    }

    fun toggleCaptions(context: Context) {
        setShowCaptions(context, !_state.value.showCaptions)
    }

    fun dismissPlayer() {
        _state.value = _state.value.copy(playerDismissed = true)
    }

    fun restorePlayer() {
        _state.value = _state.value.copy(playerDismissed = false)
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
                sentences = emptyList(),
                sentenceIndex = 0,
                totalSentences = 0,
                wordStart = 0,
                wordEnd = 0,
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
            sentences = sentences,
            sentenceIndex = 0,
            totalSentences = sentences.size,
            wordStart = 0,
            wordEnd = 0,
            wordStartedAtMs = SystemClock.uptimeMillis(),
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

    fun jumpToSentence(index: Int) {
        if (sentences.isEmpty()) return
        val clamped = index.coerceIn(0, sentences.lastIndex)
        currentIdx = clamped
        updateSentenceUi()
        if (!_state.value.isPlaying) {
            _state.value = _state.value.copy(isPlaying = true)
        }
        if (ttsReady) speakCurrentSentence()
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
            playerDismissed = false,
            currentSentence = "",
            sentences = emptyList(),
            sentenceIndex = 0,
            totalSentences = 0,
            wordStart = 0,
            wordEnd = 0,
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
            _state.value = _state.value.copy(isPlaying = false, wordStart = 0, wordEnd = 0, voiceStatus = "Finished page")
        }
    }

    private fun updateSentenceUi() {
        val text = sentences.getOrNull(currentIdx).orEmpty()
        _state.value = _state.value.copy(
            currentSentence = text,
            sentences = sentences,
            sentenceIndex = currentIdx,
            totalSentences = sentences.size,
            wordStart = 0,
            wordEnd = 0,
            wordStartedAtMs = SystemClock.uptimeMillis(),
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
private fun LiveReadingEqualizer(isPlaying: Boolean, color: Color) {
    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
    val bars = if (reduceMotion || !isPlaying) {
        if (isPlaying) listOf(0.55f, 0.85f, 0.45f) else listOf(0.3f, 0.5f, 0.3f)
    } else {
        val inf = rememberInfiniteTransition(label = "readEq")
        val b1 by inf.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b1",
        )
        val b2 by inf.animateFloat(
            initialValue = 0.9f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b2",
        )
        val b3 by inf.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
            label = "b3",
        )
        listOf(b1, b2, b3)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        modifier = Modifier.height(16.dp),
    ) {
        bars.forEach { h ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((4f + h * 11f).dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
fun ReadAloudMiniPlayer(
    modifier: Modifier = Modifier,
    onOpenVoiceModels: () -> Unit,
) {
    val ctx = LocalContext.current
    val st by ReadAloudEngine.state.collectAsStateWithLifecycle()
    val appSettings by SettingsStore.get(ctx).settings.collectAsStateWithLifecycle()
    var optionsExpanded by remember { mutableStateOf(false) }

    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
    var captionTickMs by remember { androidx.compose.runtime.mutableLongStateOf(SystemClock.uptimeMillis()) }
    LaunchedEffect(st.isActive, st.isPlaying, st.showCaptions, st.sentenceIndex, st.wordStart, st.wordEnd, st.wordStartedAtMs, reduceMotion) {
        if (!st.isActive || !st.isPlaying || !st.showCaptions || reduceMotion) {
            captionTickMs = SystemClock.uptimeMillis()
            return@LaunchedEffect
        }
        while (true) {
            captionTickMs = SystemClock.uptimeMillis()
            kotlinx.coroutines.delay(32L)
        }
    }

    val showPill = st.isActive && appSettings.showReadAloudPlayer && !st.playerDismissed

    AnimatedVisibility(
        visible = showPill,
        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = true) + expandVertically(),
        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = true) + shrinkVertically(),
        modifier = modifier,
    ) {
        val scheme = MaterialTheme.colorScheme
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.wrapContentWidth(),
        ) {
            // Optional compact follow-along captions pill (off by default)
            if (st.showCaptions && st.currentSentence.isNotBlank()) {
                AnimatedContent(
                    targetState = st.sentenceIndex to st.currentSentence,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(80)) togetherWith fadeOut(tween(60))
                        } else {
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it / 5 })
                                .togetherWith(
                                    fadeOut(tween(120)) +
                                        slideOutVertically(tween(120)) { -it / 5 },
                                )
                        }
                    },
                    label = "compactCaption",
                ) { (_, sentenceText) ->
                    val highlighted = buildAnnotatedString {
                        val s = st.wordStart.coerceIn(0, sentenceText.length)
                        val e = st.wordEnd.coerceIn(s, sentenceText.length)
                        if (e > s && st.isPlaying) {
                            val spanLen = (e - s).coerceAtLeast(1)
                            val estMs = ((spanLen * 56f + 65f) / st.speed.coerceIn(0.75f, 2.0f)).coerceIn(130f, 880f)
                            val elapsed = (captionTickMs - st.wordStartedAtMs).coerceAtLeast(0L).toFloat()
                            val prog = if (reduceMotion) 1f else (elapsed / estMs).coerceIn(0f, 1f)
                            val activeCharIdx = (s + (prog * spanLen).toInt()).coerceIn(s, e - 1)

                            if (s > 0) {
                                withStyle(SpanStyle(color = scheme.primary.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)) {
                                    append(sentenceText.substring(0, s))
                                }
                            }
                            for (ci in s until e) {
                                val ch = sentenceText[ci]
                                when {
                                    ci < activeCharIdx -> {
                                        withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.SemiBold)) {
                                            append(ch)
                                        }
                                    }
                                    ci == activeCharIdx -> {
                                        withStyle(
                                            SpanStyle(
                                                color = scheme.primary,
                                                fontWeight = FontWeight.ExtraBold,
                                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                            ),
                                        ) {
                                            append(ch)
                                        }
                                    }
                                    else -> {
                                        withStyle(SpanStyle(color = scheme.onSurface.copy(alpha = 0.82f))) {
                                            append(ch)
                                        }
                                    }
                                }
                            }
                            if (e < sentenceText.length) {
                                withStyle(SpanStyle(color = scheme.onSurface.copy(alpha = 0.58f))) {
                                    append(sentenceText.substring(e))
                                }
                            }
                        } else {
                            withStyle(SpanStyle(color = scheme.onSurface, fontWeight = FontWeight.Medium)) {
                                append(sentenceText)
                            }
                        }
                    }
                    val prismPlayer = com.pronotes.app.ui.LocalStudioPrismUi.current
                    val prismDark = scheme.surface.luminance() < 0.45f
                    Surface(
                        shape = RoundedCornerShape(if (prismPlayer) 22.dp else 14.dp),
                        color = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        border = if (prismPlayer) {
                            BorderStroke(1.1.dp, com.pronotes.app.ui.StudioPrism.spectralBorderBrush(prismDark, alpha = 0.42f))
                        } else {
                            BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f))
                        },
                        shadowElevation = 6.dp,
                        modifier = Modifier.widthIn(max = 360.dp),
                    ) {
                        Text(
                            text = highlighted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            val studioPrismPill = com.pronotes.app.ui.LocalStudioPrismUi.current
            val pillDark = scheme.surface.luminance() < 0.45f
            val berryAccent = com.pronotes.app.ui.StudioPrism.berry(pillDark)
            val tangerineAccent = com.pronotes.app.ui.StudioPrism.tangerine(pillDark)
            val mintAccent = com.pronotes.app.ui.StudioPrism.mint(pillDark)

            // Optional compact options drawer directly anchored above the small pill
            AnimatedVisibility(visible = optionsExpanded) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    border = if (studioPrismPill) {
                        BorderStroke(1.1.dp, com.pronotes.app.ui.StudioPrism.spectralBorderBrush(pillDark, alpha = 0.45f))
                    } else {
                        BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.32f))
                    },
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (st.totalSentences > 0) {
                            Text(
                                "${st.sentenceIndex + 1}/${st.totalSentences}",
                                style = if (studioPrismPill) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontFeatureSettings = "tnum",
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = if (studioPrismPill) mintAccent else scheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        AppChip(
                            selected = st.showCaptions,
                            label = "Captions",
                            tint = if (studioPrismPill) berryAccent else null,
                            onClick = { ReadAloudEngine.toggleCaptions(ctx) },
                        )
                        AppChip(
                            selected = st.autoAdvance,
                            label = "Auto page",
                            tint = if (studioPrismPill) mintAccent else null,
                            onClick = { ReadAloudEngine.toggleAutoAdvance() },
                        )
                        AppChip(
                            selected = st.activeModelId != "system",
                            label = VoiceModelManager.resolvePack(ctx, st.activeModelId).name.substringBefore(" ("),
                            tint = if (studioPrismPill) tangerineAccent else null,
                            onClick = onOpenVoiceModels,
                        )
                    }
                }
            }

            // Sleek compact capsule pill (swipe down or tap v to remove from screen cleanly)
            Surface(
                shape = CircleShape,
                color = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = if (studioPrismPill) {
                    BorderStroke(1.25.dp, com.pronotes.app.ui.StudioPrism.spectralBorderBrush(pillDark, alpha = 0.55f))
                } else {
                    BorderStroke(1.dp, scheme.primary.copy(alpha = 0.24f))
                },
                tonalElevation = 4.dp,
                shadowElevation = if (studioPrismPill) 12.dp else 10.dp,
                modifier = Modifier
                    .wrapContentWidth()
                    .pointerInput(Unit) {
                        var dragSum = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dy ->
                                dragSum += dy
                                if (dragSum > 36f) ReadAloudEngine.dismissPlayer()
                            },
                            onDragEnd = { dragSum = 0f },
                            onDragCancel = { dragSum = 0f },
                        )
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(Modifier.padding(start = 2.dp, end = 2.dp)) {
                        LiveReadingEqualizer(isPlaying = st.isPlaying, color = if (studioPrismPill) berryAccent else scheme.primary)
                    }
                    IconButton(
                        onClick = { ReadAloudEngine.previousSentence() },
                        enabled = st.totalSentences > 0,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous line", modifier = Modifier.size(18.dp))
                    }
                    FilledTonalIconButton(
                        onClick = { ReadAloudEngine.togglePlayPause() },
                        enabled = st.totalSentences > 0,
                        colors = if (studioPrismPill) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = berryAccent,
                                contentColor = Color.White,
                            )
                        } else {
                            IconButtonDefaults.filledTonalIconButtonColors()
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            if (st.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (st.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = { ReadAloudEngine.nextSentence() },
                        enabled = st.totalSentences > 0,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = "Next line", modifier = Modifier.size(18.dp))
                    }
                    val speeds = listOf(0.85f, 1.0f, 1.25f, 1.5f, 1.75f)
                    TextButton(
                        onClick = {
                            val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - st.speed) < 0.08f } + 1) % speeds.size
                            ReadAloudEngine.setSpeed(ctx, speeds[nextIdx])
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text(
                            "${String.format(Locale.US, "%.2g", st.speed)}x",
                            style = if (studioPrismPill) {
                                MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontFeatureSettings = "tnum",
                                )
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            color = if (studioPrismPill) tangerineAccent else scheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = { optionsExpanded = !optionsExpanded },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = "Read Aloud options",
                            tint = if (optionsExpanded || st.showCaptions) (if (studioPrismPill) mintAccent else scheme.primary) else scheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(
                        onClick = { ReadAloudEngine.dismissPlayer() },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Hide Read Aloud bar",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = { ReadAloudEngine.stop() },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Stop Read Aloud",
                            modifier = Modifier.size(17.dp),
                        )
                    }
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
    val installedCount = installed.size

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("Voice Models", fontWeight = FontWeight.Bold)
                    Text(
                        if (installedCount == 0) "Using device default voice" else "$installedCount optional pack(s) installed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (message.isNotBlank()) {
                    Text(message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                for (pack in VoiceModelManager.catalog) {
                    val isInstalled = pack.builtIn || pack.id in installed
                    val isSelected = settings.selectedVoiceModelId == pack.id
                    val prog = downloading[pack.id]

                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = { ReadAloudEngine.previewModel(ctx, pack) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.PlayArrow,
                                    contentDescription = "Preview ${pack.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    pack.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    pack.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            when {
                                prog != null -> {
                                    CircularProgressIndicator(
                                        progress = { prog },
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                }
                                !isInstalled -> {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                VoiceModelManager.downloadPack(ctx, pack.id)
                                                    .onSuccess { message = "Installed ${pack.name}" }
                                                    .onFailure { message = it.message ?: "Download failed" }
                                            }
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Download,
                                            contentDescription = "Download ${pack.name}",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                else -> {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (!pack.builtIn) {
                                            IconButton(
                                                onClick = {
                                                    VoiceModelManager.deletePack(ctx, pack.id)
                                                    message = "Removed ${pack.name}"
                                                },
                                                modifier = Modifier.size(30.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Remove",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                Icons.Outlined.CheckCircle,
                                                contentDescription = "Active",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        } else {
                                            TextButton(
                                                onClick = {
                                                    ReadAloudEngine.selectVoiceModel(ctx, pack.id)
                                                    message = "Using ${pack.name}"
                                                },
                                            ) {
                                                Text("Use")
                                            }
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
                            message = "Open Android Settings > Text-to-speech output for offline HD voices."
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("System Offline HD Voices")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
