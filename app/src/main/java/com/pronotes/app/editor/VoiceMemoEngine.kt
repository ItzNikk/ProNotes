package com.pronotes.app.editor

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.pronotes.app.data.AtomicFiles
import com.pronotes.app.data.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.Locale
import java.util.UUID
import kotlin.math.sqrt

@Serializable
data class VoiceTranscriptSegment(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val pageIndex: Int = 0,
)

@Serializable
data class VoiceBookmark(
    val timeMs: Long,
    val pageIndex: Int = 0,
    val label: String = "",
)

@Serializable
data class ReplayStrokeEvent(
    val itemId: Long,
    val pageIndex: Int = 0,
    val offsetMs: Long = 0L,
)

@Serializable
data class VoiceMemoDoc(
    val id: String,
    val fileName: String,
    val title: String,
    val createdAt: Long,
    val durationMs: Long,
    val pageIndex: Int = 0,
    val transcript: String = "",
    val segments: List<VoiceTranscriptSegment> = emptyList(),
    val bookmarks: List<VoiceBookmark> = emptyList(),
    val replayEvents: List<ReplayStrokeEvent> = emptyList(),
)

/**
 * Persists encrypted voice memo indexes (`voice_memos.json`) and audio recordings inside
 * `files/notes/<noteId>/voice/`. Audio stays in app-private storage and transcripts/metadata
 * obey [AppSettings.encryptLocalData] via Android Keystore AES-256-GCM.
 */
class VoiceMemoStore(private val context: Context, private val noteId: String) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val noteDir = File(context.filesDir, "notes/$noteId")
    private val voiceDir = File(noteDir, "voice")
    private val indexFile = File(noteDir, "voice_memos.json")

    fun audioFile(fileName: String): File {
        voiceDir.mkdirs()
        return File(voiceDir, fileName)
    }

    fun newAudioFileName(ext: String = "wav"): String =
        "vm_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext"

    fun loadAll(): List<VoiceMemoDoc> = runCatching {
        if (!indexFile.exists()) return emptyList()
        val raw = AtomicFiles.readTextAutoDecrypted(context, indexFile)
        if (raw.isBlank()) emptyList() else json.decodeFromString<List<VoiceMemoDoc>>(raw)
    }.getOrDefault(emptyList())

    fun saveAll(items: List<VoiceMemoDoc>) {
        val encrypt = SettingsStore.get(context).settings.value.encryptLocalData
        AtomicFiles.writeTextAutoEncrypted(
            context = context,
            target = indexFile,
            content = json.encodeToString(items),
            encrypt = encrypt,
        )
    }

    fun addOrUpdate(memo: VoiceMemoDoc): List<VoiceMemoDoc> {
        val cur = loadAll().toMutableList()
        val idx = cur.indexOfFirst { it.id == memo.id }
        if (idx >= 0) cur[idx] = memo else cur.add(0, memo)
        saveAll(cur)
        return cur
    }

    fun delete(memoId: String): List<VoiceMemoDoc> {
        val cur = loadAll()
        val target = cur.firstOrNull { it.id == memoId }
        if (target != null) {
            runCatching { File(voiceDir, target.fileName).delete() }
        }
        val next = cur.filterNot { it.id == memoId }
        saveAll(next)
        return next
    }
}

data class RecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitude: Float = 0f,
    val livePartial: String = "",
    val segments: List<VoiceTranscriptSegment> = emptyList(),
    val bookmarks: List<VoiceBookmark> = emptyList(),
    val recordedStrokesCount: Int = 0,
    val speechStatus: String = "",
    val error: String = "",
)

@RequiresApi(31)
private object Api31SpeechHelper {
    fun isOnDeviceAvailable(context: Context): Boolean =
        runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)

    fun createOnDevice(context: Context): SpeechRecognizer =
        SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
}

@RequiresApi(33)
private object Api33PipeSpeechHelper {
    fun configureAudioSource(intent: Intent, readFd: ParcelFileDescriptor, sampleRate: Int) {
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readFd)
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, sampleRate)
    }
}

/**
 * Concurrent voice recorder + on-device speech-to-text engine designed to run smoothly while the
 * user writes or draws on the canvas.
 *
 * Uses a single 16kHz PCM [AudioRecord] stream to write a lossless `.wav` file with live RMS
 * metering AND (on Android 13+) tees the exact PCM stream via [ParcelFileDescriptor.createPipe]
 * into [SpeechRecognizer] so audio capture and on-device transcription never fight over the mic.
 * On Android 8–12, it pairs audio capture with offline [SpeechRecognizer] when supported.
 */
class VoiceNoteRecorder(private val context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state

    private var recordThread: Thread? = null
    @Volatile private var capturing = false
    @Volatile private var paused = false
    private var outputFile: File? = null
    private var startPageIndex: Int = 0
    @Volatile private var currentPageProvider: () -> Int = { startPageIndex }
    private var startedAtMs: Long = 0L
    private var accumulatedActiveMs: Long = 0L
    private var segmentStartMs: Long = 0L

    private var recognizer: SpeechRecognizer? = null
    private var pipeWriteStream: ParcelFileDescriptor.AutoCloseOutputStream? = null
    private var pipeReadFd: ParcelFileDescriptor? = null
    private val segmentsList = ArrayList<VoiceTranscriptSegment>()
    private val bookmarksList = ArrayList<VoiceBookmark>()
    private val replayEventsList = java.util.concurrent.CopyOnWriteArrayList<ReplayStrokeEvent>()
    private var speechRestartScheduled = false

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun start(
        destFile: File,
        pageIndex: Int,
        languageTag: String = Locale.getDefault().toLanguageTag(),
        activePageProvider: () -> Int = { pageIndex },
    ): Boolean {
        if (!hasMicPermission()) {
            _state.value = _state.value.copy(error = "Microphone permission is required.")
            return false
        }
        stopInternal(discard = true)

        destFile.parentFile?.mkdirs()
        outputFile = destFile
        startPageIndex = pageIndex
        currentPageProvider = activePageProvider
        startedAtMs = System.currentTimeMillis()
        accumulatedActiveMs = 0L
        segmentStartMs = 0L
        segmentsList.clear()
        bookmarksList.clear()
        replayEventsList.clear()
        paused = false
        capturing = true

        _state.value = RecordingState(
            isRecording = true,
            isPaused = false,
            elapsedMs = 0L,
            amplitude = 0f,
            livePartial = "",
            segments = emptyList(),
            bookmarks = emptyList(),
            recordedStrokesCount = 0,
            speechStatus = "Listening on-device…",
        )

        val sampleRate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val audioRecord = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        }.getOrNull()

        if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { audioRecord?.release() }
            capturing = false
            _state.value = RecordingState(error = "Could not open device microphone.")
            return false
        }

        if (Build.VERSION.SDK_INT >= 33) {
            setupApi33SpeechPipe(languageTag, sampleRate)
        } else {
            mainHandler.post { startLegacySpeechRecognizer(languageTag) }
        }

        recordThread = Thread({
            var totalAudioBytes = 0L
            val buf = ByteArray(2048)
            var lastUiTick = 0L
            try {
                FileOutputStream(destFile).use { fos ->
                    fos.write(ByteArray(44)) // Placeholder WAV header
                    audioRecord.startRecording()
                    while (capturing) {
                        val read = audioRecord.read(buf, 0, buf.size)
                        if (read > 0 && !paused) {
                            fos.write(buf, 0, read)
                            totalAudioBytes += read
                            try {
                                pipeWriteStream?.write(buf, 0, read)
                            } catch (_: Throwable) {
                                // Speech recognizer may close pipe between sessions; keep audio recording alive
                            }
                            val now = System.currentTimeMillis()
                            if (now - lastUiTick >= 65L) {
                                lastUiTick = now
                                val rms = computeNormalizedRms(buf, read)
                                val elapsed = (totalAudioBytes * 1000L) / (sampleRate * 2L)
                                _state.value = _state.value.copy(
                                    elapsedMs = elapsed,
                                    amplitude = rms,
                                )
                            }
                        } else if (paused) {
                            Thread.sleep(40)
                        }
                    }
                    fos.flush()
                }
                patchWavHeader(destFile, totalAudioBytes, sampleRate)
            } catch (t: Throwable) {
                _state.value = _state.value.copy(error = t.message ?: "Audio capture error")
            } finally {
                runCatching { audioRecord.stop() }
                runCatching { audioRecord.release() }
                closeSpeechResources()
            }
        }, "ProNotesVoiceCapture").apply { start() }

        return true
    }

    fun togglePause() {
        if (!capturing) return
        paused = !paused
        _state.value = _state.value.copy(
            isPaused = paused,
            amplitude = if (paused) 0f else _state.value.amplitude,
            speechStatus = if (paused) "Paused" else "Listening on-device…",
        )
    }

    fun recordCanvasItem(itemId: Long, pageIndex: Int) {
        if (!capturing || paused) return
        if (replayEventsList.any { it.itemId == itemId && it.pageIndex == pageIndex }) return
        replayEventsList += ReplayStrokeEvent(
            itemId = itemId,
            pageIndex = pageIndex,
            offsetMs = _state.value.elapsedMs.coerceAtLeast(0L),
        )
        _state.value = _state.value.copy(recordedStrokesCount = replayEventsList.size)
    }

    fun addBookmark(pageIndex: Int, label: String = "") {
        if (!capturing) return
        val t = _state.value.elapsedMs
        bookmarksList += VoiceBookmark(
            timeMs = t,
            pageIndex = pageIndex,
            label = label.ifBlank { "Page ${pageIndex + 1}" },
        )
        _state.value = _state.value.copy(bookmarks = bookmarksList.toList())
    }

    fun stopAndBuildMemo(title: String = ""): VoiceMemoDoc? {
        val file = outputFile ?: return null
        val partialLeft = _state.value.livePartial.trim()
        val finalDuration = _state.value.elapsedMs.coerceAtLeast(500L)
        if (partialLeft.isNotEmpty()) {
            segmentsList += VoiceTranscriptSegment(
                startMs = segmentStartMs.coerceAtMost(finalDuration),
                endMs = finalDuration,
                text = partialLeft,
                pageIndex = currentPageProvider(),
            )
        }
        val finalSegments = segmentsList.toList()
        val finalReplay = replayEventsList.sortedBy { it.offsetMs }
        val fullTranscript = finalSegments.joinToString(" ") { it.text }.trim()
        val pageIdx = startPageIndex
        val created = startedAtMs
        stopInternal(discard = false)

        if (!file.exists() || file.length() <= 44L) {
            runCatching { file.delete() }
            return null
        }
        val cleanTitle = title.trim().ifBlank {
            val firstWords = fullTranscript.split(Regex("\\s+")).take(6).joinToString(" ")
            if (firstWords.isNotBlank()) firstWords.take(40)
            else "Voice Note · Page ${pageIdx + 1}"
        }
        return VoiceMemoDoc(
            id = UUID.randomUUID().toString(),
            fileName = file.name,
            title = cleanTitle,
            createdAt = created,
            durationMs = finalDuration,
            pageIndex = pageIdx,
            transcript = fullTranscript,
            segments = finalSegments,
            bookmarks = bookmarksList.toList(),
            replayEvents = finalReplay,
        )
    }

    fun cancel() {
        stopInternal(discard = true)
    }

    private fun stopInternal(discard: Boolean) {
        capturing = false
        paused = false
        runCatching { recordThread?.join(600L) }
        recordThread = null
        closeSpeechResources()
        if (discard) {
            runCatching { outputFile?.delete() }
        }
        outputFile = null
        _state.value = RecordingState()
    }

    @RequiresApi(33)
    private fun setupApi33SpeechPipe(languageTag: String, sampleRate: Int) {
        mainHandler.post {
            if (!capturing) return@post
            runCatching {
                val pipe = ParcelFileDescriptor.createPipe()
                pipeReadFd = pipe[0]
                pipeWriteStream = ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])
                startSpeechSession(languageTag, sampleRate, pipeReadFd)
            }.onFailure {
                _state.value = _state.value.copy(speechStatus = "Recording audio (captioning unavailable)")
            }
        }
    }

    private fun startLegacySpeechRecognizer(languageTag: String) {
        if (!capturing) return
        startSpeechSession(languageTag, 16_000, null)
    }

    private fun startSpeechSession(languageTag: String, sampleRate: Int, pipeFd: ParcelFileDescriptor?) {
        if (!capturing) return
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(speechStatus = "Audio only (no system speech engine)")
            return
        }
        val rec = runCatching {
            if (Build.VERSION.SDK_INT >= 31 && Api31SpeechHelper.isOnDeviceAvailable(appContext)) {
                Api31SpeechHelper.createOnDevice(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        }.getOrNull() ?: return

        recognizer?.let { runCatching { it.destroy() } }
        recognizer = rec
        speechRestartScheduled = false

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            if (Build.VERSION.SDK_INT >= 33 && pipeFd != null) {
                Api33PipeSpeechHelper.configureAudioSource(this, pipeFd, sampleRate)
            }
        }

        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (capturing) {
                    segmentStartMs = _state.value.elapsedMs
                    _state.value = _state.value.copy(speechStatus = "On-device captions active")
                }
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty() && capturing) {
                    _state.value = _state.value.copy(livePartial = text)
                }
            }

            override fun onResults(results: Bundle?) {
                val finalText = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (finalText.isNotEmpty()) {
                    val nowMs = _state.value.elapsedMs
                    segmentsList += VoiceTranscriptSegment(
                        startMs = segmentStartMs.coerceAtMost(nowMs),
                        endMs = nowMs,
                        text = finalText,
                        pageIndex = currentPageProvider(),
                    )
                    segmentStartMs = nowMs
                    _state.value = _state.value.copy(
                        livePartial = "",
                        segments = segmentsList.toList(),
                    )
                }
                scheduleRestartIfStillRecording(languageTag, sampleRate)
            }

            override fun onError(error: Int) {
                // Keep audio capture running even if system speech recognizer hits timeout/mic busy
                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                if (recoverable) {
                    scheduleRestartIfStillRecording(languageTag, sampleRate)
                } else if (capturing) {
                    _state.value = _state.value.copy(
                        speechStatus = "Audio active (device offline speech paused)",
                    )
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        runCatching { rec.startListening(intent) }.onFailure {
            _state.value = _state.value.copy(speechStatus = "Recording audio")
        }
    }

    private fun scheduleRestartIfStillRecording(languageTag: String, sampleRate: Int) {
        if (!capturing || speechRestartScheduled) return
        speechRestartScheduled = true
        mainHandler.postDelayed({
            speechRestartScheduled = false
            if (!capturing) return@postDelayed
            if (Build.VERSION.SDK_INT >= 33) {
                // Keep existing pipe if still open; only re-start recognition session on legacy or fresh pipe
                pipeReadFd?.let { fd -> startSpeechSession(languageTag, sampleRate, fd) }
            } else {
                startSpeechSession(languageTag, sampleRate, null)
            }
        }, 220L)
    }

    private fun closeSpeechResources() {
        runCatching { pipeWriteStream?.close() }
        pipeWriteStream = null
        runCatching { pipeReadFd?.close() }
        pipeReadFd = null
        val rec = recognizer
        recognizer = null
        if (rec != null) {
            mainHandler.post {
                runCatching { rec.stopListening() }
                runCatching { rec.destroy() }
            }
        }
    }

    private fun computeNormalizedRms(pcm16: ByteArray, length: Int): Float {
        var sumSq = 0.0
        var count = 0
        var i = 0
        while (i + 1 < length) {
            val lo = pcm16[i].toInt() and 0xFF
            val hi = pcm16[i + 1].toInt()
            val sample = ((hi shl 8) or lo).toDouble()
            sumSq += sample * sample
            count++
            i += 2
        }
        if (count == 0) return 0f
        val rms = sqrt(sumSq / count) / 32768.0
        return (rms * 4.2).toFloat().coerceIn(0f, 1f)
    }

    private fun patchWavHeader(file: File, totalAudioBytes: Long, sampleRate: Int) {
        if (!file.exists()) return
        val totalDataLen = totalAudioBytes + 36L
        val byteRate = sampleRate * 2L
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        writeIntLE(header, 4, totalDataLen.toInt())
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        writeIntLE(header, 16, 16) // PCM chunk size
        writeShortLE(header, 20, 1) // PCM format
        writeShortLE(header, 22, 1) // Mono
        writeIntLE(header, 24, sampleRate)
        writeIntLE(header, 28, byteRate.toInt())
        writeShortLE(header, 32, 2) // Block align
        writeShortLE(header, 34, 16) // Bits per sample
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        writeIntLE(header, 40, totalAudioBytes.toInt())

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header)
        }
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, v: Int) {
        buf[offset] = (v and 0xFF).toByte()
        buf[offset + 1] = ((v ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((v ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, v: Int) {
        buf[offset] = (v and 0xFF).toByte()
        buf[offset + 1] = ((v ushr 8) and 0xFF).toByte()
    }
}

data class PlaybackState(
    val playingMemoId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
)

/** Simple lifecycle-safe [MediaPlayer] controller for saved voice memos with speed & scrubbing. */
class VoiceMemoPlayer {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state

    private val ticker = object : Runnable {
        override fun run() {
            val mp = player ?: return
            if (_state.value.isPlaying) {
                runCatching {
                    _state.value = _state.value.copy(
                        positionMs = mp.currentPosition.toLong().coerceAtLeast(0L),
                        durationMs = mp.duration.toLong().coerceAtLeast(1L),
                    )
                }
                mainHandler.postDelayed(this, 120L)
            }
        }
    }

    fun toggle(memoId: String, file: File) {
        if (!file.exists()) return
        val cur = _state.value
        if (cur.playingMemoId == memoId && player != null) {
            val mp = player!!
            if (mp.isPlaying) {
                mp.pause()
                _state.value = cur.copy(isPlaying = false)
            } else {
                mp.start()
                _state.value = cur.copy(isPlaying = true)
                mainHandler.post(ticker)
            }
            return
        }
        stop()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                playbackParams = playbackParams.setSpeed(_state.value.speed)
                setOnCompletionListener {
                    _state.value = _state.value.copy(isPlaying = false, positionMs = duration.toLong())
                }
                start()
            }
            player = mp
            _state.value = PlaybackState(
                playingMemoId = memoId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = mp.duration.toLong().coerceAtLeast(1L),
                speed = _state.value.speed,
            )
            mainHandler.post(ticker)
        }
    }

    fun seekTo(ms: Long) {
        val mp = player ?: return
        runCatching {
            mp.seekTo(ms.toInt().coerceAtLeast(0))
            _state.value = _state.value.copy(positionMs = ms.coerceAtLeast(0L))
        }
    }

    fun setSpeed(speed: Float) {
        val clean = speed.coerceIn(0.75f, 2.0f)
        _state.value = _state.value.copy(speed = clean)
        val mp = player ?: return
        runCatching {
            val wasPlaying = mp.isPlaying
            mp.playbackParams = mp.playbackParams.setSpeed(clean)
            if (!wasPlaying && mp.isPlaying) mp.pause()
        }
    }

    fun stop() {
        mainHandler.removeCallbacks(ticker)
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _state.value = PlaybackState(speed = _state.value.speed)
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

/**
 * Cleans and formats speech-to-text transcripts: capitalizes sentences, fixes punctuation spacing,
 * removes optional filler words ("um", "uh"), deduplicates stuttered repeats, and supports
 * timestamped note export (`[0:12] ...`).
 */
object TranscriptFormatter {
    private val fillerRegex = Regex("\\b(um+|uh+|erm+|hmm+)\\b[,\\s]*", RegexOption.IGNORE_CASE)
    private val repeatedWordRegex = Regex("\\b(\\w+)(\\s+\\1\\b)+", RegexOption.IGNORE_CASE)

    fun clean(raw: String, removeFillers: Boolean = true): String {
        if (raw.isBlank()) return ""
        var text = raw.replace("\r\n", "\n").replace(Regex("[ \\t]+"), " ").trim()
        if (removeFillers) {
            text = fillerRegex.replace(text, " ")
        }
        text = repeatedWordRegex.replace(text, "$1")
        text = text
            .replace(Regex("\\s+([,.!?;:])"), "$1")
            .replace(Regex("([,.!?;:])([^\\s\\n])"), "$1 $2")
            .replace(Regex(" {2,}"), " ")
            .trim()
        if (text.isEmpty()) return ""
        // Capitalize first letter and after sentence end punctuation
        val sb = StringBuilder(text.length)
        var capNext = true
        for (ch in text) {
            if (capNext && ch.isLetter()) {
                sb.append(ch.uppercaseChar())
                capNext = false
            } else {
                sb.append(ch)
                if (ch == '.' || ch == '!' || ch == '?' || ch == '\n') {
                    capNext = true
                } else if (!ch.isWhitespace()) {
                    capNext = false
                }
            }
        }
        val polished = sb.toString().trim()
        return if (polished.last() in charArrayOf('.', '!', '?')) polished else "$polished."
    }

    fun formatWithTimestamps(memo: VoiceMemoDoc): String {
        if (memo.segments.isEmpty()) return clean(memo.transcript)
        return memo.segments.joinToString("\n") { seg ->
            "[${formatDurationMs(seg.startMs)}] ${clean(seg.text, removeFillers = false)}"
        }
    }
}

data class TranscriptionState(
    val memoId: String? = null,
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val partialText: String = "",
    val status: String = "",
    val error: String = "",
)

/**
 * On-device transcriber for saved `.wav` voice memos.
 * Streams recorded 16kHz PCM audio into Android 13+'s [SpeechRecognizer] via
 * [ParcelFileDescriptor.createPipe] without touching the microphone, collecting timestamped
 * segments and formatting clean readable text.
 */
class VoiceMemoTranscriber(private val context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(TranscriptionState())
    val state: StateFlow<TranscriptionState> = _state

    @Volatile private var running = false
    private var feedThread: Thread? = null
    private var recognizer: SpeechRecognizer? = null
    private var pipeWrite: ParcelFileDescriptor.AutoCloseOutputStream? = null
    private var pipeRead: ParcelFileDescriptor? = null

    fun transcribe(
        memo: VoiceMemoDoc,
        audioFile: File,
        languageTag: String = Locale.getDefault().toLanguageTag(),
        onComplete: (transcript: String, segments: List<VoiceTranscriptSegment>) -> Unit,
    ) {
        cancel()
        if (!audioFile.exists() || audioFile.length() <= 44L) {
            _state.value = TranscriptionState(memoId = memo.id, error = "Audio file is missing or empty.")
            return
        }
        if (Build.VERSION.SDK_INT < 33) {
            _state.value = TranscriptionState(
                memoId = memo.id,
                error = "Re-transcribing saved audio files requires Android 13+. You can edit the transcript manually below.",
            )
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = TranscriptionState(memoId = memo.id, error = "On-device speech recognition is unavailable on this device.")
            return
        }

        running = true
        val collected = ArrayList<VoiceTranscriptSegment>()
        var latestPartial = ""
        val totalAudioBytes = (audioFile.length() - 44L).coerceAtLeast(1L)
        val totalDurationMs = memo.durationMs.coerceAtLeast((totalAudioBytes * 1000L) / 32_000L)

        _state.value = TranscriptionState(
            memoId = memo.id,
            isRunning = true,
            progress = 0.04f,
            status = "Starting on-device transcription…",
        )

        mainHandler.post {
            if (!running) return@post
            val pipe = runCatching { ParcelFileDescriptor.createPipe() }.getOrNull()
            if (pipe == null) {
                running = false
                _state.value = TranscriptionState(memoId = memo.id, error = "Could not open audio pipe.")
                return@post
            }
            pipeRead = pipe[0]
            pipeWrite = ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])

            val rec = runCatching {
                if (Api31SpeechHelper.isOnDeviceAvailable(appContext)) {
                    Api31SpeechHelper.createOnDevice(appContext)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(appContext)
                }
            }.getOrNull()
            if (rec == null) {
                cleanup()
                _state.value = TranscriptionState(memoId = memo.id, error = "Could not initialize speech recognizer.")
                return@post
            }
            recognizer = rec

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                Api33PipeSpeechHelper.configureAudioSource(this, pipe[0], 16_000)
            }

            fun finishSuccess() {
                if (!running) return
                running = false
                if (collected.isEmpty() && latestPartial.isNotBlank()) {
                    collected += VoiceTranscriptSegment(0L, totalDurationMs, latestPartial, memo.pageIndex)
                }
                val joined = TranscriptFormatter.clean(collected.joinToString(" ") { it.text })
                cleanup()
                if (joined.isBlank()) {
                    _state.value = TranscriptionState(
                        memoId = memo.id,
                        error = "No speech detected in this recording. Try editing manually.",
                    )
                } else {
                    _state.value = TranscriptionState(
                        memoId = memo.id,
                        isRunning = false,
                        progress = 1f,
                        partialText = joined,
                        status = "Transcription complete",
                    )
                    onComplete(joined, collected.toList())
                }
            }

            rec.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(status = "Transcribing audio…")
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    val t = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (t.isNotEmpty() && running) {
                        latestPartial = t
                        val preview = (collected.joinToString(" ") { it.text } + " " + t).trim()
                        _state.value = _state.value.copy(partialText = preview)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val t = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (t.isNotEmpty()) {
                        val endMs = (_state.value.progress * totalDurationMs).toLong().coerceIn(0L, totalDurationMs)
                        val startMs = collected.lastOrNull()?.endMs ?: 0L
                        collected += VoiceTranscriptSegment(startMs, endMs, t, memo.pageIndex)
                        latestPartial = ""
                    }
                    finishSuccess()
                }

                override fun onError(error: Int) {
                    if (collected.isNotEmpty() || latestPartial.isNotBlank()) {
                        finishSuccess()
                    } else {
                        running = false
                        cleanup()
                        _state.value = TranscriptionState(
                            memoId = memo.id,
                            error = "Could not recognize speech (code $error). You can type or edit the transcript directly.",
                        )
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            runCatching { rec.startListening(intent) }.onFailure {
                running = false
                cleanup()
                _state.value = TranscriptionState(memoId = memo.id, error = "Failed to start transcription: ${it.message}")
                return@post
            }

            feedThread = Thread({
                try {
                    audioFile.inputStream().use { fis ->
                        var skipLeft = 44L
                        while (skipLeft > 0L) {
                            val skipped = fis.skip(skipLeft)
                            if (skipped <= 0L) break
                            skipLeft -= skipped
                        }
                        val chunk = ByteArray(1600) // 50ms of 16kHz 16-bit mono PCM
                        var sent = 0L
                        while (running) {
                            val n = fis.read(chunk)
                            if (n <= 0) break
                            pipeWrite?.write(chunk, 0, n)
                            sent += n
                            val pct = (sent.toFloat() / totalAudioBytes.toFloat()).coerceIn(0.05f, 0.96f)
                            _state.value = _state.value.copy(progress = pct)
                            // Pace ~2x real time so the recognizer processes smoothly without buffer overrun
                            Thread.sleep(24L)
                        }
                        // Append 400ms of silence so recognizer cleanly flushes its final utterance
                        val silence = ByteArray(1600)
                        repeat(8) {
                            if (running) {
                                runCatching { pipeWrite?.write(silence) }
                                Thread.sleep(20L)
                            }
                        }
                    }
                } catch (_: Throwable) {
                    // Pipe may close early once recognizer emits final result
                } finally {
                    runCatching { pipeWrite?.flush() }
                    runCatching { pipeWrite?.close() }
                }
            }, "ProNotesVoiceTranscribe").apply { start() }
        }
    }

    fun cancel() {
        running = false
        runCatching { feedThread?.interrupt() }
        feedThread = null
        cleanup()
        _state.value = TranscriptionState()
    }

    private fun cleanup() {
        runCatching { pipeWrite?.close() }
        pipeWrite = null
        runCatching { pipeRead?.close() }
        pipeRead = null
        val rec = recognizer
        recognizer = null
        if (rec != null) {
            mainHandler.post {
                runCatching { rec.stopListening() }
                runCatching { rec.destroy() }
            }
        }
    }
}
