package com.pronotes.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.pronotes.app.data.Updater

private fun formatSpeed(bps: Long): String = when {
    bps >= 1_048_576L -> "%.1f MB/s".format(bps / 1_048_576.0)
    bps >= 1024L -> "%d KB/s".format(bps / 1024L)
    else -> ""
}

private fun formatEtaLabel(sec: Long?): String = when {
    sec == null || sec < 0L -> ""
    sec >= 60L -> "${sec / 60}m ${sec % 60}s left"
    else -> "${sec}s left"
}

/** Streamlined update dialog: version info, crisp download progress, release notes, and direct install. */
@Composable
fun UpdateDialogHost() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val pending = Updater.pendingConfirm
    androidx.compose.runtime.LaunchedEffect(pending, lifecycleOwner) {
        if (pending != null) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                Updater.pendingConfirm?.let { Updater.launchConfirm(context, it) }
            }
        }
    }
    if (!Updater.showDialog) return
    val rel = Updater.release ?: run { Updater.showDialog = false; return }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun startOrResume() {
        if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (Updater.hasReadyApk(context, rel.tag)) {
            Updater.install(context)
        } else if (Updater.phase == Updater.Phase.PAUSED) {
            Updater.resumeDownload(context)
        } else {
            Updater.startDownload(context)
        }
    }

    val isDownloading = Updater.phase == Updater.Phase.DOWNLOADING
    val isPaused = Updater.phase == Updater.Phase.PAUSED
    val isInstalling = Updater.phase == Updater.Phase.INSTALLING
    val isReady = !isDownloading && !isPaused && (Updater.phase == Updater.Phase.READY || Updater.hasReadyApk(context, rel.tag))
    val isFailed = Updater.phase == Updater.Phase.FAILED

    AppDialog(
        onDismissRequest = { Updater.showDialog = false },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Update ${rel.tag}", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                when {
                    isInstalling -> AppPill(selected = true, tint = ProButtonPalette.ElectricBlue) {
                        Text("Installing…", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                    isReady -> AppPill(selected = true, tint = ProButtonPalette.Emerald) {
                        Text("Ready", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                    isPaused -> AppPill(selected = true, tint = ProButtonPalette.VibrantOrange) {
                        Text("Paused", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                    isDownloading -> AppPill(selected = true, tint = ProButtonPalette.ElectricBlue) {
                        Text("${(Updater.progress * 100).toInt().coerceIn(0, 100)}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val mb = if (rel.size > 0) " · %.1f MB".format(rel.size / 1048576.0) else ""
                Text(
                    "Current ${Updater.currentVersion(context)} → ${rel.tag}$mb",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isDownloading || isPaused) {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val doneMb = "%.1f".format(Updater.downloadedBytes / 1048576.0)
                            val totalMb = if (Updater.totalBytes > 0L) " / %.1f MB".format(Updater.totalBytes / 1048576.0) else " MB"
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (isDownloading) "Downloading…" else "Paused",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text("$doneMb$totalMb", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            LinearProgressIndicator(
                                progress = { Updater.progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            )
                            val sp = formatSpeed(Updater.speedBytesPerSec)
                            val eta = formatEtaLabel(Updater.etaSeconds)
                            if (sp.isNotEmpty() || eta.isNotEmpty()) {
                                Text(
                                    listOf(sp, eta).filter { it.isNotEmpty() }.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Updater.error?.takeIf { it.isNotBlank() }?.let { errMsg ->
                    AppCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = (if (isReady) ProButtonPalette.VibrantOrange else ProButtonPalette.CoralRose).copy(alpha = 0.12f),
                    ) {
                        Text(
                            errMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isReady) MaterialTheme.colorScheme.onSurface else ProButtonPalette.CoralRose,
                        )
                    }
                }

                Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                    val notes = rel.notes.ifBlank { "Improvements, performance upgrades, and fixes." }
                    MiniMarkdown(notes)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    isDownloading -> {
                        OutlinedButton(onClick = { Updater.pauseDownload(context) }, shape = CircleShape) { Text("Pause") }
                        Button(onClick = { Updater.showDialog = false }, shape = CircleShape) { Text("Hide") }
                    }
                    isInstalling -> {
                        Button(onClick = { Updater.install(context) }, enabled = false, shape = CircleShape) {
                            Text("Installing…")
                        }
                    }
                    isReady -> {
                        Button(onClick = { Updater.install(context) }, shape = CircleShape) {
                            Text("Install")
                        }
                    }
                    else -> {
                        Button(onClick = { startOrResume() }, shape = CircleShape) {
                            Text(if (isPaused) "Resume" else "Download")
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isDownloading || isPaused) {
                    TextButton(onClick = { Updater.cancelDownload(context) }) { Text("Cancel") }
                } else {
                    if (isFailed && !isReady) {
                        TextButton(onClick = { Updater.startDownload(context, forceRedownload = true) }) { Text("Retry") }
                    }
                    TextButton(onClick = { Updater.showDialog = false }) { Text("Later") }
                }
            }
        },
    )
}

@Composable
private fun MiniMarkdown(text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        text.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> Spacer(Modifier.height(4.dp))
                line.startsWith("#") -> Text(
                    line.trimStart('#').trim().replace("**", ""),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") ->
                    Row(Modifier.fillMaxWidth()) {
                        Text("•  ", style = MaterialTheme.typography.bodyMedium)
                        Text(bold(line.trimStart().drop(2)), style = MaterialTheme.typography.bodyMedium)
                    }
                else -> Text(bold(line), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun bold(s: String): AnnotatedString = buildAnnotatedString {
    val parts = s.replace("`", "").split("**")
    parts.forEachIndexed { i, p ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(p) } else append(p)
    }
}
