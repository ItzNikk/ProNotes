package com.pronotes.app.reader

import com.pronotes.app.ui.craftElement

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Surface
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pronotes.app.ui.LocalReduceEffects
import com.pronotes.app.ui.LocalScrollStacking
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.gridEdgeDepthCard
import com.pronotes.app.ui.horizontalLazyStackCard
import com.pronotes.app.ui.tactilePressScale
import com.pronotes.app.ui.verticalLazyStackCard
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.R
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.Repository
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.editor.Page
import com.pronotes.app.editor.PageRenderer
import com.pronotes.app.editor.PdfPages
import com.pronotes.app.editor.PdfTextIndex
import com.pronotes.app.editor.SearchHit
import com.pronotes.app.editor.StickyItem
import com.pronotes.app.editor.TextItem
import com.pronotes.app.library.CoverArt
import com.pronotes.app.library.PdfImportLoaderOverlay
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSheet
import com.pronotes.app.ui.AppSliderRow
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.appCardShape
import com.pronotes.app.ui.appContentBottomPadding
import com.pronotes.app.ui.appPillShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// BookFlipSoundEngine extracted to BookReaderCanvas.kt

enum class BookTheme(
    val label: String,
    val deskBg: Color,
    val pageBg: Color,
    val chromeBg: Color,
    val inkText: Color,
    val mutedText: Color,
    val accent: Color,
    val isDark: Boolean,
) {
    PAPER(
        label = "Paper",
        deskBg = Color(0xFFE6E2D8),
        pageBg = Color(0xFFFDFBF6),
        chromeBg = Color(0xF5F6F3EC),
        inkText = Color(0xFF1B1F1D),
        mutedText = Color(0xFF5A615B),
        accent = Color(0xFF1A84FF),
        isDark = false,
    ),
    WARM_IVORY(
        label = "Ivory",
        deskBg = Color(0xFFE4DDD0),
        pageBg = Color(0xFFF8F2E4),
        chromeBg = Color(0xF5F3ECD8),
        inkText = Color(0xFF2B241A),
        mutedText = Color(0xFF665A48),
        accent = Color(0xFF24483F),
        isDark = false,
    ),
    SEPIA(
        label = "Sepia",
        deskBg = Color(0xFFDCCCAE),
        pageBg = Color(0xFFF3E6CE),
        chromeBg = Color(0xF5ECE0C6),
        inkText = Color(0xFF392B18),
        mutedText = Color(0xFF6B563E),
        accent = Color(0xFFB45309),
        isDark = false,
    ),
    FOREST_SAGE(
        label = "Sage",
        deskBg = Color(0xFFCED8CF),
        pageBg = Color(0xFFEAF1EB),
        chromeBg = Color(0xF5E3ECE4),
        inkText = Color(0xFF1A2920),
        mutedText = Color(0xFF4B6353),
        accent = Color(0xFF0D9488),
        isDark = false,
    ),
    NIGHT(
        label = "Night",
        deskBg = Color(0xFF0A0B0E),
        pageBg = Color(0xFF14161B),
        chromeBg = Color(0xF51B1E26),
        inkText = Color(0xFFE5E7EB),
        mutedText = Color(0xFF9CA3AF),
        accent = Color(0xFF4FB0F5),
        isDark = true,
    ),
    AMOLED_BLACK(
        label = "OLED",
        deskBg = Color(0xFF000000),
        pageBg = Color(0xFF050608),
        chromeBg = Color(0xF50E1015),
        inkText = Color(0xFFD8DEE9),
        mutedText = Color(0xFF7C8698),
        accent = Color(0xFF38BDF8),
        isDark = true,
    ),
}

enum class BookFlipStyle(val label: String) {
    REALISTIC_CURL("3D Curl"),
    SPINE_FLIP("3D Flip"),
    CRISP_SLIDE("Slide"),
    INSTANT("Instant"),
}

enum class BookFlipSpeed(val label: String, val durationMs: Int) {
    FAST("Fast", 210),
    NATURAL("Natural", 320),
    RELAXED("Relaxed", 460),
}

enum class BookMargin(val label: String, val padDp: Int) {
    FULLSCREEN("Full", 0),
    COMPACT("Compact", 6),
    CLASSIC("Classic", 14),
    WIDE("Wide", 26),
}

/**
 * Dedicated standalone Book Reading Room separated from the regular notebook library & editor.
 */
@Composable
fun BookReaderHubScreen(
    onOpenBook: (String) -> Unit,
    onBackToLibrary: () -> Unit,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    val repo = remember { Repository.get(context) }
    val store = remember { SettingsStore.get(context) }
    val eggStore = remember(context) { com.pronotes.app.ui.EasterEggStore.get(context) }
    val deviceShelf = rememberDeviceShelf()
    val library by repo.library.collectAsStateWithLifecycle()
    val readerShelfTheme by remember(store) {
        store.select { it.readerShelfTheme }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.readerShelfTheme })
    val customShelfCategoriesJson by remember(store) {
        store.select { it.customShelfCategoriesJson }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.customShelfCategoriesJson })
    val customShelfCategories = remember(customShelfCategoriesJson) {
        com.pronotes.app.library.ShelfCategoryCodec.decode(customShelfCategoriesJson)
    }
    val showProgressTracker by remember(store) {
        store.select { it.showProgressTracker }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.showProgressTracker })
    val activeEgg by eggStore.activeOverlay.collectAsStateWithLifecycle()
    val discoveredEggs by eggStore.discovered.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var catalog by remember { mutableStateOf(false) }
    if (catalog) com.pronotes.app.library.CatalogDialog(true, null, { catalog = false }, onOpenBook)
    var selectedCategory by remember { mutableStateOf("All") }
    var categoryFor by remember { mutableStateOf<NotebookMeta?>(null) }
    var createShelfDialogOpen by remember { mutableStateOf(false) }
    var manageShelvesOpen by remember { mutableStateOf(false) }
    var editingCustomShelf by remember { mutableStateOf<com.pronotes.app.library.CustomShelfCategory?>(null) }
    var quickAddShelfSection by remember { mutableStateOf<com.pronotes.app.library.ShelfSectionGroup?>(null) }
    var query by remember { mutableStateOf("") }
    var lastSearchSecret by remember { mutableStateOf("") }
    var pdfImportProgress by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var pendingImportShelfCategory by remember { mutableStateOf<String?>(null) }
    var pendingImportStayOnShelf by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val cleanQ = query.trim().lowercase()
        if (cleanQ != lastSearchSecret) {
            val hit = com.pronotes.app.ui.EasterEggCatalog.matchSearchSecret(cleanQ)
            if (hit != null) {
                lastSearchSecret = cleanQ
                eggStore.trigger(hit)
            } else if (cleanQ.isEmpty()) {
                lastSearchSecret = ""
            }
        }
    }

    // Strictly count & list ONLY imported PDF books — regular notes and whiteboards are ignored in Reading Mode!
    val pdfBooks = remember(library.notebooks) {
        com.pronotes.app.library.ShelfCategorizer.filterReadingPdfsOnly(library.notebooks)
    }
    val allShelfSections = remember(pdfBooks, customShelfCategories, showProgressTracker) {
        com.pronotes.app.library.ShelfCategorizer.groupPdfsForReadingShelves(pdfBooks, customShelfCategories) { id ->
            if (showProgressTracker) store.readerPage(id) else 0
        }
    }
    val categoryTabs = remember(allShelfSections) {
        listOf("All") + allShelfSections.map { it.categoryName }
    }
    val activeCategory = if (selectedCategory in categoryTabs) selectedCategory else "All"

    val importBookLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val explicitShelf = pendingImportShelfCategory
        val stayOnShelf = pendingImportStayOnShelf
        pendingImportShelfCategory = null
        pendingImportStayOnShelf = false
        if (uris.isNotEmpty()) {
            val targetShelf = explicitShelf ?: activeCategory.takeIf { it != "All" }
            scope.launch {
                val batchResult = try {
                    runCatching {
                        repo.importFilesBatch(
                            uris = uris,
                            folderId = null,
                            shelfCategory = targetShelf.orEmpty(),
                        ) { title, page, total ->
                            pdfImportProgress = Triple(title, page, total)
                        }
                    }.onFailure { err ->
                        val msg = if (err is SecurityException) {
                            "This PDF is password-protected or locked."
                        } else {
                            "Could not open file. It may be broken or locked."
                        }
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                    }.getOrNull()
                } finally {
                    pdfImportProgress = null
                }
                if (batchResult != null && batchResult.createdNoteIds.isNotEmpty()) {
                    if (!targetShelf.isNullOrBlank()) {
                        selectedCategory = targetShelf
                    }
                    val count = batchResult.createdNoteIds.size
                    if (count == 1 && !stayOnShelf && batchResult.createdFoldersCount == 0 && batchResult.skippedCount == 0) {
                        onOpenBook(batchResult.createdNoteIds.first())
                    } else {
                        val folderPart = if (batchResult.createdFoldersCount > 0) {
                            " across ${batchResult.createdFoldersCount} folder${if (batchResult.createdFoldersCount == 1) "" else "s"}"
                        } else ""
                        val shelfPart = if (!targetShelf.isNullOrBlank()) " on \"$targetShelf\"" else ""
                        val skippedPart = if (batchResult.skippedCount > 0) " (${batchResult.skippedCount} skipped)" else ""
                        android.widget.Toast.makeText(
                            context,
                            "Added $count PDF${if (count == 1) "" else "s"}$folderPart$shelfPart$skippedPart",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    val displayedSections = remember(allShelfSections, activeCategory, query) {
        val q = query.trim()
        val byCat = if (activeCategory == "All") allShelfSections else allShelfSections.filter { it.categoryName == activeCategory }
        if (q.isEmpty()) {
            byCat
        } else {
            byCat.mapNotNull { sec ->
                val matching = sec.books.filter { it.title.contains(q, ignoreCase = true) || sec.categoryName.contains(q, ignoreCase = true) }
                if (matching.isEmpty()) null else sec.copy(
                    books = matching,
                    subtitle = if (matching.size == 1) "01 VOLUME" else "${matching.size.toString().padStart(2, '0')} VOLUMES",
                )
            }
        }
    }

    val displayedFlat = remember(pdfBooks, displayedSections, activeCategory, query) {
        val q = query.trim()
        val base = if (activeCategory == "All") pdfBooks else displayedSections.flatMap { it.books }.distinctBy { it.id }
        if (q.isEmpty()) base else base.filter { it.title.contains(q, ignoreCase = true) }
    }

    val lastBookId = remember(library) { store.lastReaderBookId() }
    val continueBook = remember(pdfBooks, lastBookId) {
        pdfBooks.firstOrNull { it.id == lastBookId } ?: pdfBooks.firstOrNull()
    }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val readingBgBrush = if (dark) {
        Brush.verticalGradient(
            0.00f to Color(0xFF101421),
            0.52f to Color(0xFF151B2C),
            1.00f to Color(0xFF0E121E),
        )
    } else {
        Brush.verticalGradient(
            0.00f to Color(0xFFFFFFFF),
            0.40f to Color(0xFFFAFBFD),
            0.78f to Color(0xFFF3F6FC),
            1.00f to Color(0xFFECEFF9),
        )
    }
    val readerHazeState = if (com.pronotes.app.ui.useScrollEdgeBlur()) remember { HazeState() } else null
    val shelfGridState = rememberLazyGridState()
    val shelfListState = rememberLazyListState()
    val shelfMoving = remember(shelfGridState, shelfListState) {
        { shelfGridState.isScrollInProgress || shelfListState.isScrollInProgress }
    }
    val readerScheme = MaterialTheme.colorScheme
    val topReaderInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 72.dp
    val bottomPad = appContentBottomPadding(24.dp)

    val shelfThemeMenuItems = remember(readerShelfTheme) {
        com.pronotes.app.data.LibraryShelfTheme.entries.map { theme ->
            com.pronotes.app.ui.AppMenuItem(
                label = theme.label,
                selected = readerShelfTheme == theme,
            ) {
                store.update { it.copy(readerShelfTheme = theme) }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(readingBgBrush),
    ) {
        if (!com.pronotes.app.ui.LocalReduceEffects.current) {
            com.pronotes.app.ui.ScrollAwareGlow(if (dark) 0.72f else 0.60f, false, shelfMoving)
        }

        val hubHeader: @Composable () -> Unit = {
            val pillSurface = if (com.pronotes.app.ui.LocalNatural.current) Color(0xFFFFE37C) else if (dark) Color(0xFF1A2032) else Color.White
            val pillBorder = if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFF14182B).copy(alpha = 0.08f)
            val inkPrimary = if (dark) Color.White else Color(0xFF121626)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Editorial Reading Room Masthead + Quick Action Strip
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "READING ROOM",
                                style = com.pronotes.app.ui.ProFontVoice.microMeta().copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 1.6.sp,
                                ),
                                color = ProButtonPalette.ElectricBlue,
                            )
                            Text(
                                text = "Bookshelves",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = com.pronotes.app.ui.ProFonts.DisplaySerif,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = inkPrimary,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillSurface)
                                    .border(1.dp, pillBorder, CircleShape)
                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "${pdfBooks.size} ${if (pdfBooks.size == 1) "book" else "books"} · ${allShelfSections.size} ${if (allShelfSections.size == 1) "shelf" else "shelves"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = readerScheme.onSurfaceVariant,
                                )
                            }
                        }
                        com.pronotes.app.ui.Sprout(54.dp)
                    }

                    // Clean 2-pill Quick Action Strip (Import PDF + Online Catalog)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(if (dark) 0.dp else 8.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.08f))
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (dark) Color.White else Color(0xFF14182B))
                                .clickable { importBookLauncher.launch(arrayOf("application/pdf", "*/*")) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = if (dark) Color(0xFF121626) else Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Import PDF",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (dark) Color(0xFF121626) else Color.White,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(if (dark) 0.dp else 6.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
                                .clip(RoundedCornerShape(16.dp))
                                .background(pillSurface)
                                .border(1.dp, pillBorder, RoundedCornerShape(16.dp))
                                .clickable { catalog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                tint = ProButtonPalette.ElectricBlue,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Online Books",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = inkPrimary,
                            )
                        }
                    }
                }

                // Airy white-glass floating pill search bar
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { com.pronotes.app.ui.AnimatedGradientSearchPlaceholder("Search titles, authors, or shelves…") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = readerScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, "Clear")
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = pillSurface,
                        unfocusedContainerColor = pillSurface.copy(alpha = if (dark) 0.85f else 0.96f),
                        focusedBorderColor = ProButtonPalette.ElectricBlue.copy(alpha = 0.65f),
                        unfocusedBorderColor = pillBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Shelf Category Rail
                DevicePdfShelf(deviceShelf, query, repo, scope, onOpenBook)
                com.pronotes.app.library.BookshelfCategoryRail(
                    sections = allShelfSections,
                    totalCount = pdfBooks.size,
                    activeCategory = activeCategory,
                    theme = readerShelfTheme,
                    onSelectCategory = { selectedCategory = it },
                    onCreateCategory = { createShelfDialogOpen = true },
                    onManageCategories = { manageShelvesOpen = true },
                )
            }
        }

        Box(Modifier.fillMaxSize().then(if (readerHazeState != null) Modifier.hazeSource(readerHazeState) else Modifier)) {
            val showEmptyPlaceholder = if (readerShelfTheme.isBookshelf) {
                displayedSections.isEmpty() && pdfBooks.isEmpty()
            } else {
                displayedFlat.isEmpty()
            }
            if (showEmptyPlaceholder) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = topReaderInset, bottom = bottomPad),
                ) {
                    hubHeader()
                    Box(
                        Modifier
                            .padding(vertical = 16.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppCard(
                            hero = true,
                            shape = appCardShape(),
                            contentPadding = PaddingValues(28.dp),
                            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                        ) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = com.pronotes.app.ui.StudioPrism.orangeFabContainer(dark),
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    text = if (deviceShelf.books.isNotEmpty()) "Open a device PDF to keep it here" else if (pdfBooks.isEmpty()) "Your PDF Reading Shelf is empty" else "No matching PDF books",
                                    style = com.pronotes.app.ui.ProFontVoice.sectionEditorial(),
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = if (pdfBooks.isEmpty()) {
                                        "Use Find PDFs to browse this device, or import a book to start your collection."
                                    } else {
                                        "Try clearing your search or switching shelf categories."
                                    },
                                    style = com.pronotes.app.ui.ProFontVoice.bodyClean(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Button(
                                    onClick = { importBookLauncher.launch(arrayOf("application/pdf", "*/*")) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = readerScheme.primary,
                                        contentColor = readerScheme.onPrimary,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.UploadFile, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Import PDF Book", style = com.pronotes.app.ui.ProFontVoice.actionLabel(), color = androidx.compose.material3.LocalContentColor.current)
                                }
                            }
                        }
                    }
                }
            } else if (readerShelfTheme.isBookshelf) {
                // Categorized Bookshelf Theme View (Oak, Mahogany, Nordic Birch, Midnight Shelf)
                LazyColumn(
                    state = shelfListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topReaderInset, bottom = bottomPad),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "hub-header") {
                        hubHeader()
                    }
                    if (continueBook != null && query.isBlank()) {
                        item(key = "continue") {
                            ContinueReadingCard(
                                book = continueBook,
                                savedPage = if (showProgressTracker) store.readerPage(continueBook.id).coerceIn(0, (continueBook.pageCount - 1).coerceAtLeast(0)) else 0,
                                showProgress = showProgressTracker,
                                repo = repo,
                                onOpen = { onOpenBook(continueBook.id) },
                            )
                        }
                    }
                    items(displayedSections, key = { "reader-shelf-${it.categoryName}" }) { sec ->
                        com.pronotes.app.library.BookshelfCabinetSection(
                            section = sec,
                            theme = readerShelfTheme,
                            repo = repo,
                            savedPageOf = if (showProgressTracker) { id -> store.readerPage(id) } else null,
                            showReadingProgress = showProgressTracker,
                            showShelfCharm = sec == displayedSections.firstOrNull(),
                            onShelfCharmEasterEgg = {
                                eggStore.trigger(com.pronotes.app.ui.EasterEggCatalog.BOOKSHELF_CHARM_SECRET)
                            },
                            onAddBooksToShelf = { quickAddShelfSection = sec },
                            onImportPdfToShelf = {
                                pendingImportShelfCategory = sec.categoryName
                                pendingImportStayOnShelf = true
                                importBookLauncher.launch(arrayOf("application/pdf", "*/*"))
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
                                        s.copy(
                                            customShelfCategoriesJson = com.pronotes.app.library.ShelfCategoryCodec.removeCategory(
                                                s.customShelfCategoriesJson,
                                                sec.categoryName,
                                            ),
                                        )
                                    }
                                    if (selectedCategory.equals(sec.categoryName, ignoreCase = true)) {
                                        selectedCategory = "All"
                                    }
                                    scope.launch {
                                        sec.books.filter { it.shelfCategory.equals(sec.categoryName, ignoreCase = true) }.forEach { book ->
                                            repo.setNotebookCategory(book.id, "")
                                        }
                                    }
                                }
                            } else null,
                            onOpenBook = { book -> onOpenBook(book.id) },
                            onLongPressBook = { book -> categoryFor = book },
                        )
                    }
                    item(key = "shelf-tip") {
                        Text(
                            text = "Tip: Long-press any book on a shelf to move it into another reading category.",
                            style = com.pronotes.app.ui.ProFontVoice.whisperItalic(),
                            color = readerScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp),
                        )
                    }
                }
            } else {
                // Gallery Grid View (strictly PDF books only)

                val stackingEnabled = LocalScrollStacking.current && !LocalReduceEffects.current
                val density = LocalDensity.current
                val topEdgePx = with(density) { topReaderInset.toPx() }
                val bottomEdgePx = with(density) { bottomPad.toPx() }

                LazyVerticalGrid(
                    state = shelfGridState,
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topReaderInset, bottom = bottomPad),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "hub-header") {
                        hubHeader()
                    }
                    if (continueBook != null && query.isBlank()) {
                        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "continue") {
                            ContinueReadingCard(
                                book = continueBook,
                                savedPage = if (showProgressTracker) store.readerPage(continueBook.id).coerceIn(0, (continueBook.pageCount - 1).coerceAtLeast(0)) else 0,
                                showProgress = showProgressTracker,
                                repo = repo,
                                onOpen = { onOpenBook(continueBook.id) },
                            )
                        }
                    }
                    items(displayedFlat, key = { it.id }) { book ->
                        val savedPage = if (showProgressTracker) store.readerPage(book.id).coerceIn(0, (book.pageCount - 1).coerceAtLeast(0)) else 0
                        BookShelfTile(
                            book = book,
                            savedPage = savedPage,
                            showProgress = showProgressTracker,
                            repo = repo,
                            onClick = { onOpenBook(book.id) },
                            onLongClick = { categoryFor = book },
                            modifier = Modifier.gridEdgeDepthCard(
                                gridState = shelfGridState,
                                itemKey = book.id,
                                enabled = stackingEnabled,
                                topEdgePx = topEdgePx,
                                bottomInsetPx = bottomEdgePx,
                            ),
                        )
                    }
                }
            }
        }

        com.pronotes.app.ui.SoftEdgeBackdrop(
            top = true,
            hazeState = readerHazeState,
            scrolling = shelfMoving,
            surfaceColor = readerScheme.surface,
            extraHeight = 72.dp,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .craftElement("Shelf header")
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            com.pronotes.app.ui.WorkbenchButton()
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(if (dark) 0.dp else 6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.06f))
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF1A2032).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f))
                    .border(1.dp, if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFF14182B).copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onBackToLibrary) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to library",
                        tint = readerScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))

            // Clean Shelf / Grid View Theme Switcher Pill
            com.pronotes.app.ui.AppMenuButton(
                contentPadding = PaddingValues(0.dp),
                items = shelfThemeMenuItems,
                contentDescription = "Reading shelf theme",
                role = SurfaceRole.Control,
                shape = CircleShape,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = readerShelfTheme.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = readerScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(if (dark) 0.dp else 6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.06f))
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF1A2032).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f))
                    .border(1.dp, if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFF14182B).copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = readerScheme.onSurface, modifier = Modifier.size(19.dp))
                }
            }
        }

        com.pronotes.app.ui.SoftEdgeBackdrop(
            top = false,
            hazeState = readerHazeState,
            scrolling = shelfMoving,
            surfaceColor = readerScheme.surface,
            extraHeight = 68.dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (com.pronotes.app.ui.LocalIosBottomNavBarExperimental.current) {
            com.pronotes.app.library.LibraryDock(
                section = com.pronotes.app.library.Section.DOCUMENTS,
                searching = query.isNotBlank(),
                onSection = { onBackToLibrary() },
                onSearch = { if (query.isNotBlank()) query = "" },
                onSettings = onSettings,
                inReader = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
            )
        }

        categoryFor?.let { targetBook ->
            com.pronotes.app.library.AssignShelfCategoryDialog(
                bookTitle = targetBook.title,
                currentCategory = targetBook.shelfCategory,
                customCategories = customShelfCategories,
                onDismiss = { categoryFor = null },
                onSave = { nextCat ->
                    categoryFor = null
                    val cleaned = nextCat.trim()
                    if (cleaned.isNotEmpty() && com.pronotes.app.library.ShelfCategorizer.PRESET_CATEGORIES.none { it.equals(cleaned, ignoreCase = true) }) {
                        store.update { s ->
                            s.copy(
                                customShelfCategoriesJson = com.pronotes.app.library.ShelfCategoryCodec.addCategory(
                                    s.customShelfCategoriesJson,
                                    cleaned,
                                ),
                            )
                        }
                    }
                    scope.launch { repo.setNotebookCategory(targetBook.id, cleaned) }
                },
            )
        }

        if (createShelfDialogOpen) {
            com.pronotes.app.library.CreateShelfCategoryDialog(
                theme = readerShelfTheme,
                availableBooks = pdfBooks,
                onDismiss = { createShelfDialogOpen = false },
                onCreate = { newName, accentArgb, chosenIds ->
                    createShelfDialogOpen = false
                    store.update { s ->
                        s.copy(
                            customShelfCategoriesJson = com.pronotes.app.library.ShelfCategoryCodec.addCategory(
                                s.customShelfCategoriesJson,
                                newName,
                                accentArgb,
                            ),
                        )
                    }
                    selectedCategory = newName
                    if (chosenIds.isNotEmpty()) {
                        scope.launch {
                            repo.setNotebooksCategory(chosenIds, newName)
                        }
                    }
                },
            )
        }

        editingCustomShelf?.let { targetCat ->
            com.pronotes.app.library.CreateShelfCategoryDialog(
                theme = readerShelfTheme,
                availableBooks = pdfBooks,
                initialName = targetCat.name,
                initialAccentArgb = targetCat.accentArgb,
                isEditing = true,
                onDismiss = { editingCustomShelf = null },
                onCreate = { updatedName, updatedAccent, _ ->
                    editingCustomShelf = null
                    store.update { s ->
                        s.copy(
                            customShelfCategoriesJson = com.pronotes.app.library.ShelfCategoryCodec.renameCategory(
                                s.customShelfCategoriesJson,
                                targetCat.name,
                                updatedName,
                                updatedAccent,
                            ),
                        )
                    }
                    if (selectedCategory.equals(targetCat.name, ignoreCase = true)) {
                        selectedCategory = updatedName
                    }
                    if (!targetCat.name.equals(updatedName, ignoreCase = true)) {
                        scope.launch {
                            val matchingIds = pdfBooks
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
            com.pronotes.app.library.QuickAddBooksToShelfDialog(
                shelfName = targetSec.categoryName,
                accentColor = targetSec.accentColor,
                availableBooks = pdfBooks,
                currentShelfBookIds = targetSec.books.map { it.id }.toSet(),
                onImportPdfToShelf = {
                    quickAddShelfSection = null
                    pendingImportShelfCategory = targetSec.categoryName
                    pendingImportStayOnShelf = true
                    importBookLauncher.launch(arrayOf("application/pdf", "*/*"))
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
            com.pronotes.app.library.ManageShelvesDialog(
                customCategories = customShelfCategories,
                sections = allShelfSections,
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
                        s.copy(
                            customShelfCategoriesJson = com.pronotes.app.library.ShelfCategoryCodec.moveCategory(
                                s.customShelfCategoriesJson,
                                name,
                                delta,
                            ),
                        )
                    }
                },
                onDeleteCustomShelf = { name ->
                    store.update { s ->
                        s.copy(
                            customShelfCategoriesJson = com.pronotes.app.library.ShelfCategoryCodec.removeCategory(
                                s.customShelfCategoriesJson,
                                name,
                            ),
                        )
                    }
                    if (selectedCategory.equals(name, ignoreCase = true)) {
                        selectedCategory = "All"
                    }
                    scope.launch {
                        val toClear = pdfBooks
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
                        val toClear = pdfBooks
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

        pdfImportProgress?.let { (title, page, total) ->
            PdfImportLoaderOverlay(title = title, page = page, total = total)
        }
    }
}

@Composable
private fun ContinueReadingCard(
    book: NotebookMeta,
    savedPage: Int,
    showProgress: Boolean = false,
    repo: Repository,
    onOpen: () -> Unit,
) {
    val total = book.pageCount.coerceAtLeast(1)
    val page = savedPage.coerceIn(0, total - 1) + 1
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val progressFrac = if (total > 1) (page.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 1f
    val pct = (progressFrac * 100f).roundToInt()
    val natural = com.pronotes.app.ui.LocalNatural.current && !dark
    val accent = when {
        natural -> Color(0xFF764309)
        dark -> Color(0xFFB8D8FF)
        else -> Color(0xFF384DA7)
    }
    val heroShape = RoundedCornerShape(28.dp)
    val cardBrush = if (natural) {
        Brush.linearGradient(listOf(Color(0xFFFFDC68), Color(0xFFFFF3B8), Color(0xFFFFDBC8)))
    } else if (dark) {
        Brush.linearGradient(listOf(Color(0xFF1A2136), Color(0xFF141929)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFE1EEFF), Color(0xFFF2ECFF)))
    }
    val borderCol = if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFF14182B).copy(alpha = 0.08f)
    val inkPrimary = if (natural) Color(0xFF194B3F) else if (dark) Color.White else Color(0xFF121626)
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(src, pressedScale = 0.985f)
            .shadow(
                elevation = if (com.pronotes.app.ui.LocalReduceEffects.current) 0.dp else 7.dp,
                shape = heroShape,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.38f else 0.09f),
                spotColor = if (natural) Color(0x70F8AE22) else Color.Black.copy(alpha = if (dark) 0.38f else 0.09f),
            )
            .clip(heroShape)
            .background(cardBrush)
            .border(1.dp, borderCol, heroShape)
            .clickable(interactionSource = src, indication = androidx.compose.foundation.LocalIndication.current, onClick = onOpen)
            .padding(18.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 3D Art-Book Cover with realistic left spine crease
            Box(
                Modifier
                    .width(86.dp)
                    .aspectRatio(0.70f)
                    .shadow(12.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black.copy(alpha = 0.24f))
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = if (dark) 0.16f else 0.65f), RoundedCornerShape(12.dp)),
            ) {
                CoverArt(
                    spec = book.coverSpec,
                    title = book.title,
                    noteDir = repo.noteDirPath(book.id),
                    cacheKey = book.modified,
                    showTitle = false,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(10.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.20f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = if (book.shelfCategory.isNotBlank()) "READING · ${book.shelfCategory.uppercase()}" else "CURRENTLY READING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = com.pronotes.app.ui.ProFonts.DisplaySerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                    ),
                    color = inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (showProgress && savedPage > 0) "Page $page of $total"
                            else if (total == 1) "1 page · PDF" else "$total pages · PDF",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (showProgress && savedPage > 0) {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = accent,
                            )
                        }
                    }
                    if (showProgress && savedPage > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(inkPrimary.copy(alpha = 0.08f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressFrac)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(inkPrimary, accent))),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(inkPrimary)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (savedPage > 0) "Continue reading" else "Start reading",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                        color = if (dark) Color(0xFF121626) else Color.White,
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = if (dark) Color(0xFF121626) else Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun BookShelfTile(
    book: NotebookMeta,
    savedPage: Int,
    showProgress: Boolean = false,
    repo: Repository,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val total = book.pageCount.coerceAtLeast(1)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val cardShape = RoundedCornerShape(22.dp)
    val coverShape = RoundedCornerShape(14.dp)
    val cardBg = if (dark) Color(0xFF181D2D) else Color.White
    val borderCol = if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFF14182B).copy(alpha = 0.07f)
    val progressFrac = if (total > 1) ((savedPage + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .tactilePressScale(src, pressedScale = 0.968f)
            .shadow(
                elevation = if (dark) 4.dp else 8.dp,
                shape = cardShape,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.34f else 0.07f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.34f else 0.07f),
            )
            .clip(cardShape)
            .background(cardBg)
            .border(1.dp, borderCol, cardShape)
            .combinedClickable(
                interactionSource = src,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .shadow(
                    elevation = if (dark) 5.dp else 6.dp,
                    shape = coverShape,
                    ambientColor = Color.Black.copy(alpha = if (dark) 0.42f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (dark) 0.42f else 0.14f),
                )
                .clip(coverShape)
                .border(0.8.dp, Color.White.copy(alpha = if (dark) 0.12f else 0.55f), coverShape),
        ) {
            CoverArt(
                spec = book.coverSpec,
                title = book.title,
                noteDir = repo.noteDirPath(book.id),
                cacheKey = book.modified,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle tactile book-spine crease
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(9.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            if (book.fromPdf) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xD914182B))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                ) {
                    Text(
                        "PDF",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                            letterSpacing = 0.5.sp,
                            fontSize = 9.sp,
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (book.shelfCategory.isNotBlank()) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xD6FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        book.shelfCategory,
                        style = com.pronotes.app.ui.ProFontVoice.microMeta().copy(fontSize = 9.sp),
                        color = Color(0xFF14182B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showProgress && savedPage > 0) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(Color.Black.copy(alpha = 0.28f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFrac)
                            .background(ProButtonPalette.ElectricBlue),
                    )
                }
            }
        }
        Column(
            Modifier.padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                book.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (showProgress && savedPage > 0) "Page ${savedPage + 1} / $total"
                else if (total == 1) "1 page" else "$total pages",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Full-screen dedicated Reader Mode with real curved page-peel physics, tablet 2-page open book
 * spread, warm paper themes, PDF skeleton page loader previews, bookmarks, contents drawer,
 * text search, and persisted reading position.
 */
@Composable
fun BookReaderScreen(
    bookId: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val repo = remember { Repository.get(context) }
    val store = remember { SettingsStore.get(context) }
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current

    val bookMeta = remember(bookId) { repo.meta(bookId) }
    val bookTitle = bookMeta?.title ?: "Book"

    var pages by remember(bookId) { mutableStateOf<List<Page>>(emptyList()) }
    var loaded by remember(bookId) { mutableStateOf(false) }
    var currentPage by remember(bookId) { mutableIntStateOf(store.readerPage(bookId)) }
    var theme by remember(bookId) {
        mutableStateOf(
            when (store.settings.value.pdfDisplayMode) {
                com.pronotes.app.data.PdfDisplayMode.DARK -> BookTheme.NIGHT
                com.pronotes.app.data.PdfDisplayMode.WARM -> BookTheme.SEPIA
                com.pronotes.app.data.PdfDisplayMode.LIGHT -> BookTheme.PAPER
            },
        )
    }
    var flipStyle by remember { mutableStateOf(BookFlipStyle.REALISTIC_CURL) }
    var flipSpeed by remember { mutableStateOf(BookFlipSpeed.NATURAL) }
    var bookMargin by remember { mutableStateOf(BookMargin.FULLSCREEN) }
    var brightness by remember { mutableFloatStateOf(1f) }
    var contrast by remember { mutableFloatStateOf(1.05f) }
    var twoPageSpread by remember { mutableStateOf(true) }
    var showChrome by remember(bookId) { mutableStateOf(false) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showContentsSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showVoiceModels by remember { mutableStateOf(false) }
    var cachedTextIndex by remember(bookId) { mutableStateOf<PdfTextIndex?>(null) }
    var zoom by remember(bookId) { mutableFloatStateOf(1f) }
    var pan by remember(bookId) { mutableStateOf(Offset.Zero) }
    var warmth by remember(bookId) { mutableFloatStateOf(0f) }
    val readerHazeState = remember { HazeState() }
    val readerLiveBlur = com.pronotes.app.ui.LocalLiveBlur.current && !LocalReduceEffects.current && android.os.Build.VERSION.SDK_INT >= 31

    val view = androidx.compose.ui.platform.LocalView.current
    val anyOverlayOpen = showChrome || showDisplaySheet || showContentsSheet || showSearchSheet || showVoiceModels
    if (!view.isInEditMode) {
        LaunchedEffect(view, theme.isDark, anyOverlayOpen) {
            val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                .filterIsInstance<android.app.Activity>()
                .firstOrNull()
            val window = activity?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.isAppearanceLightStatusBars = !theme.isDark
            controller.isAppearanceLightNavigationBars = !theme.isDark
            if (anyOverlayOpen) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        DisposableEffect(view) {
            onDispose {
                val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                    .filterIsInstance<android.app.Activity>()
                    .firstOrNull()
                val window = activity?.window ?: return@onDispose
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val pdfPages = remember(bookId) {
        PdfPages(repo.pdfFile(bookId))
    }
    val pageRenderer = remember(bookId) {
        PageRenderer(repo.noteDirPath(bookId))
    }
    val bitmapCache = remember(bookId) {
        val maxBytes = (Runtime.getRuntime().maxMemory() / 8L).coerceIn(32L * 1024 * 1024, 128L * 1024 * 1024).toInt()
        object : LruCache<String, Bitmap>(maxBytes) {
            override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
        }
    }
    val renderDispatcher = remember(bookId) { Dispatchers.Default.limitedParallelism(1) }
    val disposed = remember(bookId) { java.util.concurrent.atomic.AtomicBoolean(false) }
    val readyTrigger = remember(bookId) { mutableStateMapOf<String, Int>() }

    DisposableEffect(bookId) {
        onDispose {
            com.pronotes.app.audio.ReadAloudEngine.stop()
            disposed.set(true)
            val cleanupJob = kotlinx.coroutines.SupervisorJob()
            kotlinx.coroutines.CoroutineScope(cleanupJob + renderDispatcher).launch {
                try {
                    runCatching { pdfPages.close() }
                    runCatching { bitmapCache.evictAll() }
                    runCatching { pageRenderer.evictCaches() }
                } finally {
                    cleanupJob.cancel()
                }
            }
        }
    }

    LaunchedEffect(bookId) {
        val loadedPages = repo.loadPages(bookId)
        pages = loadedPages
        currentPage = store.readerPage(bookId).coerceIn(0, (loadedPages.size - 1).coerceAtLeast(0))
        loaded = true
        launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { repo.markOpened(bookId) }
        }
    }

    LaunchedEffect(currentPage, loaded) {
        if (loaded && pages.isNotEmpty()) {
            store.setReaderPage(bookId, currentPage)
        }
    }

    BackHandler {
        when {
            showSearchSheet -> showSearchSheet = false
            showContentsSheet -> showContentsSheet = false
            showDisplaySheet -> showDisplaySheet = false
            zoom > 1.04f -> { zoom = 1f; pan = Offset.Zero }
            else -> onBack()
        }
    }

    // Real page-curl animation state
    val turnProgress = remember { Animatable(0f) }
    var turnDir by remember { mutableIntStateOf(0) } // +1 forward (right->left), -1 backward (left->right)
    var curlTouchY by remember { mutableFloatStateOf(0.86f) }

    val totalPages = pages.size.coerceAtLeast(1)
    val config = LocalConfiguration.current
    val isWideTablet = config.screenWidthDp >= 760
    val effectiveSpread = isWideTablet && twoPageSpread && totalPages > 1
    val pageStep = if (effectiveSpread) 2 else 1

    fun canGoNext(): Boolean = currentPage + pageStep < totalPages
    fun canGoPrev(): Boolean = currentPage > 0

    fun toggleBookmarkAt(idx: Int) {
        if (idx !in pages.indices) return
        val updated = pages[idx].copy(bookmarked = !pages[idx].bookmarked)
        val nextList = pages.toMutableList().also { it[idx] = updated }
        pages = nextList
        scope.launch {
            repo.savePages(bookId, nextList, dirtyPageIds = setOf(updated.id), structureChanged = false)
        }
    }

    fun renameBookmarkAt(idx: Int, title: String) {
        if (idx !in pages.indices) return
        val cleaned = title.trim().take(80)
        val updated = pages[idx].copy(bookmarked = true, bookmarkTitle = cleaned)
        val nextList = pages.toMutableList().also { it[idx] = updated }
        pages = nextList
        scope.launch {
            repo.savePages(bookId, nextList, dirtyPageIds = setOf(updated.id), structureChanged = false)
        }
    }

    val appSettings by store.settings.collectAsStateWithLifecycle()
    val bookFlipSound = appSettings.bookFlipSound

    var dragProgress by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf(false) }
    val readerHaptics = com.pronotes.app.ui.rememberProHaptics()

    fun settleTurn(commit: Boolean, velocityX: Float = 0f) {
        if (settling || turnDir == 0) return
        val origin = currentPage
        val dir = turnDir
        val destination = (origin + dir * pageStep).coerceIn(0, totalPages - 1)
        val start = dragProgress
        if (commit) {
            readerHaptics.tick()
            if (bookFlipSound) {
                BookFlipSoundEngine.playPageTurnSwish(volume = appSettings.paperVolume, forward = dir > 0)
            }
        }
        if (flipStyle == BookFlipStyle.INSTANT) {
            androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
                if (commit && currentPage == origin) currentPage = destination
                turnDir = 0
                dragProgress = 0f
                settling = false
            }
            return
        }
        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                turnProgress.snapTo(start)
                settling = true
                val end = if (commit) 1f else 0f
                val baseDur = if (reduceMotion) minOf(flipSpeed.durationMs, 160) else flipSpeed.durationMs
                val velocityBoost = (abs(velocityX) / 3000f).coerceIn(0f, 0.42f)
                val speedFactor = (1f - velocityBoost).coerceIn(0.55f, 1f)
                val distanceFraction = abs(end - start).coerceAtLeast(0.08f)
                val duration = (baseDur * distanceFraction * speedFactor).roundToInt().coerceIn(70, baseDur)
                val settleEasing = if (start == 0f) {
                    FastOutSlowInEasing
                } else {
                    CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
                }
                turnProgress.animateTo(
                    end,
                    tween(
                        durationMillis = duration,
                        easing = settleEasing,
                    ),
                )
            } finally {
                // Single atomic snapshot commit: destination page becomes front sheet on the EXACT frame
                // turnDir resets to 0 & settling becomes false — completely eliminating 1-frame page flicker!
                androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
                    if (commit && currentPage == origin) {
                        currentPage = destination
                    }
                    turnDir = 0
                    dragProgress = 0f
                    settling = false
                }
                turnProgress.snapTo(0f)
            }
        }
    }

    fun animatePageTurn(direction: Int, normalizedY: Float = 0.86f) {
        if (settling || turnDir != 0) return
        if (direction > 0 && !canGoNext() || direction < 0 && !canGoPrev()) return
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
            turnDir = direction
            dragProgress = 0f
            curlTouchY = normalizedY.coerceIn(0.24f, 0.96f)
        }
        settleTurn(true)
    }

    suspend fun getOrBuildPdfTextIndex(): PdfTextIndex? {
        cachedTextIndex?.let { return it }
        if (!pdfPages.exists) return null
        val built = withContext(Dispatchers.IO) {
            runCatching { PdfTextIndex.build(context, repo.pdfFile(bookId)) }.getOrNull()
        }
        if (built != null) cachedTextIndex = built
        return built
    }

    suspend fun extractBookSpeechText(idx: Int): String {
        val page = pages.getOrNull(idx) ?: return ""
        val parts = ArrayList<String>()
        if (pdfPages.exists && page.pdfPage >= 0) {
            val tIdx = getOrBuildPdfTextIndex()
            val body = tIdx?.pageText(page.pdfPage)?.trim().orEmpty()
            if (body.isNotBlank()) parts += body
        }
        page.items.forEach { item ->
            when (item) {
                is TextItem -> item.text.trim().takeIf { it.isNotBlank() }?.let { parts += it }
                is StickyItem -> listOf(item.title, item.allText()).filter { it.isNotBlank() }.joinToString(". ").takeIf { it.isNotBlank() }?.let { parts += it }
                else -> Unit
            }
        }
        return parts.joinToString("\n\n").trim()
    }

    fun startBookReadAloud(targetPage: Int) {
        scope.launch {
            val safe = targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            val parts = ArrayList<String>()
            extractBookSpeechText(safe).takeIf { it.isNotBlank() }?.let { parts += it }
            if (effectiveSpread && safe + 1 in pages.indices) {
                extractBookSpeechText(safe + 1).takeIf { it.isNotBlank() }?.let { parts += it }
            }
            val text = parts.joinToString("\n\n").trim()
            if (text.isBlank()) {
                val nextPage = ((safe + pageStep) until pages.size).firstOrNull { idx ->
                    extractBookSpeechText(idx).isNotBlank()
                }
                if (nextPage != null) {
                    currentPage = nextPage
                    startBookReadAloud(nextPage)
                } else {
                    android.widget.Toast.makeText(context, "No readable text found on this page", android.widget.Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            val label = if (effectiveSpread && safe + 1 < pages.size) {
                "Pages ${safe + 1}–${safe + 2} of ${pages.size}"
            } else {
                "Page ${safe + 1} of ${pages.size}"
            }
            com.pronotes.app.audio.ReadAloudEngine.startReading(
                context = context,
                title = bookTitle,
                pageLabel = label,
                rawText = text,
                onPageCompleted = {
                    val next = safe + pageStep
                    if (next < pages.size) {
                        currentPage = next
                        startBookReadAloud(next)
                    } else {
                        com.pronotes.app.audio.ReadAloudEngine.stop()
                    }
                },
            )
        }
    }
    // Helper to render/fetch bitmap into cache
    suspend fun ensureRendered(pageIdx: Int, widthPx: Int): Bitmap? {
        val page = pages.getOrNull(pageIdx) ?: return null
        val key = "$pageIdx@$widthPx"
        bitmapCache.get(key)?.let { return it }
        return withContext(renderDispatcher) {
            if (disposed.get()) return@withContext null
            bitmapCache.get(key)?.let { return@withContext it }
            if (!page.width.isFinite() || !page.height.isFinite() || page.width <= 0 || page.height <= 0) return@withContext null
            val pixelBudget = (bitmapCache.maxSize() / 12.0).coerceIn(6_000_000.0, 12_000_000.0)
            val scale = minOf(
                widthPx.toDouble() / page.width,
                4.0,
                4096.0 / maxOf(page.width, page.height),
                kotlin.math.sqrt(pixelBudget / (page.width.toDouble() * page.height)),
            ).toFloat()
            val w = (page.width * scale).roundToInt().coerceAtLeast(1)
            val h = (page.height * scale).roundToInt().coerceAtLeast(1)
            val pdfBmp = if (page.pdfPage >= 0 && pdfPages.exists) {
                try {
                    pdfPages.render(page.pdfPage, w, h, useCache = false)
                } catch (error: Exception) {
                    android.util.Log.w("BookReader", "Unable to render PDF page ${page.pdfPage}", error)
                    null
                }
            } else null
            val out = if (pdfBmp != null && page.items.isEmpty() && !page.hasExtension && page.cover == null && page.bgImage == null) {
                pdfBmp
            } else {
                val composed = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                composed.eraseColor(android.graphics.Color.WHITE)
                try {
                    synchronized(pageRenderer) {
                        pageRenderer.paperColor = android.graphics.Color.WHITE
                        pageRenderer.darkPdf = false
                        pageRenderer.renderPage(Canvas(composed), page, scale, pdfBmp)
                    }
                } finally {
                    pdfBmp?.recycle()
                }
                composed
            }
            out.prepareToDraw()
            bitmapCache.put(key, out)
            withContext(Dispatchers.Main) {
                readyTrigger[key] = (readyTrigger[key] ?: 0) + 1
            }
            out
        }
    }

    val colorFilter = remember(theme, brightness, contrast, warmth) {
        val b = brightness.coerceIn(0.45f, 1.0f)
        val c = contrast.coerceIn(0.85f, 1.35f)
        val w = warmth.coerceIn(0f, 0.45f)
        val wR = 1f
        val wG = 1f - w * 0.16f
        val wB = 1f - w * 0.44f
        val t = (1f - c) * 128f
        when (theme) {
            BookTheme.PAPER -> if (b >= 0.99f && kotlin.math.abs(c - 1f) < 0.02f && w < 0.01f) null else ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        b * c * wR, 0f, 0f, 0f, t * b,
                        0f, b * c * wG, 0f, 0f, t * b,
                        0f, 0f, b * c * wB, 0f, t * b,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            BookTheme.WARM_IVORY -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.98f * b * c * wR, 0f, 0f, 0f, t * b,
                        0f, 0.95f * b * c * wG, 0f, 0f, t * b,
                        0f, 0f, 0.88f * b * c * wB, 0f, t * b,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            BookTheme.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.95f * b * c * wR, 0f, 0f, 0f, t * b,
                        0f, 0.89f * b * c * wG, 0f, 0f, t * b,
                        0f, 0f, 0.78f * b * c * wB, 0f, t * b,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            BookTheme.FOREST_SAGE -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.91f * b * c * wR, 0f, 0f, 0f, t * b,
                        0f, 0.95f * b * c * wG, 0f, 0f, t * b,
                        0f, 0f, 0.92f * b * c * wB, 0f, t * b,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            BookTheme.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.88f * b * c * wR, 0f, 0f, 0f, 236f * b * wR,
                        0f, -0.88f * b * c * wG, 0f, 0f, 236f * b * wG,
                        0f, 0f, -0.88f * b * c * wB, 0f, 236f * b * wB,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            BookTheme.AMOLED_BLACK -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.95f * b * c * wR, 0f, 0f, 0f, 244f * b * wR,
                        0f, -0.95f * b * c * wG, 0f, 0f, 244f * b * wG,
                        0f, 0f, -0.95f * b * c * wB, 0f, 244f * b * wB,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(theme.pageBg),
    ) {
        if (theme.isDark && !com.pronotes.app.ui.LocalReduceEffects.current) {
            com.pronotes.app.ui.WorkspaceGlow(intensity = 0.88f, paused = true)
        }
        val density = LocalDensity.current
        val renderWidthPx = with(density) {
            val perPageDp = if (effectiveSpread) (maxWidth / 2f).coerceAtMost(720.dp) else maxWidth.coerceAtMost(1120.dp)
            com.pronotes.app.editor.PdfQualityPolicy.bookReaderRenderWidth(perPageDp.toPx(), zoom)
        }

        val targetPageIdx = when {
            turnDir > 0 -> (currentPage + pageStep).coerceAtMost(totalPages - 1)
            turnDir < 0 -> (currentPage - pageStep).coerceAtLeast(0)
            else -> currentPage
        }

        // Prefetch current and adjacent pages scaled by PerformanceMode
        val prefetchDepth = appSettings.performanceMode.pdfPrefetchPages
        LaunchedEffect(loaded, currentPage, effectiveSpread, renderWidthPx, prefetchDepth, bookId) {
            if (!loaded || pages.isEmpty()) return@LaunchedEffect
            val order = buildList {
                add(currentPage)
                if (effectiveSpread && currentPage + 1 < totalPages) add(currentPage + 1)
                for (step in 1..prefetchDepth) {
                    val fwd = currentPage + pageStep * step
                    add(fwd)
                    if (effectiveSpread) add(fwd + 1)
                    if (step <= 2) {
                        val bwd = currentPage - pageStep * step
                        add(bwd)
                        if (effectiveSpread) add(bwd + 1)
                    }
                }
            }.distinct().filter { it in pages.indices }

            var bytesInWorkingSet = 0
            for (idx in order) {
                // Reserve room for the next page without evicting the visible spread.
                if (bytesInWorkingSet > bitmapCache.maxSize() * 3 / 4) break
                val bitmap = ensureRendered(idx, renderWidthPx) ?: continue
                bytesInWorkingSet += bitmap.allocationByteCount
            }
        }

        fun cachedPageBmp(idx: Int): Bitmap? {
            if (idx !in pages.indices) return null
            val key = "$idx@$renderWidthPx"
            // Observing readyTrigger[key] ensures Compose recomposes once background render finishes
            @Suppress("UNUSED_VARIABLE")
            val v = readyTrigger[key]
            bitmapCache.get(key)?.takeUnless { it.isRecycled }?.let { return it }
            // Keep showing the sharpest previously rendered width for this page while zoom sharpening finishes.
            val prefix = "$idx@"
            var best: Bitmap? = null
            for ((k, bmp) in bitmapCache.snapshot()) {
                if (k.startsWith(prefix) && !bmp.isRecycled && (best == null || bmp.width > best.width)) {
                    best = bmp
                }
            }
            return best
        }

        val curLeftBmp = cachedPageBmp(currentPage)
        val curRightBmp = if (effectiveSpread && currentPage + 1 < totalPages) cachedPageBmp(currentPage + 1) else null
        val nextLeftBmp = if (turnDir != 0) cachedPageBmp(targetPageIdx) else null
        val nextRightBmp = if (turnDir != 0 && effectiveSpread && targetPageIdx + 1 < totalPages) cachedPageBmp(targetPageIdx + 1) else null

        val shimmer = 0f

        val isImmersiveMargin = bookMargin == BookMargin.FULLSCREEN
        val stageHorizPad = when {
            isImmersiveMargin -> 0.dp
            isWideTablet -> (bookMargin.padDp + 8).dp
            else -> bookMargin.padDp.dp
        }
        val stageVertPad = if (isImmersiveMargin) 0.dp else (bookMargin.padDp / 3).coerceIn(2, 10).dp

        // Main Interactive Book Stage (Haze source for live-blur reader chrome)
        Box(
            Modifier
                .fillMaxSize()
                .then(if (readerLiveBlur) Modifier.hazeSource(readerHazeState) else Modifier)
                .padding(horizontal = stageHorizPad, vertical = stageVertPad)
                .pointerInput(bookId) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val downCount = event.changes.count { it.pressed }
                            if (downCount == 0) break
                            if (downCount >= 2) {
                                val z = event.calculateZoom()
                                val p = event.calculatePan()
                                if (z != 1f || p != Offset.Zero) {
                                    val nextZoom = (zoom * z).coerceIn(1f, 2.8f)
                                    val maxPanX = (nextZoom - 1f) * size.width * 0.48f
                                    val maxPanY = (nextZoom - 1f) * size.height * 0.48f
                                    zoom = nextZoom
                                    pan = if (nextZoom <= 1.02f) Offset.Zero else Offset(
                                        (pan.x + p.x).coerceIn(-maxPanX, maxPanX),
                                        (pan.y + p.y).coerceIn(-maxPanY, maxPanY),
                                    )
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (zoom > 1.04f) {
                                val p = event.calculatePan()
                                if (p != Offset.Zero) {
                                    val maxPanX = (zoom - 1f) * size.width * 0.48f
                                    val maxPanY = (zoom - 1f) * size.height * 0.48f
                                    pan = Offset(
                                        (pan.x + p.x).coerceIn(-maxPanX, maxPanX),
                                        (pan.y + p.y).coerceIn(-maxPanY, maxPanY),
                                    )
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                }
                .pointerInput(currentPage, totalPages, effectiveSpread, zoom, flipStyle, flipSpeed, reduceMotion, bookFlipSound, appSettings.paperVolume) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (zoom > 1.08f) {
                                zoom = 1f
                                pan = Offset.Zero
                            } else {
                                zoom = 1.75f
                            }
                        },
                        onTap = { pos ->
                            if (zoom <= 1.04f) {
                                val normY = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                                when {
                                    pos.x < size.width * 0.24f -> animatePageTurn(-1, normY)
                                    pos.x > size.width * 0.76f -> animatePageTurn(+1, normY)
                                    else -> showChrome = !showChrome
                                }
                            } else {
                                showChrome = !showChrome
                            }
                        },
                    )
                }
                .pointerInput(currentPage, totalPages, effectiveSpread, zoom, flipStyle, flipSpeed, reduceMotion, bookFlipSound, appSettings.paperVolume) {
                    if (zoom <= 1.04f) {
                        var totalDx = 0f
                        var totalDy = 0f
                        var startNormY = 0.72f
                        var tracking = false
                        var smoothVx = 0f
                        var lastTimeMs = 0L
                        detectDragGestures(
                            onDragStart = { startPos ->
                                totalDx = 0f
                                totalDy = 0f
                                smoothVx = 0f
                                startNormY = (startPos.y / size.height.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                curlTouchY = startNormY
                                lastTimeMs = android.os.SystemClock.uptimeMillis()
                                tracking = !settling
                            },
                            onDrag = { change, dragAmount ->
                                if (tracking) {
                                    change.consume()
                                    val nowMs = android.os.SystemClock.uptimeMillis()
                                    val dtSec = ((nowMs - lastTimeMs).coerceAtLeast(4L)) / 1000f
                                    lastTimeMs = nowMs
                                    val instVx = dragAmount.x / dtSec
                                    smoothVx = smoothVx * 0.55f + instVx * 0.45f
                                    totalDx += dragAmount.x
                                    totalDy += dragAmount.y
                                    turnDir = when {
                                        totalDx < 0f && canGoNext() -> 1
                                        totalDx > 0f && canGoPrev() -> -1
                                        else -> 0
                                    }
                                    dragProgress = if (turnDir == 0) 0f else
                                        (abs(totalDx) / (size.width.coerceAtLeast(1) * 0.62f)).coerceIn(0f, 1f)
                                    // Blend starting corner/edge grab with live finger vertical drift so diagonal upward/downward flips curl authentically
                                    val liveY = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                    val dragBias = (-totalDy / size.height.coerceAtLeast(1) * 0.55f).coerceIn(-0.34f, 0.34f)
                                    curlTouchY = (startNormY * 0.45f + liveY * 0.55f + dragBias).coerceIn(0.06f, 0.94f)
                                    if (turnDir != 0 && bookFlipSound && abs(dragAmount.x) > 4f) {
                                        BookFlipSoundEngine.playDragRustleTick(dragAmount.x, appSettings.paperVolume)
                                    }
                                }
                            },
                            onDragCancel = { if (tracking) settleTurn(false) },
                            onDragEnd = {
                                if (tracking) {
                                    val flickThreshold = 260.dp.toPx()
                                    val quickFlick = (turnDir == 1 && smoothVx < -flickThreshold) ||
                                        (turnDir == -1 && smoothVx > flickThreshold)
                                    settleTurn(turnDir != 0 && (dragProgress >= 0.12f || quickFlick), smoothVx)
                                }
                            },
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (!loaded) {
                BookSheetFrame(
                    theme = theme,
                    spread = effectiveSpread,
                    leftBmp = null,
                    rightBmp = null,
                    leftPageNum = 1,
                    rightPageNum = null,
                    totalPages = 1,
                    title = bookTitle,
                    colorFilter = colorFilter,
                    shimmer = shimmer,
                    immersive = isImmersiveMargin,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val effectiveFlipStyle = if (reduceMotion && flipStyle != BookFlipStyle.INSTANT) {
                    BookFlipStyle.CRISP_SLIDE
                } else {
                    flipStyle
                }
                BookCurlStage(
                    theme = theme,
                    flipStyle = effectiveFlipStyle,
                    spread = effectiveSpread,
                    title = bookTitle,
                    totalPages = totalPages,
                    curPageNum = currentPage + 1,
                    nextPageNum = targetPageIdx + 1,
                    curLeftBmp = curLeftBmp,
                    curRightBmp = curRightBmp,
                    nextLeftBmp = nextLeftBmp,
                    nextRightBmp = nextRightBmp,
                    curLeftBookmarked = pages.getOrNull(currentPage)?.bookmarked == true,
                    curRightBookmarked = effectiveSpread && pages.getOrNull(currentPage + 1)?.bookmarked == true,
                    nextLeftBookmarked = turnDir != 0 && pages.getOrNull(targetPageIdx)?.bookmarked == true,
                    nextRightBookmarked = turnDir != 0 && effectiveSpread && pages.getOrNull(targetPageIdx + 1)?.bookmarked == true,
                    turnDir = turnDir,
                    curlProgressProvider = {
                        if (effectiveFlipStyle == BookFlipStyle.INSTANT) 0f
                        else if (settling) turnProgress.value else dragProgress
                    },
                    curlTouchYProvider = { curlTouchY },
                    colorFilter = colorFilter,
                    shimmer = shimmer,
                    immersive = isImmersiveMargin,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = pan.x
                            translationY = pan.y
                        },
                )
                BookReadAloudStageHighlight(
                    page = pages.getOrNull(currentPage),
                    textIndex = cachedTextIndex,
                    spread = effectiveSpread,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = pan.x
                            translationY = pan.y
                        },
                )
            }
        }


        val readerBarShape = RoundedCornerShape(28.dp)
        val studioPrismReader = com.pronotes.app.ui.LocalStudioPrismUi.current
        val readerOrange = com.pronotes.app.ui.StudioPrism.orangeFabContainer(theme.isDark)

        // Top Reader Bar (Floating Editorial Capsule in Studio Prism, Opaque Frosted Capsule in Classic)
        AnimatedVisibility(
            visible = showChrome,
            enter = com.pronotes.app.ui.ProMotion.barEnter(fromTop = true, reduceMotion = reduceMotion, mode = appSettings.performanceMode),
            exit = com.pronotes.app.ui.ProMotion.barExit(fromTop = true, reduceMotion = reduceMotion),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .displayCutoutPadding()
                .then(if (studioPrismReader) Modifier.widthIn(max = 720.dp) else Modifier)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val topShape = if (studioPrismReader) RoundedCornerShape(28.dp) else readerBarShape
            val topBarHasImg = com.pronotes.app.ui.hasCraftBackgroundImage("Reader header")
            AppSurface(
                role = SurfaceRole.Chrome,
                containerColor = if (topBarHasImg) Color.Transparent else theme.chromeBg.copy(alpha = if (readerLiveBlur) 0.90f else 0.97f),
                contentColor = theme.inkText,
                borderColor = when {
                    studioPrismReader -> Color.Transparent
                    theme.isDark -> Color.Black
                    else -> theme.mutedText.copy(alpha = 0.22f)
                },
                shape = topShape,
                shadowElevation = if (studioPrismReader) 14.dp else 8.dp,
                contentPadding = PaddingValues(horizontal = if (studioPrismReader) 12.dp else 10.dp, vertical = if (studioPrismReader) 9.dp else 6.dp),
                modifier = Modifier
                    .craftElement("Reader header", isContainer = true)
                    .fillMaxWidth()
                    .clip(topShape)
                    .then(
                        if (readerLiveBlur) {
                            Modifier.hazeEffect(state = readerHazeState, style = HazeMaterials.regular(theme.chromeBg))
                        } else Modifier,
                    )
                    .then(
                        if (studioPrismReader) {
                            Modifier.border(
                                1.15.dp,
                                com.pronotes.app.ui.StudioPrism.aiEnergyAuraBrush(theme.isDark, alpha = if (theme.isDark) 0.54f else 0.44f),
                                topShape,
                            )
                        } else Modifier,
                    ),
            ) {
                if (studioPrismReader) {
                    val isBookmarked = pages.getOrNull(currentPage)?.bookmarked == true
                    val actionSquircle = RoundedCornerShape(13.dp)
                    val chipBg = theme.inkText.copy(alpha = if (theme.isDark) 0.085f else 0.055f)
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        com.pronotes.app.ui.WorkbenchButton()
                        Box(
                            modifier = Modifier
                                .craftElement("Reader back")
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(chipBg)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to shelf", tint = theme.inkText, modifier = Modifier.size(19.dp))
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                                .craftElement("Book title"),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                bookTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                ),
                                color = theme.inkText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "PAGE %02d / %02d".format(currentPage + 1, totalPages),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.65.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = theme.mutedText,
                                maxLines = 1,
                            )
                        }
                        if (zoom > 1.05f) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(readerOrange)
                                    .clickable { zoom = 1f; pan = Offset.Zero }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    "${(zoom * 100).roundToInt()}% ✕",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .craftElement("Reader read aloud")
                                .size(38.dp)
                                .clip(actionSquircle)
                                .background(chipBg)
                                .clickable { startBookReadAloud(currentPage) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Read book aloud", tint = theme.inkText, modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .craftElement("Reader search")
                                .size(38.dp)
                                .clip(actionSquircle)
                                .background(chipBg)
                                .clickable { showSearchSheet = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.reader_search), tint = theme.inkText, modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .craftElement("Reader contents")
                                .size(38.dp)
                                .clip(actionSquircle)
                                .background(chipBg)
                                .clickable { showContentsSheet = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.GridView, contentDescription = stringResource(R.string.reader_contents), tint = theme.inkText, modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .craftElement("Reader display")
                                .size(38.dp)
                                .clip(actionSquircle)
                                .background(chipBg)
                                .clickable { showDisplaySheet = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.TextFields, contentDescription = stringResource(R.string.reader_display_settings), tint = theme.inkText, modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .craftElement("Reader bookmark")
                                .size(38.dp)
                                .clip(actionSquircle)
                                .background(if (isBookmarked) readerOrange else chipBg)
                                .clickable { toggleBookmarkAt(currentPage) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (isBookmarked) R.string.reader_bookmark_remove else R.string.reader_bookmark_add,
                                ),
                                tint = if (isBookmarked) Color.White else theme.inkText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        com.pronotes.app.ui.WorkbenchButton()
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.craftElement("Reader back").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to shelf", tint = theme.inkText)
                        }
                        Column(Modifier.weight(1f).craftElement("Book title")) {
                            Text(
                                bookTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = theme.inkText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (zoom > 1.05f) {
                            TextButton(
                                onClick = { zoom = 1f; pan = Offset.Zero },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    "${(zoom * 100).roundToInt()}% ✕",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.accent,
                                )
                            }
                        }
                        IconButton(
                            onClick = { startBookReadAloud(currentPage) },
                            modifier = Modifier.craftElement("Reader read aloud").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(Icons.Outlined.RecordVoiceOver, contentDescription = "Read book aloud", tint = theme.inkText)
                        }
                        IconButton(
                            onClick = { showSearchSheet = true },
                            modifier = Modifier.craftElement("Reader search").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.reader_search), tint = theme.inkText)
                        }
                        IconButton(
                            onClick = { showContentsSheet = true },
                            modifier = Modifier.craftElement("Reader contents").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(Icons.Outlined.GridView, contentDescription = stringResource(R.string.reader_contents), tint = theme.inkText)
                        }
                        val quickModeIcon = when (theme) {
                            BookTheme.PAPER -> Icons.Outlined.LightMode
                            BookTheme.WARM_IVORY, BookTheme.SEPIA, BookTheme.FOREST_SAGE -> Icons.Outlined.WbTwilight
                            BookTheme.NIGHT, BookTheme.AMOLED_BLACK -> Icons.Outlined.DarkMode
                        }
                        val quickModeTint = when (theme) {
                            BookTheme.PAPER -> theme.inkText
                            BookTheme.WARM_IVORY, BookTheme.SEPIA, BookTheme.FOREST_SAGE -> Color(0xFFB45309)
                            BookTheme.NIGHT, BookTheme.AMOLED_BLACK -> Color(0xFF93C5FD)
                        }
                        IconButton(
                            onClick = {
                                val nextTheme = when (theme) {
                                    BookTheme.PAPER -> BookTheme.SEPIA
                                    BookTheme.WARM_IVORY, BookTheme.SEPIA, BookTheme.FOREST_SAGE -> BookTheme.NIGHT
                                    BookTheme.NIGHT, BookTheme.AMOLED_BLACK -> BookTheme.PAPER
                                }
                                theme = nextTheme
                                val syncedMode = when (nextTheme) {
                                    BookTheme.NIGHT, BookTheme.AMOLED_BLACK -> com.pronotes.app.data.PdfDisplayMode.DARK
                                    BookTheme.SEPIA, BookTheme.WARM_IVORY, BookTheme.FOREST_SAGE -> com.pronotes.app.data.PdfDisplayMode.WARM
                                    BookTheme.PAPER -> com.pronotes.app.data.PdfDisplayMode.LIGHT
                                }
                                store.update { it.copy(pdfDisplayMode = syncedMode, darkPdf = syncedMode == com.pronotes.app.data.PdfDisplayMode.DARK) }
                            },
                            modifier = Modifier.craftElement("Reader quick theme").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                quickModeIcon,
                                contentDescription = "Quick switch Light, Warm, or Dark mode",
                                tint = quickModeTint,
                            )
                        }
                        IconButton(
                            onClick = { showDisplaySheet = true },
                            modifier = Modifier.craftElement("Reader display").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(Icons.Outlined.TextFields, contentDescription = stringResource(R.string.reader_display_settings), tint = theme.inkText)
                        }
                        val isBookmarked = pages.getOrNull(currentPage)?.bookmarked == true
                        IconButton(
                            onClick = { toggleBookmarkAt(currentPage) },
                            modifier = Modifier.craftElement("Reader bookmark").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (isBookmarked) R.string.reader_bookmark_remove else R.string.reader_bookmark_add,
                                ),
                                tint = if (isBookmarked) theme.accent else theme.mutedText,
                            )
                        }
                    }
                }
            }
        }

        // Bottom Page Scrubber Bar (Floating Editorial Reading Console in Studio Prism)
        AnimatedVisibility(
            visible = showChrome,
            enter = com.pronotes.app.ui.ProMotion.barEnter(fromTop = false, reduceMotion = reduceMotion, mode = appSettings.performanceMode),
            exit = com.pronotes.app.ui.ProMotion.barExit(fromTop = false, reduceMotion = reduceMotion),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .then(if (studioPrismReader) Modifier.widthIn(max = 560.dp) else Modifier)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val studioPrismBottom = studioPrismReader
            val bottomShape = if (studioPrismBottom) RoundedCornerShape(32.dp) else readerBarShape
            val pageControlsHasImg = com.pronotes.app.ui.hasCraftBackgroundImage("Page controls")
            AppSurface(
                role = SurfaceRole.Chrome,
                containerColor = if (pageControlsHasImg) Color.Transparent else theme.chromeBg.copy(alpha = if (readerLiveBlur) 0.90f else 0.97f),
                contentColor = theme.inkText,
                borderColor = when {
                    studioPrismBottom -> Color.Transparent
                    theme.isDark -> Color.Black
                    else -> theme.mutedText.copy(alpha = 0.22f)
                },
                shape = bottomShape,
                shadowElevation = if (studioPrismBottom) 16.dp else 8.dp,
                contentPadding = PaddingValues(horizontal = if (studioPrismBottom) 14.dp else 12.dp, vertical = if (studioPrismBottom) 11.dp else 8.dp),
                modifier = Modifier
                    .craftElement("Page controls", isContainer = true)
                    .fillMaxWidth()
                    .clip(bottomShape)
                    .then(
                        if (readerLiveBlur) {
                            Modifier.hazeEffect(state = readerHazeState, style = HazeMaterials.regular(theme.chromeBg))
                        } else Modifier,
                    )
                    .then(
                        if (studioPrismBottom) {
                            Modifier.border(
                                1.15.dp,
                                com.pronotes.app.ui.StudioPrism.aiEnergyAuraBrush(theme.isDark, alpha = if (theme.isDark) 0.56f else 0.46f),
                                bottomShape,
                            )
                        } else Modifier,
                    ),
            ) {
                if (studioPrismBottom) {
                    val navBtnBg = theme.inkText.copy(alpha = if (theme.isDark) 0.085f else 0.055f)
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Top console strip: 1-tap Day / Warm / Night pill switcher + optional spread toggle + Mono counter
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier
                                    .craftElement("Reader quick theme")
                                    .clip(CircleShape)
                                    .background(navBtnBg)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val themeOptions = listOf(
                                    Triple(BookTheme.PAPER, "Day", Icons.Rounded.LightMode),
                                    Triple(BookTheme.SEPIA, "Warm", Icons.Rounded.WbTwilight),
                                    Triple(BookTheme.NIGHT, "Night", Icons.Rounded.DarkMode),
                                )
                                themeOptions.forEach { (target, label, iconVec) ->
                                    val active = when (target) {
                                        BookTheme.PAPER -> theme == BookTheme.PAPER
                                        BookTheme.SEPIA -> theme == BookTheme.SEPIA || theme == BookTheme.WARM_IVORY || theme == BookTheme.FOREST_SAGE
                                        else -> theme == BookTheme.NIGHT || theme == BookTheme.AMOLED_BLACK
                                    }
                                    val synced = when (target) {
                                        BookTheme.PAPER -> com.pronotes.app.data.PdfDisplayMode.LIGHT
                                        BookTheme.SEPIA -> com.pronotes.app.data.PdfDisplayMode.WARM
                                        else -> com.pronotes.app.data.PdfDisplayMode.DARK
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (active) readerOrange else Color.Transparent)
                                            .clickable {
                                                theme = target
                                                store.update {
                                                    it.copy(
                                                        pdfDisplayMode = synced,
                                                        darkPdf = synced == com.pronotes.app.data.PdfDisplayMode.DARK,
                                                    )
                                                }
                                            }
                                            .padding(horizontal = if (active) 10.dp else 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            iconVec,
                                            contentDescription = label,
                                            tint = if (active) Color.White else theme.mutedText,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        if (active) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                ),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isWideTablet && totalPages > 1) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (twoPageSpread) readerOrange.copy(alpha = 0.18f) else navBtnBg)
                                            .clickable { twoPageSpread = !twoPageSpread },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.ViewColumn,
                                            contentDescription = if (twoPageSpread) "Single page" else "Two-page spread",
                                            tint = if (twoPageSpread) readerOrange else theme.mutedText,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    "%02d / %02d".format(currentPage + 1, totalPages),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.65.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = theme.inkText,
                                    maxLines = 1,
                                )
                            }
                        }

                        // Bottom scrubber row: Prev + warm-orange page slider + Next
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .craftElement("Previous page")
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(navBtnBg)
                                    .clickable(enabled = canGoPrev()) { animatePageTurn(-1) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronLeft,
                                    contentDescription = stringResource(R.string.reader_previous_page),
                                    tint = if (canGoPrev()) theme.inkText else theme.mutedText.copy(alpha = 0.35f),
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            if (totalPages > 1) {
                                com.pronotes.app.ui.AppSlider(
                                    value = currentPage.toFloat(),
                                    onValueChange = { v ->
                                        val target = v.roundToInt().coerceIn(0, totalPages - 1)
                                        if (target != currentPage) currentPage = target
                                    },
                                    valueRange = 0f..(totalPages - 1).toFloat(),
                                    steps = (totalPages - 2).coerceAtLeast(0),
                                    accentColor = readerOrange,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                        .craftElement("Page slider"),
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            Box(
                                modifier = Modifier
                                    .craftElement("Next page")
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(navBtnBg)
                                    .clickable(enabled = canGoNext()) { animatePageTurn(+1) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = stringResource(R.string.reader_next_page),
                                    tint = if (canGoNext()) theme.inkText else theme.mutedText.copy(alpha = 0.35f),
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            enabled = canGoPrev(),
                            onClick = { animatePageTurn(-1) },
                            modifier = Modifier.craftElement("Previous page").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                Icons.Outlined.ChevronLeft,
                                contentDescription = stringResource(R.string.reader_previous_page),
                                tint = if (canGoPrev()) theme.inkText else theme.mutedText.copy(alpha = 0.35f),
                            )
                        }
                        Column(Modifier.weight(1f).craftElement("Page slider")) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "Page ${currentPage + 1} of $totalPages",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.inkText,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (zoom > 1.04f) {
                                    Text(
                                        "${(zoom * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.mutedText,
                                    )
                                }
                            }
                            if (totalPages > 1) {
                                com.pronotes.app.ui.AppSlider(
                                    value = currentPage.toFloat(),
                                    onValueChange = { v ->
                                        val target = v.roundToInt().coerceIn(0, totalPages - 1)
                                        if (target != currentPage) currentPage = target
                                    },
                                    valueRange = 0f..(totalPages - 1).toFloat(),
                                    steps = (totalPages - 2).coerceAtLeast(0),
                                    accentColor = theme.accent,
                                    modifier = Modifier.height(28.dp),
                                )
                            }
                        }
                        IconButton(
                            enabled = canGoNext(),
                            onClick = { animatePageTurn(+1) },
                            modifier = Modifier.craftElement("Next page").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = stringResource(R.string.reader_next_page),
                                tint = if (canGoNext()) theme.inkText else theme.mutedText.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        }

        // Read Aloud floating mini-player cleanly positioned above bottom bar / edge
        com.pronotes.app.audio.ReadAloudMiniPlayer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = if (showChrome) 98.dp else 18.dp),
            onOpenVoiceModels = { showVoiceModels = true },
        )
    }

    if (showVoiceModels) {
        com.pronotes.app.audio.VoiceModelsDialog(onDismiss = { showVoiceModels = false })
    }

    // Theme & Reading Comfort Sheet
    if (showDisplaySheet) {
        val studioPrismDisplay = com.pronotes.app.ui.LocalStudioPrismUi.current
        val isDarkSheet = MaterialTheme.colorScheme.background.luminance() < 0.45f
        val sheetEyebrow = if (studioPrismDisplay) {
            MaterialTheme.typography.labelSmall.copy(
                fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                fontSize = 10.sp,
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.SemiBold,
            )
        } else {
            MaterialTheme.typography.labelSmall
        }
        AppSheet(onDismissRequest = { showDisplaySheet = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (studioPrismDisplay) {
                        Text(
                            "PAPER · MOTION · COMFORT",
                            style = sheetEyebrow,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                        )
                    }
                    Text(
                        if (studioPrismDisplay) "Reading Studio" else "Reading Display & Animation",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = com.pronotes.app.ui.ProFonts.DisplaySerif),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text("PAPER THEME", style = sheetEyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (studioPrismDisplay) 8.dp else 6.dp)) {
                    BookTheme.entries.forEach { t ->
                        val selected = t == theme
                        val cardShape = RoundedCornerShape(if (studioPrismDisplay) 18.dp else 12.dp)
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(cardShape)
                                .background(t.pageBg)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        if (studioPrismDisplay) com.pronotes.app.ui.StudioPrism.coral(isDarkSheet)
                                        else ProButtonPalette.ElectricBlue
                                    } else {
                                        Color.Gray.copy(alpha = 0.28f)
                                    },
                                    shape = cardShape,
                                )
                                .clickable { theme = t }
                                .padding(vertical = if (studioPrismDisplay) 12.dp else 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "Aa",
                                color = t.inkText,
                                fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (studioPrismDisplay) 17.sp else 15.sp,
                            )
                            Text(
                                if (studioPrismDisplay) t.label.uppercase() else t.label,
                                style = if (studioPrismDisplay) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                        fontSize = 9.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = t.inkText,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text("PAGE TURN ANIMATION", style = sheetEyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AppSegmentedControl(
                    options = BookFlipStyle.entries.map { it.label },
                    selectedIndex = flipStyle.ordinal,
                    onSelect = { flipStyle = BookFlipStyle.entries[it] },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ANIMATION SPEED", style = sheetEyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AppSegmentedControl(
                            options = BookFlipSpeed.entries.map { it.label },
                            selectedIndex = flipSpeed.ordinal,
                            onSelect = { flipSpeed = BookFlipSpeed.entries[it] },
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("PAGE MARGIN", style = sheetEyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AppSegmentedControl(
                            options = BookMargin.entries.map { it.label },
                            selectedIndex = bookMargin.ordinal,
                            onSelect = { bookMargin = BookMargin.entries[it] },
                        )
                    }
                }
                AppSliderRow(
                    title = "PAGE BRIGHTNESS",
                    valueText = "${(brightness * 100).roundToInt()}%",
                    value = brightness,
                    valueRange = 0.45f..1.0f,
                    onValueChange = { brightness = it },
                )
                AppSliderRow(
                    title = "INK CONTRAST",
                    valueText = "${(contrast * 100).roundToInt()}%",
                    value = contrast,
                    valueRange = 0.85f..1.35f,
                    onValueChange = { contrast = it },
                )
                AppSliderRow(
                    title = "EYE-COMFORT WARMTH",
                    valueText = "${(warmth / 0.45f * 100).roundToInt()}%",
                    value = warmth,
                    valueRange = 0f..0.45f,
                    onValueChange = { warmth = it },
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Realistic page-flip paper sound", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    AppChip(
                        selected = bookFlipSound,
                        onClick = {
                            val next = !bookFlipSound
                            store.update { it.copy(bookFlipSound = next) }
                            if (next) BookFlipSoundEngine.playPageTurnSwish(volume = appSettings.paperVolume, forward = true)
                        },
                        label = if (bookFlipSound) "Sound On" else "Muted",
                    )
                }
                if (isWideTablet) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Two-page open book layout", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        AppChip(
                            selected = twoPageSpread,
                            onClick = { twoPageSpread = !twoPageSpread },
                            label = if (twoPageSpread) "2 Pages" else "1 Page",
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    // Contents & Bookmarks Sheet ("Book Pages" fresh Studio Prism birth!)
    if (showContentsSheet) {
        val studioPrismPages = com.pronotes.app.ui.LocalStudioPrismUi.current
        val isDarkSheet = MaterialTheme.colorScheme.background.luminance() < 0.45f
        val coralTint = com.pronotes.app.ui.StudioPrism.coral(isDarkSheet)
        var tab by remember { mutableIntStateOf(0) }
        val bookmarkedIndices = remember(pages) { pages.indices.filter { pages[it].bookmarked } }
        AppSheet(onDismissRequest = { showContentsSheet = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (studioPrismPages) {
                            Text(
                                "${pages.size} PAGES · ${bookmarkedIndices.size} BOOKMARKED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.95.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                            )
                        }
                        Text(
                            if (studioPrismPages) "Book Pages" else "Pages & Bookmarks",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = com.pronotes.app.ui.ProFonts.DisplaySerif),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (studioPrismPages) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .clickable { showContentsSheet = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, "Close", modifier = Modifier.size(17.dp))
                        }
                    } else {
                        IconButton(onClick = { showContentsSheet = false }) { Icon(Icons.Filled.Close, "Close") }
                    }
                }
                AppSegmentedControl(
                    options = listOf("All Pages (${pages.size})", "Bookmarks (${bookmarkedIndices.size})"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                )
                if (tab == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(if (studioPrismPages) 88.dp else 76.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (studioPrismPages) 10.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(if (studioPrismPages) 10.dp else 8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        items(pages.size) { idx ->
                            val active = idx == currentPage
                            val marked = pages[idx].bookmarked
                            if (studioPrismPages) {
                                val tileShape = RoundedCornerShape(16.dp)
                                val borderColor = when {
                                    active -> com.pronotes.app.ui.StudioPrism.sculpturalFabContainer(isDarkSheet)
                                    marked -> coralTint.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.11f)
                                }
                                Box(
                                    Modifier
                                        .aspectRatio(0.76f)
                                        .clip(tileShape)
                                        .background(theme.pageBg)
                                        .border(if (active) 2.2.dp else 1.dp, borderColor, tileShape)
                                        .clickable {
                                            currentPage = idx
                                            showContentsSheet = false
                                        },
                                ) {
                                    // Miniature editorial page lines preview
                                    Canvas(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 14.dp)) {
                                        val lineColor = theme.inkText.copy(alpha = 0.11f)
                                        val lineH = 2.dp.toPx()
                                        val rows = 6
                                        val stepY = size.height / (rows + 2)
                                        for (r in 0 until rows) {
                                            val frac = when {
                                                r == 0 -> 0.58f
                                                r == rows - 1 -> 0.72f
                                                else -> 1f
                                            }
                                            drawRoundRect(
                                                color = if (r == 0) theme.inkText.copy(alpha = 0.22f) else lineColor,
                                                topLeft = Offset(0f, stepY * r),
                                                size = Size(size.width * frac, if (r == 0) lineH * 1.4f else lineH),
                                                cornerRadius = CornerRadius(lineH, lineH),
                                            )
                                        }
                                    }
                                    // Physical mini bookmark ribbon at top-right if bookmarked
                                    if (marked) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(end = 9.dp)
                                                .size(width = 10.dp, height = 16.dp)
                                                .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                                .background(coralTint),
                                        )
                                    }
                                    // Crisp bottom page numeral badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) com.pronotes.app.ui.StudioPrism.sculpturalFabContainer(isDarkSheet)
                                                else theme.inkText.copy(alpha = if (theme.isDark) 0.16f else 0.08f),
                                            )
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            "%02d".format(idx + 1),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (active) com.pronotes.app.ui.StudioPrism.sculpturalFabContent(isDarkSheet) else theme.inkText,
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) ProButtonPalette.ElectricBlue else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            currentPage = idx
                                            showContentsSheet = false
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        if (marked) "★ ${idx + 1}" else "${idx + 1}",
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                } else if (bookmarkedIndices.isEmpty()) {
                    if (studioPrismPages) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(coralTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.BookmarkBorder, null, tint = coralTint, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                "No saved pages yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif, fontWeight = FontWeight.Bold),
                            )
                            Text(
                                "Tap the bookmark icon while reading any page to pin it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    } else {
                        Text(
                            "Tap the bookmark icon while reading any page to save it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    var renamingBmIdx by remember { mutableStateOf<Int?>(null) }
                    var renameBmText by remember { mutableStateOf("") }
                    val bookmarkListState = rememberLazyListState()
                    val stackingOn = LocalScrollStacking.current && !LocalReduceEffects.current
                    val density = LocalDensity.current
                    val bmTopPx = with(density) { 4.dp.toPx() }
                    val bmBottomPx = with(density) { 20.dp.toPx() }
                    val bmGapPx = with(density) { 8.dp.toPx() }
                    val bmPeekPx = with(density) { 7.dp.toPx() }
                    LazyColumn(
                        state = bookmarkListState,
                        verticalArrangement = Arrangement.spacedBy(if (studioPrismPages) 10.dp else 8.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        items(bookmarkedIndices, key = { it }) { idx ->
                            val bmPage = pages[idx]
                            val bmLabel = bmPage.bookmarkTitle.ifBlank { "Page ${idx + 1}" }
                            AppCard(
                                onClick = {
                                    currentPage = idx
                                    showContentsSheet = false
                                },
                                shape = RoundedCornerShape(if (studioPrismPages) 20.dp else 16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalLazyStackCard(
                                        listState = bookmarkListState,
                                        itemKey = idx,
                                        enabled = stackingOn,
                                        topAnchorPx = bmTopPx,
                                        bottomInsetPx = bmBottomPx,
                                        itemGapPx = bmGapPx,
                                        peekStepPx = bmPeekPx,
                                    ),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (studioPrismPages) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(coralTint.copy(alpha = if (isDarkSheet) 0.22f else 0.12f))
                                                .border(1.dp, coralTint.copy(alpha = 0.32f), RoundedCornerShape(13.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "%02d".format(idx + 1),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = coralTint,
                                            )
                                        }
                                    } else {
                                        Icon(Icons.Outlined.Bookmark, null, tint = theme.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(11.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            bmLabel,
                                            style = if (studioPrismPages) {
                                                MaterialTheme.typography.titleSmall.copy(fontFamily = com.pronotes.app.ui.ProFonts.EditorialSerif, fontWeight = FontWeight.Bold)
                                            } else {
                                                MaterialTheme.typography.bodyMedium
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (bmPage.bookmarkTitle.isNotBlank() || studioPrismPages) {
                                            Text(
                                                if (studioPrismPages) "PAGE %02d".format(idx + 1) else "Page ${idx + 1}",
                                                style = if (studioPrismPages) {
                                                    MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = com.pronotes.app.ui.ProFonts.StudioMono,
                                                        fontSize = 9.5.sp,
                                                        letterSpacing = 0.75.sp,
                                                    )
                                                } else {
                                                    MaterialTheme.typography.labelSmall
                                                },
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            renameBmText = bmPage.bookmarkTitle
                                            renamingBmIdx = idx
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = "Rename bookmark",
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    TextButton(onClick = { toggleBookmarkAt(idx) }) {
                                        Text(
                                            "Remove",
                                            color = if (studioPrismPages) coralTint else MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val activeBmIdx = renamingBmIdx
                    if (activeBmIdx != null && activeBmIdx in pages.indices) {
                        AppDialog(
                            onDismissRequest = { renamingBmIdx = null },
                            title = { Text("Rename bookmark") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Page ${activeBmIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = renameBmText,
                                        onValueChange = { if (it.length <= 80) renameBmText = it },
                                        singleLine = true,
                                        placeholder = { Text("Page ${activeBmIdx + 1}") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    renameBookmarkAt(activeBmIdx, renameBmText)
                                    renamingBmIdx = null
                                }) { Text("Save") }
                            },
                            dismissButton = {
                                TextButton(onClick = { renamingBmIdx = null }) { Text("Cancel") }
                            },
                        )
                    }
                }
            }
        }
    }

    // In-Book Search Sheet
    if (showSearchSheet) {
        var searchQuery by remember { mutableStateOf("") }
        var searchHits by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
        var indexing by remember { mutableStateOf(false) }

        LaunchedEffect(searchQuery, bookId, pages.size) {
            val q = searchQuery.trim()
            if (q.length < 2) {
                indexing = false
                searchHits = emptyList()
                return@LaunchedEffect
            }
            delay(160)
            indexing = true
            val pdfIdx = getOrBuildPdfTextIndex()
            val hits = withContext(Dispatchers.IO) {
                val out = ArrayList<SearchHit>()
                if (pdfIdx != null) {
                    out += pdfIdx.search(q) { pIdx ->
                        pages.indexOfFirst { it.pdfPage == pIdx }.takeIf { it >= 0 }
                    }
                }
                pages.forEachIndexed { pageIdx, pg ->
                    pg.items.forEach { item ->
                        val text = when (item) {
                            is TextItem -> item.text
                            is StickyItem -> "${item.title} ${item.allText()}".trim()
                            else -> ""
                        }
                        if (text.contains(q, ignoreCase = true)) {
                            out += SearchHit(pageIdx, emptyList(), text.replace('\n', ' ').take(90))
                        }
                    }
                }
                out
            }
            searchHits = hits
            indexing = false
        }

        AppSheet(onDismissRequest = { showSearchSheet = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Search Inside Book",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = com.pronotes.app.ui.ProFonts.DisplaySerif),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showSearchSheet = false }) { Icon(Icons.Filled.Close, "Close") }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { com.pronotes.app.ui.AnimatedGradientSearchPlaceholder("Search keywords or phrases…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (indexing) {
                    com.pronotes.app.ui.BottomGeometricInlineStrip(
                        label = "Indexing pages…",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    )
                }
                val searchListState = rememberLazyListState()
                val searchStackOn = LocalScrollStacking.current && !LocalReduceEffects.current
                val density = LocalDensity.current
                val sTopPx = with(density) { 4.dp.toPx() }
                val sBottomPx = with(density) { 20.dp.toPx() }
                val sGapPx = with(density) { 8.dp.toPx() }
                val sPeekPx = with(density) { 7.dp.toPx() }
                LazyColumn(
                    state = searchListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    itemsIndexed(searchHits, key = { idx, hit -> "${hit.page}-$idx" }) { idx, hit ->
                        val hitKey = "${hit.page}-$idx"
                        AppCard(
                            onClick = {
                                currentPage = hit.page.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                                showSearchSheet = false
                            },
                            contentPadding = PaddingValues(12.dp),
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
                                ),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "p.${hit.page + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ProButtonPalette.ElectricBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(46.dp),
                                )
                                Text(hit.snippet, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

// BookCurlStage, BookSheetFrame, and page loader preview extracted to BookReaderCanvas.kt

private class SmoothWordTracker {
    var sentenceKey: String = ""
    var lastFrameMs: Long = 0L
    var wl: Float = Float.NaN
    var wt: Float = Float.NaN
    var wr: Float = Float.NaN
    var wb: Float = Float.NaN
    var beaconTop: Float = Float.NaN
    var beaconBot: Float = Float.NaN
}

@Composable
private fun BookReadAloudStageHighlight(
    page: com.pronotes.app.editor.Page?,
    textIndex: com.pronotes.app.editor.PdfTextIndex?,
    spread: Boolean,
    modifier: Modifier = Modifier,
) {
    val st by com.pronotes.app.audio.ReadAloudEngine.state.collectAsStateWithLifecycle()
    if (!st.isActive || page == null) return

    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
    var tickMs by remember { mutableLongStateOf(android.os.SystemClock.uptimeMillis()) }
    LaunchedEffect(st.isActive, st.isPlaying, st.sentenceIndex, st.wordStart, st.wordEnd, st.wordStartedAtMs, reduceMotion) {
        if (!st.isActive || !st.isPlaying || reduceMotion) {
            tickMs = android.os.SystemClock.uptimeMillis()
            return@LaunchedEffect
        }
        while (true) {
            androidx.compose.runtime.withFrameMillis { frameMs ->
                tickMs = frameMs
            }
        }
    }

    val track = remember(page, textIndex, st.currentSentence, st.sentenceIndex, st.totalSentences) {
        val pdfTrack = if (page.pdfPage >= 0 && textIndex != null) {
            textIndex.sentenceLetterTrack(page.pdfPage, st.currentSentence)
        } else null
        if (pdfTrack != null && pdfTrack.lineRects.isNotEmpty()) {
            pdfTrack
        } else {
            val total = st.totalSentences.coerceAtLeast(1)
            val frac = (st.sentenceIndex.toFloat() / total.toFloat()).coerceIn(0f, 0.94f)
            val marginX = page.width * 0.08f
            val topMargin = page.height * 0.09f
            val usableH = (page.height * 0.80f).coerceAtLeast(120f)
            val bandH = (usableH / total.coerceIn(6, 22)).coerceIn(28f, 48f)
            val y = topMargin + frac * (usableH - bandH).coerceAtLeast(0f)
            val band = android.graphics.RectF(marginX, y, page.width - marginX, y + bandH)
            val len = st.currentSentence.length.coerceAtLeast(1)
            val cw = (band.width() / len.toFloat()).coerceAtLeast(2f)
            val chars = List(st.currentSentence.length) { i ->
                if (st.currentSentence[i].isWhitespace()) null
                else android.graphics.RectF(band.left + cw * i, band.top, (band.left + cw * (i + 1)).coerceAtMost(band.right), band.bottom)
            }
            com.pronotes.app.editor.ReadAloudLetterTrack(charRects = chars, lineRects = listOf(band))
        }
    }

    val smoother = remember(page.id) { SmoothWordTracker() }
    val pw = page.width.coerceAtLeast(1f)
    val ph = page.height.coerceAtLeast(1f)
    val sentence = st.currentSentence
    val sentenceLen = sentence.length.coerceAtLeast(1)
    val s = st.wordStart.coerceIn(0, sentenceLen)
    val e = st.wordEnd.coerceIn(s, sentenceLen)

    androidx.compose.foundation.Canvas(modifier = modifier) {
        val sheetW = if (spread) size.width * 0.48f else size.width * 0.92f
        val sheetH = size.height * 0.92f
        val sheetLeft = if (spread) size.width * 0.02f else (size.width - sheetW) * 0.5f
        val sheetTop = (size.height - sheetH) * 0.5f

        fun mapX(px: Float): Float = sheetLeft + sheetW * (px / pw).coerceIn(0.03f, 0.97f)
        fun mapY(py: Float): Float = sheetTop + sheetH * (py / ph).coerceIn(0.03f, 0.97f)

        val lines = track.lineRects
        if (lines.isEmpty()) return@Canvas

        // Resolve exact target bounding box for the active spoken word
        var targetWL = Float.MAX_VALUE
        var targetWT = Float.MAX_VALUE
        var targetWR = -Float.MAX_VALUE
        var targetWB = -Float.MAX_VALUE
        var foundWord = false
        if (e > s) {
            var anchorY = Float.NaN
            for (ci in s until e) {
                val cr = track.charRects.getOrNull(ci) ?: continue
                val mTop = mapY(cr.top)
                val mBot = mapY(cr.bottom).coerceAtLeast(mTop + 10.dp.toPx())
                val midY = (mTop + mBot) * 0.5f
                if (anchorY.isNaN()) anchorY = midY
                if (kotlin.math.abs(midY - anchorY) > (mBot - mTop) * 0.9f) continue
                targetWL = minOf(targetWL, mapX(cr.left))
                targetWT = minOf(targetWT, mTop)
                targetWR = maxOf(targetWR, mapX(cr.right).coerceAtLeast(mapX(cr.left) + 2.dp.toPx()))
                targetWB = maxOf(targetWB, mBot)
                foundWord = true
            }
        }
        if (!foundWord) {
            var fallback: android.graphics.RectF? = null
            for (i in s until track.charRects.size) {
                val cr = track.charRects.getOrNull(i)
                if (cr != null) { fallback = cr; break }
            }
            val r = fallback ?: lines.first()
            targetWL = mapX(r.left)
            targetWT = mapY(r.top)
            targetWR = if (fallback != null) mapX(r.right).coerceAtLeast(targetWL + 6.dp.toPx()) else (targetWL + 36.dp.toPx())
            targetWB = mapY(r.bottom).coerceAtLeast(targetWT + 12.dp.toPx())
        }

        val targetMidY = (targetWT + targetWB) * 0.5f
        val wordH = (targetWB - targetWT).coerceIn(10.dp.toPx(), 48.dp.toPx())

        var activeLine = lines.first()
        var bestDist = Float.MAX_VALUE
        for (lr in lines) {
            val lMidY = (mapY(lr.top) + mapY(lr.bottom)) * 0.5f
            val d = kotlin.math.abs(lMidY - targetMidY)
            if (d < bestDist) {
                bestDist = d
                activeLine = lr
            }
        }
        val actLineTop = mapY(activeLine.top)
        val actLineBot = mapY(activeLine.bottom).coerceAtLeast(actLineTop + 12.dp.toPx())

        val sentKey = "${page.id}:${st.sentenceIndex}:${sentence.hashCode()}"
        val dtSec = if (smoother.lastFrameMs > 0L) ((tickMs - smoother.lastFrameMs).coerceIn(1L, 50L) / 1000f) else 0.016f
        smoother.lastFrameMs = tickMs

        if (reduceMotion || sentKey != smoother.sentenceKey || smoother.wl.isNaN()) {
            smoother.sentenceKey = sentKey
            smoother.wl = targetWL
            smoother.wt = targetWT
            smoother.wr = targetWR
            smoother.wb = targetWB
            smoother.beaconTop = actLineTop
            smoother.beaconBot = actLineBot
        } else {
            val slideAlpha = 1f - kotlin.math.exp(-23f * dtSec)
            val lineAlpha = 1f - kotlin.math.exp(-18f * dtSec)
            val curMidY = (smoother.wt + smoother.wb) * 0.5f
            if (kotlin.math.abs(targetMidY - curMidY) > wordH * 0.9f) {
                smoother.wl = targetWL
                smoother.wt = targetWT
                smoother.wr = targetWL + (targetWR - targetWL) * 0.35f
                smoother.wb = targetWB
            } else {
                smoother.wl += (targetWL - smoother.wl) * slideAlpha
                smoother.wt += (targetWT - smoother.wt) * slideAlpha
                smoother.wr += (targetWR - smoother.wr) * slideAlpha
                smoother.wb += (targetWB - smoother.wb) * slideAlpha
            }
            smoother.beaconTop += (actLineTop - smoother.beaconTop) * lineAlpha
            smoother.beaconBot += (actLineBot - smoother.beaconBot) * lineAlpha
        }

        val padX = 3.5.dp.toPx()
        val padY = 2.dp.toPx()

        // 1. Quiet sentence backdrop wash & spoken/unspoken baseline
        for (lr in lines) {
            val l = mapX(lr.left)
            val r = mapX(lr.right).coerceAtLeast(l + 16.dp.toPx())
            val lTop = mapY(lr.top)
            val lBot = mapY(lr.bottom).coerceAtLeast(lTop + 10.dp.toPx())
            val lRad = minOf((lBot - lTop) * 0.28f, 7.dp.toPx()).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = Color(0xFF2563EB).copy(alpha = 0.055f),
                topLeft = Offset(l - padX, lTop - padY * 0.6f),
                size = androidx.compose.ui.geometry.Size((r - l) + padX * 2f, (lBot - lTop) + padY * 1.2f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(lRad),
            )
            val lineMidY = (lTop + lBot) * 0.5f
            val ly = lBot + padY
            val isSpoken = lineMidY < targetMidY - wordH * 0.85f
            val isActive = kotlin.math.abs(lineMidY - targetMidY) <= wordH * 0.85f
            when {
                isSpoken -> drawLine(
                    color = Color(0xFF2563EB).copy(alpha = 0.32f),
                    start = Offset(l, ly),
                    end = Offset(r, ly),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
                isActive -> {
                    val splitX = smoother.wl.coerceIn(l, r)
                    if (splitX > l + 1f) {
                        drawLine(
                            color = Color(0xFF2563EB).copy(alpha = 0.32f),
                            start = Offset(l, ly),
                            end = Offset(splitX, ly),
                            strokeWidth = 1.3.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    }
                    if (r > splitX + 1f) {
                        drawLine(
                            color = Color(0xFF2563EB).copy(alpha = 0.12f),
                            start = Offset(splitX, ly),
                            end = Offset(r, ly),
                            strokeWidth = 1.3.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    }
                }
                else -> drawLine(
                    color = Color(0xFF2563EB).copy(alpha = 0.12f),
                    start = Offset(l, ly),
                    end = Offset(r, ly),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }

        // 2. Clean gliding left margin caret
        val barW = 2.6.dp.toPx()
        val barX = mapX(activeLine.left) - barW - 6.dp.toPx()
        drawRoundRect(
            color = Color(0xFF2563EB).copy(alpha = if (st.isPlaying) 0.84f else 0.6f),
            topLeft = Offset(barX, smoother.beaconTop + 1f),
            size = androidx.compose.ui.geometry.Size(barW, (smoother.beaconBot - smoother.beaconTop - 2f).coerceAtLeast(8.dp.toPx())),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW * 0.5f),
        )

        // 3. Fluid gliding word highlighter pill + smooth progressive fill + crisp underline
        val pillL = smoother.wl - padX
        val pillT = smoother.wt - padY
        val pillW = ((smoother.wr - smoother.wl) + padX * 2f).coerceAtLeast(10.dp.toPx())
        val pillH = ((smoother.wb - smoother.wt) + padY * 2f).coerceAtLeast(12.dp.toPx())
        val pillRad = minOf(pillH * 0.28f, 8.dp.toPx()).coerceAtLeast(4.dp.toPx())

        drawRoundRect(
            color = Color(0xFF3B82F6).copy(alpha = if (st.isPlaying) 0.16f else 0.12f),
            topLeft = Offset(pillL, pillT),
            size = androidx.compose.ui.geometry.Size(pillW, pillH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillRad),
        )

        if (st.isPlaying && !reduceMotion && e > s) {
            val spanLen = (e - s).coerceAtLeast(1)
            val estMs = ((spanLen * 54f + 70f) / st.speed.coerceIn(0.75f, 2.0f)).coerceIn(130f, 820f)
            val rawProg = ((tickMs - st.wordStartedAtMs).coerceAtLeast(0L).toFloat() / estMs).coerceIn(0f, 1f)
            val sweepProg = 1f - (1f - rawProg) * (1f - rawProg)
            if (sweepProg > 0.02f) {
                clipRect(
                    left = pillL,
                    top = pillT,
                    right = pillL + pillW * sweepProg,
                    bottom = pillT + pillH,
                ) {
                    drawRoundRect(
                        color = Color(0xFF2563EB).copy(alpha = 0.12f),
                        topLeft = Offset(pillL, pillT),
                        size = androidx.compose.ui.geometry.Size(pillW, pillH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillRad),
                    )
                }
            }
        }

        drawRoundRect(
            color = Color(0xFF2563EB).copy(alpha = if (st.isPlaying) 0.30f else 0.20f),
            topLeft = Offset(pillL, pillT),
            size = androidx.compose.ui.geometry.Size(pillW, pillH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillRad),
            style = Stroke(width = 1.dp.toPx()),
        )

        val ulY = pillT + pillH + 0.6.dp.toPx()
        drawLine(
            color = Color(0xFF2563EB).copy(alpha = if (st.isPlaying) 0.92f else 0.68f),
            start = Offset(smoother.wl, ulY),
            end = Offset(smoother.wr, ulY),
            strokeWidth = 2.2.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}


