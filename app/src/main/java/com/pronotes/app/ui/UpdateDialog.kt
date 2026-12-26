package com.pronotes.app.ui

import android.Manifest
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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

private val updateAccent: Color
    @Composable get() = MaterialTheme.colorScheme.primary
private val updateLabel: Color
    @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
private val updateBorder: Color
    @Composable get() = MaterialTheme.colorScheme.primary
private val updateBadge: Color
    @Composable get() = MaterialTheme.colorScheme.primaryContainer
private val updateButton: Color
    @Composable get() = if (LocalNatural.current) NaturalPalette.sunshine else MaterialTheme.colorScheme.primaryContainer
private val updateSubtitle: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val updateBody: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface

@Composable
private fun updateBackground(): Brush {
    val scheme = MaterialTheme.colorScheme
    return Brush.linearGradient(listOf(scheme.primaryContainer, scheme.background, scheme.surfaceContainerLow))
}

/** Extracts clean, concise editorial highlight lines from GitHub Release markdown. */
internal fun extractEditorialUpdateLines(raw: String): List<String> {
    val lines = ArrayList<String>()
    raw.lines().forEach { lineRaw ->
        val t = lineRaw.trim()
        if (t.isEmpty() || t == "---" || t.startsWith("#")) return@forEach
        val cleaned = t
            .removePrefix("- ")
            .removePrefix("* ")
            .removePrefix("• ")
            .replace("**", "")
            .replace("`", "")
            .trim()
        if (cleaned.isNotEmpty()) lines += cleaned
    }
    return lines.ifEmpty {
        listOf(
            "Samsung Notes default page size and improved hold-to-shape snapping",
            "Handwriting-safe scribble-to-erase that never triggers while writing",
            "Floating quick calculator in the editor toolbar and multi-select Image as Page",
            "One-Flow blurred screen transitions, Bookshelf Library themes, and PDF-only Reading Room",
            "True-quality vector PDFs and shape editing inside Lasso selection",
        )
    }
}

/**
 * Full-screen minimalist OLED-black editorial In-App Update experience with crimson accents,
 * crisp typographic hierarchy, glowing primary pill CTA, and live download progress.
 */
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

    if (rel == null) {
        if (Updater.phase != Updater.Phase.FAILED && Updater.phase != Updater.Phase.CHECKING) {
            Updater.showDialog = false
            return
        }
        val checking = Updater.phase == Updater.Phase.CHECKING
        Dialog(
            onDismissRequest = { Updater.showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            ForceHighRefreshDialogWindow()
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(updateBackground())
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                val wide = maxWidth >= 600.dp
                val hPad = if (wide) 56.dp else 28.dp
                val vPad = if (wide) 44.dp else 28.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "PRONOTES",
                            color = updateAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp,
                        )
                        UpdateVersionBadge(Updater.currentVersion(context))
                    }

                    Column(
                        modifier = Modifier.widthIn(max = 620.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = if (checking) "Checking for updates." else "Couldn't check updates.",
                            color = updateBody,
                            fontSize = if (wide) 52.sp else 38.sp,
                            lineHeight = if (wide) 58.sp else 44.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.2).sp,
                        )
                        Text(
                            text = if (checking) {
                                "Contacting GitHub Releases for the latest signed ProNotes package."
                            } else {
                                Updater.error ?: "Could not reach GitHub Releases. Check your connection and try again."
                            },
                            color = updateSubtitle,
                            fontSize = if (wide) 18.sp else 16.sp,
                            lineHeight = 25.sp,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        UpdateActionButton(
                            text = "Close",
                            onClick = { Updater.showDialog = false },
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

    val cleanVersion = rel.tag.removePrefix("v").removePrefix("V")
    val sizeText = if (rel.size > 0L) {
        val mb = rel.size / 1_048_576.0
        if (mb >= 10.0) "${mb.toInt()} MB" else "%.1f MB".format(mb)
    } else ""
    val badgeText = if (sizeText.isNotEmpty()) "${rel.tag} • $sizeText" else rel.tag
    val highlightLines = remember(rel.notes) { extractEditorialUpdateLines(rel.notes) }

    Dialog(
        onDismissRequest = { Updater.showDialog = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ForceHighRefreshDialogWindow()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(updateBackground())
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val wide = maxWidth >= 600.dp
            val hPad = if (wide) 56.dp else 28.dp
            val vPad = if (wide) 42.dp else 24.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad, vertical = vPad),
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = when {
                            isInstalling -> "INSTALLING UPDATE"
                            isDownloading -> "DOWNLOADING ${(smoothProgress * 100).toInt().coerceIn(0, 100)}%"
                            isPaused -> "DOWNLOAD PAUSED"
                            else -> "APP UPDATE"
                        },
                        color = updateAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp,
                    )
                    UpdateVersionBadge(badgeText)
                }

                Spacer(Modifier.height(if (wide) 24.dp else 14.dp))

                // Scrollable editorial headline + What's New list
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Sprout(80.dp)
                    Text(
                        text = when {
                            isInstalling -> "Installing update."
                            isReady -> "Ready to install."
                            isDownloading -> "Downloading update."
                            isPaused -> "Download paused."
                            else -> "An update is ready."
                        },
                        color = updateBody,
                        fontSize = if (wide) 56.sp else 40.sp,
                        lineHeight = if (wide) 62.sp else 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.4).sp,
                    )

                    Spacer(Modifier.height(10.dp))

                    val subtitle = when {
                        isDownloading || isPaused -> {
                            val doneMb = "%.1f".format(Updater.downloadedBytes / 1_048_576.0)
                            val totalMb = if (Updater.totalBytes > 0L) " / %.1f MB".format(Updater.totalBytes / 1_048_576.0) else " MB"
                            val sp = formatSpeed(Updater.speedBytesPerSec)
                            val eta = formatEtaLabel(Updater.etaSeconds)
                            listOf("$doneMb$totalMb", sp, eta).filter { it.isNotEmpty() }.joinToString(" • ")
                        }
                        isInstalling -> "Applying ProNotes $cleanVersion. Keep this screen open."
                        isReady -> "Version $cleanVersion is downloaded and ready to install."
                        else -> "Version $cleanVersion is ready for download."
                    }
                    Text(
                        text = subtitle,
                        color = updateSubtitle,
                        fontSize = if (wide) 18.sp else 16.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 24.sp,
                    )

                    if (isDownloading || isPaused || isInstalling) {
                        Spacer(Modifier.height(26.dp))
                        val barFraction = if (isInstalling) 1f else smoothProgress.coerceIn(0.02f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(updateBadge),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(barFraction)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(updateBorder, MaterialTheme.colorScheme.tertiary),
                                        ),
                                    ),
                            )
                        }
                    }

                    Updater.error?.takeIf { it.isNotBlank() }?.let { errMsg ->
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = errMsg,
                            color = updateLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 22.sp,
                        )
                    }

                    Spacer(Modifier.height(if (wide) 52.dp else 36.dp))

                    Text(
                        text = "WHAT'S NEW",
                        color = updateAccent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp,
                    )

                    Spacer(Modifier.height(18.dp))

                    Column(
                        modifier = Modifier.widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(15.dp),
                    ) {
                        highlightLines.forEachIndexed { index, line ->
                            Text(
                                text = line,
                                modifier = Modifier.fillMaxWidth().background(
                                    if (LocalNatural.current) NaturalPalette.card(index, MaterialTheme.colorScheme.background.luminance() < 0.5f) else MaterialTheme.colorScheme.surface,
                                    androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                ).padding(16.dp),
                                color = updateBody,
                                fontSize = if (wide) 18.5.sp else 16.5.sp,
                                lineHeight = if (wide) 26.sp else 24.sp,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                }


                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    UpdateActionButton(
                        text = when {
                            isInstalling -> "Installing…"
                            isReady -> "Install Now"
                            isDownloading -> "Hide"
                            isPaused -> "Resume"
                            isFailed -> "Retry"
                            else -> "Update Now"
                        },
                        enabled = !isInstalling,
                        onClick = {
                            when {
                                isDownloading -> Updater.showDialog = false
                                isReady -> Updater.install(context)
                                isFailed -> Updater.startDownload(context, forceRedownload = true)
                                else -> startOrResume()
                            }
                        },
                    )

                    if (isDownloading) {
                        UpdateTextAction(
                            text = "Pause",
                            onClick = { Updater.pauseDownload(context) },
                        )
                        UpdateTextAction(
                            text = "Cancel",
                            onClick = { Updater.cancelDownload(context) },
                        )
                    } else if (isPaused) {
                        UpdateTextAction(
                            text = "Cancel",
                            onClick = { Updater.cancelDownload(context) },
                        )
                    } else if (!isInstalling) {
                        UpdateTextAction(
                            text = "Later",
                            onClick = { Updater.showDialog = false },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateVersionBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(updateBadge)
            .border(1.dp, updateAccent.copy(alpha = 0.28f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = updateLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
        )
    }
}

@Composable
private fun UpdateActionButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val glow = if (LocalReduceEffects.current) Color.Transparent else updateAccent
    Box(
        modifier = Modifier
            .drawBehind {

                val padX = 24.dp.toPx()
                val padY = 18.dp.toPx()
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = glow.alpha * .20f),
                            glow.copy(alpha = glow.alpha * .07f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.78f,
                    ),
                    topLeft = Offset(-padX, -padY),
                    size = androidx.compose.ui.geometry.Size(size.width + padX * 2f, size.height + padY * 2f),
                    cornerRadius = CornerRadius(size.height, size.height),
                )
            }
            .height(54.dp)
            .clip(CircleShape)
            .background(updateButton)
            .border(1.5.dp, updateBorder.copy(alpha = if (enabled) 1f else 0.45f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = updateLabel.copy(alpha = if (enabled) 1f else 0.55f),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.1.sp,
        )
    }
}

@Composable
private fun UpdateTextAction(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = updateBorder,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
        )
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
        else -> Color(0xFFEC4899)
    }
}

/**
 * Clean, categorized changelog presentation used by Settings -> What's New.
 */
@Composable
fun ChangelogContent(text: String) {
    val releases = remember(text) { parseChangelog(text) }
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
## v22.0.0 - 2026-12-12

### Tour and menus

- Play the four-part tour during setup or reopen it from Documents or Settings. Pause, replay, jump to a chapter or try the interactive lessons. Reduced motion uses still scenes.
- Shared dropdowns now use tinted icon tiles, larger touch targets, clearer selected rows and a shorter opening motion. Smaller screens get narrower menus.
- First-time setup now takes precedence over update notices.

### Website

- The new light design includes a three-card practice deck with answer reveals and review interval previews.

### Library

- Documents uses a pure white background with subtle, stationary corner gradients in light mode. Dark mode and custom wallpapers remain available.
- Notebook covers have a subtle binding and page counts. The greeting uses a single text layout, and the layout picker now updates when you switch to list view.
- Folders now show layered paper and a curved pocket in your chosen color. The spotlight card has a soft violet contour pattern in light and dark themes.

### Flashcards

- Review due cards first or study a search result. Filter by starred, missed, new, mastered or incomplete cards.
- See the next interval before grading. Quiz rounds show the correct answer and offer a retry for missed cards. Image answers use self-review.
- Capture a question without pasting it into the notebook. Cancelling answer capture restores the draft.
- Review images load off the main thread. Card reveals and progress respect reduced motion, and deletion asks for confirmation.

### PDF editor

- Zoomed pages now share the bitmap cache with neighboring pages to reduce flashing while scrolling. Fine detail still loads separately after a pinch.
- Fixed distorted previews on extended pages, limited memory use for tall scans, and slowed repeated attempts to open unreadable pages.

## v21.6.0 - 2026-12-11

### Studio Prism & Motion
- **Studio Prism UI On by Default:** Launches directly into Pro Notes' signature Studio Prism design with editorial typography, jewel accents, and luminous prism borders.
- **Kinetic Animated Greeting:** Per-character spring wave entrance, shimmering gradient ink, interactive spinning sun/moon orb, and rotating contextual studio prompts.
- **Swipe Navigation in Documents:** Swipe horizontally to glide between **Documents**, **PDFs**, **Favorites**, and **Trash** with rubber-band drag feedback and a live edge preview pill.
- **Faster, Smoother Notebook Opening:** Upgraded opening notebooks from Documents, Continue Writing, and recent/open note tabs to a crisp single-pass tap-anchored animation while eliminating Frame-0 main-thread stalls and spinner flashes.

### Split Notes & Editor
- **New Split Notes Studio & Thumbnail Picker:** Pick any second notebook or PDF from a visual thumbnail gallery with real covers & PDF previews, grid/list toggle, filter counts, and 1-tap blank split note creation; slide the divider (`24%–76%`) with magnetic `33% / 50% / 67%` haptic detents, swap panes, and flip orientation anytime.
- **Playful Redesigned Pen & Tool Popovers:** Color-coded tool cards with live dashed/dotted ink previews, 1-tap visual **Quick Size Bubbles**, vibrant pen type cards, and collapsible **Fine-Tune Nib & Flow** controls.
- **Revised Lift-and-Scratch Scribble-to-Erase:** Reliably erases the moment you lift and scratch back over ink while staying strictly off during continuous forward writing.

### Workbench, Haptics & Polish
- **App-Wide Tactile Haptics:** Unified Settings-aware haptic feedback across tool switches, quantized sliders, Split Notes detents, Library swipes, PDF flips, Settings toggles, and scribble-to-erase.
- **Upgraded ProCraft Workbench:** Studio Prism floating studio chrome, screen-center magnetic alignment snapping, 1-tap **Center H** alignment, tactile drag/resize haptics, and cleaner bounds tracking.

## v21.5.0 - 2026-12-11

### Fixes & Imports
- **Fixed GitHub Issue #14 (Flexcil Archive Imports):** Stops `.flx` / `.flex` / `.flxbackup` files from turning into raw binary text dumps, honors `.itemInfo` titles, and strips Flexcil backup noise folders.

### Library, Navigation & Shelves
- **GoodNotes Studio Notebook Covers:** Added 12 GoodNotes-inspired notebook covers (Composition, Classic Bound, Botanical, Modern Arch, Two-Tone, Color Block, Minimal Frame, Celestial, Soft Horizon, Foil Crest, Gingham, Seigaiha) plus 6 pastel matte tones.
- **More Library Sort Options:** Added 11 sort modes (Modified & Created Newest/Oldest, Recently opened, Natural Name A–Z / Z–A, Most/Fewest pages, PDFs first, Favorites first).
- **PDFs Navigation:** Replaced **Recents** with a dedicated **PDFs** view in the navigation sidebar and dock.
- **Clean Shelves (No Default Progress Stats):** Removed default `"Page X of Y"` captions and tracker chrome unless explicitly enabled.
- **Redesigned Bookcases & Cubbies:** Realistic plank joinery, cloth headbands, visible rear covers, horizontal embossed PDF titles, and wooden miniature category cubbies.

### Reading Mode, Editor & Settings
- **Immersive Fullscreen PDF Reader & Smooth Flips:** True edge-to-edge full-screen margin default, auto-hiding system bars, zero-allocation curl frame caching, and velocity-reactive page-turn easing.
- **Flush Toolbar-to-Page Alignment:** Removed extra top padding between docked toolbars and pages.
- **Refined 10-Category Settings:** Dedicated **Shelves & Studio**, **Speed & Refresh Rate**, and unified **Eraser & Gestures** categories plus a 1-tap category switcher bar.
- **Faster Transitions & Shelf Scrolling:** Eliminated per-frame backdrop blur shader stalls, mid-transition/startup main-thread disk checks, and redundant shelf volume shadow passes for smoother 120Hz scrolling.

## v21.4.9 - 2026-12-10

### Editor & Stylus
- **Samsung Notes Page Size & Long Preset:** Default notebook pages now match Samsung Notes proportions (`1440 × 2036`) alongside a new Samsung Long page option.
- **Improved Hold-to-Shape:** Faster snapping with natural hand-tremor tolerance, smooth circular arc recognition, and soft 45°/90° magnetic angle detents.
- **Easier, Handwriting-Safe Scribble-to-Erase:** Deliberate zig-zag, diagonal, and loop scribbles erase more easily when not writing while keeping progression and active-writing cadence protection strict.
- **Floating Quick Calculator:** Launch a draggable, collapsible calculator from the editor toolbar and insert results or equations directly onto the canvas.
- **Multi-Select Images & Image as Page:** Pick multiple photos at once to place in a tidy grid or turn each image into its own full-resolution page.
- **Edit Shapes in Lasso:** Change shape kind, stroke width, color, dashes, fill, opacity, or 1:1 proportions directly from Lasso selection.
- **Flexcil Multi-PDF & Vector PDF Repair:** Importing `.flex` archives now extracts every PDF across nested folders and automatically repairs broken/restricted PDFs.

### Library & Reading Room
- **Real Oak 3D Bookshelf & Horizontal Titles:** Standing shelf volumes show visible rear back covers and horizontal PDF titles, plus 1-tap `+ Import PDF` directly onto empty shelves.
- **Category & Shelf Manager:** Create, reorder, rename, recolor, and delete shelves in both Library and Reading Room, with Progress Tracker optional (off by default).
- **Animated Documents Hero & Uniform Folders:** Animated Documents greeting header, unified classic folder icons across themes, and hidden interactive Easter eggs.

### Interface & Visual Design
- **Curated Studio Fonts:** Bundled Fraunces, Lora, Plus Jakarta Sans, Nunito, JetBrains Mono, and Caveat typefaces across headlines, books, UI, and counters.
- **Modern Capsule Sliders & iOS Corner Resize Handle:** Replaced wavy tracks app-wide with sleek capsule sliders and added an iOS-style corner resize curve for Workbench items.
- **One-Flow Transitions & Minimal OLED Update:** Faster blurred transitions, pure black crimson-accented update dialog, and an animated welcome screen.

## v21.4.4 - 2026-12-05

- **Table Tool with Presets & Diagram/Chart Studio:** Dedicated toolbar tools for structured Tables (6 presets) and vector Diagrams & Charts.
- **PPTX, DOCX, XLSX & Document Import:** Import slides, documents, spreadsheets, and Markdown directly into annotatable notebooks.
- **Laser Dot Pointer Mode & High-Refresh-Rate Support:** Clean Laser Dot pointer alongside locked 120Hz/144Hz rendering.
"""

