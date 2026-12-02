package com.pronotes.app.support

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.BuildConfigInfo
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.SurfaceRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReport(
    val id: String,
    val timestampMs: Long,
    val title: String,
    val summary: String,
    val stackTrace: String,
    val deviceInfo: String,
    val autoSent: Boolean = false,
)

/**
 * Automatic crash capture + GitHub Issue / relay reporting for Pro Notes.
 * Captures uncaught exceptions atomically before termination, auto-delivers
 * diagnostics on next launch when enabled, and offers 1-tap GitHub Issue creation.
 */
object CrashReporter {
    private const val PREF_FILE = "crash_reports"
    private const val FREE_INBOX_TOPIC = "pronotes-dev-feedback-itznik"

    @Volatile
    private var installed = false
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    private val _pendingReport = MutableStateFlow<CrashReport?>(null)
    val pendingReport: StateFlow<CrashReport?> = _pendingReport.asStateFlow()

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appCtx = context.applicationContext
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { recordCrashSync(appCtx, thread, throwable) }
            val prev = previousHandler
            if (prev != null) {
                prev.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
            }
        }
    }

    private fun crashDir(context: Context): File = File(context.filesDir, PREF_FILE).apply { mkdirs() }
    private fun pendingFile(context: Context): File = File(crashDir(context), "pending_crash.txt")
    private fun archiveFile(context: Context): File = File(crashDir(context), "last_crash.txt")

    private fun recordCrashSync(context: Context, thread: Thread, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stack = sw.toString().take(8000)
        val ts = System.currentTimeMillis()
        val version = runCatching { BuildConfigInfo.versionName(context) }.getOrDefault("?")
        val deviceInfo = "Pro Notes $version · Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}"
        val exceptionName = throwable::class.java.simpleName.ifBlank { "Crash" }
        val msg = throwable.message?.trim()?.take(110).orEmpty()
        val title = if (msg.isNotEmpty()) "[Crash] $exceptionName: $msg" else "[Crash] $exceptionName on ${thread.name}"
        val summary = "Thread: ${thread.name}\n$exceptionName: ${throwable.message ?: "No message"}"
        val payload = buildString {
            appendLine("ID=$ts")
            appendLine("TIME=$ts")
            appendLine("SENT=0")
            appendLine("TITLE=${title.replace('\n', ' ')}")
            appendLine("DEVICE=${deviceInfo.replace('\n', ' ')}")
            appendLine("---STACK---")
            append(stack)
        }
        pendingFile(context).writeText(payload, Charsets.UTF_8)
        archiveFile(context).writeText(payload, Charsets.UTF_8)
    }

    private fun parseFile(file: File): CrashReport? {
        if (!file.exists()) return null
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        val marker = "---STACK---"
        val idx = text.indexOf(marker)
        if (idx < 0) return null
        val header = text.substring(0, idx).lines()
        val stack = text.substring(idx + marker.length).trim()
        fun prop(key: String): String = header.firstOrNull { it.startsWith("$key=") }?.substringAfter('=')?.trim().orEmpty()
        val id = prop("ID").ifBlank { System.currentTimeMillis().toString() }
        val ts = prop("TIME").toLongOrNull() ?: System.currentTimeMillis()
        val sent = prop("SENT") == "1"
        val title = prop("TITLE").ifBlank { "[Crash] Unexpected termination" }
        val device = prop("DEVICE")
        val firstLine = stack.lineSequence().firstOrNull()?.take(160).orEmpty()
        return CrashReport(
            id = id,
            timestampMs = ts,
            title = title,
            summary = firstLine,
            stackTrace = stack,
            deviceInfo = device,
            autoSent = sent,
        )
    }

    fun lastRecordedCrash(context: Context): CrashReport? = parseFile(archiveFile(context))

    suspend fun processPendingOnStartup(context: Context) {
        val appCtx = context.applicationContext
        val report = withContext(Dispatchers.IO) { parseFile(pendingFile(appCtx)) } ?: return
        val autoSend = runCatching { SettingsStore.get(appCtx).settings.value.autoSendCrashReports }.getOrDefault(true)
        var sentOk = report.autoSent
        if (autoSend && !sentOk) {
            sentOk = sendCrashRelay(report).isSuccess
        }
        val finalReport = report.copy(autoSent = sentOk)
        withContext(Dispatchers.IO) {
            runCatching { pendingFile(appCtx).delete() }
            if (sentOk) {
                runCatching {
                    val existing = archiveFile(appCtx).readText(Charsets.UTF_8)
                    archiveFile(appCtx).writeText(existing.replace("SENT=0", "SENT=1"), Charsets.UTF_8)
                }
            }
        }
        _pendingReport.value = finalReport
    }

    fun dismissPending() {
        _pendingReport.value = null
    }

    fun buildGitHubIssueIntent(report: CrashReport): Intent {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(report.timestampMs))
        val body = buildString {
            appendLine("## Crash Summary")
            appendLine("- **Device:** ${report.deviceInfo}")
            appendLine("- **Time:** $dateStr")
            appendLine()
            appendLine("## Stack Trace")
            appendLine("```text")
            appendLine(report.stackTrace.take(3600))
            appendLine("```")
        }
        val url = DeveloperFeedbackClient.GITHUB_NEW_ISSUE +
            "?labels=bug,crash" +
            "&title=" + URLEncoder.encode(report.title.take(120), "UTF-8") +
            "&body=" + URLEncoder.encode(body, "UTF-8")
        return Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    suspend fun sendCrashRelay(report: CrashReport): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val issueUrl = buildGitHubIssueIntent(report).data?.toString()
                ?: DeveloperFeedbackClient.GITHUB_NEW_ISSUE
            val conn = (URL("https://ntfy.sh/$FREE_INBOX_TOPIC").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Title", report.title.take(120))
                setRequestProperty("Tags", "rotating_light,bug")
                setRequestProperty("Priority", "4")
                setRequestProperty("Click", issueUrl.take(1800))
                setRequestProperty("Actions", "view, Create GitHub Issue, ${issueUrl.take(1800)}")
                setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            }
            val body = buildString {
                appendLine(report.deviceInfo)
                appendLine()
                appendLine(report.stackTrace.take(5000))
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            if (code !in 200..299) error("Relay HTTP $code")
        }
    }
}

@Composable
fun CrashReportDialogHost() {
    val report by CrashReporter.pendingReport.collectAsStateWithLifecycle()
    val r = report ?: return
    val context = LocalContext.current
    AppDialog(
        onDismissRequest = { CrashReporter.dismissPending() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("App recovered from a crash", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                    if (r.autoSent) {
                        "A crash diagnostic was sent automatically. You can also submit it directly as a public GitHub issue with one tap."
                    } else {
                        "Pro Notes captured the error trace. Submit it directly as a GitHub issue so it can be fixed fast."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppSurface(
                    role = SurfaceRole.Control,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp),
                ) {
                    Text(
                        text = r.stackTrace.take(1400),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.ElectricBlue, contentColor = Color.White),
                onClick = {
                    runCatching { context.startActivity(CrashReporter.buildGitHubIssueIntent(r)) }
                    CrashReporter.dismissPending()
                },
            ) {
                Icon(Icons.Outlined.OpenInNew, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open GitHub Issue")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!r.autoSent) {
                    OutlinedButton(onClick = { CrashReporter.dismissPending() }) { Text("Ignore") }
                } else {
                    TextButton(onClick = { CrashReporter.dismissPending() }) { Text("Close") }
                }
            }
        },
    )
}
