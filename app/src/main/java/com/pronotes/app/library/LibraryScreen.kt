package com.pronotes.app.library

import com.pronotes.app.ui.craftElement

import com.pronotes.app.data.LibraryDockAction

import android.net.Uri
import com.pronotes.app.ui.scrollRevealItem
import com.pronotes.app.ui.sharedCardElement
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFolderUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.PendingImport
import com.pronotes.app.R
import com.pronotes.app.data.CoverColors
import com.pronotes.app.data.CoverPatterns
import com.pronotes.app.data.Folder
import com.pronotes.app.data.FolderColors
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.PagePreset
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.Repository
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.data.Updater
import com.pronotes.app.editor.ItemIds
import com.pronotes.app.editor.MindNodeItem
import com.pronotes.app.editor.Tool
import com.pronotes.app.support.Support
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppMenuButton
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.AppToggle
import com.pronotes.app.ui.ColorEditorDialog
import androidx.compose.ui.zIndex
import com.pronotes.app.ui.LocalIosBottomNavBarExperimental
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.LocalScrollStacking
import com.pronotes.app.ui.GlowingWorkspace
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.WorkspaceIcon as ProIconView
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.tactilePressScale
import com.pronotes.app.ui.Swatch
import com.pronotes.app.ui.appCardShape
import com.pronotes.app.ui.appContentBottomPadding
import com.pronotes.app.ui.appPillShape
import com.pronotes.app.ui.gridEdgeDepthCard
import com.pronotes.app.ui.tactilePressScale
import com.pronotes.app.ui.verticalLazyStackCard
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

internal enum class Section(val label: String) {
    DOCUMENTS("Documents"),
    PDFS("PDFs"),
    FAVORITES("Favorites"),
    TRASH("Trash"),
}

private fun Section.localizedLabel(strings: com.pronotes.app.data.AppStrings): String = when (this) {
    Section.DOCUMENTS -> strings.documents
    Section.PDFS -> strings.pdfs
    Section.FAVORITES -> strings.favorites
    Section.TRASH -> strings.trash
}

@Composable
internal fun LibraryDock(
    section: Section,
    searching: Boolean,
    onSection: (Section) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onReader: (() -> Unit)? = null,
    inReader: Boolean = false,
) {
    val strings = com.pronotes.app.data.LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val expressive = com.pronotes.app.ui.LocalMaterial3Expressive.current
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val darkDock = scheme.background.luminance() < 0.5f
    val minimalMono = !studioPrism && com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current

    val hasReader = onReader != null || inReader
    val controls = com.pronotes.app.ui.craftDockActions(
        LibraryDockAction.entries.filter { hasReader || it != LibraryDockAction.READER },
    )
    if (controls.isEmpty()) return
    val tabCount = controls.size
    val selected = when {
        searching -> LibraryDockAction.SEARCH
        inReader && hasReader -> LibraryDockAction.READER
        section == Section.PDFS -> LibraryDockAction.PDFS
        section == Section.FAVORITES -> LibraryDockAction.FAVORITES
        else -> LibraryDockAction.DOCUMENTS
    }
    val natural = com.pronotes.app.ui.LocalNatural.current
    fun prismAccentFor(action: LibraryDockAction): Color = if (natural) com.pronotes.app.ui.NaturalPalette.accent(action.ordinal, darkDock) else when (action) {
        LibraryDockAction.DOCUMENTS -> com.pronotes.app.ui.StudioPrism.berry(darkDock)
        LibraryDockAction.PDFS -> com.pronotes.app.ui.StudioPrism.tangerine(darkDock)
        LibraryDockAction.FAVORITES -> com.pronotes.app.ui.StudioPrism.amber(darkDock)
        LibraryDockAction.READER -> com.pronotes.app.ui.StudioPrism.mint(darkDock)
        LibraryDockAction.SEARCH -> com.pronotes.app.ui.StudioPrism.sky(darkDock)
        LibraryDockAction.SETTINGS -> com.pronotes.app.ui.StudioPrism.coral(darkDock)
    }
    val selectedPrismAccent = prismAccentFor(selected)
    val activeIndex = controls.indexOf(selected)
    val tabHeight = if (expressive || studioPrism) 56.dp else 52.dp
    var rowWidthPx by remember { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(-1f) }
    val tabWidthPx = if (rowWidthPx > 0f) rowWidthPx / tabCount else 0f
    val targetPillX = if (dragX >= 0f && tabWidthPx > 0f) {
        dragX.coerceIn(0f, (rowWidthPx - tabWidthPx).coerceAtLeast(0f))
    } else {
        activeIndex * tabWidthPx
    }
    val pillOffsetPx by animateFloatAsState(
        targetValue = targetPillX,
        animationSpec = if (reduceMotion || dragX >= 0f) snap() else spring(dampingRatio = 0.80f, stiffness = 540f),
        label = "dockPill",
    )
    val pillBg = when {
        natural -> scheme.secondaryContainer
        studioPrism -> if (darkDock) selectedPrismAccent.copy(alpha = .22f) else Color(0xFFECEBFF)
        minimalMono -> scheme.primary.copy(alpha = 0.18f)
        expressive -> scheme.primaryContainer
        else -> scheme.secondaryContainer
    }
    val pillBorder = when {
        natural -> scheme.secondary.copy(alpha = .27f)
        studioPrism -> if (darkDock) selectedPrismAccent.copy(alpha = .48f) else Color(0xFFD9D6FF)
        minimalMono -> scheme.primary.copy(alpha = 0.42f)
        expressive -> scheme.primary.copy(alpha = 0.35f)
        else -> scheme.outlineVariant.copy(alpha = 0.45f)
    }

    val dockHaptics = com.pronotes.app.ui.rememberProHaptics()
    fun select(action: LibraryDockAction) {
        dockHaptics.tap()
        when (action) {
            LibraryDockAction.DOCUMENTS -> onSection(Section.DOCUMENTS)
            LibraryDockAction.PDFS -> onSection(Section.PDFS)
            LibraryDockAction.FAVORITES -> onSection(Section.FAVORITES)
            LibraryDockAction.READER -> onReader?.invoke()
            LibraryDockAction.SEARCH -> onSearch()
            LibraryDockAction.SETTINGS -> onSettings()
        }
    }
    val selectAction by androidx.compose.runtime.rememberUpdatedState<(LibraryDockAction) -> Unit>(::select)

    val dockHasBgImage = com.pronotes.app.ui.hasCraftBackgroundImage("Navigation dock")
    AppSurface(
        modifier = modifier.craftElement("Navigation dock", isContainer = true),
        role = SurfaceRole.Chrome,
        shape = RoundedCornerShape(30.dp),
        containerColor = when {
            dockHasBgImage -> Color.Transparent
            studioPrism -> if (darkDock) Color(0xE6141926) else Color(0xF0FFFFFF)
            minimalMono -> scheme.surfaceContainerLow
            else -> scheme.surfaceContainerHigh
        },
        borderColor = when {
            studioPrism -> null // Use StudioPrism luminous energy border on Chrome surface
            minimalMono -> scheme.outlineVariant
            else -> scheme.outlineVariant.copy(alpha = 0.55f)
        },
        shadowElevation = if (studioPrism) 8.dp else 6.dp,
        contentPadding = PaddingValues(4.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { rowWidthPx = it.width.toFloat() }
                .pointerInput(controls, tabWidthPx, activeIndex) {
                    if (tabWidthPx <= 0f) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragX = (offset.x - tabWidthPx * 0.5f).coerceIn(0f, (rowWidthPx - tabWidthPx).coerceAtLeast(0f))
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val base = if (dragX >= 0f) dragX else activeIndex * tabWidthPx
                            dragX = (base + dragAmount).coerceIn(0f, (rowWidthPx - tabWidthPx).coerceAtLeast(0f))
                        },
                        onDragEnd = {
                            if (dragX >= 0f && tabWidthPx > 0f) {
                                val landed = ((dragX + tabWidthPx * 0.5f) / tabWidthPx).toInt().coerceIn(0, tabCount - 1)
                                dragX = -1f
                                selectAction(controls[landed])
                            } else {
                                dragX = -1f
                            }
                        },
                        onDragCancel = { dragX = -1f },
                    )
                },
        ) {
            if (tabWidthPx > 0f && activeIndex >= 0) {
                val pillWidthDp = with(LocalDensity.current) { tabWidthPx.toDp() }
                val pillHeightDp = tabHeight
                Box(
                    Modifier
                        .offset { IntOffset(pillOffsetPx.roundToInt(), 0) }
                        .width(pillWidthDp)
                        .height(pillHeightDp)
                        .clip(if (expressive) CircleShape else RoundedCornerShape(26.dp))
                        .background(pillBg)
                        .border(1.dp, pillBorder, if (expressive) CircleShape else RoundedCornerShape(26.dp)),
                )
            }
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                for (action in controls) {
                    val (label, icon) = when (action) {
                        LibraryDockAction.DOCUMENTS -> strings.documents to if (selected == action) Icons.Rounded.FolderSpecial else Icons.Rounded.Folder
                        LibraryDockAction.PDFS -> strings.pdfs to Icons.Rounded.PictureAsPdf
                        LibraryDockAction.FAVORITES -> strings.favorites to if (selected == action) Icons.Rounded.Star else Icons.Rounded.StarBorder
                        LibraryDockAction.READER -> "Reader" to Icons.AutoMirrored.Outlined.MenuBook
                        LibraryDockAction.SEARCH -> strings.search to Icons.Rounded.Search
                        LibraryDockAction.SETTINGS -> strings.settings to Icons.Rounded.Settings
                    }
                    DockTab(
                        label = label,
                        icon = icon,
                        selected = action == selected,
                        modifier = Modifier.weight(1f).craftElement(action.title),
                        tabHeight = tabHeight,
                        prismAccent = if (studioPrism || natural) prismAccentFor(action) else null,
                    ) {
                        select(action)
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier,
    tabHeight: Dp,
    prismAccent: Color? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = com.pronotes.app.ui.LocalMaterial3Expressive.current
    val minimalMono = prismAccent == null && com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val tint = when {
        com.pronotes.app.ui.LocalNatural.current && selected -> scheme.onSecondaryContainer
        com.pronotes.app.ui.LocalNatural.current && prismAccent != null -> prismAccent
        selected && prismAccent != null -> if (scheme.background.luminance() > .5f) Color(0xFF4634AD) else prismAccent
        selected && minimalMono -> scheme.primary
        selected && expressive -> scheme.onPrimaryContainer
        selected -> scheme.onSecondaryContainer
        else -> scheme.onSurfaceVariant
    }
    val pillBg = Color.Transparent
    val tabShape = if (expressive) CircleShape else RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .tactilePressScale(interaction, pressedScale = 0.90f)
            .clip(tabShape)
            .background(pillBg)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .heightIn(min = tabHeight)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(if (expressive) 25.dp else 23.dp),
        )
    }
}
private enum class SortBy(val label: String) {
    MODIFIED("Modified · Newest"),
    MODIFIED_OLDEST("Modified · Oldest"),
    CREATED("Created · Newest"),
    CREATED_OLDEST("Created · Oldest"),
    OPENED("Recently opened"),
    NAME("Name · A–Z"),
    NAME_DESC("Name · Z–A"),
    PAGES_DESC("Pages · Most"),
    PAGES_ASC("Pages · Fewest"),
    KIND("Kind · PDFs first"),
    FAVORITES_FIRST("Favorites first"),
}

private fun naturalLibrarySortKey(raw: String): String {
    val s = raw.trim().lowercase()
    if (s.isEmpty()) return ""
    val sb = StringBuilder(s.length + 12)
    var i = 0
    while (i < s.length) {
        val c = s[i]
        if (c in '0'..'9') {
            var j = i
            while (j < s.length && s[j] in '0'..'9') j++
            val num = s.substring(i, j)
            repeat((10 - num.length).coerceAtLeast(0)) { sb.append('0') }
            sb.append(num)
            i = j
        } else {
            sb.append(c)
            i++
        }
    }
    return sb.toString()
}

private fun SortBy.localizedLabel(strings: com.pronotes.app.data.AppStrings): String = when (this) {
    SortBy.MODIFIED -> "${strings.sortDateModified} ↓"
    SortBy.MODIFIED_OLDEST -> "${strings.sortDateModified} ↑"
    SortBy.CREATED -> "${strings.sortDateCreated} ↓"
    SortBy.CREATED_OLDEST -> "${strings.sortDateCreated} ↑"
    SortBy.OPENED -> "Recently opened"
    SortBy.NAME -> "${strings.sortName} A–Z"
    SortBy.NAME_DESC -> "${strings.sortName} Z–A"
    SortBy.PAGES_DESC -> "Most pages"
    SortBy.PAGES_ASC -> "Fewest pages"
    SortBy.KIND -> "PDFs first"
    SortBy.FAVORITES_FIRST -> "Favorites first"
}

private fun SortBy.sectionHeader(): String? = when (this) {
    SortBy.MODIFIED -> "DATE & ACTIVITY"
    SortBy.NAME -> "TITLE"
    SortBy.PAGES_DESC -> "SIZE & TYPE"
    else -> null
}

private fun SortBy.menuIcon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    SortBy.MODIFIED, SortBy.MODIFIED_OLDEST -> Icons.Rounded.AccessTime
    SortBy.CREATED, SortBy.CREATED_OLDEST -> Icons.Rounded.Schedule
    SortBy.OPENED -> Icons.Rounded.History
    SortBy.NAME, SortBy.NAME_DESC -> Icons.Rounded.SortByAlpha
    SortBy.PAGES_DESC, SortBy.PAGES_ASC -> Icons.Rounded.Layers
    SortBy.KIND -> Icons.Rounded.PictureAsPdf
    SortBy.FAVORITES_FIRST -> Icons.Rounded.Star
}

internal sealed interface Entry {
    data class F(val folder: Folder, val count: Int) : Entry
    data class N(val note: NotebookMeta) : Entry
}

@androidx.compose.runtime.Immutable
internal data class LibraryNewBookPrefs(
    val defaultPreset: PagePreset,
    val defaultLandscape: Boolean,
    val defaultPaper: PaperStyle,
    val thumbCovers: Boolean,
    val defaultCoverPage: Boolean,
    val topScrollBlur: Boolean,
    val storageFolderLabel: String = "",
    val handwritingLanguage: String = "en-US",
)

@OptIn(ExperimentalFoundationApi::class, androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun LibraryScreen(
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
    pendingImport: PendingImport?,
    onImportConsumed: () -> Unit,
    onSupport: () -> Unit = {},
    onOpenBookReader: () -> Unit = {},
) {
    val context = LocalContext.current
    val repo = remember { Repository.get(context) }
    val store = remember { SettingsStore.get(context) }
    val newBookPrefs by remember(store) {
        store.select {
            LibraryNewBookPrefs(
                it.defaultPreset,
                it.defaultLandscape,
                it.defaultPaper,
                it.thumbCovers,
                it.defaultCoverPage,
                it.topScrollBlur,
                it.storageFolderLabel,
                it.toolDefaults.handwritingLanguage,
            )
        }
    }.collectAsStateWithLifecycle(
        initialValue = remember(store) {
            store.settings.value.let {
                LibraryNewBookPrefs(
                    it.defaultPreset,
                    it.defaultLandscape,
                    it.defaultPaper,
                    it.thumbCovers,
                    it.defaultCoverPage,
                    it.topScrollBlur,
                    it.storageFolderLabel,
                    it.toolDefaults.handwritingLanguage,
                )
            }
        },
    )
    val libScope = rememberCoroutineScope()
    val pickStorageFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val label = com.pronotes.app.data.StorageFolderSync.friendlyFolderName(uri)
            store.update { it.copy(storageFolderUri = uri.toString(), storageFolderLabel = label) }
            libScope.launch {
                val count = runCatching {
                    com.pronotes.app.data.StorageFolderSync.syncAllNotebooks(context, uri, repo)
                }.getOrDefault(0)
                android.widget.Toast.makeText(
                    context,
                    "Notes storage set to $label ($count synced)",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val lib by repo.library.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current

    var libraryLoaderLabel by remember { mutableStateOf("") }
    var exportPdfTarget by remember { mutableStateOf<NotebookMeta?>(null) }
    val exportPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val note = exportPdfTarget
        exportPdfTarget = null
        if (uri != null && note != null) {
            scope.launch {
                libraryLoaderLabel = "Exporting PDF…"
                val ok = try {
                    runCatching {
                        val pages = repo.loadPages(note.id)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            repo.exportPdf(note.id, pages, out)
                        } ?: error("Cannot open output stream")
                        true
                    }.getOrDefault(false)
                } finally {
                    libraryLoaderLabel = ""
                }
                android.widget.Toast.makeText(
                    context,
                    if (ok) "Exported \"${note.title}.pdf\"" else "Could not export PDF. Please try again.",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun shareNoteAsPdf(note: NotebookMeta) {
        scope.launch {
            libraryLoaderLabel = "Preparing PDF…"
            val sharedFile = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val pages = repo.loadPages(note.id)
                        val safeName = note.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "Notebook" } + ".pdf"
                        val dir = java.io.File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
                        val file = java.io.File(dir, safeName)
                        file.outputStream().use { out -> repo.exportPdf(note.id, pages, out) }
                        file
                    }.getOrNull()
                }
            } finally {
                libraryLoaderLabel = ""
            }
            if (sharedFile == null) {
                android.widget.Toast.makeText(context, "Could not prepare PDF for sharing.", android.widget.Toast.LENGTH_SHORT).show()
                return@launch
            }
            runCatching {
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    context.packageName + ".files",
                    sharedFile,
                )
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    putExtra(android.content.Intent.EXTRA_SUBJECT, note.title)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Share PDF"))
            }.onFailure {
                android.widget.Toast.makeText(context, "No app available to share PDF.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    var section by rememberSaveable { mutableStateOf(Section.DOCUMENTS) }
    var folderId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var sort by rememberSaveable {
        mutableStateOf(
            SortBy.entries.firstOrNull { it.name == store.settings.value.librarySort } ?: SortBy.MODIFIED,
        )
    }
    var listView by rememberSaveable { mutableStateOf(store.settings.value.libraryListView) }
    val shelfTheme by remember(store) {
        store.select { it.libraryShelfTheme }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.libraryShelfTheme })
    val showProgressTracker by remember(store) {
        store.select { it.showProgressTracker }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.showProgressTracker })
    val customShelfCategoriesJson by remember(store) {
        store.select { it.customShelfCategoriesJson }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.customShelfCategoriesJson })
    val customShelfCategories = remember(customShelfCategoriesJson) {
        ShelfCategoryCodec.decode(customShelfCategoriesJson)
    }
    var selectedShelfCategory by rememberSaveable { mutableStateOf("All") }
    var categoryFor by remember { mutableStateOf<NotebookMeta?>(null) }
    var createShelfDialogOpen by remember { mutableStateOf(false) }
    var manageShelvesOpen by remember { mutableStateOf(false) }
    var editingCustomShelf by remember { mutableStateOf<CustomShelfCategory?>(null) }
    var quickAddShelfSection by remember { mutableStateOf<ShelfSectionGroup?>(null) }
    val eggStore = remember(context) { com.pronotes.app.ui.EasterEggStore.get(context) }
    val activeEgg by eggStore.activeOverlay.collectAsStateWithLifecycle()
    val discoveredEggs by eggStore.discovered.collectAsStateWithLifecycle()
    var lastTriggeredSearchSecret by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        val cleanQ = query.trim().lowercase()
        if (cleanQ != lastTriggeredSearchSecret) {
            val hit = com.pronotes.app.ui.EasterEggCatalog.matchSearchSecret(cleanQ)
            if (hit != null) {
                lastTriggeredSearchSecret = cleanQ
                eggStore.trigger(hit)
            } else if (cleanQ.isEmpty()) {
                lastTriggeredSearchSecret = ""
            }
        }
    }
    val libHaptics = com.pronotes.app.ui.rememberProHaptics()
    fun updateSort(next: SortBy) {
        libHaptics.tap()
        sort = next
        store.update { it.copy(librarySort = next.name) }
    }
    fun updateListView(next: Boolean) {
        libHaptics.tap()
        listView = next
        store.update { it.copy(libraryListView = next) }
    }
    fun updateShelfTheme(next: com.pronotes.app.data.LibraryShelfTheme) {
        store.update { it.copy(libraryShelfTheme = next) }
    }
    var wideSidebar by rememberSaveable { mutableStateOf(false) }
    var compactSidebar by rememberSaveable { mutableStateOf(false) }
    var destination by rememberSaveable { mutableStateOf("") }
    if (destination == "Templates") NotebookTemplatesDialog(false, folderId, { destination = "" }, onOpen)
    if (destination == "Books" || destination == "Marketplace") {
        CatalogDialog(destination == "Books", folderId, { destination = "" }, onOpen)
    }
    val searchFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val searchKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var bulkMoveOpen by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var batchBusy by remember { mutableStateOf(false) }
    var selectedDocuments by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmBulkTrash by remember { mutableStateOf<Set<String>?>(null) }
    fun toggleDocument(id: String) {
        if (batchBusy) return
        selectionMode = true
        selectedDocuments = if (id in selectedDocuments) selectedDocuments - id else selectedDocuments + id
    }
    BackHandler(enabled = selectionMode) { selectionMode = false; selectedDocuments = emptySet() }
    LaunchedEffect(section, folderId) { selectionMode = false; selectedDocuments = emptySet() }
    confirmBulkTrash?.let { ids ->
        AppDialog(
            onDismissRequest = { confirmBulkTrash = null },
            title = { Text("Move ${ids.size} documents to Trash?") },
            text = { Text("You can restore them from Trash.") },
            confirmButton = { TextButton(onClick = {
                confirmBulkTrash = null
                scope.launch {
                    try {
                        ids.forEach { repo.deleteNotebook(it) }
                        selectedDocuments = emptySet(); selectionMode = false
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        android.widget.Toast.makeText(context, "Could not move every document to Trash. Please try again.", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }) { Text("Move to Trash") } },
            dismissButton = { TextButton(onClick = { confirmBulkTrash = null }) { Text("Cancel") } },
        )
    }
    var newNotebook by remember { mutableStateOf(false) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    val onboardingComplete by remember(store) { store.select { it.onboardingDone } }
        .collectAsStateWithLifecycle(initialValue = store.settings.value.onboardingDone)
    if (showGuide && onboardingComplete && pendingImport == null) {
        fun closeGuide() {
            store.setPref("library_guide_seen", "yes")
            store.update { it.copy(featureGuideSeen = true) }
            showGuide = false
        }
        com.pronotes.app.ui.FeatureGuideScreen(
            isBeginnerFlow = false,
            onFinish = ::closeGuide,
        )
    }
    var pasteImportOpen by remember { mutableStateOf(false) }
    var folderEdit by remember { mutableStateOf<Folder?>(null) }
    var newFolder by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Entry?>(null) }
    var moving by remember { mutableStateOf<Entry?>(null) }
    var deleting by remember { mutableStateOf<Entry?>(null) }
    var coverFor by remember { mutableStateOf<NotebookMeta?>(null) }
    var forever by remember { mutableStateOf<NotebookMeta?>(null) }
    var supportCard by remember { mutableStateOf(false) }
    var emptyTrash by remember { mutableStateOf(false) }
    var pdfImportProgress by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var pendingShelfImportCategory by remember { mutableStateOf<String?>(null) }

    val askPdfTitle = com.pronotes.app.ui.rememberPdfTitlePrompt()
    val importFilesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val targetShelf = pendingShelfImportCategory
        pendingShelfImportCategory = null
        if (uris.isNotEmpty()) scope.launch {
            try {
                runCatching {
                    repo.importFilesBatch(
                        askTitle = askPdfTitle,
                        uris = uris,
                        folderId = folderId,
                        shelfCategory = targetShelf.orEmpty(),
                    ) { title, page, total ->
                        pdfImportProgress = Triple(title, page, total)
                    }
                }.onSuccess { result ->
                    if (!targetShelf.isNullOrBlank() && result.createdNoteIds.isNotEmpty()) {
                        selectedShelfCategory = targetShelf
                    }
                    when {
                        result.createdNoteIds.size == 1 && result.skippedCount == 0 && result.createdFoldersCount == 0 && targetShelf.isNullOrBlank() ->
                            onOpen(result.createdNoteIds.first())
                        result.createdNoteIds.isNotEmpty() -> {
                            val folderNote = if (result.createdFoldersCount > 0) {
                                " across ${result.createdFoldersCount} folder${if (result.createdFoldersCount == 1) "" else "s"}"
                            } else ""
                            val shelfNote = if (!targetShelf.isNullOrBlank()) " on \"$targetShelf\"" else ""
                            val skippedNote = if (result.skippedCount > 0) " (${result.skippedCount} skipped)" else ""
                            android.widget.Toast.makeText(
                                context,
                                "Imported ${result.createdNoteIds.size} document${if (result.createdNoteIds.size == 1) "" else "s"}$folderNote$shelfNote$skippedNote",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }.onFailure { err ->
                    val errText = err.message.orEmpty()
                    val msg = when {
                        err is SecurityException -> "This file is password-protected or locked."
                        err is OutOfMemoryError -> "File is too large for available memory. Try closing other apps and importing again."
                        errText.contains("ENOSPC", true) || errText.contains("No space", true) ->
                            "Not enough free storage to extract this archive. Free up space and try again."
                        else -> "Could not import file. It may be corrupted or in an unsupported format."
                    }
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                }
            } finally {
                pdfImportProgress = null
            }
        }
    }
    val importPdfFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) scope.launch {
            try {
                runCatching {
                    repo.importPdfFolder(treeUri, folderId) { title, item, total ->
                        pdfImportProgress = Triple(title, item, total)
                    }
                }.onSuccess { result ->
                    if (result.createdNoteIds.isEmpty()) {
                        android.widget.Toast.makeText(context, "No PDFs found in that folder.", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        val skippedNote = if (result.skippedCount > 0) " (${result.skippedCount} skipped)" else ""
                        android.widget.Toast.makeText(
                            context,
                            "Imported ${result.createdNoteIds.size} PDF${if (result.createdNoteIds.size == 1) "" else "s"}$skippedNote",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }.onFailure { err ->
                    val msg = if (err is SecurityException) {
                        "Could not read one or more protected PDFs in that folder."
                    } else {
                        "Could not import PDFs from that folder."
                    }
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                }
            } finally {
                pdfImportProgress = null
            }
        }
    }
    if (destination == "PDF Station") PdfStation(
        close = { destination = "" },
        importFiles = {
            destination = ""
            importFilesLauncher.launch(arrayOf("*/*"))
        },
        importPdfFolder = {
            destination = ""
            importPdfFolderLauncher.launch(null)
        },
    )
    if (pendingImport != null) {
        LaunchedEffect(pendingImport) {
            val importedIds = try {
                runCatching {
                    when {
                        pendingImport.uris.isNotEmpty() -> repo.importFilesBatch(pendingImport.uris, null, askTitle = askPdfTitle) { title, page, total ->
                            pdfImportProgress = Triple(title, page, total)
                        }.createdNoteIds
                        !pendingImport.text.isNullOrBlank() -> listOf(repo.importStructuredText(pendingImport.title ?: "", pendingImport.text, null))
                        else -> emptyList()
                    }
                }.onFailure { err ->
                    val msg = if (err is SecurityException) {
                        "This PDF is password-protected or locked."
                    } else {
                        "Could not import shared file."
                    }
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                }.getOrDefault(emptyList())
            } finally {
                pdfImportProgress = null
            }
            onImportConsumed()
            if (importedIds.size == 1) {
                onOpen(importedIds.first())
            } else if (importedIds.size > 1) {
                android.widget.Toast.makeText(context, "Imported ${importedIds.size} documents", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun dropInto(payload: String, target: String?): Boolean {
        val id = payload.substringAfter(':')
        return when {
            payload.startsWith("notes:") -> {
                if (batchBusy) return false
                val ids = payload.substringAfter(':').split(',').toSet()
                batchBusy = true
                scope.launch {
                    try {
                        lib.notebooks.filter { it.id in ids && it.deletedAt == null }.forEach { repo.moveNotebook(it.id, target) }
                        selectedDocuments = emptySet()
                        selectionMode = false
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        android.widget.Toast.makeText(context, "Could not move every document. Please try again.", android.widget.Toast.LENGTH_LONG).show()
                    } finally { batchBusy = false }
                }
                true
            }
            payload.startsWith("note:") -> {
                scope.launch { repo.moveNotebook(id, target) }
                true
            }
            payload.startsWith("folder:") -> {
                if (id == target) return false
                var p = target
                while (p != null) {
                    if (p == id) return false
                    p = lib.folders.firstOrNull { it.id == p }?.parentId
                }
                scope.launch { repo.moveFolder(id, target) }
                true
            }
            else -> false
        }
    }

    BackHandler(enabled = folderId != null && !selectionMode) { folderId = lib.folders.firstOrNull { it.id == folderId }?.parentId }

    BackHandler(enabled = searching && !selectionMode) {
        searching = false
        query = ""
    }



    var contentMatches by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    LaunchedEffect(query, lib.notebooks.size) {
        val q = query.trim().removePrefix("#")
        if (q.length < 2) {
            contentMatches = emptyMap()
            return@LaunchedEffect
        }
        delay(160)
        contentMatches = runCatching { repo.searchNotebookContent(q) }.getOrDefault(emptyMap())
    }

    val entries: ImmutableList<Entry> = remember(lib, section, folderId, query, sort, contentMatches) {
        val q = query.trim().lowercase().removePrefix("#")
        val live = lib.notebooks.filter { n ->
            val titleMatch = n.title.contains(q, ignoreCase = true)
            val contentMatch = q.isNotEmpty() && contentMatches.containsKey(n.id)
            (if (section == Section.TRASH) n.deletedAt != null else n.deletedAt == null) &&
                (section != Section.FAVORITES || n.favorite) &&
                (titleMatch || contentMatch)
        }
        val notesByFolder = HashMap<String, Int>(lib.folders.size)
        for (n in live) {
            val fid = n.folderId
            if (fid != null) notesByFolder[fid] = (notesByFolder[fid] ?: 0) + 1
        }
        val subfoldersByParent = HashMap<String, Int>(lib.folders.size)
        for (f in lib.folders) {
            val pid = f.parentId
            if (pid != null) subfoldersByParent[pid] = (subfoldersByParent[pid] ?: 0) + 1
        }
        fun folderEntry(f: Folder) = Entry.F(f, (notesByFolder[f.id] ?: 0) + (subfoldersByParent[f.id] ?: 0))
        fun sortNotes(l: List<NotebookMeta>) = when (sort) {
            SortBy.MODIFIED -> l.sortedByDescending { it.modified }
            SortBy.MODIFIED_OLDEST -> l.sortedBy { it.modified }
            SortBy.CREATED -> l.sortedByDescending { it.created }
            SortBy.CREATED_OLDEST -> l.sortedBy { it.created }
            SortBy.OPENED -> l.sortedByDescending { it.opened }
            SortBy.NAME -> l.sortedWith(compareBy<NotebookMeta> { naturalLibrarySortKey(it.title) }.thenByDescending { it.modified })
            SortBy.NAME_DESC -> l.sortedWith(compareByDescending<NotebookMeta> { naturalLibrarySortKey(it.title) }.thenByDescending { it.modified })
            SortBy.PAGES_DESC -> l.sortedWith(compareByDescending<NotebookMeta> { it.pageCount }.thenByDescending { it.modified })
            SortBy.PAGES_ASC -> l.sortedWith(compareBy<NotebookMeta> { it.pageCount }.thenByDescending { it.modified })
            SortBy.KIND -> l.sortedWith(
                compareBy<NotebookMeta> {
                    when {
                        it.fromPdf -> 0
                        !it.isWhiteboard -> 1
                        else -> 2
                    }
                }.thenByDescending { it.modified },
            )
            SortBy.FAVORITES_FIRST -> l.sortedWith(compareByDescending<NotebookMeta> { it.favorite }.thenByDescending { it.modified })
        }
        fun sortFolders(fs: List<Folder>) = when (sort) {
            SortBy.NAME, SortBy.KIND, SortBy.FAVORITES_FIRST -> fs.sortedWith(compareBy { naturalLibrarySortKey(it.name) })
            SortBy.NAME_DESC -> fs.sortedWith(compareByDescending { naturalLibrarySortKey(it.name) })
            SortBy.CREATED -> fs.sortedByDescending { it.created }
            SortBy.CREATED_OLDEST -> fs.sortedBy { it.created }
            SortBy.MODIFIED_OLDEST -> fs.sortedBy { it.modified }
            SortBy.PAGES_DESC -> fs.sortedByDescending { (notesByFolder[it.id] ?: 0) + (subfoldersByParent[it.id] ?: 0) }
            SortBy.PAGES_ASC -> fs.sortedBy { (notesByFolder[it.id] ?: 0) + (subfoldersByParent[it.id] ?: 0) }
            SortBy.MODIFIED, SortBy.OPENED -> fs.sortedByDescending { it.modified }
        }
        when {
            section == Section.TRASH -> live.sortedByDescending { it.deletedAt }.map { Entry.N(it) }
            section == Section.FAVORITES -> sortNotes(live).map { Entry.N(it) }
            section == Section.PDFS -> sortNotes(live.filter { it.fromPdf }).map { Entry.N(it) }
            q.isNotEmpty() -> sortFolders(
                lib.folders.filter { it.name.contains(q, ignoreCase = true) || it.emoji.contains(q) },
            ).map(::folderEntry) + sortNotes(live).map { Entry.N(it) }
            else -> sortFolders(lib.folders.filter { it.parentId == folderId })
                .map(::folderEntry) + sortNotes(live.filter { it.folderId == folderId }).map { Entry.N(it) }
        }.toImmutableList()
    }

    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val showBottomNav = LocalIosBottomNavBarExperimental.current || studioPrism
    val prismHomeMode = section == Section.DOCUMENTS && folderId == null && query.isBlank()
    val totalLiveNotebooks = remember(lib.notebooks) { lib.notebooks.count { it.deletedAt == null } }
    val livePdfBooks = remember(lib.notebooks) { ShelfCategorizer.filterReadingPdfsOnly(lib.notebooks) }
    val recentSpotlightNote = remember(lib.notebooks, prismHomeMode) {
        if (prismHomeMode) lib.notebooks.filter { it.deletedAt == null }.maxByOrNull { it.opened } else null
    }
    val appStrings = com.pronotes.app.data.LocalAppStrings.current
    val currentFolder = lib.folders.firstOrNull { it.id == folderId }
    val title = if (section == Section.DOCUMENTS && currentFolder != null) currentFolder.name else section.localizedLabel(appStrings)

    val drag = remember { DragController() }
    val trashCount = remember(lib.notebooks) { lib.notebooks.count { it.deletedAt != null } }
    var isScrolling by remember { mutableStateOf(false) }
    var scrollToTopSeq by remember { mutableIntStateOf(0) }
    val sidebarOpenState = wideSidebar || compactSidebar
    val sidebarProgress by animateFloatAsState(
        targetValue = if (sidebarOpenState) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 540f),
        label = "sidebarSlide",
    )
    var sidebarDragOffsetPx by remember { mutableFloatStateOf(0f) }
    val sidebarAnimating = sidebarProgress > 0.001f && sidebarProgress < 0.999f
    BackHandler(enabled = sidebarOpenState) {
        wideSidebar = false
        compactSidebar = false
    }
    val anyModalOpen = showGuide || sidebarOpenState || newNotebook || pasteImportOpen ||
        folderEdit != null || newFolder || renaming != null || moving != null || deleting != null ||
        coverFor != null || forever != null || emptyTrash || pendingImport != null ||
        pdfImportProgress != null
    LibraryWorkspace(drag) {
        GlowingWorkspace(documentPaper = section == Section.DOCUMENTS, paused = anyModalOpen || sidebarAnimating, scrolling = { isScrolling }) {
            val wide = maxWidth >= 840.dp
            val sidebar = wideSidebar || compactSidebar
            val closeSidebar = {
                wideSidebar = false
                compactSidebar = false
                sidebarDragOffsetPx = 0f
            }
            val sidebarContent: @Composable () -> Unit = {
                Sidebar(
                    section = section,
                    trashCount = trashCount,
                    onSelect = {
                        section = it
                        folderId = null
                        closeSidebar()
                    },
                    onCollapse = closeSidebar,
                    onSettings = { closeSidebar(); onSettings() },
                    onSupport = { closeSidebar(); onSupport() },
                    onOpenBookReader = { closeSidebar(); onOpenBookReader() },
                    onDropTo = { s, payload ->
                        when (s) {
                            Section.DOCUMENTS -> dropInto(payload, null)
                            Section.TRASH -> if (payload.startsWith("notes:")) {
                                confirmBulkTrash = payload.substringAfter(':').split(',').toSet()
                                true
                            } else if (payload.startsWith("note:")) {
                                val noteId = payload.substringAfter(':')
                                val note = lib.notebooks.firstOrNull { it.id == noteId && it.deletedAt == null }
                                if (note != null) deleting = Entry.N(note)
                                note != null
                            } else false
                            Section.FAVORITES -> if (payload.startsWith("notes:")) {
                                val ids = payload.substringAfter(':').split(',').toSet()
                                scope.launch { lib.notebooks.filter { it.id in ids && !it.favorite }.forEach { repo.toggleFavorite(it.id) } }
                                true
                            } else if (payload.startsWith("note:")) {
                                val nid = payload.substringAfter(':')
                                if (lib.notebooks.firstOrNull { it.id == nid }?.favorite == false) scope.launch { repo.toggleFavorite(nid) }
                                true
                            } else false
                            else -> false
                        }
                    },
                )
            }
            Box(Modifier.fillMaxSize()) {

                val libraryHazeState = if (com.pronotes.app.ui.useScrollEdgeBlur()) remember { HazeState() } else null
                val barScheme = MaterialTheme.colorScheme
                val density = LocalDensity.current
                val scrollStacking = LocalScrollStacking.current && !reduceMotion && !com.pronotes.app.ui.LocalReduceEffects.current
                val topHeaderInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 62.dp
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val listBottomPad = appContentBottomPadding(if (listView && scrollStacking) 128.dp else 82.dp)

                val actions = remember(selectionMode, selectedDocuments, repo) {
                    TileActions(
                        onOpenFolder = { f -> section = Section.DOCUMENTS; query = ""; searching = false; folderId = f.id },
                        onOpenNote = { if (selectionMode) toggleDocument(it.id) else onOpen(it.id) },
                        selectionMode = selectionMode,
                        selectedIds = selectedDocuments,
                        onToggleSelect = { toggleDocument(it) },
                        onRename = { renaming = it },
                        onMove = { moving = it },
                        onDelete = { deleting = it },
                        onEditFolder = { folderEdit = it },
                        onCover = { coverFor = it },
                        onFavorite = { scope.launch { repo.toggleFavorite(it.id) } },
                        onDuplicate = { scope.launch { repo.duplicateNotebook(it.id) } },
                        onExportPdf = { note ->
                            exportPdfTarget = note
                            val safe = note.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "Notebook" }
                            exportPdfLauncher.launch("$safe.pdf")
                        },
                        onSharePdf = { note -> shareNoteAsPdf(note) },
                        onRestore = { scope.launch { repo.restoreNotebook(it.id) } },
                        onDeleteForever = { forever = it },
                        onDrop = { payload, target -> dropInto(payload, target) },
                        onAssignCategory = { categoryFor = it },
                    )
                }

                val guideLabel = stringResource(R.string.library_guide_title)
                val studioPrismCreate = com.pronotes.app.ui.LocalStudioPrismUi.current
                val createItems = remember(appStrings, folderId, newBookPrefs, guideLabel, studioPrismCreate) {
                    buildList {
                        add(AppMenuItem(appStrings.notebook, iconVector = Icons.Rounded.AutoStories) { newNotebook = true })
                        add(
                            AppMenuItem(appStrings.infiniteWhiteboard, iconVector = Icons.Rounded.Gesture) {
                                scope.launch {
                                    val k = PagePreset.UNITS_PER_MM
                                    val p = PagePreset.WHITEBOARD
                                    val id = repo.createNotebook(
                                        "Whiteboard", folderId, 0xFF3D6CF4.toInt(), PaperStyle.DOTTED,
                                        width = p.wMm * k, height = p.hMm * k, isWhiteboard = true,
                                    )
                                    onOpen(id)
                                }
                            },
                        )
                        add(
                            AppMenuItem(appStrings.conceptMapCanvas, iconVector = Icons.Rounded.Hub) {
                                scope.launch {
                                    val k = PagePreset.UNITS_PER_MM
                                    val p = PagePreset.WHITEBOARD
                                    val id = repo.createNotebook(
                                        "Concept Map", folderId, 0xFF9B51E0.toInt(), PaperStyle.DOTTED,
                                        width = p.wMm * k, height = p.hMm * k, isWhiteboard = true,
                                    )
                                    val pages = repo.loadPages(id).toMutableList()
                                    if (pages.isNotEmpty()) {
                                        val first = pages[0]
                                        val root = MindNodeItem(
                                            ItemIds.next(),
                                            first.width / 2f - 130f,
                                            first.height / 2f - 44f,
                                            260f,
                                            88f,
                                            "Central Topic",
                                            null,
                                            0xFF3D6CF4.toInt(),
                                            "pill",
                                        )
                                        pages[0] = first.copy(items = listOf(root))
                                        repo.savePages(id, pages)
                                    }
                                    SettingsStore.get(context).setPref("startTool_$id", Tool.MINDMAP.name)
                                    onOpen(id)
                                }
                            },
                        )
                        add(
                            AppMenuItem(appStrings.quickNote, iconVector = Icons.Rounded.Bolt) {
                                scope.launch {
                                    val k = PagePreset.UNITS_PER_MM
                                    val defaultPreset = newBookPrefs.defaultPreset
                                    val defaultLandscape = newBookPrefs.defaultLandscape
                                    val defaultPaper = newBookPrefs.defaultPaper
                                    var w = defaultPreset.wMm * k
                                    var h = defaultPreset.hMm * k
                                    if (!defaultPreset.isWhiteboard && defaultLandscape != (w > h)) {
                                        val t = w; w = h; h = t
                                    }
                                    onOpen(
                                        repo.createNotebook(
                                            appStrings.quickNote, folderId, CoverColors.random(), defaultPaper,
                                            width = w, height = h, isWhiteboard = defaultPreset.isWhiteboard,
                                        ),
                                    )
                                }
                            },
                        )
                        if (!studioPrismCreate) {
                            add(AppMenuItem("Notebook templates", iconVector = Icons.Rounded.DashboardCustomize) { destination = "Templates" })
                        }
                        add(AppMenuItem("Online books", iconVector = Icons.Rounded.LocalLibrary) { destination = "Books" })
                        add(AppMenuItem("Community marketplace", iconVector = Icons.Rounded.Storefront) { destination = "Marketplace" })
                        add(AppMenuItem("PDF Station", iconVector = Icons.Rounded.PictureAsPdf) { destination = "PDF Station" })
                        add(AppMenuItem(guideLabel, iconVector = Icons.Rounded.Explore) { showGuide = true })
                        add(AppMenuItem(appStrings.folder, iconVector = Icons.Rounded.CreateNewFolder) { newFolder = true })
                        add(
                            AppMenuItem(
                                if (newBookPrefs.storageFolderLabel.isBlank()) "Choose Storage Folder…"
                                else "Storage: ${newBookPrefs.storageFolderLabel}",
                                iconVector = Icons.Rounded.FolderSpecial,
                            ) { pickStorageFolder.launch(null) },
                        )
                        add(
                            AppMenuItem(appStrings.importFiles, iconVector = Icons.Rounded.UploadFile) {
                                importFilesLauncher.launch(arrayOf("*/*"))
                            },
                        )
                        add(
                            AppMenuItem("Import from Flexcil, GoodNotes & apps…", iconVector = Icons.Rounded.Download) {
                                importFilesLauncher.launch(arrayOf("*/*"))
                            },
                        )
                        add(
                            AppMenuItem("Import folder of PDFs…", iconVector = Icons.Rounded.DriveFolderUpload) {
                                importPdfFolderLauncher.launch(null)
                            },
                        )
                        add(AppMenuItem("Paste notes from another app…", iconVector = Icons.Rounded.ContentPasteGo) { pasteImportOpen = true })
                    }
                }
                val sortItems = remember(appStrings, sort) {
                    SortBy.entries.map { s ->
                        AppMenuItem(
                            label = s.localizedLabel(appStrings),
                            selected = sort == s,
                            iconVector = s.menuIcon(),
                            sectionLabel = s.sectionHeader(),
                            dividerBefore = s == SortBy.NAME || s == SortBy.PAGES_DESC,
                        ) { updateSort(s) }
                    }
                }

                // Scrollable header block (glides smoothly beneath the floating nav pills & soft top blur — zero fixed bar)
                val libraryScrollHeader: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (prismHomeMode) {
                            StudioPrismHeroDesk(
                                totalNotebooks = totalLiveNotebooks,
                                totalFolders = lib.folders.size,
                                recentNote = recentSpotlightNote,
                                pdfBooks = livePdfBooks,
                                repo = repo,
                                wide = wide,
                                showProgressTracker = showProgressTracker,
                                onHideProgressTracker = { store.update { it.copy(showProgressTracker = false) } },
                                onOpenRecent = { onOpen(it.id) },
                                onNewFolder = { newFolder = true },
                            )
                            StudioPrismGalleryHeader(
                                title = if (shelfTheme.isBookshelf && !listView) shelfTheme.label else "Library",
                                count = entries.size,
                                sortLabel = sort.localizedLabel(appStrings),
                                sortItems = sortItems,
                                listView = listView,
                                shelfTheme = shelfTheme,
                                onListViewChange = { updateListView(it) },
                                onShelfThemeChange = { updateShelfTheme(it) },
                                selectionMode = selectionMode,
                                selectedCount = selectedDocuments.size,
                                onToggleSelection = {
                                    if (!batchBusy) {
                                        selectionMode = !selectionMode
                                        selectedDocuments = emptySet()
                                    }
                                },
                                showSelect = true,
                            )
                            androidx.compose.animation.AnimatedVisibility(
                                visible = selectionMode,
                                enter = androidx.compose.animation.expandVertically(
                                    animationSpec = com.pronotes.app.ui.ProMotion.snappySpring(com.pronotes.app.ui.LocalReduceMotion.current),
                                ) + androidx.compose.animation.fadeIn(com.pronotes.app.ui.ProMotion.quickTween(com.pronotes.app.ui.LocalReduceMotion.current, 140)),
                                exit = androidx.compose.animation.shrinkVertically(
                                    animationSpec = com.pronotes.app.ui.ProMotion.quickTween(com.pronotes.app.ui.LocalReduceMotion.current, 130),
                                ) + androidx.compose.animation.fadeOut(com.pronotes.app.ui.ProMotion.quickTween(com.pronotes.app.ui.LocalReduceMotion.current, 100)),
                            ) {
                                val darkSel = MaterialTheme.colorScheme.surface.luminance() < 0.45f
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppPill(
                                        selected = false,
                                        tint = com.pronotes.app.ui.StudioPrism.berry(darkSel),
                                        onClick = { if (!batchBusy) selectedDocuments = entries.filterIsInstance<Entry.N>().map { it.note.id }.toSet() },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    ) { Text("Select all", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                                    AppPill(
                                        selected = false,
                                        tint = com.pronotes.app.ui.StudioPrism.sky(darkSel),
                                        onClick = { if (!batchBusy) selectedDocuments = emptySet() },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    ) { Text("Clear", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                                    AppPill(
                                        selected = selectedDocuments.isNotEmpty(),
                                        tint = com.pronotes.app.ui.StudioPrism.mint(darkSel),
                                        onClick = {
                                            if (selectedDocuments.isNotEmpty() && !batchBusy) {
                                                val firstNote = lib.notebooks.firstOrNull { it.id in selectedDocuments }
                                                if (firstNote != null) {
                                                    exportPdfTarget = firstNote
                                                    val safe = firstNote.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "Notebook" }
                                                    exportPdfLauncher.launch("$safe.pdf")
                                                }
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    ) { Text("Export PDF", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                                    AppPill(
                                        selected = selectedDocuments.isNotEmpty(),
                                        tint = com.pronotes.app.ui.StudioPrism.amber(darkSel),
                                        onClick = {
                                            if (selectedDocuments.isNotEmpty() && !batchBusy) {
                                                val ids = selectedDocuments
                                                batchBusy = true
                                                scope.launch {
                                                    try {
                                                        lib.notebooks.filter { it.id in ids && !it.favorite }.forEach { repo.toggleFavorite(it.id) }
                                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                        throw cancelled
                                                    } catch (_: Exception) {
                                                        android.widget.Toast.makeText(context, "Could not update every favorite. Please try again.", android.widget.Toast.LENGTH_LONG).show()
                                                    } finally { batchBusy = false }
                                                }
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    ) { Text("Favorite", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                                    AppPill(
                                        selected = selectedDocuments.isNotEmpty(),
                                        tint = com.pronotes.app.ui.StudioPrism.tangerine(darkSel),
                                        onClick = { if (selectedDocuments.isNotEmpty() && !batchBusy) bulkMoveOpen = true },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    ) { Text("Move", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                                    AppPill(
                                        selected = selectedDocuments.isNotEmpty(),
                                        tint = com.pronotes.app.ui.StudioPrism.coral(darkSel),
                                        onClick = { if (selectedDocuments.isNotEmpty() && !batchBusy) confirmBulkTrash = selectedDocuments.toSet() },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    ) { Text("Trash", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                                }
                            }
                        } else {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val studioPrismHeader = com.pronotes.app.ui.LocalStudioPrismUi.current
                            val headerDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
                            if (folderId != null && section == Section.DOCUMENTS) {
                                var upHot by remember { mutableStateOf(false) }
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .libraryDropTarget(onHover = { upHot = it }) { payload -> dropInto(payload, currentFolder?.parentId) }
                                        .background(
                                            when {
                                                upHot -> ProButtonPalette.ElectricBlue.copy(alpha = 0.22f)
                                                studioPrismHeader -> com.pronotes.app.ui.StudioPrism.berry(headerDark).copy(alpha = if (headerDark) 0.20f else 0.12f)
                                                else -> Color.Transparent
                                            },
                                        ),
                                ) {
                                    IconButton(onClick = { folderId = currentFolder?.parentId }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            "Up",
                                            tint = if (studioPrismHeader) com.pronotes.app.ui.StudioPrism.berry(headerDark) else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                if (studioPrismHeader) Spacer(Modifier.width(8.dp))
                            }
                            val perfMode = com.pronotes.app.ui.LocalPerformanceMode.current
                            val motionStyle = com.pronotes.app.ui.LocalMotionStyle.current
                            val minimalMonoHeader = com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
                            val folderCount = remember(entries) { entries.count { it is Entry.F } }
                            val noteCount = remember(entries) { entries.count { it is Entry.N } }
                            AnimatedContent(
                                targetState = title,
                                transitionSpec = { com.pronotes.app.ui.ProMotion.contentSwap(reduceMotion, perfMode, motionStyle, 0.03f) },
                                label = "title",
                                modifier = Modifier
                                    .weight(1f)
                                    .craftElement("Documents title")
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        scrollToTopSeq++
                                    },
                            ) { t ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    com.pronotes.app.ui.GradientTitle(t, MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold))
                                    if (studioPrismHeader) {
                                        val summaryText = buildList {
                                            if (noteCount > 0) add(if (noteCount == 1) "01 NOTEBOOK" else "${noteCount.toString().padStart(2, '0')} NOTEBOOKS")
                                            if (folderCount > 0) add(if (folderCount == 1) "01 FOLDER" else "${folderCount.toString().padStart(2, '0')} FOLDERS")
                                        }.joinToString(" · ").ifBlank { "READY FOR YOUR NEXT IDEA" }
                                        Text(
                                            text = summaryText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                                fontFeatureSettings = "tnum",
                                                letterSpacing = 0.85.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            if (section == Section.TRASH) {
                                AppPill(
                                    selected = true,
                                    tint = if (minimalMonoHeader) MaterialTheme.colorScheme.error else ProButtonPalette.CoralRose,
                                    onClick = { if (entries.isNotEmpty()) emptyTrash = true },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(appStrings.emptyTrash, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                if (section == Section.DOCUMENTS) {
                                    val folderPillSrc = remember { MutableInteractionSource() }
                                    Row(
                                        modifier = Modifier
                                            .craftElement("New folder")
                                            .tactilePressScale(folderPillSrc, pressedScale = 0.94f)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color(0xFFFF7A18).copy(alpha = if (headerDark) 0.22f else 0.12f),
                                                        Color(0xFFFF3D8B).copy(alpha = if (headerDark) 0.22f else 0.12f),
                                                    ),
                                                ),
                                            )
                                            .border(
                                                width = 1.7.dp,
                                                brush = com.pronotes.app.ui.orangePinkGradientBrush(),
                                                shape = CircleShape,
                                            )
                                            .clickable(interactionSource = folderPillSrc, indication = null) { newFolder = true }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.CreateNewFolder,
                                            appStrings.folder,
                                            Modifier.size(17.dp),
                                            tint = Color(0xFFFF6B2B),
                                        )
                                        if (wide) {
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                if (folderId != null) appStrings.subfolder else appStrings.folder,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                LibraryCreateMenu(
                                    label = appStrings.newAction,
                                    items = createItems,
                                    onLongPress = {
                                        scope.launch {
                                            val k = PagePreset.UNITS_PER_MM
                                            val defaultPreset = newBookPrefs.defaultPreset
                                            val defaultLandscape = newBookPrefs.defaultLandscape
                                            val defaultPaper = newBookPrefs.defaultPaper
                                            var w = defaultPreset.wMm * k
                                            var h = defaultPreset.hMm * k
                                            if (!defaultPreset.isWhiteboard && defaultLandscape != (w > h)) {
                                                val t = w; w = h; h = t
                                            }
                                            val startColor = CoverColors.getOrElse(6) { CoverColors.first() }
                                            val coverSpec = if (newBookPrefs.thumbCovers) "thumb" else "solid:$startColor"
                                            val includeCoverPage = newBookPrefs.defaultCoverPage && coverSpec != "thumb" && !defaultPreset.isWhiteboard
                                            val defaultTitle = if (defaultPreset.isWhiteboard) "Whiteboard" else appStrings.untitledNotebook
                                            val id = repo.createNotebook(
                                                defaultTitle,
                                                folderId,
                                                startColor,
                                                defaultPaper,
                                                coverSpec,
                                                width = w,
                                                height = h,
                                                paperColor = null,
                                                coverPage = includeCoverPage,
                                                isWhiteboard = defaultPreset.isWhiteboard,
                                            )
                                            onOpen(id)
                                        }
                                    },
                                )
                            }

                            Spacer(Modifier.width(8.dp))
                            AppMenuButton(
                                contentPadding = PaddingValues(0.dp),
                                items = sortItems,
                                contentDescription = "Sort notebooks",
                                modifier = Modifier.craftElement("Sort notebooks"),
                                role = SurfaceRole.Control,
                                shape = appPillShape(),
                            ) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(sort.localizedLabel(appStrings), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    Spacer(Modifier.width(2.dp))
                                    Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Spacer(Modifier.width(6.dp))
                            val minimalMonoTools = com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                AppPill(
                                    selected = !listView,
                                    modifier = Modifier.craftElement("Grid view"),
                                    tint = if (minimalMonoTools) MaterialTheme.colorScheme.primary else ProButtonPalette.Emerald,
                                    onClick = { updateListView(false) },
                                    contentPadding = PaddingValues(8.dp),
                                ) {
                                    Icon(Icons.Rounded.GridView, "Grid", Modifier.size(18.dp))
                                }
                                AppPill(
                                    selected = listView,
                                    modifier = Modifier.craftElement("List view"),
                                    tint = if (minimalMonoTools) MaterialTheme.colorScheme.primary else ProButtonPalette.SkyCyan,
                                    onClick = { updateListView(true) },
                                    contentPadding = PaddingValues(8.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ViewList, "List", Modifier.size(18.dp))
                                }
                            }
                        }

                        // Nested Folder Breadcrumb Trail (Documents > Folder > Subfolder)
                        if (section == Section.DOCUMENTS && folderId != null) {
                            val trail = remember(lib.folders, folderId) {
                                val list = ArrayList<Folder>()
                                var cur = folderId
                                var guard = 0
                                while (cur != null && guard < 16) {
                                    val f = lib.folders.firstOrNull { it.id == cur } ?: break
                                    list.add(0, f)
                                    cur = f.parentId
                                    guard++
                                }
                                list
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AppChip(
                                    selected = false,
                                    onClick = { folderId = null },
                                    label = "Documents",
                                    tint = ProButtonPalette.ElectricBlue,
                                )
                                trail.forEachIndexed { idx, f ->
                                    Text("›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    AppChip(
                                        selected = idx == trail.lastIndex,
                                        onClick = { folderId = f.id },
                                        label = "${f.emoji.ifBlank { "📁" }} ${f.name}",
                                        tint = Color(f.color),
                                    )
                                }
                            }
                        }

                        // Compact single utility strip: Storage Folder + Select & batch actions
                        if (section != Section.TRASH) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppChip(
                                    selected = newBookPrefs.storageFolderLabel.isNotBlank(),
                                    onClick = { pickStorageFolder.launch(null) },
                                    label = if (newBookPrefs.storageFolderLabel.isBlank()) "Save Folder…" else "💾 ${newBookPrefs.storageFolderLabel}",
                                    tint = Color(0xFF7C3AED),
                                )
                                AppChip(
                                    selected = selectionMode,
                                    onClick = { if (!batchBusy) { selectionMode = !selectionMode; selectedDocuments = emptySet() } },
                                    label = if (selectionMode) "Done (${selectedDocuments.size})" else "Select",
                                    tint = ProButtonPalette.ElectricBlue,
                                )
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = selectionMode,
                                    enter = androidx.compose.animation.expandHorizontally(
                                        animationSpec = com.pronotes.app.ui.ProMotion.snappySpring(com.pronotes.app.ui.LocalReduceMotion.current),
                                    ) + androidx.compose.animation.fadeIn(com.pronotes.app.ui.ProMotion.quickTween(com.pronotes.app.ui.LocalReduceMotion.current, 140)),
                                    exit = androidx.compose.animation.shrinkHorizontally(
                                        animationSpec = com.pronotes.app.ui.ProMotion.quickTween(com.pronotes.app.ui.LocalReduceMotion.current, 130),
                                    ) + androidx.compose.animation.fadeOut(com.pronotes.app.ui.ProMotion.quickTween(com.pronotes.app.ui.LocalReduceMotion.current, 100)),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TextButton(enabled = !batchBusy, onClick = { selectedDocuments = entries.filterIsInstance<Entry.N>().map { it.note.id }.toSet() }) { Text("Select all") }
                                        TextButton(enabled = !batchBusy, onClick = { selectedDocuments = emptySet() }) { Text("Clear") }
                                        TextButton(enabled = selectedDocuments.isNotEmpty() && !batchBusy, onClick = {
                                            val firstNote = lib.notebooks.firstOrNull { it.id in selectedDocuments }
                                            if (firstNote != null) {
                                                exportPdfTarget = firstNote
                                                val safe = firstNote.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "Notebook" }
                                                exportPdfLauncher.launch("$safe.pdf")
                                            }
                                        }) { Text("Export PDF") }
                                        TextButton(enabled = selectedDocuments.isNotEmpty() && !batchBusy, onClick = {
                                            val ids = selectedDocuments
                                            batchBusy = true
                                            scope.launch {
                                                try {
                                                    lib.notebooks.filter { it.id in ids && !it.favorite }.forEach { repo.toggleFavorite(it.id) }
                                                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                    throw cancelled
                                                } catch (_: Exception) {
                                                    android.widget.Toast.makeText(context, "Could not update every favorite. Please try again.", android.widget.Toast.LENGTH_LONG).show()
                                                } finally { batchBusy = false }
                                            }
                                        }) { Text("Favorite") }
                                        TextButton(enabled = selectedDocuments.isNotEmpty() && !batchBusy, onClick = { bulkMoveOpen = true }) { Text("Move") }
                                        TextButton(enabled = selectedDocuments.isNotEmpty() && !batchBusy, onClick = { confirmBulkTrash = selectedDocuments.toSet() }) { Text("Trash") }
                                    }
                                }
                            }
                        }
                        }

                        val searchReduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
                        AnimatedVisibility(
                            visible = searching,
                            enter = androidx.compose.animation.expandVertically(
                                animationSpec = com.pronotes.app.ui.ProMotion.sheetSpring(searchReduceMotion),
                            ) + androidx.compose.animation.fadeIn(com.pronotes.app.ui.ProMotion.quickTween(searchReduceMotion, 160)),
                            exit = androidx.compose.animation.shrinkVertically(
                                animationSpec = com.pronotes.app.ui.ProMotion.quickTween(searchReduceMotion, 140),
                            ) + androidx.compose.animation.fadeOut(com.pronotes.app.ui.ProMotion.quickTween(searchReduceMotion, 110)),
                        ) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val searchDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (searchDark) 0.92f else 0.98f),
                                    border = BorderStroke(
                                        1.3.dp,
                                        if (studioPrism) com.pronotes.app.ui.StudioPrism.energyBorderBrush(searchDark, 0.62f)
                                        else Brush.horizontalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.outlineVariant,
                                                MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                        ),
                                    ),
                                    shadowElevation = if (searchDark) 2.dp else 5.dp,
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .widthIn(max = 360.dp),
                                ) {
                                    OutlinedTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        placeholder = {
                                            com.pronotes.app.ui.AnimatedGradientSearchPlaceholder("Search notes & text…")
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Search,
                                                null,
                                                modifier = Modifier.size(19.dp),
                                                tint = if (studioPrism) com.pronotes.app.ui.StudioPrism.sky(searchDark) else MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { query = ""; searching = false; searchFocusManager.clearFocus(); searchKeyboard?.hide() },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(Icons.Filled.Close, "Cancel search", modifier = Modifier.size(17.dp))
                                            }
                                        },
                                        shape = CircleShape,
                                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(50.dp),
                                    )
                                }
                                if (contentMatches.isNotEmpty() && query.trim().length >= 2) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        contentMatches.entries.take(5).forEach { (nid, snippet) ->
                                            val noteTitle = lib.notebooks.firstOrNull { it.id == nid }?.title ?: "Note"
                                            AppChip(
                                                selected = false,
                                                onClick = { onOpen(nid) },
                                                label = "$noteTitle · ${snippet.take(28)}",
                                                tint = ProButtonPalette.ElectricBlue,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Pure full-bleed document surface with 120Hz zero-recomposition horizontal section swipe
                val swipeSections = remember { listOf(Section.DOCUMENTS, Section.PDFS, Section.FAVORITES, Section.TRASH) }
                val swipeShiftAnim = remember { androidx.compose.animation.core.Animatable(0f) }
                // Triple(targetSection, goingNext, committed) — read only by the tiny floating badge overlay
                val swipePreviewState = remember { mutableStateOf<Triple<Section, Boolean, Boolean>?>(null) }
                val swipeEnabled = folderId == null && !selectionMode && !sidebarOpenState && drag.payload == null && !anyModalOpen
                val currentSectionIdx = swipeSections.indexOf(section).coerceAtLeast(0)
                val swipeDensity = LocalDensity.current.density
                val swipeCommitPx = 68f * swipeDensity
                val swipeFlingVelocityPx = 380f * swipeDensity
                val latestSectionIdx by androidx.compose.runtime.rememberUpdatedState(currentSectionIdx)
                val latestSwipeEnabled by androidx.compose.runtime.rememberUpdatedState(swipeEnabled)
                val latestWide by androidx.compose.runtime.rememberUpdatedState(wide)
                val latestReduceMotion by androidx.compose.runtime.rememberUpdatedState(reduceMotion)
                val swipeModifier = Modifier.pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    val edgeGuardPx = 28f * swipeDensity
                    val velocityTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Main)
                                .changes.firstOrNull { it.pressed && !it.previousPressed && !it.isConsumed } ?: continue
                            if (!latestSwipeEnabled) continue
                            // Keep left-edge swipe reserved for compact sidebar drawer
                            if (!latestWide && down.position.x < edgeGuardPx) continue
                            val pointerId = down.id
                            val startPos = down.position
                            var trackingHorizontal = false
                            var totalDx = 0f
                            var crossedThreshold = false
                            var committedSwitch = false
                            velocityTracker.resetTracking()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            try {
                                while (true) {
                                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    // Cancel immediately if multi-touch begins so pinch/scroll never locks
                                    if (event.changes.count { it.pressed } > 1) break
                                    if (!change.pressed) {
                                        if (trackingHorizontal) {
                                            val idx = latestSectionIdx
                                            val vx = velocityTracker.calculateVelocity().x
                                            val flickNext = vx <= -swipeFlingVelocityPx && totalDx < -24f * swipeDensity
                                            val flickPrev = vx >= swipeFlingVelocityPx && totalDx > 24f * swipeDensity
                                            if ((totalDx <= -swipeCommitPx || flickNext) && idx < swipeSections.lastIndex) {
                                                committedSwitch = true
                                                libHaptics.tap()
                                                section = swipeSections[idx + 1]
                                                folderId = null
                                                searching = false
                                            } else if ((totalDx >= swipeCommitPx || flickPrev) && idx > 0) {
                                                committedSwitch = true
                                                libHaptics.tap()
                                                section = swipeSections[idx - 1]
                                                folderId = null
                                                searching = false
                                            }
                                        }
                                        break
                                    }
                                    if (change.isConsumed) {
                                        // A child horizontal scroller (e.g. bookshelf row or chip rail) or vertical list claimed this gesture
                                        break
                                    }
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val dx = change.position.x - startPos.x
                                    val dy = change.position.y - startPos.y
                                    if (!trackingHorizontal) {
                                        // Yield immediately to vertical scrolling so scrolling NEVER gets stuck
                                        if (kotlin.math.abs(dy) > slop * 0.72f && kotlin.math.abs(dy) >= kotlin.math.abs(dx) * 0.85f) {
                                            break
                                        }
                                        if (kotlin.math.abs(dx) > slop * 1.45f && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.85f) {
                                            trackingHorizontal = true
                                        }
                                    }
                                    if (trackingHorizontal) {
                                        change.consume()
                                        totalDx = dx
                                        val idx = latestSectionIdx
                                        val canGoLeft = idx < swipeSections.lastIndex
                                        val canGoRight = idx > 0
                                        val resisting = (dx < 0f && !canGoLeft) || (dx > 0f && !canGoRight)
                                        val damp = if (resisting) 0.14f else 0.34f
                                        val targetShift = (dx * damp).coerceIn(-108f * swipeDensity, 108f * swipeDensity)
                                        scope.launch { swipeShiftAnim.snapTo(targetShift) }
                                        val nowCrossed = !resisting && kotlin.math.abs(dx) >= swipeCommitPx
                                        if (nowCrossed && !crossedThreshold) {
                                            crossedThreshold = true
                                            libHaptics.snap()
                                        } else if (!nowCrossed && crossedThreshold) {
                                            crossedThreshold = false
                                        }
                                        val previewTarget = when {
                                            dx < -14f && canGoLeft -> Triple(swipeSections[idx + 1], true, nowCrossed)
                                            dx > 14f && canGoRight -> Triple(swipeSections[idx - 1], false, nowCrossed)
                                            else -> null
                                        }
                                        if (swipePreviewState.value != previewTarget) {
                                            swipePreviewState.value = previewTarget
                                        }
                                    }
                                }
                            } finally {
                                swipePreviewState.value = null
                                if (committedSwitch || latestReduceMotion) {
                                    scope.launch { swipeShiftAnim.snapTo(0f) }
                                } else if (swipeShiftAnim.value != 0f) {
                                    scope.launch {
                                        swipeShiftAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 560f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(Modifier.fillMaxSize().then(swipeModifier)) {
                  val dropFolderId = folderId
                  PdfDropZone(
                      enabled = section == Section.DOCUMENTS && !showGuide && !compactSidebar,
                      busy = pdfImportProgress != null,
                      modifier = Modifier
                          .fillMaxSize()
                          .graphicsLayer { translationX = swipeShiftAnim.value }
                          .then(if (libraryHazeState != null) Modifier.hazeSource(libraryHazeState) else Modifier),
                      onImport = { uris ->
                          val destinationFolder = dropFolderId
                          var failures = 0
                          try {
                              for (uri in uris) {
                                  try {
                                      repo.importFiles(listOf(uri), destinationFolder) { title, page, total ->
                                          pdfImportProgress = Triple(title, page, total)
                                      }
                                  } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                      throw cancelled
                                  } catch (_: Exception) {
                                      failures++
                                  }
                              }
                              if (failures > 0) android.widget.Toast.makeText(
                                  context, "Could not import $failures document(s). Check that they are readable and unlocked.",
                                  android.widget.Toast.LENGTH_LONG,
                              ).show()
                          } finally {
                              pdfImportProgress = null
                          }
                      },
                  ) {
                      if (entries.isEmpty()) {
                          Column(
                              modifier = Modifier
                                  .fillMaxSize()
                                  .verticalScroll(rememberScrollState())
                                  .padding(start = 20.dp, end = 20.dp, top = topHeaderInset, bottom = listBottomPad),
                          ) {
                              libraryScrollHeader()
                              Box(
                                  modifier = Modifier.fillMaxWidth().heightIn(min = 340.dp),
                                  contentAlignment = Alignment.Center,
                              ) {
                                  if (query.isNotBlank()) {
                                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                          Text("No matches", style = MaterialTheme.typography.titleLarge)
                                          TextButton(onClick = { query = "" }) { Text("Clear filters") }
                                      }
                                  } else {
                                      EmptyState(section, inFolder = currentFolder != null, onNew = { newNotebook = true })
                                  }
                              }
                          }
                      } else {
                          val gridPerfMode = com.pronotes.app.ui.LocalPerformanceMode.current
                          val gridMotionStyle = com.pronotes.app.ui.LocalMotionStyle.current
                          val activeViewMode = when {
                              listView -> "list"
                              shelfTheme.isBookshelf && section != Section.TRASH -> "shelf_${shelfTheme.name}"
                              else -> "grid"
                          }
                          AnimatedContent(
                              targetState = Triple(section, folderId, activeViewMode),
                              transitionSpec = {
                                  val fromSec = initialState.first
                                  val toSec = targetState.first
                                  if (fromSec != toSec && !reduceMotion) {
                                      val forward = toSec.ordinal > fromSec.ordinal
                                      val springSpec = spring<androidx.compose.ui.unit.IntOffset>(
                                          dampingRatio = 0.84f,
                                          stiffness = 440f,
                                      )
                                      (slideInHorizontally(springSpec) { w -> if (forward) (w * 0.24f).toInt() else -(w * 0.24f).toInt() } + fadeIn(tween(190))) togetherWith
                                          (slideOutHorizontally(springSpec) { w -> if (forward) -(w * 0.18f).toInt() else (w * 0.18f).toInt() } + fadeOut(tween(150)))
                                  } else {
                                      com.pronotes.app.ui.ProMotion.contentSwap(reduceMotion, gridPerfMode, gridMotionStyle, 0.04f)
                                  }
                              },
                              label = "grid",
                          ) { (_, _, viewMode) ->
                              if (viewMode.startsWith("shelf_")) {
                                  val folderEntries = remember(entries) { entries.filterIsInstance<Entry.F>() }
                                  val noteEntries = remember(entries) { entries.filterIsInstance<Entry.N>().map { it.note } }
                                  val shelfNotes = remember(noteEntries, lib.notebooks, folderId, section, query) {
                                      if (folderId == null && section == Section.DOCUMENTS && query.isBlank()) {
                                          val byId = LinkedHashMap<String, NotebookMeta>()
                                          noteEntries.forEach { byId[it.id] = it }
                                          lib.notebooks.forEach { n ->
                                              if (n.deletedAt == null && n.shelfCategory.isNotBlank() && n.id !in byId) {
                                                  byId[n.id] = n
                                              }
                                          }
                                          byId.values.toList()
                                      } else {
                                          noteEntries
                                      }
                                  }
                                  val allSections = remember(shelfNotes, customShelfCategories) {
                                      ShelfCategorizer.groupLibraryForShelves(shelfNotes, customShelfCategories)
                                  }
                                  val categoryNames = remember(allSections) { listOf("All") + allSections.map { it.categoryName } }
                                  val activeCat = if (selectedShelfCategory in categoryNames) selectedShelfCategory else "All"
                                  val shownSections = remember(allSections, activeCat) {
                                      if (activeCat == "All") allSections else allSections.filter { it.categoryName == activeCat }
                                  }
                                  val paneShelfState = rememberLazyListState()
                                  LaunchedEffect(paneShelfState) {
                                      try {
                                          androidx.compose.runtime.snapshotFlow { paneShelfState.isScrollInProgress }
                                              .collect { isScrolling = it }
                                      } finally {
                                          isScrolling = false
                                      }
                                  }
                                  LaunchedEffect(scrollToTopSeq) {
                                      if (scrollToTopSeq > 0) paneShelfState.animateScrollToItem(0)
                                  }
                                  LazyColumn(
                                      state = paneShelfState,
                                      modifier = Modifier.fillMaxSize(),
                                      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = topHeaderInset, bottom = listBottomPad),
                                      verticalArrangement = Arrangement.spacedBy(16.dp),
                                  ) {
                                      item(key = "lib-header", contentType = "header") {
                                          libraryScrollHeader()
                                      }
                                      item(key = "shelf-categories", contentType = "shelf_cats") {
                                          BookshelfCategoryRail(
                                              sections = allSections,
                                              totalCount = shelfNotes.size,
                                              activeCategory = activeCat,
                                              theme = shelfTheme,
                                              onSelectCategory = { selectedShelfCategory = it },
                                              onCreateCategory = { createShelfDialogOpen = true },
                                              onManageCategories = { manageShelvesOpen = true },
                                          )
                                      }
                                      if (folderEntries.isNotEmpty() && activeCat == "All") {
                                          item(key = "shelf-folders", contentType = "shelf_folders") {
                                              BookshelfFolderRow(
                                                  folders = folderEntries,
                                                  theme = shelfTheme,
                                                  onOpenFolder = actions.onOpenFolder,
                                              )
                                          }
                                      }
                                      items(
                                          shownSections,
                                          key = { "shelf-sec-${it.categoryName}" },
                                          contentType = { "shelf_section" },
                                      ) { sec ->
                                          BookshelfCabinetSection(
                                              section = sec,
                                              theme = shelfTheme,
                                              repo = repo,
                                              savedPageOf = if (showProgressTracker) {
                                                  { id -> if (sec.books.any { it.id == id && it.fromPdf }) store.readerPage(id) else 0 }
                                              } else null,
                                              showReadingProgress = showProgressTracker,
                                              showShelfCharm = sec == shownSections.firstOrNull(),
                                              onShelfCharmEasterEgg = {
                                                  eggStore.trigger(com.pronotes.app.ui.EasterEggCatalog.BOOKSHELF_CHARM_SECRET)
                                              },
                                              onAddBooksToShelf = { quickAddShelfSection = sec },
                                              onImportPdfToShelf = {
                                                  pendingShelfImportCategory = sec.categoryName
                                                  importFilesLauncher.launch(arrayOf("application/pdf", "*/*"))
                                              },
                                              onEditCustomShelf = if (sec.isCustom) {
                                                  {
                                                      editingCustomShelf = customShelfCategories.firstOrNull {
                                                          it.name.equals(sec.categoryName, ignoreCase = true)
                                                      }
                                                  }
                                              } else null,
                                              onDeleteCustomShelf = if (sec.isCustom) {
                                                  {
                                                      store.update { s ->
                                                          s.copy(customShelfCategoriesJson = ShelfCategoryCodec.removeCategory(s.customShelfCategoriesJson, sec.categoryName))
                                                      }
                                                      if (selectedShelfCategory.equals(sec.categoryName, ignoreCase = true)) {
                                                          selectedShelfCategory = "All"
                                                      }
                                                      scope.launch {
                                                          sec.books.filter { it.shelfCategory.equals(sec.categoryName, ignoreCase = true) }.forEach { book ->
                                                              repo.setNotebookCategory(book.id, "")
                                                          }
                                                      }
                                                  }
                                              } else null,
                                              onOpenBook = { note -> actions.onOpenNote(note) },
                                              onLongPressBook = { note -> categoryFor = note },
                                          )
                                      }
                                  }
                              } else if (viewMode == "list") {
                                  val rowGapPx = with(density) { 10.dp.toPx() }
                                  val topStackAnchorOffsetPx = with(density) { 12.dp.toPx() }
                                  val bottomStackInsetPx = with(density) { (navBottom + 96.dp).toPx() }
                                  val peekStepPx = with(density) { 8.5.dp.toPx() }
                                  val paneListState = rememberLazyListState()
                                  LaunchedEffect(paneListState) {
                                      try {
                                          androidx.compose.runtime.snapshotFlow { paneListState.isScrollInProgress }
                                              .collect { isScrolling = it }
                                      } finally {
                                          isScrolling = false
                                      }
                                  }
                                  LaunchedEffect(scrollToTopSeq) {
                                      if (scrollToTopSeq > 0) paneListState.animateScrollToItem(0)
                                  }
                                  LazyColumn(
                                      state = paneListState,
                                      modifier = Modifier.fillMaxSize(),
                                      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topHeaderInset, bottom = listBottomPad),
                                      verticalArrangement = Arrangement.spacedBy(10.dp),
                                  ) {
                                      item(key = "lib-header", contentType = "header") {
                                          libraryScrollHeader()
                                      }
                                      itemsIndexed(
                                          entries,
                                          key = { _, entry -> keyOf(entry) },
                                          contentType = { _, entry -> if (entry is Entry.F) "folder_row" else "note_row" },
                                          ) { stackIndex, e ->
                                          val itemKey = remember(e) { keyOf(e) }
                                          val animMod = (if (reduceMotion) Modifier else Modifier.animateItem())
                                              .then(if (scrollStacking) Modifier else Modifier.scrollRevealItem(itemKey))
                                              .then(if (e is Entry.N) Modifier.sharedCardElement("note-${e.note.id}") else Modifier)
                                          Box(
                                              modifier = animMod
                                                  .fillMaxWidth()
                                                  .verticalLazyStackCard(
                                                      stackIndex = stackIndex,
                                                      listState = paneListState,
                                                      itemKey = itemKey,
                                                      enabled = scrollStacking,
                                                      topAnchorPx = topStackAnchorOffsetPx,
                                                      bottomInsetPx = bottomStackInsetPx,
                                                      itemGapPx = rowGapPx,
                                                      peekStepPx = peekStepPx,
                                                  ),
                                          ) {
                                              ListRow(e, repo, actions)
                                          }
                                      }
                                  }
                              } else {
                                  val gridTopEdgePx = with(density) { 8.dp.toPx() }
                                  val gridBottomInsetPx = with(density) { (navBottom + 44.dp).toPx() }
                                  val paneGridState = rememberLazyGridState()
                                  LaunchedEffect(paneGridState) {
                                      try {
                                          androidx.compose.runtime.snapshotFlow { paneGridState.isScrollInProgress }
                                              .collect { isScrolling = it }
                                      } finally {
                                          isScrolling = false
                                      }
                                  }
                                  LaunchedEffect(scrollToTopSeq) {
                                      if (scrollToTopSeq > 0) paneGridState.animateScrollToItem(0)
                                  }
                                  LazyVerticalGrid(
                                      state = paneGridState,
                                      columns = GridCells.Adaptive(if (studioPrism) 166.dp else 154.dp),
                                      modifier = Modifier.fillMaxSize(),
                                      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topHeaderInset, bottom = listBottomPad),
                                      horizontalArrangement = Arrangement.spacedBy(if (studioPrism) 18.dp else 20.dp),
                                      verticalArrangement = Arrangement.spacedBy(if (studioPrism) 20.dp else 22.dp),
                                  ) {
                                      item(
                                          key = "lib-header",
                                          span = { GridItemSpan(maxLineSpan) },
                                          contentType = "header",
                                      ) {
                                          libraryScrollHeader()
                                      }
                                      gridItemsIndexed(
                                          entries,
                                          key = { _, entry -> keyOf(entry) },
                                          contentType = { _, entry -> if (entry is Entry.F) "folder_tile" else "note_tile" },
                                      ) { tileIndex, e ->
                                          val itemKey = remember(e) { keyOf(e) }
                                          val animMod = Modifier
                                              .then(if (e is Entry.N) Modifier.sharedCardElement("note-${e.note.id}") else Modifier)
                                          Box(
                                              modifier = animMod.gridEdgeDepthCard(
                                                  gridState = paneGridState,
                                                  gridIndex = tileIndex + 1,
                                                  itemKey = itemKey,
                                                  enabled = scrollStacking,
                                                  topEdgePx = gridTopEdgePx,
                                                  bottomInsetPx = gridBottomInsetPx,
                                              ),
                                          ) {
                                              when (e) {
                                                  is Entry.F -> FolderTile(e, actions)
                                                  is Entry.N -> NotebookTile(e.note, repo, actions)
                                              }
                                          }
                                      }
                                  }
                              }
                          }
                      }
                  }

                  // Floating directional swipe preview badge (isolated state read: zero LibraryScreen recomposition on drag)
                  val preview = swipePreviewState.value
                  if (preview != null) {
                      val (swipeTargetSection, swipeGoingNext, committed) = preview
                      val swDark = barScheme.surface.luminance() < 0.45f
                      val swAccent = when (swipeTargetSection) {
                          Section.DOCUMENTS -> com.pronotes.app.ui.StudioPrism.berry(swDark)
                          Section.PDFS -> com.pronotes.app.ui.StudioPrism.tangerine(swDark)
                          Section.FAVORITES -> com.pronotes.app.ui.StudioPrism.amber(swDark)
                          Section.TRASH -> com.pronotes.app.ui.StudioPrism.coral(swDark)
                      }
                      val pillScale by animateFloatAsState(
                          targetValue = if (committed) 1.07f else 0.96f,
                          animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
                          label = "swipePillScale",
                      )
                      Surface(
                          shape = CircleShape,
                          color = if (committed) swAccent else barScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                          border = BorderStroke(1.3.dp, swAccent.copy(alpha = if (committed) 0.95f else 0.55f)),
                          shadowElevation = if (committed) 10.dp else 4.dp,
                          modifier = Modifier
                              .align(if (swipeGoingNext) Alignment.CenterEnd else Alignment.CenterStart)
                              .padding(horizontal = 16.dp)
                              .graphicsLayer {
                                  scaleX = pillScale
                                  scaleY = pillScale
                              },
                      ) {
                          Row(
                              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                              Text(
                                  text = if (swipeGoingNext) "${swipeTargetSection.localizedLabel(appStrings)} →" else "← ${swipeTargetSection.localizedLabel(appStrings)}",
                                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                  color = if (committed) Color.White else swAccent,
                                  maxLines = 1,
                              )
                          }
                      }
                  }

                  // Feather-soft edge blur extending cleanly behind status bar (matching SettingsScreen)
                  com.pronotes.app.ui.SoftEdgeBackdrop(
                      top = true,
                      hazeState = libraryHazeState,
                      scrolling = { isScrolling },
                      surfaceColor = barScheme.surface,
                      extraHeight = 68.dp,
                      modifier = Modifier.align(Alignment.TopCenter),
                  )

                  // Floating translucent navigation bar over soft top blur
                  Row(
                      Modifier
                          .align(Alignment.TopCenter)
                          .fillMaxWidth()
                          .craftElement("Library header", isContainer = true)
                          .statusBarsPadding()
                          .padding(horizontal = 12.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                      com.pronotes.app.ui.WorkbenchButton()
                      AppSurface(
                          role = SurfaceRole.Control,
                          containerColor = barScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                          contentColor = barScheme.onSurface,
                          borderColor = barScheme.outlineVariant.copy(alpha = 0.30f),
                          shape = appPillShape(),
                          contentPadding = PaddingValues(9.dp),
                          onClick = { if (wide) wideSidebar = !wideSidebar else compactSidebar = !compactSidebar },
                          modifier = Modifier.craftElement("Library sidebar"),
                      ) {
                          ProIconView(ProIcon.SIDEBAR, barScheme.onSurface, Modifier.size(18.dp))
                      }
                      Spacer(Modifier.width(6.dp))

                      val tabs by store.tabs.collectAsStateWithLifecycle()
                      val open = remember(tabs, lib.notebooks) {
                          tabs.mapNotNull { id -> lib.notebooks.firstOrNull { it.id == id && it.deletedAt == null } }
                      }
                      Row(
                          Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          verticalAlignment = Alignment.CenterVertically,
                      ) {
                          if (!showBottomNav) com.pronotes.app.ui.craftOrder("Documents tabs", Section.entries) {
                              "${it.label} tab"
                          }.forEach { dest ->
                              val isSel = section == dest
                              AppSurface(
                                  role = SurfaceRole.Control,
                                  containerColor = if (isSel) barScheme.primary.copy(alpha = 0.16f) else barScheme.surfaceContainerHigh.copy(alpha = 0.56f),
                                  contentColor = if (isSel) barScheme.primary else barScheme.onSurfaceVariant,
                                  borderColor = if (isSel) barScheme.primary.copy(alpha = 0.36f) else barScheme.outlineVariant.copy(alpha = 0.22f),
                                  shape = appPillShape(),
                                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                  onClick = { section = dest; folderId = null },
                                  modifier = Modifier.craftElement("${dest.label} tab"),
                              ) {
                                  Text(
                                      dest.localizedLabel(appStrings),
                                      style = MaterialTheme.typography.labelMedium,
                                      color = if (isSel) barScheme.primary else barScheme.onSurfaceVariant,
                                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                      maxLines = 1,
                                  )
                              }
                          }
                          val tabHaptics = com.pronotes.app.ui.rememberProHaptics()
                          open.forEach { n ->
                              AppSurface(
                                  role = SurfaceRole.Control,
                                  containerColor = barScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                  contentColor = barScheme.onSurface,
                                  borderColor = barScheme.outlineVariant.copy(alpha = 0.30f),
                                  shape = RoundedCornerShape(12.dp),
                                  contentPadding = PaddingValues(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                  onClick = { tabHaptics.tap(); onOpen(n.id) },
                                  modifier = Modifier.widthIn(max = 200.dp),
                              ) {
                                  Row(verticalAlignment = Alignment.CenterVertically) {
                                      Text(
                                          n.title,
                                          style = MaterialTheme.typography.labelSmall,
                                          color = barScheme.onSurface,
                                          maxLines = 1,
                                          overflow = TextOverflow.Ellipsis,
                                          modifier = Modifier.weight(1f, fill = false),
                                      )
                                      Spacer(Modifier.width(6.dp))
                                      Box(
                                          Modifier.size(20.dp).clip(CircleShape).clickable { store.closeTab(n.id) },
                                          contentAlignment = Alignment.Center,
                                      ) {
                                          ProIconView(ProIcon.CLOSE, barScheme.onSurfaceVariant, Modifier.size(11.dp))
                                      }
                                  }
                              }
                          }
                      }

                      Spacer(Modifier.width(4.dp))
                      UpdatePill()

                      val minimalMonoTop = com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
                      val topDark = barScheme.surface.luminance() < 0.45f
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                          if (!studioPrism) {
                              AppPill(
                                  tint = if (minimalMonoTop) barScheme.primary else ProButtonPalette.VibrantOrange,
                                  onClick = onOpenBookReader,
                                  modifier = Modifier.craftElement("Open reader"),
                                  contentPadding = PaddingValues(8.dp),
                              ) {
                                  Icon(Icons.AutoMirrored.Outlined.MenuBook, appStrings.readerMode, Modifier.size(18.dp))
                              }
                          }
                          AppPill(
                              selected = searching,
                              modifier = Modifier.craftElement("Library search"),
                              tint = when {
                                  studioPrism -> com.pronotes.app.ui.StudioPrism.berry(topDark)
                                  minimalMonoTop -> barScheme.primary
                                  else -> ProButtonPalette.VibrantOrange
                              },
                              onClick = { searching = !searching; if (!searching) query = "" },
                              contentPadding = PaddingValues(8.dp),
                          ) {
                              ProIconView(
                                  ProIcon.SEARCH,
                                  when {
                                      searching -> androidx.compose.material3.LocalContentColor.current
                                      studioPrism -> com.pronotes.app.ui.StudioPrism.berry(topDark)
                                      minimalMonoTop -> barScheme.primary
                                      else -> ProButtonPalette.VibrantOrange
                                  },
                                  Modifier.size(18.dp),
                              )
                          }
                          if (!showBottomNav) AppPill(
                              tint = if (minimalMonoTop) barScheme.onSurface else ProButtonPalette.MintTeal,
                              onClick = onSettings,
                              contentPadding = PaddingValues(8.dp),
                          ) {
                              ProIconView(ProIcon.SETTINGS, ProButtonPalette.MintTeal, Modifier.size(18.dp))
                          }
                      }
                  }

                  if (showBottomNav && !supportCard && !sidebar) {
                      if (studioPrism) {
                          val dockDark = barScheme.surface.luminance() < 0.45f
                          Row(
                              modifier = Modifier
                                  .align(Alignment.BottomCenter)
                                  .navigationBarsPadding()
                                  .padding(horizontal = 12.dp, vertical = 10.dp)
                                  .widthIn(max = 520.dp)
                                  .fillMaxWidth(),
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(10.dp),
                          ) {
                              LibraryDock(
                                  section = section,
                                  searching = searching,
                                  onSection = { destination ->
                                      section = destination
                                      folderId = null
                                      searching = false
                                      query = ""
                                  },
                                  onSearch = {
                                      searching = !searching
                                      if (!searching) query = ""
                                  },
                                  onReader = onOpenBookReader,
                                  onSettings = onSettings,
                                  modifier = Modifier.weight(1f),
                              )
                              val sunny = com.pronotes.app.ui.LocalNatural.current
                              val buttonShape = RoundedCornerShape(21.dp)
                              val buttonColors = when {
                                  sunny -> listOf(Color(0xFFFFEE91), Color(0xFFFFCB27))
                                  dockDark -> listOf(Color(0xFFAA9CFF), Color(0xFF7FADFF))
                                  else -> listOf(Color(0xFF5244CF), Color(0xFF2848BA))
                              }
                              AppMenuButton(
                                  items = createItems,
                                  contentDescription = appStrings.newAction,
                                  role = SurfaceRole.Control,
                                  shape = buttonShape,
                                  containerColor = Color.Transparent,
                                  contentPadding = PaddingValues(0.dp),
                                  modifier = Modifier.size(56.dp).shadow(
                                      if (com.pronotes.app.ui.LocalReduceEffects.current) 0.dp else 9.dp,
                                      buttonShape, ambientColor = buttonColors.last(), spotColor = buttonColors.last(),
                                  ),
                              ) {
                                  Canvas(Modifier.size(56.dp).clip(buttonShape)
                                      .background(Brush.linearGradient(buttonColors))
                                      .border(1.dp, Color.White.copy(alpha = .4f), buttonShape)) {
                                      val ink = if (sunny || dockDark) Color(0xFF172039) else Color.White
                                      val arm = 11.dp.toPx()
                                      val cap = androidx.compose.ui.graphics.StrokeCap.Round
                                      drawLine(ink, center - Offset(arm, 0f), center + Offset(arm, 0f), 4.dp.toPx(), cap)
                                      drawLine(ink, center - Offset(0f, arm), center + Offset(0f, arm), 4.dp.toPx(), cap)
                                  }
                              }
                          }
                      } else {
                          LibraryDock(
                              section = section,
                              searching = searching,
                              onSection = { destination ->
                                  section = destination
                                  folderId = null
                                  searching = false
                                  query = ""
                              },
                              onSearch = {
                                  searching = !searching
                                  if (!searching) query = ""
                              },
                              onReader = onOpenBookReader,
                              onSettings = onSettings,
                              modifier = Modifier.align(Alignment.BottomCenter)
                                  .navigationBarsPadding()
                                  .padding(horizontal = 12.dp, vertical = 8.dp)
                                  .widthIn(max = 460.dp)
                                  .fillMaxWidth(),
                          )
                      }
                  }
                  if (supportCard) {
                      Box(
                          Modifier
                              .align(Alignment.BottomCenter)
                              .navigationBarsPadding()
                              .padding(20.dp)
                              .widthIn(max = 520.dp),
                      ) {
                          AppCard(
                              hero = true,
                              shape = appCardShape(),
                              contentPadding = PaddingValues(18.dp),
                          ) {
                              Row(verticalAlignment = Alignment.CenterVertically) {
                                  ProIconView(ProIcon.HEART, ProButtonPalette.MagentaPink, Modifier.size(26.dp))
                                  Spacer(Modifier.width(14.dp))
                                  Column(Modifier.weight(1f)) {
                                      Text("Enjoying Pro Notes?", style = MaterialTheme.typography.titleMedium)
                                      Text("Made with care. A small tip helps keep development going.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                  }
                                  TextButton(onClick = { supportCard = false }) { Text("Not now") }
                                  Button(
                                      onClick = { supportCard = false; onSupport() },
                                      shape = CircleShape,
                                      colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.MagentaPink, contentColor = Color.White),
                                  ) { Text("Support") }
                              }
                          }
                      }
                  }
                }

                // 120Hz GPU-accelerated in-window sliding sidebar drawer (zero relayout, zero Dialog window jank)
                if (sidebarProgress > 0.001f) {
                    val drawerWidthPx = with(density) { 264.dp.toPx() }
                    val scrimMaxAlpha = if (wide) 0.24f else 0.42f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val dragRatio = (1f + sidebarDragOffsetPx / drawerWidthPx).coerceIn(0f, 1f)
                                alpha = (sidebarProgress * dragRatio).coerceIn(0f, 1f)
                            }
                            .background(Color.Black.copy(alpha = scrimMaxAlpha))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = closeSidebar,
                            ),
                    )
                    val dragState = rememberDraggableState { delta ->
                        sidebarDragOffsetPx = (sidebarDragOffsetPx + delta).coerceIn(-drawerWidthPx, 0f)
                    }
                    val drawerDark = barScheme.surface.luminance() < 0.4f
                    val drawerBg = barScheme.surface
                    val drawerBorderAlpha = if (drawerDark) 0.36f else 0.28f
                    Surface(
                        shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                        color = drawerBg,
                        border = BorderStroke(
                            1.dp,
                            barScheme.outlineVariant.copy(alpha = drawerBorderAlpha),
                        ),
                        shadowElevation = if (com.pronotes.app.ui.LocalReduceEffects.current) 0.dp else 18.dp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(264.dp)
                            .graphicsLayer {
                                translationX = (sidebarProgress - 1f) * drawerWidthPx + sidebarDragOffsetPx
                            }
                            .draggable(
                                state = dragState,
                                orientation = Orientation.Horizontal,
                                onDragStopped = { velocity ->
                                    if (velocity < -600f || sidebarDragOffsetPx < -drawerWidthPx * 0.28f) {
                                        closeSidebar()
                                    } else {
                                        sidebarDragOffsetPx = 0f
                                    }
                                },
                            ),
                    ) {
                        sidebarContent()
                    }
                }
            }

            drag.payload?.let { p ->
                AppSurface(
                    role = SurfaceRole.Control,
                    containerColor = ProButtonPalette.ElectricBlue,
                    contentColor = Color.White,
                    shape = appPillShape(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .offset {
                            IntOffset((drag.position.x - 70.dp.toPx()).toInt(), (drag.position.y - 80.dp.toPx()).toInt())
                        },
                ) {
                    Text(
                        drag.label.ifBlank { if (p.startsWith("folder")) "Folder" else "Notebook" },
                        Modifier.widthIn(max = 220.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }

            val importLabel = pdfImportProgress?.let { (docTitle, page, total) ->
                if (total > 0) "Importing $docTitle ($page/$total)…" else "Importing $docTitle…"
            }.orEmpty()
            val effectiveLibraryLoader = when {
                importLabel.isNotBlank() -> importLabel
                pendingImport != null -> "Importing document…"
                libraryLoaderLabel.isNotBlank() -> libraryLoaderLabel
                batchBusy -> "Updating notebooks…"
                else -> ""
            }
            val hasVisibleBottomDock = showBottomNav && !supportCard && !sidebar
            com.pronotes.app.ui.BottomGeometricLoaderOverlay(
                visible = effectiveLibraryLoader.isNotBlank(),
                label = effectiveLibraryLoader.ifBlank { "Loading…" },
                bottomPadding = if (hasVisibleBottomDock) 92.dp else 24.dp,
            )

            categoryFor?.let { targetNote ->
                AssignShelfCategoryDialog(
                    bookTitle = targetNote.title,
                    currentCategory = targetNote.shelfCategory,
                    customCategories = customShelfCategories,
                    onDismiss = { categoryFor = null },
                    onSave = { nextCat ->
                        categoryFor = null
                        val cleaned = nextCat.trim()
                        if (cleaned.isNotEmpty() && ShelfCategorizer.PRESET_CATEGORIES.none { it.equals(cleaned, ignoreCase = true) }) {
                            store.update { s ->
                                s.copy(customShelfCategoriesJson = ShelfCategoryCodec.addCategory(s.customShelfCategoriesJson, cleaned))
                            }
                        }
                        scope.launch { repo.setNotebookCategory(targetNote.id, cleaned) }
                    },
                )
            }

            if (createShelfDialogOpen) {
                val allLiveNotes = remember(lib.notebooks) { lib.notebooks.filter { it.deletedAt == null } }
                CreateShelfCategoryDialog(
                    theme = shelfTheme,
                    availableBooks = allLiveNotes,
                    onDismiss = { createShelfDialogOpen = false },
                    onCreate = { newName, accentArgb, chosenIds ->
                        createShelfDialogOpen = false
                        store.update { s ->
                            s.copy(customShelfCategoriesJson = ShelfCategoryCodec.addCategory(s.customShelfCategoriesJson, newName, accentArgb))
                        }
                        selectedShelfCategory = newName
                        if (chosenIds.isNotEmpty()) {
                            scope.launch {
                                repo.setNotebooksCategory(chosenIds, newName)
                            }
                        }
                    },
                )
            }

            editingCustomShelf?.let { targetCat ->
                val allLiveNotes = remember(lib.notebooks) { lib.notebooks.filter { it.deletedAt == null } }
                CreateShelfCategoryDialog(
                    theme = shelfTheme,
                    availableBooks = allLiveNotes,
                    initialName = targetCat.name,
                    initialAccentArgb = targetCat.accentArgb,
                    isEditing = true,
                    onDismiss = { editingCustomShelf = null },
                    onCreate = { updatedName, updatedAccent, _ ->
                        editingCustomShelf = null
                        store.update { s ->
                            s.copy(
                                customShelfCategoriesJson = ShelfCategoryCodec.renameCategory(
                                    s.customShelfCategoriesJson,
                                    targetCat.name,
                                    updatedName,
                                    updatedAccent,
                                ),
                            )
                        }
                        if (selectedShelfCategory.equals(targetCat.name, ignoreCase = true)) {
                            selectedShelfCategory = updatedName
                        }
                        if (!targetCat.name.equals(updatedName, ignoreCase = true)) {
                            scope.launch {
                                val matchingIds = allLiveNotes
                                    .filter { it.shelfCategory.equals(targetCat.name, ignoreCase = true) }
                                    .map { it.id }
                                    .toSet()
                                repo.setNotebooksCategory(matchingIds, updatedName)
                            }
                        }
                    },
                )
            }

            quickAddShelfSection?.let { targetSec ->
                val allLiveNotes = remember(lib.notebooks) { lib.notebooks.filter { it.deletedAt == null } }
                QuickAddBooksToShelfDialog(
                    shelfName = targetSec.categoryName,
                    accentColor = targetSec.accentColor,
                    availableBooks = allLiveNotes,
                    currentShelfBookIds = targetSec.books.map { it.id }.toSet(),
                    onImportPdfToShelf = {
                        quickAddShelfSection = null
                        pendingShelfImportCategory = targetSec.categoryName
                        importFilesLauncher.launch(arrayOf("application/pdf", "*/*"))
                    },
                    onDismiss = { quickAddShelfSection = null },
                    onApply = { toAssign, toClear ->
                        quickAddShelfSection = null
                        scope.launch {
                            repo.updateShelfAssignments(toAssign, toClear, targetSec.categoryName)
                        }
                    },
                )
            }

            if (manageShelvesOpen) {
                val allLiveNotes = remember(lib.notebooks) { lib.notebooks.filter { it.deletedAt == null } }
                val managedSections = remember(allLiveNotes, customShelfCategories) {
                    ShelfCategorizer.groupLibraryForShelves(allLiveNotes, customShelfCategories)
                }
                ManageShelvesDialog(
                    customCategories = customShelfCategories,
                    sections = managedSections,
                    onCreateShelf = {
                        manageShelvesOpen = false
                        createShelfDialogOpen = true
                    },
                    onEditShelf = { cat ->
                        manageShelvesOpen = false
                        editingCustomShelf = cat
                    },
                    onMoveCustomShelf = { name, delta ->
                        store.update { s ->
                            s.copy(customShelfCategoriesJson = ShelfCategoryCodec.moveCategory(s.customShelfCategoriesJson, name, delta))
                        }
                    },
                    onDeleteCustomShelf = { name ->
                        store.update { s ->
                            s.copy(customShelfCategoriesJson = ShelfCategoryCodec.removeCategory(s.customShelfCategoriesJson, name))
                        }
                        if (selectedShelfCategory.equals(name, ignoreCase = true)) {
                            selectedShelfCategory = "All"
                        }
                        scope.launch {
                            val toClear = allLiveNotes
                                .filter { it.shelfCategory.equals(name, ignoreCase = true) }
                                .map { it.id }
                                .toSet()
                            if (toClear.isNotEmpty()) repo.setNotebooksCategory(toClear, "")
                        }
                    },
                    onAssignBooksToShelf = { sec ->
                        manageShelvesOpen = false
                        quickAddShelfSection = sec
                    },
                    onResetCategoryOverrides = { catName ->
                        scope.launch {
                            val toClear = allLiveNotes
                                .filter { it.shelfCategory.equals(catName, ignoreCase = true) }
                                .map { it.id }
                                .toSet()
                            if (toClear.isNotEmpty()) repo.setNotebooksCategory(toClear, "")
                        }
                    },
                    onDismiss = { manageShelvesOpen = false },
                )
            }

            com.pronotes.app.ui.EasterEggCelebrationOverlay(
                egg = activeEgg,
                discoveredCount = discoveredEggs.size,
                onDismiss = { eggStore.dismiss() },
            )

            // In-window Notebook Creator overlay (instant 120Hz GPU opening, zero Dialog window stall)
            if (newNotebook) {
                NewNotebookDialog(newBookPrefs, onDismiss = { newNotebook = false }) { b ->
                    newNotebook = false
                    b.languageTag?.takeIf { it.isNotBlank() && it != newBookPrefs.handwritingLanguage }?.let { lang ->
                        store.update { it.copy(toolDefaults = it.toolDefaults.copy(handwritingLanguage = lang)) }
                    }
                    scope.launch {
                        libraryLoaderLabel = "Creating notebook…"
                        try {
                            val usePhotoPage = b.photo != null && b.coverPage
                            val id = repo.createNotebook(
                                b.name, folderId, b.coverColor, b.paper, b.cover,
                                width = b.width, height = b.height, paperColor = b.paperColor, coverPage = b.coverPage,
                                isWhiteboard = b.isWhiteboard,
                            )
                            if (b.photo != null) {
                                runCatching { repo.saveCoverImage(id, b.photo) }
                                    .onSuccess { spec ->
                                        if (!usePhotoPage || !repo.setCoverPage(id, spec)) repo.setCover(id, spec)
                                    }
                                    .onFailure {
                                        android.widget.Toast.makeText(context, "Could not read cover photo. Using default cover.", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                            }
                            onOpen(id)
                        } finally {
                            libraryLoaderLabel = ""
                        }
                    }
                }
            }
        }
    }

    if (pasteImportOpen) {
        var importTitle by remember { mutableStateOf("") }
        var importBody by remember { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { pasteImportOpen = false },
            title = { Text("Import notes from another app") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste Markdown, HTML, CSV, or plain notes. Headings, checklists, bullets, and callouts are formatted across pages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importTitle,
                        onValueChange = { importTitle = it },
                        singleLine = true,
                        label = { Text("Notebook title (optional)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = importBody,
                        onValueChange = { importBody = it },
                        minLines = 5,
                        maxLines = 9,
                        label = { Text("Note content") },
                        placeholder = { Text("# Lecture 1\n- Key idea\n- [ ] Action item\n> Callout summary") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = importBody.isNotBlank(),
                    onClick = {
                        val t = importTitle
                        val b = importBody
                        pasteImportOpen = false
                        scope.launch {
                            libraryLoaderLabel = "Importing notes…"
                            try {
                                onOpen(repo.importStructuredText(t, b, folderId))
                            } finally {
                                libraryLoaderLabel = ""
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.ElectricBlue, contentColor = Color.White),
                ) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { pasteImportOpen = false }) { Text("Cancel") } },
        )
    }


    if (newFolder) FolderDialog(null, onDismiss = { newFolder = false }) { name, color, tag ->
        newFolder = false
        scope.launch { repo.createFolder(name, folderId, color, tag) }
    }
    folderEdit?.let { f ->
        FolderDialog(f, onDismiss = { folderEdit = null }) { name, color, tag ->
            folderEdit = null
            scope.launch { repo.updateFolder(f.id, name, color, tag) }
        }
    }

    forever?.let { n ->
        AppDialog(
            onDismissRequest = { forever = null },
            title = { Text("Delete \"${n.title}\" forever?") },
            text = { Text("This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { forever = null; scope.launch { repo.deleteForever(n.id) } }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { forever = null }) { Text("Cancel") } },
        )
    }
    if (emptyTrash) {
        AppDialog(
            onDismissRequest = { emptyTrash = false },
            title = { Text("Empty trash?") },
            text = { Text("All notebooks in Trash will be deleted forever.") },
            confirmButton = {
                TextButton(onClick = { emptyTrash = false; scope.launch { repo.emptyTrash() } }) {
                    Text("Empty", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { emptyTrash = false }) { Text("Cancel") } },
        )
    }

    coverFor?.let { n ->
        CoverDialog(n.coverSpec, onDismiss = { coverFor = null }) { spec, photo ->
            coverFor = null
            scope.launch {
                libraryLoaderLabel = "Updating cover…"
                try {
                    val s = if (photo != null) {
                        runCatching { repo.saveCoverImage(n.id, photo) }
                            .onFailure {
                                android.widget.Toast.makeText(context, "Could not read cover photo.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                            .getOrNull() ?: return@launch
                    } else spec
                    if (s == "thumb" || !repo.setCoverPage(n.id, s)) repo.setCover(n.id, s)
                } finally {
                    libraryLoaderLabel = ""
                }
            }
        }
    }

    renaming?.let { e ->
        val initial = if (e is Entry.F) e.folder.name else (e as Entry.N).note.title
        NameDialog("Rename", initial, onDismiss = { renaming = null }) { name ->
            renaming = null
            scope.launch { if (e is Entry.F) repo.renameFolder(e.folder.id, name) else repo.renameNotebook((e as Entry.N).note.id, name) }
        }
    }

    if (bulkMoveOpen) {
        AppDialog(
            onDismissRequest = { bulkMoveOpen = false },
            title = { Text("Move "+selectedDocuments.size+" documents") },
            confirmButton = { TextButton(onClick = { bulkMoveOpen = false }) { Text("Cancel") } },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item(key = "root-documents") { MoveRow("Documents", null) { bulkMoveOpen = false; dropInto("notes:"+selectedDocuments.joinToString(","), null) } }
                    items(lib.folders, key = { it.id }) { folder ->
                        MoveRow(folder.name, folder) { bulkMoveOpen = false; dropInto("notes:"+selectedDocuments.joinToString(","), folder.id) }
                    }
                }
            },
        )
    }

    moving?.let { e ->
        val selfId = (e as? Entry.F)?.folder?.id
        AppDialog(
            onDismissRequest = { moving = null },
            confirmButton = { TextButton(onClick = { moving = null }) { Text("Cancel") } },
            title = { Text("Move to") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item(key = "root-documents") {
                        MoveRow("Documents", null) {
                            moving = null
                            scope.launch { if (e is Entry.F) repo.moveFolder(e.folder.id, null) else repo.moveNotebook((e as Entry.N).note.id, null) }
                        }
                    }
                    items(lib.folders.filter { it.id != selfId }, key = { it.id }) { f ->
                        MoveRow(f.name, f) {
                            moving = null
                            scope.launch { if (e is Entry.F) repo.moveFolder(e.folder.id, f.id) else repo.moveNotebook((e as Entry.N).note.id, f.id) }
                        }
                    }
                }
            },
        )
    }

    deleting?.let { e ->
        val name = if (e is Entry.F) e.folder.name else (e as Entry.N).note.title
        AppDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"$name\"?") },
            text = {
                Text(
                    if (e is Entry.F) "The folder will be deleted. Notebooks inside it move to Trash."
                    else "The notebook moves to Trash. You can restore it for 30 days.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    scope.launch { if (e is Entry.F) repo.deleteFolder(e.folder.id) else repo.deleteNotebook((e as Entry.N).note.id) }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }



}

// PdfImportLoaderOverlay & PdfSkeletonPreviewBox extracted to LibraryDialogs.kt

private fun keyOf(e: Entry) = if (e is Entry.F) "f" + e.folder.id else "n" + (e as Entry.N).note.id

internal class TileActions(
    val onOpenFolder: (Folder) -> Unit,
    val onOpenNote: (NotebookMeta) -> Unit,
    val selectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val onToggleSelect: (String) -> Unit = {},
    val onRename: (Entry) -> Unit,
    val onMove: (Entry) -> Unit,
    val onDelete: (Entry) -> Unit,
    val onEditFolder: (Folder) -> Unit,
    val onCover: (NotebookMeta) -> Unit,
    val onFavorite: (NotebookMeta) -> Unit,
    val onDuplicate: (NotebookMeta) -> Unit,
    val onExportPdf: (NotebookMeta) -> Unit,
    val onSharePdf: (NotebookMeta) -> Unit,
    val onRestore: (NotebookMeta) -> Unit,
    val onDeleteForever: (NotebookMeta) -> Unit,
    val onDrop: (String, String?) -> Boolean,
    val onAssignCategory: (NotebookMeta) -> Unit = {},
)

@Composable
private fun Sidebar(
    section: Section,
    trashCount: Int,
    onSelect: (Section) -> Unit,
    onCollapse: () -> Unit,
    onSettings: () -> Unit,
    onSupport: () -> Unit,
    onOpenBookReader: () -> Unit,
    onDropTo: (Section, String) -> Boolean,
) {
    val context = LocalContext.current
    val strings = com.pronotes.app.data.LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val sidebarBg = MaterialTheme.colorScheme.surface
    val activePillBg = MaterialTheme.colorScheme.primaryContainer
    val activeIconTint = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        Modifier
            .fillMaxSize()
            .background(sidebarBg),
    ) {
        Column(
            Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onCollapse) {
                    Icon(Icons.Rounded.ChevronLeft, "Hide sidebar")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, bottom = 20.dp)) {
                androidx.compose.foundation.Image(
                    painterResource(R.drawable.quill),
                    null,
                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Pro Notes",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }

            Section.entries.forEach { s ->
                if (s == Section.TRASH) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    )
                }
                val sel = s == section
                var hot by remember { mutableStateOf(false) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .libraryDropTarget(onHover = { hot = it }) { payload -> onDropTo(s, payload) }
                        .background(
                            when {
                                hot -> ProButtonPalette.ElectricBlue.copy(alpha = 0.24f)
                                sel -> activePillBg
                                else -> Color.Transparent
                            },
                        )
                        .clickable { onSelect(s) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        when (s) {
                            Section.DOCUMENTS -> Icons.Rounded.Folder
                            Section.PDFS -> Icons.Rounded.PictureAsPdf
                            Section.FAVORITES -> Icons.Rounded.StarBorder
                            Section.TRASH -> Icons.Rounded.Delete
                        },
                        null,
                        tint = if (sel) activeIconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        s.localizedLabel(strings),
                        color = if (sel) Color.White.takeIf { dark } ?: MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                    if (s == Section.TRASH && trashCount > 0) {
                        Text("$trashCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(2.dp))
            }


            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenBookReader)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = ProButtonPalette.VibrantOrange)
                Spacer(Modifier.width(12.dp))
                Text(strings.readerMode, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(12.dp))
            if (Support.enabled) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSupport)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProIconView(ProIcon.HEART, ProButtonPalette.MagentaPink, Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Support Pro Notes")
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSettings)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Settings, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(strings.settings)
            }
        }
    }
}

@Composable
private fun EmptyState(section: Section, inFolder: Boolean, onNew: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val natural = com.pronotes.app.ui.LocalNatural.current
        if (section != Section.DOCUMENTS || inFolder || !com.pronotes.app.ui.LocalStudioPrismUi.current) {
            com.pronotes.app.ui.Sprout(68.dp)
            Spacer(Modifier.height(12.dp))
        }
        Text(
            when (section) {
                Section.FAVORITES -> "No favorites yet"
                Section.PDFS -> "No PDFs yet"
                Section.TRASH -> "Trash is empty"
                else -> if (inFolder) "This folder is empty" else "Your library is empty"
            },
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        if (section == Section.FAVORITES || section == Section.PDFS) {
            Text(
                if (section == Section.FAVORITES) "Star a notebook to find it here." else "Import a PDF or note archive to find it here.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (section == Section.TRASH) {
            Text("Deleted notebooks stay here for 30 days.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text("Create a notebook or import a PDF to start.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            val minimalMonoEmpty = com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
            val studioPrismEmpty = com.pronotes.app.ui.LocalStudioPrismUi.current
            val emptyDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            Button(
                onClick = onNew,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        natural -> com.pronotes.app.ui.NaturalPalette.sunshine
                        studioPrismEmpty -> com.pronotes.app.ui.StudioPrism.orangeFabContainer(emptyDark)
                        minimalMonoEmpty -> MaterialTheme.colorScheme.primary
                        else -> ProButtonPalette.ElectricBlue
                    },
                    contentColor = if (natural) com.pronotes.app.ui.NaturalPalette.ink else if (minimalMonoEmpty && !studioPrismEmpty) MaterialTheme.colorScheme.onPrimary else Color.White,
                ),
            ) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("New notebook")
            }
        }
    }
}

/** True when a folder tag is a compact emoji/symbol (<=2 glyphs, not a multi-letter word like "Study"). */
internal fun isSymbolFolderBadge(tag: String): Boolean {
    val trimmed = tag.trim()
    if (trimmed.isEmpty()) return false
    if (trimmed.length == 1) return true
    return trimmed.none { it.isLetter() } && trimmed.codePointCount(0, trimmed.length) <= 2
}

@Composable
fun FolderArt(color: Int, tag: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val c = Color(color)
        val shadow = androidx.compose.ui.graphics.lerp(c, Color.Black, .22f)
        val highlight = androidx.compose.ui.graphics.lerp(c, Color.White, .45f)
        val unlabelled = tag.isBlank()
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val radius = CornerRadius(size.minDimension * .095f)
            drawRoundRect(shadow.copy(alpha = .18f), Offset(.055f*w,.32f*h), Size(.89f*w,.62f*h), radius)
            drawRoundRect(shadow, Offset(.03f*w,.13f*h), Size(.44f*w,.4f*h), radius)
            drawRoundRect(shadow, Offset(.03f*w,.22f*h), Size(.94f*w,.63f*h), radius)
            drawRoundRect(Color(0xFFFFD34C), Offset(.56f*w,.18f*h), Size(.28f*w,.26f*h), radius)
            drawRoundRect(Color(0xFFC6E8FF), Offset(.10f*w,.245f*h), Size(.80f*w,.42f*h), radius)
            drawRoundRect(Color.White, Offset(.075f*w,.29f*h), Size(.85f*w,.45f*h), radius)
            val pocket = Path().apply {
                moveTo(.02f*w,.46f*h)
                quadraticBezierTo(.02f*w,.38f*h,.12f*w,.38f*h)
                lineTo(.46f*w,.38f*h)
                cubicTo(.59f*w,.38f*h,.55f*w,.33f*h,.69f*w,.33f*h)
                lineTo(.89f*w,.33f*h)
                quadraticBezierTo(w,.33f*h,.985f*w,.46f*h)
                lineTo(.95f*w,.81f*h)
                quadraticBezierTo(.94f*w,.91f*h,.83f*w,.91f*h)
                lineTo(.17f*w,.91f*h)
                quadraticBezierTo(.06f*w,.91f*h,.05f*w,.81f*h)
                close()
            }
            drawPath(pocket, Brush.linearGradient(listOf(highlight,c,shadow),Offset(0f,.32f*h), Offset(.9f*w,h)))
            drawPath(pocket, Color.White.copy(alpha = .5f), style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension*.009f))
            if (unlabelled) {
                drawCircle(Color.White.copy(alpha = .92f),.128f*size.minDimension,Offset(.72f*w,.65f*h))
                val star = Path().apply {
                    repeat(10) { i ->
                        val angle = i * Math.PI / 5 - Math.PI / 2
                        val r = size.minDimension * (if (i % 2 == 0) .103f else .051f)
                        val x = .72f*w + r*kotlin.math.cos(angle).toFloat()
                        val y = .65f*h + r*kotlin.math.sin(angle).toFloat()
                        if (i == 0) moveTo(x,y) else lineTo(x,y)
                    }
                    close()
                }
                drawPath(star, Color(0xFFFFAE17))
                drawRoundRect(Color.White.copy(alpha = .8f), Offset(w*.15f,h*.73f), Size(w*.22f,h*.032f), radius)
            }
        }
        if (tag.isNotBlank()) {
            AppPill(
                selected = false,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                modifier = Modifier.padding(top = 18.dp, start = 4.dp, end = 4.dp),
            ) {
                Text(
                    text = tag.trim(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun folderMenuItems(e: Entry.F, a: TileActions): List<AppMenuItem> = listOf(
    AppMenuItem("Colour & label", icon = { Icon(Icons.Rounded.Palette, null, Modifier.size(18.dp)) }) { a.onEditFolder(e.folder) },
    AppMenuItem("Rename", icon = { Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp)) }) { a.onRename(e) },
    AppMenuItem("Move", icon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null, Modifier.size(18.dp)) }) { a.onMove(e) },
    AppMenuItem("Delete", destructive = true, icon = { Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp)) }) { a.onDelete(e) },
)

private fun noteMenuItems(note: NotebookMeta, a: TileActions): List<AppMenuItem> =
    if (note.deletedAt != null) {
        listOf(
            AppMenuItem("Restore", icon = { Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp)) }) { a.onRestore(note) },
            AppMenuItem("Delete forever", destructive = true, icon = { Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp)) }) { a.onDeleteForever(note) },
        )
    } else {
        listOf(
            AppMenuItem("Export as PDF", icon = { Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)) }) { a.onExportPdf(note) },
            AppMenuItem("Share PDF", icon = { Icon(Icons.Rounded.IosShare, null, Modifier.size(18.dp)) }) { a.onSharePdf(note) },
            AppMenuItem("Duplicate", icon = { Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp)) }) { a.onDuplicate(note) },
            AppMenuItem(
                if (note.favorite) "Remove from favorites" else "Add to favorites",
                icon = { Icon(if (note.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, Modifier.size(18.dp)) },
            ) { a.onFavorite(note) },
            AppMenuItem("Change cover", icon = { Icon(Icons.Rounded.Palette, null, Modifier.size(18.dp)) }) { a.onCover(note) },
            AppMenuItem("Shelf category", icon = { Icon(Icons.Rounded.LocalLibrary, null, Modifier.size(18.dp)) }) { a.onAssignCategory(note) },
            AppMenuItem("Rename", icon = { Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp)) }) { a.onRename(Entry.N(note)) },
            AppMenuItem("Move", icon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null, Modifier.size(18.dp)) }) { a.onMove(Entry.N(note)) },
            AppMenuItem("Delete", destructive = true, icon = { Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp)) }) { a.onDelete(Entry.N(note)) },
        )
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(e: Entry.F, a: TileActions) {
    val src = remember { MutableInteractionSource() }
    var dropHover by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f / .88f)
                .tactilePressScale(src, pressedScale = 0.962f)
                .libraryDragSource("folder:${e.folder.id}", e.folder.name)
                .libraryDropTarget(onHover = { dropHover = it }) { payload -> a.onDrop(payload, e.folder.id) }
                .then(
                    if (dropHover) Modifier.border(2.dp, ProButtonPalette.ElectricBlue, RoundedCornerShape(14.dp))
                    else Modifier,
                )
                .combinedClickable(interactionSource = src, indication = null, onClick = { a.onOpenFolder(e.folder) }),
            contentAlignment = Alignment.BottomCenter,
        ) {
            FolderArt(e.folder.color, e.folder.emoji, Modifier.fillMaxWidth(0.88f).aspectRatio(1f))
        }
        Caption(e.folder.name, "${e.count} items", menuItemsProvider = { folderMenuItems(e, a) })
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun NotebookTile(note: NotebookMeta, repo: Repository, a: TileActions) {
    var trashPrompt by remember { mutableStateOf(false) }
    val src = remember { MutableInteractionSource() }
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val prismDark = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val prismCoverShape = appCardShape(-2f)
    val coverShape = if (studioPrism) prismCoverShape else appCardShape()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f / .88f)
                .tactilePressScale(src, pressedScale = 0.962f)
                .then(if (note.deletedAt == null) Modifier.libraryDragSource(if (note.id in a.selectedIds) "notes:"+a.selectedIds.sorted().joinToString(",") else "note:"+note.id, if (note.id in a.selectedIds) "${a.selectedIds.size} documents" else note.title) else Modifier)
                .combinedClickable(
                    interactionSource = src,
                    indication = null,
                    onClick = { if (note.deletedAt != null) trashPrompt = true else a.onOpenNote(note) },
                    onLongClick = if (note.deletedAt != null) ({ trashPrompt = true }) else null,
                )
                // Folder art fills about 80% of its square. Keep the full tile tappable.
                .wrapContentSize(Alignment.Center)
                .fillMaxHeight(.80f)
                .aspectRatio(.75f, matchHeightConstraintsFirst = true)
                .then(if (studioPrism && !com.pronotes.app.ui.LocalReduceEffects.current) Modifier.shadow(5.dp, coverShape, clip = false) else Modifier)
                .clip(coverShape)
                .border(
                    width = if (studioPrism) 1.1.dp else 0.85.dp,
                    color = if (prismDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                    shape = coverShape,
                )
        ) {
            CoverArt(note.coverSpec, note.title, remember(note.id, repo) { repo.noteDirPath(note.id) }, note.modified, Modifier.fillMaxSize(), drawShadow = false, thumbnailLimitPx = 320)
            if (studioPrism && !note.fromPdf) {
                // A narrow debossed hinge leaves custom cover artwork visible.
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = .16f),
                    .025f to Color.White.copy(alpha = .16f),
                    .054f to Color.Black.copy(alpha = .08f),
                    .063f to Color.Black.copy(alpha = .21f),
                    .073f to Color.White.copy(alpha = .12f),
                    .10f to Color.Transparent,
                )))
            }
            if (note.id in a.selectedIds) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(2.dp, MaterialTheme.colorScheme.primary, if (studioPrism) prismCoverShape else appCardShape()),
                )
            }
            if (a.selectionMode && note.deletedAt == null) Checkbox(
                checked = note.id in a.selectedIds, onCheckedChange = { a.onToggleSelect(note.id) },
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f), CircleShape),
            )
            if (note.favorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.34f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Star, null, tint = Color(0xFFF6C945), modifier = Modifier.size(16.dp))
                }
            }
        }
        val formattedDate = remember(note.modified, note.pageCount, studioPrism) {
            val base = (libraryDateFormat.get() ?: SimpleDateFormat("MMM d", Locale.getDefault())).format(Date(note.modified))
            if (studioPrism) "$base  ·  ${note.pageCount} ${if (note.pageCount == 1) "page" else "pages"}" else base
        }
        Caption(
            note.title,
            formattedDate,
            menuItemsProvider = { noteMenuItems(note, a) },
        )

    }
    if (trashPrompt) {
        AppDialog(
            onDismissRequest = { trashPrompt = false },
            title = { Text(note.title) },
            text = { Text("Restore this notebook from Trash or delete it forever?") },
            confirmButton = { TextButton(onClick = { trashPrompt = false; a.onRestore(note) }) { Text("Restore") } },
            dismissButton = {
                TextButton(onClick = { trashPrompt = false; a.onDeleteForever(note) }) {
                    Text("Delete forever", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun Caption(title: String, sub: String, menuItemsProvider: () -> List<AppMenuItem>) {
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    Spacer(Modifier.height(10.dp))
    AppMenuButton(
        contentPadding = PaddingValues(0.dp),
        itemsProvider = menuItemsProvider,
        contentDescription = "$title options",
        role = SurfaceRole.Frost,
        containerColor = Color.Transparent,
        shape = appPillShape(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                style = if (studioPrism) {
                    MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    MaterialTheme.typography.titleMedium
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(2.dp))
            Icon(Icons.Filled.KeyboardArrowDown, "Options", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Text(
        sub,
        style = if (studioPrism) {
            MaterialTheme.typography.labelSmall.copy(
                fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                fontFeatureSettings = "tnum",
                letterSpacing = 0.65.sp,
            )
        } else {
            MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListRow(e: Entry, repo: Repository, a: TileActions) {
    var trashPrompt by remember { mutableStateOf(false) }
    var dropHover by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.4f
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val reduceEffects = com.pronotes.app.ui.LocalReduceEffects.current
    val selected = dropHover || (e is Entry.N && e.note.id in a.selectedIds)
    val accent = when (e) {
        is Entry.F -> Color(e.folder.color)
        is Entry.N -> Color(e.note.coverColor)
    }
    // High-opacity frosted deck surface; Studio Prism adds playful pastel tint & plush 26dp corners
    val cardAlpha = if (dark) 0.96f else 0.98f
    val cardBg = when {
        selected -> lerp(scheme.surfaceContainerHigh, scheme.primary, if (dark) 0.22f else 0.14f).copy(alpha = 0.98f)
        studioPrism -> lerp(scheme.surface, accent, if (dark) 0.14f else 0.08f).copy(alpha = cardAlpha)
        dark -> lerp(scheme.surfaceContainerHigh, accent, 0.05f).copy(alpha = cardAlpha)
        else -> lerp(scheme.surfaceContainerLowest, scheme.surfaceContainerHigh, 0.42f).copy(alpha = cardAlpha)
    }
    val borderBrush = when {
        selected -> Brush.verticalGradient(listOf(scheme.primary.copy(alpha = 0.85f), scheme.primary.copy(alpha = 0.45f)))
        studioPrism -> Brush.linearGradient(listOf(accent.copy(alpha = if (dark) 0.44f else 0.30f), accent.copy(alpha = if (dark) 0.18f else 0.12f)))
        dark -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)))
        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.96f), Color.Black.copy(alpha = 0.08f)))
    }
    val cardShape = RoundedCornerShape(if (studioPrism) 26.dp else 24.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = {
            if (e is Entry.F) a.onOpenFolder(e.folder)
            else (e as Entry.N).note.let { n -> if (n.deletedAt == null) a.onOpenNote(n) else trashPrompt = true }
        },
        interactionSource = interactionSource,
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(if (selected) 1.5.dp else if (studioPrism) 1.15.dp else 1.dp, borderBrush),
        shadowElevation = if (reduceEffects) 0.dp else if (dark) 7.dp else 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource, pressedScale = 0.978f)
            .then(when (e) {
                is Entry.F -> Modifier.libraryDragSource("folder:" + e.folder.id, e.folder.name)
                    .libraryDropTarget(onHover = { dropHover = it }) { payload -> a.onDrop(payload, e.folder.id) }
                is Entry.N -> if (e.note.deletedAt == null) Modifier.libraryDragSource(
                    if (e.note.id in a.selectedIds) "notes:" + a.selectedIds.sorted().joinToString(",") else "note:" + e.note.id,
                    if (e.note.id in a.selectedIds) "${a.selectedIds.size} documents" else e.note.title,
                ) else Modifier
            }),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (a.selectionMode && e is Entry.N && e.note.deletedAt == null) {
                Checkbox(
                    checked = e.note.id in a.selectedIds,
                    onCheckedChange = { a.onToggleSelect(e.note.id) },
                )
            }
            val folderWordTag = if (e is Entry.F) {
                e.folder.emoji.trim().takeIf { it.isNotEmpty() && !isSymbolFolderBadge(it) }
            } else null
            if (e is Entry.F) {
                Box(
                    modifier = Modifier.size(width = 48.dp, height = 52.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FolderArt(e.folder.color, if (folderWordTag != null) "" else e.folder.emoji, Modifier.size(44.dp))
                }
            } else {
                val thumbShape = RoundedCornerShape(if (studioPrism) 14.dp else 10.dp)
                Box(
                    Modifier
                        .size(width = 44.dp, height = 56.dp)
                        .clip(thumbShape)
                        .border(0.8.dp, if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f), thumbShape),
                ) {
                    CoverArt((e as Entry.N).note.coverSpec, e.note.title, repo.noteDirPath(e.note.id), e.note.modified, Modifier.fillMaxSize(), showTitle = false)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (e is Entry.F) e.folder.name else (e as Entry.N).note.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = if (studioPrism) {
                            MaterialTheme.typography.titleMedium.copy(
                                fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = if (studioPrism) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (folderWordTag != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (dark) 0.22f else 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = folderWordTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (e is Entry.N && e.note.favorite) {
                        Icon(Icons.Filled.Star, null, tint = Color(0xFFF6C945), modifier = Modifier.size(16.dp))
                    }
                    if (e is Entry.N && e.note.fromPdf) {
                        val pdfCoral = if (studioPrism) com.pronotes.app.ui.StudioPrism.coral(dark) else ProButtonPalette.CoralRose
                        Box(
                            modifier = Modifier
                                .clip(if (studioPrism) CircleShape else RoundedCornerShape(6.dp))
                                .background(pdfCoral.copy(alpha = if (dark) 0.22f else 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "PDF",
                                style = if (studioPrism) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                        letterSpacing = 0.55.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                fontWeight = FontWeight.Bold,
                                color = pdfCoral,
                            )
                        }
                    }
                }
                val subLabel = remember(e, studioPrism) {
                    if (e is Entry.F) {
                        if (studioPrism) {
                            if (e.count == 1) "01 ITEM" else "${e.count.toString().padStart(2, '0')} ITEMS"
                        } else {
                            "${e.count} items"
                        }
                    } else {
                        (e as Entry.N).note.let {
                            val fmt = libraryDateFormat.get() ?: SimpleDateFormat("MMM d", Locale.getDefault())
                            val dateStr = fmt.format(Date(it.modified))
                            if (studioPrism) {
                                "${it.pageCount.toString().padStart(2, '0')} PAGES · ${dateStr.uppercase(Locale.getDefault())}"
                            } else {
                                "${it.pageCount} pages · $dateStr"
                            }
                        }
                    }
                }
                Text(
                    subLabel,
                    style = if (studioPrism) {
                        MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                            fontFeatureSettings = "tnum",
                            letterSpacing = 0.65.sp,
                        )
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppMenuButton(
                contentPadding = PaddingValues(0.dp),
                itemsProvider = { if (e is Entry.N) noteMenuItems(e.note, a) else folderMenuItems(e as Entry.F, a) },
                contentDescription = "Options",
                role = SurfaceRole.Control,
                shape = appPillShape(),
            ) {
                Box(Modifier.size(34.dp), Alignment.Center) {
                    Icon(Icons.Filled.KeyboardArrowDown, "Options", Modifier.size(19.dp), tint = scheme.onSurfaceVariant)
                }
            }
        }
    }
    if (trashPrompt && e is Entry.N) {
        AppDialog(
            onDismissRequest = { trashPrompt = false },
            title = { Text(e.note.title) },
            text = { Text("Restore this notebook from Trash or delete it forever?") },
            confirmButton = { TextButton(onClick = { trashPrompt = false; a.onRestore(e.note) }) { Text("Restore") } },
            dismissButton = {
                TextButton(onClick = { trashPrompt = false; a.onDeleteForever(e.note) }) {
                    Text("Delete forever", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

// Tag badges, ManageTagsDialog, MoveRow, NameDialog, FolderDialog, CoverDialog, and NewNotebookDialog extracted to LibraryDialogs.kt

private val libraryDateFormat = ThreadLocal.withInitial { DateFormat.getDateInstance(DateFormat.MEDIUM) }

@Composable
private fun UpdatePill() {
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val updatePrefs by remember(store) {
        store.select { it.autoUpdateCheck to it.updateReminders }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.let { it.autoUpdateCheck to it.updateReminders } })
    val (autoUpdateCheck, updateReminders) = updatePrefs
    LaunchedEffect(autoUpdateCheck) {
        if (autoUpdateCheck || updateReminders) Updater.check(context, quiet = true)
        if (updateReminders && (Updater.phase == Updater.Phase.AVAILABLE || Updater.phase == Updater.Phase.READY) && !Updater.remindedThisLaunch) {
            Updater.remindedThisLaunch = true
            delay(1200)
            Updater.showDialog = true
        }
    }
    val pct = (Updater.progress * 100).toInt().coerceIn(0, 100)
    val readyLocal = Updater.phase == Updater.Phase.READY || (Updater.release != null && Updater.hasReadyApk(context, Updater.release?.tag))
    val label = when (Updater.phase) {
        Updater.Phase.AVAILABLE -> if (readyLocal) "Install ${Updater.release?.tag}" else "Update to ${Updater.release?.tag}"
        Updater.Phase.DOWNLOADING -> "Downloading $pct%"
        Updater.Phase.PAUSED -> "Resume update ($pct%)"
        Updater.Phase.READY -> "Install update"
        Updater.Phase.INSTALLING -> "Installing..."
        Updater.Phase.FAILED -> if (readyLocal) "Install update" else if (Updater.release != null) "Update failed · Retry" else null
        else -> null
    } ?: return
    val tint = when (Updater.phase) {
        Updater.Phase.FAILED -> if (readyLocal) ProButtonPalette.Emerald else ProButtonPalette.CoralRose
        Updater.Phase.PAUSED -> ProButtonPalette.VibrantOrange
        else -> ProButtonPalette.Emerald
    }
    AppPill(
        selected = true,
        tint = tint,
        onClick = {
            when (Updater.phase) {
                Updater.Phase.READY -> Updater.install(context)
                Updater.Phase.AVAILABLE, Updater.Phase.DOWNLOADING, Updater.Phase.PAUSED -> Updater.showDialog = true
                Updater.Phase.FAILED -> if (readyLocal) Updater.install(context) else Updater.showDialog = true
                else -> Unit
            }
        },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.padding(horizontal = 4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}
