package com.pronotes.app.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

private data class QuickTrackerTemplate(
    val title: String,
    val category: TrackerCategory,
    val target: Int,
    val unit: String,
)

private val QuickTrackerTemplates = listOf(
    QuickTrackerTemplate("Study Chapters", TrackerCategory.STUDY, 10, "chapters"),
    QuickTrackerTemplate("PDF Reading", TrackerCategory.READING, 100, "pages"),
    QuickTrackerTemplate("Exam Revision", TrackerCategory.EXAM, 12, "topics"),
    QuickTrackerTemplate("Daily Focus", TrackerCategory.HABIT, 7, "days"),
)

/**
 * Optional, upgraded In-App Progress Tracker dashboard card (disabled by default in Settings).
 * Features a circular radial overall progress ring, category filter chips, inline -1/+1/+5 and
 * 1-tap complete/reset actions, starter templates, milestone notes, and a 1-tap Hide button.
 */
@Composable
internal fun ProgressTrackerDashboardCard(
    pdfBooks: List<NotebookMeta>,
    onHideTracker: (() -> Unit)? = null,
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
    var filterCategory by remember { mutableStateOf<TrackerCategory?>(null) }
    var editingGoal by remember { mutableStateOf<TrackerGoal?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var trophyTaps by remember { mutableIntStateOf(0) }

    val availableCategories = remember(goals) { goals.map { it.category }.distinct() }
    val activeFilter = if (filterCategory in availableCategories) filterCategory else null
    val visibleGoals = remember(goals, activeFilter) {
        if (activeFilter == null) goals else goals.filter { it.category == activeFilter }
    }

    val overall = remember(goals) { ProgressTrackerEngine.overallCompletion(goals) }
    val completedCount = remember(goals) { goals.count { it.isCompleted } }
    val allDone = goals.isNotEmpty() && completedCount == goals.size
    val animatedOverall by animateFloatAsState(
        targetValue = overall,
        animationSpec = tween(if (reduceMotion) 0 else 420),
        label = "trackerOverall",
    )

    val cardShape = RoundedCornerShape(24.dp)
    Surface(
        shape = cardShape,
        color = scheme.surface.copy(alpha = if (dark) 0.92f else 0.98f),
        border = BorderStroke(
            width = 1.1.dp,
            color = if (allDone) {
                Color(0xFF10B981).copy(alpha = 0.50f)
            } else {
                scheme.outlineVariant.copy(alpha = if (dark) 0.34f else 0.48f)
            },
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
            // Header row: Circular Progress Ring + Serif Title + Track CTA + Hide + Collapse
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Radial progress ring gauge (4-tap easter egg)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            trophyTaps++
                            if (trophyTaps >= 4) {
                                trophyTaps = 0
                                eggStore.trigger(EasterEggCatalog.TRACKER_CHAMPION_SECRET)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val ringTrack = scheme.onSurface.copy(alpha = if (dark) 0.14f else 0.09f)
                    val ringStart = if (allDone) Color(0xFF10B981) else scheme.primary
                    val ringEnd = if (allDone) Color(0xFFF59E0B) else StudioPrism.mint(dark)
                    Canvas(modifier = Modifier.size(44.dp)) {
                        val strokePx = 4.dp.toPx()
                        val inset = strokePx * 0.5f + 1f
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        drawArc(
                            color = ringTrack,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        if (animatedOverall > 0.005f) {
                            drawArc(
                                brush = Brush.sweepGradient(listOf(ringStart, ringEnd, ringStart)),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedOverall.coerceIn(0f, 1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                    if (allDone) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "All goals completed",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(19.dp),
                        )
                    } else {
                        Text(
                            text = "${(overall * 100f).roundToInt()}%",
                            style = ProFontVoice.microMeta().copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = scheme.onSurface,
                        )
                    }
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
                            "OPTIONAL · PICK A TEMPLATE OR ADD A GOAL"
                        } else {
                            "$completedCount/${goals.size} COMPLETED · ${goals.size - completedCount} ACTIVE"
                        },
                        style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                        color = if (allDone) Color(0xFF10B981) else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                        text = "New",
                        style = ProFontVoice.actionLabel().copy(fontSize = 12.sp),
                        color = scheme.primary,
                    )
                }

                if (onHideTracker != null) {
                    IconButton(
                        onClick = onHideTracker,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Hide tracker",
                            tint = scheme.onSurfaceVariant.copy(alpha = 0.78f),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse tracker" else "Expand tracker",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Category filter pills when multiple categories are tracked
                    if (availableCategories.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterPill(
                                label = "All (${goals.size})",
                                active = activeFilter == null,
                                accent = scheme.primary,
                                onClick = { filterCategory = null },
                            )
                            availableCategories.forEach { cat ->
                                val count = goals.count { it.category == cat }
                                FilterPill(
                                    label = "${cat.label} ($count)",
                                    active = activeFilter == cat,
                                    accent = Color(cat.defaultAccentArgb),
                                    onClick = { filterCategory = cat },
                                )
                            }
                        }
                    }

                    if (visibleGoals.isEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Start with a quick preset or tap New to create a custom goal:",
                                style = ProFontVoice.whisperItalic(),
                                color = scheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QuickTrackerTemplates.forEach { tpl ->
                                    val accent = Color(tpl.category.defaultAccentArgb)
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(accent.copy(alpha = if (dark) 0.16f else 0.09f))
                                            .border(1.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                trackerStore.addGoal(
                                                    title = tpl.title,
                                                    category = tpl.category,
                                                    target = tpl.target,
                                                    unit = tpl.unit,
                                                    current = 0,
                                                )
                                            }
                                            .padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = accent, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "${tpl.title} (${tpl.target} ${tpl.unit})",
                                            style = ProFontVoice.actionLabel().copy(fontSize = 11.5.sp),
                                            color = scheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            visibleGoals.forEach { goal ->
                                TrackerGoalInlineRow(
                                    goal = goal,
                                    dark = dark,
                                    reduceMotion = reduceMotion,
                                    onStep = { delta ->
                                        val justCompleted = trackerStore.stepProgress(goal.id, delta)
                                        if (justCompleted) {
                                            eggStore.trigger(EasterEggCatalog.TRACKER_CHAMPION_SECRET)
                                        }
                                    },
                                    onToggleComplete = {
                                        val justCompleted = trackerStore.toggleComplete(goal.id)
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
    }

    if (showCreateDialog) {
        TrackerEditorDialog(
            initial = null,
            pdfBooks = pdfBooks,
            onDismiss = { showCreateDialog = false },
            onSave = { title, category, current, target, unit, accentArgb, linkedPdfId, note ->
                trackerStore.addGoal(
                    title = title,
                    category = category,
                    target = target,
                    unit = unit,
                    current = current,
                    accentArgb = accentArgb,
                    linkedPdfId = linkedPdfId,
                    note = note,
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
            onSave = { title, category, current, target, unit, accentArgb, _, note ->
                val wasDone = targetGoal.isCompleted
                trackerStore.updateGoal(
                    id = targetGoal.id,
                    title = title,
                    category = category,
                    current = current,
                    target = target,
                    unit = unit,
                    accentArgb = accentArgb,
                    note = note,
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
private fun FilterPill(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) accent else scheme.surfaceContainerHigh)
            .border(1.dp, if (active) accent else scheme.outlineVariant.copy(alpha = 0.40f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            style = ProFontVoice.actionLabel().copy(fontSize = 11.sp),
            color = if (active) Color.White else scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TrackerGoalInlineRow(
    goal: TrackerGoal,
    dark: Boolean,
    reduceMotion: Boolean,
    onStep: (Int) -> Unit,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = Color(goal.accentArgb)
    val doneGreen = Color(0xFF10B981)
    val barColor = if (goal.isCompleted) doneGreen else accent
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
                if (dark) scheme.surfaceContainerHigh.copy(alpha = 0.72f)
                else barColor.copy(alpha = 0.055f),
            )
            .border(1.dp, barColor.copy(alpha = if (dark) 0.28f else 0.22f), rowShape)
            .clickable(interactionSource = rowSrc, indication = null, onClick = onEdit)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1-tap toggle complete / reset check circle
            Icon(
                imageVector = if (goal.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (goal.isCompleted) "Reset goal" else "Mark complete",
                tint = if (goal.isCompleted) doneGreen else accent.copy(alpha = 0.75f),
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleComplete),
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = goal.category.label.uppercase(),
                    style = ProFontVoice.microMeta().copy(fontSize = 9.sp),
                    color = barColor,
                )
                Text(
                    text = goal.title,
                    style = ProFontVoice.bookTitle().copy(fontSize = 14.5.sp),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (goal.note.isNotBlank()) {
                    Text(
                        text = goal.note,
                        style = ProFontVoice.whisperItalic().copy(fontSize = 11.5.sp),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Inline quick buttons (-1, +1, and +5 when target >= 10)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(27.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurface.copy(alpha = if (dark) 0.12f else 0.07f))
                        .clickable(enabled = goal.safeCurrent > 0) { onStep(-1) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease progress",
                        tint = if (goal.safeCurrent > 0) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(14.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(27.dp)
                        .clip(CircleShape)
                        .background(barColor.copy(alpha = if (goal.isCompleted) 0.25f else 0.92f))
                        .clickable(enabled = !goal.isCompleted) { onStep(+1) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase progress",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (goal.safeTarget >= 10 && !goal.isCompleted) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(barColor.copy(alpha = if (dark) 0.22f else 0.14f))
                            .border(0.8.dp, barColor.copy(alpha = 0.45f), CircleShape)
                            .clickable { onStep(+5) }
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+5",
                            style = ProFontVoice.metricMono().copy(fontSize = 10.sp),
                            color = barColor,
                        )
                    }
                }
            }
        }

        // Progress bar + tabular value/percent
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
                        .background(barColor),
                )
            }
            Text(
                text = "${goal.safeCurrent}/${goal.safeTarget} ${goal.unit} · ${goal.percent}%",
                style = ProFontVoice.microMeta().copy(fontSize = 9.5.sp),
                color = barColor,
                maxLines = 1,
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
        note: String,
    ) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var note by remember(initial) { mutableStateOf(initial?.note ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: TrackerCategory.STUDY) }
    var targetText by remember(initial) { mutableStateOf((initial?.safeTarget ?: 20).toString()) }
    var currentValue by remember(initial) { mutableFloatStateOf((initial?.safeCurrent ?: 0).toFloat()) }
    var currentText by remember(initial) { mutableStateOf((initial?.safeCurrent ?: 0).toString()) }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: "pages") }
    var accentArgb by remember(initial) { mutableLongStateOf(initial?.accentArgb ?: TrackerCategory.STUDY.defaultAccentArgb) }
    var linkedPdfId by remember(initial) { mutableStateOf(initial?.linkedPdfId) }

    val parsedTarget = (targetText.toIntOrNull() ?: 1).coerceIn(1, 100_000)
    val clampedCurrent = currentValue.roundToInt().coerceIn(0, parsedTarget)
    val accentColor = Color(accentArgb)

    fun setCurrentSynced(next: Int) {
        val c = next.coerceIn(0, parsedTarget)
        currentValue = c.toFloat()
        currentText = c.toString()
    }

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

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text("Milestone note (optional)", style = ProFontVoice.bodyClean()) },
                    placeholder = { Text("e.g., Finish before Friday quiz") },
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
                        onValueChange = { setCurrentSynced(it.roundToInt()) },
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
                                    .clickable { setCurrentSynced(clampedCurrent + step) }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, style = ProFontVoice.metricMono().copy(fontSize = 11.sp), color = accentColor)
                            }
                        }
                    }
                }

                // Current, Target & Unit row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { next ->
                            val digits = next.filter { it.isDigit() }.take(5)
                            currentText = digits
                            digits.toIntOrNull()?.let { currentValue = it.coerceIn(0, parsedTarget).toFloat() }
                        },
                        label = { Text("Done") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f),
                    )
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
                        modifier = Modifier.weight(1.1f),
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
                        note,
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
