package com.pronotes.app.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pronotes.app.data.Folder
import com.pronotes.app.data.LibraryShelfTheme
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.Repository
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.ProFontVoice
import com.pronotes.app.ui.tactilePressScale
import kotlin.math.roundToInt

@Immutable
data class ShelfSectionGroup(
    val categoryName: String,
    val subtitle: String,
    val accentColor: Color,
    val books: List<NotebookMeta>,
)

@Immutable
data class ReadingPdfStats(
    val totalPdfBooks: Int,
    val inProgressCount: Int,
    val completedCount: Int,
    val pagesRead: Int,
    val totalPages: Int,
) {
    val overallPercent: Int
        get() = if (totalPages <= 0) 0 else ((pagesRead.toFloat() / totalPages.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
}

/**
 * Pure, unit-testable engine for:
 *  - Filtering Reading Mode strictly to imported PDFs (ignoring regular handwritten/blank notes)
 *  - Computing PDF-only reading statistics
 *  - Grouping PDFs & Library notebooks into rich Bookshelf sections & categories
 */
object ShelfCategorizer {
    val PRESET_CATEGORIES = listOf(
        "Study & Textbooks",
        "Research & Papers",
        "Literature & Fiction",
        "Reference & Guides",
        "Work & Projects",
        "Favorites",
    )

    /** Reading Mode strictly includes ONLY live imported PDF documents, ignoring regular notes & whiteboards. */
    fun filterReadingPdfsOnly(notebooks: List<NotebookMeta>): List<NotebookMeta> =
        notebooks
            .filter { it.deletedAt == null && it.fromPdf }
            .sortedByDescending { it.opened }

    /** Computes Reading Mode progress stats exclusively across imported PDFs. */
    fun computeReadingStats(
        pdfBooks: List<NotebookMeta>,
        savedPageOf: (String) -> Int,
    ): ReadingPdfStats {
        var inProgress = 0
        var completed = 0
        var pagesRead = 0
        var totalPages = 0
        for (book in pdfBooks) {
            val total = book.pageCount.coerceAtLeast(1)
            val saved = savedPageOf(book.id).coerceIn(0, total - 1)
            totalPages += total
            if (saved > 0 || total == 1 && book.opened > book.created) {
                val read = (saved + 1).coerceAtMost(total)
                pagesRead += read
                if (read >= total && total > 1) completed++ else inProgress++
            }
        }
        return ReadingPdfStats(
            totalPdfBooks = pdfBooks.size,
            inProgressCount = inProgress,
            completedCount = completed,
            pagesRead = pagesRead,
            totalPages = totalPages,
        )
    }

    /** Infers an editorial bookshelf category when the user has not assigned a manual [NotebookMeta.shelfCategory]. */
    fun resolveCategoryForPdf(book: NotebookMeta, savedPage: Int): String {
        val explicit = book.shelfCategory.trim()
        if (explicit.isNotEmpty()) return explicit
        val total = book.pageCount.coerceAtLeast(1)
        if (total > 1 && savedPage + 1 >= total) return "Completed Reads"
        val hay = (book.title + " " + book.tags.joinToString(" ")).lowercase()
        return when {
            listOf("lecture", "chapter", "textbook", "exam", "math", "physics", "chem", "bio", "course", "study", "notes", "syllabus").any { it in hay } ->
                "Study & Textbooks"
            listOf("paper", "journal", "thesis", "ieee", "arxiv", "research", "report", "whitepaper").any { it in hay } ->
                "Research & Papers"
            listOf("novel", "story", "fiction", "book", "poems", "classic", "tale", "adventures").any { it in hay } ->
                "Literature & Fiction"
            listOf("guide", "manual", "handbook", "reference", "docs", "cheat", "spec").any { it in hay } ->
                "Reference & Guides"
            savedPage > 0 -> "Currently Reading"
            else -> "General Reading"
        }
    }

    fun resolveCategoryForLibraryNote(note: NotebookMeta): String {
        val explicit = note.shelfCategory.trim()
        if (explicit.isNotEmpty()) return explicit
        return when {
            note.fromPdf -> "PDF Books & Docs"
            note.isWhiteboard -> "Infinite Whiteboards"
            note.favorite -> "Pinned Favorites"
            note.tags.isNotEmpty() -> note.tags.first().replaceFirstChar { it.uppercase() }
            else -> "Studio Notebooks"
        }
    }

    fun groupPdfsForReadingShelves(
        pdfBooks: List<NotebookMeta>,
        savedPageOf: (String) -> Int,
    ): List<ShelfSectionGroup> {
        if (pdfBooks.isEmpty()) return emptyList()
        val grouped = linkedMapOf<String, MutableList<NotebookMeta>>()
        // Prioritize "Currently Reading" shelf if any PDF is actively in-progress and lacks explicit custom override
        val inProgress = pdfBooks.filter { b ->
            val p = savedPageOf(b.id)
            p > 0 && p + 1 < b.pageCount.coerceAtLeast(1)
        }
        val inProgressIds = inProgress.map { it.id }.toSet()
        if (inProgress.isNotEmpty()) {
            grouped["Currently Reading"] = inProgress.toMutableList()
        }
        for (book in pdfBooks) {
            if (book.id in inProgressIds && book.shelfCategory.isBlank()) continue
            val cat = resolveCategoryForPdf(book, savedPageOf(book.id))
            grouped.getOrPut(cat) { mutableListOf() }.add(book)
        }
        return grouped.entries.map { (name, list) ->
            ShelfSectionGroup(
                categoryName = name,
                subtitle = if (list.size == 1) "01 VOLUME" else "${list.size.toString().padStart(2, '0')} VOLUMES",
                accentColor = shelfAccentForCategory(name),
                books = list,
            )
        }
    }

    fun groupLibraryForShelves(notes: List<NotebookMeta>): List<ShelfSectionGroup> {
        if (notes.isEmpty()) return emptyList()
        val grouped = linkedMapOf<String, MutableList<NotebookMeta>>()
        for (n in notes) {
            val cat = resolveCategoryForLibraryNote(n)
            grouped.getOrPut(cat) { mutableListOf() }.add(n)
        }
        return grouped.entries.map { (name, list) ->
            ShelfSectionGroup(
                categoryName = name,
                subtitle = if (list.size == 1) "01 ITEM" else "${list.size.toString().padStart(2, '0')} ITEMS",
                accentColor = shelfAccentForCategory(name),
                books = list,
            )
        }
    }

    fun shelfAccentForCategory(name: String): Color = when (name) {
        "Currently Reading" -> Color(0xFFFF7A18)
        "Study & Textbooks" -> Color(0xFF3B82F6)
        "Research & Papers" -> Color(0xFF8B5CF6)
        "Literature & Fiction" -> Color(0xFFEC4899)
        "Reference & Guides" -> Color(0xFF10B981)
        "Completed Reads" -> Color(0xFF22C55E)
        "PDF Books & Docs" -> Color(0xFFEF4444)
        "Infinite Whiteboards" -> Color(0xFF06B6D4)
        "Pinned Favorites", "Favorites" -> Color(0xFFF59E0B)
        else -> Color(0xFFD97706)
    }
}

@Immutable
private data class ShelfMaterialPalette(
    val cabinetBackTop: Color,
    val cabinetBackBottom: Color,
    val sideFrameColor: Color,
    val plankTop: Color,
    val plankFrontTop: Color,
    val plankFrontBottom: Color,
    val plankGrain: Color,
    val plaqueBg: Color,
    val plaqueBorder: Color,
    val plaqueText: Color,
    val countText: Color,
    val bookLabelColor: Color,
    val bookSubColor: Color,
)

private fun paletteForShelfTheme(theme: LibraryShelfTheme): ShelfMaterialPalette = when (theme) {
    LibraryShelfTheme.WARM_OAK_SHELF -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFF2D1E14),
        cabinetBackBottom = Color(0xFF1F140D),
        sideFrameColor = Color(0xFF5C3A21),
        plankTop = Color(0xFFC99153),
        plankFrontTop = Color(0xFFA66E38),
        plankFrontBottom = Color(0xFF6B411C),
        plankGrain = Color(0xFF4A2B11).copy(alpha = 0.28f),
        plaqueBg = Color(0xFF2A1B10),
        plaqueBorder = Color(0xFFD8A85B),
        plaqueText = Color(0xFFFFF3DC),
        countText = Color(0xFFE7C284),
        bookLabelColor = Color(0xFFFFF5E4),
        bookSubColor = Color(0xFFD8B892),
    )
    LibraryShelfTheme.MAHOGANY_STUDY -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFF1C0E0C),
        cabinetBackBottom = Color(0xFF120807),
        sideFrameColor = Color(0xFF471F1A),
        plankTop = Color(0xFF7B3429),
        plankFrontTop = Color(0xFF5D231B),
        plankFrontBottom = Color(0xFF33110D),
        plankGrain = Color(0xFF1E0806).copy(alpha = 0.36f),
        plaqueBg = Color(0xFF230F0D),
        plaqueBorder = Color(0xFFD4AF37),
        plaqueText = Color(0xFFFDF0D5),
        countText = Color(0xFFD4AF37),
        bookLabelColor = Color(0xFFFDECE3),
        bookSubColor = Color(0xFFCDA89E),
    )
    LibraryShelfTheme.NORDIC_BIRCH -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFFF5EFE5),
        cabinetBackBottom = Color(0xFFEBE2D3),
        sideFrameColor = Color(0xFFD7C6AE),
        plankTop = Color(0xFFE8D8C0),
        plankFrontTop = Color(0xFFD7C1A2),
        plankFrontBottom = Color(0xFFBBA17F),
        plankGrain = Color(0xFF8C7250).copy(alpha = 0.20f),
        plaqueBg = Color(0xFFFFFFFF),
        plaqueBorder = Color(0xFFCBB698),
        plaqueText = Color(0xFF292524),
        countText = Color(0xFF78716C),
        bookLabelColor = Color(0xFF1C1917),
        bookSubColor = Color(0xFF57534E),
    )
    LibraryShelfTheme.MIDNIGHT_LIBRARY, LibraryShelfTheme.GALLERY_GRID -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFF0E1320),
        cabinetBackBottom = Color(0xFF080B14),
        sideFrameColor = Color(0xFF1F2A40),
        plankTop = Color(0xFF334155),
        plankFrontTop = Color(0xFF1E293B),
        plankFrontBottom = Color(0xFF0F172A),
        plankGrain = Color(0xFF94A3B8).copy(alpha = 0.14f),
        plaqueBg = Color(0xFF111827),
        plaqueBorder = Color(0xFF60A5FA).copy(alpha = 0.55f),
        plaqueText = Color(0xFFF1F5F9),
        countText = Color(0xFF93C5FD),
        bookLabelColor = Color(0xFFF8FAFC),
        bookSubColor = Color(0xFF94A3B8),
    )
}

/**
 * Renders a tactile bookshelf cabinet section with:
 *  - Engraved Serif + Monospace category plaque
 *  - Horizontal row of books standing directly on a 3D shaded wood/slate plank with grain & drop-shadows
 *  - Optional tiny hidden shelf owl charm on the first shelf (3-tap Easter Egg!)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BookshelfCabinetSection(
    section: ShelfSectionGroup,
    theme: LibraryShelfTheme,
    repo: Repository,
    savedPageOf: ((String) -> Int)? = null,
    showShelfCharm: Boolean = false,
    onShelfCharmEasterEgg: (() -> Unit)? = null,
    onOpenBook: (NotebookMeta) -> Unit,
    onLongPressBook: (NotebookMeta) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = remember(theme) { paletteForShelfTheme(theme) }
    var charmTaps by remember { mutableIntStateOf(0) }
    val cabinetShape = RoundedCornerShape(24.dp)

    Surface(
        shape = cabinetShape,
        color = palette.cabinetBackTop,
        border = BorderStroke(2.dp, palette.sideFrameColor),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(palette.cabinetBackTop, palette.cabinetBackBottom))),
        ) {
            // Engraved Category Plaque Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.plaqueBg)
                        .border(1.dp, palette.plaqueBorder.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(section.accentColor),
                    )
                    Text(
                        text = section.categoryName,
                        style = ProFontVoice.shelfPlaque(),
                        color = palette.plaqueText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = section.subtitle,
                        style = ProFontVoice.microMeta(),
                        color = palette.countText,
                    )
                    if (showShelfCharm && onShelfCharmEasterEgg != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.plaqueBg.copy(alpha = 0.75f))
                                .border(0.8.dp, palette.plaqueBorder.copy(alpha = 0.40f), CircleShape)
                                .clickable {
                                    charmTaps++
                                    if (charmTaps >= 3) {
                                        charmTaps = 0
                                        onShelfCharmEasterEgg()
                                    }
                                }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("🦉", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Standing books resting flush on the shelf surface
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(section.books, key = { "${section.categoryName}-${it.id}" }) { book ->
                    val savedPage = savedPageOf?.invoke(book.id) ?: 0
                    val total = book.pageCount.coerceAtLeast(1)
                    val frac = if (savedPageOf != null && savedPage > 0) {
                        ((savedPage + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val src = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .width(114.dp)
                            .tactilePressScale(src, pressedScale = 0.955f)
                            .combinedClickable(
                                interactionSource = src,
                                indication = null,
                                onClick = { onOpenBook(book) },
                                onLongClick = { onLongPressBook(book) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Standing hardcover / PDF volume with spine shadow & shelf contact
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.71f)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 6.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.55f),
                                    spotColor = Color.Black.copy(alpha = 0.55f),
                                )
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 6.dp))
                                .border(
                                    width = 0.9.dp,
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 6.dp),
                                ),
                        ) {
                            CoverArt(
                                spec = book.coverSpec,
                                title = book.title,
                                noteDir = repo.noteDirPath(book.id),
                                cacheKey = book.modified,
                                modifier = Modifier.fillMaxSize(),
                            )
                            // Tactile left book-spine binding groove highlight
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(9.dp)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.34f),
                                                Color.White.copy(alpha = 0.16f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                            // PDF ribbon badge
                            if (book.fromPdf) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xD911131A))
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "PDF",
                                        style = ProFontVoice.microMeta().copy(fontSize = 8.5.sp),
                                        color = Color.White,
                                    )
                                }
                            }
                            if (book.favorite) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "Favorite",
                                    tint = Color(0xFFF6C945),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .size(14.dp),
                                )
                            }
                            // Reading progress bar tucked along bottom spine edge
                            if (frac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .background(if (frac >= 0.99f) Color(0xFF22C55E) else section.accentColor),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Realistic 3D Wooden / Slate Shelf Plank with top bevel, wood grain, and underside cast shadow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Top horizontal shelf ledge where books sit
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(palette.plankTop, palette.plankFrontTop),
                            startY = 0f,
                            endY = h * 0.42f,
                        ),
                        size = androidx.compose.ui.geometry.Size(w, h * 0.42f),
                    )
                    // Front vertical thickness lip of the plank
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(palette.plankFrontTop, palette.plankFrontBottom),
                            startY = h * 0.42f,
                            endY = h,
                        ),
                        topLeft = Offset(0f, h * 0.42f),
                        size = androidx.compose.ui.geometry.Size(w, h * 0.58f),
                    )
                    // Subtle top specular bevel line
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(0f, h * 0.42f),
                        end = Offset(w, h * 0.42f),
                        strokeWidth = 1.2f,
                    )
                    // Subtle wood grain striations
                    for (g in 1..4) {
                        val y = h * (0.48f + g * 0.11f)
                        drawLine(
                            color = palette.plankGrain,
                            start = Offset(w * (0.04f * g), y),
                            end = Offset(w * (1f - 0.03f * g), y),
                            strokeWidth = 1.1f,
                        )
                    }
                }
            }

            // Book title & page meta strip cleanly below the shelf plank for scannability
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(section.books, key = { "lbl-${section.categoryName}-${it.id}" }) { book ->
                    val savedPage = savedPageOf?.invoke(book.id) ?: 0
                    val total = book.pageCount.coerceAtLeast(1)
                    val pct = if (savedPageOf != null && savedPage > 0) {
                        (((savedPage + 1).toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(1, 100)
                    } else 0
                    Column(
                        modifier = Modifier
                            .width(114.dp)
                            .clickable { onOpenBook(book) },
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = book.title.ifBlank { "Untitled" },
                            style = ProFontVoice.bookTitle().copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                            color = palette.bookLabelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                savedPageOf != null && savedPage > 0 -> "P.${savedPage + 1}/$total · $pct%"
                                book.fromPdf -> "${total.toString().padStart(2, '0')} PAGES"
                                else -> if (total == 1) "01 PAGE" else "${total.toString().padStart(2, '0')} PAGES"
                            },
                            style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                            color = palette.bookSubColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact wooden shelf tray for Library folders when browsing the Library in a Bookshelf theme.
 */
@Composable
internal fun BookshelfFolderRow(
    folders: List<Entry.F>,
    theme: LibraryShelfTheme,
    onOpenFolder: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (folders.isEmpty()) return
    val palette = remember(theme) { paletteForShelfTheme(theme) }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.cabinetBackTop,
        border = BorderStroke(1.5.dp, palette.sideFrameColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = palette.plaqueBorder, modifier = Modifier.size(16.dp))
                Text(
                    text = "Collections & Folders",
                    style = ProFontVoice.shelfPlaque(),
                    color = palette.plaqueText,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${folders.size.toString().padStart(2, '0')} FOLDERS",
                    style = ProFontVoice.microMeta(),
                    color = palette.countText,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                folders.forEach { entry ->
                    val folderColor = Color(entry.folder.color)
                    val src = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .tactilePressScale(src, pressedScale = 0.95f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.plaqueBg)
                            .border(1.1.dp, folderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .clickable(interactionSource = src, indication = null) { onOpenFolder(entry.folder) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(folderColor),
                        )
                        Column {
                            Text(
                                text = entry.folder.name,
                                style = ProFontVoice.actionLabel().copy(fontSize = 12.5.sp),
                                color = palette.plaqueText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${entry.count} items",
                                style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                                color = palette.countText,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog allowing users to assign any book or notebook to a Bookshelf Category section (preset or custom).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssignShelfCategoryDialog(
    bookTitle: String,
    currentCategory: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var selected by remember(currentCategory) { mutableStateOf(currentCategory) }
    var custom by remember { mutableStateOf("") }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Category, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                Text("Assign Shelf Section", style = ProFontVoice.sectionEditorial())
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Choose a bookshelf category for \"$bookTitle\":",
                    style = ProFontVoice.bodyClean(),
                    color = scheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (listOf("Auto") + ShelfCategorizer.PRESET_CATEGORIES).forEach { cat ->
                        val catValue = if (cat == "Auto") "" else cat
                        val active = selected.equals(catValue, ignoreCase = true) && custom.isBlank()
                        val accent = if (cat == "Auto") scheme.primary else ShelfCategorizer.shelfAccentForCategory(cat)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) accent else scheme.surfaceContainerHigh)
                                .border(1.dp, if (active) accent else scheme.outlineVariant.copy(alpha = 0.45f), CircleShape)
                                .clickable {
                                    selected = catValue
                                    custom = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = cat,
                                style = ProFontVoice.actionLabel().copy(fontSize = 12.sp),
                                color = if (active) Color.White else scheme.onSurface,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it.take(30) },
                    label = { Text("Or create a custom shelf section") },
                    placeholder = { Text("e.g., Philosophy, Architecture") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = { onSave(custom.trim().ifBlank { selected }) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = Color.White),
            ) {
                Text("Place on Shelf", style = ProFontVoice.actionLabel(), color = Color.White)
            }
        },
    )
}
