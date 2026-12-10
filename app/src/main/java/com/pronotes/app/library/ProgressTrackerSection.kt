package com.pronotes.app.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.ProgressTrackerEngine
import com.pronotes.app.data.ProgressTrackerStore
import com.pronotes.app.data.TrackerCategory
import com.pronotes.app.data.TrackerGoal
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.EasterEggCatalog
import com.pronotes.app.ui.EasterEggStore
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.ProFontVoice
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.tactilePressScale
import kotlin.math.roundToInt

private val TrackerAccentSwatches = listOf(
    0xFF3B82F6L,
    0xFFF59E0BL,
    0xFF10B981L,
    0xFFEC4899L,
    0xFF8B5CF6L,
    0xFFEF4444L,
    0xFF06B6D4L,
)

/**
 * Interactive In-App Progress Tracker dashboard section displayed on the Documents home screen.
 * Allows users to update progress inline with +/- buttons, inspect overall completion, or open
 * the rich slider editor to log milestones and add new goals inside the app itself.
 */
@Composable
internal fun ProgressTrackerDashboardCard(
    pdfBooks: List<NotebookMeta>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val trackerStore = remember(context) { ProgressTrackerStore.get(context) }
    val eggStore = remember(context) { EasterEggStore.get(context) }
    val goals by trackerStore.goals.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val reduceMotion = LocalReduceMotion.current

    var expanded by remember { mutableStateOf(true) }
    var editingGoal by remember { mutableStateOf<TrackerGoal?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var trophyTaps by remember { mutableIntStateOf(0) }

    val overall = remember(goals) { ProgressTrackerEngine.overallCompletion(goals) }
    val completedCount = remember(goals) { goals.count { it.isCompleted } }
    val animatedOverall by animateFloatAsState(
        targetValue = overall,
        animationSpec = tween(if (reduceMotion) 0 else 420),
        label = "trackerOverall",
    )

    val cardShape = RoundedCornerShape(24.dp)
    Surface(
        shape = cardShape,
        color = scheme.surface.copy(alpha = if (dark) 0.90f else 0.96f),
        border = BorderStroke(
            width = 1.1.dp,
            color = scheme.outlineVariant.copy(alpha = if (dark) 0.34f else 0.48f),
        ),
        shadowElevation = if (dark) 2.dp else 4.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row: Serif Title + Mono Completion Counter + Add Button + Collapse
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    scheme.primary.copy(alpha = if (dark) 0.28f else 0.16f),
                                    StudioPrism.mint(dark).copy(alpha = if (dark) 0.22f else 0.12f),
                                ),
                            ),
                        )
                        .clickable {
                            trophyTaps++
                            if (trophyTaps >= 4) {
                                trophyTaps = 0
                                eggStore.trigger(EasterEggCatalog.TRACKER_CHAMPION_SECRET)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (goals.isNotEmpty() && completedCount == goals.size) {
                            Icons.Rounded.EmojiEvents
                        } else {
                            Icons.Rounded.TrackChanges
                        },
                        contentDescription = "Progress Tracker",
                        tint = if (goals.isNotEmpty() && completedCount == goals.size) Color(0xFFF59E0B) else scheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Progress Tracker",
                        style = ProFontVoice.sectionEditorial().copy(fontSize = 18.sp),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (goals.isEmpty()) {
                            "TAP + TO SET YOUR FIRST GOAL"
                        } else {
                            "${(overall * 100f).roundToInt()}% OVERALL · $completedCount/${goals.size} DONE"
                        },
                        style = ProFontVoice.microMeta(),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                val addSrc = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .tactilePressScale(addSrc, pressedScale = 0.94f)
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = if (dark) 0.24f else 0.12f))
                        .border(1.dp, scheme.primary.copy(alpha = 0.42f), CircleShape)
                        .clickable(interactionSource = addSrc, indication = null) { showCreateDialog = true }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add tracker", tint = scheme.primary, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Track",
                        style = ProFontVoice.actionLabel().copy(fontSize = 12.sp),
                        color = scheme.primary,
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse tracker" else "Expand tracker",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Overall completion bar
            if (goals.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurface.copy(alpha = if (dark) 0.12f else 0.08f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedOverall.coerceIn(0.02f, 1f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(scheme.primary, StudioPrism.mint(dark)),
                                ),
                            ),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                if (goals.isEmpty()) {
                    Text(
                        text = "Track study chapters, reading pages, or exam milestones right here — tap Track to add one.",
                        style = ProFontVoice.whisperItalic(),
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        goals.forEach { goal ->
                            TrackerGoalInlineRow(
                                goal = goal,
                                dark = dark,
                                reduceMotion = reduceMotion,
                                onDecrement = { trackerStore.stepProgress(goal.id, -1) },
                                onIncrement = {
                                    val justCompleted = trackerStore.stepProgress(goal.id, +1)
                                    if (justCompleted) {
                                        eggStore.trigger(EasterEggCatalog.TRACKER_CHAMPION_SECRET)
                                    }
                                },
                                onEdit = { editingGoal = goal },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TrackerEditorDialog(
            initial = null,
            pdfBooks = pdfBooks,
            onDismiss = { showCreateDialog = false },
            onSave = { title, category, current, target, unit, accentArgb, linkedPdfId ->
                trackerStore.addGoal(
                    title = title,
                    category = category,
                    target = target,
                    unit = unit,
                    current = current,
                    accentArgb = accentArgb,
                    linkedPdfId = linkedPdfId,
                )
                showCreateDialog = false
            },
            onDelete = null,
        )
    }

    editingGoal?.let { targetGoal ->
        TrackerEditorDialog(
            initial = targetGoal,
            pdfBooks = pdfBooks,
            onDismiss = { editingGoal = null },
            onSave = { title, category, current, target, unit, accentArgb, _ ->
                val wasDone = targetGoal.isCompleted
                trackerStore.updateGoal(
                    id = targetGoal.id,
                    title = title,
                    category = category,
                    current = current,
                    target = target,
                    unit = unit,
                    accentArgb = accentArgb,
                )
                editingGoal = null
                if (!wasDone && current >= target.coerceAtLeast(1)) {
                    eggStore.trigger(EasterEggCatalog.TRACKER_CHAMPION_SECRET)
                }
            },
            onDelete = {
                trackerStore.deleteGoal(targetGoal.id)
                editingGoal = null
            },
        )
    }
}

@Composable
private fun TrackerGoalInlineRow(
    goal: TrackerGoal,
    dark: Boolean,
    reduceMotion: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEdit: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = Color(goal.accentArgb)
    val animatedFrac by animateFloatAsState(
        targetValue = goal.fraction,
        animationSpec = tween(if (reduceMotion) 0 else 280),
        label = "goalFrac_${goal.id}",
    )
    val rowShape = RoundedCornerShape(16.dp)
    val rowSrc = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(
                if (dark) scheme.surfaceContainerHigh.copy(alpha = 0.70f)
                else accent.copy(alpha = 0.055f),
            )
            .border(1.dp, accent.copy(alpha = if (dark) 0.28f else 0.22f), rowShape)
            .clickable(interactionSource = rowSrc, indication = null, onClick = onEdit)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = goal.category.label.uppercase(),
                        style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                        color = accent,
                    )
                    if (goal.isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Completed",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Text(
                    text = goal.title,
                    style = ProFontVoice.bookTitle().copy(fontSize = 14.5.sp),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Crisp inline progress counter + tactile -/+ buttons
            Text(
                text = "${goal.safeCurrent}/${goal.safeTarget} ${goal.unit}",
                style = ProFontVoice.metricMono().copy(fontSize = 11.sp),
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurface.copy(alpha = if (dark) 0.12f else 0.07f))
                        .clickable(enabled = goal.safeCurrent > 0, onClick = onDecrement),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease progress",
                        tint = if (goal.safeCurrent > 0) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(15.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (goal.isCompleted) 0.25f else 0.92f))
                        .clickable(enabled = !goal.isCompleted, onClick = onIncrement),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase progress",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        // Progress bar + mono percent
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(scheme.onSurface.copy(alpha = if (dark) 0.14f else 0.09f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFrac.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (goal.isCompleted) Color(0xFF10B981) else accent),
                )
            }
            Text(
                text = "${goal.percent}%",
                style = ProFontVoice.microMeta().copy(fontSize = 10.sp),
                color = if (goal.isCompleted) Color(0xFF10B981) else accent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackerEditorDialog(
    initial: TrackerGoal?,
    pdfBooks: List<NotebookMeta>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: TrackerCategory,
        current: Int,
        target: Int,
        unit: String,
        accentArgb: Long,
        linkedPdfId: String?,
    ) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: TrackerCategory.STUDY) }
    var targetText by remember(initial) { mutableStateOf((initial?.safeTarget ?: 20).toString()) }
    var currentValue by remember(initial) { mutableFloatStateOf((initial?.safeCurrent ?: 0).toFloat()) }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: "pages") }
    var accentArgb by remember(initial) { mutableLongStateOf(initial?.accentArgb ?: TrackerCategory.STUDY.defaultAccentArgb) }
    var linkedPdfId by remember(initial) { mutableStateOf(initial?.linkedPdfId) }

    val parsedTarget = (targetText.toIntOrNull() ?: 1).coerceIn(1, 100_000)
    val clampedCurrent = currentValue.roundToInt().coerceIn(0, parsedTarget)
    val accentColor = Color(accentArgb)

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (initial == null) "New Progress Tracker" else "Update Progress",
                    style = ProFontVoice.sectionEditorial(),
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete tracker", tint = scheme.error, modifier = Modifier.size(19.dp))
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal title", style = ProFontVoice.bodyClean()) },
                    placeholder = { Text("e.g., Organic Chemistry Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Interactive Progress Slider + Quick Increment Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("CURRENT PROGRESS", style = ProFontVoice.microMeta(), color = scheme.onSurfaceVariant)
                        Text(
                            text = "$clampedCurrent / $parsedTarget $unit (${((clampedCurrent.toFloat() / parsedTarget) * 100f).roundToInt()}%)",
                            style = ProFontVoice.metricMono(),
                            color = accentColor,
                        )
                    }
                    Slider(
                        value = clampedCurrent.toFloat(),
                        onValueChange = { currentValue = it },
                        valueRange = 0f..parsedTarget.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(-5, -1, +1, +5, +10).forEach { step ->
                            val label = if (step > 0) "+$step" else "$step"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = if (step > 0) 0.15f else 0.08f))
                                    .clickable {
                                        currentValue = (clampedCurrent + step).coerceIn(0, parsedTarget).toFloat()
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, style = ProFontVoice.metricMono().copy(fontSize = 11.sp), color = accentColor)
                            }
                        }
                    }
                }

                // Target & Unit row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { next ->
                            val digits = next.filter { it.isDigit() }.take(5)
                            targetText = digits
                        },
                        label = { Text("Target") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it.take(18) },
                        label = { Text("Unit") },
                        placeholder = { Text("pages") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Category chips
                Text("CATEGORY", style = ProFontVoice.microMeta(), color = scheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrackerCategory.entries.forEach { cat ->
                        val active = category == cat
                        val catCol = Color(cat.defaultAccentArgb)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) catCol else scheme.surfaceContainerHigh)
                                .clickable {
                                    category = cat
                                    if (initial == null) accentArgb = cat.defaultAccentArgb
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = cat.label,
                                style = ProFontVoice.actionLabel().copy(fontSize = 11.5.sp),
                                color = if (active) Color.White else scheme.onSurface,
                            )
                        }
                    }
                }

                // Optional quick preset from imported PDFs when creating
                if (initial == null && pdfBooks.isNotEmpty()) {
                    Text("IMPORT FROM PDF BOOK", style = ProFontVoice.microMeta(), color = scheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pdfBooks.take(6).forEach { pdf ->
                            val picked = linkedPdfId == pdf.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) accentColor.copy(alpha = 0.20f) else scheme.surfaceContainerHigh)
                                    .border(
                                        1.dp,
                                        if (picked) accentColor else scheme.outlineVariant.copy(alpha = 0.35f),
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        linkedPdfId = pdf.id
                                        title = pdf.title
                                        category = TrackerCategory.READING
                                        targetText = pdf.pageCount.coerceAtLeast(1).toString()
                                        unit = "pages"
                                        accentArgb = TrackerCategory.READING.defaultAccentArgb
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "${pdf.title.take(18)} (${pdf.pageCount}p)",
                                    style = ProFontVoice.microMeta().copy(fontSize = 10.5.sp),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Color accents
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TrackerAccentSwatches.forEach { argb ->
                        val selected = accentArgb == argb
                        Box(
                            modifier = Modifier
                                .size(if (selected) 28.dp else 24.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) scheme.onSurface else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape,
                                )
                                .clickable { accentArgb = argb },
                        )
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
                    onSave(
                        title.ifBlank { "${category.label} Goal" },
                        category,
                        clampedCurrent,
                        parsedTarget,
                        unit.ifBlank { "steps" },
                        accentArgb,
                        linkedPdfId,
                    )
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
            ) {
                Text(if (initial == null) "Create" else "Save", style = ProFontVoice.actionLabel(), color = Color.White)
            }
        },
    )
}
