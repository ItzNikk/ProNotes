package com.pronotes.app.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ControlPointDuplicate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.pronotes.app.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.CropSquare
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSliderRow
import com.pronotes.app.ui.AppContextMenu
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.AppToggle
import com.pronotes.app.ui.ColorEditorDialog
import com.pronotes.app.ui.LocalReduceEffects
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.LocalStudioPrismUi
import com.pronotes.app.ui.ShapeGlyph
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.ProIconView
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.tactilePressScale
import com.pronotes.app.ui.ToolGlyph
import com.pronotes.app.ui.appPillShape
import com.pronotes.app.ui.craftTouchWave
import kotlin.math.roundToInt

/** Launches the radial Quick Colour Wheel overlay anchored at a screen/canvas [Offset]. */
val LocalQuickColorWheelLauncher = androidx.compose.runtime.staticCompositionLocalOf<((Offset) -> Unit)?> { null }

/** Target page/screen location for the empty-page Quick Insert popover. */
@Immutable
data class QuickInsertRequest(
    val page: Int,
    val x: Float,
    val y: Float,
    val screenX: Float,
    val screenY: Float,
)

/**
 * Floating contextual action bar anchored to the current Selection (Lasso) bounds.
 * Keeps every touch target at least 48 dp and supports keyboard navigation and ink-to-text conversion.
 */
@Composable
fun SelectionMenu(
    vm: EditorViewModel,
    areaSize: IntSize,
    onDuplicate: () -> Unit,
    onColor: (Int) -> Unit,
    keep: (() -> Unit) -> Unit,
    onShareImage: () -> Unit,
    onConvertToText: (Long) -> Unit = {},
    onUpdateSelectionIds: (Set<Long>) -> Unit = {},
    transformEnabled: Boolean = false,
    onToggleTransform: () -> Unit = {},
) {
    var colors by remember { mutableStateOf(false) }
    var fontPickerOpen by remember { mutableStateOf(false) }
    var shapeEditorOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember(vm) { mutableStateOf<Pair<String, Set<Long>>?>(null) }
    pendingDelete?.let { (pageId, ids) ->
        ConfirmEditorDeletion(
            title = "Delete selection?",
            message = "The selected items will be removed. You can bring them back with Undo.",
            onDismiss = { pendingDelete = null },
            onDelete = { vm.deletePageItems(pageId, ids) },
        )
    }
    val naturalStrip = com.pronotes.app.ui.LocalNatural.current
    val stripInk = if (naturalStrip) Color(0xFF442632) else Color.White
    val fg = MaterialTheme.colorScheme.onSurface
    val mutedFg = MaterialTheme.colorScheme.onSurfaceVariant
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val reduceEffects = LocalReduceEffects.current
    val maxMenuW = if (areaSize.width > 0) (areaSize.width / density - 24f).coerceAtLeast(220f).dp else 580.dp

    val cutLabel = stringResource(R.string.selection_cut)
    val copyLabel = stringResource(R.string.selection_copy)
    val dupLabel = stringResource(R.string.selection_duplicate)
    val colourLabel = stringResource(R.string.selection_colour)
    val moreLabel = stringResource(R.string.selection_more)
    val deleteLabel = stringResource(R.string.selection_delete)
    val editableText = vm.selectedTextItem()
    val hasInkSelected = remember(vm.selection, vm.selectionPage, vm.pages) {
        vm.pages.getOrNull(vm.selectionPage)?.items?.any { it.id in vm.selection && it is InkItem } == true
    }
    val hasEditableShape = remember(vm.selection, vm.selectionPage, vm.pages, vm.readOnly) {
        vm.selectionHasEditableShape()
    }
    val hasClipboard = vm.hasAnyClipboardContent()
    val quickRecolorDots = remember {
        listOf(
            0xFF18181B.toInt(),
            0xFF2563EB.toInt(),
            0xFFDC2626.toInt(),
            0xFF16A34A.toInt(),
            0xFF7C3AED.toInt(),
        )
    }

    fun tick() = haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)

    AppSurface(
        role = SurfaceRole.Chrome,
        containerColor = if (darkTheme) Color(0xF7141822) else Color(0xF2FFFFFF),
        contentColor = fg,
        shape = RoundedCornerShape(22.dp),
        borderColor = if (darkTheme) Color.Black else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        shadowElevation = if (reduceEffects) 0.dp else 7.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        modifier = Modifier.widthIn(max = maxMenuW),
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (editableText != null) {
                    SelectionActionIcon(
                        label = "Edit text",
                        onClick = {
                            tick()
                            vm.openInlineTextBox(vm.selectionPage, editableText.x, editableText.y, editableText)
                        },
                    ) {
                        Icon(Icons.Outlined.Keyboard, contentDescription = null, Modifier.size(20.dp), tint = ProButtonPalette.Emerald)
                    }
                }
                SelectionActionIcon(
                    label = if (transformEnabled) "Done resizing" else "Resize & rotate",
                    onClick = {
                        tick()
                        onToggleTransform()
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (!transformEnabled) fg.copy(alpha = 0.06f) else if (naturalStrip) Color(0xFFFFDC69) else ProButtonPalette.ElectricBlue)
                            .padding(horizontal = if (transformEnabled) 10.dp else 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            com.pronotes.app.ui.TransformSelectionIcon(
                                tint = if (transformEnabled) stripInk else fg,
                                modifier = Modifier.size(19.dp),
                            )
                            if (transformEnabled) {
                                Text("Done", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = stripInk)
                            }
                        }
                    }
                }
                if (hasEditableShape) {
                    SelectionActionIcon(
                        label = "Edit shape",
                        onClick = {
                            tick()
                            shapeEditorOpen = true
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ProButtonPalette.Violet.copy(alpha = 0.14f))
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                ShapeGlyph(
                                    kind = ShapeKind.STAR,
                                    tint = ProButtonPalette.Violet,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    "Shape",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ProButtonPalette.Violet,
                                )
                            }
                        }
                    }
                }
                SelectionActionIcon(label = cutLabel, onClick = { tick(); vm.cutSelection() }) {
                    Icon(Icons.Outlined.ContentCut, contentDescription = null, Modifier.size(19.dp), tint = fg)
                }
                SelectionActionIcon(label = copyLabel, onClick = { tick(); vm.copySelection() }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, Modifier.size(19.dp), tint = fg)
                }
                if (hasClipboard) {
                    SelectionActionIcon(
                        label = "Paste",
                        onClick = {
                            tick()
                            val r = vm.selectionUnion()
                            val px = (r?.right ?: 160f) + 24f
                            val py = r?.top ?: 160f
                            vm.pasteAt(vm.selectionPage, px, py) { _, _ -> }
                        },
                    ) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, Modifier.size(19.dp), tint = fg)
                    }
                }
                SelectionActionIcon(label = dupLabel, onClick = { tick(); onDuplicate() }) {
                    Icon(Icons.Outlined.ControlPointDuplicate, contentDescription = null, Modifier.size(19.dp), tint = fg)
                }
                Box(Modifier.padding(horizontal = 3.dp).width(1.dp).height(20.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    quickRecolorDots.forEach { argb ->
                        val dotWaveKey = remember(argb) { Any() }
                        val dotInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .craftTouchWave(dotWaveKey)
                                .size(20.dp)
                                .tactilePressScale(dotInteraction, pressedScale = 0.84f)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(1.2.dp, fg.copy(alpha = 0.22f), CircleShape)
                                .clickable(interactionSource = dotInteraction, indication = null) {
                                    tick()
                                    onColor(argb)
                                },
                        )
                    }
                }
                SelectionActionIcon(label = colourLabel, onClick = { tick(); colors = true }) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, Modifier.size(19.dp), tint = fg)
                }
                SelectionActionIcon(label = "Font", onClick = { tick(); fontPickerOpen = true }) {
                    Icon(Icons.Outlined.FontDownload, contentDescription = null, Modifier.size(19.dp), tint = ProButtonPalette.ElectricBlue)
                }
                if (hasInkSelected) {
                    SelectionActionIcon(label = "Convert to text", onClick = { tick(); vm.convertSelectionToText(onConvertToText) }) {
                        Icon(Icons.Outlined.TextFields, contentDescription = null, Modifier.size(19.dp), tint = ProButtonPalette.ElectricBlue)
                    }
                }
                SelectionActionIcon(label = "Save as sticker", onClick = { vm.saveSelectionAsSticker() }) {
                    ProIconView(ProIcon.STICKER, ProButtonPalette.MagentaPink, Modifier.size(19.dp), ink = ProButtonPalette.MagentaPink)
                }
                SelectionActionIcon(label = "Share", onClick = onShareImage) {
                    Icon(Icons.Outlined.IosShare, contentDescription = null, Modifier.size(19.dp), tint = fg)
                }
                SelectionActionIcon(label = stringResource(R.string.selection_link), onClick = { vm.startLinkFromSelection() }) {
                    Icon(Icons.Outlined.Link, contentDescription = null, Modifier.size(19.dp), tint = fg)
                }
                val (anyLocked, allLocked) = vm.selectionLockState()
                SelectionActionIcon(
                    label = if (allLocked) "Unlock" else "Lock",
                    onClick = {
                        tick()
                        keep { vm.toggleSelectionLock() }
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (allLocked) Color(0xFFF59E0B)
                                else if (anyLocked) Color(0x2EF59E0B)
                                else fg.copy(alpha = 0.06f),
                            )
                            .padding(horizontal = if (anyLocked) 8.dp else 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = if (anyLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (allLocked) Color.White else if (anyLocked) Color(0xFFD97706) else fg,
                            )
                            if (anyLocked) {
                                Text(
                                    text = if (allLocked) "Locked" else "Mixed",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allLocked) Color.White else Color(0xFFD97706),
                                )
                            }
                        }
                    }
                }
                Box {
                    SelectionActionIcon(label = moreLabel, onClick = { moreOpen = true }) {
                        ProIconView(ProIcon.MORE, mutedFg, Modifier.size(19.dp))
                    }
                    AppContextMenu(
                        expanded = moreOpen,
                        onDismissRequest = { moreOpen = false },
                        items = buildList {
                            if (vm.selectionLinks().isNotEmpty()) {
                                add(
                                    AppMenuItem(
                                        stringResource(R.string.selection_unlink),
                                        destructive = true,
                                    ) {
                                        vm.unlinkSelection()
                                    },
                                )
                            }
                            add(
                                AppMenuItem(
                                    "Save as sticker",
                                    icon = { ProIconView(ProIcon.STICKER, ProButtonPalette.MagentaPink, Modifier.size(18.dp), ink = ProButtonPalette.MagentaPink) },
                                ) {
                                    vm.saveSelectionAsSticker()
                                },
                            )
                            add(
                                AppMenuItem(
                                    "Copy handwriting as text",
                                    icon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, Modifier.size(18.dp)) },
                                ) {
                                    vm.copySelectionAsText()
                                },
                            )
                            add(
                                AppMenuItem(
                                    stringResource(R.string.sheet_lasso_convert),
                                    icon = { Icon(Icons.Outlined.TextFields, contentDescription = null, Modifier.size(18.dp)) },
                                ) {
                                    vm.convertSelectionToText(onConvertToText)
                                },
                            )
                            add(AppMenuItem("Add attached comment") { vm.addSelectionComment() })
                            add(
                                AppMenuItem("Flip horizontally", icon = { Icon(Icons.Outlined.Flip, contentDescription = null, Modifier.size(18.dp)) }) {
                                    keep { vm.flipSelection() }
                                },
                            )
                            add(
                                AppMenuItem("Bring to front", icon = { Icon(Icons.Outlined.FlipToFront, contentDescription = null, Modifier.size(18.dp)) }) {
                                    keep { vm.arrange(true) }
                                },
                            )
                            add(
                                AppMenuItem("Send to back", icon = { Icon(Icons.Outlined.FlipToBack, contentDescription = null, Modifier.size(18.dp)) }) {
                                    keep { vm.arrange(false) }
                                },
                            )
                            add(
                                AppMenuItem("Save as screenshot", icon = { Icon(Icons.Outlined.Image, contentDescription = null, Modifier.size(18.dp)) }) {
                                    vm.saveSelectionScreenshot()
                                },
                            )
                        },
                    )
                }
                Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(20.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)))
                SelectionActionIcon(
                    label = deleteLabel,
                    onClick = {
                        vm.pages.getOrNull(vm.selectionPage)?.let { page ->
                            if (vm.selection.isNotEmpty()) pendingDelete = page.id to vm.selection.toSet()
                        }
                    },
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (colors) {
        ColorEditorDialog(0xFF1B1F2A.toInt(), PenPalette, vm.recentColors(), onDismiss = { colors = false }) { picked ->
            onColor(picked)
            colors = false
        }
    }
    if (fontPickerOpen) {
        LassoFontPickerDialog(
            vm = vm,
            keep = keep,
            onConvertToText = onConvertToText,
            onDismiss = { fontPickerOpen = false },
        )
    }
    if (shapeEditorOpen) {
        LassoShapeEditorDialog(
            vm = vm,
            transformEnabled = transformEnabled,
            onToggleTransform = onToggleTransform,
            keep = keep,
            onUpdateSelectionIds = onUpdateSelectionIds,
            onDismiss = { shapeEditorOpen = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LassoShapeEditorDialog(
    vm: EditorViewModel,
    transformEnabled: Boolean,
    onToggleTransform: () -> Unit,
    keep: (() -> Unit) -> Unit,
    onUpdateSelectionIds: (Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    val info = vm.selectionShapeInfo()
    if (info == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    var strokeColorPickerOpen by remember { mutableStateOf(false) }
    var fillColorPickerOpen by remember { mutableStateOf(false) }
    var activeKind by remember { mutableStateOf<ShapeKind?>(null) }

    val fg = MaterialTheme.colorScheme.onSurface
    val mutedFg = MaterialTheme.colorScheme.onSurfaceVariant
    val strokeSwatches = remember {
        listOf(
            0xFF18181B.toInt(),
            0xFF2563EB.toInt(),
            0xFFDC2626.toInt(),
            0xFF16A34A.toInt(),
            0xFF7C3AED.toInt(),
            0xFFF97316.toInt(),
            0xFFEC4899.toInt(),
        )
    }
    val fillSwatches = remember {
        listOf(
            0xFFCDE2FB.toInt(),
            0xFFCAEAC7.toInt(),
            0xFFFAD6D6.toInt(),
            0xFFF9DCA4.toInt(),
            0xFFDFDBFD.toInt(),
            0xFFFCE7F3.toInt(),
            0x661B1F2A,
        )
    }
    val editableShapes = remember { ShapeKind.entries.filter { it != ShapeKind.AUTO } }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Edit Shape", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "Change shape type, outline, fill, or snap proportions",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedFg,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quick geometry & canvas-handle shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppPill(
                        onClick = {
                            val ids = vm.squareSelectedShape()
                            onUpdateSelectionIds(ids)
                        },
                        tint = ProButtonPalette.ElectricBlue,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Outlined.CropSquare, contentDescription = null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("1:1", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    AppPill(
                        onClick = { keep { vm.rotateSelection(90f) } },
                        tint = ProButtonPalette.Violet,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Outlined.RotateRight, contentDescription = null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("90°", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    AppPill(
                        onClick = { keep { vm.flipSelection() } },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Outlined.Flip, contentDescription = null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flip", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    AppPill(
                        onClick = {
                            if (!transformEnabled) onToggleTransform()
                            onDismiss()
                        },
                        tint = ProButtonPalette.Emerald,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text("Handles", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Morph / change shape type
                Text(
                    "Shape type",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = mutedFg,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    editableShapes.forEach { kind ->
                        val isSelected = activeKind == kind
                        Column(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) ProButtonPalette.Violet.copy(alpha = 0.18f)
                                    else fg.copy(alpha = 0.06f),
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) ProButtonPalette.Violet else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable(role = Role.RadioButton, onClickLabel = kind.label) {
                                    activeKind = kind
                                    val newIds = vm.morphSelectedShape(kind)
                                    onUpdateSelectionIds(newIds)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            ShapeGlyph(
                                kind = kind,
                                tint = if (isSelected) ProButtonPalette.Violet else Color(info.strokeColor),
                                modifier = Modifier.size(24.dp),
                                fill = if (info.hasFill && kind.closed) Color(info.fillColor) else null,
                            )
                            Text(
                                text = kind.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Stroke colour, thickness, opacity & dashed toggle
                Text(
                    "Outline",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = mutedFg,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    strokeSwatches.forEach { argb ->
                        val selected = (info.strokeColor and 0x00FFFFFF) == (argb and 0x00FFFFFF)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) ProButtonPalette.ElectricBlue else fg.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                )
                                .clickable {
                                    val ids = vm.updateSelectedShapeStyle(strokeColor = argb)
                                    onUpdateSelectionIds(ids)
                                },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(fg.copy(alpha = 0.08f))
                            .clickable { strokeColorPickerOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = "Custom outline colour", Modifier.size(16.dp), tint = fg)
                    }
                }

                AppSliderRow(
                    title = "Thickness",
                    valueText = "%.1f pt".format(info.strokeSize),
                    value = info.strokeSize.coerceIn(0.5f, 20f),
                    valueRange = 0.5f..20f,
                    onValueChange = { v ->
                        val ids = vm.updateSelectedShapeStyle(strokeSize = v)
                        onUpdateSelectionIds(ids)
                    },
                )
                AppSliderRow(
                    title = "Outline opacity",
                    valueText = "${(info.strokeOpacity * 100).toInt()}%",
                    value = info.strokeOpacity.coerceIn(0.15f, 1f),
                    valueRange = 0.15f..1f,
                    onValueChange = { v ->
                        val ids = vm.updateSelectedShapeStyle(strokeOpacity = v)
                        onUpdateSelectionIds(ids)
                    },
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .clickable(role = Role.Switch) {
                            val ids = vm.updateSelectedShapeStyle(dashed = !info.isDashed)
                            onUpdateSelectionIds(ids)
                        },
                ) {
                    Text(
                        "Dashed border",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                    )
                    AppToggle(
                        checked = info.isDashed,
                        onCheckedChange = { checked ->
                            val ids = vm.updateSelectedShapeStyle(dashed = checked)
                            onUpdateSelectionIds(ids)
                        },
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Fill toggle, fill colour & fill opacity
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .clickable(role = Role.Switch) {
                            val ids = vm.updateSelectedShapeStyle(
                                fillEnabled = !info.hasFill,
                                fillColor = if (!info.hasFill) info.fillColor else null,
                            )
                            onUpdateSelectionIds(ids)
                        },
                ) {
                    Text(
                        "Fill",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                    )
                    AppToggle(
                        checked = info.hasFill,
                        onCheckedChange = { checked ->
                            val ids = vm.updateSelectedShapeStyle(
                                fillEnabled = checked,
                                fillColor = if (checked) info.fillColor else null,
                            )
                            onUpdateSelectionIds(ids)
                        },
                    )
                }
                AnimatedVisibility(visible = info.hasFill) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            fillSwatches.forEach { argb ->
                                val selected = (info.fillColor and 0x00FFFFFF) == (argb and 0x00FFFFFF)
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) ProButtonPalette.ElectricBlue else fg.copy(alpha = 0.25f),
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            val keepAlpha = info.fillColor and 0xFF000000.toInt()
                                            val nextFill = (argb and 0x00FFFFFF) or (if (keepAlpha == 0) (argb and 0xFF000000.toInt()) else keepAlpha)
                                            val ids = vm.updateSelectedShapeStyle(fillEnabled = true, fillColor = nextFill)
                                            onUpdateSelectionIds(ids)
                                        },
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(fg.copy(alpha = 0.08f))
                                    .clickable { fillColorPickerOpen = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Palette, contentDescription = "Custom fill colour", Modifier.size(16.dp), tint = fg)
                            }
                        }
                        AppSliderRow(
                            title = "Fill opacity",
                            valueText = "${(info.fillOpacity * 100).toInt()}%",
                            value = info.fillOpacity.coerceIn(0.1f, 1f),
                            valueRange = 0.1f..1f,
                            onValueChange = { alpha ->
                                val aByte = (alpha.coerceIn(0.1f, 1f) * 255f).toInt()
                                val nextFill = (info.fillColor and 0x00FFFFFF) or (aByte shl 24)
                                val ids = vm.updateSelectedShapeStyle(fillEnabled = true, fillColor = nextFill)
                                onUpdateSelectionIds(ids)
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        },
    )

    if (strokeColorPickerOpen) {
        ColorEditorDialog(info.strokeColor, PenPalette, vm.recentColors(), onDismiss = { strokeColorPickerOpen = false }) { picked ->
            val ids = vm.updateSelectedShapeStyle(strokeColor = picked)
            onUpdateSelectionIds(ids)
            strokeColorPickerOpen = false
        }
    }
    if (fillColorPickerOpen) {
        ColorEditorDialog(info.fillColor, PenPalette, vm.recentColors(), onDismiss = { fillColorPickerOpen = false }) { picked ->
            val nextFill = (picked and 0x00FFFFFF) or (info.fillColor and 0xFF000000.toInt())
            val ids = vm.updateSelectedShapeStyle(fillEnabled = true, fillColor = nextFill)
            onUpdateSelectionIds(ids)
            fillColorPickerOpen = false
        }
    }
}

@Composable
internal fun ConfirmEditorDeletion(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onDelete()
            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun LassoFontPickerDialog(
    vm: EditorViewModel,
    keep: (() -> Unit) -> Unit,
    onConvertToText: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val hasStylableText = vm.selectionHasStylableText()
    val (activeFont, activeCustomPath) = vm.selectionActiveFont()

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Font Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = if (hasStylableText) "Style selected text with live preview, search, or custom fonts"
                    else "Choose a typeface to convert selected handwriting cleanly",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (hasStylableText) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppPill(
                            onClick = { keep { vm.toggleSelectionBold() } },
                            tint = ProButtonPalette.ElectricBlue,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Outlined.FormatBold, contentDescription = "Bold", Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bold", style = MaterialTheme.typography.labelLarge)
                        }
                        AppPill(
                            onClick = { keep { vm.toggleSelectionItalic() } },
                            tint = ProButtonPalette.Violet,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Outlined.FormatItalic, contentDescription = "Italic", Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Italic", style = MaterialTheme.typography.labelLarge)
                        }
                        AppPill(
                            onClick = { keep { vm.scaleSelectionFontSize(-4f) } },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text("A−", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        AppPill(
                            onClick = { keep { vm.scaleSelectionFontSize(4f) } },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text("A+", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }

                HandwritingFontGallery(
                    title = "Typeface",
                    selectedFont = activeFont,
                    selectedCustomPath = activeCustomPath,
                    fgColor = MaterialTheme.colorScheme.onSurface,
                    onSelectFont = { font ->
                        if (hasStylableText) {
                            keep { vm.setSelectionFont(font, "", onConvertToText) }
                        } else {
                            vm.setSelectionFont(font, "", onConvertToText)
                            onDismiss()
                        }
                    },
                    onSelectCustomPath = { path ->
                        if (hasStylableText) {
                            keep { vm.setSelectionFont(TextFont.SANS, path, onConvertToText) }
                        } else {
                            vm.setSelectionFont(TextFont.SANS, path, onConvertToText)
                            onDismiss()
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun SelectionActionIcon(
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val waveKey = remember { Any() }
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier = Modifier
            .craftTouchWave(waveKey)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .tactilePressScale(interaction, pressedScale = 0.90f)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .focusable()
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private enum class QuickArcMode { ACTIONS, COLORS, SIZES, NIBS, MORE_TOOLS }

/**
 * Curved dual-arc Quick Actions palette anchored right beside the stylus tip.
 * Uses a transparent native Compose [Popup] with zero screen dim or canvas blur:
 * - Center hub pill: shows active tool + nib/colour at a glance (tap to close).
 * - Inner primary arc: Undo, Redo (stays open for rapid multi-step undo/redo), Pen, Eraser,
 *   Highlighter, Selection, separator, Thickness, and Active Colour dot.
 * - Outer concentric arc: More tools (Shapes, Text, Sticky, Tape, Table, Live Web Page),
 *   Pen Nib switcher, Tool settings, Auto-Text, and Page Bookmark toggle — dynamically expanding
 *   into circular Ink Colour swatches, Stroke Thickness dots, Pen Nibs, or extra tools.
 */
@Composable
fun QuickActionsOverlay(
    vm: EditorViewModel,
    at: Offset,
    areaSize: IntSize,
    visible: Boolean = true,
    onOpenToolSettings: (Tool) -> Unit,
    onAddTable: () -> Unit = {},
    onAddDiagram: () -> Unit = {},
    onAddWebPage: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val studioPrism = LocalStudioPrismUi.current
    val density = LocalDensity.current.density
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var outerMode by remember { mutableStateOf(QuickArcMode.ACTIONS) }
    var openCustomColor by remember { mutableStateOf(false) }

    var entered by remember(at) { mutableStateOf(false) }
    LaunchedEffect(at) { entered = true }
    val showing = entered && visible
    val appear = remember { Animatable(if (reduceMotion) 1f else 0.20f) }
    LaunchedEffect(showing, reduceMotion) {
        if (reduceMotion) {
            appear.snapTo(if (showing) 1f else 0f)
        } else if (showing) {
            appear.animateTo(1f, spring(dampingRatio = 0.92f, stiffness = 880f))
        } else {
            appear.animateTo(0.20f, tween(durationMillis = 110, easing = FastOutSlowInEasing))
        }
    }

    // Mirror across the vertical axis when the stylus is close to the left screen edge so the arcs stay clear.
    val mirrorToRight = remember(at, areaSize, density) {
        areaSize.width > 0 && at.x < 236f * density
    }

    val canvasW = 368.dp
    val canvasH = 332.dp
    val canvasWPx = (368f * density).roundToInt()
    val canvasHPx = (332f * density).roundToInt()

    // Pivot inside the popup box where the stylus tip rests inside the open curve of the arcs.
    val pivotX = if (mirrorToRight) 114f * density else 254f * density
    val pivotY = 230f * density

    val marginPx = (8f * density).roundToInt()
    val popupOffset = remember(at, areaSize, pivotX, pivotY, canvasWPx, canvasHPx, marginPx) {
        ToolbarGeometry.clampFloatingOffset(
            desiredX = (at.x - pivotX).roundToInt(),
            desiredY = (at.y - pivotY).roundToInt(),
            pillSize = IntSize(canvasWPx, canvasHPx),
            areaSize = areaSize,
            marginPx = marginPx,
        )
    }

    val innerRadiusPx = 138f * density
    val innerBandPx = 50f * density
    val outerRadiusPx = 200f * density
    val outerBandPx = 46f * density

    // Map canonical left-curving angle (158°..302°) to mirrored right-curving angle when near left edge.
    fun mapAngle(deg: Float): Float = if (mirrorToRight) 540f - deg else deg

    fun arcRange(startDeg: Float, endDeg: Float): Pair<Float, Float> {
        val a = mapAngle(startDeg)
        val b = mapAngle(endDeg)
        return if (a <= b) a to b else b to a
    }

    fun polarPos(radiusPx: Float, deg: Float): Offset {
        val rad = Math.toRadians(mapAngle(deg).toDouble())
        return Offset(
            x = pivotX + (radiusPx * kotlin.math.cos(rad)).toFloat(),
            y = pivotY + (radiusPx * kotlin.math.sin(rad)).toFloat(),
        )
    }

    val innerStart = 158f
    val innerEnd = 302f
    val (innerDrawStart, innerDrawEnd) = arcRange(innerStart, innerEnd)

    val activeStyle = vm.styleFor(vm.tool) ?: vm.penStyle
    val activeColor = Color(activeStyle.color)
    val paletteColors = remember(activeStyle.colors) { activeStyle.colors.take(7) }
    val sizePresets = remember(activeStyle.sizes) {
        val base = activeStyle.sizes.ifEmpty { listOf(2f, 4f, 8f, 14f) }
        base.take(4)
    }
    val quickNibs = remember {
        listOf(
            PenType.FOUNTAIN to "Fnt",
            PenType.BALL to "Ball",
            PenType.FINELINER to "Fine",
            PenType.BRUSH to "Brsh",
            PenType.PENCIL to "Pcl",
            PenType.CALLIGRAPHY to "Call",
        )
    }
    val extraTools = remember {
        listOf(Tool.SHAPE, Tool.TEXT, Tool.STICKY, Tool.TAPE)
    }
    val isBookmarked = vm.currentPage?.bookmarked == true

    val outerAngles: List<Float> = when (outerMode) {
        QuickArcMode.ACTIONS -> listOf(158f, 179f, 200f, 221f, 242f)
        QuickArcMode.COLORS -> {
            val count = paletteColors.size + 1 // circular swatches + custom colour button
            val span = (count - 1).coerceAtLeast(1)
            val step = (108f / span).coerceIn(12.5f, 16f)
            val start = 148f
            List(count) { i -> start + i * step }
        }
        QuickArcMode.SIZES -> {
            val count = sizePresets.size
            val start = 166f
            val step = 17.5f
            List(count) { i -> start + i * step }
        }
        QuickArcMode.NIBS -> {
            val start = 152f
            val step = 17.5f
            List(quickNibs.size) { i -> start + i * step }
        }
        QuickArcMode.MORE_TOOLS -> {
            // 4 extra tools + Table + Diagram + Web Page + Keyboard = 8 crisp slots
            val count = extraTools.size + 4
            val start = 144f
            val step = 15.2f
            List(count) { i -> start + i * step }
        }
    }
    val (outerDrawStart, outerDrawEnd) = arcRange(outerAngles.first(), outerAngles.last())

    val scheme = MaterialTheme.colorScheme
    val arcSurface = when {
        com.pronotes.app.ui.LocalNatural.current -> Color(0xF5FFFFFF)
        studioPrism && darkTheme -> StudioPrism.DarkSurface.copy(alpha = 0.96f)
        studioPrism -> StudioPrism.LightSurface.copy(alpha = 0.98f)
        darkTheme -> Color(0xF6131722)
        else -> Color(0xFAFFFFFF)
    }
    val arcBorder = when {
        com.pronotes.app.ui.LocalNatural.current -> Color(0xFFB88A47)
        studioPrism && darkTheme -> StudioPrism.DarkOutline.copy(alpha = 0.85f)
        studioPrism -> StudioPrism.LightOutline.copy(alpha = 0.85f)
        darkTheme -> Color.Black
        else -> scheme.outlineVariant.copy(alpha = 0.72f)
    }
    val arcFg = if (com.pronotes.app.ui.LocalNatural.current) Color(0xFF42283A) else if (studioPrism) {
        if (darkTheme) StudioPrism.DarkInk else StudioPrism.LightInk
    } else {
        scheme.onSurface
    }
    val arcMuted = arcFg.copy(alpha = 0.32f)
    val prismBerry = StudioPrism.berry(darkTheme)
    val prismCoral = StudioPrism.coral(darkTheme)
    val prismAmber = StudioPrism.amber(darkTheme)
    val prismPeriwinkle = StudioPrism.periwinkle(darkTheme)
    val prismSky = StudioPrism.sky(darkTheme)
    val prismMint = StudioPrism.mint(darkTheme)
    val prismTangerine = StudioPrism.tangerine(darkTheme)
    val activeHalo = if (studioPrism) {
        prismBerry.copy(alpha = if (darkTheme) 0.28f else 0.16f)
    } else {
        scheme.primary.copy(alpha = if (darkTheme) 0.30f else 0.18f)
    }
    val primaryAccent = if (studioPrism) prismBerry else ProButtonPalette.ElectricBlue

    val undoDesc = stringResource(R.string.toolbar_undo)
    val redoDesc = stringResource(R.string.toolbar_redo)
    val settingsDesc = stringResource(R.string.quick_actions_tool_settings)
    val paletteDesc = stringResource(R.string.quick_actions_palette)
    val thicknessDesc = stringResource(R.string.quick_actions_thickness)
    val moreToolsDesc = stringResource(R.string.quick_actions_more_tools)
    val colourDesc = stringResource(R.string.quick_actions_colour)

    val nibLabel = when (vm.penType) {
        PenType.FOUNTAIN -> "Fountain"
        PenType.BALL -> "Ball"
        PenType.FINELINER -> "Fine"
        PenType.CALLIGRAPHY -> "Callig"
        PenType.PENCIL -> "Pencil"
        PenType.LETTERING -> "Letter"
        PenType.BRUSH -> "Brush"
        PenType.DASHED -> "Dashed"
    }
    val hubText = when (outerMode) {
        QuickArcMode.COLORS -> "Ink Colour"
        QuickArcMode.SIZES -> "Stroke Size"
        QuickArcMode.NIBS -> "Pen Nib"
        QuickArcMode.MORE_TOOLS -> "Insert & Tools"
        QuickArcMode.ACTIONS -> if (vm.tool == Tool.PEN) "Pen · $nibLabel" else toolDisplayName(vm.tool)
    }

    Popup(
        alignment = Alignment.TopStart,
        offset = popupOffset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        com.pronotes.app.ui.ApplySmoothBlurredPopupWindow(com.pronotes.app.ui.LocalLiveBlur.current && !com.pronotes.app.ui.LocalReduceEffects.current)
        Box(
            modifier = Modifier
                .size(canvasW, canvasH)
                .graphicsLayer {
                    val s = appear.value.coerceIn(0f, 1.06f)
                    val norm = ((s - 0.20f) / 0.80f).coerceIn(0f, 1f)
                    val relX = at.x - popupOffset.x
                    val relY = at.y - popupOffset.y
                    val ox = (relX / canvasWPx.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val oy = (relY / canvasHPx.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val dx = relX - ox * canvasWPx
                    val dy = relY - oy * canvasHPx
                    scaleX = if (reduceMotion) 1f else s
                    scaleY = if (reduceMotion) 1f else s
                    alpha = if (reduceMotion) appear.value.coerceIn(0f, 1f) else norm
                    translationX = if (reduceMotion) 0f else (1f - norm) * dx
                    translationY = if (reduceMotion) 0f else (1f - norm) * dy
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                        pivotFractionX = ox,
                        pivotFractionY = oy,
                    )
                }
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                        onDismiss()
                        true
                    } else false
                }
                .pointerInput(onDismiss) {
                    detectTapGestures { onDismiss() }
                },
        ) {
            // Draw the two concentric curved stadium ribbons with soft layered shadows and crisp borders.
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val innerPath = buildCurvedArcPath(
                    cx = pivotX,
                    cy = pivotY,
                    radius = innerRadiusPx,
                    halfThickness = innerBandPx / 2f,
                    startDeg = innerDrawStart,
                    endDeg = innerDrawEnd,
                )
                val outerPath = buildCurvedArcPath(
                    cx = pivotX,
                    cy = pivotY,
                    radius = outerRadiusPx,
                    halfThickness = outerBandPx / 2f,
                    startDeg = outerDrawStart,
                    endDeg = outerDrawEnd,
                )

                if (!reduceEffects) {
                    val shadowColor = if (darkTheme) Color.Black else Color(0xFF0F172A)
                    for ((dyDp, alpha) in listOf(7f to 0.06f, 4f to 0.08f, 2f to 0.09f)) {
                        val dy = dyDp * density
                        drawContext.canvas.save()
                        drawContext.canvas.translate(0f, dy)
                        drawPath(outerPath, color = shadowColor.copy(alpha = alpha))
                        drawPath(innerPath, color = shadowColor.copy(alpha = alpha))
                        drawContext.canvas.restore()
                    }
                }

                // Fill curved ribbons
                drawPath(outerPath, color = arcSurface)
                drawPath(innerPath, color = arcSurface)

                // Crisp contour borders — luminous Google AI-era energy rim in Studio Prism mode
                if (studioPrism) {
                    val auraBrush = StudioPrism.aiEnergyAuraBrush(darkTheme, alpha = if (darkTheme) 0.76f else 0.58f)
                    val prismStroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.45f * density)
                    drawPath(outerPath, brush = auraBrush, style = prismStroke)
                    drawPath(innerPath, brush = auraBrush, style = prismStroke)
                } else {
                    val strokeStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f * density)
                    drawPath(outerPath, color = arcBorder, style = strokeStyle)
                    drawPath(innerPath, color = arcBorder, style = strokeStyle)
                }

                // Radial divider separating Tools from Thickness & Colour on the inner arc
                val divRad = Math.toRadians(mapAngle(270.5f).toDouble())
                val cosD = kotlin.math.cos(divRad).toFloat()
                val sinD = kotlin.math.sin(divRad).toFloat()
                val divInner = innerRadiusPx - innerBandPx * 0.30f
                val divOuter = innerRadiusPx + innerBandPx * 0.30f
                drawLine(
                    color = if (studioPrism) prismPeriwinkle.copy(alpha = 0.32f) else arcFg.copy(alpha = 0.14f),
                    start = Offset(pivotX + divInner * cosD, pivotY + divInner * sinD),
                    end = Offset(pivotX + divOuter * cosD, pivotY + divOuter * sinD),
                    strokeWidth = 1.25f * density,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }

            // -------- Center Hub Pill at stylus pivot --------
            val hubInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .offset {
                        val wPx = (132f * density).roundToInt()
                        val hPx = (36f * density).roundToInt()
                        IntOffset(
                            x = (pivotX - wPx / 2f).roundToInt().coerceIn(4, (canvasWPx - wPx - 4).coerceAtLeast(4)),
                            y = (pivotY - hPx / 2f).roundToInt().coerceIn(4, (canvasHPx - hPx - 4).coerceAtLeast(4)),
                        )
                    }
                    .width(132.dp)
                    .height(36.dp)
                    .tactilePressScale(hubInteraction, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .background(arcSurface)
                    .then(
                        if (studioPrism) {
                            Modifier.border(
                                1.35.dp,
                                StudioPrism.aiEnergyAuraBrush(darkTheme, alpha = if (outerMode != QuickArcMode.ACTIONS) 0.90f else 0.64f),
                                CircleShape,
                            )
                        } else {
                            Modifier.border(
                                1.2.dp,
                                if (outerMode != QuickArcMode.ACTIONS) ProButtonPalette.ElectricBlue.copy(alpha = 0.65f) else arcBorder,
                                CircleShape,
                            )
                        },
                    )
                    .clickable(interactionSource = hubInteraction, indication = null, role = Role.Button, onClickLabel = "Close quick actions") {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        if (outerMode != QuickArcMode.ACTIONS) outerMode = QuickArcMode.ACTIONS else onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(horizontal = 11.dp),
                ) {
                    Box(
                        Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(
                                1.2.dp,
                                if (activeColor.luminance() > 0.78f) arcFg.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.85f),
                                CircleShape,
                            ),
                    )
                    Text(
                        text = hubText,
                        style = if (studioPrism) {
                            MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        },
                        color = arcFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // -------- Inner Primary Arc Controls --------
            // 1. Undo (stays open so S Pen users can undo multiple strokes smoothly)
            ArcSlotButton(
                center = polarPos(innerRadiusPx, 158f),
                label = undoDesc,
                enabled = vm.canUndo,
                selected = false,
                selectedBg = activeHalo,
                studioPrism = studioPrism,
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    vm.undo()
                },
            ) {
                if (studioPrism) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (vm.canUndo) arcFg else arcMuted,
                    )
                } else {
                    ProIconView(ProIcon.UNDO, if (vm.canUndo) arcFg else arcMuted, Modifier.size(20.dp))
                }
            }

            // 2. Redo (stays open for multi-step redo)
            ArcSlotButton(
                center = polarPos(innerRadiusPx, 178f),
                label = redoDesc,
                enabled = vm.canRedo,
                selected = false,
                selectedBg = activeHalo,
                studioPrism = studioPrism,
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    vm.redo()
                },
            ) {
                if (studioPrism) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (vm.canRedo) arcFg else arcMuted,
                    )
                } else {
                    ProIconView(ProIcon.REDO, if (vm.canRedo) arcFg else arcMuted, Modifier.size(20.dp))
                }
            }

            // 3-6. Primary Pro Notes tools: Pen, Eraser, Highlighter, Selection (Lasso) — preserve original ToolGlyph icons!
            val coreTools = remember {
                listOf(
                    Tool.PEN to 198.5f,
                    Tool.ERASER to 218.5f,
                    Tool.HIGHLIGHTER to 238.5f,
                    Tool.LASSO to 258.5f,
                )
            }
            coreTools.forEach { (toolItem, deg) ->
                val isSelected = vm.tool == toolItem
                val toolLabel = toolDisplayName(toolItem)
                val ink = Color(vm.styleFor(toolItem)?.color ?: vm.penStyle.color)
                val toolAccent = if (studioPrism) {
                    when (toolItem) {
                        Tool.PEN -> prismBerry
                        Tool.ERASER -> prismCoral
                        Tool.HIGHLIGHTER -> prismAmber
                        Tool.LASSO -> prismPeriwinkle
                        else -> prismSky
                    }
                } else {
                    ProButtonPalette.ElectricBlue
                }
                ArcSlotButton(
                    center = polarPos(innerRadiusPx, deg),
                    label = toolLabel,
                    enabled = true,
                    selected = isSelected,
                    selectedBg = if (studioPrism) toolAccent.copy(alpha = if (darkTheme) 0.28f else 0.16f) else activeHalo,
                    studioPrism = studioPrism,
                    selectedBorderColor = if (studioPrism) toolAccent.copy(alpha = 0.62f) else null,
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        vm.tool = toolItem
                        onDismiss()
                    },
                ) {
                    ToolGlyph(
                        tool = toolItem,
                        tint = if (isSelected) toolAccent else arcFg,
                        inkColor = ink,
                        modifier = Modifier.size(22.dp),
                        active = isSelected,
                    )
                }
            }

            // 7. Stroke Thickness -> toggles SIZES outer arc
            ArcSlotButton(
                center = polarPos(innerRadiusPx, 282f),
                label = thicknessDesc,
                enabled = true,
                selected = outerMode == QuickArcMode.SIZES,
                selectedBg = if (studioPrism) prismPeriwinkle.copy(alpha = if (darkTheme) 0.28f else 0.16f) else activeHalo,
                studioPrism = studioPrism,
                selectedBorderColor = if (studioPrism) prismPeriwinkle.copy(alpha = 0.60f) else null,
                onClick = {
                    outerMode = if (outerMode == QuickArcMode.SIZES) QuickArcMode.ACTIONS else QuickArcMode.SIZES
                },
            ) {
                val lineTint = if (outerMode == QuickArcMode.SIZES) {
                    if (studioPrism) prismPeriwinkle else ProButtonPalette.ElectricBlue
                } else arcFg
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.width(18.dp).height(1.8.dp).clip(CircleShape).background(lineTint))
                    Box(Modifier.width(18.dp).height(3.2.dp).clip(CircleShape).background(lineTint.copy(alpha = 0.68f)))
                    Box(Modifier.width(18.dp).height(4.8.dp).clip(CircleShape).background(lineTint.copy(alpha = 0.38f)))
                }
            }

            // 8. Active Ink Colour Dot -> toggles COLORS outer arc
            ArcSlotButton(
                center = polarPos(innerRadiusPx, 302f),
                label = colourDesc,
                enabled = true,
                selected = outerMode == QuickArcMode.COLORS,
                selectedBg = if (studioPrism) prismCoral.copy(alpha = if (darkTheme) 0.26f else 0.16f) else activeHalo,
                studioPrism = studioPrism,
                selectedBorderColor = if (studioPrism) prismCoral.copy(alpha = 0.58f) else null,
                onClick = {
                    outerMode = if (outerMode == QuickArcMode.COLORS) QuickArcMode.ACTIONS else QuickArcMode.COLORS
                },
            ) {
                val ringColor = when {
                    outerMode == QuickArcMode.COLORS -> if (studioPrism) prismCoral else ProButtonPalette.ElectricBlue
                    studioPrism && activeColor.luminance() > 0.78f -> arcFg.copy(alpha = 0.45f)
                    studioPrism -> Color.White.copy(alpha = 0.85f)
                    else -> arcBorder
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                        .border(
                            width = if (outerMode == QuickArcMode.COLORS) 2.2.dp else 1.4.dp,
                            color = ringColor,
                            shape = CircleShape,
                        ),
                )
            }

            // -------- Outer Concentric Arc Controls --------
            when (outerMode) {
                QuickArcMode.ACTIONS -> {
                    // 1. More Pro Notes tools & Insert
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[0]),
                        label = moreToolsDesc,
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        studioPrism = studioPrism,
                        onClick = { outerMode = QuickArcMode.MORE_TOOLS },
                    ) {
                        Icon(
                            if (studioPrism) Icons.Rounded.Widgets else Icons.Outlined.FormatListBulleted,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (studioPrism) prismSky else arcFg,
                        )
                    }
                    // 2. Pen Nib Switcher
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[1]),
                        label = "Pen nib",
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        studioPrism = studioPrism,
                        onClick = { outerMode = QuickArcMode.NIBS },
                    ) {
                        Icon(
                            if (studioPrism) Icons.Rounded.Brush else Icons.Outlined.Create,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = primaryAccent,
                        )
                    }
                    // 3. Tool settings sheet
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[2]),
                        label = settingsDesc,
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        studioPrism = studioPrism,
                        onClick = {
                            val current = vm.tool
                            onDismiss()
                            onOpenToolSettings(current)
                        },
                    ) {
                        Icon(
                            if (studioPrism) Icons.Rounded.Tune else Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (studioPrism) prismMint else arcFg,
                        )
                    }
                    // 4. Auto-Text / Handwriting-to-Text
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[3]),
                        label = "Auto-Text",
                        enabled = true,
                        selected = vm.tool == Tool.AUTO_TEXT,
                        selectedBg = if (studioPrism) prismPeriwinkle.copy(alpha = if (darkTheme) 0.28f else 0.16f) else activeHalo,
                        studioPrism = studioPrism,
                        selectedBorderColor = if (studioPrism) prismPeriwinkle.copy(alpha = 0.60f) else null,
                        onClick = {
                            if (vm.selection.isNotEmpty()) {
                                vm.convertSelectionToText()
                            } else {
                                vm.tool = Tool.AUTO_TEXT
                            }
                            onDismiss()
                        },
                    ) {
                        Icon(
                            if (studioPrism) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (studioPrism) prismPeriwinkle else if (vm.tool == Tool.AUTO_TEXT) scheme.primary else arcFg,
                        )
                    }
                    // 5. Bookmark current page (stays open with haptic feedback)
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[4]),
                        label = if (isBookmarked) "Remove bookmark" else "Bookmark page",
                        enabled = true,
                        selected = isBookmarked,
                        selectedBg = (if (studioPrism) prismCoral else Color(0xFFE34948)).copy(alpha = if (darkTheme) 0.26f else 0.18f),
                        studioPrism = studioPrism,
                        selectedBorderColor = if (studioPrism && isBookmarked) prismCoral.copy(alpha = 0.62f) else null,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.toggleBookmark()
                        },
                    ) {
                        Icon(
                            if (studioPrism) {
                                if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                            } else {
                                if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder
                            },
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (isBookmarked) (if (studioPrism) prismCoral else Color(0xFFE34948)) else if (studioPrism) prismTangerine else arcFg,
                        )
                    }
                }

                QuickArcMode.NIBS -> {
                    quickNibs.forEachIndexed { idx, (nib, shortName) ->
                        val isPicked = vm.tool == Tool.PEN && vm.penType == nib
                        ArcSlotButton(
                            center = polarPos(outerRadiusPx, outerAngles[idx]),
                            label = nib.name,
                            enabled = true,
                            selected = isPicked,
                            selectedBg = activeHalo,
                            studioPrism = studioPrism,
                            selectedBorderColor = if (studioPrism && isPicked) prismBerry.copy(alpha = 0.60f) else null,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                vm.tool = Tool.PEN
                                vm.penType = nib
                                onDismiss()
                            },
                        ) {
                            Text(
                                text = shortName,
                                style = if (studioPrism) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPicked) primaryAccent else arcFg,
                                maxLines = 1,
                            )
                        }
                    }
                }

                QuickArcMode.COLORS -> {
                    paletteColors.forEachIndexed { idx, argb ->
                        val isPicked = argb == activeStyle.color
                        val swCol = Color(argb)
                        ArcSlotButton(
                            center = polarPos(outerRadiusPx, outerAngles[idx]),
                            label = colourDesc,
                            enabled = true,
                            selected = isPicked,
                            selectedBg = activeHalo,
                            studioPrism = studioPrism,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
                                if (vm.tool != targetTool) vm.tool = targetTool
                                vm.updateStyle(targetTool, activeStyle.copy(color = argb))
                                onDismiss()
                            },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isPicked) 25.dp else 21.dp)
                                    .clip(CircleShape)
                                    .background(swCol)
                                    .border(
                                        width = if (isPicked) 2.3.dp else 1.dp,
                                        color = if (isPicked) {
                                            if (studioPrism && swCol.luminance() < 0.78f) Color.White else primaryAccent
                                        } else arcBorder,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                    // Custom colour wheel trigger
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles.last()),
                        label = paletteDesc,
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        studioPrism = studioPrism,
                        onClick = { openCustomColor = true },
                    ) {
                        if (studioPrism) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.sweepGradient(
                                            listOf(
                                                Color(0xFFFF4D6D),
                                                Color(0xFFFF9F1C),
                                                Color(0xFF2EC4B6),
                                                Color(0xFF38BDF8),
                                                Color(0xFF8B5CF6),
                                                Color(0xFFFF4D6D),
                                            ),
                                        ),
                                    )
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                                    .background(arcSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.ColorLens,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = arcFg,
                                )
                            }
                        } else {
                            Icon(
                                Icons.Outlined.ColorLens,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = ProButtonPalette.MagentaPink,
                            )
                        }
                    }
                }

                QuickArcMode.SIZES -> {
                    sizePresets.forEachIndexed { idx, sizeVal ->
                        val isPicked = kotlin.math.abs(activeStyle.size - sizeVal) < 0.25f
                        val dotDp = (6f + idx * 4.2f).coerceIn(6f, 20f).dp
                        ArcSlotButton(
                            center = polarPos(outerRadiusPx, outerAngles[idx]),
                            label = thicknessDesc,
                            enabled = true,
                            selected = isPicked,
                            selectedBg = if (studioPrism) prismPeriwinkle.copy(alpha = if (darkTheme) 0.28f else 0.16f) else activeHalo,
                            studioPrism = studioPrism,
                            selectedBorderColor = if (studioPrism && isPicked) prismPeriwinkle.copy(alpha = 0.60f) else null,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
                                vm.updateStyle(targetTool, activeStyle.copy(size = sizeVal))
                                onDismiss()
                            },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(dotDp)
                                    .clip(CircleShape)
                                    .background(if (isPicked) (if (studioPrism) prismPeriwinkle else ProButtonPalette.ElectricBlue) else arcFg),
                            )
                        }
                    }
                }

                QuickArcMode.MORE_TOOLS -> {
                    extraTools.forEachIndexed { idx, toolItem ->
                        val isSelected = vm.tool == toolItem
                        val toolLabel = toolDisplayName(toolItem)
                        val ink = Color(vm.styleFor(toolItem)?.color ?: vm.penStyle.color)
                        ArcSlotButton(
                            center = polarPos(outerRadiusPx, outerAngles[idx]),
                            label = toolLabel,
                            enabled = true,
                            selected = isSelected,
                            selectedBg = activeHalo,
                            studioPrism = studioPrism,
                            selectedBorderColor = if (studioPrism && isSelected) prismBerry.copy(alpha = 0.60f) else null,
                            onClick = {
                                vm.tool = toolItem
                                onDismiss()
                            },
                        ) {
                            ToolGlyph(
                                tool = toolItem,
                                tint = if (isSelected) primaryAccent else arcFg,
                                inkColor = ink,
                                modifier = Modifier.size(20.dp),
                                active = isSelected,
                            )
                        }
                    }
                    // Table insert shortcut
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[extraTools.size]),
                        label = "Insert table",
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        studioPrism = studioPrism,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onAddTable()
                        },
                    ) {
                        Icon(
                            if (studioPrism) Icons.Rounded.TableChart else Icons.Outlined.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (studioPrism) prismMint else ProButtonPalette.Emerald,
                        )
                    }
                    // Diagram & Chart shortcut
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[extraTools.size + 1]),
                        label = "Insert diagram",
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        studioPrism = studioPrism,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onAddDiagram()
                        },
                    ) {
                        ProIconView(
                            icon = ProIcon.DIAGRAM,
                            tint = if (studioPrism) prismPeriwinkle else Color(0xFF8B5CF6),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    // Live Web Page shortcut
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[extraTools.size + 2]),
                        label = "Add web page",
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        studioPrism = studioPrism,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onAddWebPage()
                        },
                    ) {
                        Icon(
                            if (studioPrism) Icons.Rounded.Public else Icons.Outlined.Public,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (studioPrism) prismSky else ProButtonPalette.ElectricBlue,
                        )
                    }
                    // Keyboard Mode shortcut
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[extraTools.size + 3]),
                        label = "Keyboard mode",
                        enabled = true,
                        selected = vm.keyboardMode,
                        selectedBg = if (studioPrism) prismTangerine.copy(alpha = if (darkTheme) 0.28f else 0.16f) else activeHalo,
                        studioPrism = studioPrism,
                        selectedBorderColor = if (studioPrism && vm.keyboardMode) prismTangerine.copy(alpha = 0.62f) else null,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.toggleKeyboardMode()
                            onDismiss()
                        },
                    ) {
                        Icon(
                            if (studioPrism) Icons.Rounded.Keyboard else Icons.Outlined.Keyboard,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (vm.keyboardMode) (if (studioPrism) prismTangerine else scheme.primary) else if (studioPrism) prismTangerine.copy(alpha = 0.85f) else arcFg,
                        )
                    }
                }
            }
        }
    }

    if (openCustomColor) {
        ColorEditorDialog(
            initial = activeStyle.color,
            presets = PenPalette,
            recent = vm.recentColors(),
            onDismiss = { openCustomColor = false },
        ) { picked ->
            val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
            vm.updateStyle(targetTool, activeStyle.copy(color = picked))
            openCustomColor = false
            onDismiss()
        }
    }
}

/**
 * Radial Circle Colour Wheel anchored right at the stylus tip (or toolbar button).
 * Lets the user switch immediately between active tool palette colours & recently used colours
 * arranged in a 360° ring, cycle through colours by tapping the center ink hub, or tap the rainbow
 * custom-wheel orb to open the full HSV colour picker.
 */
@Composable
fun QuickColorWheelOverlay(
    vm: EditorViewModel,
    at: Offset,
    areaSize: IntSize,
    visible: Boolean = true,
    onDismiss: () -> Unit,
) {
    val studioPrism = LocalStudioPrismUi.current
    val density = LocalDensity.current.density
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var openCustomColor by remember { mutableStateOf(false) }

    var entered by remember(at) { mutableStateOf(false) }
    LaunchedEffect(at) { entered = true }
    val showing = entered && visible
    val appear = remember { Animatable(if (reduceMotion) 1f else 0.35f) }
    LaunchedEffect(showing, reduceMotion) {
        if (reduceMotion) {
            appear.snapTo(if (showing) 1f else 0f)
        } else if (showing) {
            appear.animateTo(1f, StudioPrism.expressiveFloatSpring())
        } else {
            appear.animateTo(0.35f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
        }
    }

    val wheelSizeDp = 246.dp
    val wheelPx = (246f * density).roundToInt()
    val marginPx = (12f * density).roundToInt()
    val popupOffset = remember(at, areaSize, wheelPx, marginPx) {
        ToolbarGeometry.clampFloatingOffset(
            desiredX = (at.x - wheelPx / 2f).roundToInt(),
            desiredY = (at.y - wheelPx / 2f).roundToInt(),
            pillSize = IntSize(wheelPx, wheelPx),
            areaSize = areaSize,
            marginPx = marginPx,
        )
    }

    val activeStyle = vm.styleFor(vm.tool) ?: vm.penStyle
    val activeColor = Color(activeStyle.color)
    val paletteList = remember(activeStyle.colors) { activeStyle.colors.distinct() }
    val recentOnly = remember(vm.recentColors(), paletteList) {
        vm.recentColors().distinct().filter { it !in paletteList }
    }
    // Combine palette + recently used colours up to 9 radial slots (+ 1 rainbow custom wheel slot = up to 10 slots)
    val wheelColors: List<Pair<Int, Boolean>> = remember(paletteList, recentOnly) {
        val base = paletteList.take(6).map { it to false }
        val recents = recentOnly.take((9 - base.size).coerceAtLeast(0)).map { it to true }
        val combined = base + recents
        if (combined.size < 6) {
            val extras = PenPalette.filter { p -> combined.none { it.first == p } }
                .take(6 - combined.size)
                .map { it to false }
            combined + extras
        } else {
            combined
        }
    }

    val warmWheel = com.pronotes.app.ui.LocalNatural.current
    val ringBg = when {
        warmWheel -> Color(0xF5FFFFFF)
        studioPrism && darkTheme -> StudioPrism.DarkSurface.copy(alpha = 0.96f)
        studioPrism -> StudioPrism.LightSurface.copy(alpha = 0.98f)
        darkTheme -> Color(0xF6141824)
        else -> Color(0xFAFFFFFF)
    }
    val inkFg = if (warmWheel) Color(0xFF442632) else if (studioPrism) {
        if (darkTheme) StudioPrism.DarkInk else StudioPrism.LightInk
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val ringBorderColor = if (warmWheel) Color(0xFFB88A47) else if (darkTheme) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.12f)

    val centerPx = wheelPx / 2f
    val orbitRadiusPx = 80f * density
    val outerRadiusPx = 113f * density
    val innerHolePx = 46f * density

    Popup(
        alignment = Alignment.TopStart,
        offset = popupOffset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        com.pronotes.app.ui.ApplySmoothBlurredPopupWindow(com.pronotes.app.ui.LocalLiveBlur.current && !com.pronotes.app.ui.LocalReduceEffects.current)
        Box(
            modifier = Modifier
                .size(wheelSizeDp)
                .graphicsLayer {
                    scaleX = if (reduceMotion) 1f else appear.value
                    scaleY = if (reduceMotion) 1f else appear.value
                    alpha = if (reduceMotion) appear.value.coerceIn(0f, 1f) else ((appear.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
                }
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                        onDismiss()
                        true
                    } else false
                }
                .pointerInput(onDismiss) {
                    detectTapGestures { onDismiss() }
                },
            contentAlignment = Alignment.Center,
        ) {
            // Frosted circular wheel donut ring with luminous AI-era rim
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(centerPx, centerPx)
                val ringWidth = outerRadiusPx - innerHolePx
                val midRadius = (outerRadiusPx + innerHolePx) / 2f

                if (!reduceEffects) {
                    val shadowColor = if (darkTheme) Color.Black else Color(0xFF0F172A)
                    drawCircle(
                        color = shadowColor.copy(alpha = if (darkTheme) 0.34f else 0.12f),
                        radius = outerRadiusPx + 3f * density,
                        center = Offset(centerPx, centerPx + 4f * density),
                    )
                }

                // Soft frosted donut body
                drawCircle(
                    color = ringBg,
                    radius = midRadius,
                    center = c,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = ringWidth),
                )

                // Outer & inner luminous borders
                if (studioPrism) {
                    val aura = StudioPrism.aiEnergyAuraBrush(darkTheme, alpha = if (darkTheme) 0.78f else 0.62f)
                    drawCircle(
                        brush = aura,
                        radius = outerRadiusPx,
                        center = c,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f * density),
                    )
                    drawCircle(
                        color = ringBorderColor,
                        radius = innerHolePx,
                        center = c,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f * density),
                    )
                } else {
                    drawCircle(
                        color = ringBorderColor,
                        radius = outerRadiusPx,
                        center = c,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f * density),
                    )
                    drawCircle(
                        color = ringBorderColor,
                        radius = innerHolePx,
                        center = c,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f * density),
                    )
                }
            }

            // Radial slots around 360°: palette + recently used colours + custom rainbow wheel
            val totalSlots = wheelColors.size + 1
            val startDeg = -90.0
            val stepDeg = 360.0 / totalSlots.coerceAtLeast(1)

            wheelColors.forEachIndexed { idx, (argb, isRecent) ->
                val rad = Math.toRadians(startDeg + idx * stepDeg)
                val sx = centerPx + (orbitRadiusPx * kotlin.math.cos(rad)).toFloat()
                val sy = centerPx + (orbitRadiusPx * kotlin.math.sin(rad)).toFloat()
                val swatchColor = Color(argb)
                val isSelected = argb == activeStyle.color && vm.styleFor(vm.tool) != null
                val orbDp by animateDpAsState(
                    targetValue = if (isSelected) 31.dp else 25.dp,
                    animationSpec = StudioPrism.expressiveDpSpring(),
                    label = "wheelOrbSize",
                )
                val slotPx = (44f * density).roundToInt()

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                x = (sx - slotPx / 2f).roundToInt(),
                                y = (sy - slotPx / 2f).roundToInt(),
                            )
                        }
                        .size(44.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = if (isRecent) "Recent ink colour" else "Palette ink colour" }
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
                            if (vm.tool != targetTool) vm.tool = targetTool
                            val st = vm.styleFor(targetTool) ?: activeStyle
                            vm.updateStyle(targetTool, st.copy(color = argb))
                            vm.pushRecent(argb)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Delicate subtle halo on recently-used colours so users can visually distinguish recents vs palette
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 36.dp else if (isRecent) 31.dp else 28.dp)
                            .clip(CircleShape)
                            .then(
                                when {
                                    isSelected -> Modifier.border(
                                        2.dp,
                                        if (studioPrism) StudioPrism.orangeFabContainer(darkTheme) else MaterialTheme.colorScheme.primary,
                                        CircleShape,
                                    )
                                    isRecent -> Modifier.border(
                                        1.dp,
                                        inkFg.copy(alpha = 0.24f),
                                        CircleShape,
                                    )
                                    else -> Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(orbDp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (swatchColor.luminance() > 0.78f) inkFg.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.85f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }

            // Final radial slot: Custom HSV Rainbow Colour Wheel picker
            run {
                val rad = Math.toRadians(startDeg + wheelColors.size * stepDeg)
                val sx = centerPx + (orbitRadiusPx * kotlin.math.cos(rad)).toFloat()
                val sy = centerPx + (orbitRadiusPx * kotlin.math.sin(rad)).toFloat()
                val slotPx = (44f * density).roundToInt()
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                x = (sx - slotPx / 2f).roundToInt(),
                                y = (sy - slotPx / 2f).roundToInt(),
                            )
                        }
                        .size(44.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "Open full colour wheel" }
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            openCustomColor = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFFF4D6D),
                                        Color(0xFFFF9F1C),
                                        Color(0xFFFACC15),
                                        Color(0xFF2EC4B6),
                                        Color(0xFF38BDF8),
                                        Color(0xFF8B5CF6),
                                        Color(0xFFFF4D6D),
                                    ),
                                ),
                            )
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(ringBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.ColorLens,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = inkFg,
                        )
                    }
                }
            }

            // Interactive Center Hub: active ink orb — tap to cycle rapidly to the next colour!
            val centerInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val centerFg = if (activeColor.luminance() > 0.18f) Color(0xFF101320) else Color.White
            Column(
                modifier = Modifier
                    .size(72.dp)
                    .tactilePressScale(centerInteraction, pressedScale = 0.90f)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = activeColor.copy(alpha = 0.35f),
                        spotColor = Color.Black.copy(alpha = 0.25f),
                    )
                    .clip(CircleShape)
                    .background(activeColor)
                    .border(
                        width = 2.4.dp,
                        color = if (activeColor.luminance() > 0.78f) inkFg.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.92f),
                        shape = CircleShape,
                    )
                    .semantics { contentDescription = "Cycle to next ink colour" }
                    .clickable(interactionSource = centerInteraction, indication = null, role = Role.Button) {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        vm.cycleQuickColor()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.Rounded.Autorenew,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = centerFg,
                )
                Text(
                    text = "NEXT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    ),
                    color = centerFg.copy(alpha = 0.92f),
                    maxLines = 1,
                )
            }
        }
    }

    if (openCustomColor) {
        ColorEditorDialog(
            initial = activeStyle.color,
            presets = PenPalette,
            recent = vm.recentColors(),
            onDismiss = { openCustomColor = false },
        ) { picked ->
            val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
            if (vm.tool != targetTool) vm.tool = targetTool
            val st = vm.styleFor(targetTool) ?: activeStyle
            vm.updateStyle(targetTool, st.copy(color = picked))
            vm.pushRecent(picked)
            openCustomColor = false
            onDismiss()
        }
    }
}

/** Builds a smooth G1-continuous annular stadium path (curved rounded pill) from [startDeg] to [endDeg]. */
private fun buildCurvedArcPath(
    cx: Float,
    cy: Float,
    radius: Float,
    halfThickness: Float,
    startDeg: Float,
    endDeg: Float,
): androidx.compose.ui.graphics.Path {
    val sweep = endDeg - startDeg
    val outerR = radius + halfThickness
    val innerR = (radius - halfThickness).coerceAtLeast(1f)
    val startRad = Math.toRadians(startDeg.toDouble())
    val endRad = Math.toRadians(endDeg.toDouble())
    val endCapCx = cx + (radius * kotlin.math.cos(endRad)).toFloat()
    val endCapCy = cy + (radius * kotlin.math.sin(endRad)).toFloat()
    val startCapCx = cx + (radius * kotlin.math.cos(startRad)).toFloat()
    val startCapCy = cy + (radius * kotlin.math.sin(startRad)).toFloat()

    return androidx.compose.ui.graphics.Path().apply {
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(cx - outerR, cy - outerR, cx + outerR, cy + outerR),
            startAngleDegrees = startDeg,
            sweepAngleDegrees = sweep,
            forceMoveTo = true,
        )
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                endCapCx - halfThickness,
                endCapCy - halfThickness,
                endCapCx + halfThickness,
                endCapCy + halfThickness,
            ),
            startAngleDegrees = endDeg,
            sweepAngleDegrees = 180f,
            forceMoveTo = false,
        )
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(cx - innerR, cy - innerR, cx + innerR, cy + innerR),
            startAngleDegrees = endDeg,
            sweepAngleDegrees = -sweep,
            forceMoveTo = false,
        )
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                startCapCx - halfThickness,
                startCapCy - halfThickness,
                startCapCx + halfThickness,
                startCapCy + halfThickness,
            ),
            startAngleDegrees = startDeg + 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false,
        )
        close()
    }
}

@Composable
private fun ArcSlotButton(
    center: Offset,
    label: String,
    enabled: Boolean,
    selected: Boolean,
    selectedBg: Color,
    studioPrism: Boolean = false,
    selectedBorderColor: Color? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current.density
    val slotPx = (44f * density).roundToInt()
    val slotShape = if (studioPrism && selected) RoundedCornerShape(14.dp) else CircleShape
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (center.x - slotPx / 2f).roundToInt(),
                    y = (center.y - slotPx / 2f).roundToInt(),
                )
            }
            .size(44.dp)
            .clip(slotShape)
            .background(if (selected) selectedBg else Color.Transparent)
            .then(
                if (selected && selectedBorderColor != null) {
                    Modifier.border(1.2.dp, selectedBorderColor, slotShape)
                } else Modifier,
            )
            .semantics { contentDescription = label }
            .focusable()
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Long-press Quick Insert popover anchored near the long-pressed page coordinates
 * and clamped strictly within screen bounds.
 */
@Composable
fun QuickInsertOverlay(
    request: QuickInsertRequest,
    areaSize: IntSize,
    hasClipboard: Boolean,
    visible: Boolean = true,
    onDismiss: () -> Unit,
    onWriteBox: () -> Unit,
    onTextBox: () -> Unit,
    onBulletList: () -> Unit = {},
    onTable: () -> Unit = {},
    onSticky: () -> Unit,
    onWebLink: () -> Unit,
    onImage: () -> Unit,
    onSticker: () -> Unit,
    onPaste: () -> Unit,
) {
    val density = LocalDensity.current.density
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val estW = if (menuSize.width > 0) menuSize.width else (232f * density).roundToInt()
    val estH = if (menuSize.height > 0) menuSize.height else (420f * density).roundToInt()
    val marginPx = (12f * density).roundToInt()
    val clamped = remember(request, areaSize, estW, estH, marginPx) {
        ToolbarGeometry.clampFloatingOffset(
            desiredX = (request.screenX - estW / 2f).roundToInt(),
            desiredY = (request.screenY - estH / 3f).roundToInt(),
            pillSize = IntSize(estW, estH),
            areaSize = areaSize,
            marginPx = marginPx,
        )
    }

    var entered by remember(request) { mutableStateOf(false) }
    LaunchedEffect(request) { entered = true }
    val showing = entered && visible
    val appear = remember { Animatable(if (reduceMotion) 1f else 0.20f) }
    LaunchedEffect(showing, reduceMotion) {
        if (reduceMotion) {
            appear.snapTo(if (showing) 1f else 0f)
        } else if (showing) {
            appear.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = 560f))
        } else {
            appear.animateTo(0.20f, tween(durationMillis = 155, easing = FastOutSlowInEasing))
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                    onDismiss()
                    true
                } else false
            }
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        AppSurface(
            role = SurfaceRole.Popover,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = if (reduceEffects) 0.dp else 14.dp,
            contentPadding = PaddingValues(vertical = 8.dp),
            modifier = Modifier
                .offset { clamped }
                .width(232.dp)
                .onSizeChanged { menuSize = it }
                .graphicsLayer {
                    val s = appear.value.coerceIn(0f, 1.06f)
                    val norm = ((s - 0.20f) / 0.80f).coerceIn(0f, 1f)
                    val relX = request.screenX - clamped.x
                    val relY = request.screenY - clamped.y
                    val ox = (relX / estW.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val oy = (relY / estH.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val dx = (relX - ox * estW).coerceIn(-estW * 0.65f, estW * 0.65f)
                    val dy = (relY - oy * estH).coerceIn(-estH * 0.65f, estH * 0.65f)
                    scaleX = if (reduceMotion) 1f else s
                    scaleY = if (reduceMotion) 1f else s
                    alpha = if (reduceMotion) appear.value.coerceIn(0f, 1f) else norm
                    translationX = if (reduceMotion) 0f else (1f - norm) * dx
                    translationY = if (reduceMotion) 0f else (1f - norm) * dy
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(ox, oy)
                },
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.quick_insert_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                QuickInsertRow(stringResource(R.string.quick_insert_write_box), {
                    ProIconView(ProIcon.WRITE_BOX, ProButtonPalette.ElectricBlue, Modifier.size(18.dp), ink = ProButtonPalette.ElectricBlue)
                }, onWriteBox)
                QuickInsertRow(stringResource(R.string.quick_insert_text_box), {
                    Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                }, onTextBox)
                QuickInsertRow("Bullet list", {
                    Icon(Icons.Outlined.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp), tint = ProButtonPalette.ElectricBlue)
                }, onBulletList)
                QuickInsertRow("Table", {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp), tint = ProButtonPalette.Emerald)
                }, onTable)
                QuickInsertRow(stringResource(R.string.quick_insert_sticky), {
                    Icon(Icons.Outlined.StickyNote2, contentDescription = null, modifier = Modifier.size(18.dp), tint = ProButtonPalette.WarmAmber)
                }, onSticky)
                QuickInsertRow(stringResource(R.string.quick_insert_link_preview), {
                    Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp), tint = ProButtonPalette.ElectricBlue)
                }, onWebLink)
                QuickInsertRow(stringResource(R.string.quick_insert_image), {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                }, onImage)
                QuickInsertRow(stringResource(R.string.quick_insert_sticker), {
                    ProIconView(ProIcon.STICKER, ProButtonPalette.MagentaPink, Modifier.size(18.dp), ink = ProButtonPalette.MagentaPink)
                }, onSticker)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                QuickInsertRow(stringResource(R.string.quick_insert_paste), {
                    Icon(
                        Icons.Outlined.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (hasClipboard) ProButtonPalette.Emerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }, onPaste)
            }
        }
    }
}

@Composable
private fun AndroidBarAction(
    label: String,
    color: Color = Color(0xFFF8FAFC),
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(appPillShape())
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun AndroidBarDivider() {
    Box(
        Modifier
            .width(1.dp)
            .height(16.dp)
            .background(Color.White.copy(alpha = 0.14f)),
    )
}

@Composable
private fun FloatingSelectionToolPill(
    label: String,
    accent: Color = Color(0xFF1A1C21),
    filled: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val waveKey = remember { Any() }
    Surface(
        onClick = onClick,
        modifier = Modifier.craftTouchWave(waveKey),
        shape = appPillShape(),
        color = if (filled) accent else Color(0xEE181A1F),
        contentColor = Color.White,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (filled) accent.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.16f),
        ),
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickInsertRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val waveKey = remember { Any() }
    Row(
        modifier = Modifier
            .craftTouchWave(waveKey)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .focusable()
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon()
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
