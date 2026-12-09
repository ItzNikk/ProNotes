package com.pronotes.app.ui

import android.Manifest
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

private val UpdateGradBlue = Color(0xFF3B82F6)
private val UpdateGradPurple = Color(0xFF8B5CF6)
private val UpdateGradPink = Color(0xFFEC4899)
private val UpdateGradOrange = Color(0xFFFF7A18)
private val UpdateGradGold = Color(0xFFFACC15)
private val UpdateGradEmerald = Color(0xFF10B981)

/** Large full-screen colorful In-App Update experience with aurora backdrop, bold hero typography, and live circular download telemetry. */
@Composable
fun UpdateDialogHost() {
    val context = LocalContext.current
    val view = LocalView.current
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
    val rel = Updater.release
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    if (rel == null) {
        if (Updater.phase != Updater.Phase.FAILED && Updater.phase != Updater.Phase.CHECKING) {
            Updater.showDialog = false
            return
        }
        Dialog(
            onDismissRequest = { Updater.showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            ForceHighRefreshDialogWindow()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (darkTheme) listOf(Color(0xFF0A0D18), Color(0xFF121024), Color(0xFF0B0E17))
                            else listOf(Color(0xFFF9F7FF), Color(0xFFFFF5FA), Color(0xFFF4F9FF)),
                        ),
                    ),
            ) {
                SpectralHorizonAuroraBackdrop(Modifier.fillMaxSize(), intensity = 1.45f)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { Updater.showDialog = false }) {
                            Icon(Icons.Rounded.Close, "Close", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.widthIn(max = 440.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(Brush.linearGradient(listOf(UpdateGradOrange, UpdateGradPink, UpdateGradPurple))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (Updater.phase == Updater.Phase.CHECKING) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                        Text(
                            text = if (Updater.phase == Updater.Phase.CHECKING) "Checking for updates" else "Couldn't check updates",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (Updater.phase == Updater.Phase.CHECKING) {
                                "Contacting GitHub Releases for the latest signed ProNotes package."
                            } else {
                                Updater.error ?: "Could not reach GitHub Releases. Check your connection and try again."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (Updater.phase == Updater.Phase.CHECKING) {
                            BottomGeometricInlineStrip(label = "Checking GitHub Releases…")
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(UpdateGradOrange, UpdateGradPink, UpdateGradPurple)))
                            .clickable { Updater.showDialog = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Close",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
        return
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun startOrResume() {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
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
    val smoothProgress by animateFloatAsState(
        targetValue = Updater.progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 280f),
        label = "updateProg",
    )
    val scheme = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = { Updater.showDialog = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ForceHighRefreshDialogWindow()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (darkTheme) {
                            listOf(Color(0xFF0A0C18), Color(0xFF141126), Color(0xFF0B0E18))
                        } else {
                            listOf(Color(0xFFFFF8F2), Color(0xFFFBF4FF), Color(0xFFF3F8FF))
                        },
                    ),
                ),
        ) {
            SpectralHorizonAuroraBackdrop(Modifier.fillMaxSize(), intensity = 1.55f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            ) {
                // Top dismissal + status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(UpdateGradOrange.copy(alpha = 0.22f), UpdateGradPink.copy(alpha = 0.22f), UpdateGradPurple.copy(alpha = 0.22f))))
                            .border(1.2.dp, orangePinkGradientBrush(0.85f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(15.dp), tint = UpdateGradOrange)
                        Text(
                            text = when {
                                isInstalling -> "INSTALLING UPDATE"
                                isReady -> "READY TO INSTALL"
                                isPaused -> "DOWNLOAD PAUSED"
                                isDownloading -> "DOWNLOADING ${(smoothProgress * 100).toInt().coerceIn(0, 100)}%"
                                else -> "NEW UPDATE AVAILABLE"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = scheme.onSurface,
                        )
                    }
                    Surface(
                        onClick = { Updater.showDialog = false },
                        shape = CircleShape,
                        color = scheme.surface.copy(alpha = if (darkTheme) 0.72f else 0.90f),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, "Close update screen", tint = scheme.onSurface, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Scrollable main colorful hero + changelog area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Big expressive colorful Hero Banner
                    val heroShape = RoundedCornerShape(30.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(
                                Brush.linearGradient(
                                    colors = if (darkTheme) {
                                        listOf(Color(0xFF1C1333), Color(0xFF28132B), Color(0xFF112136))
                                    } else {
                                        listOf(Color(0xFFFFEFE6), Color(0xFFFCE8F6), Color(0xFFE8F1FF))
                                    },
                                ),
                            )
                            .border(
                                width = 1.6.dp,
                                brush = Brush.linearGradient(listOf(UpdateGradOrange, UpdateGradPink, UpdateGradPurple, UpdateGradBlue)),
                                shape = heroShape,
                            )
                            .padding(22.dp),
                    ) {
                        StudioPrismDotMatrix(
                            color = (if (darkTheme) Color.White else UpdateGradPink).copy(alpha = 0.08f),
                            modifier = Modifier.matchParentSize(),
                            spacingDp = 12f,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = UpdateGradPink, spotColor = UpdateGradOrange)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.linearGradient(listOf(UpdateGradOrange, UpdateGradPink, UpdateGradPurple, UpdateGradBlue)),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isReady) Icons.Rounded.SystemUpdate else Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "ProNotes ${rel.tag}",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.ExtraBold,
                                        brush = Brush.horizontalGradient(
                                            if (darkTheme) listOf(Color(0xFFFFC194), Color(0xFFF9A8D4), Color(0xFFC4B5FD), Color(0xFF93C5FD))
                                            else listOf(UpdateGradOrange, UpdateGradPink, UpdateGradPurple, UpdateGradBlue),
                                        ),
                                    ),
                                )
                                val mb = if (rel.size > 0) " · %.1f MB".format(rel.size / 1048576.0) else ""
                                Text(
                                    text = "${Updater.currentVersion(context)}  →  ${rel.tag}$mb",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = scheme.onSurface.copy(alpha = 0.82f),
                                )
                            }
                        }
                    }

                    // Live Circular Download Telemetry Card
                    if (isDownloading || isPaused || isInstalling) {
                        val cardShape = RoundedCornerShape(26.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(scheme.surface.copy(alpha = if (darkTheme) 0.90f else 0.96f))
                                .border(1.4.dp, StudioPrism.energyBorderBrush(darkTheme, 0.72f), cardShape)
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            CircularReadingProgressRing(
                                progress = if (isInstalling) 1f else smoothProgress,
                                color = if (isPaused) UpdateGradOrange else UpdateGradPink,
                                size = 62.dp,
                                strokeWidth = 5.5.dp,
                                labelColor = scheme.onSurface,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = when {
                                        isInstalling -> "Installing ProNotes ${rel.tag}…"
                                        isDownloading -> "Downloading update package"
                                        else -> "Download paused"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = scheme.onSurface,
                                )
                                val doneMb = "%.1f".format(Updater.downloadedBytes / 1048576.0)
                                val totalMb = if (Updater.totalBytes > 0L) " / %.1f MB".format(Updater.totalBytes / 1048576.0) else " MB"
                                val sp = formatSpeed(Updater.speedBytesPerSec)
                                val eta = formatEtaLabel(Updater.etaSeconds)
                                val meta = listOf("$doneMb$totalMb", sp, eta).filter { it.isNotEmpty() }.joinToString(" · ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = UpdateGradBlue,
                                )
                            }
                        }
                    }

                    Updater.error?.takeIf { it.isNotBlank() }?.let { errMsg ->
                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = (if (isReady) ProButtonPalette.VibrantOrange else ProButtonPalette.CoralRose).copy(alpha = 0.14f),
                        ) {
                            Text(
                                errMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isReady) scheme.onSurface else ProButtonPalette.CoralRose,
                            )
                        }
                    }

                    Text(
                        text = "What's new in this release",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = scheme.onSurface,
                    )

                    val notes = rel.notes.ifBlank { "Improvements, performance upgrades, and fixes." }
                    ChangelogContent(notes)
                    Spacer(Modifier.height(10.dp))
                }

                Spacer(Modifier.height(12.dp))

                // Bold Full-Width Bottom Action Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val primaryBrush = when {
                        isReady -> Brush.horizontalGradient(listOf(UpdateGradEmerald, Color(0xFF06B6D4), UpdateGradBlue))
                        isDownloading -> Brush.horizontalGradient(listOf(UpdateGradBlue, UpdateGradPurple))
                        else -> Brush.horizontalGradient(listOf(UpdateGradOrange, UpdateGradPink, UpdateGradPurple))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isDownloading) {
                            Surface(
                                onClick = { Updater.pauseDownload(context) },
                                shape = CircleShape,
                                color = scheme.surfaceContainerHigh,
                                border = BorderStroke(1.2.dp, UpdateGradOrange.copy(alpha = 0.55f)),
                                modifier = Modifier.height(54.dp).weight(0.42f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Rounded.Pause, null, Modifier.size(20.dp), tint = UpdateGradOrange)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pause", fontWeight = FontWeight.ExtraBold, color = scheme.onSurface)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .height(54.dp)
                                .weight(1f)
                                .shadow(12.dp, CircleShape, ambientColor = UpdateGradPink, spotColor = UpdateGradOrange)
                                .clip(CircleShape)
                                .background(primaryBrush)
                                .clickable(enabled = !isInstalling) {
                                    when {
                                        isDownloading -> Updater.showDialog = false
                                        isReady -> Updater.install(context)
                                        else -> startOrResume()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = when {
                                        isReady -> Icons.Rounded.SystemUpdate
                                        isPaused -> Icons.Rounded.PlayArrow
                                        else -> Icons.Rounded.Download
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = when {
                                        isDownloading -> "Continue in Background"
                                        isInstalling -> "Installing…"
                                        isReady -> "Install Update Now"
                                        isPaused -> "Resume Download"
                                        else -> "Download Update"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isDownloading || isPaused) {
                            TextButton(onClick = { Updater.cancelDownload(context) }) {
                                Text("Cancel download", fontWeight = FontWeight.Bold, color = ProButtonPalette.CoralRose)
                            }
                        } else {
                            if (isFailed && !isReady) {
                                TextButton(onClick = { Updater.startDownload(context, forceRedownload = true) }) {
                                    Text("Retry download", fontWeight = FontWeight.Bold, color = UpdateGradOrange)
                                }
                            }
                            TextButton(onClick = { Updater.showDialog = false }) {
                                Text("Maybe later", fontWeight = FontWeight.Bold, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ChangelogBullet(val title: String?, val body: String)
private data class ChangelogSection(val heading: String, val bullets: List<ChangelogBullet>)
private data class ChangelogRelease(val version: String, val date: String?, val sections: List<ChangelogSection>)

private fun parseChangelog(raw: String): List<ChangelogRelease> {
    val releases = ArrayList<ChangelogRelease>()
    var curVersion = ""
    var curDate: String? = null
    val curSections = ArrayList<ChangelogSection>()
    var curHeading = "Highlights"
    val curBullets = ArrayList<ChangelogBullet>()

    fun flushSection() {
        if (curBullets.isNotEmpty()) {
            curSections += ChangelogSection(curHeading, curBullets.toList())
            curBullets.clear()
        }
    }

    fun flushRelease() {
        flushSection()
        if (curSections.isNotEmpty()) {
            releases += ChangelogRelease(curVersion, curDate, curSections.toList())
            curSections.clear()
        }
    }

    raw.lines().forEach { lineRaw ->
        val line = lineRaw.trim()
        when {
            line.isEmpty() || line == "---" || line.startsWith("# ") -> Unit
            line.startsWith("## ") -> {
                flushRelease()
                val header = line.removePrefix("## ").trim().replace("**", "")
                val parts = header.split("—", " - ", "·", limit = 2)
                curVersion = parts[0].trim()
                curDate = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
                curHeading = "Highlights"
            }
            line.startsWith("### ") -> {
                flushSection()
                curHeading = line.removePrefix("### ").trim().replace("**", "")
            }
            line.startsWith("- ") || line.startsWith("* ") -> {
                val content = line.drop(2).trim().replace("`", "")
                val boldMatch = Regex("^\\*\\*([^*]+)\\*\\*[:\\s—–-]*(.*)$").find(content)
                if (boldMatch != null) {
                    val title = boldMatch.groupValues[1].trim().trimEnd(':')
                    val body = boldMatch.groupValues[2].replace("**", "").trim()
                    curBullets += ChangelogBullet(title.takeIf { it.isNotEmpty() }, body.ifEmpty { title })
                } else {
                    val colonIdx = content.indexOf(": ")
                    if (colonIdx in 2..36) {
                        curBullets += ChangelogBullet(
                            title = content.substring(0, colonIdx).replace("**", "").trim(),
                            body = content.substring(colonIdx + 2).replace("**", "").trim(),
                        )
                    } else {
                        curBullets += ChangelogBullet(null, content.replace("**", ""))
                    }
                }
            }
            else -> {
                curBullets += ChangelogBullet(null, line.replace("**", "").replace("`", ""))
            }
        }
    }
    flushRelease()
    return releases
}

private fun categoryAccent(heading: String): Color {
    val h = heading.lowercase()
    return when {
        "editor" in h || "stylus" in h || "canvas" in h -> ProButtonPalette.ElectricBlue
        "read" in h || "audio" in h || "voice" in h -> ProButtonPalette.Emerald
        "interface" in h || "visual" in h || "design" in h || "ui" in h -> Color(0xFFA78BFA)
        "fix" in h || "bug" in h || "security" in h || "sync" in h -> ProButtonPalette.VibrantOrange
        else -> UpdateGradPink
    }
}

/**
 * Clean, categorized changelog presentation used by both the update dialog and Settings -> What's New.
 */
@Composable
fun ChangelogContent(text: String) {
    val releases = androidx.compose.runtime.remember(text) { parseChangelog(text) }
    val scheme = MaterialTheme.colorScheme
    if (releases.isEmpty()) {
        Text(
            text.trim().ifEmpty { "Improvements, performance upgrades, and fixes." },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurfaceVariant,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        releases.forEach { rel ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rel.version.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppPill(selected = true, tint = ProButtonPalette.ElectricBlue) {
                            Text(
                                rel.version,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        if (!rel.date.isNullOrBlank()) {
                            Text(
                                rel.date,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                rel.sections.forEach { section ->
                    val accent = categoryAccent(section.heading)
                    AppCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Surface(
                                    color = accent,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .padding(vertical = 0.5.dp)
                                        .height(14.dp),
                                ) {
                                    Spacer(Modifier.padding(horizontal = 2.dp))
                                }
                                Text(
                                    section.heading,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                )
                            }
                            section.bullets.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        "•",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accent,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (!item.title.isNullOrBlank() && item.title != item.body) {
                                            Text(
                                                item.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onSurface,
                                            )
                                            Text(
                                                item.body,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant,
                                            )
                                        } else {
                                            Text(
                                                item.body,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = scheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Built-in summary of the latest release highlights for the Settings -> What's New dialog. */
internal const val BUILT_IN_CHANGELOG_MD: String = """
## v21.4.4 - 2026-12-05

- **Full Animated Feature Guide & Geometric Loader:** Added a modern dark Google multi-gradient animated Feature Guide (always shown for beginners, optional anytime in Settings for active users) and a cute Circle-Triangle-Square geometric bottom loading indicator.
- **Table Tool with Presets & Diagram/Chart Studio:** Added dedicated toolbar tools for structured Tables (6 ready-made presets) and vector Diagrams & Charts (Bar, Line, Pie/Donut, Flowchart, Venn, Timeline).
- **PPTX, DOCX, XLSX & Document Import:** Import PowerPoint slides, Word docs, spreadsheets, Markdown, and text files alongside PDFs directly into annotatable notebooks.
- **Laser Dot Pointer Mode:** Switch the Laser tool between glowing Trail mode and a clean Laser Dot pointer with no ink trail.
- **Full Page Mode & Classic Sticky Notes:** Restored classic sticky notes and added edge-to-edge stretched Full Page notebook mode for portrait & landscape.
- **ProCraft Workbench & Overlays:** Long-press Workbench icon to activate, docked at top by default with Undo/Redo, nudge, rotation, corner radius, and snap grid; upgraded Quick Actions, Lasso bar, Reading Mode, opaque live-blur menus, and Material 3 Expressive touch feedback.
- **Streamlined Settings & Update UI:** Polished dark-mode Settings with black borders and minimal icons, removed redundant clutter, added confirmations for destructive actions, removed bottom nav titles, and redesigned the Update screen.
"""
