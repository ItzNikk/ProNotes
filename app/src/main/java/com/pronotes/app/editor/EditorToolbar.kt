package com.pronotes.app.editor

import com.pronotes.app.ui.NaturalPalette
import com.pronotes.app.ui.craftElement
import com.pronotes.app.ui.craftTouchWave

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.pronotes.app.R
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.EraserMode
import com.pronotes.app.data.HighlighterMode
import com.pronotes.app.data.LassoMode
import com.pronotes.app.data.MotionStyle
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.data.ToolbarDock
import com.pronotes.app.data.ToolbarStyle
import com.pronotes.app.ui.AppContextMenu
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.ColorEditorDialog
import com.pronotes.app.ui.LocalMotionStyle
import com.pronotes.app.ui.LocalReduceEffects
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.LocalStudioPrismUi
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.ProIconView
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.Swatch
import com.pronotes.app.ui.ToolGlyph
import com.pronotes.app.ui.appPillShape
import com.pronotes.app.ui.tactilePressScale
import kotlin.math.abs

private val WorkbenchDarkBg = Color(0xFF131720)
private val WorkbenchDarkElevated = Color(0xFF1E2534)
private val WorkbenchLightBg = Color(0xFFFAF9F6)
private val WorkbenchLightElevated = Color(0xFFFFFFFF)

val LocalToolAnchorRegistry = staticCompositionLocalOf<MutableMap<Tool, Rect>?> { null }

@Composable
fun toolDisplayName(t: Tool): String {
    val s = com.pronotes.app.data.LocalAppStrings.current
    return when (t) {
        Tool.PEN -> s.toolPen
        Tool.CRAYON -> s.toolCrayon
        Tool.HIGHLIGHTER -> s.toolHighlighter
        Tool.ERASER -> s.toolEraser
        Tool.SHAPE -> s.toolShape
        Tool.LASSO -> s.toolLasso
        Tool.MINDMAP -> s.toolMindMap
        Tool.IMAGE -> s.toolImage
        Tool.TEXT -> s.toolText
        Tool.AUTO_TEXT -> s.toolAutoText
        Tool.STICKY -> s.toolSticky
        Tool.WEBLINK -> s.toolWebLink
        Tool.TAPE -> s.toolTape
        Tool.STICKER -> s.toolSticker
        Tool.LASER -> s.toolLaser
        Tool.TABLE -> "Table"
        Tool.DIAGRAM -> "Diagram"
    }
}

@Composable
fun shortToolLabel(t: Tool): String = toolDisplayName(t)

/**
 * Full-width or full-height studio workbench toolbar. Uses an open, hairline-separated drafting
 * rail where the active instrument rises on an elevated tonal pedestal paired with fast inline
 * stroke, mode, and colour controls.
 */
@Composable
fun AdaptiveFixedToolbar(
    vm: EditorViewModel,
    settings: AppSettings,
    darkUi: Boolean,
    activePopoverTool: Tool?,
    onTogglePopover: (Tool) -> Unit,
    onVideo: () -> Unit = {},
    calculatorOpen: Boolean = false,
    onToggleCalculator: () -> Unit = {},
    onSelectDock: (ToolbarDock) -> Unit,
    onSelectStyle: (ToolbarStyle) -> Unit,
    onResetPosition: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val natural = com.pronotes.app.ui.LocalNatural.current
    val custom = settings.toolbarPaper.argb?.let { Color(it) } ?: if (natural) NaturalPalette.orange else null
    val darkBar = custom?.let { it.luminance() < .35f } ?: darkUi
    val isVertical = settings.toolbarDock == ToolbarDock.LEFT || settings.toolbarDock == ToolbarDock.RIGHT
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val barBg = when {
        custom != null -> custom
        studioPrism && darkBar -> Color(0xEB151726)
        studioPrism -> Color(0xF5FFFFFF)
        darkBar -> Color(0xDE131720)
        else -> Color(0xECF8FAFC)
    }
    val barFg = if (darkBar) Color(0xFFF5F5FC) else Color(0xFF151624)
    val rimColor = if (darkBar) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val hairlineColor = if (darkBar) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val reduceEffects = LocalReduceEffects.current
    val context = LocalContext.current
    val store = remember(context) { SettingsStore.get(context) }
    val density = LocalDensity.current.density
    val visibleTools = remember(settings.toolbarTools) { ToolbarOrder.visible(settings.toolbarTools) }
    androidx.compose.runtime.LaunchedEffect(visibleTools) {
        if (visibleTools.isNotEmpty() && vm.tool !in visibleTools) {
            vm.tool = visibleTools.first()
        }
    }

    val barShape = if (studioPrism) RoundedCornerShape(24.dp) else RoundedCornerShape(0.dp)

    AppSurface(
        role = SurfaceRole.Chrome,
        containerColor = if (settings.toolbarPaper.argb == null && com.pronotes.app.ui.hasCraftBackgroundImage("Drawing toolbar")) Color.Transparent else barBg,
        contentColor = barFg,
        shape = barShape,
        shadowElevation = if (reduceEffects) 0.dp else if (studioPrism) 8.dp else 4.dp,
        borderColor = if (studioPrism) null else rimColor,
        contentPadding = PaddingValues(
            horizontal = if (isVertical) 6.dp else if (studioPrism) 12.dp else 10.dp,
            vertical = if (isVertical) 6.dp else 4.dp,
        ),
        modifier = modifier
            .craftElement("Drawing toolbar", isContainer = true)
            .then(if (isVertical) Modifier.fillMaxHeight().width(if (studioPrism) 70.dp else 68.dp) else Modifier.fillMaxWidth()),
    ) {
        BoxWithConstraints(
            modifier = if (isVertical) Modifier.fillMaxHeight() else Modifier.fillMaxWidth(),
        ) {
            val availablePx = with(LocalDensity.current) {
                if (isVertical) maxHeight.toPx().toInt() else maxWidth.toPx().toInt()
            }
            val hasOpts = toolHasInlineOptions(vm.tool)
            val narrow = !isVertical && maxWidth < 980.dp
            val slotPx = (50f * density).toInt()
            val reservedPx = when {
                isVertical -> if (hasOpts) (180f * density).toInt() else (112f * density).toInt()
                narrow -> (340f * density).toInt()
                hasOpts -> (276f * density).toInt()
                else -> (148f * density).toInt()
            }
            val layout = remember(settings.toolbarDock, settings.toolbarStyle, visibleTools, vm.tool, availablePx, slotPx, reservedPx, narrow) {
                ToolbarGeometry.computeAdaptiveLayout(
                    dockEdge = settings.toolbarDock,
                    style = ToolbarStyle.FIXED_BAR,
                    visibleTools = visibleTools,
                    activeTool = vm.tool,
                    availablePx = availablePx,
                    slotExtentPx = slotPx,
                    reservedPx = reservedPx,
                    minimumSlots = if (narrow) 1 else 3,
                )
            }

            val reorderTool = { toolToMove: Tool, step: Int ->
                val idx = visibleTools.indexOf(toolToMove)
                val targetIdx = (idx + step).coerceIn(0, visibleTools.lastIndex)
                if (idx >= 0 && targetIdx != idx) {
                    vm.notebookSettings.update {
                        it.copy(toolbarTools = ToolbarOrder.moveVisible(it.toolbarTools, toolToMove, visibleTools[targetIdx]))
                    }
                }
            }

            if (layout.orientation == ToolbarOrientation.VERTICAL) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ToolbarLayoutMenuButton(
                        settings = settings,
                        fgColor = barFg,
                        onUpdateTools = { newSpec ->
                            store.update { it.copy(toolbarTools = newSpec) }
                            vm.notebookSettings.update { it.copy(toolbarTools = newSpec) }
                        },
                        onSelectDock = onSelectDock,
                        onSelectStyle = onSelectStyle,
                        onResetPosition = onResetPosition,
                    )
                    ToolbarUndoRedoCluster(vm = vm, vertical = true, fgColor = barFg)
                    StudioHairline(vertical = false, color = hairlineColor)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (settings.videoInToolbar) {
                            IconButton(onClick = onVideo) {
                                Icon(Icons.Outlined.PlayCircleOutline, "Floating video", tint = barFg)
                            }
                        }
                        QuickCalculatorToolbarButton(
                            active = calculatorOpen,
                            fgColor = barFg,
                            onClick = onToggleCalculator,
                        )
                        layout.pinnedTools.forEach { t ->
                            ToolButton(
                                vm = vm,
                                t = t,
                                settings = settings,
                                darkUi = darkBar,
                                barFg = barFg,
                                popoverOpen = activePopoverTool == t,
                                verticalBar = true,
                                onOpenPopover = { onTogglePopover(t) },
                                onReorderStep = reorderTool,
                            )
                        }
                        if (layout.overflowTools.isNotEmpty()) {
                            OverflowToolsButton(
                                tools = layout.overflowTools,
                                vm = vm,
                                fgColor = barFg,
                                onPickTool = { picked ->
                                    if (vm.tool == picked) onTogglePopover(picked) else vm.tool = picked
                                },
                            )
                        }
                    }

                    if (toolHasInlineOptions(vm.tool)) {
                        StudioHairline(vertical = false, color = hairlineColor)
                        ToolOptions(
                            vm = vm,
                            vertical = true,
                            settings = settings,
                            dockFg = barFg,
                            darkDock = darkBar,
                        )
                    }
                }
            } else {
                val overflowButton = @Composable {
                    if (layout.overflowTools.isNotEmpty()) {
                        OverflowToolsButton(
                            tools = layout.overflowTools,
                            vm = vm,
                            fgColor = barFg,
                            onPickTool = { picked ->
                                if (vm.tool == picked) onTogglePopover(picked) else vm.tool = picked
                            },
                        )
                    }
                }
                val auxiliaryActions = @Composable {
                    if (settings.videoInToolbar) {
                        IconButton(
                            onClick = onVideo,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(Icons.Outlined.PlayCircleOutline, "Floating video", tint = barFg, modifier = Modifier.size(21.dp))
                        }
                    }
                    QuickCalculatorToolbarButton(
                        active = calculatorOpen,
                        fgColor = barFg,
                        onClick = onToggleCalculator,
                    )
                }
                val optionsRail = @Composable {
                    Row(
                        modifier = Modifier.craftElement("Tool options", isContainer = true)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ToolOptions(
                            vm = vm,
                            vertical = false,
                            settings = settings,
                            dockFg = barFg,
                            darkDock = darkBar,
                        )
                    }
                }
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Left: clean history cluster
                        ToolbarUndoRedoCluster(vm = vm, vertical = false, fgColor = barFg)
                        StudioHairline(vertical = true, color = hairlineColor)

                        // Center: open instrument rail + live tool inspector strip
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                layout.pinnedTools.forEach { t ->
                                    ToolButton(
                                        vm = vm,
                                        t = t,
                                        settings = settings,
                                        darkUi = darkBar,
                                        barFg = barFg,
                                        popoverOpen = activePopoverTool == t,
                                        verticalBar = false,
                                        onOpenPopover = { onTogglePopover(t) },
                                        onReorderStep = reorderTool,
                                    )
                                }
                                auxiliaryActions()
                                if (!narrow) overflowButton()
                            }

                            if (narrow) overflowButton()

                            if (hasOpts && !narrow) {
                                StudioHairline(vertical = true, color = hairlineColor)
                                optionsRail()
                            }
                        }

                        // Right: dock & toolbar style button
                        StudioHairline(vertical = true, color = hairlineColor)
                        ToolbarLayoutMenuButton(
                            settings = settings,
                            fgColor = barFg,
                            onUpdateTools = { newSpec ->
                                store.update { it.copy(toolbarTools = newSpec) }
                                vm.notebookSettings.update { it.copy(toolbarTools = newSpec) }
                            },
                            onSelectDock = onSelectDock,
                            onSelectStyle = onSelectStyle,
                            onResetPosition = onResetPosition,
                        )
                    }
                    if (hasOpts && narrow) optionsRail()
                }
            }
        }
    }
}

@Composable
private fun StudioHairline(vertical: Boolean, color: Color) {
    if (vertical) {
        Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(24.dp).background(color))
    } else {
        Box(Modifier.padding(vertical = 2.dp).height(1.dp).width(28.dp).background(color))
    }
}

private fun toolHasInlineOptions(t: Tool): Boolean = when (t) {
    Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT, Tool.HIGHLIGHTER, Tool.SHAPE, Tool.ERASER, Tool.LASSO, Tool.TEXT,
    Tool.TAPE, Tool.STICKY, Tool.WEBLINK, Tool.MINDMAP, Tool.TABLE, Tool.DIAGRAM,
    -> true
    else -> false
}

/**
 * Draggable floating studio dock rendered inside the canvas viewport with elevated tool pedestals,
 * hairline-separated contextual controls, and a tactile grip handle.
 */
@Composable
fun FloatingToolbarPill(
    vm: EditorViewModel,
    settings: AppSettings,
    darkUi: Boolean,
    area: IntSize,
    overlayFade: () -> Float,
    activePopoverTool: Tool?,
    onTogglePopover: (Tool) -> Unit,
    onVideo: () -> Unit = {},
    calculatorOpen: Boolean = false,
    onToggleCalculator: () -> Unit = {},
    onDragStart: () -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onSelectDock: (ToolbarDock) -> Unit,
    onSelectStyle: (ToolbarStyle) -> Unit,
    onResetPosition: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val natural = com.pronotes.app.ui.LocalNatural.current
    val custom = settings.toolbarPaper.argb?.let { Color(it) } ?: if (natural) NaturalPalette.orange else null
    val darkBar = custom?.let { it.luminance() < .35f } ?: darkUi
    val dockBg = if (darkBar) Color(0xDE131720) else Color(0xECF8FAFC)
    val dockFg = if (darkBar) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val hairlineColor = if (darkBar) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val reduceEffects = LocalReduceEffects.current
    val density = LocalDensity.current.density
    val visibleTools = remember(settings.toolbarTools) { ToolbarOrder.visible(settings.toolbarTools) }
    LaunchedEffect(visibleTools) {
        if (visibleTools.isNotEmpty() && vm.tool !in visibleTools) {
            vm.tool = visibleTools.first()
        }
    }
    val context = LocalContext.current
    val store = remember(context) { SettingsStore.get(context) }

    val narrow = area.width < 560f * density
    val layout = remember(settings.toolbarDock, settings.toolbarStyle, visibleTools, vm.tool, area, density, narrow) {
        val isVert = settings.toolbarDock == ToolbarDock.LEFT || settings.toolbarDock == ToolbarDock.RIGHT
        val availablePx = when {
            isVert -> area.height - (100f * density).toInt()
            narrow -> area.width - (24f * density).toInt()
            else -> area.width - (140f * density).toInt()
        }
        ToolbarGeometry.computeAdaptiveLayout(
            dockEdge = settings.toolbarDock,
            style = if (settings.toolbarStyle == ToolbarStyle.FIXED_BAR) ToolbarStyle.FLOATING_PILL else settings.toolbarStyle,
            visibleTools = visibleTools,
            activeTool = vm.tool,
            availablePx = if (narrow && !isVert) availablePx else availablePx.coerceAtLeast((220f * density).toInt()),
            slotExtentPx = (48f * density).toInt(),
            reservedPx = when {
                isVert -> (108f * density).toInt()
                narrow -> (192f * density).toInt()
                else -> (196f * density).toInt()
            },
            minimumSlots = if (narrow && !isVert) 1 else 3,
        )
    }

    val isVertical = layout.orientation == ToolbarOrientation.VERTICAL
    val dens = LocalDensity.current
    val areaW = with(dens) { area.width.toDp() }
    val areaH = with(dens) { area.height.toDp() }
    val maxDockW = if (isVertical) 66.dp else (areaW - 24.dp).coerceAtLeast(0.dp)
    val maxDockH = if (isVertical) (areaH - 24.dp).coerceAtLeast(220.dp) else 84.dp

    val dragHandleDesc = stringResource(R.string.toolbar_drag_handle)
    val latestDragStart by androidx.compose.runtime.rememberUpdatedState(onDragStart)
    val latestDragDelta by androidx.compose.runtime.rememberUpdatedState(onDragDelta)
    val latestDragEnd by androidx.compose.runtime.rememberUpdatedState(onDragEnd)

    val dragHandleModifier = Modifier
        .defaultMinSize(minWidth = if (isVertical) 44.dp else 30.dp, minHeight = if (isVertical) 30.dp else 44.dp)
        .clip(RoundedCornerShape(14.dp))
        .semantics { contentDescription = dragHandleDesc }
        .focusable()
        .pointerInput(Unit) {
            var accumDelta = Offset.Zero
            detectDragGestures(
                onDragStart = {
                    accumDelta = Offset.Zero
                    latestDragStart()
                },
                onDragCancel = { latestDragEnd() },
                onDragEnd = { latestDragEnd() },
                onDrag = { change, dragAmount ->
                    change.consume()
                    accumDelta += dragAmount
                    latestDragDelta(accumDelta)
                },
            )
        }

    val studioPrismPill = com.pronotes.app.ui.LocalStudioPrismUi.current
    val pillBg = when {
        custom != null -> custom
        studioPrismPill && darkBar -> Color(0xEB151726)
        studioPrismPill -> Color(0xF6FFFFFF)
        else -> dockBg
    }
    val pillShape = when {
        studioPrismPill -> RoundedCornerShape(32.dp)
        isVertical -> RoundedCornerShape(24.dp)
        else -> RoundedCornerShape(22.dp)
    }
    AppSurface(
        role = SurfaceRole.Chrome,
        containerColor = if (settings.toolbarPaper.argb == null && com.pronotes.app.ui.hasCraftBackgroundImage("Drawing toolbar")) Color.Transparent else pillBg,
        contentColor = dockFg,
        shape = pillShape,
        shadowElevation = if (reduceEffects) 0.dp else if (studioPrismPill) 16.dp else 14.dp,
        borderColor = if (studioPrismPill) null else Color.White.copy(alpha = 0.16f),
        contentPadding = PaddingValues(
            horizontal = if (isVertical) 6.dp else if (studioPrismPill) 11.dp else 8.dp,
            vertical = if (isVertical) 8.dp else if (studioPrismPill) 6.dp else 5.dp,
        ),
        modifier = modifier.craftElement("Drawing toolbar", isContainer = true)
            .then(
                if (studioPrismPill) {
                    Modifier.border(
                        width = 1.25.dp,
                        brush = StudioPrism.aiEnergyAuraBrush(darkBar, alpha = if (darkBar) 0.52f else 0.36f),
                        shape = pillShape,
                    )
                } else Modifier,
            )
            .then(if (isVertical) Modifier.width(if (studioPrismPill) 70.dp else 66.dp) else Modifier.widthIn(max = maxDockW))
            .then(if (isVertical) Modifier.heightIn(max = maxDockH) else Modifier.heightIn(min = if (studioPrismPill) 60.dp else 56.dp, max = 72.dp))
            .graphicsLayer { alpha = overlayFade() },
    ) {
        val reorderTool = { toolToMove: Tool, step: Int ->
            val idx = visibleTools.indexOf(toolToMove)
            val targetIdx = (idx + step).coerceIn(0, visibleTools.lastIndex)
            if (idx >= 0 && targetIdx != idx) {
                vm.notebookSettings.update {
                    it.copy(toolbarTools = ToolbarOrder.moveVisible(it.toolbarTools, toolToMove, visibleTools[targetIdx]))
                }
            }
        }

        if (isVertical) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(dragHandleModifier, contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(24.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(dockFg.copy(alpha = 0.32f)),
                    )
                }
                ToolbarLayoutMenuButton(
                    settings = settings,
                    fgColor = dockFg,
                    onUpdateTools = { newSpec ->
                        store.update { it.copy(toolbarTools = newSpec) }
                        vm.notebookSettings.update { it.copy(toolbarTools = newSpec) }
                    },
                    onSelectDock = onSelectDock,
                    onSelectStyle = onSelectStyle,
                    onResetPosition = onResetPosition,
                )
                StudioHairline(vertical = false, color = hairlineColor)
                if (settings.videoInToolbar) {
                    IconButton(onClick = onVideo) {
                        Icon(Icons.Outlined.PlayCircleOutline, "Floating video", tint = dockFg)
                    }
                }
                QuickCalculatorToolbarButton(
                    active = calculatorOpen,
                    fgColor = dockFg,
                    onClick = onToggleCalculator,
                )
                layout.pinnedTools.forEach { t ->
                    ToolButton(
                        vm = vm,
                        t = t,
                        settings = settings,
                        darkUi = darkBar,
                        barFg = dockFg,
                        popoverOpen = activePopoverTool == t,
                        verticalBar = true,
                        onOpenPopover = { onTogglePopover(t) },
                        onReorderStep = reorderTool,
                    )
                }
                if (layout.overflowTools.isNotEmpty()) {
                    OverflowToolsButton(
                        tools = layout.overflowTools,
                        vm = vm,
                        fgColor = dockFg,
                        onPickTool = { picked ->
                            if (vm.tool == picked) onTogglePopover(picked) else vm.tool = picked
                        },
                    )
                }
                if (layout.showInlineOptions && toolHasInlineOptions(vm.tool)) {
                    StudioHairline(vertical = false, color = hairlineColor)
                    ToolOptions(vm = vm, vertical = true, settings = settings, dockFg = dockFg, darkDock = darkBar)
                }
            }
        } else {
            val auxiliaryActions = @Composable {
                if (settings.videoInToolbar) {
                    IconButton(onClick = onVideo) {
                        Icon(Icons.Outlined.PlayCircleOutline, "Floating video", tint = dockFg)
                    }
                }
                QuickCalculatorToolbarButton(
                    active = calculatorOpen,
                    fgColor = dockFg,
                    onClick = onToggleCalculator,
                )
            }
            val overflowButton = @Composable {
                if (layout.overflowTools.isNotEmpty()) {
                    OverflowToolsButton(
                        tools = layout.overflowTools,
                        vm = vm,
                        fgColor = dockFg,
                        onPickTool = { picked ->
                            if (vm.tool == picked) onTogglePopover(picked) else vm.tool = picked
                        },
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(dragHandleModifier, contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(4.dp)
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(dockFg.copy(alpha = 0.34f)),
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (!narrow) auxiliaryActions()
                    layout.pinnedTools.forEach { t ->
                        ToolButton(
                            vm = vm,
                            t = t,
                            settings = settings,
                            darkUi = darkBar,
                            barFg = dockFg,
                            popoverOpen = activePopoverTool == t,
                            verticalBar = false,
                            onOpenPopover = { onTogglePopover(t) },
                            onReorderStep = reorderTool,
                        )
                    }
                    if (narrow) auxiliaryActions() else overflowButton()
                }
                if (narrow) overflowButton()
                if (!narrow && layout.showInlineOptions && toolHasInlineOptions(vm.tool)) {
                    StudioHairline(vertical = true, color = hairlineColor)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ToolOptions(vm = vm, vertical = false, settings = settings, dockFg = dockFg, darkDock = darkBar)
                    }
                }
                StudioHairline(vertical = true, color = hairlineColor)
                ToolbarLayoutMenuButton(
                    settings = settings,
                    fgColor = dockFg,
                    onUpdateTools = { newSpec ->
                        store.update { it.copy(toolbarTools = newSpec) }
                        vm.notebookSettings.update { it.copy(toolbarTools = newSpec) }
                    },
                    onSelectDock = onSelectDock,
                    onSelectStyle = onSelectStyle,
                    onResetPosition = onResetPosition,
                )
            }
        }
    }
}

@Composable
private fun ToolbarUndoRedoCluster(
    vm: EditorViewModel,
    vertical: Boolean,
    fgColor: Color,
) {
    val undoLabel = stringResource(R.string.toolbar_undo)
    val redoLabel = stringResource(R.string.toolbar_redo)
    val items = @Composable {
        val undoHaptics = com.pronotes.app.ui.rememberProHaptics()
        val undoInteraction = remember { MutableInteractionSource() }
        val redoInteraction = remember { MutableInteractionSource() }
        val lightSurface = fgColor.luminance() < .45f
        val undoPurple = if (lightSurface) Color(0xFF55318C) else Color(0xFFCCB5FF)
        val redoPink = if (lightSurface) Color(0xFF952348) else Color(0xFFFFABCA)
        Box(
            modifier = Modifier
                .craftTouchWave("toolbar_undo")
                .defaultMinSize(minWidth = 46.dp, minHeight = 46.dp)
                .tactilePressScale(undoInteraction, enabled = vm.canUndo, pressedScale = 0.88f)
                .clip(CircleShape)
                .focusable()
                .clickable(
                    interactionSource = undoInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    enabled = vm.canUndo,
                    role = Role.Button,
                    onClickLabel = undoLabel,
                    onClick = { undoHaptics.tick(); vm.undo() },
                ),
            contentAlignment = Alignment.Center,
        ) {
            ProIconView(ProIcon.UNDO, if (vm.canUndo) undoPurple else undoPurple.copy(alpha = 0.30f), Modifier.size(18.dp))
        }
        Box(
            modifier = Modifier
                .craftTouchWave("toolbar_redo")
                .defaultMinSize(minWidth = 46.dp, minHeight = 46.dp)
                .tactilePressScale(redoInteraction, enabled = vm.canRedo, pressedScale = 0.88f)
                .clip(CircleShape)
                .focusable()
                .clickable(
                    interactionSource = redoInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    enabled = vm.canRedo,
                    role = Role.Button,
                    onClickLabel = redoLabel,
                    onClick = { undoHaptics.tick(); vm.redo() },
                ),
            contentAlignment = Alignment.Center,
        ) {
            ProIconView(ProIcon.REDO, if (vm.canRedo) redoPink else redoPink.copy(alpha = 0.30f), Modifier.size(18.dp))
        }
    }
    if (vertical) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { items() }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) { items() }
    }
}

@Composable
private fun OverflowToolsButton(
    tools: List<Tool>,
    vm: EditorViewModel,
    fgColor: Color,
    onPickTool: (Tool) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var lastDismissMs by remember { mutableStateOf(0L) }
    var anchorBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val desc = stringResource(R.string.toolbar_more_tools)
    val hasActiveOverflow = tools.any { it == vm.tool }
    val interaction = remember { MutableInteractionSource() }
    val menuItems = tools.map { tool ->
        val name = toolDisplayName(tool)
        val ink = Color(
            when (tool) {
                Tool.LASER -> vm.settingsFlow.value.laserColor
                else -> vm.styleFor(tool)?.color ?: vm.penStyle.color
            },
        )
        AppMenuItem(
            label = name,
            selected = vm.tool == tool,
            icon = {
                    val colors = MaterialTheme.colorScheme
                    val visibleInk = if (com.pronotes.app.ui.contrastRatio(ink, colors.surface) >= 3f) ink else colors.onSurface
                    ToolGlyph(tool, colors.onSurface, visibleInk, Modifier.size(18.dp), active = vm.tool == tool)
                },
            onClick = { onPickTool(tool) },
        )
    }
    Box {
        Box(
            modifier = Modifier
                .craftTouchWave("toolbar_overflow")
                .defaultMinSize(minWidth = 46.dp, minHeight = 46.dp)
                .onGloballyPositioned { if (it.isAttached) anchorBounds = it.boundsInWindow() }
                .tactilePressScale(interaction, pressedScale = 0.90f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (hasActiveOverflow) ProButtonPalette.ElectricBlue.copy(alpha = 0.14f) else Color.Transparent)
                .semantics { contentDescription = desc }
                .focusable()
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = desc,
                ) {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (open) {
                        open = false
                        lastDismissMs = now
                    } else if (now - lastDismissMs > 180L) {
                        open = true
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.MoreHoriz,
                contentDescription = desc,
                tint = if (hasActiveOverflow) ProButtonPalette.ElectricBlue else fgColor.copy(alpha = 0.80f),
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 9.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(ProButtonPalette.ElectricBlue),
            )
        }
        AppContextMenu(
            expanded = open,
            onDismissRequest = {
                open = false
                lastDismissMs = android.os.SystemClock.uptimeMillis()
            },
            items = menuItems,
            anchorBoundsInWindow = anchorBounds,
        )
    }
}

@Composable
private fun ToolbarLayoutMenuButton(
    settings: AppSettings,
    fgColor: Color,
    onUpdateTools: (String) -> Unit,
    onSelectDock: (ToolbarDock) -> Unit,
    onSelectStyle: (ToolbarStyle) -> Unit,
    onResetPosition: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var lastDismissMs by remember { mutableStateOf(0L) }
    var showCustomize by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val desc = stringResource(R.string.toolbar_layout_menu)
    val interaction = remember { MutableInteractionSource() }
    Box {
        Box(
            modifier = Modifier
                .craftTouchWave("toolbar_layout")
                .defaultMinSize(minWidth = 46.dp, minHeight = 46.dp)
                .onGloballyPositioned { if (it.isAttached) anchorBounds = it.boundsInWindow() }
                .tactilePressScale(interaction, pressedScale = 0.90f)
                .clip(CircleShape)
                .semantics { contentDescription = desc }
                .focusable()
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = desc,
                ) {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (open) {
                        open = false
                        lastDismissMs = now
                    } else if (now - lastDismissMs > 180L) {
                        open = true
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            ProIconView(ProIcon.TOOLBAR, fgColor.copy(alpha = 0.82f), Modifier.size(18.dp))
        }
        AppContextMenu(
            expanded = open,
            onDismissRequest = {
                open = false
                lastDismissMs = android.os.SystemClock.uptimeMillis()
            },
            anchorBoundsInWindow = anchorBounds,
            items = listOf(
                AppMenuItem("Customize tools…") { showCustomize = true },
                AppMenuItem(stringResource(R.string.toolbar_style_fixed), selected = settings.toolbarStyle == ToolbarStyle.FIXED_BAR) {
                    onSelectStyle(ToolbarStyle.FIXED_BAR)
                },
                AppMenuItem(stringResource(R.string.toolbar_style_floating), selected = settings.toolbarStyle == ToolbarStyle.FLOATING_PILL) {
                    onSelectStyle(ToolbarStyle.FLOATING_PILL)
                },
                AppMenuItem(stringResource(R.string.toolbar_style_compact), selected = settings.toolbarStyle == ToolbarStyle.COMPACT) {
                    onSelectStyle(ToolbarStyle.COMPACT)
                },
                AppMenuItem(stringResource(R.string.toolbar_dock_top), selected = settings.toolbarDock == ToolbarDock.TOP) {
                    onSelectDock(ToolbarDock.TOP)
                },
                AppMenuItem(stringResource(R.string.toolbar_dock_bottom), selected = settings.toolbarDock == ToolbarDock.BOTTOM) {
                    onSelectDock(ToolbarDock.BOTTOM)
                },
                AppMenuItem(stringResource(R.string.toolbar_dock_left), selected = settings.toolbarDock == ToolbarDock.LEFT) {
                    onSelectDock(ToolbarDock.LEFT)
                },
                AppMenuItem(stringResource(R.string.toolbar_dock_right), selected = settings.toolbarDock == ToolbarDock.RIGHT) {
                    onSelectDock(ToolbarDock.RIGHT)
                },
                AppMenuItem(stringResource(R.string.toolbar_dock_floating), selected = settings.toolbarDock == ToolbarDock.FREE) {
                    onSelectDock(ToolbarDock.FREE)
                },
                AppMenuItem(stringResource(R.string.toolbar_reset_position)) {
                    onResetPosition()
                },
            ),
        )
    }
    if (showCustomize) {
        CustomizeToolbarDialog(
            spec = settings.toolbarTools,
            onSpecChange = onUpdateTools,
            onDismiss = { showCustomize = false },
        )
    }
}

@Composable
private fun CustomizeToolbarDialog(
    spec: String,
    onSpecChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val entries = remember(spec) { ToolbarOrder.parse(spec) }
    com.pronotes.app.ui.AppDialog(
        onDismissRequest = onDismiss,
        title = {
            com.pronotes.app.ui.GradientTitle("Customize Toolbar Tools", MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "Enable or disable specific tools, or toggle optional Auto-Text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                entries.forEachIndexed { idx, (tool, visible) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSpecChange(ToolbarOrder.setVisible(spec, tool, !visible))
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProIconView(com.pronotes.app.ui.iconFor(tool), MaterialTheme.colorScheme.onSurface, Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = toolDisplayName(tool),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            if (tool == Tool.AUTO_TEXT) {
                                Text(
                                    "Optional · Writes & auto-converts ink to text",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (tool == Tool.WEBLINK) {
                                Text(
                                    "Embed live interactive web pages right on your notes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                val next = entries.toMutableList().apply {
                                    val moved = removeAt(idx)
                                    add(idx - 1, moved)
                                }
                                onSpecChange(ToolbarOrder.encode(next))
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            enabled = idx < entries.lastIndex,
                            onClick = {
                                val next = entries.toMutableList().apply {
                                    val moved = removeAt(idx)
                                    add(idx + 1, moved)
                                }
                                onSpecChange(ToolbarOrder.encode(next))
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                        com.pronotes.app.ui.AppToggle(
                            checked = visible,
                            onCheckedChange = { checked ->
                                onSpecChange(ToolbarOrder.setVisible(spec, tool, checked))
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { onSpecChange("") }) { Text("Reset defaults") }
        },
    )
}

/**
 * Tactile studio instrument pedestal. Inactive tools rest flush on the rail; the selected tool
 * lifts slightly onto an elevated ink-tinted pedestal with a bold base indicator bar and chevron.
 */
@Composable
fun ToolButton(
    vm: EditorViewModel,
    t: Tool,
    settings: AppSettings,
    darkUi: Boolean,
    barFg: Color,
    popoverOpen: Boolean,
    verticalBar: Boolean = false,
    onOpenPopover: () -> Unit,
    onReorderStep: ((Tool, Int) -> Unit)? = null,
) {
    val selected = vm.tool == t
    val motion = LocalMotionStyle.current
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    val name = toolDisplayName(t)
    val ink = Color(
        vm.styleFor(t)?.color ?: when (t) {
            Tool.TAPE -> vm.tapeColor
            Tool.STICKY -> vm.stickyColor
            Tool.WEBLINK -> vm.webLinkColor
            Tool.TABLE -> vm.tableColor
            Tool.DIAGRAM -> vm.diagramColor
            Tool.LASER -> settings.laserColor
            Tool.TEXT -> vm.textColor ?: vm.penStyle.color
            else -> vm.penStyle.color
        },
    )
    val hasColorBar = t in setOf(Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT, Tool.HIGHLIGHTER, Tool.SHAPE, Tool.TEXT, Tool.TAPE, Tool.STICKY, Tool.WEBLINK, Tool.MINDMAP, Tool.LASER, Tool.TABLE, Tool.DIAGRAM)
    val accent = if (hasColorBar) {
        // Ensure near-black ink reads brightly on the pure black toolbar in both themes
        if (ink.luminance() < 0.08f) Color(0xFF93C5FD) else ink
    } else {
        ProButtonPalette.ElectricBlue
    }

    val tileW = (42 * settings.toolbarSize.scale).coerceIn(38f, 48f).dp
    val tileH = (42 * settings.toolbarSize.scale).coerceIn(38f, 48f).dp
    val density = LocalDensity.current.density
    var hovered by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var stretchDx by remember { mutableFloatStateOf(0f) }
    var stretchDy by remember { mutableFloatStateOf(0f) }

    val springDamping = when (motion) {
        MotionStyle.SPRING -> 0.58f
        MotionStyle.MINIMAL_CRISP -> Spring.DampingRatioNoBouncy
        MotionStyle.REDUCED -> 1f
    }
    val offsetXState = animateFloatAsState(
        targetValue = if (dragging) stretchDx.coerceIn(-22f * density, 22f * density) else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = springDamping, stiffness = Spring.StiffnessMedium),
        label = "ox",
    )
    val offsetYState = animateFloatAsState(
        targetValue = if (dragging) stretchDy.coerceIn(-22f * density, 22f * density) else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = springDamping, stiffness = Spring.StiffnessMedium),
        label = "oy",
    )
    val liftDpState = animateDpAsState(
        targetValue = when {
            dragging -> (-5).dp
            selected && !verticalBar -> (-2).dp
            hovered && !verticalBar -> (-1).dp
            else -> 0.dp
        },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
        label = "lift",
    )

    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val latestReorder by androidx.compose.runtime.rememberUpdatedState(onReorderStep)
    val latestOpenPopover by androidx.compose.runtime.rememberUpdatedState(onOpenPopover)
    val dragReorderMod = if (onReorderStep == null) Modifier else Modifier.pointerInput(t, verticalBar, density) {
        val stepPx = 36f * density
        var didMove = false
        detectDragGesturesAfterLongPress(
            onDragStart = {
                dragging = true
                didMove = false
                dragAccum = 0f
                stretchDx = 0f
                stretchDy = 0f
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            },
            onDragEnd = {
                val openDefaults = !didMove
                dragging = false
                dragAccum = 0f
                stretchDx = 0f
                stretchDy = 0f
                if (openDefaults) {
                    vm.tool = t
                    latestOpenPopover()
                }
            },
            onDragCancel = {
                dragging = false
                dragAccum = 0f
                stretchDx = 0f
                stretchDy = 0f
            },
            onDrag = { change, dragAmount ->
                change.consume()
                val primaryDelta = if (verticalBar) dragAmount.y else dragAmount.x
                dragAccum += primaryDelta
                stretchDx = (stretchDx + dragAmount.x * 0.65f).coerceIn(-20f * density, 20f * density)
                stretchDy = (stretchDy + dragAmount.y * 0.65f).coerceIn(-20f * density, 20f * density)
                while (dragAccum >= stepPx) {
                    didMove = true
                    dragAccum -= stepPx
                    latestReorder?.invoke(t, 1)
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                }
                while (dragAccum <= -stepPx) {
                    didMove = true
                    dragAccum += stepPx
                    latestReorder?.invoke(t, -1)
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                }
            },
        )
    }

    val expressive = com.pronotes.app.ui.LocalMaterial3Expressive.current
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val minimalMono = !studioPrism && com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val scheme = MaterialTheme.colorScheme
    val natural = com.pronotes.app.ui.LocalNatural.current
    val pedestalBg = if (darkUi) WorkbenchDarkElevated else Color.White
    val prismToolAccent = when (t) {
        Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT -> com.pronotes.app.ui.StudioPrism.berry(darkUi)
        Tool.HIGHLIGHTER -> com.pronotes.app.ui.StudioPrism.amber(darkUi)
        Tool.ERASER -> com.pronotes.app.ui.StudioPrism.coral(darkUi)
        Tool.SHAPE, Tool.TABLE -> com.pronotes.app.ui.StudioPrism.mint(darkUi)
        Tool.LASSO, Tool.DIAGRAM, Tool.MINDMAP -> com.pronotes.app.ui.StudioPrism.periwinkle(darkUi)
        Tool.TEXT, Tool.WEBLINK -> com.pronotes.app.ui.StudioPrism.sky(darkUi)
        Tool.STICKY -> com.pronotes.app.ui.StudioPrism.tangerine(darkUi)
        Tool.TAPE, Tool.STICKER, Tool.IMAGE -> com.pronotes.app.ui.StudioPrism.coral(darkUi)
        Tool.LASER -> com.pronotes.app.ui.StudioPrism.berry(darkUi)
    }
    val activeAccent = when {
        natural && !darkUi -> com.pronotes.app.ui.NaturalPalette.accent(t.ordinal)
        minimalMono -> scheme.primary
        studioPrism -> prismToolAccent
        else -> accent
    }
    val targetSlotBg = when {
        selected && natural -> if (darkUi) Color(0xFF34435A) else NaturalPalette.mint
        dragging -> activeAccent.copy(alpha = 0.28f)
        selected && studioPrism -> activeAccent.copy(alpha = if (darkUi) 0.28f else 0.18f)
        selected && expressive -> activeAccent.copy(alpha = 0.30f)
        selected -> androidx.compose.ui.graphics.lerp(pedestalBg, activeAccent, 0.18f)
        hovered -> barFg.copy(alpha = 0.06f)
        else -> Color.Transparent
    }
    val animatedSlotBgState = animateColorAsState(
        targetValue = targetSlotBg,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = if (studioPrism) 0.82f else if (expressive) 0.58f else 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "slotBg",
    )
    val selectedScaleState = animateFloatAsState(
        targetValue = when {
            expressive && selected -> 1.07f
            studioPrism && selected -> 1.06f
            else -> 1f
        },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "toolExpressiveScale",
    )
    val paper = settings.toolbarPaper.argb?.let { Color(it) }
        ?: if (natural) NaturalPalette.orange else pedestalBg
    val slot = androidx.compose.ui.graphics.lerp(paper, targetSlotBg.copy(alpha = 1f), targetSlotBg.alpha)
    val fallback = if (slot.luminance() > .18f) Color.Black else Color.White
    val edge = if (com.pronotes.app.ui.contrastRatio(activeAccent, slot) >= 3f) activeAccent else fallback
    val prismCornerDp by animateDpAsState(
        targetValue = StudioPrism.morphingCornerDp(selected || dragging, idleDp = 22.dp, activeDp = 13.dp),
        animationSpec = if (reduceMotion) snap() else StudioPrism.expressiveDpSpring(),
        label = "prismToolMorph",
    )
    val pedestalShape = when {
        studioPrism -> RoundedCornerShape(prismCornerDp)
        expressive -> CircleShape
        else -> RoundedCornerShape(14.dp)
    }
    val buttonInteraction = remember { MutableInteractionSource() }
    val toolAnchorRegistry = LocalToolAnchorRegistry.current
    val proToolHaptics = com.pronotes.app.ui.rememberProHaptics()

    Box(
        modifier = Modifier.craftElement(name)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    toolAnchorRegistry?.put(t, coords.boundsInWindow())
                }
            }
            .tactilePressScale(buttonInteraction, pressedScale = 0.91f)
            .then(dragReorderMod)
            .clip(pedestalShape)
            .semantics { contentDescription = name }
            .focusable()
            .clickable(
                interactionSource = buttonInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClickLabel = name,
            ) {
                proToolHaptics.tap()
                if (!selected) {
                    vm.tool = t
                    if (t == Tool.STICKY && !vm.stickyModeChosen) {
                        onOpenPopover()
                    }
                } else {
                    onOpenPopover()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = tileW, height = tileH)
                .graphicsLayer {
                    translationX = offsetXState.value
                    translationY = offsetYState.value + liftDpState.value.toPx()
                    val sc = if (dragging && !reduceMotion) 1.09f else selectedScaleState.value
                    scaleX = sc
                    scaleY = sc
                }
                .then(
                    if ((selected || dragging) && !reduceEffects) {
                        Modifier.shadow(
                            elevation = if (darkUi) 2.dp else 1.dp,
                            shape = pedestalShape,
                            ambientColor = accent.copy(alpha = 0.35f),
                            spotColor = accent.copy(alpha = 0.35f),
                        )
                    } else Modifier,
                )
                .clip(pedestalShape)
                .drawBehind {
                    val fill = animatedSlotBgState.value
                    if (fill.alpha > 0.001f) drawRect(color = fill)
                }
                .then(
                    when {
                        selected || dragging || popoverOpen -> Modifier.border(1.5.dp, edge, pedestalShape)
                        hovered -> Modifier.border(1.dp, edge, pedestalShape)
                        else -> Modifier
                    },
                )
                .pointerInput(t) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            when (event.type) {
                                PointerEventType.Enter -> hovered = true
                                PointerEventType.Exit -> hovered = false
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val preferredTint = when {
                t == Tool.LASER -> ink.copy(alpha = 1f)
                selected && natural && !darkUi -> activeAccent
                selected -> barFg
                natural && !darkUi -> com.pronotes.app.ui.NaturalPalette.accent(t.ordinal)
                else -> barFg.copy(alpha = 0.88f)
            }
            val solidInk = ink.copy(alpha = 1f)
            val glyphTint = if (hasColorBar && com.pronotes.app.ui.contrastRatio(solidInk, preferredTint) < 2f) {
                listOf(Color(0xFF6588AE), Color(0xFF946080), Color(0xFFFFCB5B), fallback)
                    .firstOrNull { com.pronotes.app.ui.contrastRatio(it, slot) >= 3f &&
                        com.pronotes.app.ui.contrastRatio(it, solidInk) >= 3f } ?: fallback
            } else preferredTint.takeIf { com.pronotes.app.ui.contrastRatio(it, slot) >= 4.5f } ?: fallback
            ToolGlyph(
                tool = t,
                tint = glyphTint,
                inkColor = ink,
                modifier = Modifier.size((21 * settings.toolbarSize.scale).dp),
                active = selected || dragging,
            )

            if (selected) {
                Icon(
                    if (popoverOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = glyphTint,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                        .size(11.dp),
                )
            }
        }

        if (hovered && !dragging && !popoverOpen && settings.showHoverTooltips && settings.hoverCursor) {
            Popup(
                alignment = Alignment.BottomCenter,
                offset = IntOffset(0, (44 * density).toInt()),
                properties = PopupProperties(focusable = false),
            ) {
                com.pronotes.app.ui.ForceHighRefreshPopupWindow()
                AppSurface(
                    role = SurfaceRole.Popover,
                    shape = appPillShape(),
                    shadowElevation = 6.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun ToolOptions(
    vm: EditorViewModel,
    vertical: Boolean,
    settings: AppSettings,
    dockFg: Color = MaterialTheme.colorScheme.onSurface,
    darkDock: Boolean = false,
) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore.get(context) }
    val reduceMotion = LocalReduceMotion.current
    AnimatedContent(
        targetState = vm.tool,
        transitionSpec = {
            if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
            else fadeIn() togetherWith fadeOut()
        },
        label = "options",
    ) { t ->
        val content = @Composable {
            val style = vm.styleFor(t)
            when {
                t == Tool.PEN && style != null -> {
                    if (!vertical) {
                        PenTypeDropdownChip(
                            penType = vm.penType,
                            inkColor = Color(style.color),
                            fg = dockFg,
                            darkDock = darkDock,
                            onSelect = { vm.penType = it },
                        )
                    }
                    StyleOptions(vm, t, style, dockFg, darkDock, vertical)
                }
                t == Tool.CRAYON && style != null -> {
                    if (!vertical) {
                        val grainPct = (settings.toolDefaults.crayonGrain * 100).toInt()
                        StudioQuickChip(
                            label = "Wax $grainPct%",
                            active = true,
                            accent = Color(style.color),
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            val nextGrain = when {
                                settings.toolDefaults.crayonGrain < 0.45f -> 0.65f
                                settings.toolDefaults.crayonGrain < 0.85f -> 0.95f
                                else -> 0.30f
                            }
                            vm.notebookSettings.update { it.copy(toolDefaults = it.toolDefaults.copy(crayonGrain = nextGrain)) }
                        }
                    }
                    StyleOptions(vm, t, style, dockFg, darkDock, vertical)
                }
                t == Tool.AUTO_TEXT -> {
                    if (!vertical) {
                        StudioQuickChip(
                            label = "Auto → Text",
                            active = true,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {}
                    }
                    StyleOptions(vm, Tool.PEN, vm.penStyle, dockFg, darkDock, vertical)
                }
                t == Tool.HIGHLIGHTER && style != null -> {
                    if (!vertical) {
                        val modeLabel = when (settings.highlighterMode) {
                            HighlighterMode.AUTO -> "Auto"
                            HighlighterMode.STRAIGHT -> "Straight"
                            HighlighterMode.FREEHAND -> "Free"
                        }
                        StudioQuickChip(
                            label = modeLabel,
                            active = settings.highlighterMode != HighlighterMode.FREEHAND,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            val list = HighlighterMode.entries
                            val next = list[(list.indexOf(settings.highlighterMode) + 1) % list.size]
                            vm.notebookSettings.update { it.copy(highlighterMode = next) }
                        }
                    }
                    StyleOptions(vm, t, style, dockFg, darkDock, vertical)
                }
                t == Tool.SHAPE && style != null -> {
                    if (!vertical) {
                        StudioQuickChip(
                            label = vm.shapeKind.label,
                            active = vm.shapeKind != ShapeKind.AUTO,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            val quickKinds = listOf(
                                ShapeKind.AUTO,
                                ShapeKind.LINE,
                                ShapeKind.ARROW,
                                ShapeKind.RECT,
                                ShapeKind.ELLIPSE,
                                ShapeKind.TRIANGLE,
                                ShapeKind.HEART,
                                ShapeKind.CLOUD,
                                ShapeKind.CLOUD_BORDER,
                            )
                            val idx = quickKinds.indexOf(vm.shapeKind)
                            vm.shapeKind = quickKinds[(idx + 1) % quickKinds.size]
                        }
                        if (vm.shapeKind.closed || vm.shapeKind == ShapeKind.AUTO) {
                            StudioQuickChip(
                                label = if (vm.shapeFillOn) "Fill: On" else "Fill",
                                active = vm.shapeFillOn,
                                accent = ProButtonPalette.ElectricBlue,
                                fg = dockFg,
                                darkDock = darkDock,
                            ) {
                                vm.shapeFillOn = !vm.shapeFillOn
                            }
                        }
                    }
                    StyleOptions(vm, t, style, dockFg, darkDock, vertical)
                }
                style != null -> StyleOptions(vm, t, style, dockFg, darkDock, vertical)
                t == Tool.ERASER -> {
                    SizeDots(listOf(8f, 16f, 30f), listOf(8f, 16f, 30f)[vm.eraserSize], ring = true, fg = dockFg, darkDock = darkDock) { s ->
                        vm.eraserCustomDp = null
                        vm.eraserSize = listOf(8f, 16f, 30f).indexOf(s).coerceIn(0, 2)
                    }
                    if (!vertical) {
                        StudioQuickChip(
                            label = if (settings.eraserMode == EraserMode.PIXEL) "Pixel" else "Stroke",
                            active = settings.eraserMode == EraserMode.PIXEL,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            vm.notebookSettings.update {
                                it.copy(eraserMode = if (it.eraserMode == EraserMode.PIXEL) EraserMode.STROKE else EraserMode.PIXEL)
                            }
                        }
                        val ef = settings.eraserFilter
                        val targetsCount = listOf(ef.ink, ef.highlighter, ef.shapes, ef.text, ef.stickyAndTape, ef.tablesAndCharts, ef.images).count { it }
                        val targetsLabel = when {
                            settings.eraseHighlighterOnly -> "HL only"
                            ef.ink && ef.highlighter && targetsCount == 2 -> "Ink+HL"
                            targetsCount == 7 -> "All"
                            else -> "$targetsCount targets"
                        }
                        StudioQuickChip(
                            label = targetsLabel,
                            active = settings.eraseHighlighterOnly || targetsCount > 2,
                            accent = ProButtonPalette.VibrantOrange,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            vm.notebookSettings.update { it.copy(eraseHighlighterOnly = !it.eraseHighlighterOnly) }
                        }
                    }
                }
                t == Tool.LASSO -> {
                    if (!vertical) {
                        StudioQuickChip(
                            label = if (settings.lassoMode == LassoMode.RECT) "Box" else "Freeform",
                            active = true,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            vm.notebookSettings.update {
                                it.copy(lassoMode = if (it.lassoMode == LassoMode.RECT) LassoMode.FREEFORM else LassoMode.RECT)
                            }
                        }
                        StudioQuickChip(
                            label = if (settings.lassoTouching) "Touch" else "Inside",
                            active = settings.lassoTouching,
                            accent = ProButtonPalette.Emerald,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            vm.notebookSettings.update { it.copy(lassoTouching = !it.lassoTouching) }
                        }
                    } else {
                        StudioQuickChip(
                            label = if (settings.lassoMode == LassoMode.RECT) "Box" else "Loop",
                            active = true,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) {
                            vm.notebookSettings.update {
                                it.copy(lassoMode = if (it.lassoMode == LassoMode.RECT) LassoMode.FREEFORM else LassoMode.RECT)
                            }
                        }
                    }
                }
                t == Tool.TEXT -> {
                    SizeDots(listOf(28f, 40f, 64f), vm.textSize, fg = dockFg, darkDock = darkDock) { vm.textSize = it }
                    if (!vertical) {
                        Box(Modifier.padding(horizontal = 3.dp).width(1.dp).height(18.dp).background(dockFg.copy(alpha = 0.14f)))
                        CustomSwatches(PenPalette.take(8), vm.textColor ?: PenPalette.first(), vm) { vm.textColor = it; vm.pushRecent(it) }
                    }
                }
                t == Tool.TAPE -> {
                    CustomSwatches(TapeColors, vm.tapeColor, vm) { vm.tapeColor = it }
                    if (!vertical) {
                        StudioQuickChip(
                            label = if (vm.tapeFreehand) "Freehand" else "Straight",
                            active = vm.tapeFreehand,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) { vm.tapeFreehand = !vm.tapeFreehand }
                    }
                }
                t == Tool.STICKY -> {
                    if (!vertical) {
                        StudioQuickChip(
                            label = "Text",
                            active = vm.stickyInputMode == 0,
                            accent = ProButtonPalette.ElectricBlue,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) { vm.updateStickyInputMode(0) }
                        StudioQuickChip(
                            label = "Write",
                            active = vm.stickyInputMode == 1,
                            accent = ProButtonPalette.Emerald,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) { vm.updateStickyInputMode(1) }
                        Box(Modifier.padding(horizontal = 3.dp).width(1.dp).height(18.dp).background(dockFg.copy(alpha = 0.14f)))
                    }
                    CustomSwatches(StickyColors, vm.stickyColor, vm) { vm.stickyColor = it }
                }
                t == Tool.WEBLINK -> CustomSwatches(WebLinkColors, vm.webLinkColor, vm) { vm.webLinkColor = it }
                t == Tool.MINDMAP -> {
                    MindPalette.take(8).forEach { c ->
                        Swatch(c, c == vm.mindColor, 18) { vm.recolorMindNode(color = c) }
                    }
                    if (!vertical) {
                        EditorViewModel.MindLayout.entries.forEach { layout ->
                            StudioQuickChip(layout.label, active = false, accent = ProButtonPalette.ElectricBlue, fg = dockFg, darkDock = darkDock) {
                                vm.autoLayoutMindMap(layout)
                            }
                        }
                        StudioQuickChip("Fit Map", active = false, accent = ProButtonPalette.ElectricBlue, fg = dockFg, darkDock = darkDock) {
                            vm.fitMindMapToView()
                        }
                        StudioQuickChip(
                            if (vm.moveMindSubtree) "Subtree" else "Single",
                            active = vm.moveMindSubtree,
                            accent = ProButtonPalette.Emerald,
                            fg = dockFg,
                            darkDock = darkDock,
                        ) { vm.moveMindSubtree = !vm.moveMindSubtree }
                        StudioQuickChip("Cards", active = false, accent = ProButtonPalette.Violet, fg = dockFg, darkDock = darkDock) {
                            vm.flashcardsFromMindMap()
                        }
                    }
                }
                t == Tool.TABLE -> {
                    if (!vertical) {
                        BUILT_IN_TABLE_PRESETS.take(4).forEach { preset ->
                            StudioQuickChip(
                                label = preset.label,
                                active = false,
                                accent = Color(preset.color),
                                fg = dockFg,
                                darkDock = darkDock,
                            ) {
                                vm.insertTable(
                                    rows = preset.rows,
                                    cols = preset.cols,
                                    headerRow = preset.headerRow,
                                    color = preset.color,
                                    initialCells = preset.cells,
                                    openEditorAfter = false,
                                )
                            }
                        }
                        StudioQuickChip("Custom…", active = true, accent = Color(vm.tableColor), fg = dockFg, darkDock = darkDock) {
                            vm.openAddTable()
                        }
                    }
                }
                t == Tool.DIAGRAM -> {
                    if (!vertical) {
                        BUILT_IN_DIAGRAM_PRESETS.take(4).forEach { preset ->
                            StudioQuickChip(
                                label = preset.kind.label,
                                active = false,
                                accent = Color(preset.color),
                                fg = dockFg,
                                darkDock = darkDock,
                            ) {
                                vm.insertDiagram(
                                    kind = preset.kind,
                                    title = preset.title,
                                    labels = preset.labels,
                                    values = preset.values,
                                    color = preset.color,
                                )
                            }
                        }
                        StudioQuickChip("Builder…", active = true, accent = Color(vm.diagramColor), fg = dockFg, darkDock = darkDock) {
                            vm.openAddDiagram()
                        }
                    }
                }
                else -> Unit
            }
        }
        if (vertical) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) { content() }
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) { content() }
    }
}

@Composable
private fun PenTypeDropdownChip(
    penType: PenType,
    inkColor: Color,
    fg: Color,
    darkDock: Boolean,
    onSelect: (PenType) -> Unit,
) {
    val studioPrism = LocalStudioPrismUi.current
    var expanded by remember { mutableStateOf(false) }
    var lastDismissMs by remember { mutableStateOf(0L) }
    var anchorBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    fun penLabel(type: PenType): String = when (type) {
        PenType.FOUNTAIN -> "Fountain"
        PenType.BALL -> "Ball"
        PenType.FINELINER -> "Fineliner"
        PenType.CALLIGRAPHY -> "Calligraphy"
        PenType.PENCIL -> "Pencil"
        PenType.LETTERING -> "Lettering"
        PenType.BRUSH -> "Brush"
        PenType.DASHED -> "Dashed"
    }

    val safeAccent = when {
        darkDock && inkColor.luminance() < 0.08f -> if (studioPrism) StudioPrism.sky(true) else Color(0xFF93C5FD)
        !darkDock && inkColor.luminance() > 0.85f -> if (studioPrism) StudioPrism.berry(false) else ProButtonPalette.ElectricBlue
        else -> inkColor
    }
    val honey = com.pronotes.app.ui.LocalNatural.current && !darkDock
    val chipShape = if (honey) RoundedCornerShape(13.dp) else if (studioPrism) CircleShape else RoundedCornerShape(10.dp)
    val bg = when {
        honey -> Color(0xFFFFF8DD)
        studioPrism -> StudioPrism.sculpturalFabContainer(darkDock)
        darkDock -> safeAccent.copy(alpha = 0.20f)
        else -> safeAccent.copy(alpha = 0.12f)
    }
    val border = when {
        studioPrism -> StudioPrism.sculpturalFabBorder(darkDock)
        else -> safeAccent.copy(alpha = if (darkDock) 0.55f else 0.42f)
    }
    val textColor = when {
        honey -> Color(0xFF124736)
        studioPrism -> StudioPrism.sculpturalFabContent(darkDock)
        darkDock -> Color.White
        else -> safeAccent
    }
    val interaction = remember { MutableInteractionSource() }
    val waveKey = remember { Any() }
    val activeLabel = penLabel(penType)

    val menuItems = remember(penType, inkColor) {
        PenType.entries.map { type ->
            AppMenuItem(
                label = penLabel(type),
                selected = type == penType,
                icon = {
                    com.pronotes.app.ui.PenGlyph(
                        type = type,
                        tint = MaterialTheme.colorScheme.onSurface,
                        ink = inkColor,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = { onSelect(type) },
            )
        }
    }

    Box {
        Box(
            modifier = Modifier
                .craftTouchWave(waveKey)
                .defaultMinSize(minHeight = 36.dp)
                .onGloballyPositioned { if (it.isAttached) anchorBounds = it.boundsInWindow() }
                .tactilePressScale(interaction, pressedScale = 0.93f)
                .clip(chipShape)
                .background(bg)
                .border(if (studioPrism) 0.9.dp else 1.dp, border, chipShape)
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = "Pen style: $activeLabel",
                ) {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (expanded) {
                        expanded = false
                        lastDismissMs = now
                    } else if (now - lastDismissMs > 180L) {
                        expanded = true
                    }
                }
                .padding(start = if (studioPrism) 10.dp else 9.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                com.pronotes.app.ui.PenGlyph(
                    type = penType,
                    tint = textColor,
                    ink = safeAccent,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (studioPrism) activeLabel.uppercase() else activeLabel,
                    style = if (studioPrism) {
                        MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.45.sp,
                        )
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        AppContextMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                lastDismissMs = android.os.SystemClock.uptimeMillis()
            },
            items = menuItems,
            anchorBoundsInWindow = anchorBounds,
        )
    }
}

@Composable
private fun StudioQuickChip(
    label: String,
    active: Boolean,
    accent: Color,
    fg: Color,
    darkDock: Boolean,
    onClick: () -> Unit,
) {
    val studioPrism = LocalStudioPrismUi.current
    val safeAccent = when {
        darkDock && accent.luminance() < 0.08f -> if (studioPrism) StudioPrism.sky(true) else Color(0xFF93C5FD)
        !darkDock && accent.luminance() > 0.85f -> if (studioPrism) StudioPrism.berry(false) else ProButtonPalette.ElectricBlue
        else -> accent
    }
    val honey = com.pronotes.app.ui.LocalNatural.current && !darkDock
    val chipShape = if (honey) RoundedCornerShape(13.dp) else if (studioPrism) CircleShape else RoundedCornerShape(10.dp)
    val bg = when {
        honey -> Color(0xFFFFF8DD)
        studioPrism && active -> StudioPrism.sculpturalFabContainer(darkDock)
        studioPrism -> fg.copy(alpha = if (darkDock) 0.07f else 0.055f)
        active && darkDock -> safeAccent.copy(alpha = 0.20f)
        active -> safeAccent.copy(alpha = 0.12f)
        darkDock -> Color.White.copy(alpha = 0.06f)
        else -> Color(0xFF0F172A).copy(alpha = 0.045f)
    }
    val border = when {
        studioPrism && active -> StudioPrism.sculpturalFabBorder(darkDock)
        studioPrism -> fg.copy(alpha = if (darkDock) 0.14f else 0.11f)
        active -> safeAccent.copy(alpha = if (darkDock) 0.55f else 0.42f)
        darkDock -> Color.White.copy(alpha = 0.10f)
        else -> Color(0xFF0F172A).copy(alpha = 0.09f)
    }
    val textColor = when {
        honey -> Color(0xFF124736)
        studioPrism && active -> StudioPrism.sculpturalFabContent(darkDock)
        studioPrism -> fg.copy(alpha = 0.88f)
        active -> if (darkDock) Color.White else safeAccent
        else -> fg.copy(alpha = 0.85f)
    }
    val chipInteraction = remember { MutableInteractionSource() }
    val waveKey = remember { Any() }
    Box(
        modifier = Modifier
            .craftTouchWave(waveKey)
            .defaultMinSize(minHeight = 36.dp)
            .tactilePressScale(chipInteraction, pressedScale = 0.93f)
            .clip(chipShape)
            .background(bg)
            .border(if (studioPrism) 0.9.dp else 1.dp, border, chipShape)
            .clickable(
                interactionSource = chipInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .padding(horizontal = if (studioPrism) 12.dp else 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (studioPrism && active) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(safeAccent)
                        .border(0.7.dp, textColor.copy(alpha = 0.35f), CircleShape),
                )
            }
            Text(
                text = if (studioPrism) label.uppercase() else label,
                style = if (studioPrism) {
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.45.sp,
                    )
                } else {
                    MaterialTheme.typography.labelSmall
                },
                fontWeight = if (active || studioPrism) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CustomSwatches(base: List<Int>, current: Int, vm: EditorViewModel, onPick: (Int) -> Unit) {
    var custom by remember { mutableStateOf(false) }
    base.distinct().forEach { c -> Swatch(c, c == current, 18) { onPick(c); vm.pushRecent(c) } }
    if (current !in base) Swatch(current, true, 18) { custom = true }
    AddSwatchButton { custom = true }
    if (custom) {
        ColorEditorDialog(current, PenPalette, vm.recentColors(), onDismiss = { custom = false }) {
            onPick(it)
            vm.pushRecent(it)
            custom = false
        }
    }
}

@Composable
fun AddSwatchButton(onClick: () -> Unit) {
    val studioPrism = LocalStudioPrismUi.current
    val waveKey = remember { Any() }
    Box(
        Modifier
            .craftTouchWave(waveKey)
            .defaultMinSize(minWidth = 34.dp, minHeight = 34.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Custom colour", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (studioPrism) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Add,
                    "Custom colour",
                    Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                )
            }
        } else {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFFF3B30),
                                Color(0xFFFFCC00),
                                Color(0xFF34C759),
                                Color(0xFF0A84FF),
                                Color(0xFFAF52DE),
                                Color(0xFFFF3B30),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, "Custom colour", Modifier.size(11.dp))
                }
            }
        }
    }
}

@Composable
fun StyleOptions(
    vm: EditorViewModel,
    t: Tool,
    style: ToolStyle,
    dockFg: Color,
    darkDock: Boolean,
    vertical: Boolean = false,
) {
    val studioPrism = LocalStudioPrismUi.current
    var editing by remember { mutableStateOf<Int?>(null) }
    var adding by remember { mutableStateOf(false) }
    var removeMenu by remember { mutableStateOf<Int?>(null) }
    var paletteMenu by remember { mutableStateOf(false) }
    var savingPalette by remember { mutableStateOf(false) }
    val colorPresets = remember(vm.settingsFlow.value.customColorPresetsJson) {
        vm.colorPalettePresets()
    }

    if (studioPrism && !vertical) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(dockFg.copy(alpha = if (darkDock) 0.07f else 0.05f))
                .border(0.85.dp, dockFg.copy(alpha = if (darkDock) 0.13f else 0.10f), CircleShape)
                .padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SizeDots(style.sizes, style.size, fg = dockFg, darkDock = darkDock) { sz ->
                vm.updateStyle(t, style.copy(size = sz))
            }
        }
    } else {
        SizeDots(style.sizes, style.size, fg = dockFg, darkDock = darkDock) { sz ->
            vm.updateStyle(t, style.copy(size = sz))
        }
    }
    if (vertical) {
        Box(Modifier.padding(vertical = 3.dp).height(1.dp).width(22.dp).background(dockFg.copy(alpha = 0.14f)))
    } else {
        Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(18.dp).background(dockFg.copy(alpha = 0.12f)))
    }
    style.colors.forEachIndexed { i, c ->
        val selected = c == style.color
        Box {
            Swatch(c, selected, 18, onLongClick = { removeMenu = i }) {
                if (selected) editing = i else vm.updateStyle(t, style.copy(color = c))
            }
            AppContextMenu(
                expanded = removeMenu == i,
                onDismissRequest = { removeMenu = null },
                items = buildList {
                    add(AppMenuItem("Edit colour") { editing = i })
                    if (style.colors.size > 1) {
                        add(AppMenuItem("Remove", destructive = true) { vm.removeSwatch(t, i) })
                    }
                },
            )
        }
    }
    if (style.colors.size < MAX_COLOR_SLOTS) AddSwatchButton { adding = true }
    if (studioPrism && !vertical && style.colors.size > 1) {
        val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
        val wheelLauncher = LocalQuickColorWheelLauncher.current
        var btnCenter by remember { mutableStateOf(Offset.Zero) }
        Box(
            modifier = Modifier
                .craftTouchWave("cycle_ink_btn")
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        val b = coords.boundsInRoot()
                        btnCenter = Offset((b.left + b.right) / 2f, (b.top + b.bottom) / 2f)
                    }
                }
                .defaultMinSize(minWidth = 34.dp, minHeight = 34.dp)
                .clip(CircleShape)
                .semantics { contentDescription = "Quick colour wheel" }
                .clickable(role = Role.Button, onClickLabel = "Quick colour wheel") {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    if (wheelLauncher != null && btnCenter != Offset.Zero) {
                        wheelLauncher(btnCenter)
                    } else {
                        vm.cycleQuickColor()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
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
                    .padding(2.3.dp)
                    .clip(CircleShape)
                    .background(if (darkDock) StudioPrism.DarkSurface else StudioPrism.LightSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Autorenew,
                    contentDescription = "Quick colour wheel",
                    modifier = Modifier.size(13.dp),
                    tint = dockFg,
                )
            }
        }
    }
    Box {
        Box(
            Modifier
                .craftTouchWave("style_palette_btn")
                .defaultMinSize(minWidth = 34.dp, minHeight = 34.dp)
                .clip(CircleShape)
                .then(
                    if (studioPrism) {
                        Modifier
                            .background(dockFg.copy(alpha = if (darkDock) 0.07f else 0.055f))
                            .border(0.85.dp, dockFg.copy(alpha = if (darkDock) 0.13f else 0.10f), CircleShape)
                    } else {
                        Modifier
                    },
                )
                .clickable(role = Role.Button, onClickLabel = "Colour presets") { paletteMenu = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Palette,
                contentDescription = "Colour presets",
                modifier = Modifier.size(if (studioPrism) 17.dp else 18.dp),
                tint = dockFg.copy(alpha = 0.82f),
            )
        }
        AppContextMenu(
            expanded = paletteMenu,
            onDismissRequest = { paletteMenu = false },
            items = buildList {
                colorPresets.forEach { preset ->
                    add(
                        AppMenuItem(
                            label = preset.name,
                            icon = {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    preset.colors.take(4).forEach { col ->
                                        Box(
                                            Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(Color(col))
                                                .border(0.6.dp, Color.Black.copy(alpha = 0.2f), CircleShape),
                                        )
                                    }
                                }
                            },
                        ) {
                            vm.applyColorPalettePreset(t, preset)
                        },
                    )
                }
                add(
                    AppMenuItem(
                        label = "Save current as preset…",
                        icon = { Icon(Icons.Outlined.Add, contentDescription = null, Modifier.size(16.dp)) },
                    ) {
                        savingPalette = true
                    },
                )
            },
        )
    }

    if (savingPalette) {
        var presetName by remember { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { savingPalette = false },
            title = { Text("Save colour preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(28) },
                    label = { Text("Preset name") },
                    placeholder = { Text("e.g. Biology, Pastel Ink") },
                    singleLine = true,
                    shape = CircleShape,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveCurrentColorPalettePreset(t, presetName)
                    savingPalette = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { savingPalette = false }) { Text("Cancel") }
            },
        )
    }

    val presets = when (t) {
        Tool.HIGHLIGHTER -> HighlighterPalette + PenPalette
        Tool.CRAYON -> CrayonPalette + PenPalette
        else -> PenPalette
    }
    editing?.let { slot ->
        ColorEditorDialog(style.colors.getOrNull(slot) ?: style.color, presets.distinct(), vm.recentColors(), onDismiss = { editing = null }) { picked ->
            val latest = vm.styleFor(t) ?: return@ColorEditorDialog
            if (slot !in latest.colors.indices) { editing = null; return@ColorEditorDialog }
            val colors = latest.colors.toMutableList().also { it[slot] = picked }
            vm.updateStyle(t, latest.copy(colors = colors, color = picked))
            vm.pushRecent(picked)
            editing = null
        }
    }
    if (adding) {
        ColorEditorDialog(style.color, presets, vm.recentColors(), onDismiss = { adding = false }) { picked ->
            vm.addSwatch(t, picked)
            adding = false
        }
    }
}

/**
 * Graduated studio weight selectors: shows proportional angled ink strokes for drawing tools
 * and concentric diameter rings for the eraser.
 */
@Composable
fun SizeDots(
    sizes: List<Float>,
    current: Float,
    ring: Boolean = false,
    fg: Color = MaterialTheme.colorScheme.onSurface,
    darkDock: Boolean = false,
    onPick: (Float) -> Unit,
) {
    val studioPrism = LocalStudioPrismUi.current
    val honey = com.pronotes.app.ui.LocalNatural.current && !darkDock
    val activeBg = if (honey) Color(0xFF155942) else if (studioPrism) StudioPrism.sculpturalFabContainer(darkDock) else WorkbenchDarkElevated
    val activeAccent = if (honey) Color(0xFFFFF3BB) else if (studioPrism) StudioPrism.sculpturalFabContent(darkDock) else Color(0xFF93C5FD)
    val activeBorder = if (studioPrism) StudioPrism.sculpturalFabBorder(darkDock) else activeAccent.copy(alpha = 0.65f)
    val dotShape = if (studioPrism) CircleShape else RoundedCornerShape(11.dp)
    sizes.forEachIndexed { i, s ->
        val selected = s == current
        val waveKey = remember(i) { Any() }
        val dotInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .craftTouchWave(waveKey)
                .padding(horizontal = 1.dp)
                .size(if (studioPrism) 34.dp else 38.dp)
                .tactilePressScale(dotInteraction, pressedScale = 0.90f)
                .clip(dotShape)
                .background(if (selected) activeBg else Color.Transparent)
                .then(
                    if (selected) Modifier.border(if (studioPrism) 0.9.dp else 1.2.dp, activeBorder, dotShape)
                    else Modifier,
                )
                .clickable(
                    interactionSource = dotInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = "Size ${s.toInt()}",
                ) { onPick(s) },
            contentAlignment = Alignment.Center,
        ) {
            if (ring) {
                Box(Modifier.size((8 + 5 * i).dp).border(1.6.dp, if (selected) activeAccent else fg.copy(alpha = 0.78f), CircleShape))
            } else {
                val strokeColor = if (selected) activeAccent else fg.copy(alpha = 0.80f)
                val strokeDp = (1.8f + 1.8f * i).dp
                Canvas(Modifier.fillMaxSize().padding(if (studioPrism) 8.5.dp else 8.dp)) {
                    drawLine(
                        color = strokeColor,
                        start = Offset(size.width * 0.14f, size.height * 0.84f),
                        end = Offset(size.width * 0.86f, size.height * 0.16f),
                        strokeWidth = strokeDp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
