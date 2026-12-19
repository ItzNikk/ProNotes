package com.pronotes.app.editor

import com.pronotes.app.ui.craftElement
import com.pronotes.app.ui.craftTouchWave

import android.graphics.Bitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.PdfDisplayMode
import com.pronotes.app.data.ScrollDirection
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.data.UiColorScheme
import com.pronotes.app.library.PdfSkeletonPreviewBox
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppContextMenu
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppMenuButton
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.LocalStudioPrismUi
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.ProIconView
import com.pronotes.app.ui.ScaleInAnimatedText
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.appCardShape
import com.pronotes.app.ui.tactilePressScale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
internal fun TabStrip(
    tabs: List<Pair<String, String>>,
    current: String,
    darkUi: Boolean,
    tabStripBg: Color,
    activeTabBg: Color,
    fgColor: Color,
    onHome: () -> Unit,
    onRenameCurrent: () -> Unit,
    onNewPageTab: () -> Unit,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
) {
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val mutedFg = if (darkUi) Color(0xFFB4BCD0) else Color(0xFF475569)
    val closeFg = if (darkUi) Color(0xFF94A3B8) else Color(0xFF64748B)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (studioPrism) 46.dp else 44.dp)
            .background(if (studioPrism) Color.Transparent else tabStripBg)
            .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = if (studioPrism) 2.dp else 0.dp),
        verticalAlignment = if (studioPrism) Alignment.CenterVertically else Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val homeInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .craftTouchWave("tab_strip_home")
                .defaultMinSize(minWidth = 42.dp, minHeight = 42.dp)
                .tactilePressScale(homeInteraction, pressedScale = 0.90f)
                .clip(CircleShape)
                .background(if (studioPrism) com.pronotes.app.ui.StudioPrism.berry(darkUi).copy(alpha = if (darkUi) 0.20f else 0.12f) else Color.Transparent)
                .focusable()
                .semantics { contentDescription = "Library" }
                .clickable(
                    interactionSource = homeInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = "Library",
                    onClick = onHome,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (studioPrism) {
                com.pronotes.app.ui.WorkspaceIcon(ProIcon.HOME, com.pronotes.app.ui.StudioPrism.berry(darkUi), Modifier.size(18.dp))
            } else {
                ProIconView(ProIcon.HOME, mutedFg, Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = if (studioPrism) Alignment.CenterVertically else Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEachIndexed { idx, (id, tabTitle) ->
                val sel = id == current
                val prismAccent = com.pronotes.app.ui.StudioPrism.accentAt(idx, darkUi)
                val shape = when {
                    studioPrism -> CircleShape
                    sel -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                    else -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                }
                val bg = when {
                    studioPrism && sel -> prismAccent.copy(alpha = if (darkUi) 0.26f else 0.16f)
                    studioPrism -> if (darkUi) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
                    sel -> activeTabBg
                    darkUi -> Color.White.copy(alpha = 0.08f)
                    else -> Color.Black.copy(alpha = 0.06f)
                }
                val labelColor = if (sel) (if (studioPrism && !darkUi) prismAccent else fgColor) else mutedFg
                Row(
                    modifier = Modifier
                        .craftTouchWave("tab_$id")
                        .height(if (sel) 36.dp else 33.dp)
                        .widthIn(min = 126.dp, max = 240.dp)
                        .clip(shape)
                        .background(bg)
                        .then(
                            if (studioPrism && sel) Modifier.border(1.dp, prismAccent.copy(alpha = 0.45f), shape)
                            else Modifier,
                        )
                        .focusable()
                        .then(
                            if (!sel) Modifier.clickable { onSelect(id) } else Modifier,
                        )
                        .padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tabTitle,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = if (studioPrism && sel) androidx.compose.ui.text.font.FontFamily.Serif else androidx.compose.ui.text.font.FontFamily.Default,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = labelColor,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Close tab $tabTitle" }
                            .clickable(role = Role.Button, onClickLabel = "Close tab") { onClose(id) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (studioPrism) {
                            com.pronotes.app.ui.WorkspaceIcon(ProIcon.CLOSE, if (sel) labelColor else mutedFg, Modifier.size(11.dp))
                        } else {
                            ProIconView(ProIcon.CLOSE, if (sel) closeFg else mutedFg, Modifier.size(10.dp))
                        }
                    }
                }
            }
        }

        val addInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .craftTouchWave("tab_strip_add")
                .defaultMinSize(minWidth = 42.dp, minHeight = 42.dp)
                .tactilePressScale(addInteraction, pressedScale = 0.90f)
                .clip(CircleShape)
                .background(Color(0xFF2755CC))
                .focusable()
                .semantics { contentDescription = "Add page" }
                .clickable(
                    interactionSource = addInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = "Add page",
                    onClick = onNewPageTab,
                ),
            contentAlignment = Alignment.Center,
        ) {
            ProIconView(ProIcon.ADD, Color.White, Modifier.size(23.dp))
        }
    }
}

@Composable
internal fun BarIcon(
    icon: ProIcon,
    label: String,
    enabled: Boolean = true,
    active: Boolean = false,
    fgColor: Color = LocalContentColor.current,
    activeBg: Color = ProButtonPalette.ElectricBlue,
    activeFg: Color = Color.White,
    onClick: () -> Unit,
) {
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val prismActiveBg = if (studioPrism && activeBg == ProButtonPalette.ElectricBlue) {
        when (icon) {
            ProIcon.SIDEBAR, ProIcon.PAGES -> com.pronotes.app.ui.StudioPrism.tangerine(dark)
            ProIcon.SEARCH -> com.pronotes.app.ui.StudioPrism.sky(dark)
            ProIcon.BOOKMARK -> com.pronotes.app.ui.StudioPrism.coral(dark)
            ProIcon.FOCUS -> com.pronotes.app.ui.StudioPrism.mint(dark)
            else -> com.pronotes.app.ui.StudioPrism.berry(dark)
        }
    } else {
        activeBg
    }
    val tint = when {
        !enabled -> fgColor.copy(alpha = 0.32f)
        active -> activeFg
        else -> fgColor
    }
    val interaction = remember { MutableInteractionSource() }
    val shape = if (studioPrism) CircleShape else RoundedCornerShape(11.dp)
    val reduceMotion = LocalReduceMotion.current
    val activeLiftDp by animateDpAsState(
        targetValue = if (active) (-6).dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "barIconLift",
    )
    val activeScale by animateFloatAsState(
        targetValue = if (active) 1.09f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "barIconScale",
    )
    Box(
        modifier = Modifier.craftElement(label)
            .defaultMinSize(minWidth = if (studioPrism) 42.dp else 48.dp, minHeight = if (studioPrism) 42.dp else 48.dp)
            .graphicsLayer {
                translationY = activeLiftDp.toPx()
                scaleX = activeScale
                scaleY = activeScale
            }
            .tactilePressScale(interaction, enabled = enabled, pressedScale = 0.90f)
            .clip(shape)
            .background(if (active) prismActiveBg else Color.Transparent)
            .focusable()
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (studioPrism && com.pronotes.app.ui.supportsStudioPrismDuotone(icon)) {
            com.pronotes.app.ui.WorkspaceIcon(icon, tint, Modifier.size(20.dp))
        } else {
            ProIconView(icon, tint, Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun TopBar(
    vm: EditorViewModel,
    settings: AppSettings,
    showTabs: Boolean,
    showSearch: Boolean,
    showPages: Boolean,
    darkUi: Boolean,
    onHome: () -> Unit,
    onPages: () -> Unit,
    onSearch: () -> Unit,
    onRename: () -> Unit,
    onFocus: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onSharePage: () -> Unit,
    onAskAssistant: () -> Unit,
    onAskAssistantDocument: () -> Unit,
    onSettings: () -> Unit,
    onGoTo: () -> Unit,
    onScrollToggle: () -> Unit,
    onPaste: () -> Unit,
    onPageColor: () -> Unit,
    onPageImage: () -> Unit,
    onStudyTools: () -> Unit,
    onCards: () -> Unit,
    onStickyBoard: () -> Unit,
    onReviewHandwriting: () -> Unit,
    onVideo: () -> Unit,
    onAddWebLink: () -> Unit,
    onTemplates: () -> Unit,
    onImportFiles: () -> Unit,
    onVoiceRecord: () -> Unit,
    onVoiceMemos: () -> Unit,
    onReadAloud: () -> Unit,
    splitActive: Boolean = false,
    onSplitNotes: () -> Unit = {},
) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore.get(context) }
    var pendingPageDelete by remember(vm) { mutableStateOf<String?>(null) }
    pendingPageDelete?.let { pageId ->
        ConfirmEditorDeletion(
            title = "Delete this page?",
            message = "The page and its contents will be removed. This action cannot be undone.",
            onDismiss = { pendingPageDelete = null },
            onDelete = { vm.deletePage(pageId) },
        )
    }
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val fgColor = LocalContentColor.current
    val dividerColor = fgColor.copy(alpha = 0.20f)
    val pillShape = if (studioPrism) CircleShape else RoundedCornerShape(10.dp)
    val pillIdleBg = if (studioPrism) {
        if (darkUi) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f)
    } else {
        Color.White.copy(alpha = 0.08f)
    }
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 540
    val automaticHandwriting = vm.settingsFlow.collectAsStateWithLifecycle().value.toolDefaults.autoHandwriting
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (!showTabs) {
            BarIcon(ProIcon.HOME, "Library", fgColor = fgColor, onClick = onHome)
        }
        com.pronotes.app.ui.WorkbenchButton()
        BarIcon(ProIcon.SIDEBAR, "Pages", active = showPages, fgColor = fgColor, onClick = onPages)
        if (!compact) BarIcon(ProIcon.SEARCH, "Search", active = showSearch, fgColor = fgColor, onClick = onSearch)
        if (!compact) BarIcon(ProIcon.PAGES, "Jump to page", fgColor = fgColor, onClick = onGoTo)
        BarIcon(ProIcon.KEYBOARD, "Keyboard Mode", active = vm.keyboardMode, fgColor = fgColor, onClick = { vm.toggleKeyboardMode() })
        run {
            val splitHaptics = com.pronotes.app.ui.rememberProHaptics()
            val splitInteraction = remember { MutableInteractionSource() }
            val splitAccent = com.pronotes.app.ui.StudioPrism.periwinkle(darkUi)
            Box(
                modifier = Modifier
                    .craftElement("Split notes")
                    .size(34.dp)
                    .tactilePressScale(splitInteraction, pressedScale = 0.88f)
                    .clip(pillShape)
                    .background(
                        if (splitActive) splitAccent.copy(alpha = 0.26f)
                        else if (studioPrism) splitAccent.copy(alpha = if (darkUi) 0.14f else 0.10f)
                        else pillIdleBg,
                    )
                    .then(
                        if (splitActive) Modifier.border(1.1.dp, splitAccent.copy(alpha = 0.65f), pillShape)
                        else Modifier,
                    )
                    .clickable(
                        interactionSource = splitInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        role = Role.Button,
                        onClickLabel = if (splitActive) "Manage Split Notes" else "Open Split Notes",
                    ) {
                        splitHaptics.tap()
                        onSplitNotes()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.ViewWeek,
                    contentDescription = if (splitActive) "Split Notes active" else "Split Notes",
                    tint = if (splitActive || studioPrism) splitAccent else fgColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Text(
            vm.title,
            style = if (studioPrism) {
                MaterialTheme.typography.titleMedium.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                MaterialTheme.typography.titleMedium
            },
            fontWeight = if (studioPrism) FontWeight.Bold else FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .craftElement("Notebook title")
                .defaultMinSize(minHeight = 48.dp)
                .clip(pillShape)
                .focusable()
                .clickable(role = Role.Button, onClickLabel = "Rename notebook", onClick = onRename)
                .padding(horizontal = 10.dp, vertical = 12.dp),
        )

        val recState by vm.voiceRecorder.state.collectAsStateWithLifecycle()
        val readAloudState by com.pronotes.app.audio.ReadAloudEngine.state.collectAsStateWithLifecycle()
        val voiceInteraction = remember { MutableInteractionSource() }
        val micRed = Color(0xFFEF4444)
        Box(
            modifier = Modifier
                .craftElement("Voice record")
                .size(34.dp)
                .tactilePressScale(voiceInteraction, pressedScale = 0.88f)
                .clip(pillShape)
                .background(if (recState.isRecording) micRed.copy(alpha = 0.28f) else micRed.copy(alpha = 0.12f))
                .clickable(
                    interactionSource = voiceInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = "Voice note recording",
                ) {
                    if (recState.isRecording) vm.stopVoiceRecordingAndSave() else onVoiceRecord()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Mic,
                contentDescription = if (recState.isRecording) "Stop voice recording" else "Record voice note while writing",
                tint = micRed,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(3.dp))
        if (!compact) {
            val readInteraction = remember { MutableInteractionSource() }
            val readBlue = Color(0xFF2563EB)
            val readBlueIcon = if (darkUi) Color(0xFF60A5FA) else readBlue
            Box(
                modifier = Modifier
                    .craftElement("Read aloud")
                    .size(34.dp)
                    .tactilePressScale(readInteraction, pressedScale = 0.88f)
                    .clip(pillShape)
                    .background(if (readAloudState.isActive) readBlue.copy(alpha = 0.28f) else readBlue.copy(alpha = 0.12f))
                    .clickable(
                        interactionSource = readInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        role = Role.Button,
                        onClickLabel = "Read page aloud",
                    ) { onReadAloud() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.RecordVoiceOver,
                    contentDescription = "Read page aloud",
                    tint = readBlueIcon,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(3.dp))
        }

        val isPdfDoc = vm.isPdf || (vm.currentPage?.pdfPage ?: -1) >= 0
        if (isPdfDoc) {
            val pdfMode = settings.pdfDisplayMode
            val pdfModeHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current
            val pdfModeInteraction = remember { MutableInteractionSource() }
            var pdfModeMenuOpen by remember { mutableStateOf(false) }
            val pdfModeIcon = when (pdfMode) {
                PdfDisplayMode.LIGHT -> Icons.Outlined.LightMode
                PdfDisplayMode.WARM -> Icons.Outlined.WbTwilight
                PdfDisplayMode.DARK -> Icons.Outlined.DarkMode
            }
            val pdfModeBg = when (pdfMode) {
                PdfDisplayMode.LIGHT -> if (studioPrism) com.pronotes.app.ui.StudioPrism.mint(darkUi).copy(alpha = if (darkUi) 0.20f else 0.14f) else pillIdleBg
                PdfDisplayMode.WARM -> com.pronotes.app.ui.StudioPrism.tangerine(darkUi).copy(alpha = 0.24f)
                PdfDisplayMode.DARK -> com.pronotes.app.ui.StudioPrism.periwinkle(darkUi).copy(alpha = 0.26f)
            }
            val pdfModeTint = when (pdfMode) {
                PdfDisplayMode.LIGHT -> if (studioPrism) com.pronotes.app.ui.StudioPrism.mint(darkUi) else fgColor
                PdfDisplayMode.WARM -> if (darkUi) Color(0xFFFCD34D) else Color(0xFFB45309)
                PdfDisplayMode.DARK -> if (darkUi) Color(0xFFA5B4FC) else Color(0xFF3730A3)
            }
            fun applyPdfMode(next: PdfDisplayMode) {
                store.update { it.copy(pdfDisplayMode = next, darkPdf = next == PdfDisplayMode.DARK) }
                vm.say(
                    when (next) {
                        PdfDisplayMode.LIGHT -> "PDF: Light mode"
                        PdfDisplayMode.WARM -> "PDF: Warm eye comfort"
                        PdfDisplayMode.DARK -> "PDF: Dark mode"
                    },
                )
            }
            Box {
                Row(
                    modifier = Modifier
                        .craftElement("PDF view mode")
                        .height(34.dp)
                        .then(if (compact) Modifier.width(34.dp) else Modifier)
                        .tactilePressScale(pdfModeInteraction, pressedScale = 0.90f)
                        .clip(pillShape)
                        .background(pdfModeBg)
                        .combinedClickable(
                            interactionSource = pdfModeInteraction,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            role = Role.Button,
                            onClickLabel = "Switch PDF reading mode (currently ${pdfMode.label})",
                            onClick = {
                                pdfModeHaptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                applyPdfMode(pdfMode.next())
                            },
                            onLongClick = {
                                pdfModeHaptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                pdfModeMenuOpen = true
                            },
                        )
                        .padding(horizontal = if (compact) 0.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        pdfModeIcon,
                        contentDescription = "PDF mode: ${pdfMode.label}",
                        tint = pdfModeTint,
                        modifier = Modifier.size(18.dp),
                    )
                    if (!compact) {
                        Text(
                            if (studioPrism) pdfMode.label.uppercase() else pdfMode.label,
                            style = if (studioPrism) {
                                MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    letterSpacing = 0.6.sp,
                                )
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            fontWeight = FontWeight.Bold,
                            color = pdfModeTint,
                            maxLines = 1,
                        )
                    }
                }
                AppContextMenu(
                    expanded = pdfModeMenuOpen,
                    onDismissRequest = { pdfModeMenuOpen = false },
                    items = listOf(
                        AppMenuItem(
                            label = "Light · Crisp white",
                            selected = pdfMode == PdfDisplayMode.LIGHT,
                            iconVector = Icons.Outlined.LightMode,
                            sectionLabel = "PDF Reading Mode",
                        ) { applyPdfMode(PdfDisplayMode.LIGHT) },
                        AppMenuItem(
                            label = "Warm · Easy on eyes",
                            selected = pdfMode == PdfDisplayMode.WARM,
                            iconVector = Icons.Outlined.WbTwilight,
                        ) { applyPdfMode(PdfDisplayMode.WARM) },
                        AppMenuItem(
                            label = "Dark · Night reading",
                            selected = pdfMode == PdfDisplayMode.DARK,
                            iconVector = Icons.Outlined.DarkMode,
                        ) { applyPdfMode(PdfDisplayMode.DARK) },
                        AppMenuItem(
                            label = if (settings.pdfAccurateColors) "Accurate image colors · On" else "Fix inverted image colors",
                            selected = settings.pdfAccurateColors,
                            iconVector = Icons.Outlined.Palette,
                            sectionLabel = "Color Accuracy",
                        ) {
                            val next = !settings.pdfAccurateColors
                            store.update { it.copy(pdfAccurateColors = next) }
                            vm.refreshPdfPages()
                            vm.say(if (next) "PDF accurate color renderer enabled" else "PDF fast native renderer enabled")
                        },
                    ),
                )
            }
            Spacer(Modifier.width(3.dp))
        }

            if (!vm.readOnly && vm.currentPage?.isWhiteboard != true) {
                val extendInteraction = remember { MutableInteractionSource() }
                val extendAccent = if (studioPrism) com.pronotes.app.ui.StudioPrism.mint(darkUi) else MaterialTheme.colorScheme.primary
                Box(
                    modifier = Modifier
                        .craftElement("Extend page")
                        .size(34.dp)
                        .tactilePressScale(extendInteraction, pressedScale = 0.88f)
                        .clip(pillShape)
                        .background(
                            if (vm.manualExtendMode) extendAccent.copy(alpha = 0.26f)
                            else pillIdleBg,
                        )
                        .clickable(
                            interactionSource = extendInteraction,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            role = Role.Button,
                            onClickLabel = "Extend page",
                        ) { if (vm.manualExtendMode) vm.commitExtensions() else vm.manualExtendMode = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (vm.manualExtendMode) Icons.Filled.Check else Icons.Outlined.AspectRatio,
                        contentDescription = if (vm.manualExtendMode) "Done extending page" else "Extend page",
                        tint = if (vm.manualExtendMode) extendAccent else fgColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(3.dp))
            }

        Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(22.dp).background(dividerColor))

        val isBookmarked = vm.currentPage?.bookmarked == true
        val bmHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current
        val bmInteraction = remember { MutableInteractionSource() }
        val bmReduceMotion = LocalReduceMotion.current
        val bmScale by animateFloatAsState(
            targetValue = if (isBookmarked) 1.08f else 1f,
            animationSpec = if (bmReduceMotion) snap() else spring(dampingRatio = 0.65f, stiffness = 520f),
            label = "bookmarkBounce",
        )
        var renameCurrentBookmarkOpen by remember { mutableStateOf(false) }
        var renameCurrentBookmarkText by remember { mutableStateOf("") }
        val bmGreen = Color(0xFF10B981)
        val bmGreenIcon = if (darkUi) Color(0xFF34D399) else Color(0xFF059669)
        Box(
            modifier = Modifier
                .craftElement("Bookmark")
                .size(34.dp)
                .tactilePressScale(bmInteraction, pressedScale = 0.88f)
                .graphicsLayer { scaleX = bmScale; scaleY = bmScale }
                .clip(pillShape)
                .background(if (isBookmarked) bmGreen.copy(alpha = 0.26f) else bmGreen.copy(alpha = 0.10f))
                .combinedClickable(
                    interactionSource = bmInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = if (isBookmarked) "Remove page bookmark" else "Bookmark this page",
                    onClick = {
                        bmHaptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        vm.toggleBookmark()
                    },
                    onLongClick = {
                        if (!vm.readOnly) {
                            bmHaptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            renameCurrentBookmarkText = vm.currentPage?.bookmarkTitle.orEmpty()
                            renameCurrentBookmarkOpen = true
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            ProIconView(
                ProIcon.BOOKMARK,
                bmGreenIcon,
                Modifier.size(19.dp),
                ink = if (isBookmarked) bmGreen else null,
            )
        }
        if (renameCurrentBookmarkOpen) {
            AppDialog(
                onDismissRequest = { renameCurrentBookmarkOpen = false },
                title = { Text("Rename bookmark") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Page ${vm.pageIndex + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = renameCurrentBookmarkText,
                            onValueChange = { if (it.length <= 80) renameCurrentBookmarkText = it },
                            singleLine = true,
                            placeholder = { Text("Page ${vm.pageIndex + 1}") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.renameBookmark(vm.pageIndex, renameCurrentBookmarkText)
                        renameCurrentBookmarkOpen = false
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { renameCurrentBookmarkOpen = false }) { Text("Cancel") }
                },
            )
        }
        Spacer(Modifier.width(3.dp))

        val strings = com.pronotes.app.data.LocalAppStrings.current
        val hasPageExtension = vm.currentPage?.hasExtension == true
        val insertItems = remember(vm, onImportFiles, onAddWebLink, onVideo, onTemplates, hasPageExtension, strings) {
            buildList {
                add(AppMenuItem(strings.addPageAfter, sectionLabel = "Insert Page") { vm.addPage() })
                add(AppMenuItem(strings.addPageBefore) { vm.addPage(before = true) })
                add(AppMenuItem(strings.addPagesBothSides) { vm.addPagesBothSides() })
                add(AppMenuItem(strings.addPageAtEnd) { vm.addPage(atEnd = true) })
                if (vm.currentPage?.isWhiteboard != true) {
                    add(AppMenuItem(strings.manualPageExtend, iconVector = Icons.Outlined.AspectRatio) { vm.manualExtendMode = true })
                }
                if (hasPageExtension) {
                    add(AppMenuItem(strings.resetExtensions) { vm.resetPageExtensions() })
                }
                add(AppMenuItem(strings.addTable, dividerBefore = true, sectionLabel = "Objects & Templates") { vm.openAddTable() })
                add(AppMenuItem("Insert diagram & chart") { vm.openAddDiagram() })
                add(AppMenuItem(strings.addWebPage) { onAddWebLink() })
                add(AppMenuItem(strings.addWriteBox) { vm.addWriteBox() })
                add(AppMenuItem(strings.importFile) { onImportFiles() })
                add(AppMenuItem(strings.floatingVideo) { onVideo() })
                add(AppMenuItem(strings.infiniteWhiteboard) { vm.addPage(paper = PaperStyle.DOTTED, isWhiteboard = true) })
                add(AppMenuItem(strings.chooseTemplate) { onTemplates() })
            }
        }
        Box(Modifier.craftElement("Insert menu")) {
            AppMenuButton(
                contentDescription = strings.insertMenu,
                containerColor = Color(0xFF2755CC),
                contentPadding = PaddingValues(8.dp),
                buttonContent = {
                    ProIconView(ProIcon.ADD, Color.White, Modifier.size(23.dp))
                },
                items = insertItems,
            )
        }
        Spacer(Modifier.width(3.dp))
        val shareItems = remember(onExport, onShare, onSharePage, onAskAssistant, onAskAssistantDocument, strings) {
            listOf(
                AppMenuItem(strings.exportPdf, iconVector = Icons.Outlined.PictureAsPdf) { onExport() },
                AppMenuItem("${strings.share} PDF", iconVector = Icons.Outlined.IosShare) { onShare() },
                AppMenuItem("${strings.share} ${strings.toolImage}", iconVector = Icons.Outlined.Image) { onSharePage() },
                AppMenuItem("Ask Gemini / assistant about page", iconVector = Icons.Outlined.Image) { onAskAssistant() },
                AppMenuItem("Send document to assistant", iconVector = Icons.Outlined.PictureAsPdf) { onAskAssistantDocument() },
            )
        }
        if (!compact) Box(Modifier.craftElement("Share menu")) {
            AppMenuButton(
                contentDescription = strings.share,
                containerColor = if (darkUi) Color(0xFF263D56) else Color(0xFFDCEEFF),
                contentPadding = PaddingValues(7.dp),
                buttonContent = {
                    ProIconView(ProIcon.SHARE, if (darkUi) Color(0xFFB5E3FF) else Color(0xFF234F7C), Modifier.size(20.dp))
                },
                items = shareItems,
            )
        }
        Spacer(Modifier.width(3.dp))
        val moreEntries = buildList {
            add(AppMenuItem(
                label = "Study tools",
                iconVector = Icons.Outlined.PushPin,
            ) { onStudyTools() })
            if (!vm.readOnly) {
                add(
                    AppMenuItem(
                        label = strings.stylusOnly,
                        selected = vm.settingsFlow.value.stylusOnly,
                        iconVector = Icons.Outlined.Edit,
                        sectionLabel = "Canvas & Stylus",
                    ) {
                        store.update { it.copy(stylusOnly = !it.stylusOnly) }
                    },
                )
                if (vm.handwritingReview != null) {
                    add(AppMenuItem("Review last conversion", iconVector = Icons.Outlined.Subtitles) { onReviewHandwriting() })
                }
            }

            if (compact) {
                add(AppMenuItem(strings.searchInNote, selected = showSearch, dividerBefore = true, sectionLabel = "Navigation") { onSearch() })
                add(AppMenuItem(strings.goToPage) { onGoTo() })
                add(AppMenuItem(strings.exportPdf, iconVector = Icons.Outlined.PictureAsPdf) { onExport() })
                add(AppMenuItem("${strings.share} PDF", iconVector = Icons.Outlined.IosShare) { onShare() })
                add(AppMenuItem("${strings.share} ${strings.toolImage}", iconVector = Icons.Outlined.Image) { onSharePage() })
                add(AppMenuItem("Ask Gemini / assistant about page") { onAskAssistant() })
                add(AppMenuItem("Send document to assistant") { onAskAssistantDocument() })
            }

            add(
                AppMenuItem(
                    label = if (splitActive) "Split Notes · Manage" else "Split Notes",
                    selected = splitActive,
                    dividerBefore = isNotEmpty(),
                    sectionLabel = "Page & View",
                    iconVector = Icons.Outlined.ViewWeek,
                ) { onSplitNotes() },
            )
            add(
                AppMenuItem(
                    label = "Focus mode",
                    icon = { ProIconView(ProIcon.FOCUS, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp)) },
                ) { onFocus() },
            )
            if (isPdfDoc) {
                val curPdfMode = settings.pdfDisplayMode
                add(
                    AppMenuItem(
                        label = "PDF mode: ${curPdfMode.label} (tap to switch)",
                        selected = curPdfMode != PdfDisplayMode.LIGHT,
                        iconVector = when (curPdfMode) {
                            PdfDisplayMode.LIGHT -> Icons.Outlined.LightMode
                            PdfDisplayMode.WARM -> Icons.Outlined.WbTwilight
                            PdfDisplayMode.DARK -> Icons.Outlined.DarkMode
                        },
                    ) {
                        val next = curPdfMode.next()
                        store.update { it.copy(pdfDisplayMode = next, darkPdf = next == PdfDisplayMode.DARK) }
                        vm.say(
                            when (next) {
                                PdfDisplayMode.LIGHT -> "PDF: Light mode"
                                PdfDisplayMode.WARM -> "PDF: Warm eye comfort"
                                PdfDisplayMode.DARK -> "PDF: Dark mode"
                            },
                        )
                    },
                )
            }
            add(
                AppMenuItem(
                    label = if (vm.settingsFlow.value.scroll == ScrollDirection.HORIZONTAL) "${strings.scrollDirection}: ${strings.vertical}" else "${strings.scrollDirection}: ${strings.horizontal}",
                    iconVector = Icons.Outlined.SwapVert,
                ) { onScrollToggle() },
            )
            if (vm.currentPage?.isWhiteboard != true) {
                add(
                    AppMenuItem(
                        label = if (vm.settingsFlow.value.fullPageMode) "Full page mode: On" else "Full page mode",
                        selected = vm.settingsFlow.value.fullPageMode,
                        iconVector = Icons.Outlined.Fullscreen,
                    ) {
                        store.update { it.copy(fullPageMode = !it.fullPageMode) }
                    },
                )
            }
            add(
                AppMenuItem(
                    label = if (vm.currentPage?.isWhiteboard == true) "Standard page" else "Infinite whiteboard",
                    iconVector = Icons.Outlined.AllInclusive,
                ) { vm.toggleCurrentWhiteboard() },
            )
            add(
                AppMenuItem(
                    label = strings.paperTemplate,
                    icon = { ProIconView(ProIcon.TEMPLATE, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp)) },
                ) { onTemplates() },
            )
            add(
                AppMenuItem(
                    label = "Page colour…",
                    icon = { ProIconView(ProIcon.PALETTE, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp)) },
                ) { onPageColor() },
            )
            if (vm.hasAnyClipboardContent()) {
                add(
                    AppMenuItem(
                        label = "Paste",
                        iconVector = Icons.Outlined.ContentPaste,
                    ) { onPaste() },
                )
            }
            add(
                AppMenuItem(
                    label = "Duplicate page",
                    icon = { ProIconView(ProIcon.COPY, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp)) },
                ) { vm.duplicatePage() },
            )

            add(
                AppMenuItem(
                    label = "Sticky Notes Board",
                    dividerBefore = true,
                    sectionLabel = "Study & Audio",
                    icon = { ProIconView(ProIcon.STICKY, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp)) },
                ) { onStickyBoard() },
            )
            add(
                AppMenuItem(
                    label = "${strings.voiceMemo} (${vm.voiceMemos.size})",
                    icon = { Icon(Icons.Outlined.GraphicEq, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) },
                ) { onVoiceMemos() },
            )
            add(
                AppMenuItem(
                    label = strings.flashcards,
                    icon = { ProIconView(ProIcon.FLASHCARDS, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp), ink = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) },
                ) { onCards() },
            )
            add(
                AppMenuItem(
                    label = strings.cut,
                    iconVector = Icons.Outlined.ContentCut,
                ) { vm.capturingCard = true },
            )
            add(
                AppMenuItem(
                    label = strings.toolWebLink,
                    iconVector = Icons.Outlined.Link,
                ) { vm.beginLinkFlow() },
            )

            add(
                AppMenuItem(
                    label = if (vm.readOnly) "Turn off read only" else "Read only",
                    dividerBefore = true,
                    sectionLabel = "Notebook",
                    selected = vm.readOnly,
                    icon = {
                        ProIconView(
                            ProIcon.LOCK,
                            if (vm.readOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            Modifier.size(18.dp),
                            ink = if (vm.readOnly) MaterialTheme.colorScheme.primary else null,
                        )
                    },
                ) { vm.toggleReadOnly() },
            )
            add(
                AppMenuItem(
                    label = "Rename notebook",
                    icon = { ProIconView(ProIcon.RENAME, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp)) },
                ) { onRename() },
            )
            val widgetManager = android.appwidget.AppWidgetManager.getInstance(context)
            if (widgetManager.isRequestPinAppWidgetSupported) {
                add(
                    AppMenuItem(
                        label = "Pin notebook widget",
                        iconVector = Icons.Outlined.PushPin,
                    ) { com.pronotes.app.NotebookWidget.pin(context, vm.noteId) },
                )
            }
            add(
                AppMenuItem(
                    label = "Settings",
                    icon = { ProIconView(ProIcon.SETTINGS, MaterialTheme.colorScheme.onSurface, Modifier.size(18.dp)) },
                ) { onSettings() },
            )
            if (vm.pages.size > 1 && !vm.readOnly) {
                add(
                    AppMenuItem(
                        label = "Delete page",
                        destructive = true,
                        icon = { ProIconView(ProIcon.TRASH, MaterialTheme.colorScheme.error, Modifier.size(18.dp)) },
                    ) { pendingPageDelete = vm.currentPage?.id },
                )
            }
        }
        AppMenuButton(
            contentDescription = "More actions",
            containerColor = Color.White.copy(alpha = 0.14f),
            contentPadding = PaddingValues(7.dp),
            buttonContent = {
                com.pronotes.app.ui.TriColorMoreIcon(Modifier.size(20.dp))
            },
            items = moreEntries,
        )
    }
}

@Composable
internal fun SearchBar(vm: EditorViewModel, onClose: () -> Unit) {
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val barFg = Color(0xFFF1F5F9)
    val barMuted = Color(0xFFB4BCD0)
    var sourceFilter by remember { mutableStateOf("All") }
    var activeHighlightIdx by remember { mutableIntStateOf(-1) }
    val highlightedHits = remember(vm.pages.toList(), vm.searchQuery) {
        vm.highlightedPageHits(vm.searchQuery)
    }
    val showingHighlighted = sourceFilter == "Highlighted"
    val filteredHits = remember(vm.searchHits.toList(), sourceFilter) {
        vm.searchHits.mapIndexed { idx, hit -> idx to hit }.filter { (_, hit) ->
            when (sourceFilter) {
                "Handwriting" -> hit.source == "Handwriting"
                "PDF" -> hit.source == "PDF"
                "Voice" -> hit.source == "Voice"
                "Text" -> hit.source != "Handwriting" && hit.source != "PDF" && hit.source != "Voice"
                else -> true
            }
        }
    }
    val hasNavHits = if (showingHighlighted) highlightedHits.isNotEmpty() else vm.searchHits.isNotEmpty()

    val studioPrismSearch = com.pronotes.app.ui.LocalStudioPrismUi.current || com.pronotes.app.ui.LocalNatural.current
    val searchDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val searchBerry = if (com.pronotes.app.ui.LocalNatural.current) MaterialTheme.colorScheme.primary else com.pronotes.app.ui.StudioPrism.berry(searchDark)
    val resolvedFg = if (studioPrismSearch) MaterialTheme.colorScheme.onSurface else barFg
    val resolvedMuted = if (studioPrismSearch) MaterialTheme.colorScheme.onSurfaceVariant else barMuted
    AppSurface(
        role = SurfaceRole.Chrome,
        containerColor = if (studioPrismSearch) MaterialTheme.colorScheme.surface.copy(alpha = if (searchDark) 0.94f else 0.98f) else Color.Black,
        contentColor = resolvedFg,
        borderColor = if (studioPrismSearch) null else Color.White.copy(alpha = 0.14f),
        shape = if (studioPrismSearch) RoundedCornerShape(26.dp) else appCardShape(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedFg) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = vm.searchQuery,
                        onValueChange = { q ->
                            vm.search(q)
                            if (q.isNotBlank() && showingHighlighted && highlightedHits.isEmpty()) {
                                sourceFilter = "All"
                            }
                        },
                        singleLine = true,
                        placeholder = {
                            com.pronotes.app.ui.AnimatedGradientSearchPlaceholder("Search text, PDF, ink & highlights…")
                        },
                        leadingIcon = {
                            if (studioPrismSearch) {
                                com.pronotes.app.ui.WorkspaceIcon(ProIcon.SEARCH, searchBerry, Modifier.size(20.dp))
                            } else {
                                ProIconView(ProIcon.SEARCH, barMuted, Modifier.size(20.dp))
                            }
                        },
                        colors = if (studioPrismSearch) {
                            androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = resolvedFg,
                                unfocusedTextColor = resolvedFg,
                                cursorColor = searchBerry,
                                focusedBorderColor = searchBerry,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            )
                        } else {
                            androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = ProButtonPalette.ElectricBlue,
                                focusedBorderColor = ProButtonPalette.ElectricBlue,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                focusedContainerColor = Color(0xFF14161C),
                                unfocusedContainerColor = Color(0xFF14161C),
                            )
                        },
                        shape = if (studioPrismSearch) CircleShape else RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            showingHighlighted -> if (highlightedHits.isEmpty()) "0 highlighted" else "${highlightedHits.size} highlighted page${if (highlightedHits.size == 1) "" else "s"}"
                            vm.searching -> "Scanning ink & text…"
                            vm.searchQuery.isBlank() -> "Text · PDF · Ink"
                            vm.searchHits.isEmpty() -> "No results"
                            else -> "${vm.activeHit + 1} of ${vm.searchHits.size}"
                        },
                        style = if (studioPrismSearch) {
                            MaterialTheme.typography.labelSmall.copy(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontFeatureSettings = "tnum",
                            )
                        } else {
                            MaterialTheme.typography.labelSmall
                        },
                        color = resolvedMuted,
                    )
                    IconButton(
                        onClick = {
                            if (showingHighlighted && highlightedHits.isNotEmpty()) {
                                val next = if (activeHighlightIdx <= 0) highlightedHits.lastIndex else activeHighlightIdx - 1
                                activeHighlightIdx = next
                                vm.jumpToHighlightedPage(highlightedHits[next])
                            } else {
                                vm.stepHit(-1)
                            }
                        },
                        enabled = hasNavHits,
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, "Previous match", tint = if (hasNavHits) Color.White else barMuted.copy(alpha = 0.35f))
                    }
                    IconButton(
                        onClick = {
                            if (showingHighlighted && highlightedHits.isNotEmpty()) {
                                val next = (activeHighlightIdx + 1) % highlightedHits.size
                                activeHighlightIdx = next
                                vm.jumpToHighlightedPage(highlightedHits[next])
                            } else {
                                vm.stepHit(1)
                            }
                        },
                        enabled = hasNavHits,
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, "Next match", tint = if (hasNavHits) Color.White else barMuted.copy(alpha = 0.35f))
                    }
                    IconButton(onClick = { vm.clearSearch(); focusManager.clearFocus(); keyboard?.hide(); onClose() }) {
                        Icon(Icons.Filled.Close, "Cancel search", tint = Color.White)
                    }
                }

                // Always-accessible filter strip with "Highlighted" pages quick access
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hlSelected = sourceFilter == "Highlighted"
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (hlSelected) Color(0xFFF59E0B) else Color(0xFFF59E0B).copy(alpha = 0.16f))
                            .clickable {
                                sourceFilter = if (hlSelected) "All" else "Highlighted"
                                if (!hlSelected && highlightedHits.isNotEmpty()) {
                                    activeHighlightIdx = 0
                                    vm.jumpToHighlightedPage(highlightedHits[0])
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (hlSelected) Color.Black else Color(0xFFFBBF24)),
                        )
                        Text(
                            "Highlighted (${highlightedHits.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hlSelected) Color.Black else Color(0xFFFDE68A),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (vm.searchHits.isNotEmpty()) {
                        val counts = remember(vm.searchHits.toList()) {
                            mapOf(
                                "All" to vm.searchHits.size,
                                "Handwriting" to vm.searchHits.count { it.source == "Handwriting" },
                                "Text" to vm.searchHits.count { it.source != "Handwriting" && it.source != "PDF" && it.source != "Voice" },
                                "Voice" to vm.searchHits.count { it.source == "Voice" },
                                "PDF" to vm.searchHits.count { it.source == "PDF" },
                            )
                        }
                        listOf("All", "Handwriting", "Text", "Voice", "PDF").forEach { tab ->
                            val cnt = counts[tab] ?: 0
                            if (tab == "All" || cnt > 0) {
                                val selected = sourceFilter == tab
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) ProButtonPalette.ElectricBlue else Color.White.copy(alpha = 0.10f))
                                        .clickable { sourceFilter = tab }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        "$tab ($cnt)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else barMuted,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }
                }

                if (showingHighlighted) {
                    if (highlightedHits.isEmpty()) {
                        Text(
                            if (vm.searchQuery.isBlank()) "No highlighted pages yet — highlight notes on any page to access them here."
                            else "No highlighted pages match \"${vm.searchQuery.trim()}\".",
                            style = MaterialTheme.typography.labelSmall,
                            color = barMuted,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                        )
                    } else {
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 186.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            itemsIndexed(highlightedHits, key = { _, hit -> "hl:${hit.page}" }) { idx, hit ->
                                val isActive = idx == activeHighlightIdx || vm.pageIndex == hit.page
                                AppPill(
                                    selected = isActive,
                                    tint = Color(0xFFD97706),
                                    onClick = {
                                        activeHighlightIdx = idx
                                        vm.jumpToHighlightedPage(hit)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val fg = if (isActive) Color.White else barFg
                                        Text(
                                            "p.${hit.page + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) Color.White else Color(0xFFFDE68A),
                                            modifier = Modifier.width(38.dp),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                            hit.highlightColors.forEach { argb ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(11.dp)
                                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                                        .background(Color(argb).copy(alpha = 0.95f))
                                                        .border(1.dp, Color.White.copy(alpha = 0.55f), androidx.compose.foundation.shape.CircleShape),
                                                )
                                            }
                                        }
                                        Text(
                                            hit.snippet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (vm.searchHits.isNotEmpty()) {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 176.dp)) {
                        itemsIndexed(filteredHits, key = { idx, (origIdx, hit) -> "${hit.page}:$origIdx:$idx:${hit.snippet.hashCode()}" }) { _, (origIdx, hit) ->
                            val isActive = origIdx == vm.activeHit
                            val badgeColor = when (hit.source) {
                                "Handwriting" -> Color(0xFFF59E0B)
                                "PDF" -> Color(0xFF38BDF8)
                                "Sticky" -> Color(0xFFA78BFA)
                                "Voice" -> Color(0xFFF43F5E)
                                "Mind Map" -> Color(0xFF34D399)
                                else -> Color(0xFF94A3B8)
                            }
                            AppPill(
                                selected = isActive,
                                tint = ProButtonPalette.ElectricBlue,
                                onClick = { vm.jumpToHit(origIdx) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val fg = if (isActive) Color.White else barFg
                                    Text(
                                        "p.${hit.page + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) fg else Color(0xFF93C5FD),
                                        modifier = Modifier.width(38.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isActive) Color.White.copy(alpha = 0.22f) else badgeColor.copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            hit.source,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) Color.White else badgeColor,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                    Text(
                                        hit.snippet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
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

/** Left panel with page thumbnails (drag to reorder) and a bookmark outline. */
@Composable
internal fun PagesPanel(vm: EditorViewModel, onJump: (Int) -> Unit, onClose: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var selecting by remember(vm) { mutableStateOf(false) }
    var selected by remember(vm) { mutableStateOf(emptySet<String>()) }
    val strings = com.pronotes.app.data.LocalAppStrings.current
    val reduceMotion = LocalReduceMotion.current
    val studioPrism = LocalStudioPrismUi.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val coralTint = StudioPrism.coral(isDark)
    val bookmarkedCount = vm.pages.count { it.bookmarked }
    val panelShape = if (studioPrism) RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp) else RoundedCornerShape(0.dp)
    AppSurface(
        role = SurfaceRole.Frost,
        containerColor = when {
            studioPrism && isDark -> Color(0xFF131522).copy(alpha = 0.97f)
            studioPrism -> Color(0xFFFCFCFE).copy(alpha = 0.98f)
            else -> null
        },
        borderColor = when {
            studioPrism && isDark -> Color.White.copy(alpha = 0.12f)
            studioPrism -> Color(0xFF151624).copy(alpha = 0.10f)
            else -> null
        },
        shape = panelShape,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .width(if (studioPrism) 228.dp else 204.dp)
            .fillMaxHeight(),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (studioPrism) 16.dp else 14.dp,
                        end = if (studioPrism) 12.dp else 4.dp,
                        top = if (studioPrism) 14.dp else 8.dp,
                        bottom = if (studioPrism) 6.dp else 0.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (studioPrism) 6.dp else 0.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    if (studioPrism) {
                        Text(
                            "${vm.pages.size} PAGES · $bookmarkedCount PINNED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.9.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                            maxLines = 1,
                        )
                    }
                    ScaleInAnimatedText(
                        text = strings.pages,
                        style = if (studioPrism) {
                            MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                            )
                        } else {
                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        },
                    )
                }
                if (studioPrism) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2755CC))
                            .clickable(role = Role.Button, onClickLabel = strings.addPageAtEnd) { vm.addPage(atEnd = true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            strings.addPageAtEnd,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            .clickable(role = Role.Button, onClickLabel = strings.close, onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, strings.close, modifier = Modifier.size(16.dp))
                    }
                } else {
                    IconButton(onClick = { vm.addPage(atEnd = true) }, modifier = Modifier.background(Color(0xFF2755CC), CircleShape)) { Icon(Icons.Outlined.Add, strings.addPageAtEnd, tint = Color.White) }
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, strings.close) }
                }
            }
            AppSegmentedControl(
                options = listOf(strings.all, strings.bookmarks),
                selectedIndex = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = if (studioPrism) 14.dp else 12.dp, vertical = 6.dp),
            )
            if (!vm.readOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = if (studioPrism) 14.dp else 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppChip(selected = false, onClick = { vm.addPage(before = true) }, label = "+ ${strings.extendLeft}")
                    AppChip(selected = false, onClick = { vm.addPagesBothSides() }, label = strings.extendPagesLR)
                    AppChip(selected = false, onClick = { vm.addPage() }, label = "+ ${strings.extendRight}")
                    AppChip(selected = vm.manualExtendMode, onClick = { vm.manualExtendMode = true; onClose() }, label = "⇄ ${strings.pageExtend}")
                }
            }
            if (tab == 0 && !vm.readOnly) {
                androidx.compose.material3.TextButton(
                    onClick = {
                        selecting = !selecting
                        selected = emptySet()
                    },
                    modifier = Modifier.padding(horizontal = if (studioPrism) 6.dp else 0.dp),
                ) {
                    Text(
                        if (selecting) strings.cancelSelection else strings.selectPages,
                        style = if (studioPrism) {
                            MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                    )
                }
                if (selecting && selected.isNotEmpty()) {
                    for (marked in listOf(true, false)) {
                        androidx.compose.material3.TextButton(onClick = {
                            vm.bookmarkPages(selected, marked)
                            selecting = false
                            selected = emptySet()
                        }) { Text((if (marked) strings.bookmarkAction else strings.unbookmarkAction) + " (" + selected.size + ")") }
                    }
                }
            }
            if (tab == 0) {
                val listState = rememberLazyListState()
                val reorder = rememberReorderableLazyListState(listState) { from, to -> vm.movePage(from.index, to.index) }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(if (studioPrism) 16.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (studioPrism) 16.dp else 14.dp),
                ) {
                    itemsIndexed(vm.pages, key = { _, p -> p.id }) { i, page ->
                        ReorderableItem(reorder, key = page.id) { dragging ->
                            val lift by animateFloatAsState(
                                targetValue = if (dragging) 1.06f else 1f,
                                animationSpec = if (reduceMotion) snap() else tween(150),
                                label = "lift",
                            )
                            if (selecting) {
                                val checked = page.id in selected
                                if (studioPrism) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (checked) StudioPrism.sculpturalFabContainer(isDark)
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                            )
                                            .clickable { selected = if (checked) selected - page.id else selected + page.id }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            if (checked) "✓" else "○",
                                            color = if (checked) StudioPrism.sculpturalFabContent(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            "PAGE %02d".format(i + 1),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = if (checked) StudioPrism.sculpturalFabContent(isDark) else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                } else {
                                    androidx.compose.material3.TextButton(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { selected = if (checked) selected - page.id else selected + page.id },
                                    ) { Text((if (checked) "✓  " else "○  ") + "Page " + (i + 1)) }
                                }
                            } else PageThumb(
                                vm = vm,
                                i = i,
                                page = page,
                                modifier = Modifier
                                    .graphicsLayer { scaleX = lift; scaleY = lift }
                                    .longPressDraggableHandle(),
                                onJump = onJump,
                            )
                        }
                    }
                }
            } else {
                val marks = vm.pages.indices.filter { vm.pages[it].bookmarked }
                var renamingPage by remember(vm) { mutableStateOf<Int?>(null) }
                var renameText by remember(vm) { mutableStateOf("") }
                if (marks.isEmpty()) {
                    if (studioPrism) {
                        Column(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f), RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(coralTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, null, tint = coralTint, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                "No pinned pages",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
                            )
                            Text(
                                "Tap the bookmark icon in the top bar to save pages here.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    } else {
                        Text(
                            "Tap the bookmark icon in the top bar to bookmark pages here.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                LazyColumn(contentPadding = PaddingValues(if (studioPrism) 14.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(if (studioPrism) 12.dp else 10.dp)) {
                    items(marks.size, key = { vm.pages[marks[it]].id }) { k ->
                        val pageIdx = marks[k]
                        val bmPage = vm.pages[pageIdx]
                        val displayTitle = bmPage.bookmarkTitle.ifBlank { "Page ${pageIdx + 1}" }
                        AppCard(
                            onClick = { onJump(pageIdx) },
                            shape = RoundedCornerShape(if (studioPrism) 20.dp else 16.dp),
                            contentPadding = PaddingValues(if (studioPrism) 10.dp else 8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PageThumb(vm, pageIdx, bmPage, Modifier, onJump, showLabel = false)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            displayTitle,
                                            style = if (studioPrism) {
                                                MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = FontFamily.Serif,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            } else {
                                                MaterialTheme.typography.labelMedium
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (bmPage.bookmarkTitle.isNotBlank() || studioPrism) {
                                            Text(
                                                if (studioPrism) "PAGE %02d".format(pageIdx + 1) else "Page ${pageIdx + 1}",
                                                style = if (studioPrism) {
                                                    MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 9.5.sp,
                                                        letterSpacing = 0.7.sp,
                                                    )
                                                } else {
                                                    MaterialTheme.typography.labelSmall
                                                },
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (!vm.readOnly) {
                                        IconButton(
                                            onClick = {
                                                renameText = bmPage.bookmarkTitle
                                                renamingPage = pageIdx
                                            },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Rename bookmark",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { vm.bookmarkPages(setOf(bmPage.id), marked = false) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Remove bookmark",
                                                tint = if (studioPrism) coralTint else LocalContentColor.current,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val activeRenameIdx = renamingPage
                if (activeRenameIdx != null && activeRenameIdx in vm.pages.indices) {
                    AppDialog(
                        onDismissRequest = { renamingPage = null },
                        title = { Text("Rename bookmark") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Page ${activeRenameIdx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = renameText,
                                    onValueChange = { if (it.length <= 80) renameText = it },
                                    singleLine = true,
                                    placeholder = { Text("Page ${activeRenameIdx + 1}") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                vm.renameBookmark(activeRenameIdx, renameText)
                                renamingPage = null
                            }) { Text("Save") }
                        },
                        dismissButton = {
                            TextButton(onClick = { renamingPage = null }) { Text("Cancel") }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PageThumb(
    vm: EditorViewModel,
    i: Int,
    page: Page,
    modifier: Modifier,
    onJump: (Int) -> Unit,
    showLabel: Boolean = true,
) {
    val thumb by produceState<Bitmap?>(null, page) { value = vm.thumbnail(i, 220) }
    val reduceMotion = LocalReduceMotion.current
    val studioPrism = LocalStudioPrismUi.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val active = i == vm.pageIndex
    val thumbShape = RoundedCornerShape(if (studioPrism) 16.dp else 8.dp)
    val coralTint = StudioPrism.coral(isDark)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(page.width / page.height)
                .shadow(if (studioPrism) (if (active) 8.dp else 3.dp) else 3.dp, thumbShape)
                .clip(thumbShape)
                .background(Color.White)
                .border(
                    width = when {
                        studioPrism && active -> 2.4.dp
                        studioPrism -> 1.dp
                        active -> 2.dp
                        else -> 0.dp
                    },
                    color = when {
                        studioPrism && active -> StudioPrism.sculpturalFabContainer(isDark)
                        studioPrism -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                        else -> ProButtonPalette.ElectricBlue
                    },
                    shape = thumbShape,
                )
                .clickable(role = Role.Button, onClickLabel = "Go to page ${i + 1}") { onJump(i) },
        ) {
            thumb?.let { Image(it.asImageBitmap(), "Page ${i + 1} thumbnail", Modifier.fillMaxSize()) } ?: run {
                val shimmer = if (reduceMotion) 0f else {
                    rememberInfiniteTransition(label = "thumbShimmer").animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
                        label = "sweep",
                    ).value
                }
                PdfSkeletonPreviewBox(shimmer = shimmer, modifier = Modifier.fillMaxSize())
            }
            if (page.bookmarked) {
                val greenBookmark = Color(0xFF10B981)
                if (studioPrism) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp)
                            .size(width = 11.dp, height = 18.dp)
                            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(greenBookmark),
                    )
                } else {
                    ProIconView(
                        ProIcon.BOOKMARK,
                        greenBookmark,
                        Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp),
                        ink = greenBookmark,
                    )
                }
            }
            if (studioPrism && showLabel) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) StudioPrism.sculpturalFabContainer(isDark)
                            else Color(0xFF151624).copy(alpha = 0.72f),
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        "%02d".format(i + 1),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (active) StudioPrism.sculpturalFabContent(isDark) else Color.White,
                    )
                }
            }
        }
        if (showLabel) {
            if (studioPrism) {
                if (page.bookmarked && page.bookmarkTitle.isNotBlank()) {
                    Text(
                        page.bookmarkTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 5.dp),
                    )
                }
            } else {
                Text(
                    if (page.bookmarked && page.bookmarkTitle.isNotBlank()) "${i + 1} · ${page.bookmarkTitle}" else "${i + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
internal fun WriteBoxStudioBar(
    vm: EditorViewModel,
    box: WriteBoxItem,
    pageIndex: Int,
    darkUi: Boolean,
) {
    val barBg = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
    val barFg = MaterialTheme.colorScheme.onSurface
    var textValue by remember(box.id, box.convertedText) { mutableStateOf(box.convertedText) }

    AppSurface(
        role = SurfaceRole.Chrome,
        containerColor = barBg,
        contentColor = barFg,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 12.dp,
        borderColor = ProButtonPalette.ElectricBlue.copy(alpha = 0.55f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.widthIn(max = 680.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ProIconView(ProIcon.WRITE_BOX, ProButtonPalette.ElectricBlue, Modifier.size(18.dp), ink = ProButtonPalette.ElectricBlue)
                Text(
                    "Write Box",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = barFg,
                )
                Text(
                    when {
                        vm.handwritingBusy -> "• Recognising handwriting…"
                        box.isConverted -> "• Converted"
                        else -> "• Writing ink (auto-converts)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ProButtonPalette.ElectricBlue,
                )
                Spacer(Modifier.weight(1f))
                AppPill(
                    selected = box.isConverted,
                    tint = ProButtonPalette.ElectricBlue,
                    onClick = { vm.toggleWriteBox(pageIndex, box) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        if (box.isConverted) "Show ink" else "Convert now",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (box.isConverted) Color.White else barFg,
                    )
                }
                AppPill(
                    selected = true,
                    tint = ProButtonPalette.Emerald,
                    onClick = { vm.flattenWriteBoxToText(pageIndex, box.id) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        "Place text",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
                IconButton(
                    onClick = { vm.deleteWriteBox(pageIndex, box.id) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    ProIconView(ProIcon.TRASH, MaterialTheme.colorScheme.error, Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { vm.selectWriteBox(pageIndex, null) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Write Box bar", tint = barFg.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }

            // Ranked handwriting candidate suggestions live preview bar
            val alts = vm.handwritingCandidates
            if (alts.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    alts.forEach { candidate ->
                        val picked = candidate == textValue.trim()
                        AppPill(
                            selected = picked,
                            tint = ProButtonPalette.ElectricBlue,
                            onClick = {
                                textValue = candidate
                                vm.updateWriteBoxText(pageIndex, box.id, candidate)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                candidate,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (picked) Color.White else barFg,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = {
                        textValue = it
                        vm.updateWriteBoxText(pageIndex, box.id, it)
                    },
                    placeholder = { Text("Write inside the box on page or type here…", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                AppPill(
                    onClick = {
                        val nextSize = (box.fontSize - 3f).coerceAtLeast(16f)
                        vm.updateWriteBoxText(pageIndex, box.id, textValue, fontSize = nextSize)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text("A-", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                AppPill(
                    onClick = {
                        val nextSize = (box.fontSize + 3f).coerceAtMost(64f)
                        vm.updateWriteBoxText(pageIndex, box.id, textValue, fontSize = nextSize)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text("A+", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                val nextFont = TextFont.entries[(TextFont.entries.indexOf(box.font) + 1) % TextFont.entries.size]
                AppPill(
                    onClick = {
                        vm.updateWriteBoxText(pageIndex, box.id, textValue, font = nextFont)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(box.font.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Floating live voice recording pill displayed while writing/drawing on canvas.
 * Animates organically ONLY when speech/voice is detected and stays completely still during silence.
 * Shows live on-device speech transcript, synced stroke count, page bookmarking, and Save/Discard.
 */
@Composable
internal fun VoiceRecordingFloatingPill(
    vm: EditorViewModel,
    modifier: Modifier = Modifier,
) {
    val rec by vm.voiceRecorder.state.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current

    androidx.compose.animation.AnimatedVisibility(
        visible = rec.isRecording,
        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = true),
        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = true),
        modifier = modifier,
    ) {
        val isSpeaking = !rec.isPaused && rec.amplitude > 0.08f
        val dotScale by animateFloatAsState(
            targetValue = if (isSpeaking && !reduceMotion) (1.06f + 0.36f * rec.amplitude).coerceIn(1f, 1.44f) else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
            label = "voiceDotScale",
        )
        val dotColor by animateColorAsState(
            targetValue = when {
                rec.isPaused -> Color(0xFFF59E0B)
                isSpeaking -> Color(0xFFEF4444)
                else -> Color(0xFFDC2626).copy(alpha = 0.62f)
            },
            animationSpec = tween(160),
            label = "voiceDotColor",
        )
        val borderColor by animateColorAsState(
            targetValue = when {
                rec.isPaused -> Color(0xFFF59E0B).copy(alpha = 0.48f)
                isSpeaking -> Color(0xFFEF4444).copy(alpha = 0.85f)
                else -> Color(0xFF64748B).copy(alpha = 0.38f)
            },
            animationSpec = tween(180),
            label = "voiceBorderColor",
        )

        AppSurface(
            role = SurfaceRole.Popover,
            containerColor = Color(0xFF141720).copy(alpha = 0.94f),
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            borderColor = borderColor,
            shadowElevation = if (isSpeaking) 14.dp else 10.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .craftElement("Voice recording bar", isActiveUse = isSpeaking)
                .widthIn(max = 540.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Text(
                        buildString {
                            if (rec.isPaused) append("Paused · ")
                            append(formatDurationMs(rec.elapsedMs))
                            if (rec.recordedStrokesCount > 0) {
                                append(" · ${rec.recordedStrokesCount} ink")
                            }
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    // Voice-reactive level bars: stay completely still (4.dp flat dots) during silence, animate only with speech
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(18.dp),
                    ) {
                        val lvl = if (isSpeaking) rec.amplitude.coerceIn(0f, 1f) else 0f
                        listOf(0.45f, 0.82f, 1.0f, 0.78f, 0.50f).forEachIndexed { idx, factor ->
                            val targetH = if (isSpeaking) {
                                (4f + 14f * (lvl * factor).coerceIn(0.14f, 1f)).dp
                            } else {
                                4.dp
                            }
                            val barH by animateDpAsState(
                                targetValue = targetH,
                                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.68f, stiffness = 520f),
                                label = "voiceBar$idx",
                            )
                            val barColor by animateColorAsState(
                                targetValue = if (isSpeaking) Color(0xFFF87171) else Color(0xFF94A3B8).copy(alpha = 0.55f),
                                animationSpec = tween(150),
                                label = "voiceBarColor$idx",
                            )
                            Box(
                                Modifier
                                    .width(3.dp)
                                    .height(barH)
                                    .clip(CircleShape)
                                    .background(barColor),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { vm.bookmarkVoiceRecording() },
                        modifier = Modifier.craftTouchWave("voice_bm").size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.BookmarkAdd,
                            contentDescription = "Bookmark current page timestamp",
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = { vm.toggleVoiceRecordingPause() },
                        modifier = Modifier.craftTouchWave("voice_pause").size(32.dp),
                    ) {
                        Icon(
                            if (rec.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (rec.isPaused) "Resume recording" else "Pause recording",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    AppPill(
                        selected = true,
                        tint = Color(0xFFDC2626),
                        onClick = { vm.stopVoiceRecordingAndSave() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(Icons.Filled.Stop, null, Modifier.size(14.dp), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("Save", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    IconButton(
                        onClick = { vm.cancelVoiceRecording() },
                        modifier = Modifier.craftTouchWave("voice_close").size(28.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Discard recording", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    }
                }
                val liveText = rec.livePartial.ifBlank { rec.segments.lastOrNull()?.text.orEmpty() }
                if (liveText.isNotBlank()) {
                    Text(
                        liveText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Floating Audio-Synced Ink Replay player.
 * Plays back a recorded voice memo while dimming future strokes on the canvas and glowing
 * the strokes written at the current audio timestamp, auto-following page switches.
 */
@Composable
internal fun AudioReplayFloatingPlayer(
    vm: EditorViewModel,
    canvas: NoteCanvasView?,
    modifier: Modifier = Modifier,
) {
    val memo = vm.activeReplayMemo
    val playback by vm.voicePlayer.state.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current

    DisposableEffect(canvas) {
        onDispose { canvas?.setReplayState(ReplayCanvasState()) }
    }

    LaunchedEffect(
        canvas,
        memo?.id,
        playback.playingMemoId,
        playback.isPlaying,
        playback.positionMs,
    ) {
        val m = memo
        if (m == null) {
            canvas?.setReplayState(ReplayCanvasState())
            return@LaunchedEffect
        }
        val isThis = playback.playingMemoId == m.id
        val posMs = if (isThis) playback.positionMs else 0L
        val isPlaying = isThis && playback.isPlaying
        val futureIds = HashSet<Long>()
        val activeIds = HashSet<Long>()
        var latestEvent: ReplayStrokeEvent? = null
        for (ev in m.replayEvents) {
            if (ev.offsetMs > posMs) {
                futureIds.add(ev.itemId)
            } else {
                if (latestEvent == null || ev.offsetMs >= latestEvent.offsetMs) {
                    latestEvent = ev
                }
                if (posMs - ev.offsetMs <= 1800L) {
                    activeIds.add(ev.itemId)
                }
            }
        }
        if (activeIds.isEmpty() && latestEvent != null && posMs - latestEvent.offsetMs <= 3400L) {
            activeIds.add(latestEvent.itemId)
        }
        if (latestEvent != null && latestEvent.pageIndex in vm.pages.indices && latestEvent.pageIndex != vm.pageIndex) {
            vm.goToPage(latestEvent.pageIndex)
        }
        canvas?.setReplayState(
            ReplayCanvasState(
                active = true,
                isPlaying = isPlaying,
                activeIds = activeIds,
                futureIds = futureIds,
            ),
        )
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = memo != null,
        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = true),
        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = true),
        modifier = modifier,
    ) {
        val m = memo ?: return@AnimatedVisibility
        val isThis = playback.playingMemoId == m.id
        val isPlaying = isThis && playback.isPlaying
        val posMs = if (isThis) playback.positionMs else 0L
        val totalMs = (if (isThis && playback.durationMs > 0L) playback.durationMs else m.durationMs).coerceAtLeast(1L)
        val doneStrokes = m.replayEvents.count { it.offsetMs <= posMs }

        AppSurface(
            role = SurfaceRole.Popover,
            containerColor = Color(0xFF141824).copy(alpha = 0.95f),
            contentColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            borderColor = Color(0xFFF59E0B).copy(alpha = if (isPlaying) 0.75f else 0.42f),
            shadowElevation = 12.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .craftElement("Replay player", isActiveUse = isPlaying)
                .widthIn(max = 520.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { vm.toggleVoicePlayback(m) },
                        modifier = Modifier
                            .craftTouchWave("replay_play")
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B)),
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause replay" else "Play replay",
                            tint = Color(0xFF141824),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = { vm.restartAudioReplay() },
                        modifier = Modifier.craftTouchWave("replay_restart").size(30.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Replay,
                            contentDescription = "Restart replay",
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            m.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            buildString {
                                append("${formatDurationMs(posMs)} / ${formatDurationMs(totalMs)}")
                                if (m.replayEvents.isNotEmpty()) {
                                    append(" · $doneStrokes/${m.replayEvents.size} strokes")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFFFDE68A),
                        )
                    }
                    val nextSpd = when {
                        playback.speed < 1.15f -> 1.25f
                        playback.speed < 1.45f -> 1.5f
                        playback.speed < 1.85f -> 2.0f
                        else -> 1.0f
                    }
                    TextButton(
                        onClick = { vm.setVoicePlaybackSpeed(nextSpd) },
                        modifier = Modifier.craftTouchWave("replay_speed"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    ) {
                        Text(
                            "${playback.speed}x",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { vm.stopAudioReplay() },
                        modifier = Modifier.craftTouchWave("replay_close").size(28.dp),
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close replay",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                com.pronotes.app.ui.AppSlider(
                    value = posMs.toFloat().coerceIn(0f, totalMs.toFloat()),
                    onValueChange = { vm.seekVoicePlayback(it.toLong()) },
                    valueRange = 0f..totalMs.toFloat(),
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                )
            }
        }
    }
}

/**
 * Dialog listing all voice memos recorded in this notebook, with playback controls,
 * timestamped page bookmarks, live on-device transcript review, and 1-tap insert to page or sticky note.
 */
@Composable
internal fun VoiceMemosDialog(
    vm: EditorViewModel,
    onRecordNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val playback by vm.voicePlayer.state.collectAsStateWithLifecycle()
    val trans by vm.voiceTranscriber.state.collectAsStateWithLifecycle()
    val memos = vm.voiceMemos
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    var editingMemoId by remember { mutableStateOf<String?>(null) }
    var editDraft by remember { mutableStateOf("") }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Voice Memos (${memos.size})", fontWeight = FontWeight.SemiBold)
                TextButton(onClick = {
                    onDismiss()
                    onRecordNew()
                }) {
                    Icon(Icons.Outlined.Mic, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Record")
                }
            }
        },
        text = {
            if (memos.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.GraphicEq, null, Modifier.size(34.dp), tint = ProButtonPalette.ElectricBlue)
                    Text(
                        "No voice recordings yet. Tap Record to capture audio and transcribe memos into text on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(memos, key = { _, m -> m.id }) { _, memo ->
                        val isThis = playback.playingMemoId == memo.id
                        val isPlaying = isThis && playback.isPlaying
                        val isTranscribingThis = trans.memoId == memo.id && trans.isRunning
                        val transErrorThis = if (trans.memoId == memo.id && !trans.isRunning) trans.error else ""
                        val isEditingThis = editingMemoId == memo.id

                        AppCard(Modifier.fillMaxWidth()) {
                            Column(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    IconButton(
                                        onClick = { vm.toggleVoicePlayback(memo) },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ProButtonPalette.ElectricBlue.copy(alpha = 0.14f)),
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause memo" else "Play memo",
                                            tint = ProButtonPalette.ElectricBlue,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            memo.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            buildString {
                                                append("${formatDurationMs(memo.durationMs)} · p.${memo.pageIndex + 1}")
                                                if (memo.replayEvents.isNotEmpty()) append(" · ${memo.replayEvents.size} strokes")
                                                append(" · ${dateFmt.format(Date(memo.createdAt))}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    var confirmDeleteMemo by remember(memo.id) { mutableStateOf(false) }
                                    if (confirmDeleteMemo) {
                                        com.pronotes.app.ui.AppDialog(
                                            onDismissRequest = { confirmDeleteMemo = false },
                                            title = { Text("Delete voice memo?") },
                                            text = { Text("Delete \"${memo.title}\"? This recording cannot be recovered.") },
                                            confirmButton = {
                                                TextButton(
                                                    onClick = {
                                                        confirmDeleteMemo = false
                                                        vm.deleteVoiceMemo(memo.id)
                                                    },
                                                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { confirmDeleteMemo = false }) { Text("Cancel") }
                                            },
                                        )
                                    }
                                    IconButton(
                                        onClick = { confirmDeleteMemo = true },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete memo",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }

                                if (isThis && playback.durationMs > 0L) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        com.pronotes.app.ui.AppSlider(
                                            value = playback.positionMs.toFloat().coerceIn(0f, playback.durationMs.toFloat()),
                                            onValueChange = { vm.seekVoicePlayback(it.toLong()) },
                                            valueRange = 0f..playback.durationMs.toFloat().coerceAtLeast(1f),
                                            modifier = Modifier.weight(1f),
                                        )
                                        val nextSpd = when {
                                            playback.speed < 1.15f -> 1.25f
                                            playback.speed < 1.45f -> 1.5f
                                            playback.speed < 1.7f -> 1.75f
                                            else -> 1.0f
                                        }
                                        TextButton(
                                            onClick = { vm.setVoicePlaybackSpeed(nextSpd) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        ) {
                                            Text("${playback.speed}x", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (memo.bookmarks.isNotEmpty()) {
                                    Row(
                                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        memo.bookmarks.forEach { bm ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(ProButtonPalette.ElectricBlue.copy(alpha = 0.12f))
                                                    .clickable {
                                                        vm.goToPage(bm.pageIndex)
                                                        onDismiss()
                                                    }
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    "${bm.label} · ${formatDurationMs(bm.timeMs)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ProButtonPalette.ElectricBlue,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Live on-device transcription progress & streaming preview
                                if (isTranscribingThis) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                trans.status.ifBlank { "Transcribing on-device…" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ProButtonPalette.ElectricBlue,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            TextButton(
                                                onClick = { vm.cancelVoiceTranscription() },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            ) {
                                                Text("Cancel", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { trans.progress.coerceIn(0.04f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                                        )
                                        if (trans.partialText.isNotBlank()) {
                                            Text(
                                                trans.partialText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                if (transErrorThis.isNotBlank()) {
                                    Text(
                                        transErrorThis,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                // Inline transcript editor OR transcript preview
                                if (isEditingThis) {
                                    OutlinedTextField(
                                        value = editDraft,
                                        onValueChange = { editDraft = it },
                                        label = { Text("Transcript") },
                                        minLines = 2,
                                        maxLines = 5,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { editingMemoId = null }) { Text("Cancel") }
                                        TextButton(onClick = {
                                            vm.updateVoiceMemoTranscript(memo.id, editDraft)
                                            editingMemoId = null
                                        }) {
                                            Text("Save", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                } else if (memo.transcript.isNotBlank()) {
                                    Text(
                                        memo.transcript,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                // Action pills: Transcribe / Smart Clean / Edit / Copy / +Text / +Sticky / +Timestamps
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppPill(
                                        selected = memo.replayEvents.isNotEmpty(),
                                        tint = Color(0xFFD97706),
                                        onClick = {
                                            vm.startAudioReplay(memo)
                                            onDismiss()
                                        },
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.Replay, null, Modifier.size(13.dp))
                                            Text(
                                                "Replay",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }

                                    AppPill(
                                        selected = memo.transcript.isBlank(),
                                        tint = ProButtonPalette.ElectricBlue,
                                        onClick = {
                                            if (!isTranscribingThis) vm.transcribeVoiceMemo(memo)
                                        },
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.Subtitles, null, Modifier.size(13.dp))
                                            Text(
                                                if (memo.transcript.isBlank()) "Transcribe" else "Re-transcribe",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }

                                    AppPill(
                                        onClick = {
                                            editingMemoId = memo.id
                                            editDraft = memo.transcript
                                        },
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Outlined.Edit, null, Modifier.size(13.dp))
                                            Text("Edit", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                        }
                                    }

                                    if (memo.transcript.isNotBlank()) {
                                        AppPill(
                                            onClick = { vm.cleanVoiceMemoTranscript(memo.id) },
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Icon(Icons.Outlined.AutoFixHigh, null, Modifier.size(13.dp))
                                                Text("Clean", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                        AppPill(
                                            onClick = {
                                                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("Voice Transcript", memo.transcript))
                                                vm.showHint("Transcript copied")
                                            },
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(13.dp))
                                                Text("Copy", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                        AppPill(
                                            onClick = {
                                                vm.insertVoiceTranscriptToPage(memo.transcript, asSticky = false)
                                                onDismiss()
                                            },
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                        ) {
                                            Text("+ Text", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        AppPill(
                                            onClick = {
                                                vm.insertVoiceTranscriptToPage(memo.transcript, asSticky = true)
                                                onDismiss()
                                            },
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                        ) {
                                            Text("+ Sticky", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (memo.segments.isNotEmpty()) {
                                            AppPill(
                                                onClick = {
                                                    vm.insertVoiceTranscriptToPage(
                                                        TranscriptFormatter.formatWithTimestamps(memo),
                                                        asSticky = true,
                                                    )
                                                    onDismiss()
                                                },
                                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                            ) {
                                                Text("+ Timestamps", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                            }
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
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
