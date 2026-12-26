package com.pronotes.app.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class ScrollDirection(val label: String) { VERTICAL("Vertical"), HORIZONTAL("Horizontal") }
enum class ToolbarDock(val label: String) {
    TOP("Top edge"),
    BOTTOM("Bottom edge"),
    LEFT("Left edge"),
    RIGHT("Right edge"),
    FREE("Floating"),
}
enum class ToolbarStyle(val label: String) {
    FIXED_BAR("Fixed bar"),
    FLOATING_PILL("Floating pill"),
    COMPACT("Compact"),
}
internal enum class LibraryDockAction(val title: String) {
    DOCUMENTS("Documents"), PDFS("PDFs"), FAVORITES("Favorites"), READER("Reader"),
    SEARCH("Search"), SETTINGS("Settings");

    companion object {
        fun ordered(spec: String): List<LibraryDockAction> =
            (spec.split(',').mapNotNull { raw ->
                val name = if (raw.trim() == "RECENT") "PDFS" else raw.trim()
                entries.firstOrNull { it.name == name }
            } + entries).distinct()
    }
}

enum class ToolbarSize(val label: String, val scale: Float) { COMPACT("Compact", 0.85f), REGULAR("Regular", 1f), LARGE("Large", 1.18f) }

/** Persisted per-tool defaults (size, opacity, colour behaviour, aspect lock). */
@Immutable
data class ToolDefaults(
    val handwritingLanguage: String = "en-US",
    val autoScript: String = "CURSIVE",
    val customHandwritingFontPath: String = "",
    val autoHandwriting: Boolean = false,
    val writeToMath: Boolean = false,
    val alignHandwriting: Boolean = true,
    val dynamicBoldHandwriting: Boolean = true,
    val autoSpellCheck: Boolean = true,
    val pressureEnabled: Boolean = true,
    val pressureSensitivity: Float = 1.0f,
    val penStabilization: Float = 0.25f,
    val penTaper: Float = 0.35f,
    val penTiltShading: Boolean = true,
    val penNibRoundness: Float = 1.0f,
    val penNibAngleDeg: Float = 35f,
    val penStrokeStyle: String = "SOLID",
    val crayonGrain: Float = 0.65f,
    val crayonOpacity: Float = 0.88f,
    val tapSelect: Boolean = false,
    val penOpacity: Float = 1f,
    val shapeOpacity: Float = 1f,
    val textOpacity: Float = 1f,
    val stickerScale: Float = 1f,
    val stickerOpacity: Float = 1f,
    val stickerLockAspect: Boolean = true,
    val imageWidthRatio: Float = 0.6f,
    val imageOpacity: Float = 1f,
    val imageLockAspect: Boolean = true,
    val imageBorder: Boolean = false,
)

/** Unified model of the editor toolbar state persisted through [SettingsStore]. */
@Immutable
data class ToolbarState(
    val dockEdge: ToolbarDock = ToolbarDock.TOP,
    val style: ToolbarStyle = ToolbarStyle.FIXED_BAR,
    val floatingPosX: Float = 0.5f,
    val floatingPosY: Float = 0.04f,
    val size: ToolbarSize = ToolbarSize.REGULAR,
    val toolOrderSpec: String = "",
    val perToolDefaults: ToolDefaults = ToolDefaults(),
)

enum class SideButton(val label: String) { ERASER("Eraser"), LASSO("Lasso"), NONE("Nothing") }
/** How long the app waits after a pen-button click before acting (it waits to see if a second click follows). */
enum class PenClickDelay(val label: String, val ms: Long) { QUICK("Quick", 450), NORMAL("Normal", 700), RELAXED("Relaxed", 1000) }
enum class EraserMode(val label: String) { STROKE("Whole stroke"), PIXEL("Pixel") }
enum class ScribbleSensitivity(val label: String) { GENTLE("Gentle"), BALANCED("Balanced"), INSTANT("Instant") }
enum class HighlighterMode(val label: String) { FREEHAND("Freehand"), AUTO("Auto-straighten"), STRAIGHT("Always straight") }
enum class LaserMode(val label: String) { TRAIL("Trail"), DOT("Dot pointer") }
enum class LassoMode(val label: String) { FREEFORM("Freeform"), RECT("Rectangle") }
enum class LibraryPet(val label: String) {
    ASK("Choose a pet"), DOG("Dog"), CAT("Cat"), DRAGON("Dragon"), OFF("Off")
}

enum class ToolbarPaper(val label: String, val argb: Long?) {
    AUTO("Match theme", null), HONEY("Honey", 0xFFFFE494), CREAM("Cream", 0xFFFFF7DF),
    MINT("Mint", 0xFFC7F2DA), SKY("Sky", 0xFFCFEBFF), LILAC("Lilac", 0xFFE6DCFF),
    ROSE("Rose", 0xFFFFDADB), PAPER("White", 0xFFFFFFFF), INK("Ink", 0xFF192339),
    PINE("Forest", 0xFF123F35), BLACK("Black", 0xFF090A0B)
}

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark"), NATURAL("Natural") }
enum class AppFont(val label: String) { MODERN_SANS("Editorial Mix"), EDITORIAL_SERIF("Classic Serif"), STUDIO_MONO("Studio Mono"), ROUNDED("Soft Rounded") }

/** Selectable visual themes for the Library & Reading Room shelves. */
enum class LibraryShelfTheme(
    val label: String,
    val subtitle: String,
    val isBookshelf: Boolean,
) {
    GALLERY_GRID("Gallery Grid", "Clean architectural cover grid", isBookshelf = false),
    WARM_OAK_SHELF("Oak Bookshelf", "Warm honey oak planks & brass plaques", isBookshelf = true),
    MAHOGANY_STUDY("Mahogany Study", "Deep walnut library shelves & gold trim", isBookshelf = true),
    NORDIC_BIRCH("Nordic Birch", "Airy pale birch minimalist shelving", isBookshelf = true),
    MIDNIGHT_LIBRARY("Midnight Shelf", "Dark obsidian slate shelves & soft glow", isBookshelf = true),
}
enum class MotionStyle(val label: String) { SPRING("Spring"), MINIMAL_CRISP("Crisp"), REDUCED("Reduced") }
enum class PerformanceMode(
    val label: String,
    val autosaveMs: Long,
    val animationScale: Float,
    val thumbWidthPx: Int,
    val pdfPrefetchPages: Int,
) {
    BATTERY_SAVER("Battery saver", autosaveMs = 2400L, animationScale = 0f, thumbWidthPx = 240, pdfPrefetchPages = 1),
    BALANCED("Balanced", autosaveMs = 1200L, animationScale = 1f, thumbWidthPx = 360, pdfPrefetchPages = 3),
    MAXIMUM("Maximum", autosaveMs = 600L, animationScale = 1.1f, thumbWidthPx = 480, pdfPrefetchPages = 5),
}

enum class ScreenRefreshRate(val label: String, val targetHz: Float) {
    AUTO_MAX("Auto Max", 0f),
    HZ_60("60 Hz", 60f),
    HZ_90("90 Hz", 90f),
    HZ_120("120 Hz", 120f),
    HZ_144("144 Hz", 144f),
}

enum class AccentColor(val label: String, val argb: Long, val argb2: Long) {
    GREEN("Leaf", 0xFF24483F, 0xFF35655A),
    BLUE("Cobalt", 0xFF1A84FF, 0xFF00A3F5),
    PINK("Magenta", 0xFFF01E6B, 0xFFFB7185),
    ORANGE("Amber", 0xFFFF8C00, 0xFFD95926),
    VIOLET("Violet", 0xFF6250D6, 0xFFD55181),
    GRAPHITE("Ink", 0xFF1F2421, 0xFF5A5F58),
}

enum class PaperTint(val label: String, val argb: Int) {
    WHITE("White", 0xFFFFFFFF.toInt()),
    CREAM("Cream", 0xFFFBF7EC.toInt()),
    GRAY("Gray", 0xFFF1F2F4.toInt()),
    DARK("Dark", 0xFF22252B.toInt()),
}

/** Viewing appearance for PDF pages: crisp Light, eye-comfort Warm, or soft-contrast Dark. */
enum class PdfDisplayMode(val label: String, val subtitle: String) {
    LIGHT("Light", "Original crisp white PDF pages"),
    WARM("Warm", "Soft amber tint for easy eye comfort"),
    DARK("Dark", "Low-glare dark pages for night reading");

    fun next(): PdfDisplayMode = when (this) {
        LIGHT -> WARM
        WARM -> DARK
        DARK -> LIGHT
    }
}

enum class DeskColor(val label: String, val argb: Int) {
    AUTO("Match system", 0),
    MIST("Mist", 0xFFE9ECF1.toInt()),
    SAND("Sand", 0xFFEDE8DE.toInt()),
    SAGE("Sage", 0xFFE1E8E1.toInt()),
    SLATE("Slate", 0xFF2C2F36.toInt()),
}

/** What a pen button click (without touching the screen) does. */
enum class PenAction(val label: String) {
    QUICK_WHEEL("Quick Actions"),
    NEXT_COLOR("Quick colour wheel"),
    UNDO("Undo"),
    TOGGLE_ERASER("Pen / eraser"),
    LAST_TOOL("Previous tool"),
    NONE("Nothing"),
}

@Immutable
data class StylusKeyBinding(val code: Int, val device: String, val action: PenAction)

/** Per-pen settings, keyed by the pen's input device name. */
@Immutable
data class PenProfile(
    val name: String,
    val brand: String,
    val sideButton: SideButton = SideButton.ERASER,
    val click: PenAction = PenAction.QUICK_WHEEL,
    val doubleClick: PenAction = PenAction.UNDO,
    val alias: String = "",
    val buttonCode: Int = 0,
    val buttonDevice: String = "",
    val keyBindings: List<StylusKeyBinding> = emptyList(),
) {
    fun displayName(): String = alias.ifBlank { brand.ifBlank { name } }
}

/** Recognises the pen maker from the Android input device name (including older EMR/AES/USI/OTG & capacitive styluses). */
object PenBrands {
    val manual = listOf(
        "Samsung S Pen",
        "Wacom (EMR / AES / One)",
        "Lenovo Precision / Active Pen",
        "Xiaomi Smart / Focus Pen",
        "USI 1.0 / 2.0 Stylus",
        "Microsoft Surface / MPP Pen",
        "Huawei M-Pencil / M-Pen",
        "OnePlus Stylo / OPPO Pencil",
        "Motorola Moto Stylus",
        "LG Stylo / AES Pen",
        "ASUS Pen",
        "Adonit / Fine-Tip Capacitive",
        "Huion / XP-Pen / OTG Tablet",
        "Passive / Universal Capacitive Stylus",
        "Other / Legacy Stylus",
    )

    fun detect(deviceName: String?): String? {
        val n = (deviceName ?: return null).lowercase()
        return when {
            "s pen" in n || "spen" in n || "sec_e-pen" in n || "e-pen" in n || "epen" in n || "samsung" in n -> "Samsung S Pen"
            "wacom" in n || "emr" in n || "bamboo" in n -> "Wacom (EMR / AES / One)"
            "lenovo" in n -> "Lenovo Precision / Active Pen"
            "xiaomi" in n || "mi pen" in n || "smart pen" in n || "focus pen" in n -> "Xiaomi Smart / Focus Pen"
            "usi" in n -> "USI 1.0 / 2.0 Stylus"
            "microsoft" in n || "mpp" in n || "surface" in n || "ntrig" in n -> "Microsoft Surface / MPP Pen"
            "huawei" in n || "m-pencil" in n || "m-pen" in n || "honor" in n -> "Huawei M-Pencil / M-Pen"
            "oneplus" in n || "oppo" in n || "vivo" in n || "realme" in n -> "OnePlus Stylo / OPPO Pencil"
            "moto" in n || "motorola" in n -> "Motorola Moto Stylus"
            "lg" in n || "stylo" in n -> "LG Stylo / AES Pen"
            "asus" in n -> "ASUS Pen"
            "adonit" in n -> "Adonit / Fine-Tip Capacitive"
            "huion" in n || "xp-pen" in n || "xppen" in n || "gaomon" in n || "ugee" in n -> "Huion / XP-Pen / OTG Tablet"
            "elan" in n || "goodix" in n || "synaptics" in n || "novatek" in n || "ilitek" in n || "himax" in n || "focaltech" in n -> "Stylus"
            "stylus" in n || "pen" in n || "touch" in n || "digitizer" in n -> "Stylus"
            else -> null
        }
    }
}

/** Which kinds of content the lasso picks up. */
@Immutable
data class LassoFilter(
    val ink: Boolean = true,
    val highlighter: Boolean = true,
    val text: Boolean = true,
    val images: Boolean = true,
    val other: Boolean = true,
)

/** Which kinds of content the eraser removes. */
@Immutable
data class EraserFilter(
    val ink: Boolean = true,
    val highlighter: Boolean = true,
    val shapes: Boolean = true,
    val text: Boolean = false,
    val stickyAndTape: Boolean = false,
    val tablesAndCharts: Boolean = false,
    val images: Boolean = false,
)

enum class UiColorScheme(
    val label: String,
    val subtitle: String,
    val seedPrimary: Long,
    val seedSecondary: Long,
    val lightBg: Long,
    val lightSurface: Long,
    val darkBg: Long,
    val darkSurface: Long,
) {
    SLATE_STUDIO(
        label = "Slate Studio",
        subtitle = "Deep obsidian black & warm paper",
        seedPrimary = 0xFF0044EA,
        seedSecondary = 0xFF00A3F5,
        lightBg = 0xFFF3F1EA,
        lightSurface = 0xFFFBF9F4,
        darkBg = 0xFF050609,
        darkSurface = 0xFF0E1016,
    ),
    COLORFUL(
        label = "Colorful",
        subtitle = "Violet, teal, coral and indigo",
        seedPrimary = 0xFF6134C4,
        seedSecondary = 0xFF007C79,
        lightBg = 0xFFF3EDFF,
        lightSurface = 0xFFFFFAFF,
        darkBg = 0xFF07060E,
        darkSurface = 0xFF121022,
    ),
    WARM_IVORY(
        label = "Warm Ivory",
        subtitle = "Cozy cream & botanical ink",
        seedPrimary = 0xFF24483F,
        seedSecondary = 0xFF35655A,
        lightBg = 0xFFF6F1E6,
        lightSurface = 0xFFFDFBF6,
        darkBg = 0xFF070706,
        darkSurface = 0xFF12110F,
    ),
    OCEAN_BREEZE(
        label = "Ocean Breeze",
        subtitle = "Coastal blue & airy slate",
        seedPrimary = 0xFF0284C7,
        seedSecondary = 0xFF38BDF8,
        lightBg = 0xFFEEF6FA,
        lightSurface = 0xFFF8FCFF,
        darkBg = 0xFF04080D,
        darkSurface = 0xFF0C141E,
    ),
    FOREST_SAGE(
        label = "Forest Sage",
        subtitle = "Botanical green & parchment",
        seedPrimary = 0xFF15803D,
        seedSecondary = 0xFF34D399,
        lightBg = 0xFFEEF4EF,
        lightSurface = 0xFFF7FBF8,
        darkBg = 0xFF050A07,
        darkSurface = 0xFF0D1711,
    ),
    ROSE_QUARTZ(
        label = "Rose Quartz",
        subtitle = "Soft blush & berry accents",
        seedPrimary = 0xFFE11D48,
        seedSecondary = 0xFFFB7185,
        lightBg = 0xFFFBF1F3,
        lightSurface = 0xFFFFF8F9,
        darkBg = 0xFF0A0507,
        darkSurface = 0xFF160D11,
    ),
    MIDNIGHT_OLED(
        label = "Midnight OLED",
        subtitle = "True black OLED & electric indigo",
        seedPrimary = 0xFF4F46E5,
        seedSecondary = 0xFF818CF8,
        lightBg = 0xFFF1F3F9,
        lightSurface = 0xFFFFFFFF,
        darkBg = 0xFF000000,
        darkSurface = 0xFF0A0B10,
    ),
    NORDIC_SLATE(
        label = "Nordic Slate",
        subtitle = "Cool architectural steel",
        seedPrimary = 0xFF334155,
        seedSecondary = 0xFF64748B,
        lightBg = 0xFFEDF1F5,
        lightSurface = 0xFFF8FAFC,
        darkBg = 0xFF11151C,
        darkSurface = 0xFF1B222C,
    ),
    SOLAR_AMBER(
        label = "Solar Amber",
        subtitle = "Golden honey & warm espresso",
        seedPrimary = 0xFFD97706,
        seedSecondary = 0xFFFBBF24,
        lightBg = 0xFFFBF5E8,
        lightSurface = 0xFFFFFCF5,
        darkBg = 0xFF1B160F,
        darkSurface = 0xFF261F15,
    ),
    MINIMAL_DARK(
        label = "Minimal Dark",
        subtitle = "Monochrome black, grey & subtle red",
        seedPrimary = 0xFFE53935,
        seedSecondary = 0xFF71717A,
        lightBg = 0xFFF4F4F5,
        lightSurface = 0xFFFFFFFF,
        darkBg = 0xFF000000,
        darkSurface = 0xFF101012,
    ),
}

enum class AppIconStyle(
    val label: String,
    val subtitle: String,
    val aliasClassName: String,
    val previewBg: Long,
    val previewFg: Long,
    val previewAccent: Long,
) {
    AUTO(
        label = "Adaptive Auto",
        subtitle = "Follows light & dark mode",
        aliasClassName = "com.pronotes.app.LauncherDefault",
        previewBg = 0xFF121318,
        previewFg = 0xFFF4F4F5,
        previewAccent = 0xFF3B82F6,
    ),
    OBSIDIAN(
        label = "Obsidian Dark",
        subtitle = "Always dark matte finish",
        aliasClassName = "com.pronotes.app.LauncherObsidian",
        previewBg = 0xFF0B0C10,
        previewFg = 0xFFF3F4F6,
        previewAccent = 0xFF60A5FA,
    ),
    CRIMSON_MONO(
        label = "Minimal Crimson",
        subtitle = "Black, grey & red accent",
        aliasClassName = "com.pronotes.app.LauncherCrimson",
        previewBg = 0xFF08080A,
        previewFg = 0xFFF4F4F5,
        previewAccent = 0xFFEF4444,
    ),
    BLUEPRINT(
        label = "Sapphire Blue",
        subtitle = "Classic deep studio blue",
        aliasClassName = "com.pronotes.app.LauncherBlueprint",
        previewBg = 0xFF1E3A8A,
        previewFg = 0xFFFFFFFF,
        previewAccent = 0xFF93C5FD,
    ),
    EMERALD(
        label = "Botanical Green",
        subtitle = "Forest notebook badge",
        aliasClassName = "com.pronotes.app.LauncherEmerald",
        previewBg = 0xFF14532D,
        previewFg = 0xFFECFDF5,
        previewAccent = 0xFF6EE7B7,
    ),
}

@Immutable
data class AppSettings(
    // stylus & input
    val stylusOnly: Boolean = true,
    val sideButton: SideButton = SideButton.ERASER,
    val palmRejection: Boolean = true,
    val touchSensitivity: Float = 1.0f,
    val haptics: Boolean = true,
    // gestures
    val scribbleToErase: Boolean = true,
    val scribbleSensitivity: ScribbleSensitivity = ScribbleSensitivity.BALANCED,
    val holdToShape: Boolean = true,
    val circleToLasso: Boolean = true,
    val tripleTapToText: Boolean = false,
    val videoInToolbar: Boolean = true,
    val fingerTapUndo: Boolean = true,
    val doubleTapZoom: Boolean = true,
    // pages
    val scroll: ScrollDirection = ScrollDirection.HORIZONTAL,
    val fullPageMode: Boolean = false,
    val pullToAddPage: Boolean = true,
    val paperTint: PaperTint = PaperTint.WHITE,
    val defaultPaper: PaperStyle = PaperStyle.RULED,
    val deskColor: DeskColor = DeskColor.AUTO,
    val pageNumbers: Boolean = true,
    val keepScreenOn: Boolean = false,
    val darkPdf: Boolean = false,
    val pdfDisplayMode: PdfDisplayMode = if (darkPdf) PdfDisplayMode.DARK else PdfDisplayMode.LIGHT,
    /** Forces sRGB PDFBox software rendering to fix OEM/Android PdfRenderer Red<->Blue image swaps on affected PDFs. */
    val pdfAccurateColors: Boolean = false,
    // toolbar
    val companionPet: LibraryPet = LibraryPet.ASK,
    val toolbarPaper: ToolbarPaper = ToolbarPaper.AUTO,
    val toolbarDock: ToolbarDock = ToolbarDock.TOP,
    val toolbarStyle: ToolbarStyle = ToolbarStyle.FIXED_BAR,
    val toolbarPos: String = "0.5,0.03",
    val toolDefaults: ToolDefaults = ToolDefaults(),
    /** Hide the toolbar while the screen is being recorded (Android 15+). */
    val hideToolsWhenRecording: Boolean = false,
    /** Study stopwatch in the editor. */
    val studyTimer: Boolean = true,
    /** Optional Live Activities pill (Samsung Now Bar, OnePlus Live Alerts, Android Live Updates) after leaving the app. */
    val liveActivities: Boolean = false,
    /** Start counting as soon as a notebook opens (off: tap to start). */
    val studyAutoStart: Boolean = true,
    val studySeconds: Boolean = true,
    /** Pause when nothing was written or scrolled for this many minutes (0 = never). */
    val studyIdleMinutes: Int = 0,
    // new notebooks
    val defaultPreset: PagePreset = PagePreset.SAMSUNG_NOTES,
    val defaultLandscape: Boolean = false,
    val defaultCoverPage: Boolean = true,
    val toolbarSize: ToolbarSize = ToolbarSize.REGULAR,
    val showTabs: Boolean = true,
    /** Tool order, comma separated enum names. Hidden tools are prefixed with "-". */
    val toolbarTools: String = "",
    // in-app updates
    val autoUpdateCheck: Boolean = true,
    /** Remind about new versions: a notification once a day, and the update sheet on launch. */
    val updateReminders: Boolean = true,
    /** A light tick when the pen touches down and when shapes snap. */
    val penHaptics: Boolean = true,
    /** Paper feel while writing: soft scratch sound and grain-like haptic ticks. */
    val paperSound: Boolean = true,
    val paperHaptics: Boolean = true,
    val paperVolume: Float = 0.4f,
    val bookFlipSound: Boolean = true,
    /** Device-specific performance profile; never synced to the cloud. */
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    /** Target screen refresh rate; AUTO_MAX unlocks 120Hz / 144Hz / 165Hz+ display modes. */
    val screenRefreshRate: ScreenRefreshRate = ScreenRefreshRate.AUTO_MAX,
    /** Corner roundness in dp (8 = soft rectangle, 28 = rounded studio). */
    val cornerRoundnessDp: Float = 20f,
    // pens
    val penName: String = "Pro Stylus",
    val hoverCursor: Boolean = true,
    val customHoverIconPath: String = "",
    val hoverIconSizeDp: Float = 24f,
    val penClickDelay: PenClickDelay = PenClickDelay.NORMAL,
    val onboardingDone: Boolean = false,
    val supportReminders: Boolean = true,
    // tools
    val eraserMode: EraserMode = EraserMode.STROKE,
    val eraseHighlighterOnly: Boolean = false,
    val eraserFilter: EraserFilter = EraserFilter(),
    val eraserAutoSwitch: Boolean = false,
    val highlighterBehind: Boolean = true,
    val highlighterMode: HighlighterMode = HighlighterMode.AUTO,
    val highlighterIgnoreTilt: Boolean = false,
    val laserSeconds: Float = 3f,
    val laserColor: Int = 0xFFFF1744.toInt(),
    val laserMode: LaserMode = LaserMode.TRAIL,
    val featureGuideSeen: Boolean = false,
    /** Highlighter ink opacity, 0.3 to 0.9. Text stays on top thanks to blending. */
    val highlighterOpacity: Float = 0.65f,
    val lassoAfterShape: Boolean = false,
    val lassoMode: LassoMode = LassoMode.FREEFORM,
    val lassoFilter: LassoFilter = LassoFilter(),
    val lassoTouching: Boolean = false,
    // look & customization
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val naturalNight: Boolean = false,
    val uiColorScheme: UiColorScheme = UiColorScheme.SLATE_STUDIO,
    val accent: AccentColor = AccentColor.BLUE,
    val gradientTitles: Boolean = true,
    val colorfulUiText: Boolean = true,
    val appFont: AppFont = AppFont.MODERN_SANS,
    val motionStyle: MotionStyle = MotionStyle.SPRING,
    val liveBlur: Boolean = true,
    val topScrollBlur: Boolean = true,
    val quickPens: Boolean = false,
    val twoPenBoxes: Boolean = false,
    val localPens: Boolean = false,
    val tintPhotos: Boolean = false,
    val scrollStacking: Boolean = true,
    val classicAppearance: Boolean = false,
    val reduceEffects: Boolean = false,
    val removeAnimations: Boolean = false,
    val iosBottomNavBarExperimental: Boolean = true,
    val material3ExpressiveExperimental: Boolean = false,
    /** Signature Studio Prism whole-app UI redesign (luminous glass, mixed editorial typography, colorful accents; enabled by default). */
    val studioPrismUiExperimental: Boolean = true,
    val scrollRevealExperimental: Boolean = false,
    val proCraftEnabled: Boolean = false,
    val proCraftDockOrder: String = "",
    val proCraftControlSize: ToolbarSize = ToolbarSize.REGULAR,
    val proCraftAccent: AccentColor? = null,
    val proCraftHiddenElements: String = "",
    val pdfPackInstalled: Boolean = false,
    val lastSeenVersionCode: Int = 0,
    val showHoverTooltips: Boolean = true,
    val appIcon: AppIconStyle = AppIconStyle.AUTO,
    val autoSendCrashReports: Boolean = true,
    val workspaceBgImage: String = "",
    val workspaceBgOpacity: Float = 0.35f,
    // library
    val thumbCovers: Boolean = false,
    val pomodoroMinutes: Int = 25,
    val googleUid: String = "",
    val googleEmail: String = "",
    val googleName: String = "",
    /** Optional Android SAF tree URI where notes are mirrored/saved inside user storage. */
    val storageFolderUri: String = "",
    val storageFolderLabel: String = "",
    /** Cloud sync & optional local account metadata (tokens/passwords are stored encrypted in SecureVault). */
    val cloudProvider: String = "NONE",
    val cloudLastSyncAt: Long = 0L,
    val cloudAutoSync: Boolean = false,
    val cloudFolderPath: String = "ProNotes",
    val webDavUrl: String = "",
    val webDavUsername: String = "",
    val accountEmail: String = "",
    val accountDisplayName: String = "",
    val pairedDevicesJson: String = "[]",
    /** Developer broadcast announcements dismissed by message ID. */
    val dismissedDevMessageIds: String = "",
    /** Optional seasonal effects. */
    val snowfallEnabled: Boolean = true,
    val snowfallAppIcon: Boolean = false,
    val lastNewYearWishYear: Int = 0,
    /** Preferred app display language BCP-47 tag (empty string = match Android system locale). */
    val appLanguage: String = "",
    /** User-customized sticky note presets persisted as JSON. */
    val customStickyPresetsJson: String = "",
    /** User-saved custom colour palette presets persisted as delimited strings. */
    val customColorPresetsJson: String = "",
    // Security, Voice & Sticky Pages
    val encryptLocalData: Boolean = true,
    val connectedAssistantEnabled: Boolean = false,
    val selectedVoiceModelId: String = "system",
    val readAloudSpeed: Float = 1.0f,
    val showReadAloudCaptions: Boolean = false,
    val showReadAloudPlayer: Boolean = true,
    val stickyAutoPaginate: Boolean = false,
    val openWhereYouLeft: Boolean = false,
    val lastScreenRoute: String = "library",
    val lastNotebookId: String = "",
    /** Remembered Library sort order ("MODIFIED", "CREATED", "NAME") and view style across restarts. */
    val librarySort: String = "MODIFIED",
    val libraryListView: Boolean = false,
    /** Library shelf theme (Gallery Grid or styled Bookshelf themes with categorized sections). */
    val libraryShelfTheme: LibraryShelfTheme = LibraryShelfTheme.GALLERY_GRID,
    /** Dedicated Reading Mode shelf theme (defaults to Warm Oak Bookshelf). */
    val readerShelfTheme: LibraryShelfTheme = LibraryShelfTheme.WARM_OAK_SHELF,
    /** Optional in-app Progress Tracker on Documents home screen (OFF by default so workspace stays clean). */
    val showProgressTracker: Boolean = false,
    /** User-created custom bookshelf categories (JSON list of name + accentArgb). */
    val customShelfCategoriesJson: String = "",
) {
    fun animationsRemoved(): Boolean =
        removeAnimations || performanceMode == PerformanceMode.BATTERY_SAVER || motionStyle == MotionStyle.REDUCED

    fun toolbarState(): ToolbarState {
        val parts = toolbarPos.split(',')
        val fx = parts.getOrNull(0)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f
        val fy = parts.getOrNull(1)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.04f
        return ToolbarState(
            dockEdge = toolbarDock,
            style = toolbarStyle,
            floatingPosX = fx,
            floatingPosY = fy,
            size = toolbarSize,
            toolOrderSpec = toolbarTools,
            perToolDefaults = toolDefaults,
        )
    }

    fun withToolbarState(state: ToolbarState): AppSettings = copy(
        toolbarDock = state.dockEdge,
        toolbarStyle = state.style,
        toolbarPos = String.format(java.util.Locale.US, "%.3f,%.3f", state.floatingPosX.coerceIn(0f, 1f), state.floatingPosY.coerceIn(0f, 1f)),
        toolbarSize = state.size,
        toolbarTools = state.toolOrderSpec,
        toolDefaults = state.perToolDefaults,
    )
}

/** A saved pen: type, colour and thickness, one tap away, with an optional user label. */
@Immutable
data class PenPreset(val type: String, val color: Int, val size: Float, val name: String = "")

/** User-created or built-in sticky note style preset with Notion-like customization. */
@Immutable
data class StickyPreset(
    val id: String,
    val name: String,
    val color: Int,
    val style: String = "classic",
    val paperStyle: String = "plain",
    val font: String = "SANS",
    val fontSize: Float = 28f,
    val cornerRadius: Float = 18f,
    val pinned: Boolean = false,
) {
    companion object {
        val DEFAULT_PRESETS = listOf(
            StickyPreset("p_yellow", "Classic Yellow", 0xFFFFF176.toInt(), "classic", "plain", "SANS", 28f, 18f),
            StickyPreset("p_lined", "Study Lined", 0xFFFFE082.toInt(), "lined", "lined", "SANS", 26f, 18f),
            StickyPreset("p_grid", "Grid Checklist", 0xFFC8E6C9.toInt(), "grid", "grid", "MONO", 24f, 18f),
            StickyPreset("p_rose", "Rose Memo", 0xFFFFCDD2.toInt(), "tinted", "plain", "SERIF", 28f, 20f),
            StickyPreset("p_lavender", "Lavender Idea", 0xFFE1BEE7.toInt(), "classic", "plain", "HAND", 30f, 22f),
            StickyPreset("p_ocean", "Ocean Action", 0xFFB3E5FC.toInt(), "outline", "dotted", "SANS", 26f, 18f),
        )
    }
}

/** Curated or user-saved palette of toolbar colours that can be applied to any drawing tool in one tap. */
@Immutable
data class ColorPalettePreset(
    val id: String,
    val name: String,
    val colors: List<Int>,
    val builtIn: Boolean = false,
) {
    companion object {
        val DEFAULT_PRESETS: List<ColorPalettePreset> = listOf(
            ColorPalettePreset(
                id = "cp_classic",
                name = "Classic",
                colors = listOf(
                    0xFF1B1F2A, 0xFF1D4ED8, 0xFFDC2626, 0xFF15803D,
                    0xFF7C3AED, 0xFFEA580C, 0xFF0D9488, 0xFFDB2777,
                ).map { it.toInt() },
                builtIn = true,
            ),
            ColorPalettePreset(
                id = "cp_study",
                name = "Study Notes",
                colors = listOf(
                    0xFF111827, 0xFF2563EB, 0xFFE11D48, 0xFF059669,
                    0xFFD97706, 0xFF6D28D9, 0xFF0284C7, 0xFF475569,
                ).map { it.toInt() },
                builtIn = true,
            ),
            ColorPalettePreset(
                id = "cp_pastel",
                name = "Pastel",
                colors = listOf(
                    0xFF64748B, 0xFF93C5FD, 0xFFFDA4AF, 0xFF86EFAC,
                    0xFFC4B5FD, 0xFFFDBA74, 0xFF67E8F9, 0xFFF9A8D4,
                ).map { it.toInt() },
                builtIn = true,
            ),
            ColorPalettePreset(
                id = "cp_earth",
                name = "Earth & Ink",
                colors = listOf(
                    0xFF292524, 0xFF78350F, 0xFFB45309, 0xFF4D7C0F,
                    0xFF115E59, 0xFF9A3412, 0xFF6B705C, 0xFFA98467,
                ).map { it.toInt() },
                builtIn = true,
            ),
            ColorPalettePreset(
                id = "cp_vivid",
                name = "Vivid",
                colors = listOf(
                    0xFF000000, 0xFF0066FF, 0xFFFF2D55, 0xFF00C853,
                    0xFFFF9500, 0xFFAF52DE, 0xFF00B8D4, 0xFFFFD600,
                ).map { it.toInt() },
                builtIn = true,
            ),
            ColorPalettePreset(
                id = "cp_highlight",
                name = "Highlighter",
                colors = listOf(
                    0xFFFFF176, 0xFFA5F3FC, 0xFFFBCFE8, 0xFFBBF7D0,
                    0xFFFED7AA, 0xFFDDD6FE, 0xFFFEF08A, 0xFFD9F99D,
                ).map { it.toInt() },
                builtIn = true,
            ),
            ColorPalettePreset(
                id = "cp_mono",
                name = "Monochrome",
                colors = listOf(
                    0xFF000000, 0xFF1F2937, 0xFF374151, 0xFF4B5563,
                    0xFF6B7280, 0xFF9CA3AF, 0xFFD1D5DB, 0xFFFFFFFF,
                ).map { it.toInt() },
                builtIn = true,
            ),
        )
    }
}

/** Small key-value store; every screen observes [settings]. */
class SettingsStore private constructor(context: Context, file: String = "settings") {
    private val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings

    /** Narrow lifecycle-safe selector stream so composables recompose only when their slice changes. */
    inline fun <T> select(crossinline mapper: (AppSettings) -> T): Flow<T> =
        settings.map { mapper(it) }.distinctUntilChanged()

    private inline fun <reified E : Enum<E>> enumOf(key: String, def: E): E =
        runCatching { enumValueOf<E>(prefs.getString(key, def.name) ?: def.name) }.getOrDefault(def)

    private fun uiColorSchemeOf(key: String, def: UiColorScheme): UiColorScheme =
        enumOf(key, def)

    private fun motionStyleOf(key: String, def: MotionStyle): MotionStyle =
        enumOf(key, def)

    private fun b(key: String, def: Boolean) = prefs.getBoolean(key, def)

    private fun load(): AppSettings {
        val d = AppSettings()
        val legacyStraight = prefs.getBoolean("hlStraight", false)
        return AppSettings(
            stylusOnly = !b("fingerDrawingOptIn", false),
            sideButton = enumOf("sideButton", d.sideButton),
            palmRejection = b("palmRejection", d.palmRejection),
            touchSensitivity = prefs.getFloat("touchSensitivity", d.touchSensitivity).coerceIn(0.4f, 2.0f),
            haptics = b("haptics", d.haptics),
            scribbleToErase = b("scribble", d.scribbleToErase),
            scribbleSensitivity = enumOf("scribbleSens", d.scribbleSensitivity),
            holdToShape = b("holdShape", d.holdToShape),
            circleToLasso = b("circleLasso", d.circleToLasso),
            tripleTapToText = b("tripleTapToText", d.tripleTapToText),
            videoInToolbar = b("videoToolbarVisible", d.videoInToolbar),
            fingerTapUndo = b("fingerTapUndo", d.fingerTapUndo),
            doubleTapZoom = b("doubleTapZoom", d.doubleTapZoom),
            scroll = enumOf("scroll", d.scroll),
            fullPageMode = b("fullPageMode", d.fullPageMode),
            pullToAddPage = b("pullToAdd", d.pullToAddPage),
            paperTint = enumOf("paperTint", d.paperTint),
            defaultPaper = enumOf("defaultPaper", d.defaultPaper),
            deskColor = enumOf("deskColor2", d.deskColor),
            pageNumbers = b("pageNumbers", d.pageNumbers),
            keepScreenOn = b("keepScreenOn", d.keepScreenOn),
            darkPdf = run {
                val rawMode = prefs.getString("pdfDisplayMode", null)
                if (rawMode != null) rawMode == PdfDisplayMode.DARK.name else b("darkPdf", d.darkPdf)
            },
            pdfDisplayMode = run {
                val rawMode = prefs.getString("pdfDisplayMode", null)
                if (rawMode != null) {
                    runCatching { PdfDisplayMode.valueOf(rawMode) }.getOrDefault(d.pdfDisplayMode)
                } else if (b("darkPdf", d.darkPdf)) {
                    PdfDisplayMode.DARK
                } else {
                    PdfDisplayMode.LIGHT
                }
            },
            toolbarDock = prefs.getString("toolbarDock", d.toolbarDock.name).let { raw ->
                if (raw == "HEADER") ToolbarDock.TOP
                else runCatching { ToolbarDock.valueOf(raw ?: d.toolbarDock.name) }.getOrDefault(d.toolbarDock)
            },
            companionPet = enumOf("companionPet", d.companionPet),
            toolbarPaper = enumOf("toolbarPaper", d.toolbarPaper),
            toolbarStyle = enumOf("toolbarStyle", d.toolbarStyle),
            toolbarPos = prefs.getString("toolbarPos", d.toolbarPos) ?: d.toolbarPos,
            toolDefaults = ToolDefaults(
                handwritingLanguage = prefs.getString("handwritingLanguage", "en-US") ?: "en-US",
                autoScript = prefs.getString("autoScript", null).orEmpty().ifBlank { d.toolDefaults.autoScript },
                customHandwritingFontPath = prefs.getString("customHwFont", "") ?: "",
                autoHandwriting = b("autoHandwriting", prefs.getString("autoScript", null).orEmpty().isNotBlank()),
                writeToMath = b("writeToMath", d.toolDefaults.writeToMath),
                alignHandwriting = b("alignHandwriting", true),
                dynamicBoldHandwriting = b("dynamicBoldHw", d.toolDefaults.dynamicBoldHandwriting),
                autoSpellCheck = b("autoSpellCheck", d.toolDefaults.autoSpellCheck),
                pressureEnabled = b("pressureEnabled", true),
                pressureSensitivity = prefs.getFloat("tdPressSens", d.toolDefaults.pressureSensitivity).coerceIn(0.3f, 2.0f),
                penStabilization = prefs.getFloat("tdPenStab", d.toolDefaults.penStabilization).coerceIn(0f, 1f),
                penTaper = prefs.getFloat("tdPenTaper", d.toolDefaults.penTaper).coerceIn(0f, 1f),
                penTiltShading = b("tdPenTilt", d.toolDefaults.penTiltShading),
                penNibRoundness = prefs.getFloat("tdPenRound", d.toolDefaults.penNibRoundness).coerceIn(0.25f, 1f),
                penNibAngleDeg = prefs.getFloat("tdPenAngle", d.toolDefaults.penNibAngleDeg).coerceIn(0f, 180f),
                penStrokeStyle = prefs.getString("tdPenStyle", d.toolDefaults.penStrokeStyle) ?: d.toolDefaults.penStrokeStyle,
                crayonGrain = prefs.getFloat("tdCrayonGrain", d.toolDefaults.crayonGrain).coerceIn(0.15f, 1f),
                crayonOpacity = prefs.getFloat("tdCrayonOp", d.toolDefaults.crayonOpacity).coerceIn(0.35f, 1f),
                tapSelect = b("tapSelect", false),
                penOpacity = prefs.getFloat("tdPenOp", d.toolDefaults.penOpacity).coerceIn(0.15f, 1f),
                shapeOpacity = prefs.getFloat("tdShapeOp", d.toolDefaults.shapeOpacity).coerceIn(0.15f, 1f),
                textOpacity = prefs.getFloat("tdTextOp", d.toolDefaults.textOpacity).coerceIn(0.2f, 1f),
                stickerScale = prefs.getFloat("tdStickerScale", d.toolDefaults.stickerScale).coerceIn(0.4f, 2f),
                stickerOpacity = prefs.getFloat("tdStickerOp", d.toolDefaults.stickerOpacity).coerceIn(0.2f, 1f),
                stickerLockAspect = b("tdStickerAspect", d.toolDefaults.stickerLockAspect),
                imageWidthRatio = prefs.getFloat("tdImgRatio", d.toolDefaults.imageWidthRatio).coerceIn(0.2f, 0.95f),
                imageOpacity = prefs.getFloat("tdImgOp", d.toolDefaults.imageOpacity).coerceIn(0.2f, 1f),
                imageLockAspect = b("tdImgAspect", d.toolDefaults.imageLockAspect),
                imageBorder = b("tdImgBorder", d.toolDefaults.imageBorder),
            ),
            hideToolsWhenRecording = b("hideRec", d.hideToolsWhenRecording),
            studyTimer = b("studyTimer", d.studyTimer),
            liveActivities = b("liveActivities", d.liveActivities),
            studyAutoStart = b("studyAuto", d.studyAutoStart),
            studySeconds = b("studySec", d.studySeconds),
            studyIdleMinutes = prefs.getInt("studyIdle", d.studyIdleMinutes),
            defaultPreset = enumOf("defPreset", d.defaultPreset),
            defaultLandscape = b("defLand", d.defaultLandscape),
            defaultCoverPage = b("defCover", d.defaultCoverPage),
            toolbarSize = enumOf("toolbarSize", d.toolbarSize),
            showTabs = b("showTabs", d.showTabs),
            toolbarTools = prefs.getString("toolbarTools", "") ?: "",
            autoUpdateCheck = b("autoUpdate", d.autoUpdateCheck),
            updateReminders = b("updRemind", d.updateReminders),
            penHaptics = b("penHaptics", d.penHaptics),
            paperSound = b("paperSound", d.paperSound),
            paperHaptics = b("paperHaptics", d.paperHaptics),
            paperVolume = prefs.getFloat("paperVol", d.paperVolume),
            bookFlipSound = b("bookFlipSound", d.bookFlipSound),
            performanceMode = enumOf("performanceMode", d.performanceMode),
            screenRefreshRate = enumOf("screenRefreshRate", d.screenRefreshRate),
            cornerRoundnessDp = prefs.getFloat("cornerRoundnessDp", d.cornerRoundnessDp).coerceIn(8f, 32f),
            penName = prefs.getString("penName", d.penName) ?: d.penName,
            hoverCursor = b("hoverCursor", d.hoverCursor),
            customHoverIconPath = prefs.getString("customHoverIconPath", "") ?: "",
            hoverIconSizeDp = prefs.getFloat("hoverIconSizeDp", d.hoverIconSizeDp).coerceIn(12f, 48f),
            penClickDelay = enumOf("penClickDelay", d.penClickDelay),
            onboardingDone = b("onboardingDone", d.onboardingDone),
            supportReminders = b("supportReminders", d.supportReminders),
            eraserMode = enumOf("eraserMode", d.eraserMode),
            eraseHighlighterOnly = b("eraseHlOnly", d.eraseHighlighterOnly),
            eraserFilter = EraserFilter(
                ink = b("eraseInk", true),
                highlighter = b("eraseHl", true),
                shapes = b("eraseShapes", true),
                text = b("eraseText", false),
                stickyAndTape = b("eraseStickyTape", false),
                tablesAndCharts = b("eraseTablesCharts", false),
                images = b("eraseImages", false),
            ),
            eraserAutoSwitch = b("eraserAutoSwitch", d.eraserAutoSwitch),
            highlighterBehind = b("hlBehind", d.highlighterBehind),
            highlighterIgnoreTilt = b("hlIgnoreTilt", d.highlighterIgnoreTilt),
            highlighterMode = if (!prefs.contains("hlMode") && legacyStraight) HighlighterMode.STRAIGHT else enumOf("hlMode", d.highlighterMode),
            laserSeconds = prefs.getFloat("laserSeconds", d.laserSeconds),
            laserColor = prefs.getInt("laserColor", d.laserColor),
            laserMode = enumOf("laserMode", d.laserMode),
            featureGuideSeen = if (prefs.contains("featureGuideSeen")) {
                b("featureGuideSeen", d.featureGuideSeen)
            } else {
                // Existing active users who completed onboarding don't get forced; beginners always see it.
                b("onboardingDone", d.onboardingDone)
            },
            highlighterOpacity = prefs.getFloat("hlOpacity2", d.highlighterOpacity),
            lassoAfterShape = b("lassoAfterShape", d.lassoAfterShape),
            lassoMode = enumOf("lassoMode", d.lassoMode),
            lassoFilter = LassoFilter(
                ink = b("lassoInk", true), highlighter = b("lassoHl", true), text = b("lassoText", true),
                images = b("lassoImages", true), other = b("lassoOther", true),
            ),
            lassoTouching = b("lassoTouching", d.lassoTouching),
            themeMode = enumOf("themeMode", d.themeMode),
            naturalNight = b("naturalNight", d.naturalNight),
            uiColorScheme = uiColorSchemeOf("uiColorScheme", d.uiColorScheme),
            accent = enumOf("accent", d.accent),
            gradientTitles = b("gradientTitles", d.gradientTitles),
            colorfulUiText = b("colorfulUiText", d.colorfulUiText),
            appFont = enumOf("appFont", d.appFont),
            motionStyle = motionStyleOf("motionStyle", d.motionStyle),
            liveBlur = b("liveBlur", true),
            topScrollBlur = b("topScrollBlur", d.topScrollBlur),
            quickPens = b("quickPens", d.quickPens),
            twoPenBoxes = b("twoPenBoxes", d.twoPenBoxes),
            localPens = b("localPens", d.localPens),
            tintPhotos = b("tintPhotos", d.tintPhotos),
            scrollStacking = b("scrollStacking", d.scrollStacking),
            classicAppearance = b("classicAppearance", d.classicAppearance),
            reduceEffects = b("reduceEffects", d.reduceEffects),
            removeAnimations = b("removeAnimations", d.removeAnimations),
            iosBottomNavBarExperimental = b("iosBottomNavBarExperimental", d.iosBottomNavBarExperimental),
            material3ExpressiveExperimental = b("material3ExpressiveExperimental", d.material3ExpressiveExperimental),
            studioPrismUiExperimental = b("studioPrismUiExperimental", d.studioPrismUiExperimental),
            scrollRevealExperimental = b("scrollRevealExperimental", d.scrollRevealExperimental),
            proCraftEnabled = b("proCraftEnabled", d.proCraftEnabled),
            proCraftDockOrder = prefs.getString("proCraftDockOrder", "").orEmpty(),
            proCraftControlSize = ToolbarSize.entries.firstOrNull {
                it.name == prefs.getString("proCraftControlSize", null)
            } ?: ToolbarSize.REGULAR,
            proCraftAccent = AccentColor.entries.firstOrNull { it.name == prefs.getString("proCraftAccent", null) },
            proCraftHiddenElements = prefs.getString("proCraftHiddenElements", "") ?: "",
            pdfPackInstalled = b("pdfPackInstalled", d.pdfPackInstalled),
            lastSeenVersionCode = prefs.getInt("lastSeenVersionCode", d.lastSeenVersionCode),
            showHoverTooltips = b("showHoverTooltips", d.showHoverTooltips),
            appIcon = enumOf("appIcon", d.appIcon),
            autoSendCrashReports = b("autoSendCrashReports", d.autoSendCrashReports),
            workspaceBgImage = prefs.getString("workspaceBgImage", "") ?: "",
            workspaceBgOpacity = prefs.getFloat("workspaceBgOpacity", d.workspaceBgOpacity).coerceIn(0.1f, 0.85f),
            thumbCovers = b("thumbCovers", d.thumbCovers),
            pomodoroMinutes = prefs.getInt("pomodoroMinutes", d.pomodoroMinutes),
            googleUid = prefs.getString("googleUid", "") ?: "",
            googleEmail = prefs.getString("googleEmail", "") ?: "",
            googleName = prefs.getString("googleName", "") ?: "",
            storageFolderUri = prefs.getString("storageFolderUri", "") ?: "",
            storageFolderLabel = prefs.getString("storageFolderLabel", "") ?: "",
            cloudProvider = prefs.getString("cloudProvider", d.cloudProvider) ?: d.cloudProvider,
            cloudLastSyncAt = prefs.getLong("cloudLastSyncAt", d.cloudLastSyncAt),
            cloudAutoSync = b("cloudAutoSync", d.cloudAutoSync),
            cloudFolderPath = prefs.getString("cloudFolderPath", d.cloudFolderPath) ?: d.cloudFolderPath,
            webDavUrl = prefs.getString("webDavUrl", d.webDavUrl) ?: d.webDavUrl,
            webDavUsername = prefs.getString("webDavUsername", d.webDavUsername) ?: d.webDavUsername,
            accountEmail = prefs.getString("accountEmail", d.accountEmail) ?: d.accountEmail,
            accountDisplayName = prefs.getString("accountDisplayName", d.accountDisplayName) ?: d.accountDisplayName,
            pairedDevicesJson = prefs.getString("pairedDevicesJson", d.pairedDevicesJson) ?: d.pairedDevicesJson,
            dismissedDevMessageIds = prefs.getString("dismissedDevMessageIds", d.dismissedDevMessageIds) ?: d.dismissedDevMessageIds,
            snowfallEnabled = b("snowfallEnabled", d.snowfallEnabled),
            snowfallAppIcon = b("snowfallAppIcon", d.snowfallAppIcon),
            lastNewYearWishYear = prefs.getInt("lastNewYearWishYear", d.lastNewYearWishYear),
            appLanguage = prefs.getString("appLanguage", "") ?: "",
            customStickyPresetsJson = prefs.getString("customStickyPresetsJson", "") ?: "",
            customColorPresetsJson = prefs.getString("customColorPresetsJson", "") ?: "",
            encryptLocalData = b("encryptLocalData", d.encryptLocalData),
            connectedAssistantEnabled = b("connectedAssistantEnabled", d.connectedAssistantEnabled),
            selectedVoiceModelId = prefs.getString("selectedVoiceModelId", d.selectedVoiceModelId) ?: d.selectedVoiceModelId,
            readAloudSpeed = prefs.getFloat("readAloudSpeed", d.readAloudSpeed).coerceIn(0.75f, 2.0f),
            showReadAloudCaptions = b("showReadAloudCaptions", d.showReadAloudCaptions),
            showReadAloudPlayer = b("showReadAloudPlayer", d.showReadAloudPlayer),
            stickyAutoPaginate = b("stickyAutoPaginate", d.stickyAutoPaginate),
            openWhereYouLeft = b("openWhereYouLeft", d.openWhereYouLeft),
            lastScreenRoute = prefs.getString("lastScreenRoute", d.lastScreenRoute) ?: d.lastScreenRoute,
            lastNotebookId = prefs.getString("lastNotebookId", d.lastNotebookId) ?: d.lastNotebookId,
            pdfAccurateColors = b("pdfAccurateColors", d.pdfAccurateColors),
            librarySort = prefs.getString("librarySort", d.librarySort) ?: d.librarySort,
            libraryListView = b("libraryListView", d.libraryListView),
            libraryShelfTheme = enumOf("libraryShelfTheme", d.libraryShelfTheme),
            readerShelfTheme = enumOf("readerShelfTheme", d.readerShelfTheme),
            showProgressTracker = b("showProgressTracker", d.showProgressTracker),
            customShelfCategoriesJson = prefs.getString("customShelfCategoriesJson", "") ?: "",
        )
    }

    fun update(block: (AppSettings) -> AppSettings) {
        val prev = _settings.value
        val s = block(prev)
        if (s == prev) return
        _settings.value = s
        val ed = prefs.edit()
        var dirty = false
        fun putB(k: String, old: Boolean, now: Boolean) { if (old != now) { ed.putBoolean(k, now); dirty = true } }
        fun putI(k: String, old: Int, now: Int) { if (old != now) { ed.putInt(k, now); dirty = true } }
        fun putL(k: String, old: Long, now: Long) { if (old != now) { ed.putLong(k, now); dirty = true } }
        fun putF(k: String, old: Float, now: Float) { if (old != now) { ed.putFloat(k, now); dirty = true } }
        fun putS(k: String, old: String, now: String) { if (old != now) { ed.putString(k, now); dirty = true } }

        putB("fingerDrawingOptIn", !prev.stylusOnly, !s.stylusOnly)
        putS("sideButton", prev.sideButton.name, s.sideButton.name)
        putB("palmRejection", prev.palmRejection, s.palmRejection)
        putF("touchSensitivity", prev.touchSensitivity.coerceIn(0.4f, 2.0f), s.touchSensitivity.coerceIn(0.4f, 2.0f))
        putB("haptics", prev.haptics, s.haptics)
        putB("scribble", prev.scribbleToErase, s.scribbleToErase)
        putS("scribbleSens", prev.scribbleSensitivity.name, s.scribbleSensitivity.name)
        putB("holdShape", prev.holdToShape, s.holdToShape)
        putB("circleLasso", prev.circleToLasso, s.circleToLasso)
        putB("tripleTapToText", prev.tripleTapToText, s.tripleTapToText)
        putB("videoToolbarVisible", prev.videoInToolbar, s.videoInToolbar)
        putB("fingerTapUndo", prev.fingerTapUndo, s.fingerTapUndo)
        putB("doubleTapZoom", prev.doubleTapZoom, s.doubleTapZoom)
        putS("scroll", prev.scroll.name, s.scroll.name)
        putB("fullPageMode", prev.fullPageMode, s.fullPageMode)
        putB("pullToAdd", prev.pullToAddPage, s.pullToAddPage)
        putS("paperTint", prev.paperTint.name, s.paperTint.name)
        putS("defaultPaper", prev.defaultPaper.name, s.defaultPaper.name)
        putS("deskColor2", prev.deskColor.name, s.deskColor.name)
        putB("pageNumbers", prev.pageNumbers, s.pageNumbers)
        putB("keepScreenOn", prev.keepScreenOn, s.keepScreenOn)
        putB("darkPdf", prev.darkPdf, s.pdfDisplayMode == PdfDisplayMode.DARK)
        putS("pdfDisplayMode", prev.pdfDisplayMode.name, s.pdfDisplayMode.name)
        putS("toolbarDock", prev.toolbarDock.name, s.toolbarDock.name)
        putS("companionPet", prev.companionPet.name, s.companionPet.name)
        putS("toolbarPaper", prev.toolbarPaper.name, s.toolbarPaper.name)
        putS("toolbarStyle", prev.toolbarStyle.name, s.toolbarStyle.name)
        putS("toolbarPos", prev.toolbarPos, s.toolbarPos)

        if (prev.toolDefaults != s.toolDefaults) {
            val pt = prev.toolDefaults
            val nt = s.toolDefaults
            putB("autoHandwriting", pt.autoHandwriting, nt.autoHandwriting)
            putB("writeToMath", pt.writeToMath, nt.writeToMath)
            putB("alignHandwriting", pt.alignHandwriting, nt.alignHandwriting)
            putB("dynamicBoldHw", pt.dynamicBoldHandwriting, nt.dynamicBoldHandwriting)
            putB("autoSpellCheck", pt.autoSpellCheck, nt.autoSpellCheck)
            putS("handwritingLanguage", pt.handwritingLanguage, nt.handwritingLanguage)
            putS("autoScript", pt.autoScript, nt.autoScript)
            putS("customHwFont", pt.customHandwritingFontPath, nt.customHandwritingFontPath)
            putB("pressureEnabled", pt.pressureEnabled, nt.pressureEnabled)
            putF("tdPressSens", pt.pressureSensitivity.coerceIn(0.3f, 2.0f), nt.pressureSensitivity.coerceIn(0.3f, 2.0f))
            putF("tdPenStab", pt.penStabilization.coerceIn(0f, 1f), nt.penStabilization.coerceIn(0f, 1f))
            putF("tdPenTaper", pt.penTaper.coerceIn(0f, 1f), nt.penTaper.coerceIn(0f, 1f))
            putB("tdPenTilt", pt.penTiltShading, nt.penTiltShading)
            putF("tdPenRound", pt.penNibRoundness.coerceIn(0.25f, 1f), nt.penNibRoundness.coerceIn(0.25f, 1f))
            putF("tdPenAngle", pt.penNibAngleDeg.coerceIn(0f, 180f), nt.penNibAngleDeg.coerceIn(0f, 180f))
            putS("tdPenStyle", pt.penStrokeStyle, nt.penStrokeStyle)
            putF("tdCrayonGrain", pt.crayonGrain.coerceIn(0.15f, 1f), nt.crayonGrain.coerceIn(0.15f, 1f))
            putF("tdCrayonOp", pt.crayonOpacity.coerceIn(0.35f, 1f), nt.crayonOpacity.coerceIn(0.35f, 1f))
            putB("tapSelect", pt.tapSelect, nt.tapSelect)
            putF("tdPenOp", pt.penOpacity.coerceIn(0.15f, 1f), nt.penOpacity.coerceIn(0.15f, 1f))
            putF("tdShapeOp", pt.shapeOpacity.coerceIn(0.15f, 1f), nt.shapeOpacity.coerceIn(0.15f, 1f))
            putF("tdTextOp", pt.textOpacity.coerceIn(0.2f, 1f), nt.textOpacity.coerceIn(0.2f, 1f))
            putF("tdStickerScale", pt.stickerScale.coerceIn(0.4f, 2f), nt.stickerScale.coerceIn(0.4f, 2f))
            putF("tdStickerOp", pt.stickerOpacity.coerceIn(0.2f, 1f), nt.stickerOpacity.coerceIn(0.2f, 1f))
            putB("tdStickerAspect", pt.stickerLockAspect, nt.stickerLockAspect)
            putF("tdImgRatio", pt.imageWidthRatio.coerceIn(0.2f, 0.95f), nt.imageWidthRatio.coerceIn(0.2f, 0.95f))
            putF("tdImgOp", pt.imageOpacity.coerceIn(0.2f, 1f), nt.imageOpacity.coerceIn(0.2f, 1f))
            putB("tdImgAspect", pt.imageLockAspect, nt.imageLockAspect)
            putB("tdImgBorder", pt.imageBorder, nt.imageBorder)
        }

        putB("hideRec", prev.hideToolsWhenRecording, s.hideToolsWhenRecording)
        putB("studyTimer", prev.studyTimer, s.studyTimer)
        putB("liveActivities", prev.liveActivities, s.liveActivities)
        putB("studyAuto", prev.studyAutoStart, s.studyAutoStart)
        putB("studySec", prev.studySeconds, s.studySeconds)
        putI("studyIdle", prev.studyIdleMinutes, s.studyIdleMinutes)
        putS("defPreset", prev.defaultPreset.name, s.defaultPreset.name)
        putB("defLand", prev.defaultLandscape, s.defaultLandscape)
        putB("defCover", prev.defaultCoverPage, s.defaultCoverPage)
        putS("toolbarSize", prev.toolbarSize.name, s.toolbarSize.name)
        putB("showTabs", prev.showTabs, s.showTabs)
        putS("toolbarTools", prev.toolbarTools, s.toolbarTools)
        putB("autoUpdate", prev.autoUpdateCheck, s.autoUpdateCheck)
        putB("updRemind", prev.updateReminders, s.updateReminders)
        putB("penHaptics", prev.penHaptics, s.penHaptics)
        putB("paperSound", prev.paperSound, s.paperSound)
        putB("paperHaptics", prev.paperHaptics, s.paperHaptics)
        putF("paperVol", prev.paperVolume, s.paperVolume)
        putB("bookFlipSound", prev.bookFlipSound, s.bookFlipSound)
        putS("performanceMode", prev.performanceMode.name, s.performanceMode.name)
        putS("screenRefreshRate", prev.screenRefreshRate.name, s.screenRefreshRate.name)
        putF("cornerRoundnessDp", prev.cornerRoundnessDp.coerceIn(8f, 32f), s.cornerRoundnessDp.coerceIn(8f, 32f))
        putS("penName", prev.penName, s.penName)
        putB("hoverCursor", prev.hoverCursor, s.hoverCursor)
        putS("customHoverIconPath", prev.customHoverIconPath, s.customHoverIconPath)
        putF("hoverIconSizeDp", prev.hoverIconSizeDp.coerceIn(12f, 48f), s.hoverIconSizeDp.coerceIn(12f, 48f))
        putS("penClickDelay", prev.penClickDelay.name, s.penClickDelay.name)
        putB("onboardingDone", prev.onboardingDone, s.onboardingDone)
        putB("supportReminders", prev.supportReminders, s.supportReminders)
        putS("eraserMode", prev.eraserMode.name, s.eraserMode.name)
        putB("eraseHlOnly", prev.eraseHighlighterOnly, s.eraseHighlighterOnly)
        if (prev.eraserFilter != s.eraserFilter) {
            putB("eraseInk", prev.eraserFilter.ink, s.eraserFilter.ink)
            putB("eraseHl", prev.eraserFilter.highlighter, s.eraserFilter.highlighter)
            putB("eraseShapes", prev.eraserFilter.shapes, s.eraserFilter.shapes)
            putB("eraseText", prev.eraserFilter.text, s.eraserFilter.text)
            putB("eraseStickyTape", prev.eraserFilter.stickyAndTape, s.eraserFilter.stickyAndTape)
            putB("eraseTablesCharts", prev.eraserFilter.tablesAndCharts, s.eraserFilter.tablesAndCharts)
            putB("eraseImages", prev.eraserFilter.images, s.eraserFilter.images)
        }
        putB("eraserAutoSwitch", prev.eraserAutoSwitch, s.eraserAutoSwitch)
        putB("hlBehind", prev.highlighterBehind, s.highlighterBehind)
        putB("hlIgnoreTilt", prev.highlighterIgnoreTilt, s.highlighterIgnoreTilt)
        putS("hlMode", prev.highlighterMode.name, s.highlighterMode.name)
        putF("laserSeconds", prev.laserSeconds, s.laserSeconds)
        putI("laserColor", prev.laserColor, s.laserColor)
        putS("laserMode", prev.laserMode.name, s.laserMode.name)
        putB("featureGuideSeen", prev.featureGuideSeen, s.featureGuideSeen)
        putF("hlOpacity2", prev.highlighterOpacity, s.highlighterOpacity)
        putB("lassoAfterShape", prev.lassoAfterShape, s.lassoAfterShape)
        putS("lassoMode", prev.lassoMode.name, s.lassoMode.name)
        if (prev.lassoFilter != s.lassoFilter) {
            putB("lassoInk", prev.lassoFilter.ink, s.lassoFilter.ink)
            putB("lassoHl", prev.lassoFilter.highlighter, s.lassoFilter.highlighter)
            putB("lassoText", prev.lassoFilter.text, s.lassoFilter.text)
            putB("lassoImages", prev.lassoFilter.images, s.lassoFilter.images)
            putB("lassoOther", prev.lassoFilter.other, s.lassoFilter.other)
        }
        putB("lassoTouching", prev.lassoTouching, s.lassoTouching)
        putS("themeMode", prev.themeMode.name, s.themeMode.name)
        putB("naturalNight", prev.naturalNight, s.naturalNight)
        putS("uiColorScheme", prev.uiColorScheme.name, s.uiColorScheme.name)
        putS("accent", prev.accent.name, s.accent.name)
        putB("gradientTitles", prev.gradientTitles, s.gradientTitles)
        putB("colorfulUiText", prev.colorfulUiText, s.colorfulUiText)
        putS("appFont", prev.appFont.name, s.appFont.name)
        putS("motionStyle", prev.motionStyle.name, s.motionStyle.name)
        putB("liveBlur", prev.liveBlur, s.liveBlur)
        putB("topScrollBlur", prev.topScrollBlur, s.topScrollBlur)
        putB("quickPens", prev.quickPens, s.quickPens)
        putB("twoPenBoxes", prev.twoPenBoxes, s.twoPenBoxes)
        putB("localPens", prev.localPens, s.localPens)
        putB("tintPhotos", prev.tintPhotos, s.tintPhotos)
        putB("scrollStacking", prev.scrollStacking, s.scrollStacking)
        putB("classicAppearance", prev.classicAppearance, s.classicAppearance)
        putB("reduceEffects", prev.reduceEffects, s.reduceEffects)
        putB("removeAnimations", prev.removeAnimations, s.removeAnimations)
        putB("iosBottomNavBarExperimental", prev.iosBottomNavBarExperimental, s.iosBottomNavBarExperimental)
        putB("material3ExpressiveExperimental", prev.material3ExpressiveExperimental, s.material3ExpressiveExperimental)
        putB("studioPrismUiExperimental", prev.studioPrismUiExperimental, s.studioPrismUiExperimental)
        putB("scrollRevealExperimental", prev.scrollRevealExperimental, s.scrollRevealExperimental)
        putB("proCraftEnabled", prev.proCraftEnabled, s.proCraftEnabled)
        putS("proCraftDockOrder", prev.proCraftDockOrder, s.proCraftDockOrder)
        putS("proCraftControlSize", prev.proCraftControlSize.name, s.proCraftControlSize.name)
        putS("proCraftAccent", prev.proCraftAccent?.name.orEmpty(), s.proCraftAccent?.name.orEmpty())
        putS("proCraftHiddenElements", prev.proCraftHiddenElements, s.proCraftHiddenElements)
        putB("pdfPackInstalled", prev.pdfPackInstalled, s.pdfPackInstalled)
        putI("lastSeenVersionCode", prev.lastSeenVersionCode, s.lastSeenVersionCode)
        putB("showHoverTooltips", prev.showHoverTooltips, s.showHoverTooltips)
        putS("appIcon", prev.appIcon.name, s.appIcon.name)
        putB("autoSendCrashReports", prev.autoSendCrashReports, s.autoSendCrashReports)
        putS("workspaceBgImage", prev.workspaceBgImage, s.workspaceBgImage)
        putF("workspaceBgOpacity", prev.workspaceBgOpacity, s.workspaceBgOpacity.coerceIn(0.1f, 0.85f))
        putB("thumbCovers", prev.thumbCovers, s.thumbCovers)
        putI("pomodoroMinutes", prev.pomodoroMinutes, s.pomodoroMinutes)
        putS("googleUid", prev.googleUid, s.googleUid)
        putS("googleEmail", prev.googleEmail, s.googleEmail)
        putS("googleName", prev.googleName, s.googleName)
        putS("storageFolderUri", prev.storageFolderUri, s.storageFolderUri)
        putS("storageFolderLabel", prev.storageFolderLabel, s.storageFolderLabel)
        putS("cloudProvider", prev.cloudProvider, s.cloudProvider)
        putL("cloudLastSyncAt", prev.cloudLastSyncAt, s.cloudLastSyncAt)
        putB("cloudAutoSync", prev.cloudAutoSync, s.cloudAutoSync)
        putS("cloudFolderPath", prev.cloudFolderPath, s.cloudFolderPath)
        putS("webDavUrl", prev.webDavUrl, s.webDavUrl)
        putS("webDavUsername", prev.webDavUsername, s.webDavUsername)
        putS("accountEmail", prev.accountEmail, s.accountEmail)
        putS("accountDisplayName", prev.accountDisplayName, s.accountDisplayName)
        putS("pairedDevicesJson", prev.pairedDevicesJson, s.pairedDevicesJson)
        putS("dismissedDevMessageIds", prev.dismissedDevMessageIds, s.dismissedDevMessageIds)
        putB("snowfallEnabled", prev.snowfallEnabled, s.snowfallEnabled)
        putB("snowfallAppIcon", prev.snowfallAppIcon, s.snowfallAppIcon)
        putI("lastNewYearWishYear", prev.lastNewYearWishYear, s.lastNewYearWishYear)
        putS("appLanguage", prev.appLanguage, s.appLanguage)
        putS("customStickyPresetsJson", prev.customStickyPresetsJson, s.customStickyPresetsJson)
        putS("customColorPresetsJson", prev.customColorPresetsJson, s.customColorPresetsJson)
        putB("encryptLocalData", prev.encryptLocalData, s.encryptLocalData)
        putB("connectedAssistantEnabled", prev.connectedAssistantEnabled, s.connectedAssistantEnabled)
        putS("selectedVoiceModelId", prev.selectedVoiceModelId, s.selectedVoiceModelId)
        putF("readAloudSpeed", prev.readAloudSpeed.coerceIn(0.75f, 2.0f), s.readAloudSpeed.coerceIn(0.75f, 2.0f))
        putB("showReadAloudCaptions", prev.showReadAloudCaptions, s.showReadAloudCaptions)
        putB("showReadAloudPlayer", prev.showReadAloudPlayer, s.showReadAloudPlayer)
        putB("stickyAutoPaginate", prev.stickyAutoPaginate, s.stickyAutoPaginate)
        putB("openWhereYouLeft", prev.openWhereYouLeft, s.openWhereYouLeft)
        putS("lastScreenRoute", prev.lastScreenRoute, s.lastScreenRoute)
        putS("lastNotebookId", prev.lastNotebookId, s.lastNotebookId)
        putB("pdfAccurateColors", prev.pdfAccurateColors, s.pdfAccurateColors)
        if (prev.pdfAccurateColors != s.pdfAccurateColors) {
            com.pronotes.app.editor.PdfColorPipeline.userForceAccurateColors = s.pdfAccurateColors
        }
        putS("librarySort", prev.librarySort, s.librarySort)
        putB("libraryListView", prev.libraryListView, s.libraryListView)
        putS("libraryShelfTheme", prev.libraryShelfTheme.name, s.libraryShelfTheme.name)
        putS("readerShelfTheme", prev.readerShelfTheme.name, s.readerShelfTheme.name)
        putB("showProgressTracker", prev.showProgressTracker, s.showProgressTracker)
        putS("customShelfCategoriesJson", prev.customShelfCategoriesJson, s.customShelfCategoriesJson)

        if (dirty) ed.apply()
    }

    /** Small remembered values (last tool, colours, page numbers). */
    fun pref(key: String, def: String = ""): String = prefs.getString("p_$key", def) ?: def
    fun setPref(key: String, value: String) { prefs.edit().putString("p_$key", value).apply() }

    /** Per-tool colour swatches survive restarts. Up to 16 per tool. */
    fun swatches(tool: String, default: List<Int>): List<Int> =
        prefs.getString("swatch_$tool", null)?.split(',')?.mapNotNull { it.toIntOrNull() }?.distinct()?.take(16)?.takeIf { it.isNotEmpty() } ?: default.distinct().take(16)

    fun saveSwatches(tool: String, colors: List<Int>) {
        val encoded = colors.distinct().take(16).joinToString(",")
        if (prefs.getString("swatch_$tool", null) != encoded) prefs.edit().putString("swatch_$tool", encoded).apply()
    }

    fun recentColors(): List<Int> =
        (prefs.getString("recentColors", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }

    fun pushRecentColor(c: Int) {
        val list = (listOf(c) + recentColors().filter { it != c }).take(16)
        prefs.edit().putString("recentColors", list.joinToString(",")).apply()
    }

    fun stickyPresets(): List<StickyPreset> {
        val raw = _settings.value.customStickyPresetsJson
        if (raw.isBlank()) return StickyPreset.DEFAULT_PRESETS
        val userList = raw.split(";;").mapNotNull { entry ->
            val p = entry.split("||")
            if (p.size >= 8) {
                StickyPreset(
                    id = p[0],
                    name = p[1],
                    color = p[2].toIntOrNull() ?: 0xFFFFF176.toInt(),
                    style = p[3],
                    paperStyle = p[4],
                    font = p[5],
                    fontSize = p[6].toFloatOrNull() ?: 28f,
                    cornerRadius = p[7].toFloatOrNull() ?: 18f,
                    pinned = p.getOrNull(8)?.toBooleanStrictOrNull() ?: false,
                )
            } else null
        }
        val customIds = userList.map { it.id }.toSet()
        return userList + StickyPreset.DEFAULT_PRESETS.filterNot { it.id in customIds }
    }

    fun saveStickyPreset(preset: StickyPreset) {
        val current = stickyPresets().filterNot { it.id == preset.id }
        val updated = listOf(preset) + current
        val serialized = updated.joinToString(";;") {
            "${it.id}||${it.name}||${it.color}||${it.style}||${it.paperStyle}||${it.font}||${it.fontSize}||${it.cornerRadius}||${it.pinned}"
        }
        update { it.copy(customStickyPresetsJson = serialized) }
    }

    fun deleteStickyPreset(id: String) {
        val updated = stickyPresets().filterNot { it.id == id }
        val serialized = updated.joinToString(";;") {
            "${it.id}||${it.name}||${it.color}||${it.style}||${it.paperStyle}||${it.font}||${it.fontSize}||${it.cornerRadius}||${it.pinned}"
        }
        update { it.copy(customStickyPresetsJson = serialized) }
    }

    fun customColorPalettePresets(): List<ColorPalettePreset> {
        val raw = _settings.value.customColorPresetsJson
        if (raw.isBlank()) return emptyList()
        return raw.split(";;").mapNotNull { entry ->
            val p = entry.split("||")
            if (p.size < 3) return@mapNotNull null
            val cols = p[2].split(',').mapNotNull { it.toIntOrNull() }.distinct().take(16)
            if (cols.isEmpty()) null
            else ColorPalettePreset(id = p[0], name = p[1], colors = cols, builtIn = false)
        }
    }

    fun colorPalettePresets(): List<ColorPalettePreset> =
        customColorPalettePresets() + ColorPalettePreset.DEFAULT_PRESETS

    fun saveColorPalettePreset(name: String, colors: List<Int>): ColorPalettePreset {
        val cleanName = name.trim().replace("||", " ").replace(";;", " ").ifBlank { "My Palette" }.take(28)
        val cleanColors = colors.distinct().take(16).ifEmpty { ColorPalettePreset.DEFAULT_PRESETS.first().colors }
        val existing = customColorPalettePresets()
        val preset = ColorPalettePreset(
            id = "cp_user_${System.currentTimeMillis()}",
            name = cleanName,
            colors = cleanColors,
            builtIn = false,
        )
        val updated = (listOf(preset) + existing.filterNot { it.name.equals(cleanName, ignoreCase = true) }).take(20)
        val serialized = updated.joinToString(";;") { "${it.id}||${it.name}||${it.colors.joinToString(",")}" }
        update { it.copy(customColorPresetsJson = serialized) }
        return preset
    }

    fun deleteColorPalettePreset(id: String) {
        val updated = customColorPalettePresets().filterNot { it.id == id }
        val serialized = updated.joinToString(";;") { "${it.id}||${it.name}||${it.colors.joinToString(",")}" }
        update { it.copy(customColorPresetsJson = serialized) }
    }

    // --------------------------------------------------------------- pens
    private val _pens = MutableStateFlow(loadPens())
    /** Every pen used on this device, with its own settings. */
    val pens: StateFlow<List<PenProfile>> = _pens

    private fun esc(s: String): String = s.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ").replace("|", "/").replace(";", ",")

    private fun normalizePenKey(name: String): String =
        name.trim().lowercase()
            .replace(Regex("[-_ ]?(ble|bt|hid|stylus|pen|digitizer|touchscreen|virtual)$"), "")
            .replace(Regex("[^a-z0-9]"), "")

    private fun dedupePens(list: List<PenProfile>): List<PenProfile> {
        if (list.size <= 1) return list
        val result = mutableListOf<PenProfile>()
        for (p in list) {
            val isGeneric = p.name.equals("Stylus", ignoreCase = true) || p.name.isBlank()
            val norm = normalizePenKey(p.name)
            val existingIdx = result.indexOfFirst { ex ->
                ex.name == p.name ||
                    (isGeneric && result.isNotEmpty()) ||
                    (norm.isNotEmpty() && norm == normalizePenKey(ex.name)) ||
                    (ex.brand == p.brand && ex.brand != "Stylus" && (ex.name.startsWith("pen-") || p.name.startsWith("pen-")))
            }
            if (existingIdx >= 0) {
                val ex = result[existingIdx]
                // Prefer hardware device ID with user's custom alias & configured button actions
                val keepHardwareName = if (ex.name.startsWith("pen-") && !p.name.startsWith("pen-") && !isGeneric) p.name else ex.name
                val keepAlias = ex.alias.ifBlank { p.alias }
                val keepBrand = if (ex.brand != "Stylus") ex.brand else p.brand
                val binding = if (ex.buttonCode > 0) ex else p
                result[existingIdx] = ex.copy(name = keepHardwareName, brand = keepBrand, alias = keepAlias,
                    buttonCode = binding.buttonCode, buttonDevice = binding.buttonDevice,
                    keyBindings = (ex.keyBindings + p.keyBindings).distinctBy { it.device to it.code })
            } else {
                result.add(p)
            }
        }
        return result
    }

    private fun encodeKeyBindings(bindings: List<StylusKeyBinding>): String = org.json.JSONArray().apply {
        bindings.forEach { binding -> put(org.json.JSONObject().put("code", binding.code).put("device", binding.device).put("action", binding.action.name)) }
    }.toString()

    private fun decodeKeyBindings(raw: String): List<StylusKeyBinding> = runCatching {
        val array = org.json.JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            runCatching {
                val obj = array.getJSONObject(index)
                StylusKeyBinding(obj.getInt("code"), obj.getString("device"), PenAction.valueOf(obj.getString("action")))
            }.getOrNull()
        }
    }.getOrDefault(emptyList())

    fun assignStylusKey(penName: String, binding: StylusKeyBinding) {
        savePens(_pens.value.map { profile ->
            val remaining = profile.keyBindings.filterNot { it.code == binding.code && it.device == binding.device }
            profile.copy(keyBindings = if (profile.name == penName) remaining + binding else remaining,
                buttonCode = if (profile.buttonCode == binding.code && profile.buttonDevice == binding.device) 0 else profile.buttonCode,
                buttonDevice = if (profile.buttonCode == binding.code && profile.buttonDevice == binding.device) "" else profile.buttonDevice)
        })
    }

    private fun loadPens(): List<PenProfile> {
        val raw = (prefs.getString("pens", "") ?: "").split('\n').mapNotNull { line ->
            val p = line.split('\t')
            if (p.size < 5) null else runCatching {
                PenProfile(
                    name = p[0],
                    brand = p[1],
                    sideButton = runCatching { SideButton.valueOf(p[2]) }.getOrDefault(SideButton.ERASER),
                    click = runCatching { PenAction.valueOf(p[3]) }.getOrDefault(PenAction.QUICK_WHEEL),
                    doubleClick = runCatching { PenAction.valueOf(p[4]) }.getOrDefault(PenAction.UNDO),
                    alias = p.getOrNull(5) ?: "",
                    buttonCode = p.getOrNull(6)?.toIntOrNull() ?: 0,
                    buttonDevice = p.getOrNull(7).orEmpty(),
                    keyBindings = decodeKeyBindings(p.getOrNull(8).orEmpty()),
                )
            }.getOrNull()
        }
        val clean = dedupePens(raw)
        if (clean.size != raw.size) {
            prefs.edit().putString(
                "pens",
                clean.joinToString("\n") {
                    "${esc(it.name)}\t${esc(it.brand)}\t${it.sideButton}\t${it.click}\t${it.doubleClick}\t${esc(it.alias)}\t${it.buttonCode}\t${esc(it.buttonDevice)}\t${encodeKeyBindings(it.keyBindings)}"
                },
            ).apply()
        }
        return clean
    }

    private fun savePens(list: List<PenProfile>) {
        val clean = dedupePens(list)
        _pens.value = clean
        prefs.edit().putString(
            "pens",
            clean.joinToString("\n") {
                "${esc(it.name)}\t${esc(it.brand)}\t${it.sideButton}\t${it.click}\t${it.doubleClick}\t${esc(it.alias)}\t${it.buttonCode}\t${esc(it.buttonDevice)}\t${encodeKeyBindings(it.keyBindings)}"
            },
        ).apply()
    }

    fun pen(name: String): PenProfile? {
        val list = _pens.value
        list.firstOrNull { it.name == name }?.let { return it }
        val norm = normalizePenKey(name)
        if (norm.isNotEmpty()) {
            list.firstOrNull { normalizePenKey(it.name) == norm }?.let { return it }
        }
        if (name.equals("Stylus", ignoreCase = true) || name.isBlank()) {
            return list.firstOrNull()
        }
        return null
    }

    /** Remembers a pen the first time it is seen, merging duplicate hardware/manual aliases cleanly. */
    fun registerPen(name: String, brand: String? = null, alias: String? = null): PenProfile {
        val cleanName = name.trim().ifBlank { "Stylus" }
        val detectedBrand = brand ?: PenBrands.detect(cleanName) ?: "Stylus"
        val current = _pens.value

        // 1. Exact or normalized match
        pen(cleanName)?.let { existing ->
            val nextBrand = brand ?: existing.brand
            val nextAlias = alias ?: existing.alias
            if (nextBrand != existing.brand || nextAlias != existing.alias) {
                updatePen(existing.copy(brand = nextBrand, alias = nextAlias))
            }
            return pen(cleanName) ?: existing
        }

        // 2. If a user manually set up a pen ("pen-...") and now touches with hardware, bind to it instead of duplicating
        if (!cleanName.startsWith("pen-")) {
            val manualMatch = current.firstOrNull {
                it.name.startsWith("pen-") && (it.brand == detectedBrand || current.size == 1)
            }
            if (manualMatch != null) {
                val upgraded = manualMatch.copy(
                    name = cleanName,
                    brand = if (manualMatch.brand != "Stylus") manualMatch.brand else detectedBrand,
                    alias = alias ?: manualMatch.alias,
                )
                savePens(current.map { if (it.name == manualMatch.name) upgraded else it })
                return upgraded
            }
            // Also collapse generic fallback "Stylus" into the real hardware stylus once seen
            val genericMatch = current.firstOrNull { it.name.equals("Stylus", ignoreCase = true) }
            if (genericMatch != null) {
                val upgraded = genericMatch.copy(
                    name = cleanName,
                    brand = if (genericMatch.brand != "Stylus") genericMatch.brand else detectedBrand,
                    alias = alias ?: genericMatch.alias,
                )
                savePens(current.map { if (it.name == genericMatch.name) upgraded else it })
                return upgraded
            }
        }

        val p = PenProfile(cleanName, detectedBrand, sideButton = _settings.value.sideButton, alias = alias ?: "")
        savePens(current + p)
        return p
    }

    fun updatePen(p: PenProfile) {
        val prev = _pens.value.firstOrNull { it.name == p.name }
        savePens(_pens.value.map { if (it.name == p.name) p else it })
        if (prev != null && prev.sideButton != p.sideButton) {
            update { it.copy(sideButton = p.sideButton) }
        }
    }

    /** Updates global hold-side-button setting and syncs registered pens so Editor quick controls take effect immediately. */
    fun setSideButton(btn: SideButton) {
        update { it.copy(sideButton = btn) }
        val current = _pens.value
        if (current.isNotEmpty()) {
            savePens(current.map { it.copy(sideButton = btn) })
        }
    }

    fun forgetPen(name: String) = savePens(_pens.value.filterNot { it.name == name })

    // ------------------------------------------------------------ support
    fun shouldRemindSupport(): Boolean {
        if (!_settings.value.supportReminders) return false
        val launches = prefs.getInt("launches", 0) + 1
        prefs.edit().putInt("launches", launches).apply()
        val last = prefs.getLong("supportShown", 0L)
        val days = (System.currentTimeMillis() - last) / 86_400_000L
        return launches >= 2 && days >= 2 && launches % 4 == 0
    }

    fun markSupportShown() = prefs.edit().putLong("supportShown", System.currentTimeMillis()).apply()

    // ------------------------------------------------------------ pen presets
    private val _presets = MutableStateFlow(loadPresets())
    val presets: StateFlow<List<PenPreset>> = _presets

    private fun loadPresets(): List<PenPreset> =
        (prefs.getString("penPresets", "") ?: "").split(';').mapNotNull { e ->
            val p = e.split('|')
            if (p.size >= 3) runCatching { PenPreset(p[0], p[1].toInt(), p[2].toFloat(), p.getOrNull(3) ?: "") }.getOrNull() else null
        }

    fun addPreset(p: PenPreset) = savePresets((_presets.value.filterNot { it.type == p.type && it.color == p.color && it.size == p.size && it.name == p.name } + p).takeLast(10))
    fun renamePreset(target: PenPreset, newName: String) =
        savePresets(_presets.value.map { if (it == target) it.copy(name = newName.trim()) else it })
    fun removePreset(p: PenPreset) = savePresets(_presets.value - p)
    private fun savePresets(list: List<PenPreset>) {
        _presets.value = list
        prefs.edit().putString("penPresets", list.joinToString(";") { "${it.type}|${it.color}|${it.size}|${esc(it.name)}" }).apply()
    }

    // ------------------------------------------------------------------ tabs
    private val _tabs = MutableStateFlow((prefs.getString("tabs", "") ?: "").split(',').filter { it.isNotBlank() })
    val tabs: StateFlow<List<String>> = _tabs

    fun openTab(id: String) {
        if (id in _tabs.value) return
        setTabs((_tabs.value + id).takeLast(8))
    }

    fun closeTab(id: String) = setTabs(_tabs.value - id)

    fun retainTabs(valid: Set<String>) { if (_tabs.value.any { it !in valid }) setTabs(_tabs.value.filter { it in valid }) }

    private fun setTabs(list: List<String>) {
        _tabs.value = list
        prefs.edit().putString("tabs", list.joinToString(",")).apply()
    }

    // ------------------------------------------------------------ Reader Mode progress
    fun readerPage(bookId: String): Int = prefs.getInt("reader_page_$bookId", 0).coerceAtLeast(0)

    fun setReaderPage(bookId: String, page: Int) {
        prefs.edit()
            .putInt("reader_page_$bookId", page.coerceAtLeast(0))
            .putString("reader_last_book", bookId)
            .apply()
    }

    fun lastReaderBookId(): String = prefs.getString("reader_last_book", "") ?: ""

    // ------------------------------------------------------------ Settings JSON Import / Export
    fun exportSettingsJson(): String {
        val root = org.json.JSONObject()
        root.put("_format", "pronotes_settings_v1")
        val data = org.json.JSONObject()
        for ((k, v) in prefs.all) {
            when (v) {
                is Boolean -> data.put(k, org.json.JSONObject().put("t", "b").put("v", v))
                is Int -> data.put(k, org.json.JSONObject().put("t", "i").put("v", v))
                is Long -> data.put(k, org.json.JSONObject().put("t", "l").put("v", v))
                is Float -> data.put(k, org.json.JSONObject().put("t", "f").put("v", v.toDouble()))
                is String -> data.put(k, org.json.JSONObject().put("t", "s").put("v", v))
                is Set<*> -> {
                    val arr = org.json.JSONArray()
                    v.filterIsInstance<String>().forEach { arr.put(it) }
                    data.put(k, org.json.JSONObject().put("t", "ss").put("v", arr))
                }
            }
        }
        root.put("prefs", data)
        return root.toString(2)
    }

    fun importSettingsJson(raw: String): Boolean = runCatching {
        val root = org.json.JSONObject(raw)
        val data = root.optJSONObject("prefs") ?: return@runCatching false
        val ed = prefs.edit()
        val keys = data.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val entry = data.optJSONObject(k) ?: continue
            when (entry.optString("t")) {
                "b" -> ed.putBoolean(k, entry.optBoolean("v"))
                "i" -> ed.putInt(k, entry.optInt("v"))
                "l" -> ed.putLong(k, entry.optLong("v"))
                "f" -> ed.putFloat(k, entry.optDouble("v").toFloat())
                "s" -> ed.putString(k, entry.optString("v"))
                "ss" -> {
                    val arr = entry.optJSONArray("v") ?: org.json.JSONArray()
                    val set = LinkedHashSet<String>()
                    for (i in 0 until arr.length()) set += arr.optString(i)
                    ed.putStringSet(k, set)
                }
            }
        }
        ed.apply()
        _settings.value = load()
        _pens.value = loadPens()
        true
    }.getOrDefault(false)

    companion object {
        internal fun notebook(context: Context, id: String) = SettingsStore(context.applicationContext, "editor_$id")
        @Volatile private var instance: SettingsStore? = null
        @Volatile private var instanceApp: Context? = null
        fun get(context: Context): SettingsStore {
            val appCtx = context.applicationContext ?: context
            val cur = instance
            if (cur != null && instanceApp === appCtx) return cur
            return synchronized(this) {
                val again = instance
                if (again != null && instanceApp === appCtx) again
                else SettingsStore(appCtx).also {
                    instance = it
                    instanceApp = appCtx
                }
            }
        }
    }
}
