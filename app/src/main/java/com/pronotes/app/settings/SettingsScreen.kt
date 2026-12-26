package com.pronotes.app.settings

import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import com.pronotes.app.ui.craftElement

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.defaultMinSize
import com.pronotes.app.ui.scrollRevealItem
import com.pronotes.app.ui.verticalLazyStackCard
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import com.pronotes.app.data.ToolbarPaper
import com.pronotes.app.ui.NaturalPalette
import com.pronotes.app.ui.LocalNatural
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import com.pronotes.app.support.FeedbackDialog
import com.pronotes.app.editor.Tool
import com.pronotes.app.editor.toolDisplayName
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.BuildConfigInfo
import com.pronotes.app.R
import com.pronotes.app.data.AccentColor
import com.pronotes.app.data.AppFont
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.DeskColor
import com.pronotes.app.data.EraserMode
import com.pronotes.app.data.PagePreset
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.PaperTint
import com.pronotes.app.data.PenAction
import com.pronotes.app.data.PenBrands
import com.pronotes.app.data.PenClickDelay
import com.pronotes.app.data.PenProfile
import com.pronotes.app.data.PerformanceMode
import com.pronotes.app.data.Repository
import com.pronotes.app.data.ScreenRefreshRate
import com.pronotes.app.data.ScribbleSensitivity
import com.pronotes.app.data.ScrollDirection
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.data.SideButton
import com.pronotes.app.data.ThemeMode
import com.pronotes.app.data.ToolbarDock
import com.pronotes.app.data.ToolbarSize
import com.pronotes.app.data.ToolbarStyle
import com.pronotes.app.data.UiColorScheme
import com.pronotes.app.data.Updater
import com.pronotes.app.data.Updater.Phase as UPhase
import com.pronotes.app.editor.HandwritingFontChars
import com.pronotes.app.editor.HandwritingFontStore
import com.pronotes.app.editor.HandwritingStudioDialog
import com.pronotes.app.editor.ToolbarOrder
import com.pronotes.app.library.PaperPreview
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppChoiceRow
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSliderRow
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.AppToggle
import com.pronotes.app.ui.GradientTitle
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.ProIconView
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.appCardShape
import com.pronotes.app.ui.appPillShape
import com.pronotes.app.ui.iconFor
import com.pronotes.app.ui.tactilePressScale
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.text.DateFormat
import java.util.Date

private enum class Category(val label: String, val sub: String, val icon: ProIcon, val tint: Long) {
    STYLUS("Writing & Stylus", "Pen feel, hover cursor, paper sound, pen buttons", ProIcon.PEN, 0xFF0044EA),
    GESTURES("Eraser & Gestures", "Scribble to erase, eraser filters, pen & touch gestures", ProIcon.ERASER, 0xFF00A3F5),
    PAGES("Pages & Reading", "Scroll direction, PDF viewing, paper templates", ProIcon.DOCUMENT, 0xFF10B981),
    TOOLBAR("Toolbar & Workspace", "Capsule dock, tool order, tabs & study timer", ProIcon.TOOLBAR, 0xFFF01E6B),
    LOOK("Themes & Wallpapers", "Theme mode, color scheme, typography, desk wallpaper", ProIcon.PALETTE, 0xFFFF8C00),
    SHELVES("Shelves & Studio", "Studio Prism, bookshelf themes, workbench, progress display", ProIcon.BOOKMARK, 0xFFD97706),
    PERFORMANCE("Speed & Refresh Rate", "Refresh rate, blur, smoothness & motion controls", ProIcon.FOCUS, 0xFF06B6D4),
    LANGUAGE("Language & Audio", "Display & handwriting packs, voice read-aloud", ProIcon.INFO, 0xFF0EA5E9),
    ACCOUNT("Account & Sync", "Sign in, Google Drive, OneDrive, WebDAV, QR pairing & privacy", ProIcon.BOOKMARK, 0xFF2563EB),
    LIBRARY("Library & Backups", "Encryption, folder storage, covers & backups", ProIcon.FOLDER, 0xFF7C3AED),
    ABOUT("Updates & About", "Version, feature guide, changelog & updates", ProIcon.INFO, 0xFF475569),
}

private fun Category.localizedLabel(strings: com.pronotes.app.data.AppStrings): String = when (this) {
    Category.STYLUS -> strings.catStylus
    Category.GESTURES -> strings.catGestures
    Category.PAGES -> strings.catPages
    Category.TOOLBAR -> strings.catToolbar
    Category.LOOK -> strings.catLook
    Category.SHELVES -> strings.catShelves
    Category.PERFORMANCE -> strings.catPerformance
    Category.LANGUAGE -> strings.catLanguage
    Category.ACCOUNT -> "Account & Sync"
    Category.LIBRARY -> strings.catLibrary
    Category.ABOUT -> strings.catAbout
}

private fun Category.localizedSub(strings: com.pronotes.app.data.AppStrings): String = when (this) {
    Category.STYLUS -> strings.catStylusSub
    Category.GESTURES -> strings.catGesturesSub
    Category.PAGES -> strings.catPagesSub
    Category.TOOLBAR -> strings.catToolbarSub
    Category.LOOK -> strings.catLookSub
    Category.SHELVES -> strings.catShelvesSub
    Category.PERFORMANCE -> strings.catPerformanceSub
    Category.LANGUAGE -> strings.catLanguageSub
    Category.ACCOUNT -> "Sign in, cloud sync, QR device pairing & privacy"
    Category.LIBRARY -> strings.catLibrarySub
    Category.ABOUT -> strings.catAboutSub
}

@Composable
private fun SettingsCategoryIcon(category: Category, tint: Color, size: androidx.compose.ui.unit.Dp) {
    when (category) {
        Category.LANGUAGE -> Icon(Icons.Outlined.Language, null, Modifier.size(size), tint = tint)
        Category.ACCOUNT -> Icon(Icons.Outlined.AccountCircle, null, Modifier.size(size), tint = tint)
        Category.SHELVES -> Icon(Icons.AutoMirrored.Outlined.MenuBook, null, Modifier.size(size), tint = tint)
        Category.PERFORMANCE -> Icon(Icons.Rounded.Speed, null, Modifier.size(size), tint = tint)
        else -> com.pronotes.app.ui.WorkspaceIcon(category.icon, tint, Modifier.size(size))
    }
}

private data class SettingSearchEntry(
    val title: String,
    val subtitle: String,
    val category: Category,
    val keywords: String = "",
)

private val SettingsSearchIndex = listOf(
    SettingSearchEntry("Draw with stylus only", "Fingers scroll and zoom, never draw", Category.STYLUS, "pen palm finger"),
    SettingSearchEntry("Palm rejection", "Ignore touches right after pen", Category.STYLUS, "hand wrist touch"),
    SettingSearchEntry("Touch sensitivity", "Adjust touch and palm responsiveness", Category.STYLUS, "slider pressure"),
    SettingSearchEntry("Haptic feedback & pen tick", "Buzz on shapes, selection, and pen landing", Category.STYLUS, "vibration feel"),
    SettingSearchEntry("Pressure sensitivity & nibs", "S Pen pressure curve and stroke feel", Category.STYLUS, "spen pressure"),
    SettingSearchEntry("Your pens & side button", "Hold to erase, click, double-click mapping", Category.STYLUS, "eraser quick actions s pen"),
    SettingSearchEntry("Hover preview & custom cursor", "Show stylus tip cursor or custom image on hover", Category.STYLUS, "hover icon cursor image"),
    SettingSearchEntry("Personal handwriting & bold", "Stroke style, auto-bold headings, spell check", Category.STYLUS, "font spell convert text auto bold"),
    SettingSearchEntry("Default tool settings", "Configure defaults per tool (pen, lasso, laser, sticky, tape)", Category.STYLUS, "defaults pen highlighter eraser shape lasso laser text sticky tape image sticker"),
    SettingSearchEntry("Eraser mode & auto-switch", "Whole stroke or precision pixel eraser, pen auto-return", Category.GESTURES, "pixel word erase switch"),
    SettingSearchEntry("Eraser filters", "Choose ink, highlighter, shapes, text, or images to erase", Category.GESTURES, "eraser target filter protect"),
    SettingSearchEntry("Scribble to erase", "Sensitivity and toggle for pen scribble erase", Category.GESTURES, "delete scratch scribble"),
    SettingSearchEntry("Circle to select", "Circle ink, then hold any part of the shape to select", Category.GESTURES, "select loop lasso"),
    SettingSearchEntry("Hold to shape", "Snap and adjust drawn shapes", Category.GESTURES, "line rectangle triangle"),
    SettingSearchEntry("Two & three finger tap undo/redo", "Quick undo and redo taps", Category.GESTURES, "undo redo"),
    SettingSearchEntry("Scroll direction", "Vertical or horizontal page swiping", Category.PAGES, "swipe flip page"),
    SettingSearchEntry("Full page mode", "Stretch notebook pages edge-to-edge in portrait and landscape", Category.PAGES, "full page stretch screen fit landscape portrait"),
    SettingSearchEntry("PDF reading mode", "Switch PDFs between Light, Warm eye-comfort, and Dark mode", Category.PAGES, "pdf dark light warm sepia eye comfort night invert"),
    SettingSearchEntry("Default paper template & color", "Blank, ruled, dotted, Cornell, planner", Category.PAGES, "paper tint dark grid"),
    SettingSearchEntry("Page size & orientation", "A4, Letter, portrait, landscape", Category.PAGES, "preset portrait"),
    SettingSearchEntry("Toolbar style & position", "Fixed bar, floating pill, compact, dock edge", Category.TOOLBAR, "dock top bottom left right"),
    SettingSearchEntry("Tools in the toolbar", "Reorder and show/hide drawing tools", Category.TOOLBAR, "pen highlighter eraser laser table diagram"),
    SettingSearchEntry("Notebook tabs & study timer", "Multi-tab editing and Pomodoro timer", Category.TOOLBAR, "tabs pomodoro"),
    SettingSearchEntry("Theme & color schemes", "Light, dark, Natural Day/Night, Minimal Dark, accent themes", Category.LOOK, "dark mode natural night black minimal monochrome red palette"),
    SettingSearchEntry("Text & title gradient colors", "Gradient headings, colorful UI text, photo tinting", Category.LOOK, "gradient text color titles tint change"),
    SettingSearchEntry("Typography & app font", "Choose workspace editorial serif, sans, or mono styling", Category.LOOK, "font typography text style"),
    SettingSearchEntry("Custom app icon & dark icon", "Switch launcher icon and dark mode adaptive icon", Category.LOOK, "launcher icon dark mode custom"),
    SettingSearchEntry("Screen background wallpaper", "Set a custom background photo for Documents and Settings", Category.LOOK, "wallpaper photo background image documents"),
    SettingSearchEntry("Library & bookshelf themes", "Timber, mahogany, birch, or midnight shelves", Category.SHELVES, "shelf reading room wood bookcase category"),
    SettingSearchEntry("Progress tracker", "Optional in-app study and reading progress tracker on Documents home", Category.SHELVES, "tracker goals milestones progress home optional"),
    SettingSearchEntry("Workbench (Experimental)", "Long-press pickaxe in top bar to customize UI elements", Category.SHELVES, "procraft pickaxe layout"),
    SettingSearchEntry("Studio Prism UI (Experimental)", "Modern, colorful, connected redesign with mixed fonts and calm motion", Category.SHELVES, "studio prism new ui redesign modern google colorful fonts experimental"),
    SettingSearchEntry("Material 3 Expressive", "Playful spring physics, extra-rounded pill containers, expressive typography", Category.SHELVES, "material3 expressive experimental rounded spring"),
    SettingSearchEntry("Scroll stacking", "Turn bottom card stacking on or off", Category.SHELVES, "stacking scroll stack cards disable"),
    SettingSearchEntry("Quick pen boxes", "Save pen shortcuts for notes and PDFs", Category.SHELVES, "shortcuts quick pens"),
    SettingSearchEntry("Corner roundness", "Customize card and control corner radius", Category.SHELVES, "corner radius roundness"),
    SettingSearchEntry("Performance & screen refresh rate", "Battery saver, balanced, maximum & 90/120/144Hz panel speed", Category.PERFORMANCE, "speed refresh rate 90hz 120hz 144hz fps smooth battery"),
    SettingSearchEntry("Live blur & visual effects", "Glass blur effects and reduced visual transparency", Category.PERFORMANCE, "glass blur effects gpu"),
    SettingSearchEntry("Remove animations", "Disable UI transitions, page-turn motion, and spring effects", Category.PERFORMANCE, "remove animations motion reduce instant disable transition"),
    SettingSearchEntry("App display language", "Switch interface language and RTL", Category.LANGUAGE, "locale translation"),
    SettingSearchEntry("Handwriting recognition packs", "Download offline language models", Category.LANGUAGE, "ocr convert text"),
    SettingSearchEntry("Voice models & read aloud", "Speech voices, read-aloud speed, mini bar, and captions", Category.LANGUAGE, "tts read aloud speak voice model captions subtitles mini bar hide"),
    SettingSearchEntry("Optional account & sign in", "Sign in or create a local profile, developer broadcast", Category.ACCOUNT, "account login signup password email profile"),
    SettingSearchEntry("Cloud sync (Drive, OneDrive, WebDAV)", "Two-way sync across Google Drive, OneDrive, WebDAV & linked folders", Category.ACCOUNT, "cloud sync backup google drive onedrive webdav nextcloud"),
    SettingSearchEntry("QR device pairing & sync", "Pair phones and tablets over Wi-Fi using a QR code", Category.ACCOUNT, "qr connect device pair wifi sync"),
    SettingSearchEntry("Seasonal snowfall & icon", "Optional snowfall overlay and winter launcher icon", Category.ACCOUNT, "snow snowfall christmas seasonal icon"),
    SettingSearchEntry("Privacy notice", "Local-first encryption, cloud privacy & zero tracking", Category.ACCOUNT, "privacy notice policy security"),
    SettingSearchEntry("Local encryption & .pnbak", "Android Keystore AES-256-GCM encryption and encrypted backups", Category.LIBRARY, "security keystore encrypt password"),
    SettingSearchEntry("Library covers & backups", "Page 1 thumbnails, export/import backup zip", Category.LIBRARY, "cover restore"),
    SettingSearchEntry("Play the guided tour", "Animated walkthrough of ProNotes tools and gestures", Category.ABOUT, "guide tutorial walkthrough help beginner"),
    SettingSearchEntry("App version & updates", "Check for updates, changelog, official website, feedback", Category.ABOUT, "update version support website crash github"),
)

@Composable
fun SettingsScreen(onBack: () -> Unit, onSupport: () -> Unit = {}, onOpenGuide: () -> Unit = {}) {
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val s by store.settings.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<Category?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var backProgress by remember { mutableStateOf(0f) }
    var scrollToTopTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
    val perfMode = com.pronotes.app.ui.LocalPerformanceMode.current
    val motionStyle = com.pronotes.app.ui.LocalMotionStyle.current
    val scrollState = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val scheme = MaterialTheme.colorScheme
    val appStrings = com.pronotes.app.data.LocalAppStrings.current

    val searchMatches = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else SettingsSearchIndex.filter { entry ->
            entry.title.lowercase().contains(q) ||
                entry.subtitle.lowercase().contains(q) ||
                entry.keywords.lowercase().contains(q) ||
                entry.category.label.lowercase().contains(q) ||
                entry.category.localizedLabel(appStrings).lowercase().contains(q)
        }
    }

    com.pronotes.app.ui.GlowingWorkspace {
        val wide = maxWidth >= 840.dp
        val current = selected ?: if (wide) Category.STYLUS else null
        val back: () -> Unit = {
            when {
                searchQuery.isNotEmpty() -> searchQuery = ""
                !wide && selected != null -> selected = null
                else -> onBack()
            }
        }
        PredictiveBackHandler(enabled = !wide && selected != null) { events ->
            try {
                events.collect { backProgress = it.progress }
                selected = null
            } finally {
                backProgress = 0f
            }
        }

        val settingsHazeState = if (com.pronotes.app.ui.useScrollEdgeBlur()) remember { HazeState() } else null
        val topHeaderInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 72.dp

        Box(Modifier.fillMaxSize()) {
            // Edge-to-edge scrollable Settings body — glides seamlessly beneath the floating header & soft top blur
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (settingsHazeState != null) Modifier.hazeSource(settingsHazeState) else Modifier),
            ) {
                if (wide) {
                    Row(Modifier.fillMaxSize().padding(end = 16.dp)) {
                        scrollState.SaveableStateProvider("categories") {
                            CategoryList(
                                selected = current,
                                topContentPadding = topHeaderInset,
                                wide = true,
                                modifier = Modifier.width(336.dp).fillMaxHeight(),
                            ) { selected = it }
                        }
                        Box(Modifier.weight(1f)) {
                            val category = current ?: Category.STYLUS
                            AnimatedContent(
                                targetState = category,
                                transitionSpec = {
                                    com.pronotes.app.ui.ProMotion.contentSwap(reduceMotion, perfMode, motionStyle)
                                },
                                label = "Settings category",
                            ) { target ->
                                scrollState.SaveableStateProvider(target.name) {
                                    Detail(
                                        c = target,
                                        s = s,
                                        store = store,
                                        onSupport = onSupport,
                                        onOpenGuide = onOpenGuide,
                                        onPickCategory = { selected = it },
                                        topContentPadding = topHeaderInset,
                                        scrollToTopTick = scrollToTopTick,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = current,
                        transitionSpec = {
                            val dir = if (targetState == null) -0.07f else 0.08f
                            com.pronotes.app.ui.ProMotion.contentSwap(
                                reduceMotion = reduceMotion,
                                mode = perfMode,
                                style = motionStyle,
                                horizontalShiftFraction = dir,
                            )
                        },
                        label = "SettingsPhoneNav",
                    ) { targetCat ->
                        if (targetCat == null) {
                            scrollState.SaveableStateProvider("categories") {
                                if (com.pronotes.app.ui.LocalStudioPrismUi.current) {
                                    StudioPrismSettingsBentoHub(
                                        settings = s,
                                        store = store,
                                        topContentPadding = topHeaderInset,
                                        modifier = Modifier.fillMaxSize(),
                                        onPick = { selected = it },
                                    )
                                } else {
                                    CategoryList(
                                        selected = null,
                                        topContentPadding = topHeaderInset,
                                        wide = false,
                                        modifier = Modifier.fillMaxSize(),
                                    ) { selected = it }
                                }
                            }
                        } else {
                            Box(Modifier.fillMaxSize().graphicsLayer {
                                val scale = if (reduceMotion) 1f else 1f - backProgress * 0.04f
                                scaleX = scale
                                scaleY = scale
                            }) {
                                scrollState.SaveableStateProvider(targetCat.name) {
                                    Detail(
                                        c = targetCat,
                                        s = s,
                                        store = store,
                                        onSupport = onSupport,
                                        onOpenGuide = onOpenGuide,
                                        onPickCategory = { selected = it },
                                        topContentPadding = topHeaderInset,
                                        scrollToTopTick = scrollToTopTick,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Feather-soft edge blur extending cleanly from the very top behind status bar (zero top strip)
            com.pronotes.app.ui.SoftEdgeBackdrop(
                top = true,
                hazeState = settingsHazeState,
                surfaceColor = scheme.surface,
                extraHeight = 68.dp,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .craftElement("Settings header", isContainer = true)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.pronotes.app.ui.WorkbenchButton()
                AppSurface(
                    role = SurfaceRole.Control,
                    containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                    contentColor = scheme.onSurface,
                    borderColor = scheme.outlineVariant.copy(alpha = 0.28f),
                    shape = appPillShape(),
                    contentPadding = PaddingValues(12.dp),
                    onClick = back,
                    onClickLabel = appStrings.back,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, appStrings.back, tint = scheme.onSurface)
                }
                GradientTitle(
                    if (wide) appStrings.settings else current?.localizedLabel(appStrings) ?: appStrings.settings,
                    MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            scrollToTopTick++
                        },
                    maxLines = 2,
                )
            }

            // Feather-soft bottom edge blur
            com.pronotes.app.ui.SoftEdgeBackdrop(
                top = false,
                hazeState = settingsHazeState,
                surfaceColor = scheme.surface,
                extraHeight = 76.dp,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            // Bigger bottom-left gradient pill search bar (color gradient belongs on the search bar itself, not the icon button)
            var searchFocused by remember { mutableStateOf(false) }
            val searchExpanded = searchFocused || searchQuery.isNotBlank()
            val pillWidth by androidx.compose.animation.core.animateDpAsState(
                targetValue = if (searchExpanded) 332.dp else 214.dp,
                animationSpec = com.pronotes.app.ui.ProMotion.sheetSpring(reduceMotion, perfMode, motionStyle),
                label = "settingsSearchPillW",
            )
            val searchGradientBorder = remember(searchExpanded) {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF3B82F6).copy(alpha = if (searchExpanded) 0.85f else 0.58f),
                        Color(0xFF8B5CF6).copy(alpha = if (searchExpanded) 0.85f else 0.58f),
                        Color(0xFFEC4899).copy(alpha = if (searchExpanded) 0.80f else 0.52f),
                        Color(0xFF06B6D4).copy(alpha = if (searchExpanded) 0.80f else 0.52f),
                    ),
                )
            }
            val searchGradientFill = remember(searchExpanded) {
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF3B82F6).copy(alpha = if (searchExpanded) 0.34f else 0.26f),
                        Color(0xFF8B5CF6).copy(alpha = if (searchExpanded) 0.32f else 0.24f),
                        Color(0xFFEC4899).copy(alpha = if (searchExpanded) 0.28f else 0.21f),
                        Color(0xFF06B6D4).copy(alpha = if (searchExpanded) 0.28f else 0.20f),
                    ),
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(
                    visible = searchQuery.isNotBlank(),
                    enter = fadeIn(tween(170)) + expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(200)),
                    exit = fadeOut(tween(130)) + shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(150)),
                ) {
                    val searchIsDark = scheme.surface.luminance() < 0.45f
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        border = if (searchIsDark) BorderStroke(1.25.dp, Color.Black) else BorderStroke(1.2.dp, searchGradientBorder),
                        shadowElevation = 10.dp,
                        modifier = Modifier.widthIn(min = 300.dp, max = 420.dp),
                    ) {
                        if (searchMatches.isEmpty()) {
                            Box(
                                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    "No matching settings for \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            val searchListState = rememberLazyListState()
                            val searchStackOn = com.pronotes.app.ui.LocalScrollStacking.current && !com.pronotes.app.ui.LocalReduceEffects.current
                            val sDensity = LocalDensity.current
                            val sTopPx = with(sDensity) { 6.dp.toPx() }
                            val sBottomPx = with(sDensity) { 8.dp.toPx() }
                            val sGapPx = with(sDensity) { 4.dp.toPx() }
                            val sPeekPx = with(sDensity) { 6.dp.toPx() }
                            val cappedMatches = searchMatches.take(16)
                            LazyColumn(
                                state = searchListState,
                                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).padding(vertical = 6.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                items(cappedMatches.size, key = { idx -> "${cappedMatches[idx].category.name}-${cappedMatches[idx].title}" }) { idx ->
                                    val hit = cappedMatches[idx]
                                    val hitKey = "${hit.category.name}-${hit.title}"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalLazyStackCard(
                                                listState = searchListState,
                                                itemKey = hitKey,
                                                enabled = searchStackOn,
                                                topAnchorPx = sTopPx,
                                                bottomInsetPx = sBottomPx,
                                                itemGapPx = sGapPx,
                                                peekStepPx = sPeekPx,
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                selected = hit.category
                                                searchQuery = ""
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (!searchIsDark) {
                                            SettingsCategoryIcon(hit.category, Color(hit.category.tint), 18.dp)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                hit.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = scheme.onSurface,
                                            )
                                            Text(
                                                "${hit.category.localizedLabel(appStrings)} · ${hit.subtitle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            null,
                                            Modifier.size(18.dp),
                                            tint = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bigger, clean floating pill search bar on bottom-left (frosted Studio Prism glass when enabled)
                val pillDark = scheme.surface.luminance() < 0.45f
                val studioPrismSearch = com.pronotes.app.ui.LocalStudioPrismUi.current
                Box(
                    modifier = Modifier
                        .widthIn(min = 214.dp, max = 332.dp)
                        .width(pillWidth)
                        .defaultMinSize(minHeight = 50.dp)
                        .clip(CircleShape)
                        .background(
                            if (studioPrismSearch) {
                                scheme.surface.copy(alpha = if (pillDark) 0.90f else 0.95f)
                            } else {
                                scheme.surfaceContainerHigh.copy(alpha = 0.94f)
                            },
                        )
                        .then(if (pillDark || studioPrismSearch) Modifier else Modifier.background(searchGradientFill))
                        .then(
                            when {
                                studioPrismSearch -> Modifier.border(
                                    width = if (searchExpanded) 1.5.dp else 1.dp,
                                    brush = com.pronotes.app.ui.StudioPrism.energyBorderBrush(
                                        dark = pillDark,
                                        alpha = if (searchExpanded) 0.72f else if (pillDark) 0.42f else 0.34f,
                                    ),
                                    shape = CircleShape,
                                )
                                pillDark -> Modifier.border(width = 1.25.dp, color = Color.Black, shape = CircleShape)
                                else -> Modifier.border(width = if (searchExpanded) 1.6.dp else 1.2.dp, brush = searchGradientBorder, shape = CircleShape)
                            },
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search settings",
                            tint = scheme.onSurface.copy(alpha = 0.82f),
                            modifier = Modifier.size(20.dp),
                        )
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    "Search settings…",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = scheme.onSurface.copy(alpha = 0.76f),
                                    maxLines = 1,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                                cursorBrush = SolidColor(Color(0xFF8B5CF6)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { searchFocused = it.isFocused },
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onSurface.copy(alpha = 0.14f))
                                    .clickable { searchQuery = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Close, "Clear search", Modifier.size(15.dp), tint = scheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryList(
    selected: Category?,
    topContentPadding: androidx.compose.ui.unit.Dp,
    wide: Boolean,
    modifier: Modifier,
    onPick: (Category) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val strings = com.pronotes.app.data.LocalAppStrings.current
    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
    val scrollStacking = com.pronotes.app.ui.LocalScrollStacking.current
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val stackingActive = scrollStacking && !studioPrism && !reduceMotion && !com.pronotes.app.ui.LocalReduceEffects.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val dark = scheme.surface.luminance() < 0.4f

    val categories = com.pronotes.app.ui.craftOrder("Settings categories", Category.entries) { "${it.label} category" }
    val optionCounts = remember(categories) {
        categories.associateWith { cat -> SettingsSearchIndex.count { it.category == cat } }
    }
    // Measured card heights (written in measure, read only inside placement/GPU graphicsLayer for 120Hz scrolling)
    val itemHeights = remember(categories) { FloatArray(categories.size) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val cardGap = 12.dp
    val stackHeadroom = if (stackingActive) 24.dp else 8.dp
    val bottomStackInset = navBottom + 104.dp
    val cardGapPx = with(density) { cardGap.toPx() }
    val stackHeadroomPx = with(density) { stackHeadroom.toPx() }
    val topContentPaddingPx = with(density) { topContentPadding.toPx() }
    val anchorTopPx = topContentPaddingPx + stackHeadroomPx
    val bottomStackInsetPx = with(density) { bottomStackInset.toPx() }
    val peekStepPx = with(density) { 9.5.dp.toPx() }
    val fallbackCardHeightPx = with(density) { 94.dp.toPx() }

    fun baseOffsetOf(idx: Int): Float {
        var sum = 0f
        for (k in 0 until idx) {
            val h = itemHeights[k].takeIf { it > 0f } ?: fallbackCardHeightPx
            sum += h + cardGapPx
        }
        return sum
    }

    // Exact bottom padding so scrolling all the way down brings the final card right onto the top stack
    val bottomSpacerDp = if (stackingActive) {
        with(density) {
            if (viewportHeightPx > 0) {
                (viewportHeightPx.toDp() - topContentPadding - stackHeadroom - 104.dp).coerceAtLeast(240.dp)
            } else {
                340.dp
            }
        }
    } else {
        navBottom + 112.dp
    }

    Box(
        modifier = modifier.onSizeChanged { viewportHeightPx = it.height },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topContentPadding + stackHeadroom,
                    bottom = bottomSpacerDp,
                ),
            verticalArrangement = Arrangement.spacedBy(cardGap),
        ) {
            categories.forEachIndexed { index, cat ->
                val active = cat == selected
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .craftElement("${cat.label} category").settingsEntrance()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val cardH = placeable.height.toFloat().coerceAtLeast(1f)
                            itemHeights[index] = cardH
                            layout(placeable.width, placeable.height) {
                                if (!stackingActive) {
                                    placeable.place(0, 0)
                                    return@layout
                                }
                                // Placement-only dynamic zIndex (0 recompositions/re-measures):
                                // unstacked middle cards sit in front (100f), while both top-stacked
                                // and bottom-stacked cards layer cleanly back-to-front by depth.
                                val baseOffset = baseOffsetOf(index)
                                val naturalY = baseOffset - scrollState.value.toFloat()
                                val bottomAnchorY = (viewportHeightPx - bottomStackInsetPx - cardH)
                                    .coerceAtLeast(anchorTopPx + cardH + cardGapPx)
                                val bottomOverflow = if (viewportHeightPx > 0) {
                                    ((anchorTopPx + naturalY) - bottomAnchorY).coerceAtLeast(0f)
                                } else {
                                    0f
                                }
                                val dynamicZ = when {
                                    bottomOverflow > 0f -> 100f - bottomOverflow * 0.01f
                                    else -> 100f
                                }
                                placeable.place(0, 0, zIndex = dynamicZ)
                            }
                        }
                        .graphicsLayer {
                            if (!stackingActive) return@graphicsLayer
                            val cardH = itemHeights[index].takeIf { it > 0f } ?: fallbackCardHeightPx
                            val step = (cardH + cardGapPx).coerceAtLeast(1f)
                            val baseOffset = baseOffsetOf(index)
                            val scrollY = scrollState.value.toFloat()
                            val naturalY = baseOffset - scrollY

                            val bottomAnchorY = (viewportHeightPx - bottomStackInsetPx - cardH)
                                .coerceAtLeast(anchorTopPx + cardH + cardGapPx)
                            val screenTopY = anchorTopPx + naturalY

                            if (!scrollState.lastScrolledBackward && scrollState.canScrollForward && viewportHeightPx > 0 && screenTopY > bottomAnchorY) {
                                // Bottom stack (scrolling up / iOS Lock Screen deck): pin card behind upper cards with downward peeking edges
                                val passed = screenTopY - bottomAnchorY
                                val depth = passed / step
                                val clampedDepth = depth.coerceIn(0f, 3.5f)
                                val peekDrop = (clampedDepth - 0.085f * clampedDepth * clampedDepth) * peekStepPx
                                translationY = -passed + peekDrop
                                val scale = (1f - clampedDepth * 0.048f).coerceAtLeast(0.82f)
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                alpha = when {
                                    depth <= 2.25f -> 1f - depth * 0.145f
                                    depth < 3.35f -> (1f - 2.25f * 0.145f) * (1f - (depth - 2.25f) / 1.1f)
                                    else -> 0f
                                }
                            }
                        },
                ) {
                    IosNotificationCategoryCard(
                        category = cat,
                        optionCount = optionCounts[cat] ?: 0,
                        active = active,
                        dark = dark,
                        wide = wide,
                        strings = strings,
                        onClick = {
                            if (!stackingActive) {
                                onPick(cat)
                                return@IosNotificationCategoryCard
                            }
                            val cardH = itemHeights[index].takeIf { it > 0f } ?: fallbackCardHeightPx
                            val step = (cardH + cardGapPx).coerceAtLeast(1f)
                            val baseOffset = baseOffsetOf(index)
                            val naturalY = baseOffset - scrollState.value.toFloat()
                            val bottomAnchorY = (viewportHeightPx - bottomStackInsetPx - cardH)
                                .coerceAtLeast(anchorTopPx + cardH + cardGapPx)
                            val bottomDepth = if (viewportHeightPx > 0) {
                                ((anchorTopPx + naturalY) - bottomAnchorY).coerceAtLeast(0f) / step
                            } else {
                                0f
                            }
                            when {
                                !scrollState.lastScrolledBackward && scrollState.canScrollForward && bottomDepth > 1.25f -> {
                                    // Tapping a deeply bottom-stacked card smoothly pulls it up into clear view
                                    val target = (baseOffset - (bottomAnchorY - anchorTopPx)).coerceAtLeast(0f)
                                    scope.launch { scrollState.animateScrollTo(target.toInt()) }
                                }
                                else -> onPick(cat)
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * Brand-new 2-column Studio Prism Bento Hub for Settings on narrow screens:
 * pairs a live Studio Prism toggle banner, 2 instant quick controls (Theme & PDF Mode),
 * and a colorful 2-column Bento category grid with zero notification-deck overlap.
 */
@Composable
private fun StudioPrismSettingsBentoHub(
    settings: AppSettings,
    store: SettingsStore,
    topContentPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier,
    onPick: (Category) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val strings = com.pronotes.app.data.LocalAppStrings.current
    val dark = scheme.surface.luminance() < 0.45f
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val categories = com.pronotes.app.ui.craftOrder("Settings categories", Category.entries) { "${it.label} category" }
    val optionCounts = remember(categories) {
        categories.associateWith { cat -> SettingsSearchIndex.count { it.category == cat } }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = topContentPadding + 8.dp,
                bottom = navBottom + 108.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Live Studio Prism toggle card right at top of Settings Hub
        com.pronotes.app.ui.StudioPrismPreviewCard(
            enabled = settings.studioPrismUiExperimental,
            onToggle = {
                store.update { it.copy(studioPrismUiExperimental = !it.studioPrismUiExperimental) }
            },
        )

        // Instant Quick Controls 2-column Bento Row (Appearance + PDF Reading Mode)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val themeAccent = if (settings.themeMode == ThemeMode.NATURAL) scheme.primary else com.pronotes.app.ui.StudioPrism.berry(dark)
            val themeLabel = if (settings.themeMode == ThemeMode.NATURAL) {
                if (settings.naturalNight) "Natural · Night" else "Natural · Day"
            } else settings.themeMode.label
            val themeIcon = when (settings.themeMode) {
                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                ThemeMode.DARK -> Icons.Rounded.DarkMode
                ThemeMode.NATURAL -> Icons.Rounded.Eco
                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
            }
            StudioPrismQuickSettingTile(
                label = "APPEARANCE",
                value = themeLabel,
                icon = themeIcon,
                accent = themeAccent,
                dark = dark,
                onClick = {
                    store.update { cur ->
                        when {
                            cur.themeMode == ThemeMode.SYSTEM -> cur.copy(themeMode = ThemeMode.LIGHT)
                            cur.themeMode == ThemeMode.LIGHT -> cur.copy(themeMode = ThemeMode.DARK)
                            cur.themeMode == ThemeMode.DARK -> cur.copy(themeMode = ThemeMode.NATURAL, naturalNight = false)
                            cur.themeMode == ThemeMode.NATURAL && !cur.naturalNight -> cur.copy(naturalNight = true)
                            else -> cur.copy(themeMode = ThemeMode.SYSTEM, naturalNight = false)
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )

            val pdfAccent = when (settings.pdfDisplayMode) {
                com.pronotes.app.data.PdfDisplayMode.WARM -> com.pronotes.app.ui.StudioPrism.tangerine(dark)
                com.pronotes.app.data.PdfDisplayMode.DARK -> com.pronotes.app.ui.StudioPrism.periwinkle(dark)
                com.pronotes.app.data.PdfDisplayMode.LIGHT -> com.pronotes.app.ui.StudioPrism.mint(dark)
            }
            val nextPdf = settings.pdfDisplayMode.next()
            StudioPrismQuickSettingTile(
                label = "PDF READING",
                value = settings.pdfDisplayMode.label,
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                accent = pdfAccent,
                dark = dark,
                onClick = {
                    store.update {
                        it.copy(
                            pdfDisplayMode = nextPdf,
                            darkPdf = nextPdf == com.pronotes.app.data.PdfDisplayMode.DARK,
                        )
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }

        // Bold section heading (clean, no numeric count clutter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Text(
                text = "All settings",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = com.pronotes.app.ui.ProFonts.DisplaySerif,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = scheme.onSurface,
            )
        }

        // 2-column Bento grid of all Settings categories with playful jewel-tone cycle
        categories.withIndex().chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { (idx, cat) ->
                    StudioPrismCategoryBentoCard(
                        category = cat,
                        accent = if (com.pronotes.app.ui.LocalNatural.current) com.pronotes.app.ui.NaturalPalette.accent(idx, dark) else com.pronotes.app.ui.StudioPrism.accentAt(idx, dark),
                        optionCount = optionCounts[cat] ?: 0,
                        dark = dark,
                        strings = strings,
                        onClick = { onPick(cat) },
                        modifier = Modifier
                            .weight(1f)
                            .craftElement("${cat.label} category").settingsEntrance(),
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StudioPrismQuickSettingTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    dark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = if (com.pronotes.app.ui.LocalNatural.current) androidx.compose.ui.graphics.lerp(scheme.surface, accent, .08f) else scheme.surface.copy(alpha = if (dark) 0.90f else 0.97f),
        border = BorderStroke(1.15.dp, accent.copy(alpha = if (dark) 0.36f else 0.24f)),
        modifier = modifier
            .tactilePressScale(src, pressedScale = 0.97f)
            .clip(shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = if (dark) 0.16f else 0.10f),
                            accent.copy(alpha = if (dark) 0.06f else 0.03f),
                        ),
                    ),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (dark) 0.26f else 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                            letterSpacing = 0.85.sp,
                        ),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioPrismCategoryBentoCard(
    category: Category,
    accent: Color,
    optionCount: Int,
    dark: Boolean,
    strings: com.pronotes.app.data.AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(26.dp)
    Surface(
        shape = shape,
        color = if (LocalNatural.current) NaturalPalette.card(category.ordinal, dark) else scheme.surface.copy(alpha = if (dark) 0.90f else 0.97f),
        shadowElevation = if (LocalNatural.current && !com.pronotes.app.ui.LocalReduceEffects.current) 3.dp else 0.dp,
        border = BorderStroke(1.1.dp, accent.copy(alpha = if (dark) 0.30f else 0.20f)),
        modifier = modifier
            .height(124.dp)
            .tactilePressScale(src, pressedScale = 0.97f)
            .clip(shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = if (dark) 0.14f else 0.08f),
                            scheme.surface.copy(alpha = 0f),
                        ),
                    ),
                ),
        ) {
            com.pronotes.app.ui.StudioPrismDotMatrix(
                color = accent.copy(alpha = if (dark) 0.16f else 0.12f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 68.dp, height = 54.dp)
                    .padding(top = 10.dp, end = 10.dp),
                spacingDp = 9f,
                radiusDp = 1.1f,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (dark) 0.24f else 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    SettingsCategoryIcon(category, accent, 20.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = category.localizedLabel(strings),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = if (LocalNatural.current) NaturalPalette.accent(category.ordinal, dark) else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = category.localizedSub(strings),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun IosNotificationCategoryCard(
    category: Category,
    optionCount: Int,
    active: Boolean,
    dark: Boolean,
    wide: Boolean,
    strings: com.pronotes.app.data.AppStrings,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val accent = if (studioPrism) {
        com.pronotes.app.ui.StudioPrism.accentAt(category.ordinal, dark)
    } else {
        Color(category.tint)
    }
    // High-opacity surface; in Studio Prism mode use plush pastel tint + circular medallion + Editorial Serif + Monospace count
    val cardBg = when {
        com.pronotes.app.ui.LocalNatural.current -> NaturalPalette.card(category.ordinal, dark)
        studioPrism && active -> androidx.compose.ui.graphics.lerp(scheme.surface, accent, if (dark) 0.20f else 0.12f)
        studioPrism -> androidx.compose.ui.graphics.lerp(scheme.surface, accent, if (dark) 0.08f else 0.04f).copy(alpha = if (dark) 0.96f else 0.99f)
        active -> androidx.compose.ui.graphics.lerp(scheme.surfaceContainerHigh, if (dark) scheme.primary else accent, if (dark) 0.18f else 0.14f)
            .copy(alpha = 0.98f)
        dark -> scheme.surfaceContainerLow.copy(alpha = 0.98f)
        else -> androidx.compose.ui.graphics.lerp(scheme.surfaceContainerLowest, scheme.surfaceContainerHigh, 0.42f)
            .copy(alpha = 0.98f)
    }
    val borderStroke = when {
        studioPrism && active -> BorderStroke(1.35.dp, accent.copy(alpha = if (dark) 0.70f else 0.55f))
        studioPrism -> BorderStroke(1.1.dp, accent.copy(alpha = if (dark) 0.28f else 0.18f))
        dark -> BorderStroke(1.25.dp, Color.Black)
        active -> BorderStroke(
            1.25.dp,
            Brush.verticalGradient(listOf(accent.copy(alpha = 0.78f), accent.copy(alpha = 0.38f))),
        )
        else -> BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.09f))),
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource, pressedScale = if (studioPrism) 0.982f else 0.975f)
            .semantics { this.selected = active },
        shape = RoundedCornerShape(26.dp),
        color = cardBg,
        border = borderStroke,
        shadowElevation = when {
            studioPrism -> if (active) 5.dp else if (dark) 0.dp else 2.dp
            active -> 8.dp
            dark -> 2.dp
            else -> 5.dp
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (wide) 14.dp else 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (studioPrism) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (dark) 0.24f else 0.15f))
                        .border(1.dp, accent.copy(alpha = if (dark) 0.38f else 0.24f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val iconTint = if (dark) androidx.compose.ui.graphics.lerp(accent, Color.White, 0.25f) else accent
                    SettingsCategoryIcon(category, iconTint, 20.dp)
                }
            } else {
                // Minimal monochrome glyph (no bulky colored icon box in dark mode; ultra-clean minimal icon)
                val glyphTint = when {
                    active -> if (dark) scheme.primary else accent
                    dark -> scheme.onSurfaceVariant.copy(alpha = 0.62f)
                    else -> accent.copy(alpha = 0.85f)
                }
                SettingsCategoryIcon(category, glyphTint, 20.dp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        category.localizedLabel(strings),
                        style = if (studioPrism) {
                            MaterialTheme.typography.titleMedium.copy(
                                fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        } else {
                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    category.localizedSub(strings),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = if (active) accent else scheme.onSurfaceVariant.copy(alpha = 0.72f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Detail(
    c: Category,
    s: AppSettings,
    store: SettingsStore,
    onSupport: () -> Unit,
    onOpenGuide: () -> Unit,
    onPickCategory: (Category) -> Unit = {},
    topContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    scrollToTopTick: Int = 0,
) {
    val context = LocalContext.current
    fun up(block: (AppSettings) -> AppSettings) = store.update(block)
    val detailListState = rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0) detailListState.animateScrollToItem(0)
    }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        state = detailListState,
        modifier = Modifier.craftElement("Settings list", isContainer = true).fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(top = topContentPadding, bottom = 108.dp),
    ) {
        item(key = "category-heading") {
            val strings = com.pronotes.app.data.LocalAppStrings.current
            val studioPrismHead = com.pronotes.app.ui.LocalStudioPrismUi.current
            val isDarkHead = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val headAccent = if (studioPrismHead) com.pronotes.app.ui.StudioPrism.accentAt(c.ordinal, isDarkHead) else Color(c.tint)
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!isDarkHead || studioPrismHead) {
                        Box(
                            Modifier
                                .size(if (studioPrismHead) 48.dp else 44.dp)
                                .background(
                                    headAccent.copy(alpha = if (isDarkHead) 0.24f else 0.15f),
                                    if (studioPrismHead) CircleShape else RoundedCornerShape(14.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            SettingsCategoryIcon(c, headAccent, 22.dp)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            c.localizedLabel(strings),
                            style = if (studioPrismHead) {
                                MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = com.pronotes.app.ui.ProFonts.DisplaySerif,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                MaterialTheme.typography.headlineSmall
                            },
                            fontWeight = if (studioPrismHead) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(c.localizedSub(strings), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(Category.entries, key = { it.name }) { itemCat ->
                        val chipAccent = if (studioPrismHead) com.pronotes.app.ui.StudioPrism.accentAt(itemCat.ordinal, isDarkHead) else Color(itemCat.tint)
                        AppChip(
                            selected = itemCat == c,
                            onClick = { onPickCategory(itemCat) },
                            label = itemCat.localizedLabel(strings),
                            tint = chipAccent,
                        )
                    }
                }
            }
        }
        item {
            when (c) {
                Category.STYLUS -> {
                    Section("Drawing") {
                        Toggle("Draw with stylus only", "Fingers scroll and zoom, they never draw", s.stylusOnly) { v -> up { it.copy(stylusOnly = v) } }
                        Toggle("Palm rejection", "Ignore touches right after the pen", s.palmRejection) { v -> up { it.copy(palmRejection = v) } }
                        Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            AppSliderRow(
                                title = "Touch sensitivity",
                                valueText = "${(s.touchSensitivity * 100).toInt()}%",
                                value = s.touchSensitivity.coerceIn(0.4f, 2.0f),
                                valueRange = 0.4f..2.0f,
                                onValueChange = { v -> up { it.copy(touchSensitivity = v.coerceIn(0.4f, 2.0f)) } },
                            )
                        }
                        Toggle("Haptic feedback", "Small buzz on shapes, selection and page add", s.haptics) { v -> up { it.copy(haptics = v) } }
                        Toggle("Pen touch tick", "A light tick when the pen lands", s.penHaptics) { v -> up { it.copy(penHaptics = v) } }
                    }
                    Section("Paper feel & sounds") {
                        Toggle("Writing sound", "A soft pencil-on-paper sound that follows your speed", s.paperSound) { v -> up { it.copy(paperSound = v) } }
                        Toggle("Book page-flip sound", "Realistic paper rustle & page turn sound in Reading Mode", s.bookFlipSound) { v -> up { it.copy(bookFlipSound = v) } }
                        if (s.paperSound || s.bookFlipSound) {
                            Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                                AppSliderRow(
                                    title = "Paper & page-flip volume",
                                    valueText = "${(s.paperVolume * 100).toInt()}%",
                                    value = s.paperVolume,
                                    valueRange = 0.05f..1f,
                                    onValueChange = { v -> up { it.copy(paperVolume = v) } },
                                )
                            }
                        }
                        Toggle("Paper haptics", "Tiny ticks as you write, like paper grain", s.paperHaptics) { v -> up { it.copy(paperHaptics = v) } }
                    }
                    Section("Stylus behaviour") {
                        Choice(
                            title = "Button click delay",
                            value = s.penClickDelay.label,
                            options = PenClickDelay.entries.map { it.label },
                            subtitle = "Timing window to distinguish single vs. double button clicks",
                        ) { i -> up { it.copy(penClickDelay = PenClickDelay.entries[i]) } }
                        Toggle("Hover preview", "Show where the pen tip will touch before writing", s.hoverCursor) { v -> up { it.copy(hoverCursor = v) } }
                        val hoverScope = rememberCoroutineScope()
                        val hoverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                            if (uri != null) {
                                hoverScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    val savedPath = runCatching {
                                        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
                                        val maxSide = maxOf(raw.width, raw.height)
                                        val scaled = if (maxSide > 192) {
                                            val f = 192f / maxSide
                                            android.graphics.Bitmap.createScaledBitmap(raw, (raw.width * f).toInt().coerceAtLeast(16), (raw.height * f).toInt().coerceAtLeast(16), true)
                                        } else raw
                                        val outFile = File(context.filesDir, "custom_hover_icon_${System.currentTimeMillis()}.png")
                                        FileOutputStream(outFile).use { scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                                        if (scaled !== raw) scaled.recycle()
                                        raw.recycle()
                                        outFile.absolutePath
                                    }.getOrNull()
                                    if (savedPath != null) {
                                        up { it.copy(customHoverIconPath = savedPath, hoverCursor = true) }
                                    }
                                }
                            }
                        }
                        val customBmp = remember(s.customHoverIconPath) {
                            if (s.customHoverIconPath.isNotBlank() && File(s.customHoverIconPath).exists()) {
                                runCatching { BitmapFactory.decodeFile(s.customHoverIconPath)?.asImageBitmap() }.getOrNull()
                            } else null
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { hoverPicker.launch("image/*") }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (customBmp != null) {
                                    Image(customBmp, contentDescription = "Custom hover icon", contentScale = ContentScale.Fit, modifier = Modifier.size(32.dp))
                                } else {
                                    Icon(Icons.Outlined.Image, contentDescription = null, tint = ProButtonPalette.ElectricBlue, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Custom hover icon", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                                Text(
                                    if (customBmp != null) "Custom image active · Tap to change" else "Import any PNG or photo as your stylus hover cursor",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (customBmp != null) {
                                TextButton(onClick = { up { it.copy(customHoverIconPath = "") } }) {
                                    Text("Reset")
                                }
                            }
                        }
                        if (customBmp != null) {
                            Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                                AppSliderRow(
                                    title = "Hover icon size",
                                    valueText = "${s.hoverIconSizeDp.toInt()} dp",
                                    value = s.hoverIconSizeDp.coerceIn(14f, 64f),
                                    valueRange = 14f..64f,
                                    onValueChange = { v -> up { it.copy(hoverIconSizeDp = v.coerceIn(14f, 64f)) } },
                                )
                            }
                        }
                    }
                    Section("Handwriting") {
                        Toggle(
                            "Dynamic bold for large handwriting",
                            "Automatically bold larger headings during handwriting conversion",
                            s.toolDefaults.dynamicBoldHandwriting,
                        ) { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(dynamicBoldHandwriting = v)) } }
                        Toggle(
                            "Auto spell check",
                            "Automatically correct typos in converted handwriting and typed notes",
                            s.toolDefaults.autoSpellCheck,
                        ) { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(autoSpellCheck = v)) } }
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            val activeAutoFont = remember(s.toolDefaults.autoScript) {
                                com.pronotes.app.editor.TextFont.entries.find { it.name == s.toolDefaults.autoScript }
                                    ?: com.pronotes.app.editor.TextFont.CURSIVE
                            }
                            com.pronotes.app.editor.CustomHandwritingFontPicker(
                                selectedPath = s.toolDefaults.customHandwritingFontPath,
                                fgColor = MaterialTheme.colorScheme.onSurface,
                                selectedFont = activeAutoFont,
                                onSelectFont = { font ->
                                    up { it.copy(toolDefaults = it.toolDefaults.copy(autoScript = font.name, customHandwritingFontPath = "")) }
                                },
                                onSelect = { path ->
                                    up { it.copy(toolDefaults = it.toolDefaults.copy(customHandwritingFontPath = path)) }
                                },
                            )
                        }
                    }
                    PerToolDefaultsSection(s, { up(it) })
                    PensSection(store)
                }
                Category.GESTURES -> {
                    Section("Eraser behaviour") {
                        Segmented(EraserMode.entries.map { it.label }, s.eraserMode.ordinal) { i ->
                            up { it.copy(eraserMode = EraserMode.entries[i]) }
                        }
                        Toggle("Auto-switch back to pen", "Return to your previous tool as soon as you lift the eraser", s.eraserAutoSwitch) { v ->
                            up { it.copy(eraserAutoSwitch = v) }
                        }
                        Toggle("Scribble to erase", "Scrub back and forth with the pen to erase ink or words", s.scribbleToErase) { v ->
                            up { it.copy(scribbleToErase = v) }
                        }
                        if (s.scribbleToErase) {
                            Text(
                                "Scribble sensitivity",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 2.dp),
                            )
                            Segmented(ScribbleSensitivity.entries.map { it.label }, s.scribbleSensitivity.ordinal) { i ->
                                up { it.copy(scribbleSensitivity = ScribbleSensitivity.entries[i]) }
                            }
                        }
                    }
                    Section("What the eraser erases") {
                        val ef = s.eraserFilter
                        FlowRow(
                            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            com.pronotes.app.ui.CheckboxFilterPill(
                                checked = ef.ink && !s.eraseHighlighterOnly,
                                label = "Pen Ink",
                                onCheckedChange = { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(ink = !ef.ink)) } },
                                accent = Color(0xFF2563EB),
                            )
                            com.pronotes.app.ui.CheckboxFilterPill(
                                checked = ef.highlighter || s.eraseHighlighterOnly,
                                label = "Highlighter",
                                onCheckedChange = {
                                    val next = !ef.highlighter
                                    up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(highlighter = next)) }
                                },
                                accent = Color(0xFFF59E0B),
                            )
                            com.pronotes.app.ui.CheckboxFilterPill(
                                checked = ef.shapes && !s.eraseHighlighterOnly,
                                label = "Shapes & Fills",
                                onCheckedChange = { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(shapes = !ef.shapes)) } },
                                accent = Color(0xFF8B5CF6),
                            )
                            com.pronotes.app.ui.CheckboxFilterPill(
                                checked = ef.text && !s.eraseHighlighterOnly,
                                label = "Text & Write Boxes",
                                onCheckedChange = { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(text = !ef.text)) } },
                                accent = Color(0xFF06B6D4),
                            )
                            com.pronotes.app.ui.CheckboxFilterPill(
                                checked = ef.stickyAndTape && !s.eraseHighlighterOnly,
                                label = "Sticky notes & masking tape",
                                onCheckedChange = { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(stickyAndTape = !ef.stickyAndTape)) } },
                                accent = Color(0xFFEC4899),
                            )
                            com.pronotes.app.ui.CheckboxFilterPill(
                                checked = ef.tablesAndCharts && !s.eraseHighlighterOnly,
                                label = "Tables & Charts",
                                onCheckedChange = { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(tablesAndCharts = !ef.tablesAndCharts)) } },
                                accent = Color(0xFF10B981),
                            )
                            com.pronotes.app.ui.CheckboxFilterPill(
                                checked = ef.images && !s.eraseHighlighterOnly,
                                label = "Images & Stickers",
                                onCheckedChange = { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(images = !ef.images)) } },
                                accent = Color(0xFFFF6B35),
                            )
                        }
                        Toggle("Erase highlighter only", "Quickly restrict erasing to highlighter strokes only", s.eraseHighlighterOnly) { v ->
                            up {
                                it.copy(
                                    eraseHighlighterOnly = v,
                                    eraserFilter = if (v) it.eraserFilter.copy(highlighter = true) else it.eraserFilter,
                                )
                            }
                        }
                        Text(
                            "Locked sticky notes and elements locked via Lasso are always protected from erasing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    Section("Pen gestures") {
                        Toggle("Draw and hold for shapes", "Hold the pen still at the end of a line", s.holdToShape) { v -> up { it.copy(holdToShape = v) } }
                        Toggle("Circle to select", "Draw a closed shape around content, then press and hold any part of that shape", s.circleToLasso) { v -> up { it.copy(circleToLasso = v) } }
                    }
                    Section("Finger gestures") {
                        Toggle("Tap to undo / redo", "Two-finger tap undo, three-finger tap redo", s.fingerTapUndo) { v -> up { it.copy(fingerTapUndo = v) } }
                        Toggle("Double-tap to zoom", "Double-tap with one finger", s.doubleTapZoom) { v -> up { it.copy(doubleTapZoom = v) } }
                    }
                }
                Category.PAGES -> {
                    Section("Pages & Swiping") {
                        Text(
                            "SCROLL DIRECTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                        )
                        Segmented(ScrollDirection.entries.map { it.label }, s.scroll.ordinal) { i ->
                            up { it.copy(scroll = ScrollDirection.entries[i]) }
                        }
                        Toggle("Full page mode", "Stretch notebook pages edge-to-edge horizontally and vertically in both portrait and landscape", s.fullPageMode) { v -> up { it.copy(fullPageMode = v) } }
                        Toggle("Swipe to add a page", "Swipe past the last page to add a new page", s.pullToAddPage) { v -> up { it.copy(pullToAddPage = v) } }
                        Toggle("Page numbers", "Show a number under each page", s.pageNumbers) { v -> up { it.copy(pageNumbers = v) } }
                        Text(
                            "PDF READING MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 10.dp),
                        )
                        Segmented(
                            com.pronotes.app.data.PdfDisplayMode.entries.map { it.label },
                            s.pdfDisplayMode.ordinal,
                        ) { i ->
                            val picked = com.pronotes.app.data.PdfDisplayMode.entries[i]
                            up { it.copy(pdfDisplayMode = picked, darkPdf = picked == com.pronotes.app.data.PdfDisplayMode.DARK) }
                        }
                        Text(
                            s.pdfDisplayMode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                        )
                        Toggle("Keep screen on", "While a notebook is open", s.keepScreenOn) { v -> up { it.copy(keepScreenOn = v) } }
                    }
                    Section("Paper colour") {
                        FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PaperTint.entries.forEach { t ->
                                Swatchy(Color(t.argb), t.label, s.paperTint == t) { up { it.copy(paperTint = t) } }
                            }
                        }
                    }
                    Section("New notebooks") {
                        val presets = PagePreset.entries.filter { it != PagePreset.CUSTOM }
                        Choice(
                            "Page size",
                            if (s.defaultPreset.recommended) "${s.defaultPreset.label} (Recommended)" else s.defaultPreset.label,
                            presets.map { if (it.recommended) "${it.label} (Recommended)" else it.label },
                        ) { i -> up { it.copy(defaultPreset = presets[i]) } }
                        Toggle("Landscape", "Pages wider than tall", s.defaultLandscape) { v -> up { it.copy(defaultLandscape = v) } }
                        Toggle("Cover as first page", "Write on the cover of new notebooks", s.defaultCoverPage) { v -> up { it.copy(defaultCoverPage = v) } }
                    }
                    Section("Default template") {
                        FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PaperStyle.pickerEntries.forEach { p ->
                                val sel = s.defaultPaper == p
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { up { it.copy(defaultPaper = p) } }) {
                                    PaperPreview(
                                        p,
                                        Modifier
                                            .size(width = 60.dp, height = 84.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(
                                                if (sel) 2.dp else 0.75.dp,
                                                if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(6.dp),
                                            ),
                                        tint = s.paperTint.argb,
                                    )
                                    Text(p.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                Category.TOOLBAR -> {
                    Section("Toolbar") {
                        Choice("Background color", s.toolbarPaper.label, ToolbarPaper.entries.map { it.label }) { i ->
                            up { it.copy(toolbarPaper = ToolbarPaper.entries[i]) }
                        }
                        Segmented(ToolbarStyle.entries.map { it.label }, s.toolbarStyle.ordinal) { i ->
                            val nextStyle = ToolbarStyle.entries[i]
                            up {
                                val nextDock = if (nextStyle == ToolbarStyle.FIXED_BAR && it.toolbarDock == ToolbarDock.FREE) ToolbarDock.TOP else it.toolbarDock
                                it.copy(toolbarStyle = nextStyle, toolbarDock = nextDock)
                            }
                        }
                        Choice("Position", s.toolbarDock.label, ToolbarDock.entries.map { it.label }) { i ->
                            val nextDock = ToolbarDock.entries[i]
                            val defaultPos = when (nextDock) {
                                ToolbarDock.TOP -> "0.5,0.03"
                                ToolbarDock.BOTTOM, ToolbarDock.FREE -> "0.5,0.88"
                                ToolbarDock.LEFT -> "0.02,0.5"
                                ToolbarDock.RIGHT -> "0.94,0.5"
                            }
                            up {
                                val nextStyle = if (nextDock == ToolbarDock.FREE && it.toolbarStyle == ToolbarStyle.FIXED_BAR) ToolbarStyle.FLOATING_PILL else it.toolbarStyle
                                it.copy(toolbarDock = nextDock, toolbarStyle = nextStyle, toolbarPos = defaultPos)
                            }
                        }
                        Segmented(ToolbarSize.entries.map { it.label }, s.toolbarSize.ordinal) { i -> up { it.copy(toolbarSize = ToolbarSize.entries[i]) } }
                        Toggle("Hover tool name labels", "Show a floating tool badge when hovering with a pen or pointer", s.showHoverTooltips) { v -> up { it.copy(showHoverTooltips = v) } }
                    }
                    Section("Tools in the toolbar") {
                        ToolbarEditor(s.toolbarTools) { spec -> up { it.copy(toolbarTools = spec) } }
                        Info("Drag the toolbar handle inside the editor to reposition it anywhere, or reorder tools above.")
                    }
                    Section("Workspace & Study Timer") {
                        Toggle(
                            "Open where you left off",
                            "Reopen the last visited note or Settings screen on launch",
                            s.openWhereYouLeft,
                        ) { v -> up { it.copy(openWhereYouLeft = v) } }
                        Toggle("Notebook tabs", "Keep several notebooks open and switch between them", s.showTabs) { v -> up { it.copy(showTabs = v) } }
                        Toggle("Study timer", "Track focused study sessions in the top bar", s.studyTimer) { v -> up { it.copy(studyTimer = v) } }
                        if (s.studyTimer) {
                            val pomos = listOf(15, 25, 45)
                            Choice("Focus Pomodoro length", "${s.pomodoroMinutes} min", pomos.map { "$it min" }) { i -> up { it.copy(pomodoroMinutes = pomos[i]) } }
                        }
                        val notifPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                            androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                        ) { granted ->
                            if (granted) {
                                up { it.copy(liveActivities = true) }
                            }
                        }
                        Toggle(
                            "Live Activities (Now Bar & Live Alerts)",
                            "Show a quick-resume live pill in Samsung Now Bar, OnePlus Live Alerts, and Android Live Updates after leaving the app",
                            s.liveActivities,
                        ) { enabled ->
                            if (enabled) {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                    androidx.core.content.ContextCompat.checkSelfPermission(
                                        context,
                                        android.Manifest.permission.POST_NOTIFICATIONS,
                                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    up { it.copy(liveActivities = true) }
                                }
                            } else {
                                up { it.copy(liveActivities = false) }
                                com.pronotes.app.data.LiveActivityManager.dismiss(context)
                            }
                        }
                    }
                }
                Category.LOOK -> {
                    Section("Library companion") {
                        com.pronotes.app.ui.PetChoices(s.companionPet) { pet -> up { it.copy(companionPet = pet) } }
                    }
                    Section("Theme") {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { mode ->
                                        val selected = s.themeMode == mode
                                        val colors = MaterialTheme.colorScheme
                                        Surface(
                                            selected = selected,
                                            onClick = { up { it.copy(themeMode = mode) } },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(18.dp),
                                            color = when {
                                                mode == ThemeMode.NATURAL && s.naturalNight -> Color(0xFF0A0E0C)
                                                mode == ThemeMode.NATURAL -> Color(0xFFFFE58A)
                                                selected -> colors.primaryContainer
                                                else -> colors.surfaceContainer
                                            },
                                            contentColor = when {
                                                mode == ThemeMode.NATURAL && s.naturalNight -> Color(0xFF5FEBB0)
                                                mode == ThemeMode.NATURAL -> Color(0xFF0E332A)
                                                selected -> colors.onPrimaryContainer
                                                else -> colors.onSurface
                                            },
                                            border = if (selected) BorderStroke(2.dp, colors.primary) else null,
                                        ) {
                                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (mode == ThemeMode.NATURAL) Icon(Icons.Rounded.Eco, null, Modifier.size(30.dp))
                                                else Icon(when (mode) {
                                                    ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                                                    else -> Icons.Rounded.LightMode
                                                }, null, Modifier.size(30.dp))
                                                Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                            if (s.themeMode == ThemeMode.NATURAL) {
                                Spacer(Modifier.height(4.dp))
                                Segmented(listOf("Natural Day", "Natural Night (Black)"), if (s.naturalNight) 1 else 0) { idx ->
                                    up { it.copy(naturalNight = idx == 1) }
                                }
                            }
                        }
                    }
                    Section("Text & Gradient Colors") {
                        Toggle(
                            "Gradient headings",
                            "Apply smooth color gradients across headlines and screen titles",
                            s.gradientTitles,
                        ) { v -> up { it.copy(gradientTitles = v) } }
                        Toggle(
                            "Colorful UI accents",
                            "Use vibrant palette accents across tabs, chips, and categories",
                            s.colorfulUiText,
                        ) { v -> up { it.copy(colorfulUiText = v) } }
                        Toggle(
                            "Tint workspace wallpaper",
                            "Blend a soft warm-cool color wash over custom background photos",
                            s.tintPhotos,
                        ) { v -> up { it.copy(tintPhotos = v) } }
                    }
                    Section("Color themes") {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            UiColorScheme.entries.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pair.forEach { scheme ->
                                        val selected = s.themeMode != ThemeMode.NATURAL && s.uiColorScheme == scheme
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                )
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(14.dp),
                                                )
                                                .clickable {
                                                    up {
                                                        it.copy(
                                                            uiColorScheme = scheme,
                                                            themeMode = when {
                                                                scheme == UiColorScheme.MINIMAL_DARK -> ThemeMode.DARK
                                                                it.themeMode == ThemeMode.NATURAL -> ThemeMode.LIGHT
                                                                else -> it.themeMode
                                                            },
                                                        )
                                                    }
                                                }
                                                .padding(12.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                // Preview swatch trio (light surface, dark surface, primary seed)
                                                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                                    Box(
                                                        Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(scheme.lightBg))
                                                            .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
                                                    )
                                                    Box(
                                                        Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(scheme.darkBg))
                                                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                                    )
                                                    Box(
                                                        Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(scheme.seedPrimary))
                                                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                                                    )
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        scheme.label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        scheme.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Section("Typography") {
                        FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppFont.entries.forEach { f ->
                                AppChip(
                                    selected = s.appFont == f,
                                    onClick = { up { it.copy(appFont = f) } },
                                    label = f.label,
                                    tint = ProButtonPalette.ElectricBlue,
                                )
                            }
                        }
                        Info("Pairs editorial serif titles, crisp sans actions, and tabular monospace metrics across the workspace.")
                    }
                    Section("Accent & Desk") {
                        FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AccentColor.entries.forEach { a ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { up { it.copy(accent = a) } }) {
                                    Box(
                                        Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(Color(a.argb), Color(a.argb2))))
                                            .border(if (s.accent == a) 2.5.dp else 1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = if (s.accent == a) 1f else 0.2f), CircleShape),
                                    )
                                    Text(a.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DeskColor.entries.forEach { d -> Swatchy(Color(d.argb), d.label, s.deskColor == d) { up { it.copy(deskColor = d) } } }
                        }
                    }
                    Section("App icon & dark mode icon") {
                        Info("Adaptive Auto switches between light & dark mode icons automatically. Pick a custom launcher icon below:")
                        FlowRow(
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            com.pronotes.app.data.AppIconStyle.entries.forEach { iconStyle ->
                                val active = s.appIcon == iconStyle
                                val iconInteraction = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .tactilePressScale(iconInteraction, pressedScale = 0.94f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        )
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(16.dp),
                                        )
                                        .clickable(
                                            interactionSource = iconInteraction,
                                            indication = androidx.compose.foundation.LocalIndication.current,
                                        ) {
                                            up { it.copy(appIcon = iconStyle) }
                                            com.pronotes.app.ui.AppIconManager.apply(context, iconStyle, allowLauncherRefresh = true)
                                            Toast.makeText(context, "Launcher icon: ${iconStyle.label}", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(iconStyle.previewBg))
                                            .border(1.dp, Color(iconStyle.previewAccent).copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(iconStyle.previewFg)),
                                        )
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(iconStyle.previewAccent)),
                                        )
                                    }
                                    Column {
                                        Text(iconStyle.label, style = MaterialTheme.typography.labelLarge, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold)
                                        Text(iconStyle.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    Section("Screen background wallpaper") {
                        val bgScope = rememberCoroutineScope()
                        val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                            if (uri != null) {
                                bgScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    val saved = runCatching {
                                        val outFile = File(context.filesDir, "workspace_bg_${System.currentTimeMillis()}.img")
                                        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                                            FileOutputStream(outFile).use { output -> input.copyTo(output) }
                                            true
                                        } ?: false
                                        if (copied && outFile.exists() && outFile.length() > 0L) {
                                            outFile.absolutePath
                                        } else null
                                    }.getOrNull()
                                    if (saved != null) {
                                        up { it.copy(workspaceBgImage = saved) }
                                    }
                                }
                            }
                        }
                        val hasBg = s.workspaceBgImage.isNotBlank() && File(s.workspaceBgImage).exists()
                        val bgThumb = remember(s.workspaceBgImage) {
                            if (hasBg) runCatching {
                                val dec = BitmapFactory.Options().apply { inSampleSize = 4 }
                                BitmapFactory.decodeFile(s.workspaceBgImage, dec)?.asImageBitmap()
                            }.getOrNull() else null
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { bgPicker.launch("image/*") }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (bgThumb != null) {
                                    Image(bgThumb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Documents & outer UI background", fontWeight = FontWeight.Medium)
                                Text(
                                    if (hasBg) "Custom image active across library & settings (pages stay untouched)"
                                    else "Choose a photo or texture for Documents, Settings, and Reader Hub",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (hasBg) {
                                IconButton(onClick = { up { it.copy(workspaceBgImage = "") } }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove wallpaper", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        if (hasBg) {
                            Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                                AppSliderRow(
                                    title = "Background visibility",
                                    valueText = "${(s.workspaceBgOpacity * 100).toInt()}%",
                                    value = s.workspaceBgOpacity.coerceIn(0.1f, 0.85f),
                                    valueRange = 0.1f..0.85f,
                                    onValueChange = { v -> up { it.copy(workspaceBgOpacity = v.coerceIn(0.1f, 0.85f)) } },
                                )
                            }
                        }
                    }
                }
                Category.SHELVES -> {
                    com.pronotes.app.ui.StudioPrismPreviewCard(
                        enabled = s.studioPrismUiExperimental,
                        onToggle = { enabled -> up { it.copy(studioPrismUiExperimental = enabled) } },
                    )
                    Section("Studio & UI Style") {
                        Toggle("Scroll stacking", "Layer cards near the bottom while scrolling down.", s.scrollStacking) { value -> up { it.copy(scrollStacking = value) } }
                        Toggle("Quick pen boxes", "Save up to ten tools per box. Tap an active slot to edit, hold to manage, and drag the grip to move.", s.quickPens) { value -> up { it.copy(quickPens = value) } }
                        Toggle("Both sides", "Show up to ten custom pen or highlighter slots on each side.", s.twoPenBoxes) { value -> up { it.copy(twoPenBoxes = value) } }
                        Toggle("Separate pens per document", "Keep different shortcuts for each notebook and PDF.", s.localPens) { value -> up { it.copy(localPens = value) } }
                        Toggle("Tint photo backgrounds", "Blend a soft yellow, blue and pink wash over workspace photos.", s.tintPhotos) { value -> up { it.copy(tintPhotos = value) } }
                        Toggle(
                            "Material 3 Expressive",
                            "Playful spring physics, extra-rounded pill containers, and emphasized typography",
                            s.material3ExpressiveExperimental,
                        ) { enabled -> up { it.copy(material3ExpressiveExperimental = enabled) } }
                        Toggle(
                            "Workbench (Experimental)",
                            "Show the pickaxe in screen top bars — long-press it to rearrange, resize, tint, or hide controls",
                            s.proCraftEnabled,
                        ) { enabled -> up { it.copy(proCraftEnabled = enabled) } }
                        Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            AppSliderRow(
                                title = "Corner roundness",
                                valueText = "${s.cornerRoundnessDp.toInt()} dp",
                                value = s.cornerRoundnessDp.coerceIn(8f, 32f),
                                valueRange = 8f..32f,
                                onValueChange = { v -> up { it.copy(cornerRoundnessDp = v.coerceIn(8f, 32f)) } },
                            )
                        }
                    }
                    Section("Library & bookshelf themes") {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "DOCUMENTS LIBRARY SHELF",
                                style = com.pronotes.app.ui.ProFontVoice.microMeta(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.pronotes.app.data.LibraryShelfTheme.entries.forEach { theme ->
                                    AppChip(
                                        selected = s.libraryShelfTheme == theme,
                                        onClick = { up { it.copy(libraryShelfTheme = theme, libraryListView = false) } },
                                        label = theme.label,
                                        tint = ProButtonPalette.VibrantOrange,
                                    )
                                }
                            }
                        }
                        Info("Shelf themes apply to Documents. Reading uses a PDF gallery.")
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Toggle(
                            "Progress tracker on home",
                            "Show the optional goal & reading progress tracker on Documents (off by default)",
                            s.showProgressTracker,
                        ) { v -> up { it.copy(showProgressTracker = v) } }
                    }
                }
                Category.PERFORMANCE -> {
                    Section("Performance & Refresh Rate") {
                        Segmented(PerformanceMode.entries.map { it.label }, s.performanceMode.ordinal) { i ->
                            up { it.copy(performanceMode = PerformanceMode.entries[i]) }
                        }
                        val perfDesc = when (s.performanceMode) {
                            PerformanceMode.BATTERY_SAVER -> "Battery saver: reduced motion, 2.4 s autosave intervals, 1-page PDF prefetch, and compact cover thumbnails."
                            PerformanceMode.BALANCED -> "Balanced: crisp spring animations, 3-page PDF prefetch, balanced cover resolution, and 1.2 s debounced saves."
                            PerformanceMode.MAXIMUM -> "Maximum: snappiest spring physics, 5-page PDF & book prefetch, full-res GPU-uploaded covers, and instant responsiveness."
                        }
                        Info(perfDesc)
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        val refreshInfo = remember(s.screenRefreshRate) {
                            com.pronotes.app.ui.DisplayRefreshController.inspectContext(context)
                        }
                        Text(
                            "SCREEN REFRESH RATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 10.dp),
                        )
                        FlowRow(
                            Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val maxDetected = refreshInfo.maxSupportedHz.roundToInt()
                            val options = ScreenRefreshRate.entries.filter { opt ->
                                opt == ScreenRefreshRate.AUTO_MAX ||
                                    opt.targetHz <= refreshInfo.maxSupportedHz + 2f ||
                                    maxDetected <= 60
                            }
                            options.forEach { rateOpt ->
                                val chipLabel = if (rateOpt == ScreenRefreshRate.AUTO_MAX && maxDetected > 60) {
                                    "Max (${maxDetected} Hz)"
                                } else {
                                    rateOpt.label
                                }
                                AppChip(
                                    selected = s.screenRefreshRate == rateOpt,
                                    onClick = { up { it.copy(screenRefreshRate = rateOpt) } },
                                    label = chipLabel,
                                    tint = ProButtonPalette.ElectricBlue,
                                )
                            }
                        }
                        val activeHz = refreshInfo.activeHz.roundToInt()
                        val maxHz = refreshInfo.maxSupportedHz.roundToInt()
                        Info(
                            if (maxHz > 60) {
                                "Panel supports ${refreshInfo.distinctRatesHz.joinToString(" / ") { "${it} Hz" }} (active ${activeHz} Hz, max ${maxHz} Hz). Auto Max unlocks 120 Hz / 144 Hz+ across canvas, menus, and scrolling."
                            } else {
                                "Automatically unlocks the highest display refresh rate supported by your device (90 Hz, 120 Hz, 144 Hz+)."
                            },
                        )
                    }
                    Section("Visual Smoothness & Motion") {
                        Toggle("Live blur", "Soften menus, reading chrome, and panels on Android 12 or later", s.liveBlur) { enabled ->
                            up { it.copy(liveBlur = enabled, topScrollBlur = enabled) }
                        }
                        Toggle("Scroll stacking", "Stack cards at the lower edge when scrolling down", s.scrollStacking) { value -> up { it.copy(scrollStacking = value) } }
                        Toggle(
                            stringResource(R.string.setting_reduce_effects),
                            stringResource(R.string.setting_reduce_effects_sub),
                            s.reduceEffects,
                        ) { v -> up { it.copy(reduceEffects = v) } }
                        Toggle(
                            "Remove animations",
                            "Disable transitions, page-turn motion, and animated effects across the app",
                            s.removeAnimations,
                        ) { enabled -> up { it.copy(removeAnimations = enabled) } }
                    }
                }
                Category.LANGUAGE -> {
                    val strings = com.pronotes.app.data.LocalAppStrings.current
                    val scope = rememberCoroutineScope()
                    var showAppLangPicker by remember { mutableStateOf(false) }
                    var showHwLangPicker by remember { mutableStateOf(false) }
                    val activeAppLang = remember(s.appLanguage) { com.pronotes.app.data.AppLanguages.findByTag(s.appLanguage) }
                    val activeHwLang = remember(s.toolDefaults.handwritingLanguage) {
                        com.pronotes.app.editor.HandwritingRecognizer.findLanguage(s.toolDefaults.handwritingLanguage)
                    }
                    val installedUiPacks by com.pronotes.app.data.LanguagePackManager.installedTags.collectAsStateWithLifecycle()
                    val downloadedPacks by com.pronotes.app.editor.HandwritingRecognizer.downloadedTags.collectAsStateWithLifecycle()

                    androidx.compose.runtime.LaunchedEffect(context) {
                        com.pronotes.app.data.LanguagePackManager.refreshInstalled(context)
                        com.pronotes.app.editor.HandwritingRecognizer.refreshDownloadedModels()
                    }

                    Section(strings.appDisplayLanguage) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAppLangPicker = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Translate,
                                contentDescription = null,
                                tint = ProButtonPalette.ElectricBlue,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (activeAppLang.tag.isEmpty()) strings.systemDefault else activeAppLang.nativeName,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "English built-in · ${installedUiPacks.size} optional packs downloaded",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        val readyUiOptions = remember(installedUiPacks) {
                            com.pronotes.app.data.AppLanguages.ALL.filter { it.builtIn || it.tag in installedUiPacks }
                        }
                        FlowRow(
                            Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            readyUiOptions.forEach { opt ->
                                AppChip(
                                    selected = s.appLanguage.equals(opt.tag, ignoreCase = true),
                                    onClick = { up { it.copy(appLanguage = opt.tag) } },
                                    label = if (opt.tag.isEmpty()) strings.systemDefault else opt.nativeName,
                                    tint = ProButtonPalette.ElectricBlue,
                                )
                            }
                            AppChip(
                                selected = false,
                                onClick = { showAppLangPicker = true },
                                label = "Download languages (25+ packs)…",
                                tint = ProButtonPalette.Violet,
                            )
                        }
                        if (installedUiPacks.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${installedUiPacks.size} pack(s) downloaded",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = {
                                    com.pronotes.app.data.LanguagePackManager.clearAllPacks(context)
                                    if (!com.pronotes.app.data.AppLanguages.isBuiltIn(s.appLanguage)) {
                                        up { it.copy(appLanguage = "") }
                                    }
                                }) {
                                    Text("Remove all", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    Section(strings.handwritingRecognitionLang) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showHwLangPicker = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Language,
                                contentDescription = null,
                                tint = ProButtonPalette.Emerald,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (activeHwLang.nativeName == activeHwLang.name) activeHwLang.name
                                    else "${activeHwLang.nativeName} (${activeHwLang.name})",
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${activeHwLang.region} · ${downloadedPacks.size} ${strings.downloaded.lowercase()} · ${com.pronotes.app.editor.HandwritingRecognizer.supportedLanguages.size} optional packs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        FlowRow(
                            Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.pronotes.app.editor.HandwritingRecognizer.quickLanguages.forEach { lang ->
                                AppChip(
                                    selected = activeHwLang.tag.equals(lang.tag, ignoreCase = true),
                                    onClick = {
                                        up { it.copy(toolDefaults = it.toolDefaults.copy(handwritingLanguage = lang.tag)) }
                                    },
                                    label = lang.nativeName,
                                    tint = ProButtonPalette.Emerald,
                                )
                            }
                            AppChip(
                                selected = false,
                                onClick = { showHwLangPicker = true },
                                label = "Manage all ${com.pronotes.app.editor.HandwritingRecognizer.supportedLanguages.size}+ packs…",
                                tint = ProButtonPalette.ElectricBlue,
                            )
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Toggle(
                            "Auto spell check",
                            "Multilingual spell check & accent restoration for converted handwriting and typed notes",
                            s.toolDefaults.autoSpellCheck,
                        ) { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(autoSpellCheck = v)) } }
                    }

                    var showVoiceModelsDialog by remember { mutableStateOf(false) }
                    val installedVoiceIds by com.pronotes.app.audio.VoiceModelManager.installedIds.collectAsStateWithLifecycle()
                    val activeVoiceModel = remember(s.selectedVoiceModelId, installedVoiceIds) {
                        com.pronotes.app.audio.VoiceModelManager.resolvePack(context, s.selectedVoiceModelId)
                    }
                    Section("Voice Models & Read Aloud") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showVoiceModelsDialog = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.RecordVoiceOver,
                                contentDescription = null,
                                tint = ProButtonPalette.ElectricBlue,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(activeVoiceModel.name, fontWeight = FontWeight.SemiBold)
                                val totalBytes = com.pronotes.app.audio.VoiceModelManager.totalInstalledBytes(context)
                                val sizeStr = if (totalBytes > 0L) " · ${(totalBytes / 1024L).coerceAtLeast(1L)} KB on device" else ""
                                Text(
                                    "${installedVoiceIds.size} optional voice pack(s) downloaded$sizeStr · Tap to manage",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Text(
                            "READ ALOUD SPEED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 10.dp),
                        )
                        FlowRow(
                            Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(0.85f, 1.0f, 1.25f, 1.5f, 1.75f).forEach { spd ->
                                AppChip(
                                    selected = kotlin.math.abs(s.readAloudSpeed - spd) < 0.05f,
                                    onClick = { up { it.copy(readAloudSpeed = spd) } },
                                    label = "${spd}x",
                                    tint = ProButtonPalette.ElectricBlue,
                                )
                            }
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Toggle(
                            "Compact Read Aloud control pill",
                            "Show the small floating play/pause pill during Read Aloud (turn off for highlight-only reading)",
                            s.showReadAloudPlayer,
                        ) { v ->
                            up { it.copy(showReadAloudPlayer = v) }
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Toggle(
                            "Bottom captions",
                            "Show live follow-along captions inside the control pill during Read Aloud",
                            s.showReadAloudCaptions,
                        ) { v ->
                            up { it.copy(showReadAloudCaptions = v) }
                            com.pronotes.app.audio.ReadAloudEngine.setShowCaptions(context, v)
                        }
                        if (installedVoiceIds.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = {
                                    com.pronotes.app.audio.VoiceModelManager.deleteAllDownloaded(context)
                                    up { it.copy(selectedVoiceModelId = "system") }
                                }) {
                                    Text("Remove downloaded voices", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    if (showAppLangPicker) {
                        com.pronotes.app.ui.AppLanguagePickerDialog(
                            selectedTag = s.appLanguage,
                            onDismiss = { showAppLangPicker = false },
                            onSelect = { opt ->
                                up { it.copy(appLanguage = opt.tag) }
                                showAppLangPicker = false
                            },
                        )
                    }
                    if (showHwLangPicker) {
                        com.pronotes.app.ui.HandwritingLanguagePickerDialog(
                            selectedTag = s.toolDefaults.handwritingLanguage,
                            onDismiss = { showHwLangPicker = false },
                            onSelect = { lang ->
                                up { it.copy(toolDefaults = it.toolDefaults.copy(handwritingLanguage = lang.tag)) }
                                showHwLangPicker = false
                            },
                        )
                    }
                    if (showVoiceModelsDialog) {
                        com.pronotes.app.audio.VoiceModelsDialog(onDismiss = { showVoiceModelsDialog = false })
                    }
                }
                Category.ACCOUNT -> {
                    val accountPickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                        if (uri != null) {
                            runCatching {
                                val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                context.contentResolver.takePersistableUriPermission(uri, flags)
                            }
                            val label = com.pronotes.app.data.StorageFolderSync.friendlyFolderName(uri)
                            up { it.copy(storageFolderUri = uri.toString(), storageFolderLabel = label, cloudProvider = com.pronotes.app.data.CloudProviderType.SAF_FOLDER.id) }
                        }
                    }
                    CloudAndAccountSettingsSection(onPickSafFolder = { accountPickFolder.launch(null) })
                }
                Category.LIBRARY -> {
                    if (com.pronotes.app.BuildConfig.CONNECTED_ASSISTANT && android.os.Build.VERSION.SDK_INT >= 36) {
                        Section("Connected assistant (preview)") {
                            Toggle("Allow assistant actions", "Allow an authorized system assistant to create new notes or open Documents. It cannot read, modify or delete your existing notes.", s.connectedAssistantEnabled) { enabled ->
                                up { it.copy(connectedAssistantEnabled = enabled) }
                            }
                        }
                    }
                    Section("Security & Local Encryption") {
                        val libRepo = remember { Repository.get(context) }
                        val secScope = rememberCoroutineScope()
                        var cryptoBusy by remember { mutableStateOf(false) }
                        var cryptoStatus by remember { mutableStateOf<String?>(null) }
                        Toggle(
                            "Encrypt local notes & tokens",
                            "Protect notebook JSON, voice indexes, and OAuth tokens on disk using Android Keystore AES-256-GCM",
                            s.encryptLocalData,
                        ) { v ->
                            up { it.copy(encryptLocalData = v) }
                            secScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                cryptoBusy = true
                                val count = runCatching { libRepo.reEncryptLibraryNow(v) }.getOrDefault(0)
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    cryptoBusy = false
                                    cryptoStatus = if (v) "Encrypted $count file(s) with hardware Keystore."
                                    else "Rewrote $count file(s) in standard JSON."
                                }
                            }
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !cryptoBusy) {
                                    secScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        cryptoBusy = true
                                        val count = runCatching { libRepo.reEncryptLibraryNow(s.encryptLocalData) }.getOrDefault(0)
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            cryptoBusy = false
                                            cryptoStatus = if (s.encryptLocalData) "Verified & re-encrypted $count file(s)."
                                            else "Migrated $count file(s) to standard JSON."
                                        }
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.EnhancedEncryption, contentDescription = null, tint = ProButtonPalette.Emerald, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (cryptoBusy) "Updating encryption…" else "Re-encrypt / Verify Library Now", fontWeight = FontWeight.Medium)
                                Text(
                                    cryptoStatus ?: "OAuth tokens remain encrypted via Android Keystore at all times",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Section("Notes storage folder") {
                        StorageFolderRows(s) { block -> up(block) }
                    }
                    Section("Covers") {
                        Toggle("First page as cover", "New notebooks show page 1 on the cover", s.thumbCovers) { v -> up { it.copy(thumbCovers = v) } }
                    }
                    Section("Backup") { BackupRows() }
                    Section("Settings file") { SettingsJsonRows(store) }
                }
                Category.ABOUT -> {
                    var showFeedback by remember { mutableStateOf(false) }
                    val eggStore = remember(context) { com.pronotes.app.ui.EasterEggStore.get(context) }
                    val discoveredEggs by eggStore.discovered.collectAsStateWithLifecycle()
                    val activeEgg by eggStore.activeOverlay.collectAsStateWithLifecycle()
                    var versionTapCount by remember { mutableIntStateOf(0) }
                    Section("Pro Notes") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    versionTapCount++
                                    if (versionTapCount >= 7) {
                                        versionTapCount = 0
                                        eggStore.trigger(com.pronotes.app.ui.EasterEggCatalog.VERSION_ARCHITECT_SECRET)
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProIconView(ProIcon.INFO, ProButtonPalette.ElectricBlue, Modifier.size(22.dp))
                            Spacer(Modifier.size(16.dp))
                            Column(Modifier.weight(1f)) {
                                GradientTitle("Pro Notes", MaterialTheme.typography.titleLarge)
                                Text(
                                    "Version ${BuildConfigInfo.versionName(context)}",
                                    style = com.pronotes.app.ui.ProFontVoice.microMeta(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "Precision Note-Taking & PDF Studio · Apache License 2.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (discoveredEggs.isNotEmpty()) {
                                    Text(
                                        "✦ Hidden Secrets Found: ${discoveredEggs.size} / ${com.pronotes.app.ui.EasterEggCatalog.TOTAL_SECRETS}",
                                        style = com.pronotes.app.ui.ProFontVoice.signatureCursive().copy(fontSize = 15.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        if (activeEgg != null) {
                            com.pronotes.app.ui.AppDialog(
                                onDismissRequest = { eggStore.dismiss() },
                                title = { Text(activeEgg!!.title, style = com.pronotes.app.ui.ProFontVoice.sectionEditorial()) },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(activeEgg!!.motto, style = com.pronotes.app.ui.ProFontVoice.signatureCursive(), color = Color(activeEgg!!.accentColor))
                                        Text(activeEgg!!.message, style = com.pronotes.app.ui.ProFontVoice.bodyClean())
                                        Text(
                                            "SECRET ${discoveredEggs.size} OF ${com.pronotes.app.ui.EasterEggCatalog.TOTAL_SECRETS}",
                                            style = com.pronotes.app.ui.ProFontVoice.microMeta(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                confirmButton = { TextButton(onClick = { eggStore.dismiss() }) { Text("Awesome") } },
                            )
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenGuide() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Play the guided tour", fontWeight = FontWeight.SemiBold)
                                Text("Watch four short chapters or try interactive lessons", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { showFeedback = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.BugReport, contentDescription = null, tint = ProButtonPalette.VibrantOrange, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.size(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Report a bug or give feedback", fontWeight = FontWeight.SemiBold)
                                Text("Free direct message to the developer · GitHub · Email", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        var showChangelog by remember { mutableStateOf(false) }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { showChangelog = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProIconView(ProIcon.INFO, Color(0xFFA78BFA), Modifier.size(22.dp))
                            Spacer(Modifier.size(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text("What's New", fontWeight = FontWeight.SemiBold)
                                Text("View categorized release notes and changelog", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (showChangelog) {
                            AppDialog(
                                onDismissRequest = { showChangelog = false },
                                title = { Text("What's New", fontWeight = FontWeight.Bold) },
                                text = {
                                    Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                                        com.pronotes.app.ui.ChangelogContent(
                                            com.pronotes.app.data.Updater.release?.notes?.takeIf { it.isNotBlank() }
                                                ?: com.pronotes.app.ui.BUILT_IN_CHANGELOG_MD,
                                        )
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showChangelog = false }) { Text("Done") }
                                },
                            )
                        }
                        HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse("https://itznikk.github.io/ProNotes/"),
                                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Language, contentDescription = null, tint = ProButtonPalette.SkyCyan, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.size(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Official Website & FAQ", fontWeight = FontWeight.SemiBold)
                                Text("itznikk.github.io/ProNotes · Feature guides & releases", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Toggle(
                            "Auto-send crash reports",
                            "Automatically send crash traces on relaunch so bugs get fixed faster",
                            s.autoSendCrashReports,
                        ) { v -> up { it.copy(autoSendCrashReports = v) } }
                        val lastCrash = remember(context) { com.pronotes.app.support.CrashReporter.lastRecordedCrash(context) }
                        if (lastCrash != null) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching {
                                            context.startActivity(com.pronotes.app.support.CrashReporter.buildGitHubIssueIntent(lastCrash))
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.size(16.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Submit last crash as GitHub Issue", fontWeight = FontWeight.Medium)
                                    Text(lastCrash.summary.ifBlank { lastCrash.title }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                        HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        UpdateRow()
                        HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Toggle("Check for updates automatically", "Check when the library opens", s.autoUpdateCheck) { v -> up { it.copy(autoUpdateCheck = v) } }
                    }
                    if (showFeedback) {
                        FeedbackDialog(onDismiss = { showFeedback = false })
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SettingsJsonRows(store: SettingsStore) {
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(store.exportSettingsJson().toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            Toast.makeText(context, if (ok) "Settings exported" else "Could not export settings", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: return@runCatching false
                store.importSettingsJson(raw)
            }.getOrDefault(false)
            Toast.makeText(context, if (ok) "Settings imported" else "Invalid settings file", Toast.LENGTH_SHORT).show()
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { exportLauncher.launch("pronotes_settings.json") }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Export settings to file", fontWeight = FontWeight.Medium)
            Text("Save all preferences, palettes, and presets as JSON", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Import settings from file", fontWeight = FontWeight.Medium)
            Text("Restore preferences from a saved JSON file", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val expressive = com.pronotes.app.ui.LocalMaterial3Expressive.current
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val minimalMono = com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.45f
    val natural = LocalNatural.current
    val prismAccent = if (natural) NaturalPalette.accent(title.hashCode(), isDark) else com.pronotes.app.ui.StudioPrism.accentAt(title.hashCode(), isDark)
    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().craftElement("Settings section: $title")
        .padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(
            if (studioPrism) title.uppercase() else title,
            style = if (studioPrism) {
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                    letterSpacing = 1.0.sp,
                )
            } else {
                MaterialTheme.typography.labelLarge
            },
            fontWeight = if (expressive || studioPrism) FontWeight.Bold else FontWeight.SemiBold,
            color = if (studioPrism) prismAccent else scheme.primary,
            modifier = Modifier.padding(start = 16.dp, bottom = 10.dp).semantics { heading() },
        )
        OutlinedCard(
            modifier = Modifier.fillMaxWidth().scrollRevealItem(0),
            shape = RoundedCornerShape(if (expressive || studioPrism) 28.dp else 24.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = when {
                    natural -> NaturalPalette.card(title.hashCode(), isDark)
                    minimalMono -> scheme.surfaceContainerLow
                    studioPrism -> androidx.compose.ui.graphics.lerp(scheme.surface, prismAccent, if (isDark) 0.08f else 0.04f)
                    expressive -> androidx.compose.ui.graphics.lerp(scheme.surfaceContainerLow, scheme.primaryContainer, 0.14f)
                    else -> scheme.surfaceContainerLow
                },
            ),
            border = if (studioPrism) {
                BorderStroke(1.15.dp, prismAccent.copy(alpha = if (isDark) 0.30f else 0.20f))
            } else {
                BorderStroke(
                    if (isDark) 1.25.dp else if (expressive) 1.4.dp else 1.dp,
                    when {
                        isDark -> Color.Black
                        expressive && !minimalMono -> scheme.primary.copy(alpha = 0.22f)
                        else -> scheme.outlineVariant.copy(alpha = 0.55f)
                    },
                )
            },
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { content() }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PerToolDefaultsSection(
    s: AppSettings,
    up: ((AppSettings) -> AppSettings) -> Unit,
) {
    val td = s.toolDefaults
    val tools = remember {
        listOf(
            "Pen",
            "Highlighter",
            "Eraser",
            "Shapes",
            "Lasso",
            "Laser",
            "Text",
            "Tape",
            "Image & Sticker",
        )
    }
    var selectedTool by remember { mutableStateOf(0) }
    Section("Default tool settings") {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tools.forEachIndexed { idx, name ->
                AppChip(
                    selected = selectedTool == idx,
                    onClick = { selectedTool = idx },
                    label = name,
                )
            }
        }
        HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        when (selectedTool) {
            0 -> { // Pen
                Toggle("Pressure sensitivity", "Vary stroke width with stylus tip pressure", td.pressureEnabled) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(pressureEnabled = v)) }
                }
                Toggle("Tilt shading", "Respond to stylus tilt angle for pencil/brush pens", td.penTiltShading) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(penTiltShading = v)) }
                }
                Toggle("Tap ink with pen to select", "Single-tap existing items while using Pen tool", td.tapSelect) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(tapSelect = v)) }
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Pen opacity",
                        valueText = "${(td.penOpacity * 100).toInt()}%",
                        value = td.penOpacity.coerceIn(0.2f, 1f),
                        valueRange = 0.2f..1f,
                        onValueChange = { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(penOpacity = v.coerceIn(0.2f, 1f))) } },
                    )
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Stroke stabilization",
                        valueText = "${(td.penStabilization * 100).toInt()}%",
                        value = td.penStabilization.coerceIn(0f, 1f),
                        valueRange = 0f..1f,
                        onValueChange = { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(penStabilization = v.coerceIn(0f, 1f))) } },
                    )
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Stroke taper",
                        valueText = "${(td.penTaper * 100).toInt()}%",
                        value = td.penTaper.coerceIn(0f, 1f),
                        valueRange = 0f..1f,
                        onValueChange = { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(penTaper = v.coerceIn(0f, 1f))) } },
                    )
                }
            }
            1 -> { // Highlighter
                Segmented(com.pronotes.app.data.HighlighterMode.entries.map { it.label }, s.highlighterMode.ordinal) { i ->
                    up { it.copy(highlighterMode = com.pronotes.app.data.HighlighterMode.entries[i]) }
                }
                Toggle("Highlight behind ink", "Keep ink crisp above highlighter strokes", s.highlighterBehind) { v ->
                    up { it.copy(highlighterBehind = v) }
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Default highlighter opacity",
                        valueText = "${(s.highlighterOpacity * 100).toInt()}%",
                        value = s.highlighterOpacity.coerceIn(0.2f, 0.9f),
                        valueRange = 0.2f..0.9f,
                        onValueChange = { v -> up { it.copy(highlighterOpacity = v.coerceIn(0.2f, 0.9f)) } },
                    )
                }
            }
            2 -> { // Eraser
                Text(
                    "Behaviour",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp),
                )
                Segmented(EraserMode.entries.map { it.label }, s.eraserMode.ordinal) { i ->
                    up { it.copy(eraserMode = EraserMode.entries[i]) }
                }
                Toggle("Auto-switch back to pen", "Return to previous tool when lifting eraser", s.eraserAutoSwitch) { v ->
                    up { it.copy(eraserAutoSwitch = v) }
                }
                Text(
                    "What it erases",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
                )
                val ef = s.eraserFilter
                FlowRow(
                    Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.pronotes.app.ui.CheckboxFilterPill(ef.ink && !s.eraseHighlighterOnly, "Pen Ink", { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(ink = !ef.ink)) } }, accent = Color(0xFF2563EB))
                    com.pronotes.app.ui.CheckboxFilterPill(ef.highlighter || s.eraseHighlighterOnly, "Highlighter", { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(highlighter = !ef.highlighter)) } }, accent = Color(0xFFF59E0B))
                    com.pronotes.app.ui.CheckboxFilterPill(ef.shapes && !s.eraseHighlighterOnly, "Shapes", { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(shapes = !ef.shapes)) } }, accent = Color(0xFF8B5CF6))
                    com.pronotes.app.ui.CheckboxFilterPill(ef.text && !s.eraseHighlighterOnly, "Text", { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(text = !ef.text)) } }, accent = Color(0xFF06B6D4))
                    com.pronotes.app.ui.CheckboxFilterPill(ef.stickyAndTape && !s.eraseHighlighterOnly, "Sticky & Tape", { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(stickyAndTape = !ef.stickyAndTape)) } }, accent = Color(0xFFEC4899))
                    com.pronotes.app.ui.CheckboxFilterPill(ef.tablesAndCharts && !s.eraseHighlighterOnly, "Tables & Charts", { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(tablesAndCharts = !ef.tablesAndCharts)) } }, accent = Color(0xFF10B981))
                    com.pronotes.app.ui.CheckboxFilterPill(ef.images && !s.eraseHighlighterOnly, "Images", { up { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(images = !ef.images)) } }, accent = Color(0xFFFF6B35))
                }
                Toggle("Erase highlighter only", "Protect ink & text when erasing highlights", s.eraseHighlighterOnly) { v ->
                    up { it.copy(eraseHighlighterOnly = v, eraserFilter = if (v) it.eraserFilter.copy(highlighter = true) else it.eraserFilter) }
                }
            }
            3 -> { // Shapes
                Toggle("Draw & hold for shapes", "Auto-snap held freehand lines into geometric shapes", s.holdToShape) { v ->
                    up { it.copy(holdToShape = v) }
                }
                Toggle("Select immediately after shape", "Open transform handles right after placing a shape", s.lassoAfterShape) { v ->
                    up { it.copy(lassoAfterShape = v) }
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Shape opacity",
                        valueText = "${(td.shapeOpacity * 100).toInt()}%",
                        value = td.shapeOpacity.coerceIn(0.2f, 1f),
                        valueRange = 0.2f..1f,
                        onValueChange = { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(shapeOpacity = v.coerceIn(0.2f, 1f))) } },
                    )
                }
            }
            4 -> { // Lasso
                Segmented(com.pronotes.app.data.LassoMode.entries.map { it.label }, s.lassoMode.ordinal) { i ->
                    up { it.copy(lassoMode = com.pronotes.app.data.LassoMode.entries[i]) }
                }
                Toggle("Select anything touched", "Grab items even if only touched by the lasso loop", s.lassoTouching) { v ->
                    up { it.copy(lassoTouching = v) }
                }
                Toggle("Circle to select (hold shape)", "Hold any part of a closed raw loop to select content inside", s.circleToLasso) { v ->
                    up { it.copy(circleToLasso = v) }
                }
            }
            5 -> { // Laser
                Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    AppSliderRow(
                        title = "Laser trail duration",
                        valueText = "${"%.1f".format(s.laserSeconds)} s",
                        value = s.laserSeconds.coerceIn(1f, 8f),
                        valueRange = 1f..8f,
                        onValueChange = { v -> up { it.copy(laserSeconds = v.coerceIn(1f, 8f)) } },
                    )
                }
            }
            6 -> { // Text & Auto-Text
                Toggle("Auto-convert handwriting", "Turn written lines into editable text automatically", td.autoHandwriting) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(autoHandwriting = v)) }
                }
                Toggle("Align handwriting to lines", "Snap converted text lines straight to paper rules", td.alignHandwriting) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(alignHandwriting = v)) }
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Text opacity",
                        valueText = "${(td.textOpacity * 100).toInt()}%",
                        value = td.textOpacity.coerceIn(0.2f, 1f),
                        valueRange = 0.2f..1f,
                        onValueChange = { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(textOpacity = v.coerceIn(0.2f, 1f))) } },
                    )
                }
            }
            7 -> { // Tape
                Toggle("Tap-to-select items", "Tap strokes or study tape strips directly to adjust", td.tapSelect) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(tapSelect = v)) }
                }
                Toggle("Hover stylus cursor", "Preview tool size and position while hovering above the page", s.hoverCursor) { v ->
                    up { it.copy(hoverCursor = v) }
                }
            }
            8 -> { // Image & Sticker
                Toggle("Lock image aspect ratio", "Keep natural proportions when resizing images", td.imageLockAspect) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(imageLockAspect = v)) }
                }
                Toggle("Image frame border", "Draw a clean frame border around newly inserted images", td.imageBorder) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(imageBorder = v)) }
                }
                Toggle("Lock sticker aspect ratio", "Keep proportions when scaling stickers", td.stickerLockAspect) { v ->
                    up { it.copy(toolDefaults = it.toolDefaults.copy(stickerLockAspect = v)) }
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Default image width",
                        valueText = "${(td.imageWidthRatio * 100).toInt()}%",
                        value = td.imageWidthRatio.coerceIn(0.25f, 0.95f),
                        valueRange = 0.25f..0.95f,
                        onValueChange = { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(imageWidthRatio = v.coerceIn(0.25f, 0.95f))) } },
                    )
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    AppSliderRow(
                        title = "Default sticker scale",
                        valueText = "${(td.stickerScale * 100).toInt()}%",
                        value = td.stickerScale.coerceIn(0.4f, 2.0f),
                        valueRange = 0.4f..2.0f,
                        onValueChange = { v -> up { it.copy(toolDefaults = it.toolDefaults.copy(stickerScale = v.coerceIn(0.4f, 2.0f))) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, sub: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val expressive = com.pronotes.app.ui.LocalMaterial3Expressive.current
    val haptics = com.pronotes.app.ui.rememberProHaptics()
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource, pressedScale = if (expressive) 0.975f else 0.988f)
            .toggleable(
                value = value,
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Switch,
                onValueChange = { next ->
                    if (next) haptics.tap() else haptics.tick()
                    onChange(next)
                },
            ),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold) },
        supportingContent = { Text(sub, style = MaterialTheme.typography.bodySmall) },
        trailingContent = {
            Switch(
                checked = value,
                onCheckedChange = null,
                thumbContent = if (value) {
                    {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(androidx.compose.material3.SwitchDefaults.IconSize),
                        )
                    }
                } else null,
            )
        },
    )
}
@Composable
private fun Choice(
    title: String,
    value: String,
    options: List<String>,
    subtitle: String? = null,
    onPick: (Int) -> Unit,
) {
    Box(Modifier.padding(horizontal = 12.dp)) {
        AppChoiceRow(title = title, value = value, options = options, onPick = onPick, subtitle = subtitle)
    }
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(12.dp)) {
        AppSegmentedControl(
            options = options,
            selectedIndex = selected,
            onSelect = onPick,
        )
    }
}

@Composable
private fun Swatchy(color: Color, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .size(width = 48.dp, height = 36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(color)
                .border(
                    if (selected) 3.dp else 0.75.dp,
                    if (selected) ProButtonPalette.ElectricBlue else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(8.dp),
                ),
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Info(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun ToolbarEditor(spec: String, onChange: (String) -> Unit) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val defaultStepPx = remember(density) { with(density) { 58.dp.toPx() } }
    var workingList by remember { mutableStateOf(ToolbarOrder.parse(spec)) }
    var draggingTool by remember { mutableStateOf<Tool?>(null) }
    var dragAccumY by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var measuredRowPx by remember { androidx.compose.runtime.mutableFloatStateOf(defaultStepPx) }
    val currentOnChange by androidx.compose.runtime.rememberUpdatedState(onChange)

    androidx.compose.runtime.LaunchedEffect(spec) {
        if (draggingTool == null) {
            workingList = ToolbarOrder.parse(spec)
        }
    }

    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        workingList.forEachIndexed { i, (tool, visible) ->
            androidx.compose.runtime.key(tool) {
                val isDragging = draggingTool == tool
                val targetScale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (isDragging) 1.03f else 1f,
                    animationSpec = spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                    ),
                    label = "toolbarRowScale",
                )
                val targetElevation by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (isDragging) 10.dp else 0.dp,
                    animationSpec = tween(140),
                    label = "toolbarRowElev",
                )
                val restingOffsetY by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (isDragging) dragAccumY else 0f,
                    animationSpec = spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessHigh,
                    ),
                    label = "toolbarRowOffset",
                )
                if (i > 0 && !isDragging) {
                    HorizontalDivider(
                        Modifier.padding(start = 54.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    )
                }
                val rowInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDragging) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                    } else {
                        Color.Transparent
                    },
                    shadowElevation = targetElevation,
                    border = if (isDragging) {
                        BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { sz ->
                            if (sz.height > 0 && !isDragging) {
                                measuredRowPx = sz.height.toFloat()
                            }
                        }
                        .zIndex(if (isDragging) 12f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragAccumY else restingOffsetY
                            scaleX = targetScale
                            scaleY = targetScale
                        },
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .tactilePressScale(rowInteraction, pressedScale = 0.985f)
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = androidx.compose.foundation.LocalIndication.current,
                            ) {
                                val next = workingList.map { (t, v) -> if (t == tool) t to !v else t to v }
                                workingList = next
                                currentOnChange(ToolbarOrder.encode(next))
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isDragging) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                )
                                .pointerInput(tool) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            draggingTool = tool
                                            dragAccumY = 0f
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccumY += dragAmount
                                            val step = measuredRowPx.coerceAtLeast(44f)
                                            val curList = workingList.toMutableList()
                                            var curIdx = curList.indexOfFirst { it.first == tool }
                                            var moved = false
                                            while (curIdx in 0 until curList.lastIndex && dragAccumY > step * 0.48f) {
                                                val item = curList.removeAt(curIdx)
                                                curList.add(curIdx + 1, item)
                                                curIdx += 1
                                                dragAccumY -= step
                                                moved = true
                                            }
                                            while (curIdx > 0 && dragAccumY < -step * 0.48f) {
                                                val item = curList.removeAt(curIdx)
                                                curList.add(curIdx - 1, item)
                                                curIdx -= 1
                                                dragAccumY += step
                                                moved = true
                                            }
                                            if (moved) {
                                                workingList = curList
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onDragEnd = {
                                            currentOnChange(ToolbarOrder.encode(workingList))
                                            draggingTool = null
                                            dragAccumY = 0f
                                        },
                                        onDragCancel = {
                                            currentOnChange(ToolbarOrder.encode(workingList))
                                            draggingTool = null
                                            dragAccumY = 0f
                                        },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.DragHandle,
                                contentDescription = "Drag to reorder",
                                tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        ProIconView(iconFor(tool), MaterialTheme.colorScheme.onSurface, Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = toolDisplayName(tool),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            if (tool == Tool.AUTO_TEXT) {
                                Text(
                                    "Optional · Write & auto-convert handwriting to text",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (tool == Tool.WEBLINK) {
                                Text(
                                    "Embed live interactive web pages directly on your notes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        AppToggle(
                            checked = visible,
                            onCheckedChange = { v ->
                                val next = workingList.map { (t, curV) -> if (t == tool) t to v else t to curV }
                                workingList = next
                                currentOnChange(ToolbarOrder.encode(next))
                            },
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = {
                    val reset = ToolbarOrder.parse("")
                    workingList = reset
                    currentOnChange("")
                },
            ) {
                Text("Reset default tools", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StorageFolderRows(
    s: AppSettings,
    up: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    val repo = remember { Repository.get(context) }
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val label = com.pronotes.app.data.StorageFolderSync.friendlyFolderName(uri)
            up { it.copy(storageFolderUri = uri.toString(), storageFolderLabel = label) }
            scope.launch {
                syncing = true
                status = runCatching {
                    val count = com.pronotes.app.data.StorageFolderSync.syncAllNotebooks(context, uri, repo)
                    "Saved $count notebook(s) to $label"
                }.getOrElse { "Could not save to folder: ${it.message}" }
                syncing = false
            }
        }
    }

    val hasCustom = s.storageFolderUri.isNotBlank()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { pickFolder.launch(null) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProIconView(ProIcon.FOLDER, Color(0xFF7C3AED), Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (hasCustom) "Storage location" else "Choose storage folder",
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                if (hasCustom) s.storageFolderLabel.ifBlank { s.storageFolderUri }
                else "Default app storage · Tap to pick any folder on your device",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (hasCustom) {
        HorizontalDivider(Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !syncing) {
                    val uri = runCatching { android.net.Uri.parse(s.storageFolderUri) }.getOrNull() ?: return@clickable
                    scope.launch {
                        syncing = true
                        status = runCatching {
                            val count = com.pronotes.app.data.StorageFolderSync.syncAllNotebooks(context, uri, repo)
                            "Synced $count notebook(s) to folder."
                        }.getOrElse { "Sync failed: ${it.message}" }
                        syncing = false
                    }
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProIconView(ProIcon.RESTORE, ProButtonPalette.Emerald, Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(if (syncing) "Syncing notes to folder…" else "Sync all notes now")
                Text(
                    "Mirror every notebook into your selected storage folder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    up { it.copy(storageFolderUri = "", storageFolderLabel = "") }
                    status = "Switched back to default app storage."
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProIconView(ProIcon.INFO, ProButtonPalette.VibrantOrange, Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Use default app storage")
                Text(
                    "Stop mirroring notes to the custom folder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    status?.let { Info(it) }
}

@Composable
private fun BackupRows() {
    val context = LocalContext.current
    val repo = remember { Repository.get(context) }
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var backupBusyLabel by remember { mutableStateOf("") }
    var askExportPass by remember { mutableStateOf(false) }
    var exportPass by remember { mutableStateOf("") }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var restorePass by remember { mutableStateOf("") }

    val saveZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            backupBusyLabel = "Creating ZIP backup…"
            status = try {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { repo.backup(it) } ?: error("Unable to write file")
                    "Backup saved."
                }.getOrElse { "Backup failed: ${it.message}" }
            } finally {
                backupBusyLabel = ""
            }
        }
    }
    val saveEnc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            val pw = exportPass
            exportPass = ""
            scope.launch {
                backupBusyLabel = "Encrypting .pnbak backup…"
                status = try {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { repo.backupEncrypted(it, pw) } ?: error("Unable to write file")
                        "Encrypted .pnbak backup saved."
                    }.getOrElse { "Encrypted backup failed: ${it.message}" }
                } finally {
                    backupBusyLabel = ""
                }
            }
        } else {
            exportPass = ""
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            backupBusyLabel = "Restoring backup…"
            val res = try {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { repo.restoreAuto(it, null) } ?: error("Unable to open file")
                }
            } finally {
                backupBusyLabel = ""
            }
            if (res.isSuccess) {
                status = "Restored ${res.getOrThrow()} notebook(s)."
            } else {
                val msg = res.exceptionOrNull()?.message.orEmpty()
                if (msg.contains("passphrase", ignoreCase = true) || msg.contains("encrypted", ignoreCase = true)) {
                    restorePass = ""
                    pendingRestoreUri = uri
                } else {
                    status = "Restore failed: $msg"
                }
            }
        }
    }

    Row(Modifier.fillMaxWidth().clickable { askExportPass = true }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Lock, null, Modifier.size(22.dp), tint = ProButtonPalette.Violet); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Back up library (Encrypted .pnbak)", fontWeight = FontWeight.SemiBold)
            Text("Passphrase-protected AES-256-GCM archive of notes, folders & audio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    Row(Modifier.fillMaxWidth().clickable { saveZip.launch("ProNotes-backup.zip") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        ProIconView(ProIcon.SHARE, ProButtonPalette.ElectricBlue, Modifier.size(22.dp)); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Back up library (.zip)")
            Text("Saves every notebook, folder and sticker to a portable ZIP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    Row(Modifier.fillMaxWidth().clickable { open.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        ProIconView(ProIcon.RESTORE, ProButtonPalette.Emerald, Modifier.size(22.dp)); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Restore from backup (.zip or .pnbak)")
            Text("Adds notebooks from a backup file; nothing is overwritten", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (backupBusyLabel.isNotBlank()) {
        com.pronotes.app.ui.BottomGeometricInlineStrip(
            label = backupBusyLabel,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
    status?.let { Info(it) }

    if (askExportPass) {
        com.pronotes.app.ui.AppDialog(
            onDismissRequest = { askExportPass = false; exportPass = "" },
            title = { Text("Encrypt Backup Archive") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter a passphrase (min 6 characters) to encrypt this backup. Keep it safe — it cannot be recovered if lost.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = exportPass,
                        onValueChange = { exportPass = it },
                        singleLine = true,
                        label = { Text("Backup passphrase") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = exportPass.length >= 6,
                    onClick = {
                        askExportPass = false
                        saveEnc.launch("ProNotes-encrypted.pnbak")
                    },
                ) { Text("Choose File…") }
            },
            dismissButton = {
                TextButton(onClick = { askExportPass = false; exportPass = "" }) { Text("Cancel") }
            },
        )
    }

    pendingRestoreUri?.let { uri ->
        com.pronotes.app.ui.AppDialog(
            onDismissRequest = { pendingRestoreUri = null; restorePass = "" },
            title = { Text("Enter Backup Passphrase") },
            text = {
                OutlinedTextField(
                    value = restorePass,
                    onValueChange = { restorePass = it },
                    singleLine = true,
                    label = { Text("Passphrase") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = restorePass.isNotEmpty(),
                    onClick = {
                        val pw = restorePass
                        pendingRestoreUri = null
                        restorePass = ""
                        scope.launch {
                            status = runCatching {
                                val n = context.contentResolver.openInputStream(uri)?.use { repo.restoreAuto(it, pw) } ?: error("Unable to open file")
                                "Restored $n encrypted notebook(s)."
                            }.getOrElse { "Restore failed: ${it.message}" }
                        }
                    },
                ) { Text("Unlock & Restore") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null; restorePass = "" }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun UpdateRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val u = Updater
    val pct = (u.progress * 100).toInt().coerceIn(0, 100)
    val speedStr = if (u.speedBytesPerSec > 0L) " · ${"%.1f".format(u.speedBytesPerSec / (1024f * 1024f))} MB/s" else ""
    val etaStr = u.etaSeconds?.let { sec -> if (sec > 0) " · ~${sec}s left" else "" }.orEmpty()
    val streamTag = if (u.activeStreams > 1) " (${u.activeStreams}× Fast)" else ""
    val readyLocal = u.phase == UPhase.READY || (u.release != null && u.hasReadyApk(context, u.release?.tag))
    val (title, sub) = when (u.phase) {
        UPhase.IDLE -> "Check for updates" to "Version ${u.currentVersion(context)}"
        UPhase.CHECKING -> "Checking for updates" to "Version ${u.currentVersion(context)}"
        UPhase.UP_TO_DATE -> "Pro Notes is up to date" to "Version ${u.currentVersion(context)}"
        UPhase.AVAILABLE -> if (readyLocal) "Install ${u.release?.tag}" to "Already downloaded & verified — tap to install" else "Update to ${u.release?.tag}" to "Tap to see what changed"
        UPhase.DOWNLOADING -> "Downloading $pct%$speedStr$streamTag" to "Background download active$etaStr · Tap to manage"
        UPhase.PAUSED -> "Download paused at $pct%" to "Tap to resume anytime (progress saved)"
        UPhase.READY -> "Install update (${u.release?.tag ?: "Ready"})" to "Downloaded & verified — tap to install without re-downloading"
        UPhase.INSTALLING -> "Installing update..." to "Confirm when prompted · Tap to reopen installer"
        UPhase.FAILED -> if (readyLocal) "Install update (${u.release?.tag ?: "Ready"})" to (u.error ?: "Update already downloaded — tap to install") else "Update failed" to (u.error ?: "Tap to retry or resume")
    }
    Column(
        Modifier.fillMaxWidth().clickable {
            when (u.phase) {
                UPhase.AVAILABLE, UPhase.DOWNLOADING, UPhase.PAUSED -> u.showDialog = true
                UPhase.READY -> u.install(context)
                UPhase.INSTALLING -> if (readyLocal) u.install(context) else u.showDialog = true
                UPhase.FAILED -> if (readyLocal) {
                    u.install(context)
                } else if (u.release != null) {
                    u.showDialog = true
                } else {
                    scope.launch { u.check(context, quiet = false, openDialogOnUpdate = true) }
                }
                UPhase.CHECKING -> Unit
                else -> scope.launch { u.check(context, quiet = false, openDialogOnUpdate = true) }
            }
        }.padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProIconView(ProIcon.DOWNLOAD, if (readyLocal) ProButtonPalette.Emerald else ProButtonPalette.ElectricBlue, Modifier.size(22.dp))
            Spacer(Modifier.size(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = if (readyLocal) FontWeight.SemiBold else FontWeight.Normal)
                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            if (readyLocal && u.phase != UPhase.DOWNLOADING && u.phase != UPhase.PAUSED) {
                TextButton(onClick = { u.install(context) }) { Text("Install") }
                TextButton(onClick = { u.showDialog = true }) { Text("Details") }
            } else if (u.phase == UPhase.PAUSED) {
                TextButton(onClick = { u.resumeDownload(context) }) { Text("Resume") }
                TextButton(onClick = { u.cancelDownload(context) }) { Text("Cancel") }
            } else if (u.phase == UPhase.DOWNLOADING) {
                TextButton(onClick = { u.pauseDownload(context) }) { Text("Pause") }
            }
        }
        if (u.phase == UPhase.DOWNLOADING || u.phase == UPhase.PAUSED) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { u.progress }, modifier = Modifier.fillMaxWidth().padding(start = 40.dp))
        }
    }
}

@Composable
private fun PensSection(store: SettingsStore) {
    val pens by store.pens.collectAsStateWithLifecycle()
    var showSetup by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PenProfile?>(null) }

    Section("Your pens") {
        if (pens.isEmpty()) Info("Tap 'Set up a pen' below or write with a stylus to register it and map its buttons.")
        pens.forEachIndexed { i, p ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Column(Modifier.padding(vertical = 6.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ProButtonPalette.ElectricBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProIconView(ProIcon.PEN, ProButtonPalette.ElectricBlue, Modifier.size(20.dp))
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.displayName(), fontWeight = FontWeight.SemiBold)
                        Text(
                            "${p.brand} · ${p.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    var confirmForgetPen by remember(p.name) { mutableStateOf(false) }
                    if (confirmForgetPen) {
                        AppDialog(
                            onDismissRequest = { confirmForgetPen = false },
                            title = { Text("Forget \"${p.displayName()}\"?") },
                            text = { Text("This removes this pen's custom button mappings. You can re-register it anytime.") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        confirmForgetPen = false
                                        store.forgetPen(p.name)
                                    },
                                ) { Text("Forget", color = MaterialTheme.colorScheme.error) }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmForgetPen = false }) { Text("Cancel") }
                            },
                        )
                    }
                    IconButton(onClick = { renameTarget = p }) { Icon(Icons.Outlined.Edit, "Rename pen") }
                    TextButton(onClick = { confirmForgetPen = true }) { Text("Forget") }
                }
                PenKeySetup(store, p)
                Choice(
                    title = "Hold side button",
                    value = p.sideButton.label,
                    options = SideButton.entries.map { it.label },
                    subtitle = "Temporarily switches tool while held",
                ) { k -> store.updatePen(p.copy(sideButton = SideButton.entries[k])) }
                Choice(
                    title = "Click button",
                    value = p.click.label,
                    options = PenAction.entries.map { it.label },
                    subtitle = "Single press action",
                ) { k -> store.updatePen(p.copy(click = PenAction.entries[k])) }
                Choice(
                    title = "Double-click button",
                    value = p.doubleClick.label,
                    options = PenAction.entries.map { it.label },
                    subtitle = "Quick double press action",
                ) { k -> store.updatePen(p.copy(doubleClick = PenAction.entries[k])) }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        Row(Modifier.fillMaxWidth().clickable { showSetup = true }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ProIconView(ProIcon.ADD, ProButtonPalette.ElectricBlue, Modifier.size(22.dp)); Spacer(Modifier.size(16.dp))
            Text("Set up a pen", Modifier.weight(1f), fontWeight = FontWeight.Medium)
        }
    }

    if (showSetup) {
        var alias by remember { mutableStateOf("") }
        var brand by remember { mutableStateOf(PenBrands.manual.first()) }
        AppDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Set up a pen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        alias,
                        { alias = it },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Custom pen name") },
                        placeholder = { Text("e.g. Fine Lecture Stylus") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppChoiceRow("Stylus hardware", brand, PenBrands.manual, { idx -> brand = PenBrands.manual[idx] })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val label = alias.trim().ifBlank { brand }
                        val existingSameBrand = pens.firstOrNull { it.brand == brand || it.name.equals("Stylus", ignoreCase = true) }
                        if (existingSameBrand != null) {
                            store.updatePen(existingSameBrand.copy(brand = brand, alias = label))
                        } else {
                            val id = "pen-${System.currentTimeMillis()}"
                            store.registerPen(id, brand = brand, alias = label)
                        }
                        store.update { it.copy(penName = label) }
                        showSetup = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.ElectricBlue, contentColor = Color.White),
                ) { Text("Save Pen") }
            },
            dismissButton = { TextButton(onClick = { showSetup = false }) { Text("Cancel") } },
        )
    }

    renameTarget?.let { target ->
        var nextAlias by remember(target) { mutableStateOf(target.alias.ifBlank { target.displayName() }) }
        AppDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename pen") },
            text = {
                OutlinedTextField(nextAlias, { nextAlias = it }, singleLine = true, shape = RoundedCornerShape(16.dp), label = { Text("Pen name") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = nextAlias.trim()
                        store.updatePen(target.copy(alias = clean))
                        if (clean.isNotBlank()) store.update { it.copy(penName = clean) }
                        renameTarget = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.ElectricBlue, contentColor = Color.White),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Modifier.settingsEntrance(): Modifier {
    if (com.pronotes.app.ui.LocalReduceMotion.current || com.pronotes.app.ui.LocalReduceEffects.current) return this
    val visible = remember { mutableStateOf(false) }
    val progress = androidx.compose.animation.core.animateFloatAsState(
        if (visible.value) 1f else 0f, androidx.compose.animation.core.tween(220), label = "Settings entrance"
    )
    return onGloballyPositioned { visible.value = it.boundsInWindow().height > 1f }
        .graphicsLayer {
            alpha = .55f + .45f * progress.value
            translationY = (1f - progress.value) * 12.dp.toPx()
        }
}

@Composable
private fun PenKeySetup(store: SettingsStore, pen: PenProfile) {
    var testing by remember(pen.name) { mutableStateOf(false) }
    var candidate by remember(pen.name) { mutableStateOf<Pair<Int, String>?>(null) }
    var action by remember(pen.name) { mutableStateOf(PenAction.TOGGLE_ERASER) }
    Column {
        pen.keyBindings.forEach { binding ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Key ${binding.code}: ${binding.action.label}", Modifier.weight(1f))
                TextButton(onClick = {
                    candidate = binding.code to binding.device
                    action = binding.action
                    testing = true
                }) { Text("Edit") }
                TextButton(onClick = {
                    store.updatePen(pen.copy(keyBindings = pen.keyBindings - binding))
                }) { Text("Clear") }
            }
        }
        Row {
            TextButton(onClick = { candidate = null; action = PenAction.TOGGLE_ERASER; testing = true }) {
                Text("Learn stylus key")
            }
            if (pen.buttonCode > 0) TextButton(onClick = {
                store.updatePen(pen.copy(buttonCode = 0, buttonDevice = ""))
            }) { Text("Clear legacy key ${pen.buttonCode}") }
        }
    }
    if (!testing) return
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { testing = false },
        title = { Text("Pen test mode") },
        text = {
            LaunchedEffect(focus) { focus.requestFocus() }
            Column(Modifier.verticalScroll(rememberScrollState()).focusRequester(focus).onPreviewKeyEvent { input ->
                val event = input.nativeKeyEvent
                val descriptor = event.device?.descriptor.orEmpty()
                if (descriptor.isBlank() || event.device?.isVirtual != false ||
                    event.keyCode in listOf(0, android.view.KeyEvent.KEYCODE_BACK, android.view.KeyEvent.KEYCODE_HOME,
                        android.view.KeyEvent.KEYCODE_POWER, android.view.KeyEvent.KEYCODE_ESCAPE)) false
                else {
                    if (event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        candidate = event.keyCode to descriptor
                        action = pen.keyBindings.firstOrNull { it.code == event.keyCode && it.device == descriptor }?.action
                            ?: PenAction.TOGGLE_ERASER
                    }
                    true
                }
            }.focusable()) {
                Text(candidate?.let { "Detected key ${it.first}. Choose its action." }
                    ?: "Press a stylus button, double-click, or hold to learn its key.")
                if (candidate != null) {
                    PenAction.entries.forEach { option ->
                        Row(Modifier.fillMaxWidth().clickable { action = option },
                            verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.RadioButton(selected = action == option, onClick = { action = option })
                            Text(option.label)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = candidate != null, onClick = {
            candidate?.let { (code, device) ->
                store.assignStylusKey(pen.name, com.pronotes.app.data.StylusKeyBinding(code, device, action))
            }
            testing = false
        }) { Text("Save action") } },
        dismissButton = { TextButton(onClick = { testing = false }) { Text("Cancel") } },
    )
}
