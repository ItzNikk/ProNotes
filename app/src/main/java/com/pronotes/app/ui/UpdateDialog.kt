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
    val rel = Updater.release
    if (rel == null) {
        if (Updater.phase != Updater.Phase.FAILED && Updater.phase != Updater.Phase.CHECKING) {
            Updater.showDialog = false
            return
        }
        AppDialog(
            onDismissRequest = { Updater.showDialog = false },
            title = { Text(if (Updater.phase == Updater.Phase.CHECKING) "Checking for updates…" else "Update check failed", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    Updater.error ?: "Could not reach GitHub Releases. Check your internet connection and try again.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { Updater.showDialog = false }) { Text("Close") } },
        )
        return
    }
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

                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    val notes = rel.notes.ifBlank { "Improvements, performance upgrades, and fixes." }
                    ChangelogContent(notes)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    isDownloading -> {
                        AppActionButton(onClick = { Updater.pauseDownload(context) }, outlined = true) { Text("Pause") }
                        AppActionButton(onClick = { Updater.showDialog = false }) { Text("Hide") }
                    }
                    isInstalling -> {
                        AppActionButton(onClick = { Updater.install(context) }, enabled = false) {
                            Text("Installing…")
                        }
                    }
                    isReady -> {
                        AppActionButton(onClick = { Updater.install(context) }) {
                            Text("Install")
                        }
                    }
                    else -> {
                        AppActionButton(onClick = { startOrResume() }) {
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

private fun categoryAccent(heading: String): androidx.compose.ui.graphics.Color {
    val h = heading.lowercase()
    return when {
        "editor" in h || "stylus" in h || "canvas" in h -> ProButtonPalette.ElectricBlue
        "read" in h || "audio" in h || "voice" in h -> ProButtonPalette.Emerald
        "interface" in h || "visual" in h || "design" in h || "ui" in h -> androidx.compose.ui.graphics.Color(0xFFA78BFA)
        "fix" in h || "bug" in h || "security" in h || "sync" in h -> ProButtonPalette.VibrantOrange
        else -> ProButtonPalette.ElectricBlue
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
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (!rel.date.isNullOrBlank()) {
                            Text(
                                rel.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                rel.sections.forEach { section ->
                    val accent = categoryAccent(section.heading)
                    AppCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                androidx.compose.material3.Surface(
                                    color = accent,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .padding(vertical = 0.5.dp)
                                        .height(13.dp)
                                        .let { it },
                                ) {
                                    Spacer(Modifier.padding(horizontal = 2.dp))
                                }
                                Text(
                                    section.heading.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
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
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        if (!item.title.isNullOrBlank() && item.title != item.body) {
                                            Text(
                                                item.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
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

- Handle legacy S Pen button events delivered during touch and active strokes.
- Combine offline and downloaded-model handwriting candidates for math. Keep model downloads optional and disable automatic solving by default for new installs.
- Refine the ink fade and add a position-only reset in Workbench.


## v21.4.3 - 2026-12-05

- Route held S Pen erasing ahead of selection transforms, ink links, and circle-to-lasso. Handle button presses during contact.
- Use a compatible pen render path on Lenovo tablets and remove blue guides from write boxes, whiteboard origins, and drop previews.
- Smooth the handwriting-to-text crossfade and recognize handwritten exponents and division more reliably.


## v21.4.2 - 2026-12-03

- Handwriting conversion now fades in fully shaped text as the orange ink sweep completes. Leaving the editor clears the reveal.
- Handwritten math supports quadratic equations, factorials, remainders, scientific notation, common fraction symbols, and additional functions.
- Workbench can reorder and hide Settings categories and Documents tabs, customize Settings sections and Documents controls, and pause editing to browse to another control.


## v21.4.1 - 2026-12-03

- Handwritten math recognizes more operator forms, responds sooner, and recalculates after edits to the original ink. Answers use smaller rounded type, and the lasso math action has a new square-root sparkle icon.
- Handwriting-to-text uses a faster version of the orange ink sweep.
- Enable **Workbench (Experimental)** in Appearance settings to reveal a pickaxe in supported screen top bars. Tap a control in edit mode to resize, tint, hide, or drag it, and restore hidden controls from the editing strip.


## v21.4.0 - 2026-12-03

- Handwritten math briefly lights up orange from left to right, then reveals the orange answer beside the equation. Erasing a source stroke clears its answer. The offline solver accepts square roots and postfix percentages.
- Open ProCraft at the edge of the current screen to drag controls, resize them, change their tint, hide them, or restore their defaults. Each screen saves its own layout.
- New installations now see the animated welcome before the initial setup choices. Removed the remaining handwriting practice guides and toolbar docking indicators.
- Removed Study AI, downloadable language models, cloud sync, cloud provider backups, live study rooms, and room chat.

## v21.3.0 — Open-Source On-Device LLMs, Full-Page AI Glow, Welcome Redesign & Red+Purple Dark Mode

- **Open-Source On-Device AI Models:** Download free Qwen 2.5 (0.5B / 1.5B), SmolLM2 (360M), and TinyLlama (1.1B) GGUF models directly in Settings -> AI & Smart Tools to run Study AI offline.
- **Full-Page AI Glow, Rich Context & Write-to-Math:** Study AI now reads your full notebook & handwritten ink, animates particles across the full page, and includes a dedicated Solve Math mode.
- **Redesigned Post-Update Welcome:** Full-screen blurred backdrop with large waving Welcome typography and a seamless arrow transition (changelog removed from welcome).
- **Red + Purple Dark Mode & ProCraft Builder:** Balanced Crimson Red and Soft Purple accents across Dark Mode, expanded ProCraft UI element toggles, smoother screen transitions, and temporarily removed Split Notes.

## v21.2.0 — Study AI, ProCraft Builder, PDF Pack & Auto-Straighten Fix

- **Auto-Straighten Handwriting fixed:** Now aligns the full reading line on the page (and snaps single strokes to ruled lines) so handwriting genuinely straightens as you write.
- **Study AI Assistant:** Summarize, Revise Topics, Generate Quizzes/Flashcards, and Ask Notes offline on-device or with an optional Gemini API key, complete with particle shimmer animation.
- **ProCraft UI Builder & PDF Power Pack:** Customize visible UI elements in Settings and enable modular native PDF Merge & Compress tools.

## v21.1.0 — Particle Glow, Physical Card Transitions & Math Engine

- **Upgraded Welcome Experience:** Full-screen blurred backdrop with waving welcome typography and a quick arrow button into the app.
- **Particle Mesh Glow:** Added Google Photos-inspired starlight & pastel mesh animations during AI and handwriting/math tasks.
- **Scroll-Reveal & Physical Card Transitions:** Fixed scroll-reveal animations on Documents & Settings and connected notebook cards to the editor via `SharedTransitionLayout`.
- **Balanced Dark Mode & Video Wallpapers:** Enriched Dark Mode with grey, purple, and white tones, plus support for looping video backgrounds and offline `MathSolver`.

## v21.0.0 — Physical Motion, Auto-Straighten Fix & Keyboard Power

- **Auto-Straighten Handwriting fixed:** Immediately aligns existing handwritten lines onto a clean horizontal baseline and keeps new lines level as you write.
- **Removed Triple-Tap-to-Text:** Eliminates accidental dot/punctuation loss while writing.
- **Shared-Element Physical Transitions:** Bottom dock and navigation elements now physically glide between Documents and Reading Mode, plus an optional **Animate elements on scroll** toggle in Settings.
- **Setup & Post-Update Welcome:** Interactive first-run theme & stylus setup plus a post-update Welcome summary on launch.
- **Hardware Keyboard Shortcuts & Live Activities:** Added `Ctrl+Z/Y`, `Ctrl+A`, `Delete`, `PageUp/Down`, `1–9` tool shortcuts, upgraded Live Activities for Samsung Now Bar / Live Alerts, and crisper writing haptics & audio.

## v20.2.1 — Expressive Create Menu Hotfix

- **Fixed `+` Create menu clipping:** Kept the `+` dropdown menu as a clean rounded card when Material 3 Expressive is enabled instead of clipping it into a circle.

## v20.2.0 — S Pen Fix, Cleaner Extend Mode & Dark Palette Polish

- **S Pen button before touch fixed:** Holding the S Pen side button before touching the screen now switches reliably to the eraser without needing to press mid-stroke.
- **Top-bar Extend Done tick:** Removed the bottom Extend Page panel so your canvas stays clear — drag any edge handle and tap the Done tick at the top.
- **Reader tab in the bottom bar & tool defaults:** Jump to Reading Mode straight from the bottom dock, and long-press any toolbar icon to open and save its default settings.
- **Rectangle Tape default & Highlighter tilt lock:** Tape starts in Rectangle mode by default, and Highlighter adds an "Ignore stylus tilt" toggle to keep strokes uniform.
- **Black Circle-to-Lasso & richer Dark Mode:** Replaced blue Circle-to-Lasso contours with black, fixed Expressive dropdown shapes, and tuned Dark Mode with grey, purple, and crisp white tones.

## v20.1.0 — Faster PDFs, Cleaner Dark UI & Quick Auto-Text

- **PDFs load reliably again:** Fixed an issue where PDF pages could get stuck loading by restoring `ARGB_8888` rendering for Android's PDF engine.
- **True Minimal Dark & Material 3 polish:** Updated the `+` button, search placeholder, and Documents toolbar buttons to adapt cleanly to Minimal Dark and respect your gradient text toggle.
- **Letter-by-letter Auto-Text:** Handwriting-to-text now sweeps quickly left-to-right and reveals converted letters smoothly without an outline box.
- **Tap top to scroll up & Reading Mode dock:** Tap the top header in Documents or Settings to jump back to the top, and enjoy the draggable bottom bar (with Search) inside Reading Mode too.
- **Smoother toolbar hold-to-move & redesigned tool popovers:** Upgraded the tool settings card layout and long-press drag reordering, plus added lightweight OTA micro-patching for quick fixes between updates.

## v20.0.0 — Minimal Dark, Expressive Wavy UI & Lasso Polish

### Fixes & Reliability
- **Fixed hold-to-erase not working on some devices:** Improved stylus and touch hold detection for eraser gestures across Android tablets and OEM drivers.
- **Improved Undo / Redo Logic:** Clears stale selection handles, preserves valid page states across edits, and marks restored pages dirty cleanly for instant saving.
- **Crash-Hardened Handwriting & GitHub Issue Reporting:** Serialized ML Kit Digital Ink recognition prevents crashes and uncaught crashes can be filed as pre-filled GitHub Issues in one tap.

### Appearance, Navigation & Controls
- **Minimal Dark Mode (No Gradients):** Monochrome black & charcoal chrome with crisp crimson accents around untouched document canvases — adapting every button, card, and toolbar.
- **Material 3 Expressive Wavy Sliders:** Active slider tracks now animate with an expressive zig-zag wave alongside unified spring motion and synchronized menu open/close transitions.
- **Draggable Bottom Nav Pill + Search:** Slide smoothly across the bottom dock pill to switch between Documents, Recent, Favorites, Search, and Settings without requiring Liquid Glass.
- **Custom App Icons, Wallpapers & Drag Reorder:** Switch among 5 launcher icons (with Dark Mode adaptive support), set custom screen backgrounds, customize per-tool defaults, and drag-reorder toolbar buttons.

### Ink, Lasso & Reading
- **Animated Lasso & Circle-to-Lasso Borders:** Both the Lasso tool and hold-anywhere Circle-to-Lasso now share the luminous animated gradient border (with guided blue dots removed).
- **Reworked Auto-Text Conversion:** Fast left-to-right glow sweep that fades out handwritten strokes as crisp typed text pops into place.
- **Seamless Page Extensions & Reading Mode:** Removed extension seam labels/borders, moved Extend Page to the top bar, auto-collapsed sticky notes on outside tap, and removed Reading Mode page-loading indicators.

## v18.3.0 — Minimal Dark, Circle-to-Lasso & Studio Polish

### Appearance & Customization
- **Minimal Dark Theme:** High-contrast obsidian black and cool slate chrome with deliberate crimson accents around untouched document canvases.
- **Material 3 Expressive Upgrade:** Enhanced spring physics, rounded expressive geometry, tactile press reactions, and synchronized open/close menu animations.
- **Custom App Icons & Wallpapers:** Choose among 5 switchable launcher icons (plus automatic Dark Mode icon support) and set a custom background wallpaper behind Documents, Reader Hub, and Settings.
- **Drag-to-Reorder & Per-Tool Defaults:** Reorder toolbar buttons by dragging handles directly inside Settings and configure default settings per tool.

### Ink, Lasso & Sticky Notes
- **Circle-to-Lasso & Hold-Anywhere Loop Selection:** Hold any segment along a closed raw stroke to convert it cleanly into a luminous selection — with guided blue dots removed.
- **Sticky Notes Overhaul:** Auto-collapses unpinned cards when tapping outside, preserves Pen/Text choice, and manages optimal legible sizing automatically.
- **Top-Bar Extend Page & Connected Menus:** Compact icon-only Extend control moved to the top bar, alongside wider, organized dropdowns anchored cleanly to their source button.

### Stability, Performance & Diagnostics
- **Leaner RAM & Instant Reading Mode:** `RGB_565` PDF caching cuts memory usage and Reading Mode now turns pages without a blocking loader overlay.
- **Crash-Hardened Handwriting & GitHub Issue Reporting:** Serialized ML Kit Digital Ink recognition prevents crashes and uncaught crash reports can be dispatched automatically or filed as pre-filled GitHub Issues in one tap.

## v18.2.0 — Live Activities, Page Extensions & Motion

### Pages & Canvas
- **Both-Sides Page Extension:** Extend any notebook or PDF page to the Left, Right, Both sides, or Bottom with ruled/grid writing wings while keeping existing ink and PDFs aligned.
- **Insert Pages on Both Sides:** Quickly insert new pages before, after, or on both sides of your current page from the Insert menu, Pages panel, or quick Extend capsule.
- **Adaptive Sticky Note Text:** Text inside sticky notes now auto-fits font size and smoothly reflows across pages as you type or resize the note.

### Stylus & Input
- **Universal & Legacy Stylus Support:** Added broader support for older EMR/AES/USI/MPP styluses, legacy S Pen action codes, OTG drawing tablets (Huion, XP-Pen, Wacom), and passive capacitive styluses with velocity-responsive ink dynamics.

### Live Activities & Motion
- **Live Activities (Now Bar & Live Alerts):** Optional setting that activates a quick-resume live pill in Samsung Now Bar, OnePlus Live Alerts, and Android 16 Live Updates after leaving the app.
- **Anchor-Matched Opening & Closing Motion:** Menus, tool popovers, quick insert/actions, extend controls, selection bars, and dialogs now emerge directly from their trigger and return straight back into it when closed.
- **Cleaner Tabs & Visual Fixes:** Removed accidental rename-on-tap from active notebook tabs, fixed light-mode toast text contrast, and made the page extend bar horizontally scrollable on smaller screens.

## v18.1.0 — Polish & Precision

### Editor & Stylus
- **Lasso Pen Button Transform:** Hold the stylus side button inside a lasso selection to scale and rotate freely; release to lock in place.
- **Underlined Links:** Web and page links appear as clean colored underlines with a subtle inline link marker.
- **Automatic Sticker Cutout:** Saving a lasso selection as a sticker separates clean backgrounds automatically with feathered edges.
- **Responsive Embedded Web Views:** Resizing an embedded web card updates the live WebView viewport so websites genuinely reflow.

### Reading & Interface
- **On-Screen Read Aloud Highlight:** Active lines and spoken words animate directly on the note page and book reader canvas.
- **Bottom-Stacked Menus & Ambient Glow:** Frosted blur menus with bottom-only card stacking and subtle multi-color obsidian workspace glow.
"""


