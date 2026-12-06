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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Keyboard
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
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppContextMenu
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.ColorEditorDialog
import com.pronotes.app.ui.LocalReduceEffects
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.LocalStudioPrismUi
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
    transformEnabled: Boolean = false,
    onToggleTransform: () -> Unit = {},
) {
    var colors by remember { mutableStateOf(false) }
    var fontPickerOpen by remember { mutableStateOf(false) }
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
        containerColor = if (darkTheme) Color(0xF7141822) else Color(0xF8FFFFFF),
        contentColor = fg,
        shape = RoundedCornerShape(22.dp),
        borderColor = if (darkTheme) Color.Black else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        shadowElevation = if (reduceEffects) 0.dp else 14.dp,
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
                            .background(if (transformEnabled) ProButtonPalette.ElectricBlue else fg.copy(alpha = 0.06f))
                            .padding(horizontal = if (transformEnabled) 10.dp else 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            com.pronotes.app.ui.TransformSelectionIcon(
                                tint = if (transformEnabled) Color.White else fg,
                                modifier = Modifier.size(19.dp),
                            )
                            if (transformEnabled) {
                                Text("Done", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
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
    if (LocalStudioPrismUi.current) {
        StudioPrismQuickActionsOverlay(
            vm = vm,
            at = at,
            areaSize = areaSize,
            visible = visible,
            onOpenToolSettings = onOpenToolSettings,
            onAddTable = onAddTable,
            onAddDiagram = onAddDiagram,
            onAddWebPage = onAddWebPage,
            onDismiss = onDismiss,
        )
        return
    }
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
            appear.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 560f))
        } else {
            appear.animateTo(0.20f, tween(durationMillis = 155, easing = FastOutSlowInEasing))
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
    val arcSurface = if (darkTheme) Color(0xF6131722) else Color(0xFAFFFFFF)
    val arcBorder = if (darkTheme) Color.Black else scheme.outlineVariant.copy(alpha = 0.72f)
    val arcFg = scheme.onSurface
    val arcMuted = arcFg.copy(alpha = 0.30f)
    val activeHalo = scheme.primary.copy(alpha = if (darkTheme) 0.30f else 0.18f)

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

                // Crisp hairline contour borders
                val strokeStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f * density)
                drawPath(outerPath, color = arcBorder, style = strokeStyle)
                drawPath(innerPath, color = arcBorder, style = strokeStyle)

                // Radial divider separating Tools from Thickness & Colour on the inner arc
                val divRad = Math.toRadians(mapAngle(270.5f).toDouble())
                val cosD = kotlin.math.cos(divRad).toFloat()
                val sinD = kotlin.math.sin(divRad).toFloat()
                val divInner = innerRadiusPx - innerBandPx * 0.30f
                val divOuter = innerRadiusPx + innerBandPx * 0.30f
                drawLine(
                    color = arcFg.copy(alpha = 0.14f),
                    start = Offset(pivotX + divInner * cosD, pivotY + divInner * sinD),
                    end = Offset(pivotX + divOuter * cosD, pivotY + divOuter * sinD),
                    strokeWidth = 1.2f * density,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }

            // -------- Center Hub Pill at stylus pivot --------
            val hubInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .offset {
                        val wPx = (126f * density).roundToInt()
                        val hPx = (34f * density).roundToInt()
                        IntOffset(
                            x = (pivotX - wPx / 2f).roundToInt().coerceIn(4, (canvasWPx - wPx - 4).coerceAtLeast(4)),
                            y = (pivotY - hPx / 2f).roundToInt().coerceIn(4, (canvasHPx - hPx - 4).coerceAtLeast(4)),
                        )
                    }
                    .width(126.dp)
                    .height(34.dp)
                    .tactilePressScale(hubInteraction, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .background(arcSurface)
                    .border(1.2.dp, if (outerMode != QuickArcMode.ACTIONS) ProButtonPalette.ElectricBlue.copy(alpha = 0.65f) else arcBorder, CircleShape)
                    .clickable(interactionSource = hubInteraction, indication = null, role = Role.Button, onClickLabel = "Close quick actions") {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        if (outerMode != QuickArcMode.ACTIONS) outerMode = QuickArcMode.ACTIONS else onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp),
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(1.dp, arcFg.copy(alpha = 0.25f), CircleShape),
                    )
                    Text(
                        text = hubText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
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
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    vm.undo()
                },
            ) {
                ProIconView(ProIcon.UNDO, if (vm.canUndo) arcFg else arcMuted, Modifier.size(20.dp))
            }

            // 2. Redo (stays open for multi-step redo)
            ArcSlotButton(
                center = polarPos(innerRadiusPx, 178f),
                label = redoDesc,
                enabled = vm.canRedo,
                selected = false,
                selectedBg = activeHalo,
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    vm.redo()
                },
            ) {
                ProIconView(ProIcon.REDO, if (vm.canRedo) arcFg else arcMuted, Modifier.size(20.dp))
            }

            // 3-6. Primary Pro Notes tools: Pen, Eraser, Highlighter, Selection (Lasso)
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
                ArcSlotButton(
                    center = polarPos(innerRadiusPx, deg),
                    label = toolLabel,
                    enabled = true,
                    selected = isSelected,
                    selectedBg = activeHalo,
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        vm.tool = toolItem
                        onDismiss()
                    },
                ) {
                    ToolGlyph(
                        tool = toolItem,
                        tint = if (isSelected) ProButtonPalette.ElectricBlue else arcFg,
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
                selectedBg = activeHalo,
                onClick = {
                    outerMode = if (outerMode == QuickArcMode.SIZES) QuickArcMode.ACTIONS else QuickArcMode.SIZES
                },
            ) {
                val lineTint = if (outerMode == QuickArcMode.SIZES) ProButtonPalette.ElectricBlue else arcFg
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.width(18.dp).height(1.8.dp).clip(CircleShape).background(lineTint))
                    Box(Modifier.width(18.dp).height(3.2.dp).clip(CircleShape).background(lineTint.copy(alpha = 0.65f)))
                    Box(Modifier.width(18.dp).height(4.8.dp).clip(CircleShape).background(lineTint.copy(alpha = 0.35f)))
                }
            }

            // 8. Active Ink Colour Dot -> toggles COLORS outer arc
            ArcSlotButton(
                center = polarPos(innerRadiusPx, 302f),
                label = colourDesc,
                enabled = true,
                selected = outerMode == QuickArcMode.COLORS,
                selectedBg = activeHalo,
                onClick = {
                    outerMode = if (outerMode == QuickArcMode.COLORS) QuickArcMode.ACTIONS else QuickArcMode.COLORS
                },
            ) {
                val ringColor = if (outerMode == QuickArcMode.COLORS) ProButtonPalette.ElectricBlue else arcBorder
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                        .border(
                            width = if (outerMode == QuickArcMode.COLORS) 2.dp else 1.2.dp,
                            color = ringColor,
                            shape = CircleShape,
                        ),
                )
            }

            // -------- Outer Concentric Arc Controls --------
            when (outerMode) {
                QuickArcMode.ACTIONS -> {
                    // 1. More Pro Notes tools & Insert (Shapes, Text, Sticky, Tape, Table, Live Web)
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[0]),
                        label = moreToolsDesc,
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        onClick = { outerMode = QuickArcMode.MORE_TOOLS },
                    ) {
                        Icon(
                            Icons.Outlined.FormatListBulleted,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = arcFg,
                        )
                    }
                    // 2. Pen Nib Switcher (Fountain, Ball, Fine, Brush, Pencil, Calligraphy)
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[1]),
                        label = "Pen nib",
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        onClick = { outerMode = QuickArcMode.NIBS },
                    ) {
                        Icon(
                            Icons.Outlined.Create,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = ProButtonPalette.ElectricBlue,
                        )
                    }
                    // 3. Tool settings sheet
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[2]),
                        label = settingsDesc,
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        onClick = {
                            val current = vm.tool
                            onDismiss()
                            onOpenToolSettings(current)
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = arcFg,
                        )
                    }
                    // 4. Auto-Text / Handwriting-to-Text
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[3]),
                        label = "Auto-Text",
                        enabled = true,
                        selected = vm.tool == Tool.AUTO_TEXT,
                        selectedBg = activeHalo,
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
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (vm.tool == Tool.AUTO_TEXT) scheme.primary else arcFg,
                        )
                    }
                    // 5. Bookmark current page (stays open with haptic feedback)
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[4]),
                        label = if (isBookmarked) "Remove bookmark" else "Bookmark page",
                        enabled = true,
                        selected = isBookmarked,
                        selectedBg = Color(0xFFE34948).copy(alpha = 0.22f),
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.toggleBookmark()
                        },
                    ) {
                        Icon(
                            if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (isBookmarked) Color(0xFFE34948) else arcFg,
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
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                vm.tool = Tool.PEN
                                vm.penType = nib
                                onDismiss()
                            },
                        ) {
                            Text(
                                text = shortName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPicked) ProButtonPalette.ElectricBlue else arcFg,
                                maxLines = 1,
                            )
                        }
                    }
                }

                QuickArcMode.COLORS -> {
                    paletteColors.forEachIndexed { idx, argb ->
                        val isPicked = argb == activeStyle.color
                        ArcSlotButton(
                            center = polarPos(outerRadiusPx, outerAngles[idx]),
                            label = colourDesc,
                            enabled = true,
                            selected = isPicked,
                            selectedBg = activeHalo,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
                                vm.updateStyle(targetTool, activeStyle.copy(color = argb))
                                onDismiss()
                            },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isPicked) 24.dp else 21.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isPicked) 2.2.dp else 1.dp,
                                        color = if (isPicked) ProButtonPalette.ElectricBlue else arcBorder,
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
                        onClick = { openCustomColor = true },
                    ) {
                        Icon(
                            Icons.Outlined.ColorLens,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = ProButtonPalette.MagentaPink,
                        )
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
                            selectedBg = activeHalo,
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
                                    .background(if (isPicked) ProButtonPalette.ElectricBlue else arcFg),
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
                            onClick = {
                                vm.tool = toolItem
                                onDismiss()
                            },
                        ) {
                            ToolGlyph(
                                tool = toolItem,
                                tint = if (isSelected) ProButtonPalette.ElectricBlue else arcFg,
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
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onAddTable()
                        },
                    ) {
                        Icon(
                            Icons.Outlined.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = ProButtonPalette.Emerald,
                        )
                    }
                    // Diagram & Chart shortcut
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[extraTools.size + 1]),
                        label = "Insert diagram",
                        enabled = true,
                        selected = false,
                        selectedBg = activeHalo,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onAddDiagram()
                        },
                    ) {
                        ProIconView(
                            icon = ProIcon.DIAGRAM,
                            tint = Color(0xFF8B5CF6),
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
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onAddWebPage()
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Public,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = ProButtonPalette.ElectricBlue,
                        )
                    }
                    // Keyboard Mode shortcut
                    ArcSlotButton(
                        center = polarPos(outerRadiusPx, outerAngles[extraTools.size + 3]),
                        label = "Keyboard mode",
                        enabled = true,
                        selected = vm.keyboardMode,
                        selectedBg = activeHalo,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.toggleKeyboardMode()
                            onDismiss()
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Keyboard,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (vm.keyboardMode) scheme.primary else arcFg,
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

private enum class PrismQuickDrawerTab(val label: String) {
    SIZES("Weight"),
    NIBS("Nibs"),
    INSERT("Insert"),
}

/**
 * Redesigned Studio Prism Pen Quick Actions overlay inspired by Google Material 3 Expressive
 * and Google's AI-era visual identity:
 * - Calm frosted porcelain/obsidian floating studio card framed by a delicate luminous energy rim.
 * - M3 Expressive shape-morphing core tools (idle circles morph smoothly into sculptural squircles when selected)
 *   while preserving every original drawing tool glyph.
 * - Direct 1-tap Ink Colour rail + instant Next-Colour Cycle action right on the main face (no submenu needed).
 * - Clean unboxed editorial Serif + Monospace typography and a compact animated Weight / Nibs / Insert drawer.
 */
@Composable
private fun StudioPrismQuickActionsOverlay(
    vm: EditorViewModel,
    at: Offset,
    areaSize: IntSize,
    visible: Boolean,
    onOpenToolSettings: (Tool) -> Unit,
    onAddTable: () -> Unit,
    onAddDiagram: () -> Unit,
    onAddWebPage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current.density
    val reduceMotion = LocalReduceMotion.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var activeTab by remember { mutableStateOf(PrismQuickDrawerTab.SIZES) }
    var openCustomColor by remember { mutableStateOf(false) }

    var entered by remember(at) { mutableStateOf(false) }
    LaunchedEffect(at) { entered = true }
    val showing = entered && visible
    val appear = remember { Animatable(if (reduceMotion) 1f else 0.72f) }
    LaunchedEffect(showing, reduceMotion) {
        if (reduceMotion) {
            appear.snapTo(if (showing) 1f else 0f)
        } else if (showing) {
            appear.animateTo(1f, StudioPrism.expressiveFloatSpring())
        } else {
            appear.animateTo(0.76f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
        }
    }
    val cardAlpha = ((appear.value - 0.74f) / 0.26f).coerceIn(0f, 1f)

    val cardWidthDp = 330.dp
    val cardEstHeightDp = 304.dp
    val cardWPx = (330f * density).roundToInt()
    val cardHPx = (304f * density).roundToInt()
    val marginPx = (12f * density).roundToInt()

    // Anchor smartly near the stylus tip without hiding the writing stroke directly under the nib
    val preferAbove = areaSize.height <= 0 || at.y > cardHPx + 28f * density
    val desiredX = (at.x - cardWPx / 2f).roundToInt()
    val desiredY = if (preferAbove) {
        (at.y - cardHPx - 20f * density).roundToInt()
    } else {
        (at.y + 22f * density).roundToInt()
    }
    val cardOffset = remember(at, areaSize, cardWPx, cardHPx, marginPx, preferAbove) {
        ToolbarGeometry.clampFloatingOffset(
            desiredX = desiredX,
            desiredY = desiredY,
            pillSize = IntSize(cardWPx, cardHPx),
            areaSize = areaSize,
            marginPx = marginPx,
        )
    }

    val activeStyle = vm.styleFor(vm.tool) ?: vm.penStyle
    val activeColor = Color(activeStyle.color)
    val paletteColors = remember(activeStyle.colors) { activeStyle.colors.distinct().take(6) }
    val sizePresets = remember(activeStyle.sizes) {
        val base = activeStyle.sizes.distinct().sorted()
        if (base.size >= 4) base.take(5) else listOf(1.5f, 3f, 5f, 8f, 12f)
    }
    val quickNibs = remember {
        listOf(
            PenType.FOUNTAIN to "Fountain",
            PenType.BALL to "Ball",
            PenType.FINELINER to "Fine",
            PenType.BRUSH to "Brush",
            PenType.PENCIL to "Pencil",
            PenType.CALLIGRAPHY to "Callig",
        )
    }
    val isBookmarked = vm.currentPage?.bookmarked == true
    val inkFg = if (darkTheme) StudioPrism.DarkInk else StudioPrism.LightInk
    val inkMuted = if (darkTheme) StudioPrism.DarkInkMuted else StudioPrism.LightInkMuted
    val tileSurface = if (darkTheme) StudioPrism.DarkContainer.copy(alpha = 0.90f) else StudioPrism.LightContainer.copy(alpha = 0.92f)
    val coral = StudioPrism.coral(darkTheme)
    val periwinkle = StudioPrism.periwinkle(darkTheme)
    val sky = StudioPrism.sky(darkTheme)
    val mint = StudioPrism.mint(darkTheme)
    val sculpturalBg = StudioPrism.sculpturalFabContainer(darkTheme)
    val sculpturalFg = StudioPrism.sculpturalFabContent(darkTheme)

    val activeToolTitle = toolDisplayName(vm.tool)
    val activeMeta = remember(vm.tool, vm.penType, activeStyle.size, activeToolTitle) {
        val sizeStr = if (activeStyle.size >= 10f) "${activeStyle.size.roundToInt()}pt" else String.format(java.util.Locale.US, "%.1fpt", activeStyle.size)
        when (vm.tool) {
            Tool.PEN -> "${vm.penType.name.lowercase().replaceFirstChar { it.uppercase() }} · $sizeStr"
            Tool.HIGHLIGHTER, Tool.CRAYON, Tool.SHAPE -> sizeStr
            Tool.ERASER -> "Eraser"
            Tool.LASSO -> "Selection"
            else -> activeToolTitle
        }
    }

    val pivotFracX = ((at.x - cardOffset.x) / cardWPx.toFloat()).coerceIn(0.15f, 0.85f)
    val pivotFracY = if (preferAbove) 0.96f else 0.04f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                    onDismiss()
                    true
                } else false
            }
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        // Luminous stylus-tip anchor beacon so the floating studio feels physically connected to the pen nib
        val beaconPx = (14f * density).roundToInt()
        Box(
            modifier = Modifier
                .offset { IntOffset((at.x - beaconPx / 2f).roundToInt(), (at.y - beaconPx / 2f).roundToInt()) }
                .size(14.dp)
                .graphicsLayer {
                    scaleX = appear.value
                    scaleY = appear.value
                    alpha = cardAlpha * 0.92f
                }
                .clip(CircleShape)
                .background(activeColor.copy(alpha = 0.28f))
                .border(1.5.dp, StudioPrism.aiEnergyAuraBrush(darkTheme, alpha = 0.88f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(activeColor),
            )
        }

        // Main M3 Expressive + Google AI-Era floating Quick Actions card
        val cardShape = RoundedCornerShape(30.dp)
        Column(
            modifier = Modifier
                .offset { cardOffset }
                .width(cardWidthDp)
                .graphicsLayer {
                    scaleX = appear.value
                    scaleY = appear.value
                    alpha = cardAlpha
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(pivotFracX, pivotFracY)
                }
                .shadow(
                    elevation = if (darkTheme) 22.dp else 18.dp,
                    shape = cardShape,
                    ambientColor = periwinkle.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = if (darkTheme) 0.45f else 0.16f),
                )
                .clip(cardShape)
                .background(StudioPrism.aiAmbientSurfaceWash(darkTheme, activeColor))
                .border(1.45.dp, StudioPrism.aiEnergyAuraBrush(darkTheme, alpha = if (darkTheme) 0.72f else 0.56f), cardShape)
                .pointerInput(Unit) { detectTapGestures { /* absorb taps inside card */ } }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            // ── Row 1: Editorial Tool Title + Unboxed Mono Spec + Rapid Undo / Redo / Bookmark / Tune ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(
                                1.5.dp,
                                if (activeColor.luminance() > 0.78f) inkFg.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.85f),
                                CircleShape,
                            ),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = toolDisplayName(vm.tool),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            ),
                            color = inkFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeMeta,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                            ),
                            color = inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Rapid utility buttons (Undo & Redo stay open for multi-step taps)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrismQuickMiniButton(
                        label = "Undo",
                        enabled = vm.canUndo,
                        active = false,
                        tileSurface = tileSurface,
                        activeBg = sculpturalBg,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.undo()
                        },
                    ) {
                        ProIconView(ProIcon.UNDO, if (vm.canUndo) inkFg else inkMuted.copy(alpha = 0.36f), Modifier.size(17.dp))
                    }
                    PrismQuickMiniButton(
                        label = "Redo",
                        enabled = vm.canRedo,
                        active = false,
                        tileSurface = tileSurface,
                        activeBg = sculpturalBg,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.redo()
                        },
                    ) {
                        ProIconView(ProIcon.REDO, if (vm.canRedo) inkFg else inkMuted.copy(alpha = 0.36f), Modifier.size(17.dp))
                    }
                    PrismQuickMiniButton(
                        label = if (isBookmarked) "Remove bookmark" else "Bookmark page",
                        enabled = true,
                        active = isBookmarked,
                        tileSurface = tileSurface,
                        activeBg = coral.copy(alpha = if (darkTheme) 0.24f else 0.16f),
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.toggleBookmark()
                        },
                    ) {
                        Icon(
                            if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = if (isBookmarked) coral else inkFg,
                        )
                    }
                    PrismQuickMiniButton(
                        label = "Tool settings",
                        enabled = true,
                        active = false,
                        tileSurface = tileSurface,
                        activeBg = sculpturalBg,
                        onClick = {
                            val current = vm.tool
                            onDismiss()
                            onOpenToolSettings(current)
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = inkFg,
                        )
                    }
                }
            }

            // ── Row 2: Core Tools Dock (M3 Expressive shape-morphing: idle Circle -> active Squircle) ──
            val coreTools = remember {
                listOf(Tool.PEN, Tool.ERASER, Tool.HIGHLIGHTER, Tool.LASSO, Tool.SHAPE)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                coreTools.forEach { toolItem ->
                    val isSelected = vm.tool == toolItem
                    val cornerDp by animateDpAsState(
                        targetValue = StudioPrism.morphingCornerDp(isSelected, idleDp = 24.dp, activeDp = 15.dp),
                        animationSpec = StudioPrism.expressiveDpSpring(),
                        label = "quickToolCorner",
                    )
                    val shape = RoundedCornerShape(cornerDp)
                    val toolInk = Color(vm.styleFor(toolItem)?.color ?: vm.penStyle.color)
                    val toolLabel = toolDisplayName(toolItem)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(shape)
                            .background(if (isSelected) sculpturalBg else tileSurface)
                            .then(
                                if (isSelected) {
                                    Modifier.border(1.4.dp, StudioPrism.aiEnergyAuraBrush(darkTheme, alpha = 0.85f), shape)
                                } else {
                                    Modifier.border(1.dp, inkFg.copy(alpha = 0.06f), shape)
                                },
                            )
                            .semantics { contentDescription = toolLabel }
                            .clickable(role = Role.Button, onClickLabel = toolLabel) {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                vm.tool = toolItem
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ToolGlyph(
                            tool = toolItem,
                            tint = if (isSelected) sculpturalFg else inkFg,
                            inkColor = toolInk,
                            modifier = Modifier.size(22.dp),
                            active = isSelected,
                        )
                    }
                }
            }

            // ── Row 3: Instant 1-Tap Ink Colour Rail + Rapid Next-Color Cycle Button + Custom Wheel ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tileSurface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    paletteColors.forEach { argb ->
                        val isPicked = argb == activeStyle.color && vm.styleFor(vm.tool) != null
                        val swatchColor = Color(argb)
                        val orbSize by animateDpAsState(
                            targetValue = if (isPicked) 26.dp else 21.dp,
                            animationSpec = StudioPrism.expressiveDpSpring(),
                            label = "quickInkOrb",
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClickLabel = "Ink colour") {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
                                    if (vm.tool != targetTool) vm.tool = targetTool
                                    val st = vm.styleFor(targetTool) ?: activeStyle
                                    vm.updateStyle(targetTool, st.copy(color = argb))
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(orbSize)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isPicked) 2.3.dp else 1.dp,
                                        color = if (isPicked) {
                                            if (swatchColor.luminance() > 0.78f) inkFg.copy(alpha = 0.65f) else Color.White
                                        } else {
                                            inkFg.copy(alpha = 0.16f)
                                        },
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }

                // Instant Cycle Next Ink Colour button (stays open for rapid cycling!) + Custom Colour Wheel
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(periwinkle.copy(alpha = if (darkTheme) 0.22f else 0.14f))
                            .border(1.dp, periwinkle.copy(alpha = 0.40f), CircleShape)
                            .semantics { contentDescription = "Cycle next ink colour" }
                            .clickable(role = Role.Button, onClickLabel = "Cycle next ink colour") {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                vm.cycleQuickColor()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Autorenew,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = periwinkle,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(coral.copy(alpha = if (darkTheme) 0.18f else 0.12f))
                            .semantics { contentDescription = "Custom ink colour" }
                            .clickable(role = Role.Button, onClickLabel = "Custom ink colour") {
                                openCustomColor = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.ColorLens,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = coral,
                        )
                    }
                }
            }

            // ── Row 4: Compact Segmented Drawer (Weight · Nibs · Insert) ──
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tileSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    PrismQuickDrawerTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val tabBg = if (selected) {
                            if (darkTheme) StudioPrism.DarkSurface else Color.White
                        } else {
                            Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(tabBg)
                                .clickable(role = Role.Tab) { activeTab = tab },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = if (selected) FontFamily.Serif else FontFamily.SansSerif,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) inkFg else inkMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(110)) },
                    label = "prismQuickDrawer",
                ) { tab ->
                    when (tab) {
                        PrismQuickDrawerTab.SIZES -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                sizePresets.forEachIndexed { idx, sizeVal ->
                                    val isPicked = kotlin.math.abs(activeStyle.size - sizeVal) < 0.25f
                                    val dotDp = (6f + idx * 3.8f).coerceIn(6f, 20.dp.value).dp
                                    val corner by animateDpAsState(
                                        targetValue = StudioPrism.morphingCornerDp(isPicked, idleDp = 20.dp, activeDp = 13.dp),
                                        animationSpec = StudioPrism.expressiveDpSpring(),
                                        label = "sizeTileCorner",
                                    )
                                    val tileShape = RoundedCornerShape(corner)
                                    val sizeLabel = if (sizeVal >= 10f) "${sizeVal.roundToInt()}" else String.format(java.util.Locale.US, "%.1f", sizeVal)
                                    Column(
                                        modifier = Modifier
                                            .width(54.dp)
                                            .height(52.dp)
                                            .clip(tileShape)
                                            .background(if (isPicked) sculpturalBg else tileSurface)
                                            .clickable(role = Role.Button, onClickLabel = "$sizeLabel pt") {
                                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                val targetTool = if (vm.styleFor(vm.tool) != null) vm.tool else Tool.PEN
                                                vm.updateStyle(targetTool, activeStyle.copy(size = sizeVal))
                                                onDismiss()
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(dotDp)
                                                .clip(CircleShape)
                                                .background(if (isPicked) activeColor.takeIf { it.luminance() in 0.12f..0.88f } ?: sculpturalFg else inkFg),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = sizeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                            ),
                                            color = if (isPicked) sculpturalFg else inkMuted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        PrismQuickDrawerTab.NIBS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                quickNibs.chunked(3).forEach { rowNibs ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        rowNibs.forEach { (nib, shortName) ->
                                            val isPicked = vm.tool == Tool.PEN && vm.penType == nib
                                            val nibShape = RoundedCornerShape(if (isPicked) 14.dp else 18.dp)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .clip(nibShape)
                                                    .background(if (isPicked) sculpturalBg else tileSurface)
                                                    .clickable(role = Role.Button, onClickLabel = shortName) {
                                                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                        vm.tool = Tool.PEN
                                                        vm.penType = nib
                                                        onDismiss()
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = shortName,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = if (isPicked) FontFamily.Serif else FontFamily.SansSerif,
                                                        fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = if (isPicked) sculpturalFg else inkFg,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PrismQuickDrawerTab.INSERT -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    PrismQuickInsertTile("Text", vm.tool == Tool.TEXT, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        vm.tool = Tool.TEXT; onDismiss()
                                    }) {
                                        Icon(Icons.Outlined.TextFields, null, Modifier.size(16.dp), tint = if (vm.tool == Tool.TEXT) sculpturalFg else sky)
                                    }
                                    PrismQuickInsertTile("Sticky", vm.tool == Tool.STICKY, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        vm.tool = Tool.STICKY; onDismiss()
                                    }) {
                                        Icon(Icons.Outlined.StickyNote2, null, Modifier.size(16.dp), tint = if (vm.tool == Tool.STICKY) sculpturalFg else StudioPrism.tangerine(darkTheme))
                                    }
                                    PrismQuickInsertTile("Tape", vm.tool == Tool.TAPE, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        vm.tool = Tool.TAPE; onDismiss()
                                    }) {
                                        Icon(Icons.Outlined.Style, null, Modifier.size(16.dp), tint = if (vm.tool == Tool.TAPE) sculpturalFg else coral)
                                    }
                                    PrismQuickInsertTile("Table", false, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        onDismiss(); onAddTable()
                                    }) {
                                        Icon(Icons.Outlined.TableChart, null, Modifier.size(16.dp), tint = mint)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    PrismQuickInsertTile("Diagram", false, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        onDismiss(); onAddDiagram()
                                    }) {
                                        ProIconView(ProIcon.DIAGRAM, periwinkle, Modifier.size(16.dp))
                                    }
                                    PrismQuickInsertTile("Web", false, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        onDismiss(); onAddWebPage()
                                    }) {
                                        Icon(Icons.Outlined.Public, null, Modifier.size(16.dp), tint = sky)
                                    }
                                    PrismQuickInsertTile("Auto-Text", vm.tool == Tool.AUTO_TEXT, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        if (vm.selection.isNotEmpty()) vm.convertSelectionToText() else vm.tool = Tool.AUTO_TEXT
                                        onDismiss()
                                    }) {
                                        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp), tint = if (vm.tool == Tool.AUTO_TEXT) sculpturalFg else periwinkle)
                                    }
                                    PrismQuickInsertTile("Type", vm.keyboardMode, tileSurface, sculpturalBg, inkFg, sculpturalFg, Modifier.weight(1f), {
                                        vm.toggleKeyboardMode(); onDismiss()
                                    }) {
                                        Icon(Icons.Outlined.Keyboard, null, Modifier.size(16.dp), tint = if (vm.keyboardMode) sculpturalFg else inkFg)
                                    }
                                }
                            }
                        }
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

@Composable
private fun PrismQuickMiniButton(
    label: String,
    enabled: Boolean,
    active: Boolean,
    tileSurface: Color,
    activeBg: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) activeBg else tileSurface)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PrismQuickInsertTile(
    label: String,
    active: Boolean,
    tileSurface: Color,
    activeBg: Color,
    fg: Color,
    activeFg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(if (active) 13.dp else 16.dp)
    Column(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(if (active) activeBg else tileSurface)
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        icon()
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
            color = if (active) activeFg else fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current.density
    val slotPx = (44f * density).roundToInt()
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (center.x - slotPx / 2f).roundToInt(),
                    y = (center.y - slotPx / 2f).roundToInt(),
                )
            }
            .size(44.dp)
            .clip(CircleShape)
            .background(if (selected) selectedBg else Color.Transparent)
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
