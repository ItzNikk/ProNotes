package com.pronotes.app.editor

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.Swatch
import kotlin.math.abs

/** Ready-made interactive Table presets selectable in one tap from the Table tool & builder. */
data class TablePreset(
    val id: String,
    val label: String,
    val rows: Int,
    val cols: Int,
    val headerRow: Boolean,
    val color: Int,
    val cells: List<String>,
)

val TABLE_ACCENT_PALETTE = listOf(
    0xFF2563EB.toInt(),
    0xFF0F766E.toInt(),
    0xFF7C3AED.toInt(),
    0xFFDC2626.toInt(),
    0xFFD97706.toInt(),
    0xFF15803D.toInt(),
    0xFFDB2777.toInt(),
    0xFF334155.toInt(),
)

val BUILT_IN_TABLE_PRESETS = listOf(
    TablePreset(
        id = "blank",
        label = "Blank Grid",
        rows = 4,
        cols = 3,
        headerRow = true,
        color = 0xFF2563EB.toInt(),
        cells = listOf(
            "Column 1", "Column 2", "Column 3",
            "", "", "",
            "", "", "",
            "", "", "",
        ),
    ),
    TablePreset(
        id = "habits",
        label = "Habit Tracker",
        rows = 5,
        cols = 3,
        headerRow = true,
        color = 0xFF15803D.toInt(),
        cells = listOf(
            "Habit", "Target", "Done",
            "[x] Read 20 min", "Daily", "5d streak",
            "[ ] Deep work", "90 min", "Today",
            "[ ] Review notes", "Evening", "15 min",
            "[ ] Hydrate", "2.5 L", "In progress",
        ),
    ),
    TablePreset(
        id = "budget",
        label = "Budget + Sum",
        rows = 5,
        cols = 3,
        headerRow = true,
        color = 0xFFDB2777.toInt(),
        cells = listOf(
            "Item", "Category", "Amount",
            "Books", "Study", "$42",
            "Coffee", "Daily", "$18",
            "Transit", "Travel", "$35",
            "Total", "", "=SUM(COL)",
        ),
    ),
    TablePreset(
        id = "grades",
        label = "Grades + Avg",
        rows = 5,
        cols = 3,
        headerRow = true,
        color = 0xFF7C3AED.toInt(),
        cells = listOf(
            "Subject", "Exam", "Score",
            "Math", "Midterm", "92",
            "Physics", "Lab", "88",
            "History", "Essay", "95",
            "Average", "", "=AVG(COL)",
        ),
    ),
    TablePreset(
        id = "weekly",
        label = "Weekly Plan",
        rows = 6,
        cols = 3,
        headerRow = true,
        color = 0xFF0D9488.toInt(),
        cells = listOf(
            "Day", "Focus", "Top Task",
            "Mon", "Lectures", "[ ] Summary",
            "Tue", "Lab", "[ ] Draft report",
            "Wed", "Problem Set", "[ ] Ch 4 quiz",
            "Thu", "Project", "[ ] Slides",
            "Fri", "Review", "[ ] Flashcards",
        ),
    ),
    TablePreset(
        id = "cornell",
        label = "Cornell Study",
        rows = 5,
        cols = 2,
        headerRow = true,
        color = 0xFF0284C7.toInt(),
        cells = listOf(
            "Cue / Question", "Notes & Explanations",
            "Core idea", "",
            "Key terms", "",
            "Examples", "",
            "Summary", "",
        ),
    ),
    TablePreset(
        id = "compare",
        label = "Comparison",
        rows = 4,
        cols = 3,
        headerRow = true,
        color = 0xFFEA580C.toInt(),
        cells = listOf(
            "Criteria", "Option A", "Option B",
            "Pros", "", "",
            "Cons", "", "",
            "Verdict", "", "",
        ),
    ),
)

/**
 * Lightweight spreadsheet & interactive checklist engine backed by standard TableItem.cells strings,
 * keeping saved .pronote files 100% backward-compatible.
 */
internal object TableEngine {
    private val CHECK_UNCHECKED = listOf("[ ] ", "[ ]", "☐ ", "☐")
    private val CHECK_CHECKED = listOf("[x] ", "[X] ", "[x]", "[X]", "☑ ", "☑")
    private val CURRENCY_CHARS = setOf('$', '€', '£', '¥', '₹')

    fun isCheckboxCell(raw: String): Boolean {
        val t = raw.trimStart()
        return CHECK_UNCHECKED.any { t.startsWith(it) } || CHECK_CHECKED.any { t.startsWith(it) }
    }

    fun parseCheckboxCell(raw: String): Pair<Boolean, String>? {
        val t = raw.trimStart()
        for (p in CHECK_CHECKED) {
            if (t.startsWith(p)) return true to t.removePrefix(p).trimStart()
        }
        for (p in CHECK_UNCHECKED) {
            if (t.startsWith(p)) return false to t.removePrefix(p).trimStart()
        }
        return null
    }

    fun toggleCheckbox(raw: String): String {
        val parsed = parseCheckboxCell(raw) ?: return "[ ] ${raw.trim()}"
        val (checked, label) = parsed
        val prefix = if (checked) "[ ] " else "[x] "
        return if (label.isBlank()) prefix.trimEnd() else "$prefix$label"
    }

    fun extractNumeric(raw: String): Double? {
        val s = raw.trim()
        if (s.isEmpty() || s.startsWith("=")) return null
        val cleaned = buildString {
            for (ch in s) {
                when {
                    ch.isDigit() || ch == '.' || ch == '-' -> append(ch)
                    ch == ',' -> Unit
                }
            }
        }
        return cleaned.toDoubleOrNull()
    }

    private fun formatNumber(value: Double, prefix: String = "", suffix: String = ""): String {
        val rounded = kotlin.math.round(value * 100.0) / 100.0
        val numStr = if (abs(rounded - rounded.toLong()) < 0.005) {
            rounded.toLong().toString()
        } else {
            "%.2f".format(rounded).trimEnd('0').trimEnd('.')
        }
        return "$prefix$numStr$suffix"
    }

    /** Evaluates cell `(row, col)` returning `(displayText, isFormula)`. */
    fun evaluateCell(item: TableItem, row: Int, col: Int): Pair<String, Boolean> =
        evaluateCell(item.rows, item.cols, item.cells, item.headerRow, row, col)

    fun evaluateCell(
        rows: Int,
        cols: Int,
        cells: List<String>,
        headerRow: Boolean,
        row: Int,
        col: Int,
    ): Pair<String, Boolean> {
        val raw = cells.getOrElse(row * cols + col) { "" }
        val trimmed = raw.trim()
        if (!trimmed.startsWith("=")) return raw to false

        val expr = trimmed.uppercase()
        val isRowOp = expr.contains("(ROW)")
        val op = when {
            expr.startsWith("=SUM") -> "SUM"
            expr.startsWith("=AVG") -> "AVG"
            expr.startsWith("=COUNT") -> "COUNT"
            expr.startsWith("=MIN") -> "MIN"
            expr.startsWith("=MAX") -> "MAX"
            else -> return raw to true
        }

        val operands = ArrayList<String>()
        if (isRowOp) {
            for (c in 0 until col) {
                operands += cells.getOrElse(row * cols + c) { "" }
            }
        } else {
            val startR = if (headerRow) 1 else 0
            for (r in startR until row) {
                operands += cells.getOrElse(r * cols + col) { "" }
            }
        }

        val nums = ArrayList<Double>()
        var detectedPrefix = ""
        var detectedSuffix = ""
        for (opStr in operands) {
            val s = opStr.trim()
            val n = extractNumeric(s) ?: continue
            nums += n
            if (detectedPrefix.isEmpty() && s.isNotEmpty() && s[0] in CURRENCY_CHARS) {
                detectedPrefix = s[0].toString()
            }
            if (detectedSuffix.isEmpty() && s.endsWith("%")) {
                detectedSuffix = "%"
            }
        }

        if (op == "COUNT") return nums.size.toString() to true
        if (nums.isEmpty()) return "0" to true
        val res = when (op) {
            "SUM" -> nums.sum()
            "AVG" -> nums.average()
            "MIN" -> nums.min()
            "MAX" -> nums.max()
            else -> 0.0
        }
        return formatNumber(res, detectedPrefix, detectedSuffix) to true
    }

    /** Looks for the best label & numeric columns in [table] to turn into a live Chart. */
    fun extractChartData(table: TableItem, preferredValueCol: Int = -1): Pair<List<String>, List<Float>>? {
        val startRow = if (table.headerRow) 1 else 0
        val endRow = table.rows
        if (endRow - startRow <= 0) return null

        // Exclude bottom summary formula rows if present
        val dataRows = (startRow until endRow).filter { r ->
            (0 until table.cols).none { c -> table.cellText(r, c).trim().startsWith("=") }
        }.ifEmpty { (startRow until endRow).toList() }

        val numCol = if (preferredValueCol in 0 until table.cols &&
            dataRows.any { r -> extractNumeric(table.cellText(r, preferredValueCol)) != null }
        ) {
            preferredValueCol
        } else {
            (0 until table.cols).firstOrNull { c ->
                dataRows.count { r -> extractNumeric(table.cellText(r, c)) != null } >= 1
            } ?: return null
        }

        val labelCol = (0 until table.cols).firstOrNull { it != numCol } ?: numCol
        val labels = ArrayList<String>(dataRows.size)
        val values = ArrayList<Float>(dataRows.size)
        dataRows.forEachIndexed { idx, r ->
            val v = extractNumeric(table.cellText(r, numCol)) ?: return@forEachIndexed
            val rawLbl = if (labelCol != numCol) {
                val parsed = parseCheckboxCell(table.cellText(r, labelCol))
                parsed?.second ?: table.cellText(r, labelCol)
            } else {
                "Row ${idx + 1}"
            }
            labels += rawLbl.trim().ifBlank { "Row ${idx + 1}" }.take(14)
            values += v.toFloat().coerceAtLeast(0f)
        }
        if (values.isEmpty()) return null
        return labels to values
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddTableDialog(
    defaultColor: Int,
    onDismiss: () -> Unit,
    onCreate: (rows: Int, cols: Int, headerRow: Boolean, color: Int, cells: List<String>, openEditorAfter: Boolean) -> Unit,
) {
    val view = LocalView.current
    var selectedPresetId by remember { mutableStateOf("blank") }
    var rows by remember { mutableIntStateOf(4) }
    var cols by remember { mutableIntStateOf(3) }
    var headerRow by remember { mutableStateOf(true) }
    var color by remember { mutableIntStateOf(defaultColor) }
    var presetCells by remember { mutableStateOf<List<String>>(emptyList()) }
    val accent by animateColorAsState(Color(color), spring(stiffness = 460f), label = "tblAccent")

    fun selectPreset(p: TablePreset) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        selectedPresetId = p.id
        rows = p.rows
        cols = p.cols
        headerRow = p.headerRow
        color = p.color
        presetCells = p.cells
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Text("New Interactive Table", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        "${rows}×${cols}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("STARTER TEMPLATES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BUILT_IN_TABLE_PRESETS.forEach { preset ->
                        AppChip(
                            selected = selectedPresetId == preset.id,
                            onClick = { selectPreset(preset) },
                            label = preset.label,
                            tint = Color(preset.color),
                        )
                    }
                }

                // Interactive 7x7 Grid Matrix Picker + Quick Size Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                    ) {
                        for (r in 1..6) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                for (c in 1..6) {
                                    val active = r <= rows && c <= cols
                                    val isHdr = headerRow && r == 1 && active
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                when {
                                                    isHdr -> accent.copy(alpha = 0.85f)
                                                    active -> accent.copy(alpha = 0.36f)
                                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                },
                                            )
                                            .border(
                                                width = if (r == rows && c == cols) 1.6.dp else 0.5.dp,
                                                color = if (active) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(5.dp),
                                            )
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                rows = r.coerceAtLeast(1)
                                                cols = c.coerceAtLeast(1)
                                                selectedPresetId = "custom"
                                                presetCells = emptyList()
                                            },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Tap grid to size (${rows}×${cols})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Fine adjust steppers beside matrix
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TableStepper("Rows", rows, 1, 14) {
                            rows = it
                            selectedPresetId = "custom"
                            presetCells = emptyList()
                        }
                        TableStepper("Cols", cols, 1, 8) {
                            cols = it
                            selectedPresetId = "custom"
                            presetCells = emptyList()
                        }
                    }
                }

                // Live miniature table preview (with evaluated formulas & checkboxes!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.3.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                ) {
                    val previewRows = rows.coerceAtMost(6)
                    val previewCols = cols.coerceAtMost(6)
                    repeat(previewRows) { r ->
                        val isHdr = headerRow && r == 0
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(if (isHdr) 24.dp else 20.dp)
                                .background(
                                    when {
                                        isHdr -> accent.copy(alpha = 0.22f)
                                        r % 2 == 1 -> accent.copy(alpha = 0.05f)
                                        else -> Color.Transparent
                                    },
                                ),
                        ) {
                            repeat(previewCols) { c ->
                                val (evaluated, isFormula) = if (presetCells.isNotEmpty()) {
                                    TableEngine.evaluateCell(rows, cols, presetCells, headerRow, r, c)
                                } else "" to false
                                val check = TableEngine.parseCheckboxCell(evaluated)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .border(0.5.dp, accent.copy(alpha = 0.25f))
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    when {
                                        check != null -> {
                                            Text(
                                                (if (check.first) "☑ " else "☐ ") + check.second,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (check.first) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        evaluated.isNotBlank() -> {
                                            Text(
                                                evaluated,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isHdr || isFormula) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (isFormula) accent else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        isHdr -> {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth(0.55f)
                                                    .height(3.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.copy(alpha = 0.55f)),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Header row", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Tap cells on paper to edit or toggle checkboxes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = headerRow, onCheckedChange = { headerRow = it })
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TABLE_ACCENT_PALETTE.forEach { c -> Swatch(c, c == color, 20) { color = c } }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onCreate(rows, cols, headerRow, color, presetCells, true) }) {
                    Text("Edit Cells")
                }
                TextButton(onClick = { onCreate(rows, cols, headerRow, color, presetCells, false) }) {
                    Text("Insert", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun TableStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (value > min) onChange(value - 1) }, enabled = value > min, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
            }
            Text("$value", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = { if (value < max) onChange(value + 1) }, enabled = value < max, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label", modifier = Modifier.size(16.dp))
            }
        }
    }
}

/**
 * Interactive fast spreadsheet editor for tables:
 * - Type directly inside cells in the live grid
 * - Toggle cell checkboxes ([ ] / [x]) in one tap
 * - Insert live =SUM(COL) / =AVG(COL) formulas & +Total row
 * - Sort rows by column, Transpose grid, and convert Table straight into a Chart!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TableEditorDialog(
    edit: EditorViewModel.TableEdit,
    onSave: (TableItem) -> Unit,
    onMakeChart: ((TableItem, Int) -> Unit)? = null,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    var rows by remember(edit) { mutableIntStateOf(edit.item.rows) }
    var cols by remember(edit) { mutableIntStateOf(edit.item.cols) }
    var headerRow by remember(edit) { mutableStateOf(edit.item.headerRow) }
    var color by remember(edit) { mutableIntStateOf(edit.item.color) }
    val cells = remember(edit) {
        mutableStateListOf<String>().apply {
            val total = edit.item.rows * edit.item.cols
            for (i in 0 until total) add(edit.item.cells.getOrElse(i) { "" })
        }
    }
    var selRow by remember(edit) { mutableIntStateOf(edit.row.coerceIn(0, (edit.item.rows - 1).coerceAtLeast(0))) }
    var selCol by remember(edit) { mutableIntStateOf(edit.col.coerceIn(0, (edit.item.cols - 1).coerceAtLeast(0))) }
    var sortAsc by remember { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun cellIndex(r: Int, c: Int): Int = r * cols + c
    fun cellValue(r: Int, c: Int): String = cells.getOrElse(cellIndex(r, c)) { "" }
    fun setCellValue(r: Int, c: Int, value: String) {
        val idx = cellIndex(r, c)
        if (idx in cells.indices) cells[idx] = value
    }

    fun addRow() {
        if (rows >= 20) return
        repeat(cols) { cells.add("") }
        rows++
        selRow = rows - 1
    }

    fun removeRow() {
        if (rows <= 1) return
        repeat(cols) { if (cells.isNotEmpty()) cells.removeAt(cells.lastIndex) }
        rows--
        selRow = selRow.coerceIn(0, rows - 1)
    }

    fun addCol() {
        if (cols >= 12) return
        val next = ArrayList<String>(rows * (cols + 1))
        for (r in 0 until rows) {
            for (c in 0 until cols) next.add(cellValue(r, c))
            next.add("")
        }
        cells.clear()
        cells.addAll(next)
        cols++
        selCol = cols - 1
    }

    fun removeCol() {
        if (cols <= 1) return
        val next = ArrayList<String>(rows * (cols - 1))
        for (r in 0 until rows) {
            for (c in 0 until cols - 1) next.add(cellValue(r, c))
        }
        cells.clear()
        cells.addAll(next)
        cols--
        selCol = selCol.coerceIn(0, cols - 1)
    }

    fun sortBySelectedCol() {
        val startR = if (headerRow) 1 else 0
        if (rows - startR <= 1) return
        val rowData = (startR until rows).map { r ->
            (0 until cols).map { c -> cellValue(r, c) }
        }
        val sorted = rowData.sortedWith { a, b ->
            val sa = a[selCol].trim()
            val sb = b[selCol].trim()
            val na = TableEngine.extractNumeric(sa)
            val nb = TableEngine.extractNumeric(sb)
            val cmp = if (na != null && nb != null) na.compareTo(nb) else sa.lowercase().compareTo(sb.lowercase())
            if (sortAsc) cmp else -cmp
        }
        sortAsc = !sortAsc
        sorted.forEachIndexed { idx, rVals ->
            rVals.forEachIndexed { c, v -> setCellValue(startR + idx, c, v) }
        }
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun addTotalRow() {
        if (rows >= 20) return
        val newRow = ArrayList<String>(cols)
        val startR = if (headerRow) 1 else 0
        for (c in 0 until cols) {
            val hasNums = (startR until rows).any { r -> TableEngine.extractNumeric(cellValue(r, c)) != null }
            newRow += when {
                hasNums -> "=SUM(COL)"
                c == 0 -> "Total"
                else -> ""
            }
        }
        cells.addAll(newRow)
        rows++
        selRow = rows - 1
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun transpose() {
        if (rows > 12 || cols > 20) return
        val next = ArrayList<String>(rows * cols)
        for (c in 0 until cols) {
            for (r in 0 until rows) {
                next.add(cellValue(r, c))
            }
        }
        val oldRows = rows
        rows = cols
        cols = oldRows
        cells.clear()
        cells.addAll(next)
        selRow = selCol.coerceIn(0, rows - 1)
        selCol = 0
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun stepCell(delta: Int) {
        val total = (rows * cols).coerceAtLeast(1)
        val next = ((selRow * cols + selCol) + delta + total) % total
        selRow = next / cols
        selCol = next % cols
    }

    fun buildCurrentTable(): TableItem {
        val rowScale = rows.toFloat() / edit.item.rows.coerceAtLeast(1)
        val colScale = cols.toFloat() / edit.item.cols.coerceAtLeast(1)
        val nextW = (edit.item.w * colScale).coerceIn(220f, 1240f)
        val nextH = (edit.item.h * rowScale).coerceIn(96f, 1480f)
        return edit.item.copy(
            rows = rows,
            cols = cols,
            w = nextW,
            h = nextH,
            cells = cells.toList(),
            color = color,
            headerRow = headerRow,
        )
    }

    val accent by animateColorAsState(Color(color), spring(stiffness = 460f), label = "editTblAccent")
    val activeRaw = cellValue(selRow, selCol)
    val (activeEval, isFormula) = TableEngine.evaluateCell(rows, cols, cells, headerRow, selRow, selCol)
    val canConvertChart = remember(rows, cols, headerRow, cells.toList()) {
        TableEngine.extractChartData(buildCurrentTable(), selCol) != null
    }

    if (confirmDelete) {
        AppDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete table?") },
            text = { Text("This table will be removed from the page. You can restore it with Undo.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("Table Studio", fontWeight = FontWeight.Bold)
                    Text(
                        "${rows}×${cols} · R${selRow + 1} C${selCol + 1}" + if (isFormula) " · = $activeEval" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete table", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Direct Inline Editable Spreadsheet Grid!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 228.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.4.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .horizontalScroll(rememberScrollState())
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column {
                        for (r in 0 until rows) {
                            val isHdr = headerRow && r == 0
                            Row {
                                for (c in 0 until cols) {
                                    val isSel = r == selRow && c == selCol
                                    val raw = cellValue(r, c)
                                    val (evalText, cellFormula) = TableEngine.evaluateCell(rows, cols, cells, headerRow, r, c)
                                    val chk = TableEngine.parseCheckboxCell(raw)
                                    Box(
                                        modifier = Modifier
                                            .width(106.dp)
                                            .height(40.dp)
                                            .background(
                                                when {
                                                    isSel -> accent.copy(alpha = 0.18f)
                                                    isHdr -> accent.copy(alpha = 0.11f)
                                                    r % 2 == 1 -> accent.copy(alpha = 0.04f)
                                                    else -> Color.Transparent
                                                },
                                            )
                                            .border(
                                                width = if (isSel) 2.dp else 0.5.dp,
                                                color = if (isSel) accent else accent.copy(alpha = 0.26f),
                                            )
                                            .clickable {
                                                selRow = r
                                                selCol = c
                                            }
                                            .padding(horizontal = 7.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (isSel) {
                                            BasicTextField(
                                                value = raw,
                                                onValueChange = { setCellValue(r, c, it) },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (isHdr) FontWeight.Bold else FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                ),
                                                cursorBrush = SolidColor(accent),
                                                modifier = Modifier.fillMaxWidth(),
                                                decorationBox = { inner ->
                                                    if (raw.isEmpty()) {
                                                        Text(
                                                            if (isHdr) "Header…" else "Type…",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        } else if (chk != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.clickable {
                                                    setCellValue(r, c, TableEngine.toggleCheckbox(raw))
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                },
                                            ) {
                                                Text(
                                                    if (chk.first) "☑" else "☐",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (chk.first) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    chk.second.ifBlank { "Task" },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        textDecoration = if (chk.first) TextDecoration.LineThrough else TextDecoration.None,
                                                    ),
                                                    color = if (chk.first) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = evalText.ifBlank { if (isHdr) "H${c + 1}" else "·" },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isHdr || cellFormula) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    cellFormula -> accent
                                                    raw.isBlank() -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Cell Action Bar (Checklist, Formulas, Prev/Next)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppChip(
                        selected = TableEngine.isCheckboxCell(activeRaw),
                        onClick = {
                            setCellValue(selRow, selCol, TableEngine.toggleCheckbox(activeRaw))
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        label = "Check",
                        leadingIcon = { Icon(Icons.Outlined.CheckBox, null, Modifier.size(14.dp)) },
                        tint = ProButtonPalette.Emerald,
                    )
                    AppChip(
                        selected = activeRaw.trim().equals("=SUM(COL)", true),
                        onClick = { setCellValue(selRow, selCol, "=SUM(COL)") },
                        label = "Σ Sum",
                        leadingIcon = { Icon(Icons.Outlined.Functions, null, Modifier.size(14.dp)) },
                        tint = accent,
                    )
                    AppChip(
                        selected = activeRaw.trim().equals("=AVG(COL)", true),
                        onClick = { setCellValue(selRow, selCol, "=AVG(COL)") },
                        label = "Avg",
                        tint = ProButtonPalette.Violet,
                    )
                    AppChip(
                        selected = false,
                        onClick = { setCellValue(selRow, selCol, "") },
                        label = "Clear",
                    )
                    AppChip(selected = false, onClick = { stepCell(-1) }, label = "← Prev")
                    AppChip(selected = false, onClick = { stepCell(1) }, label = "Next →")
                }

                // Structure & Fun Power Tools Bar
                Text("STRUCTURE & QUICK TOOLS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppChip(selected = false, onClick = { addRow() }, label = "+ Row")
                    AppChip(selected = false, onClick = { removeRow() }, label = "− Row")
                    AppChip(selected = false, onClick = { addCol() }, label = "+ Col")
                    AppChip(selected = false, onClick = { removeCol() }, label = "− Col")
                    AppChip(
                        selected = false,
                        onClick = { sortBySelectedCol() },
                        label = if (sortAsc) "Sort A→Z" else "Sort Z→A",
                        leadingIcon = { Icon(Icons.Outlined.SwapVert, null, Modifier.size(14.dp)) },
                    )
                    AppChip(
                        selected = false,
                        onClick = { addTotalRow() },
                        label = "+ Total Row",
                        tint = accent,
                    )
                    AppChip(
                        selected = false,
                        onClick = { transpose() },
                        label = "Transpose",
                        leadingIcon = { Icon(Icons.Outlined.SyncAlt, null, Modifier.size(14.dp)) },
                    )
                    if (onMakeChart != null && canConvertChart) {
                        AppChip(
                            selected = true,
                            onClick = { onMakeChart(buildCurrentTable(), selCol) },
                            label = "Make Chart",
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ShowChart, null, Modifier.size(14.dp)) },
                            tint = ProButtonPalette.Violet,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Header row", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = headerRow, onCheckedChange = { headerRow = it })
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TABLE_ACCENT_PALETTE.forEach { c -> Swatch(c, c == color, 20) { color = c } }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(buildCurrentTable()) }) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
