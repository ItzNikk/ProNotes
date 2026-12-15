package com.pronotes.app.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pronotes.app.R
import com.pronotes.app.data.Folder
import com.pronotes.app.data.LibraryShelfTheme
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.Repository
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.ProFontVoice
import com.pronotes.app.ui.tactilePressScale
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

private val ShelfBackBoardShape = RoundedCornerShape(topStart = 4.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 6.dp)
private val ShelfPageBlockShape = RoundedCornerShape(topStart = 3.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 4.dp)
private val ShelfFrontCoverShape = RoundedCornerShape(topStart = 5.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 4.dp)
private val ShelfBookFootprintBrush = Brush.radialGradient(colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent))
private val ShelfSpineCreaseBrush = Brush.horizontalGradient(
    listOf(Color.Black.copy(alpha = 0.44f), Color.White.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.16f), Color.Transparent),
)
private val ShelfBookBottomShadowBrush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.36f)))

/**
 * User-created custom bookshelf category persisted in AppSettings (`customShelfCategoriesJson`).
 */
@Serializable
@Immutable
data class CustomShelfCategory(
    val name: String,
    val accentArgb: Long = 0xFFD97706L,
)

/**
 * Pure, unit-testable codec for persisting user-created bookshelf categories.
 */
object ShelfCategoryCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val ACCENT_SWATCHES: List<Long> = listOf(
        0xFFD97706L, // Warm Brass
        0xFF3B82F6L, // Royal Sapphire
        0xFF10B981L, // Emerald Felt
        0xFFEC4899L, // Rose Velvet
        0xFF8B5CF6L, // Violet Plum
        0xFFEF4444L, // Crimson Leather
        0xFF06B6D4L, // Deep Teal
        0xFFF59E0BL, // Honey Amber
    )

    fun decode(raw: String): List<CustomShelfCategory> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<CustomShelfCategory>>(raw)
                .mapNotNull { item ->
                    val cleaned = item.name.trim().take(28)
                    if (cleaned.isEmpty()) null else item.copy(name = cleaned)
                }
                .distinctBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun encode(list: List<CustomShelfCategory>): String {
        val cleaned = list.mapNotNull { item ->
            val n = item.name.trim().take(28)
            if (n.isEmpty()) null else item.copy(name = n)
        }.distinctBy { it.name.lowercase() }
        return if (cleaned.isEmpty()) "" else runCatching { json.encodeToString(cleaned) }.getOrDefault("")
    }

    fun addCategory(raw: String, name: String, accentArgb: Long = ACCENT_SWATCHES.first()): String {
        val cleaned = name.trim().take(28)
        if (cleaned.isEmpty()) return raw
        val existing = decode(raw).toMutableList()
        val idx = existing.indexOfFirst { it.name.equals(cleaned, ignoreCase = true) }
        if (idx >= 0) {
            existing[idx] = existing[idx].copy(name = cleaned, accentArgb = accentArgb)
        } else {
            existing.add(CustomShelfCategory(name = cleaned, accentArgb = accentArgb))
        }
        return encode(existing)
    }

    fun removeCategory(raw: String, name: String): String {
        val existing = decode(raw).filterNot { it.name.equals(name.trim(), ignoreCase = true) }
        return encode(existing)
    }

    fun renameCategory(raw: String, oldName: String, newName: String, accentArgb: Long): String {
        val cleanedNew = newName.trim().take(28)
        if (cleanedNew.isEmpty()) return raw
        val existing = decode(raw).toMutableList()
        val oldIdx = existing.indexOfFirst { it.name.equals(oldName.trim(), ignoreCase = true) }
        if (oldIdx < 0) return addCategory(raw, cleanedNew, accentArgb)
        val duplicateIdx = existing.indexOfFirst {
            it.name.equals(cleanedNew, ignoreCase = true) && !it.name.equals(oldName.trim(), ignoreCase = true)
        }
        if (duplicateIdx >= 0) {
            existing[duplicateIdx] = existing[duplicateIdx].copy(name = cleanedNew, accentArgb = accentArgb)
            existing.removeAt(oldIdx)
        } else {
            existing[oldIdx] = existing[oldIdx].copy(name = cleanedNew, accentArgb = accentArgb)
        }
        return encode(existing)
    }

    fun moveCategory(raw: String, name: String, delta: Int): String {
        if (delta == 0) return raw
        val existing = decode(raw).toMutableList()
        val idx = existing.indexOfFirst { it.name.equals(name.trim(), ignoreCase = true) }
        if (idx < 0) return raw
        val target = (idx + delta).coerceIn(0, existing.lastIndex)
        if (target == idx) return raw
        val item = existing.removeAt(idx)
        existing.add(target, item)
        return encode(existing)
    }
}

@Immutable
data class ShelfSectionGroup(
    val categoryName: String,
    val subtitle: String,
    val accentColor: Color,
    val books: List<NotebookMeta>,
    val isCustom: Boolean = false,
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
 *  - Grouping PDFs & Library notebooks into rich Bookshelf sections & custom categories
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
        customCategories: List<CustomShelfCategory> = emptyList(),
        savedPageOf: (String) -> Int,
    ): List<ShelfSectionGroup> {
        if (pdfBooks.isEmpty() && customCategories.isEmpty()) return emptyList()
        val customLookup = customCategories.associateBy { it.name.lowercase() }
        val grouped = linkedMapOf<String, MutableList<NotebookMeta>>()

        // Prioritize "Currently Reading" shelf for in-progress PDFs that do not have an explicit shelf override
        val inProgress = pdfBooks.filter { b ->
            val p = savedPageOf(b.id)
            b.shelfCategory.isBlank() && p > 0 && p + 1 < b.pageCount.coerceAtLeast(1)
        }
        val inProgressIds = inProgress.map { it.id }.toSet()
        if (inProgress.isNotEmpty()) {
            grouped["Currently Reading"] = inProgress.toMutableList()
        }
        for (book in pdfBooks) {
            if (book.id in inProgressIds && book.shelfCategory.isBlank()) continue
            val rawCat = resolveCategoryForPdf(book, savedPageOf(book.id))
            val canonical = customLookup[rawCat.lowercase()]?.name ?: rawCat
            val bucket = grouped.getOrPut(canonical) { mutableListOf() }
            if (bucket.none { it.id == book.id }) {
                bucket.add(book)
            }
        }
        // Ensure every user-created custom shelf category exists as a physical shelf even when empty
        for (custom in customCategories) {
            if (grouped.keys.none { it.equals(custom.name, ignoreCase = true) }) {
                grouped[custom.name] = mutableListOf()
            }
        }
        return grouped.entries.map { (name, list) ->
            val customMatch = customLookup[name.lowercase()]
            val sub = when (list.size) {
                0 -> "EMPTY SHELF"
                1 -> "01 VOLUME"
                else -> "${list.size.toString().padStart(2, '0')} VOLUMES"
            }
            ShelfSectionGroup(
                categoryName = name,
                subtitle = sub,
                accentColor = customMatch?.let { Color(it.accentArgb) } ?: shelfAccentForCategory(name, customCategories),
                books = list,
                isCustom = customMatch != null,
            )
        }
    }

    fun groupLibraryForShelves(
        notes: List<NotebookMeta>,
        customCategories: List<CustomShelfCategory> = emptyList(),
    ): List<ShelfSectionGroup> {
        if (notes.isEmpty() && customCategories.isEmpty()) return emptyList()
        val customLookup = customCategories.associateBy { it.name.lowercase() }
        val grouped = linkedMapOf<String, MutableList<NotebookMeta>>()
        for (n in notes) {
            val rawCat = resolveCategoryForLibraryNote(n)
            val canonical = customLookup[rawCat.lowercase()]?.name ?: rawCat
            grouped.getOrPut(canonical) { mutableListOf() }.add(n)
        }
        for (custom in customCategories) {
            if (grouped.keys.none { it.equals(custom.name, ignoreCase = true) }) {
                grouped[custom.name] = mutableListOf()
            }
        }
        return grouped.entries.map { (name, list) ->
            val customMatch = customLookup[name.lowercase()]
            val sub = when (list.size) {
                0 -> "EMPTY SHELF"
                1 -> "01 ITEM"
                else -> "${list.size.toString().padStart(2, '0')} ITEMS"
            }
            ShelfSectionGroup(
                categoryName = name,
                subtitle = sub,
                accentColor = customMatch?.let { Color(it.accentArgb) } ?: shelfAccentForCategory(name, customCategories),
                books = list,
                isCustom = customMatch != null,
            )
        }
    }

    fun shelfAccentForCategory(
        name: String,
        customCategories: List<CustomShelfCategory> = emptyList(),
    ): Color {
        customCategories.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let {
            return Color(it.accentArgb)
        }
        return when (name) {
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
}

@Immutable
internal data class ShelfMaterialPalette(
    val cabinetBackTop: Color,
    val cabinetBackBottom: Color,
    val panelGroove: Color,
    val sconceLight: Color,
    val pilasterOuter: Color,
    val pilasterInner: Color,
    val corniceTop: Color,
    val corniceBottom: Color,
    val plankDeckBack: Color,
    val plankDeckFront: Color,
    val plankFasciaTop: Color,
    val plankFasciaBottom: Color,
    val plankGrain: Color,
    val corbelColor: Color,
    val brassPin: Color,
    val plaqueBg: Color,
    val plaqueBorder: Color,
    val plaqueText: Color,
    val countText: Color,
    val bookLabelColor: Color,
    val bookSubColor: Color,
    val pageStackColor: Color,
    val isLightWood: Boolean,
)

internal fun paletteForShelfTheme(theme: LibraryShelfTheme): ShelfMaterialPalette = when (theme) {
    LibraryShelfTheme.WARM_OAK_SHELF -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFF2B1C12),
        cabinetBackBottom = Color(0xFF19100A),
        panelGroove = Color(0xFF0E0804).copy(alpha = 0.42f),
        sconceLight = Color(0xFFFFD599).copy(alpha = 0.16f),
        pilasterOuter = Color(0xFF7B4F2A),
        pilasterInner = Color(0xFF472A13),
        corniceTop = Color(0xFF6B4323),
        corniceBottom = Color(0xFF3A2210),
        plankDeckBack = Color(0xFF8A5A2B),
        plankDeckFront = Color(0xFFD6A063),
        plankFasciaTop = Color(0xFFB57B3F),
        plankFasciaBottom = Color(0xFF6B411C),
        plankGrain = Color(0xFF42240C).copy(alpha = 0.30f),
        corbelColor = Color(0xFF533015),
        brassPin = Color(0xFFE9C46A),
        plaqueBg = Color(0xFF23150B),
        plaqueBorder = Color(0xFFDCA859),
        plaqueText = Color(0xFFFFF4DF),
        countText = Color(0xFFE7C284),
        bookLabelColor = Color(0xFFFFF5E4),
        bookSubColor = Color(0xFFD8B892),
        pageStackColor = Color(0xFFF3E7D2),
        isLightWood = false,
    )
    LibraryShelfTheme.MAHOGANY_STUDY -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFF1A0D0C),
        cabinetBackBottom = Color(0xFF0E0605),
        panelGroove = Color(0xFF060202).copy(alpha = 0.55f),
        sconceLight = Color(0xFFFFC982).copy(alpha = 0.14f),
        pilasterOuter = Color(0xFF5C261F),
        pilasterInner = Color(0xFF30110D),
        corniceTop = Color(0xFF4E1E18),
        corniceBottom = Color(0xFF260D0A),
        plankDeckBack = Color(0xFF4F1D17),
        plankDeckFront = Color(0xFF8E3C2F),
        plankFasciaTop = Color(0xFF6B281E),
        plankFasciaBottom = Color(0xFF33110D),
        plankGrain = Color(0xFF1E0806).copy(alpha = 0.38f),
        corbelColor = Color(0xFF3A130E),
        brassPin = Color(0xFFD4AF37),
        plaqueBg = Color(0xFF1F0C0A),
        plaqueBorder = Color(0xFFD4AF37),
        plaqueText = Color(0xFFFDF0D5),
        countText = Color(0xFFD4AF37),
        bookLabelColor = Color(0xFFFDECE3),
        bookSubColor = Color(0xFFCDA89E),
        pageStackColor = Color(0xFFF0E2CC),
        isLightWood = false,
    )
    LibraryShelfTheme.NORDIC_BIRCH -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFFF3ECE0),
        cabinetBackBottom = Color(0xFFE4D8C5),
        panelGroove = Color(0xFFBBA98F).copy(alpha = 0.32f),
        sconceLight = Color(0xFFFFFFFF).copy(alpha = 0.45f),
        pilasterOuter = Color(0xFFE4D3BA),
        pilasterInner = Color(0xFFC7B192),
        corniceTop = Color(0xFFEFE3D1),
        corniceBottom = Color(0xFFD3C0A5),
        plankDeckBack = Color(0xFFCBB597),
        plankDeckFront = Color(0xFFF2E5D0),
        plankFasciaTop = Color(0xFFDCC7A8),
        plankFasciaBottom = Color(0xFFB59B78),
        plankGrain = Color(0xFF8C7250).copy(alpha = 0.22f),
        corbelColor = Color(0xFFBDA686),
        brassPin = Color(0xFF9C7A4C),
        plaqueBg = Color(0xFFFFFCF7),
        plaqueBorder = Color(0xFFC4AD8D),
        plaqueText = Color(0xFF292524),
        countText = Color(0xFF6E655E),
        bookLabelColor = Color(0xFF1C1917),
        bookSubColor = Color(0xFF57534E),
        pageStackColor = Color(0xFFFFFBF2),
        isLightWood = true,
    )
    LibraryShelfTheme.MIDNIGHT_LIBRARY, LibraryShelfTheme.GALLERY_GRID -> ShelfMaterialPalette(
        cabinetBackTop = Color(0xFF0E1422),
        cabinetBackBottom = Color(0xFF070A12),
        panelGroove = Color(0xFF020408).copy(alpha = 0.52f),
        sconceLight = Color(0xFF93C5FD).copy(alpha = 0.13f),
        pilasterOuter = Color(0xFF26344E),
        pilasterInner = Color(0xFF131B2C),
        corniceTop = Color(0xFF1F2B42),
        corniceBottom = Color(0xFF0F1626),
        plankDeckBack = Color(0xFF1D283A),
        plankDeckFront = Color(0xFF42546E),
        plankFasciaTop = Color(0xFF28364C),
        plankFasciaBottom = Color(0xFF0F172A),
        plankGrain = Color(0xFF94A3B8).copy(alpha = 0.16f),
        corbelColor = Color(0xFF162033),
        brassPin = Color(0xFF60A5FA),
        plaqueBg = Color(0xFF0F172A),
        plaqueBorder = Color(0xFF60A5FA).copy(alpha = 0.60f),
        plaqueText = Color(0xFFF1F5F9),
        countText = Color(0xFF93C5FD),
        bookLabelColor = Color(0xFFF8FAFC),
        bookSubColor = Color(0xFF94A3B8),
        pageStackColor = Color(0xFFE2E8F0),
        isLightWood = false,
    )
}

internal fun shelfWoodColorFilter(theme: LibraryShelfTheme): ColorFilter? = when (theme) {
    LibraryShelfTheme.WARM_OAK_SHELF -> null
    LibraryShelfTheme.MAHOGANY_STUDY -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.76f, 0f, 0f, 0f, 18f,
                0f, 0.36f, 0f, 0f, 0f,
                0f, 0f, 0.32f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    LibraryShelfTheme.NORDIC_BIRCH -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.05f, 0f, 0f, 0f, 44f,
                0f, 1.05f, 0f, 0f, 42f,
                0f, 0f, 1.02f, 0f, 38f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    LibraryShelfTheme.MIDNIGHT_LIBRARY, LibraryShelfTheme.GALLERY_GRID -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.30f, 0f, 0f, 0f, 6f,
                0f, 0.36f, 0f, 0f, 10f,
                0f, 0f, 0.56f, 0f, 22f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

/**
 * Horizontal rail of miniature 3D physical shelf-cubby objects for browsing categories,
 * plus a "Manage" categories pill and "+ New Shelf" wooden shelf object.
 */
@Composable
internal fun BookshelfCategoryRail(
    sections: List<ShelfSectionGroup>,
    totalCount: Int,
    activeCategory: String,
    theme: LibraryShelfTheme,
    onSelectCategory: (String) -> Unit,
    onCreateCategory: () -> Unit,
    onManageCategories: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = remember(theme) { paletteForShelfTheme(theme) }
    val scroll = rememberScrollState()
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "SHELF CATEGORIES",
                style = ProFontVoice.microMeta(),
                color = scheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onManageCategories != null) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(scheme.primary.copy(alpha = 0.12f))
                            .border(0.9.dp, scheme.primary.copy(alpha = 0.36f), CircleShape)
                            .clickable(onClick = onManageCategories)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Manage shelves and categories",
                            tint = scheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Manage",
                            style = ProFontVoice.microMeta().copy(fontSize = 10.sp),
                            color = scheme.primary,
                        )
                    }
                }
                Text(
                    text = "${sections.size.toString().padStart(2, '0')} SHELVES",
                    style = ProFontVoice.microMeta(),
                    color = scheme.onSurfaceVariant.copy(alpha = 0.80f),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // "All Shelves" miniature bookcase object
            MiniShelfCubbyObject(
                title = "All Shelves",
                count = totalCount,
                accentColor = MaterialTheme.colorScheme.primary,
                selected = activeCategory == "All",
                theme = theme,
                palette = palette,
                bookSeed = 7,
                onClick = { onSelectCategory("All") },
            )

            // Every built-in & custom category as an actual miniature physical shelf object
            sections.forEachIndexed { idx, sec ->
                MiniShelfCubbyObject(
                    title = sec.categoryName,
                    count = sec.books.size,
                    accentColor = sec.accentColor,
                    selected = activeCategory == sec.categoryName,
                    theme = theme,
                    palette = palette,
                    bookSeed = idx + 1,
                    onClick = { onSelectCategory(sec.categoryName) },
                )
            }

            // "+ New Shelf" carpentry shelf-object CTA to build a brand-new custom category
            CreateNewShelfCubbyObject(
                palette = palette,
                onClick = onCreateCategory,
            )
        }
    }
}

@Composable
internal fun MiniShelfCubbyObject(
    title: String,
    count: Int,
    accentColor: Color,
    selected: Boolean,
    theme: LibraryShelfTheme = LibraryShelfTheme.WARM_OAK_SHELF,
    palette: ShelfMaterialPalette,
    bookSeed: Int = 1,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(14.dp)
    val frameBorder = if (selected) accentColor else palette.pilasterOuter.copy(alpha = 0.88f)
    val woodTint = remember(theme) { shelfWoodColorFilter(theme) }

    Box(
        modifier = modifier
            .width(124.dp)
            .height(84.dp)
            .tactilePressScale(src, pressedScale = 0.94f)
            .shadow(
                elevation = if (selected) 8.dp else 3.dp,
                shape = shape,
                ambientColor = if (selected) accentColor.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.36f),
                spotColor = if (selected) accentColor.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.36f),
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.cabinetBackTop, palette.cabinetBackBottom)))
            .border(width = if (selected) 2.1.dp else 1.3.dp, color = frameBorder, shape = shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Image(
            painter = painterResource(R.drawable.bookshelf_real_wood),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = woodTint,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(palette.cabinetBackBottom.copy(alpha = if (palette.isLightWood) 0.16f else 0.28f)),
        )
        // Miniature 3D recessed cubby interior: planked back wall, pilaster bevels, resting volumes & wood deck
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val wallW = 6.dp.toPx()
            val fasciaBottomH = 20.dp.toPx()
            val deckH = 5.dp.toPx()
            val plankFaceH = 7.dp.toPx()
            val plankTopY = h - fasciaBottomH - deckH - plankFaceH

            // Vertical cabinet plank seam lines inside cubby
            for (s in 1..3) {
                val sx = w * (s / 4f)
                drawLine(
                    color = palette.panelGroove.copy(alpha = 0.42f),
                    start = Offset(sx, 0f),
                    end = Offset(sx, plankTopY),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }

            // Inner top-and-side alcove drop shadow for real recessed depth
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = if (palette.isLightWood) 0.18f else 0.44f), Color.Transparent),
                    startY = 0f,
                    endY = 12.dp.toPx(),
                ),
                size = Size(w, 12.dp.toPx()),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.sconceLight, Color.Transparent),
                    center = Offset(w * 0.5f, 3.dp.toPx()),
                    radius = w * 0.62f,
                ),
                size = Size(w, plankTopY),
            )

            // Side pilasters + inner side shadow
            drawRect(palette.pilasterOuter.copy(alpha = 0.85f), topLeft = Offset.Zero, size = Size(wallW, h))
            drawRect(palette.pilasterOuter.copy(alpha = 0.85f), topLeft = Offset(w - wallW, 0f), size = Size(wallW, h))
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.Black.copy(alpha = if (palette.isLightWood) 0.14f else 0.36f), Color.Transparent),
                    startX = wallW,
                    endX = wallW + 7.dp.toPx(),
                ),
                topLeft = Offset(wallW, 0f),
                size = Size(7.dp.toPx(), plankTopY),
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = if (palette.isLightWood) 0.14f else 0.36f)),
                    startX = w - wallW - 7.dp.toPx(),
                    endX = w - wallW,
                ),
                topLeft = Offset(w - wallW - 7.dp.toPx(), 0f),
                size = Size(7.dp.toPx(), plankTopY),
            )

            // Miniature standing books + slight leaned end book resting on the oak deck
            val bookCount = count.coerceIn(0, 5)
            val startX = wallW + 7.dp.toPx()
            val spineColors = listOf(
                accentColor,
                lerp(accentColor, Color(0xFF1F2937), 0.32f),
                palette.brassPin,
                Color(0xFF4F7CAC),
                Color(0xFF3E8E7E),
            )
            val restY = plankTopY + 1.5.dp.toPx()
            if (bookCount == 0) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.45f),
                    topLeft = Offset(startX, restY - 24.dp.toPx()),
                    size = Size(14.dp.toPx(), 23.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)),
                    ),
                )
            } else {
                var bx = startX
                for (i in 0 until bookCount) {
                    val bw = (9.5f + ((i + bookSeed) % 3) * 2.2f).dp.toPx()
                    val bh = (22f + ((i * 5 + bookSeed * 3) % 11)).dp.toPx().coerceAtMost(restY - 6.dp.toPx())
                    val col = spineColors[(i + bookSeed) % spineColors.size]
                    val topY = restY - bh
                    // Subtle cast shadow behind book
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.28f),
                        topLeft = Offset(bx + 1.5.dp.toPx(), topY + 1.dp.toPx()),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                    // Mini spine fill + cream top page edge
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(bx, topY),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                    drawRect(
                        color = palette.pageStackColor.copy(alpha = 0.85f),
                        topLeft = Offset(bx + 1.2.dp.toPx(), topY - 1.dp.toPx()),
                        size = Size(bw - 2.4.dp.toPx(), 1.4.dp.toPx()),
                    )
                    // Raised gold foil spine bands
                    drawRect(
                        color = Color.White.copy(alpha = 0.36f),
                        topLeft = Offset(bx + 1.dp.toPx(), topY + 4.dp.toPx()),
                        size = Size(bw - 2.dp.toPx(), 1.4.dp.toPx()),
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.24f),
                        topLeft = Offset(bx + 1.dp.toPx(), restY - 5.dp.toPx()),
                        size = Size(bw - 2.dp.toPx(), 1.2.dp.toPx()),
                    )
                    bx += bw + 2.2.dp.toPx()
                }
            }

            // 3D Miniature wooden shelf deck & chamfered front lip
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.plankDeckBack, palette.plankDeckFront),
                    startY = plankTopY,
                    endY = plankTopY + deckH,
                ),
                topLeft = Offset(0f, plankTopY),
                size = Size(w, deckH),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.plankFasciaTop, palette.plankFasciaBottom),
                    startY = plankTopY + deckH,
                    endY = plankTopY + deckH + plankFaceH,
                ),
                topLeft = Offset(0f, plankTopY + deckH),
                size = Size(w, plankFaceH),
            )
            drawLine(
                color = Color.White.copy(alpha = if (palette.isLightWood) 0.52f else 0.26f),
                start = Offset(0f, plankTopY + deckH),
                end = Offset(w, plankTopY + deckH),
                strokeWidth = 1.dp.toPx(),
            )
            // Lower fascia rail backing for nameplate
            drawRect(
                color = palette.corniceBottom.copy(alpha = 0.92f),
                topLeft = Offset(wallW, plankTopY + deckH + plankFaceH),
                size = Size(w - wallW * 2f, fasciaBottomH),
            )
        }

        // Count badge in top-right of cubby
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 5.dp, end = 7.dp)
                .clip(CircleShape)
                .background(if (selected) accentColor else palette.plaqueBg.copy(alpha = 0.88f))
                .border(0.8.dp, if (selected) Color.White.copy(alpha = 0.52f) else palette.plaqueBorder.copy(alpha = 0.52f), CircleShape)
                .padding(horizontal = 5.5.dp, vertical = 1.dp),
        ) {
            Text(
                text = count.toString().padStart(2, '0'),
                style = ProFontVoice.microMeta().copy(fontSize = 8.5.sp),
                color = if (selected) Color.White else palette.countText,
            )
        }

        // Engraved nameplate tucked cleanly along the lower wooden rail
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Text(
                text = title,
                style = ProFontVoice.actionLabel().copy(fontSize = 10.5.sp),
                color = palette.plaqueText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CreateNewShelfCubbyObject(
    palette: ShelfMaterialPalette,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(14.dp)
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .width(106.dp)
            .height(78.dp)
            .tactilePressScale(src, pressedScale = 0.94f)
            .clip(shape)
            .background(palette.cabinetBackTop.copy(alpha = 0.86f))
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val plankH = 11.dp.toPx()
            val plankTopY = h - plankH - 18.dp.toPx()

            // Dashed woodworking blueprint outline
            drawRoundRect(
                color = palette.plaqueBorder.copy(alpha = 0.72f),
                topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                size = Size(w - 3.dp.toPx(), h - 3.dp.toPx()),
                cornerRadius = CornerRadius(13.dp.toPx()),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
                ),
            )
            // Mini wooden plank ready for new books
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.plankDeckFront.copy(alpha = 0.85f), palette.plankFasciaBottom.copy(alpha = 0.9f)),
                    startY = plankTopY,
                    endY = plankTopY + plankH,
                ),
                topLeft = Offset(6.dp.toPx(), plankTopY),
                size = Size(w - 12.dp.toPx(), plankH),
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.24f))
                    .border(1.dp, palette.plaqueBorder.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "New Shelf Category",
                    tint = palette.plaqueText,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = "New Shelf",
                style = ProFontVoice.actionLabel().copy(fontSize = 10.5.sp),
                color = palette.plaqueText,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}

/**
 * Architectural 3D bookshelf cabinet section with:
 *  - Moulded cornice header, engraved brass-pinned category plaque, `+ Add` & optional custom delete
 *  - Recessed timber alcove with vertical panel grooves & warm top sconce illumination
 *  - Left & right shaded wooden pilasters
 *  - Standing hardcover/PDF volumes with 3D paper-edge stack, spine crease, & shelf contact shadows
 *  - Thick 3D bevelled shelf plank with perspective deck, wood grain, brass pins, & carved corbel brackets
 *  - Empty shelf state with ghost book outline & 1-tap "+ Place Books" action
 *  - Hidden shelf owl charm on the first shelf (3-tap Easter Egg!)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BookshelfCabinetSection(
    section: ShelfSectionGroup,
    theme: LibraryShelfTheme,
    repo: Repository,
    savedPageOf: ((String) -> Int)? = null,
    showReadingProgress: Boolean = false,
    showShelfCharm: Boolean = false,
    onShelfCharmEasterEgg: (() -> Unit)? = null,
    onAddBooksToShelf: (() -> Unit)? = null,
    onImportPdfToShelf: (() -> Unit)? = null,
    onEditCustomShelf: (() -> Unit)? = null,
    onDeleteCustomShelf: (() -> Unit)? = null,
    onOpenBook: (NotebookMeta) -> Unit,
    onLongPressBook: (NotebookMeta) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = remember(theme) { paletteForShelfTheme(theme) }
    var charmTaps by remember { mutableIntStateOf(0) }
    val naturalShelf = com.pronotes.app.ui.LocalNatural.current
    val cabinetShape = RoundedCornerShape(if (naturalShelf) 18.dp else 24.dp)

    val woodTint = remember(theme) { shelfWoodColorFilter(theme) }

    Surface(
        shape = cabinetShape,
        color = palette.cabinetBackTop,
        border = BorderStroke(if (naturalShelf) 1.dp else 2.dp, palette.pilasterOuter),
        shadowElevation = if (com.pronotes.app.ui.LocalReduceEffects.current) 0.dp else 5.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Real wooden oak bookcase backdrop texture
            Image(
                painter = painterResource(R.drawable.bookshelf_real_wood),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = woodTint,
                modifier = Modifier.matchParentSize(),
            )
            if (naturalShelf) {
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    listOf(Color(0x88FFDD80), Color(0x50FFEBAA), Color(0x447A3914))
                )))
            }
            // Architectural recessed lighting + side depth shadows over the wood
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val pilasterW = 10.dp.toPx()

                // Vertical tongue-and-groove timber backing slats for tactile depth
                val slatCount = 8
                for (s in 1 until slatCount) {
                    val sx = pilasterW + ((w - pilasterW * 2f) * s / slatCount.toFloat())
                    drawLine(
                        color = palette.panelGroove.copy(alpha = 0.36f),
                        start = Offset(sx, 0f),
                        end = Offset(sx, h),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Gentle recess darkening so standing books & front labels pop against the timber
                drawRect(
                    color = palette.cabinetBackBottom.copy(alpha = if (palette.isLightWood) 0.14f else 0.28f),
                    size = Size(w, h),
                )

                // Warm recessed overhead cabinet sconce light illuminating the books
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.sconceLight, Color.Transparent),
                        center = Offset(w * 0.5f, 34.dp.toPx()),
                        radius = w * 0.62f,
                    ),
                    size = Size(w, h * 0.72f),
                )

                // Left & right vertical cabinet pilasters (3D wood framing)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.pilasterOuter.copy(alpha = 0.85f), palette.pilasterInner.copy(alpha = 0.72f)),
                        startX = 0f,
                        endX = pilasterW,
                    ),
                    topLeft = Offset.Zero,
                    size = Size(pilasterW, h),
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.pilasterInner.copy(alpha = 0.72f), palette.pilasterOuter.copy(alpha = 0.85f)),
                        startX = w - pilasterW,
                        endX = w,
                    ),
                    topLeft = Offset(w - pilasterW, 0f),
                    size = Size(pilasterW, h),
                )
                // Inner depth shadows cast by the side pilasters onto the alcove
                val innerShadowW = 16.dp.toPx()
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black.copy(alpha = if (palette.isLightWood) 0.16f else 0.44f), Color.Transparent),
                        startX = pilasterW,
                        endX = pilasterW + innerShadowW,
                    ),
                    topLeft = Offset(pilasterW, 0f),
                    size = Size(innerShadowW, h),
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = if (palette.isLightWood) 0.16f else 0.44f)),
                        startX = w - pilasterW - innerShadowW,
                        endX = w - pilasterW,
                    ),
                    topLeft = Offset(w - pilasterW - innerShadowW, 0f),
                    size = Size(innerShadowW, h),
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Cornice Moulding + Engraved Brass-Pinned Category Plaque
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(palette.corniceTop, palette.corniceBottom)))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Engraved Nameplate Plaque with brass corner pins
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (naturalShelf) Color(0xFFFFEBA5) else palette.plaqueBg)
                                .border(1.1.dp, palette.plaqueBorder.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                                color = if (naturalShelf) Color(0xFF224638) else palette.plaqueText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = section.subtitle,
                                style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                                color = palette.countText,
                                maxLines = 1,
                            )
                            if (onAddBooksToShelf != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(section.accentColor.copy(alpha = 0.22f))
                                        .border(0.9.dp, section.accentColor.copy(alpha = 0.65f), CircleShape)
                                        .clickable(onClick = onAddBooksToShelf)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "Add books to ${section.categoryName}",
                                            tint = palette.plaqueText,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "Add",
                                            style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                                            color = palette.plaqueText,
                                        )
                                    }
                                }
                            }
                            if (section.isCustom && onEditCustomShelf != null) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(palette.plaqueBg.copy(alpha = 0.78f))
                                        .border(0.8.dp, palette.plaqueBorder.copy(alpha = 0.42f), CircleShape)
                                        .clickable(onClick = onEditCustomShelf),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit custom shelf ${section.categoryName}",
                                        tint = palette.countText,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                            if (section.isCustom && onDeleteCustomShelf != null) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(palette.plaqueBg.copy(alpha = 0.78f))
                                        .border(0.8.dp, palette.plaqueBorder.copy(alpha = 0.42f), CircleShape)
                                        .clickable(onClick = onDeleteCustomShelf),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete custom shelf ${section.categoryName}",
                                        tint = palette.countText,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            if (showShelfCharm && onShelfCharmEasterEgg != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.plaqueBg.copy(alpha = 0.78f))
                                        .border(0.8.dp, palette.plaqueBorder.copy(alpha = 0.44f), CircleShape)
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
                }

                // Subtle cast shadow right beneath the top cornice
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = if (palette.isLightWood) 0.14f else 0.46f), Color.Transparent),
                            ),
                        ),
                )

                // Standing books resting directly on the 3D wooden shelf deck (or inviting empty custom shelf)
                if (section.books.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Ghosted standing book outline resting on the shelf
                        Box(
                            modifier = Modifier
                                .width(66.dp)
                                .height(92.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 5.dp))
                                .background(section.accentColor.copy(alpha = 0.10f))
                                .clickable(enabled = onAddBooksToShelf != null) { onAddBooksToShelf?.invoke() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRoundRect(
                                    color = section.accentColor.copy(alpha = 0.58f),
                                    topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                                    size = Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()),
                                    cornerRadius = CornerRadius(6.dp.toPx()),
                                    style = Stroke(
                                        width = 1.4.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f)),
                                    ),
                                )
                            }
                            Icon(
                                Icons.Rounded.LibraryAdd,
                                contentDescription = "Add books",
                                tint = section.accentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "This shelf is ready for volumes",
                                style = ProFontVoice.bookTitle(),
                                color = palette.bookLabelColor,
                            )
                            Text(
                                text = "Import a PDF directly onto \"${section.categoryName}\" or place existing books here.",
                                style = ProFontVoice.bodyClean().copy(fontSize = 12.sp),
                                color = palette.bookSubColor,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (onImportPdfToShelf != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(section.accentColor)
                                            .clickable(onClick = onImportPdfToShelf)
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "+ Import PDF",
                                            style = ProFontVoice.actionLabel().copy(fontSize = 11.5.sp),
                                            color = Color.White,
                                        )
                                    }
                                }
                                if (onAddBooksToShelf != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (onImportPdfToShelf == null) section.accentColor
                                                else palette.plaqueBg.copy(alpha = 0.88f),
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (onImportPdfToShelf == null) Color.Transparent else section.accentColor.copy(alpha = 0.55f),
                                                shape = CircleShape,
                                            )
                                            .clickable(onClick = onAddBooksToShelf)
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "+ Place Books",
                                            style = ProFontVoice.actionLabel().copy(fontSize = 11.5.sp),
                                            color = if (onImportPdfToShelf == null) Color.White else palette.plaqueText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(section.books, key = { "${section.categoryName}-${it.id}" }) { book ->
                            val savedPage = if (showReadingProgress) (savedPageOf?.invoke(book.id) ?: 0) else 0
                            val total = book.pageCount.coerceAtLeast(1)
                            val frac = if (showReadingProgress && savedPageOf != null && savedPage > 0) {
                                ((savedPage + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            val src = remember { MutableInteractionSource() }
                            val hash = remember(book.id, book.pageCount) { kotlin.math.abs(book.id.hashCode() + book.pageCount * 31) }
                            val bookWidthDp = remember(hash) { (116 + (hash % 3) * 6).dp }
                            val bookHeightDp = remember(hash) { (148 + ((hash / 3) % 4) * 4).dp }
                            val backCoverHue = remember(book.coverColor, section.accentColor) {
                                val raw = if (book.coverColor != 0) Color(book.coverColor) else section.accentColor
                                lerp(raw, Color(0xFF151210), 0.36f)
                            }
                            val spineRimHue = remember(book.coverColor, section.accentColor) {
                                val raw = if (book.coverColor != 0) Color(book.coverColor) else section.accentColor
                                lerp(raw, Color.Black, 0.24f)
                            }

                            // Real-life standing book perspective:
                            // Visible rear back-cover board peeking behind cream page block + angled front cover + cloth headband + horizontal PDF title!
                            Box(
                                modifier = Modifier
                                    .width(bookWidthDp)
                                    .height(bookHeightDp)
                                    .tactilePressScale(src, pressedScale = 0.955f)
                                    .combinedClickable(
                                        interactionSource = src,
                                        indication = null,
                                        onClick = { onOpenBook(book) },
                                        onLongClick = { onLongPressBook(book) },
                                    ),
                            ) {
                                // Resting footprint contact shadow on the wooden shelf deck
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth(0.92f)
                                        .height(6.dp)
                                        .offset(y = 2.dp)
                                        .background(ShelfBookFootprintBrush),
                                )
                                // 1) Visible Back Cover board staggered behind top-right fore-edge just like a physical book on a shelf
                                val backBoardBrush = remember(backCoverHue, spineRimHue) {
                                    Brush.linearGradient(colors = listOf(backCoverHue, spineRimHue))
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .fillMaxWidth(0.92f)
                                        .fillMaxHeight(0.95f)
                                        .offset(x = 0.dp, y = (-5).dp)
                                        .shadow(
                                            elevation = 10.dp,
                                            shape = ShelfBackBoardShape,
                                            ambientColor = Color.Black.copy(alpha = 0.62f),
                                            spotColor = Color.Black.copy(alpha = 0.62f),
                                        )
                                        .clip(ShelfBackBoardShape)
                                        .background(backBoardBrush)
                                        .border(
                                            width = 0.9.dp,
                                            color = Color.White.copy(alpha = 0.22f),
                                            shape = ShelfBackBoardShape,
                                        ),
                                )

                                // 2) Thick cream paper page-block sandwiched between front & back cover (top & right fore-edges visible)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 3.5.dp, bottom = 1.5.dp)
                                        .fillMaxWidth(0.91f)
                                        .fillMaxHeight(0.935f)
                                        .offset(x = (-1).dp, y = (-2.5).dp)
                                        .clip(ShelfPageBlockShape)
                                        .background(palette.pageStackColor),
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        // Subtle woven cloth headband ribbon peeking at top spine corner
                                        drawRect(
                                            color = section.accentColor.copy(alpha = 0.85f),
                                            topLeft = Offset(2.dp.toPx(), 0f),
                                            size = Size(14.dp.toPx(), 3.dp.toPx()),
                                        )
                                        // Fine layered paper lines along right & top edges
                                        val rightX = size.width - 7.dp.toPx()
                                        for (i in 0..4) {
                                            val lx = rightX + i * 1.4.dp.toPx()
                                            drawLine(
                                                color = Color.Black.copy(alpha = if (i % 2 == 0) 0.22f else 0.11f),
                                                start = Offset(lx, 0f),
                                                end = Offset(lx, size.height),
                                                strokeWidth = 0.7.dp.toPx(),
                                            )
                                        }
                                        for (j in 0..2) {
                                            val ly = 1.2.dp.toPx() + j * 1.3.dp.toPx()
                                            drawLine(
                                                color = Color.Black.copy(alpha = 0.14f),
                                                start = Offset(16.dp.toPx(), ly),
                                                end = Offset(size.width, ly),
                                                strokeWidth = 0.7.dp.toPx(),
                                            )
                                        }
                                    }
                                }

                                // 3) Front cover angled naturally in perspective so back cover + pages remain visibly exposed
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(0.89f)
                                        .fillMaxHeight(0.94f)
                                        .graphicsLayer {
                                            rotationY = -8f
                                            cameraDistance = 14f * density
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                        }
                                        .shadow(
                                            elevation = 5.dp,
                                            shape = ShelfFrontCoverShape,
                                            ambientColor = Color.Black.copy(alpha = 0.52f),
                                            spotColor = Color.Black.copy(alpha = 0.52f),
                                        )
                                        .clip(ShelfFrontCoverShape)
                                        .border(
                                            width = 0.9.dp,
                                            color = Color.White.copy(alpha = 0.22f),
                                            shape = ShelfFrontCoverShape,
                                        ),
                                ) {
                                    CoverArt(
                                        spec = book.coverSpec,
                                        title = book.title,
                                        noteDir = repo.noteDirPath(book.id),
                                        cacheKey = book.modified,
                                        showTitle = false,
                                        drawShadow = false,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    // Spine crease shading along left edge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .width(11.dp)
                                            .fillMaxHeight()
                                            .background(ShelfSpineCreaseBrush),
                                    )
                                    // Crisp brass/ivory spine hinge rule line
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .offset(x = 11.dp)
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(Color.White.copy(alpha = 0.16f)),
                                    )
                                    // Bottom contact shadow where the book touches the wooden shelf
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(16.dp)
                                            .background(ShelfBookBottomShadowBrush),
                                    )
                                    if (book.fromPdf) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(Color(0xDE11131A))
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "PDF",
                                                style = ProFontVoice.microMeta().copy(fontSize = 8.sp),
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
                                                .size(13.dp),
                                        )
                                    }

                                    // Crisp horizontal PDF title label printed straight across the standing book
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .fillMaxWidth()
                                            .padding(horizontal = 7.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color(0xD912151E))
                                            .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
                                            .padding(horizontal = 7.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = book.title.ifBlank { "Untitled PDF" },
                                            style = ProFontVoice.bookTitle().copy(
                                                fontSize = 11.5.sp,
                                                lineHeight = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    if (showReadingProgress && frac > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .background(Color.Black.copy(alpha = 0.58f)),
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

                        // Decorative brass/wood bookend when a shelf holds only 1–2 books
                        if (section.books.size in 1..2) {
                            item(key = "bookend-${section.categoryName}") {
                                Canvas(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(64.dp),
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    val bookendPath = Path().apply {
                                        moveTo(2.dp.toPx(), h)
                                        lineTo(2.dp.toPx(), h * 0.22f)
                                        quadraticTo(2.dp.toPx(), h * 0.06f, w * 0.45f, h * 0.16f)
                                        lineTo(w * 0.85f, h * 0.74f)
                                        lineTo(w, h)
                                        close()
                                    }
                                    drawPath(
                                        path = bookendPath,
                                        brush = Brush.verticalGradient(listOf(palette.brassPin.copy(alpha = 0.85f), palette.corbelColor)),
                                    )
                                }
                            }
                        }
                    }
                }

                // Thick 3D Architectural Wooden / Slate Shelf Plank + Wood Grain + Brass Pins + Carved Corbel Brackets
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val deckH = 10.dp.toPx()
                        val fasciaH = 14.dp.toPx()
                        val fasciaTop = deckH
                        val undersideTop = deckH + fasciaH

                        // 1) Perspective top shelf deck where books rest
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.plankDeckBack, palette.plankDeckFront),
                                startY = 0f,
                                endY = deckH,
                            ),
                            topLeft = Offset.Zero,
                            size = Size(w, deckH),
                        )
                        // Subtle book contact shadow ribbon along rear of the wooden deck
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = if (palette.isLightWood) 0.18f else 0.42f), Color.Transparent),
                                startY = 0f,
                                endY = deckH * 0.72f,
                            ),
                            topLeft = Offset(10.dp.toPx(), 0f),
                            size = Size((w - 20.dp.toPx()).coerceAtLeast(1f), deckH * 0.72f),
                        )

                        // 2) Thick vertical front fascia of the plank
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.plankFasciaTop, palette.plankFasciaBottom),
                                startY = fasciaTop,
                                endY = undersideTop,
                            ),
                            topLeft = Offset(0f, fasciaTop),
                            size = Size(w, fasciaH),
                        )

                        // 3) Crisp specular bevel edge along the top lip of the front fascia
                        drawLine(
                            color = Color.White.copy(alpha = if (palette.isLightWood) 0.55f else 0.28f),
                            start = Offset(0f, fasciaTop),
                            end = Offset(w, fasciaTop),
                            strokeWidth = 1.4.dp.toPx(),
                        )

                        // 4) Natural horizontal wood-grain striations across fascia
                        for (g in 1..4) {
                            val y = fasciaTop + fasciaH * (0.18f + g * 0.18f)
                            drawLine(
                                color = palette.plankGrain,
                                start = Offset(w * (0.03f * g), y),
                                end = Offset(w * (1f - 0.025f * g), y),
                                strokeWidth = 1.1f,
                            )
                        }

                        // 5) Brass cabinet joinery pins at left & right ends of the shelf fascia
                        val pinY = fasciaTop + fasciaH * 0.5f
                        drawCircle(palette.brassPin.copy(alpha = 0.85f), radius = 2.1.dp.toPx(), center = Offset(18.dp.toPx(), pinY))
                        drawCircle(palette.brassPin.copy(alpha = 0.85f), radius = 2.1.dp.toPx(), center = Offset(w - 18.dp.toPx(), pinY))

                        // 6) Deep underside drop shadow cast onto the lower label alcove
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = if (palette.isLightWood) 0.20f else 0.54f), Color.Transparent),
                                startY = undersideTop,
                                endY = size.height,
                            ),
                            topLeft = Offset(0f, undersideTop),
                            size = Size(w, (size.height - undersideTop).coerceAtLeast(1f)),
                        )

                        // 7) Carved left & right wooden corbel support brackets tucked beneath the plank
                        val corbelW = 14.dp.toPx()
                        val corbelH = (size.height - undersideTop).coerceAtLeast(6.dp.toPx())
                        val leftCorbel = Path().apply {
                            moveTo(10.dp.toPx(), undersideTop)
                            lineTo(10.dp.toPx() + corbelW, undersideTop)
                            quadraticTo(10.dp.toPx() + corbelW * 0.45f, undersideTop + corbelH * 0.72f, 10.dp.toPx(), undersideTop + corbelH)
                            close()
                        }
                        val rightCorbel = Path().apply {
                            moveTo(w - 10.dp.toPx(), undersideTop)
                            lineTo(w - 10.dp.toPx() - corbelW, undersideTop)
                            quadraticTo(w - 10.dp.toPx() - corbelW * 0.45f, undersideTop + corbelH * 0.72f, w - 10.dp.toPx(), undersideTop + corbelH)
                            close()
                        }
                        drawPath(leftCorbel, palette.corbelColor)
                        drawPath(rightCorbel, palette.corbelColor)
                    }
                }

                // Scannable book titles & clean volume metadata tucked below the wooden shelf plank
                if (section.books.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(section.books, key = { "lbl-${section.categoryName}-${it.id}" }) { book ->
                            val savedPage = if (showReadingProgress) (savedPageOf?.invoke(book.id) ?: 0) else 0
                            val total = book.pageCount.coerceAtLeast(1)
                            val pct = if (showReadingProgress && savedPageOf != null && savedPage > 0) {
                                (((savedPage + 1).toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(1, 100)
                            } else 0
                            Column(
                                modifier = Modifier
                                    .width(116.dp)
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
                                        showReadingProgress && savedPageOf != null && savedPage > 0 -> "P.${savedPage + 1}/$total · $pct%"
                                        total == 1 -> "01 PAGE"
                                        else -> "${total.toString().padStart(2, '0')} PAGES"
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
        border = BorderStroke(1.6.dp, palette.pilasterOuter),
        shadowElevation = 5.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(palette.cabinetBackTop, palette.cabinetBackBottom)))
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
                        FolderArt(
                            color = entry.folder.color,
                            tag = "",
                            modifier = Modifier.size(30.dp),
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
 * Dialog for building a brand-new custom shelf category with live miniature shelf-object preview,
 * accent jewel color swatches, and optional immediate book assignment.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreateShelfCategoryDialog(
    theme: LibraryShelfTheme,
    availableBooks: List<NotebookMeta>,
    initialName: String = "",
    initialAccentArgb: Long = ShelfCategoryCodec.ACCENT_SWATCHES.first(),
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: (name: String, accentArgb: Long, selectedBookIds: Set<String>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = remember(theme) { paletteForShelfTheme(theme) }
    var name by remember(initialName) { mutableStateOf(initialName) }
    var accentArgb by remember(initialAccentArgb) { mutableLongStateOf(initialAccentArgb) }
    var chosenBookIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Category, contentDescription = null, tint = Color(accentArgb), modifier = Modifier.size(20.dp))
                Text(if (isEditing) "Edit Shelf Category" else "Build New Shelf", style = ProFontVoice.sectionEditorial())
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Live miniature 3D shelf-cubby object preview!
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    MiniShelfCubbyObject(
                        title = name.trim().ifBlank { "New Shelf" },
                        count = if (isEditing) availableBooks.count { it.shelfCategory.equals(initialName, ignoreCase = true) } else chosenBookIds.size,
                        accentColor = Color(accentArgb),
                        selected = true,
                        palette = palette,
                        bookSeed = chosenBookIds.size + 3,
                        onClick = {},
                        modifier = Modifier.width(156.dp),
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(28) },
                    label = { Text("Shelf category name") },
                    placeholder = { Text("e.g., Philosophy, Exam Prep, Sci-Fi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("SHELF ACCENT COLOR", style = ProFontVoice.microMeta(), color = scheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShelfCategoryCodec.ACCENT_SWATCHES.forEach { swatch ->
                        val active = swatch == accentArgb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (active) 2.6.dp else 1.dp,
                                    color = if (active) scheme.onSurface else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                )
                                .clickable { accentArgb = swatch },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (!isEditing && availableBooks.isNotEmpty()) {
                    Text(
                        text = "PLACE VOLUMES NOW (OPTIONAL · ${chosenBookIds.size} SELECTED)",
                        style = ProFontVoice.microMeta(),
                        color = scheme.onSurfaceVariant,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 156.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceContainerLow)
                            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(availableBooks, key = { "pick-${it.id}" }) { book ->
                            val checked = book.id in chosenBookIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        chosenBookIds = if (checked) chosenBookIds - book.id else chosenBookIds + book.id
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        chosenBookIds = if (it) chosenBookIds + book.id else chosenBookIds - book.id
                                    },
                                )
                                Text(
                                    text = book.title.ifBlank { "Untitled" },
                                    style = ProFontVoice.bodyClean().copy(fontSize = 13.sp),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleaned = name.trim()
                    if (cleaned.isNotEmpty()) onCreate(cleaned, accentArgb, chosenBookIds)
                },
                enabled = name.trim().isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(accentArgb), contentColor = Color.White),
            ) {
                Text(if (isEditing) "Save Shelf" else "Create Shelf", style = ProFontVoice.actionLabel(), color = Color.White)
            }
        },
    )
}

/**
 * Dialog for quickly adding or removing books on an existing shelf category.
 */
@Composable
internal fun QuickAddBooksToShelfDialog(
    shelfName: String,
    accentColor: Color,
    availableBooks: List<NotebookMeta>,
    currentShelfBookIds: Set<String> = emptySet(),
    onImportPdfToShelf: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onApply: (bookIdsToAssign: Set<String>, bookIdsToClear: Set<String>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val explicitOnShelf = remember(availableBooks, shelfName) {
        availableBooks.filter { it.shelfCategory.equals(shelfName, ignoreCase = true) }.map { it.id }.toSet()
    }
    val initialSelected = remember(explicitOnShelf, currentShelfBookIds) {
        explicitOnShelf + currentShelfBookIds
    }
    var selectedIds by remember(initialSelected) { mutableStateOf(initialSelected) }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                Text("Books on \"$shelfName\"", style = ProFontVoice.sectionEditorial(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onImportPdfToShelf != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.14f))
                            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onImportPdfToShelf)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Rounded.LibraryAdd,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Import PDF directly to \"$shelfName\"",
                            style = ProFontVoice.actionLabel().copy(fontSize = 12.5.sp),
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (availableBooks.isEmpty()) {
                    Text(
                        text = if (onImportPdfToShelf != null) {
                            "No PDFs in your library yet — tap above to import a PDF straight onto this shelf."
                        } else {
                            "No documents or PDF books available yet. Import or create one first, then place it on this shelf."
                        },
                        style = ProFontVoice.bodyClean(),
                        color = scheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "Check items to place on this shelf:",
                        style = ProFontVoice.bodyClean(),
                        color = scheme.onSurfaceVariant,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceContainerLow)
                            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(availableBooks, key = { "add-${it.id}" }) { book ->
                            val checked = book.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - book.id else selectedIds + book.id
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (it) selectedIds + book.id else selectedIds - book.id
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.title.ifBlank { "Untitled" },
                                        style = ProFontVoice.bodyClean().copy(fontSize = 13.5.sp),
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (book.shelfCategory.isNotBlank() && !book.shelfCategory.equals(shelfName, ignoreCase = true)) {
                                        Text(
                                            text = "Currently on ${book.shelfCategory}",
                                            style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val toAssign = selectedIds - explicitOnShelf
                    val toClear = explicitOnShelf - selectedIds
                    onApply(toAssign, toClear)
                },
                enabled = availableBooks.isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
            ) {
                Text("Update Shelf", style = ProFontVoice.actionLabel(), color = Color.White)
            }
        },
    )
}

/**
 * Dialog allowing users to assign any book or notebook to a Bookshelf Category section (preset or custom).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssignShelfCategoryDialog(
    bookTitle: String,
    currentCategory: String,
    customCategories: List<CustomShelfCategory> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var selected by remember(currentCategory) { mutableStateOf(currentCategory) }
    var custom by remember { mutableStateOf("") }
    val allChoices = remember(customCategories) {
        buildList {
            add("Auto")
            customCategories.forEach { add(it.name) }
            ShelfCategorizer.PRESET_CATEGORIES.forEach { preset ->
                if (none { it.equals(preset, ignoreCase = true) }) add(preset)
            }
        }
    }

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
                    allChoices.forEach { cat ->
                        val catValue = if (cat == "Auto") "" else cat
                        val active = selected.equals(catValue, ignoreCase = true) && custom.isBlank()
                        val accent = if (cat == "Auto") scheme.primary else ShelfCategorizer.shelfAccentForCategory(cat, customCategories)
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
                    onValueChange = { custom = it.take(28) },
                    label = { Text("Or create a new shelf category") },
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

/**
 * Unified manager for creating, reordering, renaming, recoloring, deleting custom shelves,
 * and assigning or resetting categories across both Library Shelves and Reading Room.
 */
@Composable
internal fun ManageShelvesDialog(
    customCategories: List<CustomShelfCategory>,
    sections: List<ShelfSectionGroup>,
    onCreateShelf: () -> Unit,
    onEditShelf: (CustomShelfCategory) -> Unit,
    onMoveCustomShelf: (name: String, delta: Int) -> Unit,
    onDeleteCustomShelf: (name: String) -> Unit,
    onAssignBooksToShelf: (ShelfSectionGroup) -> Unit,
    onResetCategoryOverrides: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val builtInSections = remember(sections, customCategories) {
        val customNames = customCategories.map { it.name.lowercase() }.toSet()
        sections.filter { it.categoryName.lowercase() !in customNames }
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                    Text("Manage Shelves", style = ProFontVoice.sectionEditorial())
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable(onClick = onCreateShelf)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New shelf", tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("New Shelf", style = ProFontVoice.microMeta().copy(fontSize = 10.5.sp), color = Color.White)
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "hdr-custom") {
                    Text(
                        text = "CUSTOM SHELVES (${customCategories.size})",
                        style = ProFontVoice.microMeta(),
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (customCategories.isEmpty()) {
                    item(key = "empty-custom") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.surfaceContainerLow)
                                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "No custom shelves yet. Tap \"New Shelf\" above to organize PDFs & notes into your own shelves.",
                                style = ProFontVoice.bodyClean().copy(fontSize = 12.5.sp),
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(customCategories, key = { "mgr-cust-${it.name}" }) { cat ->
                        val sec = sections.firstOrNull { it.categoryName.equals(cat.name, ignoreCase = true) }
                            ?: ShelfSectionGroup(
                                categoryName = cat.name,
                                subtitle = "EMPTY SHELF",
                                accentColor = Color(cat.accentArgb),
                                books = emptyList(),
                                isCustom = true,
                            )
                        val idx = customCategories.indexOfFirst { it.name.equals(cat.name, ignoreCase = true) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(scheme.surfaceContainerLow)
                                .border(1.dp, Color(cat.accentArgb).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(cat.accentArgb)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.name,
                                    style = ProFontVoice.actionLabel().copy(fontSize = 13.5.sp),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = sec.subtitle,
                                    style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            if (customCategories.size > 1) {
                                IconButton(
                                    onClick = { onMoveCustomShelf(cat.name, -1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onMoveCustomShelf(cat.name, +1) },
                                    enabled = idx in 0 until customCategories.lastIndex,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(
                                onClick = { onAssignBooksToShelf(sec) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.LibraryAdd, contentDescription = "Assign books", tint = Color(cat.accentArgb), modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onEditShelf(cat) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit shelf", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onDeleteCustomShelf(cat.name) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete shelf", tint = scheme.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (builtInSections.isNotEmpty()) {
                    item(key = "div-builtin") {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = scheme.outlineVariant.copy(alpha = 0.30f),
                        )
                        Text(
                            text = "CATEGORIES (${builtInSections.size})",
                            style = ProFontVoice.microMeta(),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    items(builtInSections, key = { "mgr-auto-${it.categoryName}" }) { sec ->
                        val hasOverrides = sec.books.any { it.shelfCategory.equals(sec.categoryName, ignoreCase = true) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(scheme.surfaceContainerLow)
                                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(sec.accentColor),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sec.categoryName,
                                    style = ProFontVoice.actionLabel().copy(fontSize = 13.sp),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = sec.subtitle,
                                    style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            if (hasOverrides) {
                                TextButton(
                                    onClick = { onResetCategoryOverrides(sec.categoryName) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text("Auto", style = ProFontVoice.microMeta().copy(fontSize = 10.sp))
                                }
                            }
                            IconButton(
                                onClick = { onAssignBooksToShelf(sec) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.LibraryAdd, contentDescription = "Assign books to ${sec.categoryName}", tint = sec.accentColor, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
