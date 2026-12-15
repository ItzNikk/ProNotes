package com.pronotes.app.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import com.pronotes.app.ui.LocalReduceEffects
import com.pronotes.app.ui.LocalScrollStacking
import com.pronotes.app.ui.horizontalLazyStackCard
import com.pronotes.app.ui.tactilePressScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.R
import com.pronotes.app.data.ColorPalettePreset
import com.pronotes.app.data.EraserFilter
import com.pronotes.app.data.EraserMode
import com.pronotes.app.data.HighlighterMode
import com.pronotes.app.data.LassoFilter
import com.pronotes.app.data.LassoMode
import com.pronotes.app.data.PenAction
import com.pronotes.app.data.PenPreset
import com.pronotes.app.data.ScribbleSensitivity
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.data.SideButton
import com.pronotes.app.data.ToolDefaults
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppContextMenu
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSliderRow
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.AppToggle
import com.pronotes.app.ui.ColorEditorDialog
import com.pronotes.app.ui.LocalReduceEffects
import com.pronotes.app.ui.LocalStudioPrismUi
import com.pronotes.app.ui.PenGlyph
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.ProIconView
import com.pronotes.app.ui.ScaleInAnimatedText
import com.pronotes.app.ui.ShapeGlyph
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.Swatch
import kotlin.math.roundToInt

private val PopoverDarkBg = Color(0xFF1C1C1C)
private val PopoverLightBg = Color(0xFFFAF8F3)

/**
 * Anchored settings sheet for every tool preset in the toolbar (size, opacity, colour set,
 * and tool-specific behaviour).
 */
@Composable
fun ToolPopoverCard(
    tool: Tool,
    vm: EditorViewModel,
    darkUi: Boolean,
    caretSide: PopoverCaretSide = PopoverCaretSide.TOP,
    anchorInPopup: Offset? = null,
    onBrowseStickers: () -> Unit,
    onPickImage: () -> Unit,
    onPickImageAsPage: (matchAspect: Boolean) -> Unit = {},
    onSelectionConverted: (Long) -> Unit = {},
    visible: Boolean = true,
    onDismiss: () -> Unit,
) {
    var entered by remember(tool) { mutableStateOf(false) }
    LaunchedEffect(tool) { entered = true }
    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
    val showing = entered && visible
    val progress by animateFloatAsState(
        targetValue = if (showing) 1f else 0f,
        animationSpec = when {
            reduceMotion -> snap()
            showing -> spring(dampingRatio = 0.78f, stiffness = 560f)
            else -> tween(durationMillis = 165, easing = androidx.compose.animation.core.FastOutSlowInEasing)
        },
        label = "Tool menu",
    )
    val pickTape = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.useTapeImage(uri)
    }
    val minimalMono = com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val studioPrism = LocalStudioPrismUi.current
    val scheme = MaterialTheme.colorScheme
    val naturalPanel = com.pronotes.app.ui.LocalNatural.current && !darkUi
    val cardBg = when {
        naturalPanel -> Color(0xFFFFF7DC)
        studioPrism && darkUi -> Color(0xFF141826)
        studioPrism -> Color(0xFFFFFFFF)
        minimalMono && darkUi -> scheme.surfaceContainerLow
        darkUi -> Color(0xFF161A24)
        else -> Color(0xFFFFFFFF)
    }
    val cardFg = when {
        naturalPanel -> scheme.onSurface
        studioPrism && darkUi -> StudioPrism.DarkInk
        studioPrism -> StudioPrism.LightInk
        darkUi -> Color.White
        else -> Color(0xFF14171F)
    }
    val borderTint = when {
        naturalPanel -> Color(0xFFDCBD63)
        studioPrism && darkUi -> Color.White.copy(alpha = 0.12f)
        studioPrism -> Color(0xFF151624).copy(alpha = 0.11f)
        minimalMono -> scheme.outlineVariant
        darkUi -> Color.White.copy(alpha = 0.14f)
        else -> Color.Black.copy(alpha = 0.10f)
    }
    val accentTint = when {
        naturalPanel -> scheme.primary
        studioPrism -> when (tool) {
            Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT -> StudioPrism.berry(darkUi)
            Tool.HIGHLIGHTER -> StudioPrism.amber(darkUi)
            Tool.ERASER -> StudioPrism.coral(darkUi)
            Tool.SHAPE, Tool.TABLE -> StudioPrism.mint(darkUi)
            Tool.LASSO, Tool.DIAGRAM, Tool.MINDMAP -> StudioPrism.periwinkle(darkUi)
            Tool.TEXT, Tool.WEBLINK -> StudioPrism.sky(darkUi)
            Tool.STICKY -> StudioPrism.tangerine(darkUi)
            Tool.TAPE, Tool.STICKER, Tool.IMAGE -> StudioPrism.coral(darkUi)
            Tool.LASER -> StudioPrism.berry(darkUi)
        }
        minimalMono -> scheme.primary
        else -> ProButtonPalette.ElectricBlue
    }
    val toolHaptics = com.pronotes.app.ui.rememberProHaptics()
    val reduceEffects = LocalReduceEffects.current
    val slideShiftPx = with(LocalDensity.current) { 18.dp.toPx() }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    val origin = remember(caretSide, anchorInPopup, cardSize) {
        if (anchorInPopup != null && cardSize.width > 0 && cardSize.height > 0) {
            TransformOrigin(
                pivotFractionX = (anchorInPopup.x / cardSize.width.toFloat()).coerceIn(0f, 1f),
                pivotFractionY = (anchorInPopup.y / cardSize.height.toFloat()).coerceIn(0f, 1f),
            )
        } else {
            when (caretSide) {
                PopoverCaretSide.TOP -> TransformOrigin(0.5f, 0f)
                PopoverCaretSide.BOTTOM -> TransformOrigin(0.5f, 1f)
                PopoverCaretSide.LEFT -> TransformOrigin(0f, 0.5f)
                PopoverCaretSide.RIGHT -> TransformOrigin(1f, 0.5f)
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 276.dp, max = 388.dp)
            .onSizeChanged { cardSize = it }
            .graphicsLayer {
                val p = progress.coerceIn(0f, 1.05f)
                alpha = progress.coerceIn(0f, 1f)
                transformOrigin = origin
                val s = 0.22f + p * 0.78f
                scaleX = s
                scaleY = s
                if (anchorInPopup != null && cardSize.width > 0 && cardSize.height > 0) {
                    val px = origin.pivotFractionX * cardSize.width.toFloat()
                    val py = origin.pivotFractionY * cardSize.height.toFloat()
                    val dx = (anchorInPopup.x - px).coerceIn(-cardSize.width * 0.65f, cardSize.width * 0.65f)
                    val dy = (anchorInPopup.y - py).coerceIn(-cardSize.height * 0.65f, cardSize.height * 0.65f)
                    translationX = (1f - progress) * dx
                    translationY = (1f - progress) * dy
                } else {
                    translationX = (1f - progress) * when (caretSide) {
                        PopoverCaretSide.LEFT -> -slideShiftPx
                        PopoverCaretSide.RIGHT -> slideShiftPx
                        else -> 0f
                    }
                    translationY = (1f - progress) * when (caretSide) {
                        PopoverCaretSide.TOP -> -slideShiftPx
                        PopoverCaretSide.BOTTOM -> slideShiftPx
                        else -> 0f
                    }
                }
            }
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                    onDismiss()
                    true
                } else false
            },
    ) {
        if (caretSide == PopoverCaretSide.TOP && !studioPrism) {
            Canvas(Modifier.size(width = 22.dp, height = 9.dp)) {
                val tri = Path().apply {
                    moveTo(0f, size.height + 1f)
                    lineTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height + 1f)
                    close()
                }
                drawPath(tri, cardBg)
                val outline = Path().apply {
                    moveTo(0.5f, size.height)
                    lineTo(size.width / 2f, 0.5f)
                    lineTo(size.width - 0.5f, size.height)
                }
                drawPath(outline, borderTint, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        val popoverShape = RoundedCornerShape(if (studioPrism) 30.dp else 22.dp)
        AppSurface(
            role = SurfaceRole.Popover,
            containerColor = cardBg,
            contentColor = cardFg,
            shape = popoverShape,
            borderColor = if (studioPrism) null else borderTint,
            shadowElevation = if (reduceEffects) 0.dp else if (studioPrism) 20.dp else 18.dp,
            contentPadding = PaddingValues(if (studioPrism) 16.dp else 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (studioPrism) {
                        Modifier.border(
                            width = 1.4.dp,
                            brush = StudioPrism.aiEnergyAuraBrush(darkUi, alpha = if (darkUi) 0.62f else 0.44f),
                            shape = popoverShape,
                        )
                    } else Modifier,
                ),
        ) {
            CompositionLocalProvider(LocalContentColor provides cardFg) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 510.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (studioPrism) 12.dp else 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(if (studioPrism) 20.dp else 14.dp))
                            .background(
                                if (studioPrism) accentTint.copy(alpha = if (darkUi) 0.14f else 0.085f)
                                else cardFg.copy(alpha = if (darkUi) 0.045f else 0.035f),
                            )
                            .then(
                                if (studioPrism) Modifier.border(
                                    1.dp,
                                    accentTint.copy(alpha = if (darkUi) 0.30f else 0.22f),
                                    RoundedCornerShape(20.dp),
                                ) else Modifier,
                            )
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (studioPrism) 44.dp else 38.dp)
                                .clip(RoundedCornerShape(if (studioPrism) 16.dp else 12.dp))
                                .background(
                                    if (studioPrism) accentTint.copy(alpha = if (darkUi) 0.26f else 0.17f)
                                    else accentTint.copy(alpha = if (darkUi) 0.22f else 0.13f),
                                )
                                .border(
                                    1.2.dp,
                                    accentTint.copy(alpha = if (darkUi) 0.52f else 0.38f),
                                    RoundedCornerShape(if (studioPrism) 16.dp else 12.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            com.pronotes.app.ui.ToolGlyph(
                                tool = tool,
                                tint = accentTint,
                                inkColor = Color(vm.styleFor(tool)?.color ?: vm.penStyle.color),
                                modifier = Modifier.size(if (studioPrism) 22.dp else 20.dp),
                                active = true,
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            ScaleInAnimatedText(
                                text = if (tool == Tool.PEN) vm.penType.label else toolDisplayName(tool),
                                style = if (studioPrism) {
                                    MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                },
                                color = cardFg,
                            )
                            Text(
                                text = if (studioPrism) "${toolDisplayName(tool).uppercase()} STUDIO" else "Tool preset & behavior",
                                style = if (studioPrism) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 1.0.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = if (studioPrism) accentTint else cardFg.copy(alpha = 0.56f),
                            )
                        }
                        val saveDefaultCtx = LocalContext.current
                        val currentToolTitle = toolDisplayName(tool)
                        val saveDefaultSrc = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .tactilePressScale(saveDefaultSrc, pressedScale = 0.92f)
                                .clip(CircleShape)
                                .background(accentTint.copy(alpha = if (darkUi) 0.22f else 0.14f))
                                .border(0.9.dp, accentTint.copy(alpha = if (darkUi) 0.45f else 0.32f), CircleShape)
                                .clickable(interactionSource = saveDefaultSrc, indication = null) {
                                    toolHaptics.confirm()
                                    vm.notebookSettings.update { cur ->
                                        val nextTd = when (tool) {
                                            Tool.PEN -> cur.toolDefaults.copy(penOpacity = vm.penStyle.color.let { (it ushr 24) / 255f })
                                            Tool.SHAPE -> cur.toolDefaults.copy(shapeOpacity = vm.shapeStyle.color.let { (it ushr 24) / 255f })
                                            else -> cur.toolDefaults
                                        }
                                        cur.copy(toolDefaults = nextTd)
                                    }
                                    android.widget.Toast.makeText(saveDefaultCtx, "$currentToolTitle default saved", android.widget.Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (studioPrism) "SAVE" else "Set default",
                                style = if (studioPrism) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.6.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                fontWeight = FontWeight.Bold,
                                color = accentTint,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        val closeSrc = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .tactilePressScale(closeSrc, pressedScale = 0.88f)
                                .clip(CircleShape)
                                .background(cardFg.copy(alpha = if (studioPrism) 0.08f else 0.07f))
                                .focusable()
                                .clickable(
                                    interactionSource = closeSrc,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = "Close settings sheet",
                                ) {
                                    toolHaptics.tick()
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = cardFg.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                        }
                    }

                    when (tool) {
                        Tool.PEN -> PenCardContent(vm, darkUi, cardFg)
                        Tool.CRAYON -> CrayonCardContent(vm, darkUi, cardFg)
                        Tool.HIGHLIGHTER -> HighlighterCardContent(vm, darkUi, cardFg)
                        Tool.SHAPE -> ShapeCardContent(vm)
                        Tool.ERASER -> EraserCardContent(vm)
                        Tool.LASSO -> LassoCardContent(vm, onSelectionConverted)
                        Tool.LASER -> LaserCardContent(vm)
                        Tool.TEXT -> TextCardContent(vm)
                        Tool.AUTO_TEXT -> AutoTextCardContent(vm, cardFg)
                        Tool.STICKER -> StickerCardContent(vm, onBrowseStickers = {
                            onDismiss()
                            onBrowseStickers()
                        })
                        Tool.IMAGE -> ImageCardContent(
                            vm = vm,
                            onPickImage = {
                                onDismiss()
                                onPickImage()
                            },
                            onPickImageAsPage = { matchAspect ->
                                onDismiss()
                                onPickImageAsPage(matchAspect)
                            },
                        )
                        Tool.TAPE -> {
                            SheetSegments(
                                listOf("Straight", "Rectangle", "Freehand"),
                                when (vm.tapeMode) {
                                    TapeMode.STRAIGHT -> 0
                                    TapeMode.RECTANGLE -> 1
                                    TapeMode.FREEHAND -> 2
                                },
                            ) { idx ->
                                vm.updateTapeMode(
                                    when (idx) {
                                        1 -> TapeMode.RECTANGLE
                                        2 -> TapeMode.FREEHAND
                                        else -> TapeMode.STRAIGHT
                                    },
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) { CustomSwatches(TapeColors, vm.tapeColor, vm) { vm.tapeColor = it } }
                            TapePatternPicker(vm) {
                                pickTape.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        }
                        Tool.STICKY -> {
                            SheetSegments(listOf("Text", "Write"), vm.stickyInputMode) { vm.updateStickyInputMode(it) }
                            Text(
                                if (vm.stickyInputMode == 0) "Tap page to place a sticky note and type immediately."
                                else "Tap page to place a sticky note and write directly with pen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardFg.copy(alpha = 0.68f),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CustomSwatches(StickyColors, vm.stickyColor, vm) { vm.stickyColor = it }
                            }
                        }
                        Tool.WEBLINK -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CustomSwatches(WebLinkColors, vm.webLinkColor, vm) { vm.webLinkColor = it }
                        }
                        Tool.MINDMAP -> MindMapCardContent(vm)
                        Tool.TABLE -> TableCardContent(vm)
                        Tool.DIAGRAM -> DiagramCardContent(vm)
                    }
                }
            }
        }
        if (caretSide == PopoverCaretSide.BOTTOM && !studioPrism) {
            Canvas(Modifier.size(width = 22.dp, height = 9.dp)) {
                val tri = Path().apply {
                    moveTo(0f, -1f)
                    lineTo(size.width / 2f, size.height)
                    lineTo(size.width, -1f)
                    close()
                }
                drawPath(tri, cardBg)
                val outline = Path().apply {
                    moveTo(0.5f, 0f)
                    lineTo(size.width / 2f, size.height - 0.5f)
                    lineTo(size.width - 0.5f, 0f)
                }
                drawPath(outline, borderTint, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun SheetSegments(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val haptics = com.pronotes.app.ui.rememberProHaptics()
    AppSegmentedControl(
        options = options,
        selectedIndex = selected.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
        onSelect = { idx ->
            haptics.tap()
            onPick(idx)
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun StrokePreview(
    color: Color,
    width: Float,
    taper: Boolean,
    darkUi: Boolean,
    strokeStyle: String = "solid",
    sizeLabel: String = "",
) {
    val minimalMono = com.pronotes.app.ui.LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val studioPrism = LocalStudioPrismUi.current
    val animatedWidth by animateFloatAsState(
        targetValue = width.coerceIn(1.5f, 44f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "previewStrokeWidth",
    )
    val boxBg = when {
        com.pronotes.app.ui.LocalNatural.current && !darkUi -> Color(0xFFFFFDF2)
        studioPrism && darkUi -> Color(0xFF1A1D2E)
        studioPrism -> Color(0xFFF6F5FC)
        minimalMono && darkUi -> Color(0xFF141418)
        darkUi -> Color(0xFF1D202A)
        else -> Color(0xFFF2F3F7)
    }
    val gridDot = if (darkUi) Color.White.copy(alpha = if (studioPrism) 0.11f else 0.08f) else Color.Black.copy(alpha = if (studioPrism) 0.08f else 0.07f)
    val previewShape = RoundedCornerShape(if (studioPrism) 22.dp else 16.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(previewShape)
            .background(boxBg)
            .border(
                1.1.dp,
                if (studioPrism) color.copy(alpha = if (darkUi) 0.34f else 0.24f)
                else if (darkUi) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                previewShape,
            )
            .padding(horizontal = 12.dp, vertical = if (studioPrism) 10.dp else 8.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().height(if (studioPrism) 68.dp else 60.dp)) {
            val step = 14.dp.toPx()
            var gx = step * 0.5f
            while (gx < size.width) {
                var gy = step * 0.5f
                while (gy < size.height) {
                    drawCircle(gridDot, radius = 1.dp.toPx(), center = Offset(gx, gy))
                    gy += step
                }
                gx += step
            }
            val path = Path().apply {
                moveTo(size.width * 0.07f, size.height * 0.64f)
                cubicTo(size.width * 0.28f, size.height * 1.06f, size.width * 0.48f, size.height * 0.06f, size.width * 0.93f, size.height * 0.46f)
            }
            val pathEffect = when (strokeStyle) {
                "dashed" -> androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                "dotted" -> androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2f, (animatedWidth * 1.6f).coerceAtLeast(10f)), 0f)
                else -> null
            }
            if (taper && pathEffect == null) {
                for (k in 0..3) {
                    drawPath(
                        path,
                        color,
                        style = Stroke(animatedWidth * (0.4f + k * 0.2f), cap = StrokeCap.Round),
                        alpha = (0.35f * color.alpha).coerceIn(0.05f, 0.35f),
                    )
                }
            }
            drawPath(path, color, style = Stroke(animatedWidth, cap = StrokeCap.Round, pathEffect = pathEffect))
        }
        if (studioPrism) {
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LIVE INK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (darkUi) Color.White.copy(alpha = 0.46f) else Color(0xFF151624).copy(alpha = 0.44f),
                )
                if (sizeLabel.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(color.copy(alpha = if (darkUi) 0.20f else 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = sizeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (color.luminance() < 0.12f && darkUi) Color.White.copy(alpha = 0.9f)
                            else if (color.luminance() > 0.80f && !darkUi) Color(0xFF151624)
                            else color,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Playful 1-tap quick thickness bubbles showing proportional live ink dots so users can jump
 * sizes instantaneously without fiddling with sliders.
 */
@Composable
private fun QuickSizeBubblesRow(
    presets: List<Pair<String, Float>>,
    currentSize: Float,
    inkColor: Color,
    fgColor: Color,
    darkUi: Boolean,
    onPick: (Float) -> Unit,
) {
    val haptics = com.pronotes.app.ui.rememberProHaptics()
    val safeDot = when {
        darkUi && inkColor.luminance() < 0.10f -> Color(0xFFE2E8F0)
        !darkUi && inkColor.luminance() > 0.88f -> Color(0xFF334155)
        else -> inkColor
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        presets.forEachIndexed { idx, (label, sz) ->
            val selected = kotlin.math.abs(currentSize - sz) <= (sz * 0.14f).coerceAtLeast(0.45f)
            val src = remember { MutableInteractionSource() }
            val bubbleShape = RoundedCornerShape(16.dp)
            val dotDp = (6f + idx * 3.6f).dp
            Column(
                modifier = Modifier
                    .weight(1f)
                    .tactilePressScale(src, pressedScale = 0.91f)
                    .clip(bubbleShape)
                    .background(
                        if (selected) safeDot.copy(alpha = if (darkUi) 0.22f else 0.13f)
                        else fgColor.copy(alpha = if (darkUi) 0.06f else 0.045f),
                    )
                    .border(
                        width = if (selected) 1.5.dp else 0.9.dp,
                        color = if (selected) safeDot.copy(alpha = 0.72f) else fgColor.copy(alpha = 0.11f),
                        shape = bubbleShape,
                    )
                    .clickable(interactionSource = src, indication = null) {
                        haptics.tap()
                        onPick(sz)
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(dotDp)
                            .clip(CircleShape)
                            .background(safeDot),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) fgColor else fgColor.copy(alpha = 0.65f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Immutable
private data class PenCardSettings(
    val penName: String,
    val paperSound: Boolean,
    val paperVolume: Float,
    val paperHaptics: Boolean,
    val touchSensitivity: Float,
    val stylusOnly: Boolean,
    val palmRejection: Boolean,
    val hoverCursor: Boolean,
    val sideButton: SideButton,
    val toolDefaults: ToolDefaults,
)

@Immutable
private data class HighlighterCardSettings(
    val highlighterOpacity: Float,
    val highlighterMode: HighlighterMode,
    val highlighterBehind: Boolean,
)

@Immutable
private data class EraserCardSettings(
    val eraserMode: EraserMode,
    val scribbleSensitivity: ScribbleSensitivity,
    val eraseHighlighterOnly: Boolean,
    val eraserFilter: EraserFilter,
    val eraserAutoSwitch: Boolean,
    val scribbleToErase: Boolean,
)

@Immutable
private data class LassoCardSettings(
    val lassoMode: LassoMode,
    val lassoFilter: LassoFilter,
    val lassoTouching: Boolean,
    val circleToLasso: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PenCardContent(vm: EditorViewModel, darkUi: Boolean, fgColor: Color) {
    val style = vm.penStyle
    val presets by vm.presets.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val store = vm.notebookSettings
    val s by remember(store) {
        store.select {
            PenCardSettings(
                it.penName,
                it.paperSound,
                it.paperVolume,
                it.paperHaptics,
                it.touchSensitivity,
                it.stylusOnly,
                it.palmRejection,
                it.hoverCursor,
                it.sideButton,
                it.toolDefaults,
            )
        }
    }.collectAsStateWithLifecycle(
        initialValue = remember(store) {
            store.settings.value.let {
                PenCardSettings(
                    it.penName,
                    it.paperSound,
                    it.paperVolume,
                    it.paperHaptics,
                    it.touchSensitivity,
                    it.stylusOnly,
                    it.palmRejection,
                    it.hoverCursor,
                    it.sideButton,
                    it.toolDefaults,
                )
            }
        },
    )
    var editingPenName by remember { mutableStateOf(false) }
    var savingPreset by remember { mutableStateOf(false) }
    var renamingPreset by remember { mutableStateOf<PenPreset?>(null) }

    val studioPrism = LocalStudioPrismUi.current
    val strings = com.pronotes.app.data.LocalAppStrings.current
    var section by remember { mutableStateOf(0) }
    SheetSegments(listOf(strings.brush, strings.writing, strings.presets, strings.stylus), section) { section = it }
    val tileBg = when {
        com.pronotes.app.ui.LocalNatural.current && !darkUi -> Color(0xFFFFDF72)
        studioPrism && darkUi -> Color(0xFF23273D)
        studioPrism -> Color(0xFFF0EEF8)
        darkUi -> Color(0xFF2C2C2C)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val tileIdleBg = when {
        com.pronotes.app.ui.LocalNatural.current && !darkUi -> Color(0xFFFFF0C5)
        studioPrism && darkUi -> Color(0xFF1A1D2E)
        studioPrism -> Color(0xFFF6F5FB)
        darkUi -> Color(0xFF232326)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val mutedFg = fgColor.copy(alpha = 0.62f)
    val eyebrowStyle = if (studioPrism) {
        MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.1.sp,
            fontWeight = FontWeight.SemiBold,
        )
    } else {
        MaterialTheme.typography.labelSmall
    }

    if (section == 3) {
        AppCard(
            onClick = { editingPenName = true },
            containerColor = tileIdleBg,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ProButtonPalette.ElectricBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = strings.rename, Modifier.size(16.dp), tint = ProButtonPalette.ElectricBlue)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(strings.stylus.uppercase(), style = MaterialTheme.typography.labelSmall, color = mutedFg, letterSpacing = 0.6.sp)
                    Text(s.penName.ifBlank { "Pro Stylus" }, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = fgColor)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ProButtonPalette.ElectricBlue.copy(alpha = 0.12f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(strings.rename, style = MaterialTheme.typography.labelSmall, color = ProButtonPalette.ElectricBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Quick Side-Button Action selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tileIdleBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(strings.holdSideButton.uppercase(), style = MaterialTheme.typography.labelSmall, color = mutedFg, letterSpacing = 0.7.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SideButton.entries.forEach { btn ->
                    AppChip(
                        selected = s.sideButton == btn,
                        onClick = { SettingsStore.get(context).setSideButton(btn) },
                        label = btn.label,
                        tint = ProButtonPalette.ElectricBlue,
                    )
                }
            }

            // Pen button single-click & double-click actions (including Cycle ink colour)
            val appStore = SettingsStore.get(context)
            val pens by appStore.pens.collectAsStateWithLifecycle()
            val activePen = pens.firstOrNull()
            val currentClick = activePen?.click ?: PenAction.QUICK_WHEEL
            val currentDouble = activePen?.doubleClick ?: PenAction.UNDO
            fun updateActivePenAction(update: (com.pronotes.app.data.PenProfile) -> com.pronotes.app.data.PenProfile) {
                val base = activePen ?: appStore.registerPen(s.penName.ifBlank { "Stylus" })
                appStore.updatePen(update(base))
            }

            HorizontalDivider(color = fgColor.copy(alpha = 0.08f))
            Text("PEN BUTTON · CLICK", style = MaterialTheme.typography.labelSmall, color = mutedFg, letterSpacing = 0.7.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PenAction.entries.forEach { action ->
                    AppChip(
                        selected = currentClick == action,
                        onClick = { updateActivePenAction { it.copy(click = action) } },
                        label = action.label,
                        tint = ProButtonPalette.ElectricBlue,
                    )
                }
            }

            Text("PEN BUTTON · DOUBLE-CLICK", style = MaterialTheme.typography.labelSmall, color = mutedFg, letterSpacing = 0.7.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PenAction.entries.forEach { action ->
                    AppChip(
                        selected = currentDouble == action,
                        onClick = { updateActivePenAction { it.copy(doubleClick = action) } },
                        label = action.label,
                        tint = ProButtonPalette.ElectricBlue,
                    )
                }
            }
        }

        // Input & Palm Rejection card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tileIdleBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(strings.catStylus.uppercase(), style = MaterialTheme.typography.labelSmall, color = mutedFg, letterSpacing = 0.7.sp)
            SheetToggleLine(strings.stylusOnly, s.stylusOnly, fgColor) { enabled ->
                store.update { it.copy(stylusOnly = enabled) }
            }
            SheetToggleLine(strings.palmRejection, s.palmRejection, fgColor) { enabled ->
                store.update { it.copy(palmRejection = enabled) }
            }
            SheetToggleLine(strings.hoverPreview, s.hoverCursor, fgColor) { enabled ->
                store.update { it.copy(hoverCursor = enabled) }
            }
        }
    }

    if (section == 1) {
        SheetToggleLine(strings.toolAutoText, s.toolDefaults.autoHandwriting, fgColor, onChange = vm::setAutoHandwriting)
        SheetToggleLine("Align to nearby paper rules", s.toolDefaults.alignHandwriting, fgColor) { enabled ->
            store.update { it.copy(toolDefaults = it.toolDefaults.copy(alignHandwriting = enabled)) }
        }
        SheetToggleLine("Dynamic bold (large strokes → bold)", s.toolDefaults.dynamicBoldHandwriting, fgColor) { enabled ->
            store.update { it.copy(toolDefaults = it.toolDefaults.copy(dynamicBoldHandwriting = enabled)) }
        }
        SheetToggleLine("Auto spell check", s.toolDefaults.autoSpellCheck, fgColor) { enabled ->
            store.update { it.copy(toolDefaults = it.toolDefaults.copy(autoSpellCheck = enabled)) }
        }
        Text("Write with the pen and pause to convert handwriting to editable text.", style = MaterialTheme.typography.bodySmall, color = mutedFg)
        Text(strings.handwritingRecognitionLang, style = MaterialTheme.typography.titleSmall)
        var showPenLangPicker by remember { mutableStateOf(false) }
        val activePenLang = remember(s.toolDefaults.handwritingLanguage) {
            HandwritingRecognizer.findLanguage(s.toolDefaults.handwritingLanguage)
        }
        val quickPenLangs = remember(activePenLang.tag) {
            val base = HandwritingRecognizer.quickLanguages
            if (base.any { it.tag.equals(activePenLang.tag, ignoreCase = true) }) base else listOf(activePenLang) + base.take(9)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            quickPenLangs.forEach { lang ->
                AppChip(activePenLang.tag.equals(lang.tag, ignoreCase = true), {
                    store.update { it.copy(toolDefaults = it.toolDefaults.copy(handwritingLanguage = lang.tag)) }
                }, label = lang.nativeName)
            }
            AppChip(false, { showPenLangPicker = true }, label = "All ${HandwritingRecognizer.supportedLanguages.size}+ languages…")
        }
        if (showPenLangPicker) {
            com.pronotes.app.ui.HandwritingLanguagePickerDialog(
                selectedTag = s.toolDefaults.handwritingLanguage,
                onDismiss = { showPenLangPicker = false },
                onSelect = { lang ->
                    store.update { it.copy(toolDefaults = it.toolDefaults.copy(handwritingLanguage = lang.tag)) }
                    showPenLangPicker = false
                },
            )
        }
        val model by HandwritingRecognizer.modelState.collectAsStateWithLifecycle()
        if (model == HandwritingModelState.DOWNLOADING) Text("Downloading handwriting model…", style = MaterialTheme.typography.bodySmall)
        val activeAutoFont = remember(s.toolDefaults.autoScript) {
            TextFont.entries.find { it.name == s.toolDefaults.autoScript } ?: TextFont.CURSIVE
        }
        HandwritingFontGallery(
            title = "Writing font",
            selectedFont = activeAutoFont,
            selectedCustomPath = s.toolDefaults.customHandwritingFontPath,
            fgColor = fgColor,
            onSelectFont = { font ->
                store.update { it.copy(toolDefaults = it.toolDefaults.copy(autoScript = font.name, customHandwritingFontPath = "")) }
            },
            onSelectCustomPath = { path ->
                store.update { it.copy(toolDefaults = it.toolDefaults.copy(customHandwritingFontPath = path)) }
            },
        )
    }
    if (section == 3) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tileIdleBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("FEEL & RESPONSE", style = MaterialTheme.typography.labelSmall, color = mutedFg, letterSpacing = 0.7.sp)
            SheetToggleLine("Stylus pressure", s.toolDefaults.pressureEnabled, fgColor) { enabled ->
                store.update { it.copy(toolDefaults = it.toolDefaults.copy(pressureEnabled = enabled)) }
            }
            if (s.toolDefaults.pressureEnabled) {
                SheetSliderRow(
                    "PRESSURE RESPONSE",
                    "${(s.toolDefaults.pressureSensitivity * 100).roundToInt()}%",
                    s.toolDefaults.pressureSensitivity,
                    0.3f..2.0f,
                ) { v ->
                    store.update { it.copy(toolDefaults = it.toolDefaults.copy(pressureSensitivity = v)) }
                }
            }
            SheetSliderRow(
                "TOUCH SENSITIVITY",
                "${(s.touchSensitivity * 100).roundToInt()}%",
                s.touchSensitivity,
                0.4f..2.0f,
            ) { v ->
                store.update { it.copy(touchSensitivity = v) }
            }
            SheetToggleLine("Tilt shading", s.toolDefaults.penTiltShading, fgColor) { enabled ->
                store.update { it.copy(toolDefaults = it.toolDefaults.copy(penTiltShading = enabled)) }
            }
            SheetToggleLine("Tap objects with pen to select", s.toolDefaults.tapSelect, fgColor) { enabled ->
                store.update { it.copy(toolDefaults = it.toolDefaults.copy(tapSelect = enabled)) }
            }
        }
    }
    if (section == 0) {
        val penHaptics = com.pronotes.app.ui.rememberProHaptics()
        val supportsPressure = vm.penType != PenType.FINELINER && vm.penType != PenType.DASHED
        val activeStyleKey = if (vm.penType == PenType.DASHED) "dashed" else s.toolDefaults.penStrokeStyle
        val activeInk = Color(style.color)
        val stageBgBrush = if (darkUi) {
            Brush.verticalGradient(listOf(Color(0xFF1B2032), Color(0xFF131724)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3F6FD)))
        }
        val sectionCardBg = if (com.pronotes.app.ui.LocalNatural.current && !darkUi) Color(0xFFFFEAA2) else if (darkUi) Color(0xFF1A1E2E) else Color(0xFFF7F9FE)
        val sectionBorder = if (darkUi) Color.White.copy(alpha = 0.09f) else Color(0xFF15192B).copy(alpha = 0.07f)
        val penSubtitle = when (vm.penType) {
            PenType.FOUNTAIN -> "Calligraphic tapered flow"
            PenType.BALL -> "Smooth everyday ink"
            PenType.BRUSH -> "Expressive pressure brush"
            PenType.LETTERING -> "Hand-lettering script nib"
            PenType.CALLIGRAPHY -> "Chisel-edge ribbon tip"
            PenType.PENCIL -> "Textured graphite sketch"
            PenType.FINELINER -> "Crisp uniform technical tip"
            PenType.DASHED -> "Structured dashed line"
        }

        // 1. Hero Live Ink Studio Stage
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(stageBgBrush)
                .border(1.1.dp, activeInk.copy(alpha = if (darkUi) 0.34f else 0.20f), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vm.penType.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = fgColor,
                    )
                    Text(
                        text = penSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (darkUi) Color.White.copy(alpha = 0.08f) else Color.White)
                        .border(1.dp, sectionBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(activeInk)
                            .border(1.dp, fgColor.copy(alpha = 0.22f), CircleShape),
                    )
                    Text(
                        text = "%.1f pt · %.0f%%".format(style.size, s.toolDefaults.penOpacity * 100),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                        ),
                        color = fgColor,
                    )
                }
            }
            StrokePreview(
                color = activeInk.copy(alpha = s.toolDefaults.penOpacity),
                width = style.size * vm.penType.sizeFactor * 2.25f,
                taper = supportsPressure && s.toolDefaults.pressureEnabled,
                darkUi = darkUi,
                strokeStyle = activeStyleKey,
                sizeLabel = "",
            )
        }

        // 2. Tactile Horizontal Pen Nib Carousel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PenType.entries.forEachIndexed { idx, type ->
                val sel = vm.penType == type
                val penCardShape = RoundedCornerShape(18.dp)
                val penSrc = remember { MutableInteractionSource() }
                val penAccent = if (sel) activeInk.takeIf { it.alpha > 0.2f } ?: StudioPrism.accentAt(idx, darkUi) else StudioPrism.accentAt(idx, darkUi)
                val selBg = if (darkUi) {
                    Brush.verticalGradient(listOf(penAccent.copy(alpha = 0.28f), Color(0xFF1B1F30)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFFFFFFF), penAccent.copy(alpha = 0.10f)))
                }
                val idleBg = if (darkUi) {
                    Brush.verticalGradient(listOf(Color(0xFF1A1E2D), Color(0xFF161926)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFFAFBFD), Color(0xFFF3F5FB)))
                }
                Box(
                    Modifier
                        .width(74.dp)
                        .defaultMinSize(minHeight = 76.dp)
                        .tactilePressScale(penSrc, pressedScale = 0.93f)
                        .clip(penCardShape)
                        .background(if (sel) selBg else idleBg)
                        .border(
                            width = if (sel) 1.7.dp else 1.dp,
                            color = if (sel) penAccent.copy(alpha = if (darkUi) 0.85f else 0.72f) else sectionBorder,
                            shape = penCardShape,
                        )
                        .clickable(
                            interactionSource = penSrc,
                            indication = null,
                            role = Role.RadioButton,
                            onClickLabel = type.label,
                        ) {
                            penHaptics.tap()
                            vm.penType = type
                        }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        PenGlyph(type, if (sel) fgColor else fgColor.copy(alpha = 0.68f), activeInk, Modifier.size(28.dp))
                        Text(
                            type.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (sel) fgColor else mutedFg,
                            maxLines = 1,
                        )
                        Box(
                            Modifier
                                .size(width = if (sel) 18.dp else 5.dp, height = 3.dp)
                                .clip(CircleShape)
                                .background(if (sel) penAccent else Color.Transparent),
                        )
                    }
                }
            }
        }

        // 3. Ink Color Well Studio Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(sectionCardBg)
                .border(1.dp, sectionBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(strings.color.uppercase(), style = eyebrowStyle, color = mutedFg)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (darkUi) Color.White.copy(alpha = 0.08f) else Color.White)
                        .border(1.dp, sectionBorder, CircleShape)
                        .clickable {
                            penHaptics.tap()
                            savingPreset = true
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.StarBorder, contentDescription = null, Modifier.size(13.dp), tint = ProButtonPalette.ElectricBlue)
                    Text("Save Pen", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = ProButtonPalette.ElectricBlue)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StyleOptions(vm, Tool.PEN, style, fgColor, darkUi, vertical = false)
            }
            ColorPalettePresetsStrip(vm, Tool.PEN, style, fgColor, darkUi)
        }

        // 4. Tip Size, Opacity & Visual Stroke Pattern Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(sectionCardBg)
                .border(1.dp, sectionBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("TIP & FLOW", style = eyebrowStyle, color = mutedFg)
            QuickSizeBubblesRow(
                presets = listOf("Fine" to 1.5f, "Med" to 3.5f, "Bold" to 6.5f, "Broad" to 12.0f),
                currentSize = style.size,
                inkColor = activeInk,
                fgColor = fgColor,
                darkUi = darkUi,
            ) { pickedSize ->
                val sizes = style.sizes.map { if (it == style.size) pickedSize else it }
                vm.updateStyle(Tool.PEN, style.copy(size = pickedSize, sizes = sizes))
            }
            SheetSliderRow(strings.size, "%.1f pt".format(style.size), style.size, 0.5f..20f) { v ->
                val sizes = style.sizes.map { if (it == style.size) v else it }
                vm.updateStyle(Tool.PEN, style.copy(size = v, sizes = sizes))
            }
            SheetSliderRow(strings.opacity, "%.0f%%".format(s.toolDefaults.penOpacity * 100), s.toolDefaults.penOpacity, 0.15f..1f) { v ->
                store.update { it.copy(toolDefaults = it.toolDefaults.copy(penOpacity = v)) }
            }

            // Visual 3-column stroke pattern selector (Solid / Dashed / Dotted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("solid" to "Solid", "dashed" to "Dashed", "dotted" to "Dotted").forEach { (key, label) ->
                    val sel = s.toolDefaults.penStrokeStyle == key
                    val pillShape = RoundedCornerShape(14.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .background(
                                if (sel) {
                                    if (darkUi) activeInk.copy(alpha = 0.24f) else Color.White
                                } else {
                                    if (darkUi) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.55f)
                                },
                            )
                            .border(
                                width = if (sel) 1.5.dp else 1.dp,
                                color = if (sel) activeInk.copy(alpha = 0.72f) else sectionBorder,
                                shape = pillShape,
                            )
                            .clickable {
                                penHaptics.tap()
                                store.update { it.copy(toolDefaults = it.toolDefaults.copy(penStrokeStyle = key)) }
                            }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        androidx.compose.foundation.Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .padding(horizontal = 4.dp),
                        ) {
                            val y = size.height / 2f
                            val strokeW = 2.6.dp.toPx()
                            val effect = when (key) {
                                "dashed" -> androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                "dotted" -> androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2f, 9f), 0f)
                                else -> null
                            }
                            drawLine(
                                color = if (sel) activeInk else fgColor.copy(alpha = 0.55f),
                                start = Offset(2f, y),
                                end = Offset(size.width - 2f, y),
                                strokeWidth = strokeW,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                pathEffect = effect,
                            )
                        }
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.5.sp,
                            ),
                            color = if (sel) fgColor else mutedFg,
                        )
                    }
                }
            }

            if (supportsPressure) {
                SheetToggleLine("Pressure sensitivity", s.toolDefaults.pressureEnabled, fgColor) { enabled ->
                    store.update { it.copy(toolDefaults = it.toolDefaults.copy(pressureEnabled = enabled)) }
                }
            }
        }

        // 5. Collapsible Precision Nib & Stabilization Studio Card
        var showNibTuner by remember { mutableStateOf(false) }
        val nibShape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(nibShape)
                .background(sectionCardBg)
                .border(1.dp, sectionBorder, nibShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        penHaptics.tap()
                        showNibTuner = !showNibTuner
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PRECISION NIB TUNER",
                        style = eyebrowStyle,
                        color = if (showNibTuner) StudioPrism.berry(darkUi) else mutedFg,
                    )
                    Text(
                        "Roundness, angle, stabilization & taper",
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor.copy(alpha = 0.56f),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (showNibTuner) StudioPrism.berry(darkUi).copy(alpha = 0.14f) else fgColor.copy(alpha = 0.06f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (showNibTuner) "Hide" else "Tune",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (showNibTuner) StudioPrism.berry(darkUi) else fgColor,
                    )
                }
            }
            AnimatedVisibility(visible = showNibTuner) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (supportsPressure && s.toolDefaults.pressureEnabled) {
                        SheetSliderRow(
                            "PRESSURE RESPONSE",
                            "${(s.toolDefaults.pressureSensitivity * 100).roundToInt()}%",
                            s.toolDefaults.pressureSensitivity,
                            0.3f..2.0f,
                        ) { v ->
                            store.update { it.copy(toolDefaults = it.toolDefaults.copy(pressureSensitivity = v)) }
                        }
                    }
                    SheetSliderRow("NIB ROUNDNESS", "${(s.toolDefaults.penNibRoundness * 100).roundToInt()}%", s.toolDefaults.penNibRoundness, 0.1f..1f) { v ->
                        store.update { it.copy(toolDefaults = it.toolDefaults.copy(penNibRoundness = v)) }
                    }
                    SheetSliderRow("NIB ANGLE", "${s.toolDefaults.penNibAngleDeg.roundToInt()}°", s.toolDefaults.penNibAngleDeg, 0f..180f) { v ->
                        store.update { it.copy(toolDefaults = it.toolDefaults.copy(penNibAngleDeg = v)) }
                    }
                    SheetSliderRow("STABILIZATION", "${(s.toolDefaults.penStabilization * 100).roundToInt()}%", s.toolDefaults.penStabilization, 0f..1f) { v ->
                        store.update { it.copy(toolDefaults = it.toolDefaults.copy(penStabilization = v)) }
                    }
                    SheetSliderRow("TIP TAPER", "${(s.toolDefaults.penTaper * 100).roundToInt()}%", s.toolDefaults.penTaper, 0f..1f) { v ->
                        store.update { it.copy(toolDefaults = it.toolDefaults.copy(penTaper = v)) }
                    }
                }
            }
        }
    }
    if (section == 2) {
        val presetCardBg = if (darkUi) Color(0xFF1A1E2E) else Color(0xFFF7F9FE)
        val presetBorder = if (darkUi) Color.White.copy(alpha = 0.09f) else Color(0xFF15192B).copy(alpha = 0.08f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(presetCardBg)
                .border(1.dp, presetBorder, RoundedCornerShape(20.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SAVED STUDIO PENS", style = eyebrowStyle, color = mutedFg)
                    Text(
                        if (presets.isEmpty()) "Save your go-to pen & ink combos" else "${presets.size} saved · long-press to edit",
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor.copy(alpha = 0.56f),
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ProButtonPalette.ElectricBlue)
                        .clickable { savingPreset = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Outlined.StarBorder, contentDescription = null, Modifier.size(14.dp), tint = Color.White)
                    Text("Save", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
            if (presets.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { p ->
                        PresetChip(
                            p = p,
                            fgColor = fgColor,
                            onClick = { vm.applyPreset(p) },
                            onRename = { renamingPreset = p },
                            onRemove = { vm.removePreset(p) },
                        )
                    }
                }
            }
        }
        ColorPalettePresetsStrip(vm, Tool.PEN, style, fgColor, darkUi)
    }
    if (section == 3) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tileIdleBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("PAPER FEEDBACK", style = MaterialTheme.typography.labelSmall, color = mutedFg, letterSpacing = 0.7.sp)
            SheetToggleLine("Writing sound", s.paperSound, fgColor) { v -> store.update { it.copy(paperSound = v) } }
            if (s.paperSound) {
                SheetSliderRow("VOLUME", "%.0f%%".format(s.paperVolume * 100), s.paperVolume, 0.05f..1f) { v ->
                    store.update { it.copy(paperVolume = v) }
                }
            }
            SheetToggleLine("Paper haptics", s.paperHaptics, fgColor) { v -> store.update { it.copy(paperHaptics = v) } }
        }
    }
    if (editingPenName) {
        var name by remember(s.penName) { mutableStateOf(s.penName) }
        AppDialog(
            onDismissRequest = { editingPenName = false },
            title = { Text("Stylus name") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, shape = CircleShape, label = { Text("Pen display name") }) },
            confirmButton = { TextButton(onClick = { vm.setPenName(name); editingPenName = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editingPenName = false }) { Text("Cancel") } },
        )
    }

    if (savingPreset) {
        var label by remember { mutableStateOf("${vm.penType.label} ${style.size.roundToInt()}") }
        AppDialog(
            onDismissRequest = { savingPreset = false },
            title = { Text("Name this pen preset") },
            text = { OutlinedTextField(label, { label = it }, singleLine = true, shape = CircleShape) },
            confirmButton = { TextButton(onClick = { vm.savePreset(label); savingPreset = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { savingPreset = false }) { Text("Cancel") } },
        )
    }

    renamingPreset?.let { p ->
        var label by remember(p) { mutableStateOf(p.name) }
        AppDialog(
            onDismissRequest = { renamingPreset = null },
            title = { Text("Rename preset") },
            text = { OutlinedTextField(label, { label = it }, singleLine = true, shape = CircleShape) },
            confirmButton = { TextButton(onClick = { vm.renamePreset(p, label); renamingPreset = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renamingPreset = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PresetChip(p: PenPreset, fgColor: Color, onClick: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit) {
    val studioPrism = LocalStudioPrismUi.current
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .defaultMinSize(minHeight = 40.dp)
                .clip(CircleShape)
                .then(
                    if (studioPrism) Modifier.background(fgColor.copy(alpha = 0.055f))
                    else Modifier,
                )
                .border(1.dp, fgColor.copy(alpha = if (studioPrism) 0.14f else 0.22f), CircleShape)
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PenGlyph(runCatching { PenType.valueOf(p.type) }.getOrDefault(PenType.FOUNTAIN), fgColor, Color(p.color), Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(width = 16.dp, height = (p.size / 2f).coerceIn(2f, 8f).dp).clip(CircleShape).background(Color(p.color)))
            if (p.name.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    p.name,
                    style = if (studioPrism) {
                        MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AppContextMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            items = listOf(
                AppMenuItem("Rename") { onRename() },
                AppMenuItem("Remove", destructive = true) { onRemove() },
            ),
        )
    }
}

@Composable
private fun HighlighterCardContent(vm: EditorViewModel, darkUi: Boolean, fgColor: Color) {
    val style = vm.highlighterStyle
    val context = LocalContext.current
    val store = vm.notebookSettings
    val s by remember(store) {
        store.select { Triple(it.highlighterOpacity, it.highlighterMode, it.highlighterBehind to it.highlighterIgnoreTilt) }
    }.collectAsStateWithLifecycle(
        initialValue = remember(store) {
            store.settings.value.let { Triple(it.highlighterOpacity, it.highlighterMode, it.highlighterBehind to it.highlighterIgnoreTilt) }
        },
    )
    val opacityVal = s.first
    val hlMode = s.second
    val hlBehind = s.third.first
    val hlIgnoreTilt = s.third.second
    StrokePreview(
        color = Color(style.color).copy(alpha = opacityVal),
        width = style.size * 1.2f,
        taper = false,
        darkUi = darkUi,
        sizeLabel = "%.0f pt · %.0f%%".format(style.size, opacityVal * 100),
    )
    QuickSizeBubblesRow(
        presets = listOf("Slim" to 12f, "Std" to 22f, "Wide" to 36f, "Jumbo" to 54f),
        currentSize = style.size,
        inkColor = Color(style.color),
        fgColor = fgColor,
        darkUi = darkUi,
    ) { picked ->
        val sizes = style.sizes.map { if (it == style.size) picked else it }
        vm.updateStyle(Tool.HIGHLIGHTER, style.copy(size = picked, sizes = sizes))
    }
    Text(stringResource(R.string.sheet_colour_set), style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StyleOptions(vm, Tool.HIGHLIGHTER, style, fgColor, darkUi, vertical = false)
    }
    ColorPalettePresetsStrip(vm, Tool.HIGHLIGHTER, style, fgColor, darkUi)
    SheetSliderRow(stringResource(R.string.sheet_thickness), "%.0f pt".format(style.size), style.size, 6f..70f) { v ->
        val sizes = style.sizes.map { if (it == style.size) v else it }
        vm.updateStyle(Tool.HIGHLIGHTER, style.copy(size = v, sizes = sizes))
    }
    SheetSliderRow(stringResource(R.string.sheet_opacity), "%.0f%%".format(opacityVal * 100), opacityVal, 0.3f..0.9f) { v ->
        store.update { it.copy(highlighterOpacity = v) }
    }
    Text("LINE", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    SheetSegments(HighlighterMode.entries.map { it.label }, hlMode.ordinal) { i ->
        store.update { it.copy(highlighterMode = HighlighterMode.entries[i]) }
    }
    SheetToggleLine("Draw behind ink", hlBehind, fgColor) { v -> store.update { it.copy(highlighterBehind = v) } }
    SheetToggleLine("Ignore stylus tilt", hlIgnoreTilt, fgColor) { v -> store.update { it.copy(highlighterIgnoreTilt = v) } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EraserCardContent(vm: EditorViewModel) {
    val context = LocalContext.current
    val store = vm.notebookSettings
    val fgColor = LocalContentColor.current
    val s by remember(store) {
        store.select {
            EraserCardSettings(
                it.eraserMode,
                it.scribbleSensitivity,
                it.eraseHighlighterOnly,
                it.eraserFilter,
                it.eraserAutoSwitch,
                it.scribbleToErase,
            )
        }
    }.collectAsStateWithLifecycle(
        initialValue = remember(store) {
            store.settings.value.let {
                EraserCardSettings(
                    it.eraserMode,
                    it.scribbleSensitivity,
                    it.eraseHighlighterOnly,
                    it.eraserFilter,
                    it.eraserAutoSwitch,
                    it.scribbleToErase,
                )
            }
        },
    )
    val strings = com.pronotes.app.data.LocalAppStrings.current
    Text("ERASER BEHAVIOUR", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    SheetSegments(listOf(strings.wholeStroke, strings.pixelEraser), s.eraserMode.ordinal) { i ->
        store.update { it.copy(eraserMode = EraserMode.entries[i]) }
    }
    val presets = listOf(8f, 16f, 30f)
    val currentDp = vm.eraserCustomDp ?: presets[vm.eraserSize.coerceIn(0, 2)]
    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        SizeDots(presets, if (vm.eraserCustomDp == null) presets[vm.eraserSize.coerceIn(0, 2)] else -1f, ring = true, fg = fgColor) { v ->
            vm.eraserCustomDp = null
            vm.eraserSize = presets.indexOf(v).coerceIn(0, 2)
        }
    }
    SheetSliderRow(strings.size, "%.0f dp".format(currentDp), currentDp, 4f..64f) { v ->
        vm.eraserCustomDp = v
    }
    SheetToggleLine("Auto-switch back to pen", s.eraserAutoSwitch, fgColor) { v -> store.update { it.copy(eraserAutoSwitch = v) } }
    SheetToggleLine(strings.scribbleToErase, s.scribbleToErase, fgColor) { v -> store.update { it.copy(scribbleToErase = v) } }
    if (s.scribbleToErase) {
        Text("SCRIBBLE SENSITIVITY", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
        SheetSegments(ScribbleSensitivity.entries.map { it.label }, s.scribbleSensitivity.ordinal) { i ->
            store.update { it.copy(scribbleSensitivity = ScribbleSensitivity.entries[i]) }
        }
    }

    HorizontalDivider(color = fgColor.copy(alpha = 0.10f))

    // Separated section: "What the eraser erases"
    val ef = s.eraserFilter
    val inkPlusHlSelected = !s.eraseHighlighterOnly && ef.ink && ef.highlighter && !ef.shapes && !ef.text && !ef.stickyAndTape && !ef.tablesAndCharts && !ef.images
    val everythingSelected = !s.eraseHighlighterOnly && ef.ink && ef.highlighter && ef.shapes && ef.text && ef.stickyAndTape && ef.tablesAndCharts && ef.images
    val studioPrism = LocalStudioPrismUi.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    Surface(
        shape = RoundedCornerShape(if (studioPrism) 22.dp else 14.dp),
        color = fgColor.copy(alpha = if (studioPrism) 0.04f else 0.05f),
        border = BorderStroke(1.dp, fgColor.copy(alpha = if (studioPrism) 0.11f else 0.10f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (studioPrism) 12.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "WHAT THE ERASER ERASES",
                style = if (studioPrism) {
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp,
                    )
                } else {
                    MaterialTheme.typography.labelSmall
                },
                fontWeight = FontWeight.Bold,
                color = fgColor.copy(alpha = 0.72f),
            )
            // Quick presets
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                AppChip(
                    selected = inkPlusHlSelected,
                    onClick = {
                        store.update {
                            it.copy(
                                eraseHighlighterOnly = false,
                                eraserFilter = EraserFilter(
                                    ink = true, highlighter = true, shapes = false,
                                    text = false, stickyAndTape = false, tablesAndCharts = false, images = false,
                                ),
                            )
                        }
                    },
                    label = "Ink + HL",
                )
                AppChip(
                    selected = s.eraseHighlighterOnly,
                    onClick = {
                        store.update {
                            it.copy(
                                eraseHighlighterOnly = !it.eraseHighlighterOnly,
                                eraserFilter = if (!it.eraseHighlighterOnly) it.eraserFilter.copy(highlighter = true) else it.eraserFilter,
                            )
                        }
                    },
                    label = "HL Only",
                )
                AppChip(
                    selected = everythingSelected,
                    onClick = {
                        store.update {
                            it.copy(
                                eraseHighlighterOnly = false,
                                eraserFilter = EraserFilter(
                                    ink = true, highlighter = true, shapes = true,
                                    text = true, stickyAndTape = true, tablesAndCharts = true, images = true,
                                ),
                            )
                        }
                    },
                    label = "Everything",
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.pronotes.app.ui.CheckboxFilterPill(
                    checked = ef.ink && !s.eraseHighlighterOnly,
                    label = strings.toolPen,
                    onCheckedChange = { store.update { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(ink = !ef.ink)) } },
                    accent = Color(0xFF2563EB),
                )
                com.pronotes.app.ui.CheckboxFilterPill(
                    checked = ef.highlighter || s.eraseHighlighterOnly,
                    label = strings.toolHighlighter,
                    onCheckedChange = { store.update { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(highlighter = !ef.highlighter)) } },
                    accent = Color(0xFFF59E0B),
                )
                com.pronotes.app.ui.CheckboxFilterPill(
                    checked = ef.shapes && !s.eraseHighlighterOnly,
                    label = strings.toolShape,
                    onCheckedChange = { store.update { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(shapes = !ef.shapes)) } },
                    accent = Color(0xFF8B5CF6),
                )
                com.pronotes.app.ui.CheckboxFilterPill(
                    checked = ef.text && !s.eraseHighlighterOnly,
                    label = strings.toolText,
                    onCheckedChange = { store.update { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(text = !ef.text)) } },
                    accent = Color(0xFF06B6D4),
                )
                com.pronotes.app.ui.CheckboxFilterPill(
                    checked = ef.stickyAndTape && !s.eraseHighlighterOnly,
                    label = "${strings.toolSticky} & ${strings.toolTape}",
                    onCheckedChange = { store.update { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(stickyAndTape = !ef.stickyAndTape)) } },
                    accent = Color(0xFFEC4899),
                )
                com.pronotes.app.ui.CheckboxFilterPill(
                    checked = ef.tablesAndCharts && !s.eraseHighlighterOnly,
                    label = "Tables & Charts",
                    onCheckedChange = { store.update { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(tablesAndCharts = !ef.tablesAndCharts)) } },
                    accent = Color(0xFF10B981),
                )
                com.pronotes.app.ui.CheckboxFilterPill(
                    checked = ef.images && !s.eraseHighlighterOnly,
                    label = strings.toolImage,
                    onCheckedChange = { store.update { it.copy(eraseHighlighterOnly = false, eraserFilter = ef.copy(images = !ef.images)) } },
                    accent = Color(0xFFFF6B35),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color(0xFFD97706))
                Text(
                    "Locked stickies & locked items are always immune to erase.",
                    style = MaterialTheme.typography.labelSmall,
                    color = fgColor.copy(alpha = 0.68f),
                )
            }
        }
    }

    var confirmClearMode by remember { mutableStateOf<String?>(null) } // "ink" | "all"
    confirmClearMode?.let { mode ->
        val clearAll = mode == "all"
        com.pronotes.app.ui.AppDialog(
            onDismissRequest = { confirmClearMode = null },
            title = { Text(if (clearAll) "Clear entire page?" else "Clear all ink on this page?") },
            text = {
                Text(
                    if (clearAll) "This removes all unlocked strokes, text, shapes, images, and sticky notes on the current page. Locked items stay safe."
                    else "This removes all unlocked pen and highlighter strokes on the current page. Locked ink stays safe.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearMode = null
                        if (clearAll) vm.clearPageAll() else vm.clearPageInk()
                    },
                ) { Text(if (clearAll) "Clear page" else "Clear ink", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearMode = null }) { Text("Cancel") }
            },
        )
    }
    val clearTint = if (studioPrism) StudioPrism.coral(isDark) else Color(0xFFF28B82)
    val clearShape = RoundedCornerShape(if (studioPrism) 16.dp else 12.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 46.dp)
                .clip(clearShape)
                .then(
                    if (studioPrism) {
                        Modifier
                            .background(clearTint.copy(alpha = if (isDark) 0.14f else 0.09f))
                            .border(0.9.dp, clearTint.copy(alpha = 0.30f), clearShape)
                    } else {
                        Modifier
                    },
                )
                .clickable(role = Role.Button, onClickLabel = "${strings.clear} ${strings.toolPen}") { confirmClearMode = "ink" }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Outlined.CleaningServices, contentDescription = null, Modifier.size(16.dp), tint = clearTint)
            Spacer(Modifier.width(6.dp))
            Text("${strings.clear} ${strings.toolPen}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = clearTint)
        }
        Row(
            Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 46.dp)
                .clip(clearShape)
                .then(
                    if (studioPrism) {
                        Modifier
                            .background(clearTint.copy(alpha = if (isDark) 0.14f else 0.09f))
                            .border(0.9.dp, clearTint.copy(alpha = 0.30f), clearShape)
                    } else {
                        Modifier
                    },
                )
                .clickable(role = Role.Button, onClickLabel = "${strings.clear} ${strings.all}") { confirmClearMode = "all" }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = null, Modifier.size(16.dp), tint = clearTint)
            Spacer(Modifier.width(6.dp))
            Text("${strings.clear} ${strings.all}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = clearTint)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LassoCardContent(
    vm: EditorViewModel,
    onSelectionConverted: (Long) -> Unit,
) {
    val context = LocalContext.current
    val store = vm.notebookSettings
    val fgColor = LocalContentColor.current
    val strings = com.pronotes.app.data.LocalAppStrings.current
    val s by remember(store) {
        store.select { LassoCardSettings(it.lassoMode, it.lassoFilter, it.lassoTouching, it.circleToLasso) }
    }.collectAsStateWithLifecycle(
        initialValue = remember(store) {
            store.settings.value.let { LassoCardSettings(it.lassoMode, it.lassoFilter, it.lassoTouching, it.circleToLasso) }
        },
    )
    SheetSegments(LassoMode.entries.map { it.label }, s.lassoMode.ordinal) { i -> store.update { it.copy(lassoMode = LassoMode.entries[i]) } }
    Text(strings.toolLasso.uppercase(), style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    val f = s.lassoFilter
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        com.pronotes.app.ui.CheckboxFilterPill(f.ink, strings.toolPen, { store.update { it.copy(lassoFilter = f.copy(ink = !f.ink)) } }, accent = Color(0xFF2563EB))
        com.pronotes.app.ui.CheckboxFilterPill(f.highlighter, strings.toolHighlighter, { store.update { it.copy(lassoFilter = f.copy(highlighter = !f.highlighter)) } }, accent = Color(0xFFF59E0B))
        com.pronotes.app.ui.CheckboxFilterPill(f.text, strings.toolText, { store.update { it.copy(lassoFilter = f.copy(text = !f.text)) } }, accent = Color(0xFF06B6D4))
        com.pronotes.app.ui.CheckboxFilterPill(f.images, "${strings.toolImage} & ${strings.toolSticker}", { store.update { it.copy(lassoFilter = f.copy(images = !f.images)) } }, accent = Color(0xFFFF6B35))
        com.pronotes.app.ui.CheckboxFilterPill(f.other, "${strings.toolSticky} & ${strings.toolTape}", { store.update { it.copy(lassoFilter = f.copy(other = !f.other)) } }, accent = Color(0xFFEC4899))
    }
    SheetToggleLine("Select anything the lasso touches", s.lassoTouching, fgColor) { v -> store.update { it.copy(lassoTouching = v) } }
    if (vm.selection.isNotEmpty()) {
        var script by remember { mutableStateOf(TextFont.CURSIVE) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { vm.copySelection() }) { Text("Copy") }
            TextButton(onClick = { vm.rotateSelection(90f) }) { Text("Rotate 90°") }
            TextButton(onClick = { vm.flipSelection() }) { Text("Flip") }
        }
        Text("Beautify handwriting")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(TextFont.CURSIVE, TextFont.SCRIPT, TextFont.HAND, TextFont.BOOK).forEach {
                AppChip(script == it, { script = it }, label = it.label)
            }
        }
        TextButton(onClick = { vm.convertSelectionToText(onSelectionConverted, script) }) { Text("Recognize and restyle ink") }
        AppPill(
            selected = true,
            tint = if (com.pronotes.app.ui.LocalNatural.current) com.pronotes.app.ui.NaturalPalette.sunshine else ProButtonPalette.ElectricBlue,
            onClick = { vm.convertSelectionToText(onSelectionConverted) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(16.dp), tint = androidx.compose.material3.LocalContentColor.current)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.sheet_lasso_convert), style = MaterialTheme.typography.labelMedium, color = androidx.compose.material3.LocalContentColor.current, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LaserCardContent(vm: EditorViewModel) {
    val store = vm.notebookSettings
    val fgColor = LocalContentColor.current
    val laserSeconds by remember(store) {
        store.select { it.laserSeconds }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.laserSeconds })
    val laserColor by remember(store) {
        store.select { it.laserColor }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.laserColor })
    val laserMode by remember(store) {
        store.select { it.laserMode }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.laserMode })
    var pickingCustom by remember { mutableStateOf(false) }

    val laserSwatches = remember {
        listOf(
            0xFFFF1744.toInt(), // Red
            0xFF2979FF.toInt(), // Electric Blue
            0xFF00E676.toInt(), // Neon Green
            0xFFFFAB00.toInt(), // Amber Gold
            0xFFD500F9.toInt(), // Vivid Purple
            0xFF00E5FF.toInt(), // Cyan
            0xFFFF4081.toInt(), // Hot Pink
            0xFFFFFFFF.toInt(), // Pure White
        )
    }

    Text("POINTER MODE", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    SheetSegments(
        options = listOf("Ink Trail", "Dot Pointer"),
        selected = if (laserMode == com.pronotes.app.data.LaserMode.DOT) 1 else 0,
    ) { idx ->
        store.update {
            it.copy(
                laserMode = if (idx == 1) com.pronotes.app.data.LaserMode.DOT else com.pronotes.app.data.LaserMode.TRAIL,
            )
        }
    }

    Text("LASER COLOR", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    ) {
        laserSwatches.forEach { col ->
            Swatch(
                color = col,
                selected = laserColor == col,
                onClick = { store.update { it.copy(laserColor = col) } },
            )
        }
        val isCustom = laserColor !in laserSwatches
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (isCustom) Color(laserColor)
                    else fgColor.copy(alpha = 0.12f),
                )
                .border(
                    width = if (isCustom) 2.2.dp else 1.dp,
                    color = if (isCustom) ProButtonPalette.ElectricBlue else fgColor.copy(alpha = 0.25f),
                    shape = CircleShape,
                )
                .clickable { pickingCustom = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Palette,
                contentDescription = "Custom laser color",
                tint = if (isCustom && Color(laserColor).luminance() > 0.55f) Color.Black else fgColor,
                modifier = Modifier.size(16.dp),
            )
        }
    }
    if (pickingCustom) {
        ColorEditorDialog(
            initial = laserColor,
            presets = laserSwatches,
            recent = vm.recentColors(),
            onDismiss = { pickingCustom = false },
            onPick = { picked ->
                store.update { it.copy(laserColor = picked) }
                vm.pushRecent(picked)
                pickingCustom = false
            },
        )
    }

    if (laserMode == com.pronotes.app.data.LaserMode.TRAIL) {
        SheetSliderRow("STAYS FOR", "%.0f s".format(laserSeconds), laserSeconds, 1f..8f) { v ->
            store.update { it.copy(laserSeconds = v) }
        }
    }
    Text(
        if (laserMode == com.pronotes.app.data.LaserMode.DOT)
            "Dot mode shines a crisp glowing pointer with zero ink trail — ideal for pointing during lectures and reviews."
        else
            "Keep the pen or a finger on the screen to hold the laser trail active; trails fade smoothly after release.",
        style = MaterialTheme.typography.labelSmall,
        color = fgColor.copy(alpha = 0.72f),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TableCardContent(vm: EditorViewModel) {
    val fgColor = LocalContentColor.current
    Text("QUICK GRID", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(3 to 3, 4 to 3, 5 to 4).forEach { (r, c) ->
            com.pronotes.app.ui.AppChip(
                selected = false,
                onClick = {
                    val hdrs = (1..c).map { "Column $it" } + List((r - 1) * c) { "" }
                    vm.insertTable(r, c, headerRow = true, color = vm.tableColor, initialCells = hdrs, openEditorAfter = true)
                },
                label = "${r}\u00D7$c",
            )
        }
    }
    Text("INTERACTIVE TEMPLATES", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BUILT_IN_TABLE_PRESETS.forEach { preset ->
            com.pronotes.app.ui.AppChip(
                selected = false,
                onClick = {
                    vm.insertTable(
                        rows = preset.rows,
                        cols = preset.cols,
                        headerRow = preset.headerRow,
                        color = preset.color,
                        initialCells = preset.cells,
                        openEditorAfter = false,
                    )
                },
                label = preset.label,
            )
        }
    }
    Text(
        "Tap any checkbox right on the page to tick it, drag the bottom-right corner to resize, or tap any cell to add =SUM / =AVG formulas and turn tables into charts.",
        style = MaterialTheme.typography.bodySmall,
        color = fgColor.copy(alpha = 0.72f),
    )
    androidx.compose.material3.FilledTonalButton(
        onClick = { vm.openAddTable() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text("Open Table Studio\u2026", fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagramCardContent(vm: EditorViewModel) {
    val fgColor = LocalContentColor.current
    Text("CHARTS & DIAGRAMS", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BUILT_IN_DIAGRAM_PRESETS.forEach { preset ->
            com.pronotes.app.ui.AppChip(
                selected = false,
                onClick = {
                    vm.insertDiagram(
                        kind = preset.kind,
                        title = preset.title,
                        labels = preset.labels,
                        values = preset.values,
                        color = preset.color,
                    )
                },
                label = preset.kind.label,
            )
        }
    }
    Text(
        "Tap any diagram to open the live visual studio — tap bars or slices directly, scrub values smoothly, or drag the bottom-right corner to resize.",
        style = MaterialTheme.typography.bodySmall,
        color = fgColor.copy(alpha = 0.72f),
    )
    androidx.compose.material3.FilledTonalButton(
        onClick = { vm.openAddDiagram() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text("Open Chart Studio\u2026", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TextCardContent(vm: EditorViewModel) {
    val context = LocalContext.current
    val fgColor = LocalContentColor.current
    val store = vm.notebookSettings
    val settings by vm.settingsFlow.collectAsStateWithLifecycle()
    val td = settings.toolDefaults
    val actionFg = if (Color(vm.textColor ?: vm.penStyle.color).luminance() > 0.45f) Color.Black else Color.White

    Text("Text & keyboard", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        AppPill(
            selected = true,
            tint = Color(vm.textColor ?: vm.penStyle.color),
            onClick = { vm.openInlineTextBox(vm.pageIndex, 100f, 160f) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            ProIconView(ProIcon.TEXT, actionFg, Modifier.size(16.dp), ink = actionFg)
            Spacer(Modifier.width(5.dp))
            Text("Text box", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = actionFg, maxLines = 1)
        }
        AppPill(
            selected = vm.keyboardMode,
            tint = Color(vm.textColor ?: vm.penStyle.color),
            onClick = { vm.toggleKeyboardMode() },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            ProIconView(ProIcon.KEYBOARD, if (vm.keyboardMode) actionFg else fgColor, Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("Keyboard", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (vm.keyboardMode) actionFg else fgColor, maxLines = 1)
        }
    }
    Text(stringResource(R.string.sheet_colour_set), style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    Row(verticalAlignment = Alignment.CenterVertically) {
        CustomSwatches(PenPalette.take(8), vm.textColor ?: vm.penStyle.color, vm) { vm.textColor = it; vm.pushRecent(it) }
    }
    SheetSliderRow("TEXT SIZE", "%.0f pt".format(vm.textSize), vm.textSize, 16f..96f) { vm.textSize = it }
    SheetSliderRow(stringResource(R.string.sheet_opacity), "%.0f%%".format(td.textOpacity * 100), td.textOpacity, 0.2f..1f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(textOpacity = v)) }
    }
    HandwritingFontGallery(
        title = "Text font",
        selectedFont = vm.textStyle.font,
        selectedCustomPath = vm.textStyle.customFontPath,
        fgColor = fgColor,
        onSelectFont = { font -> vm.textStyle = vm.textStyle.copy(font = font, customFontPath = "") },
        onSelectCustomPath = { path -> vm.textStyle = vm.textStyle.copy(customFontPath = path) },
    )
    SheetToggleLine("Auto spell check while typing", td.autoSpellCheck, fgColor) { enabled ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(autoSpellCheck = enabled)) }
    }
    Text(
        "Tap or drag anywhere on the page with the Text tool to place a transparent, resizable text box.",
        style = MaterialTheme.typography.labelSmall,
        color = fgColor.copy(alpha = 0.68f),
    )
}

@Composable
private fun StickerCardContent(vm: EditorViewModel, onBrowseStickers: () -> Unit) {
    val context = LocalContext.current
    val store = vm.notebookSettings
    val fgColor = LocalContentColor.current
    val td by remember(store) {
        store.select { it.toolDefaults }
    }.collectAsStateWithLifecycle(initialValue = store.settings.value.toolDefaults)

    AppPill(
        selected = true,
        tint = if (com.pronotes.app.ui.LocalNatural.current) com.pronotes.app.ui.NaturalPalette.sunshine else ProButtonPalette.ElectricBlue,
        onClick = onBrowseStickers,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        ProIconView(ProIcon.STICKER, androidx.compose.material3.LocalContentColor.current, Modifier.size(18.dp), ink = androidx.compose.material3.LocalContentColor.current)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.sheet_browse_stickers), style = MaterialTheme.typography.labelLarge, color = androidx.compose.material3.LocalContentColor.current, fontWeight = FontWeight.SemiBold)
    }
    SheetSliderRow(stringResource(R.string.sheet_default_size), "%.0f%%".format(td.stickerScale * 100), td.stickerScale, 0.4f..2f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(stickerScale = v)) }
    }
    SheetSliderRow(stringResource(R.string.sheet_opacity), "%.0f%%".format(td.stickerOpacity * 100), td.stickerOpacity, 0.2f..1f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(stickerOpacity = v)) }
    }
    SheetToggleLine(stringResource(R.string.sheet_lock_aspect), td.stickerLockAspect, fgColor) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(stickerLockAspect = v)) }
    }
    Text(
        stringResource(R.string.sheet_sticker_hint),
        style = MaterialTheme.typography.labelSmall,
        color = fgColor.copy(alpha = 0.68f),
    )
}

@Composable
private fun ImageCardContent(
    vm: EditorViewModel,
    onPickImage: () -> Unit,
    onPickImageAsPage: (matchAspect: Boolean) -> Unit,
) {
    val store = vm.notebookSettings
    val fgColor = LocalContentColor.current
    val td by remember(store) {
        store.select { it.toolDefaults }
    }.collectAsStateWithLifecycle(initialValue = store.settings.value.toolDefaults)
    var matchPhotoAspect by remember { mutableStateOf(true) }

    AppPill(
        selected = true,
        tint = ProButtonPalette.ElectricBlue,
        onClick = onPickImage,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp), tint = androidx.compose.material3.LocalContentColor.current)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                "Insert image(s) on page",
                style = MaterialTheme.typography.labelLarge,
                color = androidx.compose.material3.LocalContentColor.current,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Multi-select supported",
                style = MaterialTheme.typography.labelSmall,
                color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.80f),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    AppPill(
        selected = true,
        tint = Color(0xFF0D9488),
        onClick = { onPickImageAsPage(matchPhotoAspect) },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                "Add image(s) as page(s)",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Each selected photo becomes a full page",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
            )
        }
    }
    SheetToggleLine("Match photo aspect ratio (Image as page)", matchPhotoAspect, fgColor) {
        matchPhotoAspect = it
    }
    SheetSliderRow(stringResource(R.string.sheet_default_width), "%.0f%% of page".format(td.imageWidthRatio * 100), td.imageWidthRatio, 0.2f..0.95f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(imageWidthRatio = v)) }
    }
    SheetSliderRow(stringResource(R.string.sheet_opacity), "%.0f%%".format(td.imageOpacity * 100), td.imageOpacity, 0.2f..1f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(imageOpacity = v)) }
    }
    SheetToggleLine(stringResource(R.string.sheet_lock_aspect), td.imageLockAspect, fgColor) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(imageLockAspect = v)) }
    }
    SheetToggleLine(stringResource(R.string.sheet_image_frame), td.imageBorder, fgColor) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(imageBorder = v)) }
    }
    Text(
        "Tip: Select multiple photos at once to place them in a neat grid or turn each photo into its own full-resolution page.",
        style = MaterialTheme.typography.labelSmall,
        color = fgColor.copy(alpha = 0.68f),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MindMapCardContent(vm: EditorViewModel) {
    val fgColor = LocalContentColor.current
    val shapes = listOf("pill" to "Pill", "rect" to "Card", "diamond" to "Diamond", "circle" to "Oval")
    Text("NODE SHAPE", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    SheetSegments(shapes.map { it.second }, shapes.indexOfFirst { it.first == vm.mindShape }.coerceAtLeast(0)) { i ->
        vm.mindShape = shapes[i].first
    }
    Text("NODE COLOUR", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MindPalette.forEach { c ->
            Swatch(c, c == vm.mindColor, 20) { vm.recolorMindNode(color = c) }
        }
    }
    SheetToggleLine("Move child branch with node", vm.moveMindSubtree, fgColor) { vm.moveMindSubtree = it }
    Text("LAYOUT", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EditorViewModel.MindLayout.entries.forEach { layout ->
            TextButton(onClick = { vm.autoLayoutMindMap(layout) }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) {
                Text(layout.label, maxLines = 1)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = { vm.exportMindMapOutlineToPage() }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) {
            Text("Outline to page", maxLines = 1)
        }
        TextButton(onClick = { vm.flashcardsFromMindMap() }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) {
            Text("Flashcards", maxLines = 1)
        }
    }
    AppPill(
        selected = true,
        tint = if (com.pronotes.app.ui.LocalNatural.current) com.pronotes.app.ui.NaturalPalette.sunshine else ProButtonPalette.ElectricBlue,
        onClick = { vm.buildMindMapFromNotes() },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        Icon(Icons.Outlined.Hub, contentDescription = null, Modifier.size(16.dp), tint = androidx.compose.material3.LocalContentColor.current)
        Spacer(Modifier.width(6.dp))
        Text("Build concept map from notes", style = MaterialTheme.typography.labelLarge, color = androidx.compose.material3.LocalContentColor.current)
    }
    Text(
        "Tap the canvas to add nodes, drag nodes to arrange, and double-tap a node to edit.",
        style = MaterialTheme.typography.labelSmall,
        color = fgColor.copy(alpha = 0.68f),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShapeCardContent(vm: EditorViewModel) {
    var fillEdit by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val fgColor = LocalContentColor.current
    val store = vm.notebookSettings
    val settings by vm.settingsFlow.collectAsStateWithLifecycle()
    val darkUi = MaterialTheme.colorScheme.background.let { (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.4f }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShapeKind.entries.forEach { k ->
            val sel = vm.shapeKind == k
            Column(
                Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (sel) ProButtonPalette.ElectricBlue.copy(alpha = 0.2f) else fgColor.copy(alpha = 0.08f))
                    .border(if (sel) 1.5.dp else 0.dp, if (sel) ProButtonPalette.ElectricBlue else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable(role = Role.RadioButton, onClickLabel = k.label) { vm.shapeKind = k },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                ShapeGlyph(
                    k,
                    if (sel) ProButtonPalette.ElectricBlue else fgColor,
                    Modifier.size(26.dp),
                    fill = if (vm.shapeFillOn) Color(vm.shapeFillColor) else null,
                )
                Text(k.label, style = MaterialTheme.typography.labelSmall, color = fgColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Text(stringResource(R.string.sheet_colour_set), style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StyleOptions(vm, Tool.SHAPE, vm.shapeStyle, fgColor, darkUi, vertical = false)
    }
    ColorPalettePresetsStrip(vm, Tool.SHAPE, vm.shapeStyle, fgColor, darkUi)
    SheetSliderRow(stringResource(R.string.sheet_thickness), "%.1f pt".format(vm.shapeStyle.size), vm.shapeStyle.size, 0.5f..20f) { v ->
        val sizes = vm.shapeStyle.sizes.map { if (it == vm.shapeStyle.size) v else it }
        vm.updateStyle(Tool.SHAPE, vm.shapeStyle.copy(size = v, sizes = sizes))
    }
    SheetSliderRow(stringResource(R.string.sheet_opacity), "%.0f%%".format(settings.toolDefaults.shapeOpacity * 100), settings.toolDefaults.shapeOpacity, 0.15f..1f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(shapeOpacity = v)) }
    }
    SheetToggleLine("Dashed line", vm.shapeDashed, fgColor) { vm.shapeDashed = it }
    SheetToggleLine("Fill", vm.shapeFillOn, fgColor) { vm.shapeFillOn = it }
    AnimatedVisibility(vm.shapeFillOn) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                listOf(0xFFCDE2FB, 0xFFCAEAC7, 0xFFFAD6D6, 0xFFF9DCA4, 0xFFDFDBFD, 0x661B1F2A).map { it.toInt() }.forEach { c ->
                    Swatch(c, c == vm.shapeFillColor, 20) { vm.shapeFillColor = c }
                }
                AddSwatchButton { fillEdit = true }
            }
            SheetSliderRow(stringResource(R.string.sheet_opacity), "${((vm.shapeFillColor ushr 24) * 100 / 255)}%", (vm.shapeFillColor ushr 24) / 255f, 0.1f..1f) { a ->
                vm.shapeFillColor = (vm.shapeFillColor and 0x00FFFFFF) or ((a * 255).toInt() shl 24)
            }
        }
    }
    if (fillEdit) {
        ColorEditorDialog(vm.shapeFillColor, PenPalette, vm.recentColors(), onDismiss = { fillEdit = false }) { c ->
            vm.shapeFillColor = (c and 0x00FFFFFF) or (vm.shapeFillColor and 0xFF000000.toInt())
            fillEdit = false
        }
    }
}

@Composable
private fun SheetToggleLine(label: String, value: Boolean, fgColor: Color = LocalContentColor.current, onChange: (Boolean) -> Unit) {
    val haptics = com.pronotes.app.ui.rememberProHaptics()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Switch, onClickLabel = label) {
                haptics.tap()
                onChange(!value)
            },
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = fgColor)
        AppToggle(
            checked = value,
            onCheckedChange = {
                haptics.tap()
                onChange(it)
            },
        )
    }
}

@Composable
private fun SheetSliderRow(label: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val haptics = com.pronotes.app.ui.rememberProHaptics()
    var lastDetent by remember(label) { androidx.compose.runtime.mutableIntStateOf(-1) }
    AppSliderRow(
        title = label,
        valueText = value,
        value = v,
        valueRange = range,
        onValueChange = { next ->
            val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
            val bucket = (((next - range.start) / span) * 20f).roundToInt()
            if (lastDetent >= 0 && bucket != lastDetent) {
                haptics.tick()
            }
            lastDetent = bucket
            onChange(next)
        },
    )
}

@Composable
private fun CrayonCardContent(vm: EditorViewModel, darkUi: Boolean, fgColor: Color) {
    val style = vm.crayonStyle
    val store = vm.notebookSettings
    val settings by vm.settingsFlow.collectAsStateWithLifecycle()
    val td = settings.toolDefaults

    StrokePreview(
        Color(style.color).copy(alpha = td.crayonOpacity),
        style.size * 1.45f,
        taper = false,
        darkUi = darkUi,
    )
    Text("CRAYON COLOURS", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.68f))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StyleOptions(vm, Tool.CRAYON, style, fgColor, darkUi, vertical = false)
    }
    ColorPalettePresetsStrip(vm, Tool.CRAYON, style, fgColor, darkUi)
    HorizontalDivider(color = fgColor.copy(alpha = 0.08f))
    SheetSliderRow("WAX TIP SIZE", "%.1f pt".format(style.size), style.size, 4f..40f) { v ->
        val sizes = style.sizes.map { if (it == style.size) v else it }
        vm.updateStyle(Tool.CRAYON, style.copy(size = v, sizes = sizes))
    }
    SheetSliderRow("WAX GRAIN TEXTURE", "${(td.crayonGrain * 100).roundToInt()}%", td.crayonGrain, 0.15f..1.0f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(crayonGrain = v)) }
    }
    SheetSliderRow("WAX OPACITY", "${(td.crayonOpacity * 100).roundToInt()}%", td.crayonOpacity, 0.35f..1.0f) { v ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(crayonOpacity = v)) }
    }
    Text(
        "Textured dry-wax crayon with paper grain modulation. Great for sketching, shading, and diagrams.",
        style = MaterialTheme.typography.labelSmall,
        color = fgColor.copy(alpha = 0.68f),
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ColorPalettePresetsStrip(
    vm: EditorViewModel,
    tool: Tool,
    style: ToolStyle,
    fgColor: Color,
    darkUi: Boolean,
) {
    val settings by vm.settingsFlow.collectAsStateWithLifecycle()
    val presets = remember(settings.customColorPresetsJson) {
        vm.colorPalettePresets()
    }
    var savingDialog by remember { mutableStateOf(false) }
    var menuForId by remember { mutableStateOf<String?>(null) }

    val studioPrism = LocalStudioPrismUi.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "COLOUR PRESETS",
                style = if (studioPrism) {
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = fgColor.copy(alpha = 0.62f),
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { savingDialog = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    if (studioPrism) "+ SAVE" else "+ Save current",
                    style = if (studioPrism) {
                        MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = if (studioPrism) StudioPrism.berry(darkUi) else ProButtonPalette.ElectricBlue,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { preset ->
                val isActive = style.colors == preset.colors
                val cardShape = RoundedCornerShape(if (studioPrism) 18.dp else 12.dp)
                val cardBg = when {
                    studioPrism && isActive -> StudioPrism.sculpturalFabContainer(darkUi)
                    studioPrism && darkUi -> Color(0xFF1A1D2E)
                    studioPrism -> Color(0xFFF5F4FA)
                    isActive -> ProButtonPalette.ElectricBlue.copy(alpha = if (darkUi) 0.22f else 0.12f)
                    darkUi -> Color(0xFF232326)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                }
                val cardBorder = when {
                    studioPrism && isActive -> StudioPrism.sculpturalFabBorder(darkUi)
                    studioPrism -> fgColor.copy(alpha = 0.11f)
                    isActive -> ProButtonPalette.ElectricBlue
                    else -> fgColor.copy(alpha = 0.14f)
                }
                val labelColor = if (studioPrism && isActive) StudioPrism.sculpturalFabContent(darkUi) else fgColor
                Box {
                    Column(
                        modifier = Modifier
                            .clip(cardShape)
                            .background(cardBg)
                            .border(if (isActive) 1.4.dp else 0.9.dp, cardBorder, cardShape)
                            .combinedClickable(
                                onClick = { vm.applyColorPalettePreset(tool, preset) },
                                onLongClick = if (!preset.builtIn) ({ menuForId = preset.id }) else null,
                            )
                            .padding(horizontal = if (studioPrism) 12.dp else 10.dp, vertical = if (studioPrism) 9.dp else 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            preset.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            preset.colors.take(6).forEach { col ->
                                Box(
                                    Modifier
                                        .size(if (studioPrism) 12.dp else 11.dp)
                                        .clip(CircleShape)
                                        .background(Color(col))
                                        .border(0.7.dp, Color.Black.copy(alpha = 0.22f), CircleShape),
                                )
                            }
                        }
                    }
                    if (!preset.builtIn) {
                        AppContextMenu(
                            expanded = menuForId == preset.id,
                            onDismissRequest = { menuForId = null },
                            items = listOf(
                                AppMenuItem("Delete preset", destructive = true) {
                                    vm.deleteColorPalettePreset(preset.id)
                                },
                            ),
                        )
                    }
                }
            }
        }
    }

    if (savingDialog) {
        var name by remember { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { savingDialog = false },
            title = { Text("Save colour preset") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(28) },
                    label = { Text("Preset name") },
                    placeholder = { Text("e.g. Biology, Pastel Ink") },
                    singleLine = true,
                    shape = CircleShape,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveCurrentColorPalettePreset(tool, name)
                    savingDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { savingDialog = false }) { Text("Cancel") }
            },
        )
    }
}

internal enum class FontGalleryCategory(val label: String) {
    ALL("All"),
    HANDWRITING("Handwriting"),
    SERIF("Serif"),
    SANS_MONO("Sans & Mono"),
}

internal fun TextFont.galleryCategory(): FontGalleryCategory = when (this) {
    TextFont.CURSIVE, TextFont.HAND, TextFont.MEDIUM_SCRIPT, TextFont.SCRIPT -> FontGalleryCategory.HANDWRITING
    TextFont.SERIF, TextFont.SERIF_BOLD, TextFont.BOOK, TextFont.TYPEWRITER -> FontGalleryCategory.SERIF
    TextFont.SANS, TextFont.ROUNDED, TextFont.LIGHT, TextFont.FINE,
    TextFont.HUMANIST, TextFont.CONDENSED, TextFont.NARROW_ITALIC, TextFont.MONO -> FontGalleryCategory.SANS_MONO
}

private val QuickHandwritingFontImports = listOf(
    "Caveat" to "https://fonts.google.com/specimen/Caveat",
    "Patrick Hand" to "https://fonts.google.com/specimen/Patrick+Hand",
    "Kalam" to "https://fonts.google.com/specimen/Kalam",
    "Indie Flower" to "https://fonts.google.com/specimen/Indie+Flower",
    "Playfair" to "https://fonts.google.com/specimen/Playfair+Display",
)

private val FontSpecimenPresets = listOf(
    "Sentence" to "The quick brown fox jumps over 123",
    "Notes" to "Lecture 04 · Key Takeaways & Summary",
    "Math" to "E = mc²   ∑ f(x) dx = 42.8",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HandwritingFontGallery(
    title: String = "Handwriting & Text Font",
    selectedFont: TextFont,
    selectedCustomPath: String,
    fgColor: Color,
    onSelectFont: (TextFont) -> Unit,
    onSelectCustomPath: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fonts by remember { mutableStateOf(CustomFontRegistry.listFonts(context)) }
    var status by remember { mutableStateOf<String?>(null) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var activeCategory by remember { mutableStateOf(FontGalleryCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var previewText by remember { mutableStateOf(FontSpecimenPresets.first().second) }
    var editingSample by remember { mutableStateOf(false) }
    var previewBold by remember { mutableStateOf(false) }
    var previewItalic by remember { mutableStateOf(false) }
    var importingQuickName by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val imported = CustomFontRegistry.importFont(context, uri)
            if (imported != null) {
                fonts = CustomFontRegistry.listFonts(context)
                onSelectCustomPath(imported.path)
                status = "Imported ${imported.displayName}"
            } else {
                status = "Could not read font file (.ttf / .otf)"
            }
        }
    }

    val activeCustom = remember(selectedCustomPath, fonts) {
        if (selectedCustomPath.isBlank()) null else fonts.firstOrNull { it.path == selectedCustomPath }
    }
    val activeTypefaceFamily = remember(selectedFont, selectedCustomPath) {
        val tf = if (selectedCustomPath.isNotBlank()) CustomFontRegistry.loadTypeface(selectedCustomPath) else null
        FontFamily(tf ?: selectedFont.typeface)
    }
    val activeLabel = activeCustom?.displayName ?: selectedFont.label
    val activeBadge = if (activeCustom != null) "Imported" else selectedFont.galleryCategory().label

    val queryLower = searchQuery.trim().lowercase()
    val filteredCustom = remember(fonts, queryLower) {
        if (queryLower.isEmpty()) fonts else fonts.filter { it.displayName.lowercase().contains(queryLower) }
    }
    val filteredBuiltIn = remember(activeCategory, queryLower) {
        val base = if (activeCategory == FontGalleryCategory.ALL) TextFont.entries
        else TextFont.entries.filter { it.galleryCategory() == activeCategory }
        if (queryLower.isEmpty()) base else base.filter {
            it.label.lowercase().contains(queryLower) || it.galleryCategory().label.lowercase().contains(queryLower)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header row with title + Link / File import actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                modifier = Modifier.weight(1f),
            )
            AppPill(
                selected = false,
                tint = ProButtonPalette.Violet,
                onClick = { showLinkDialog = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Link", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            }
            AppPill(
                selected = false,
                tint = ProButtonPalette.ElectricBlue,
                onClick = {
                    importLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*"))
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("File", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            }
        }

        // Upgraded Interactive Live Specimen Stage
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ProButtonPalette.ElectricBlue.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, ProButtonPalette.ElectricBlue.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            activeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ProButtonPalette.ElectricBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            activeBadge.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            letterSpacing = 0.7.sp,
                            color = fgColor.copy(alpha = 0.58f),
                        )
                    }
                    // Interactive Bold / Italic / Custom Sample preview controls
                    Surface(
                        onClick = { previewBold = !previewBold },
                        shape = RoundedCornerShape(8.dp),
                        color = if (previewBold) ProButtonPalette.ElectricBlue else fgColor.copy(alpha = 0.08f),
                    ) {
                        Text(
                            "B",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (previewBold) Color.White else fgColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        onClick = { previewItalic = !previewItalic },
                        shape = RoundedCornerShape(8.dp),
                        color = if (previewItalic) ProButtonPalette.Violet else fgColor.copy(alpha = 0.08f),
                    ) {
                        Text(
                            "I",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (previewItalic) Color.White else fgColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        onClick = { editingSample = !editingSample },
                        shape = RoundedCornerShape(8.dp),
                        color = if (editingSample) ProButtonPalette.Emerald else fgColor.copy(alpha = 0.08f),
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Edit preview text",
                            tint = if (editingSample) Color.White else fgColor.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp).size(15.dp),
                        )
                    }
                }

                // Live specimen text rendered in the active typeface
                Text(
                    previewText.ifBlank { FontSpecimenPresets.first().second },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = activeTypefaceFamily,
                        fontSize = 21.sp,
                        lineHeight = 27.sp,
                        fontWeight = if (previewBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (previewItalic) androidx.compose.ui.text.font.FontStyle.Italic
                        else androidx.compose.ui.text.font.FontStyle.Normal,
                    ),
                    color = fgColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (editingSample) {
                    OutlinedTextField(
                        value = previewText,
                        onValueChange = { previewText = it.take(80) },
                        singleLine = true,
                        placeholder = { Text("Type custom preview text…") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Quick sample phrase selector pills
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FontSpecimenPresets.forEach { (presetLabel, phrase) ->
                        val activePhrase = previewText == phrase
                        Surface(
                            onClick = { previewText = phrase; editingSample = false },
                            shape = CircleShape,
                            color = if (activePhrase) ProButtonPalette.ElectricBlue.copy(alpha = 0.20f) else fgColor.copy(alpha = 0.06f),
                            border = BorderStroke(
                                0.8.dp,
                                if (activePhrase) ProButtonPalette.ElectricBlue.copy(alpha = 0.55f) else fgColor.copy(alpha = 0.12f),
                            ),
                        ) {
                            Text(
                                presetLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (activePhrase) FontWeight.Bold else FontWeight.Medium,
                                color = if (activePhrase) ProButtonPalette.ElectricBlue else fgColor.copy(alpha = 0.78f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Instant Search Bar for built-in & custom fonts
        androidx.compose.foundation.text.BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = fgColor),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(ProButtonPalette.ElectricBlue),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(fgColor.copy(alpha = 0.06f))
                        .border(0.8.dp, fgColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.TextFields,
                        contentDescription = null,
                        tint = fgColor.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp),
                    )
                    Box(Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                "Search fonts…",
                                style = MaterialTheme.typography.bodySmall,
                                color = fgColor.copy(alpha = 0.52f),
                            )
                        }
                        inner()
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(fgColor.copy(alpha = 0.12f))
                                .clickable { searchQuery = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = fgColor, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            },
        )

        val fontStackingOn = LocalScrollStacking.current && !LocalReduceEffects.current
        val fontDensity = LocalDensity.current
        val quickRowState = rememberLazyListState()
        val customRowState = rememberLazyListState()
        val builtInRowState = rememberLazyListState()
        val hStartPx = with(fontDensity) { 2.dp.toPx() }
        val hEndPx = with(fontDensity) { 8.dp.toPx() }
        val hPillGapPx = with(fontDensity) { 6.dp.toPx() }
        val hCardGapPx = with(fontDensity) { 10.dp.toPx() }
        val hPeekPx = with(fontDensity) { 8.dp.toPx() }

        // 1-tap popular Google Handwriting fonts quick-install horizontal stacked deck
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                "ONE-TAP GOOGLE HANDWRITING FONTS",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
                color = fgColor.copy(alpha = 0.62f),
            )
            LazyRow(
                state = quickRowState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(QuickHandwritingFontImports, key = { it.first }) { (fontName, fontUrl) ->
                    val alreadyInstalled = fonts.any { it.displayName.contains(fontName, ignoreCase = true) }
                    val busy = importingQuickName == fontName
                    val pillSrc = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            if (importingQuickName != null) return@Surface
                            val existing = fonts.firstOrNull { it.displayName.contains(fontName, ignoreCase = true) }
                            if (existing != null) {
                                onSelectCustomPath(existing.path)
                                status = "Selected ${existing.displayName}"
                            } else {
                                importingQuickName = fontName
                                status = "Downloading $fontName…"
                                scope.launch {
                                    val res = CustomFontRegistry.importFontFromUrl(context, fontUrl)
                                    importingQuickName = null
                                    res.onSuccess { imported ->
                                        fonts = CustomFontRegistry.listFonts(context)
                                        onSelectCustomPath(imported.path)
                                        status = "Installed ${imported.displayName}"
                                    }.onFailure { err ->
                                        status = err.message ?: "Could not download $fontName"
                                    }
                                }
                            }
                        },
                        interactionSource = pillSrc,
                        shape = CircleShape,
                        color = if (alreadyInstalled) ProButtonPalette.Emerald.copy(alpha = 0.14f) else ProButtonPalette.Violet.copy(alpha = 0.12f),
                        border = BorderStroke(
                            0.9.dp,
                            if (alreadyInstalled) ProButtonPalette.Emerald.copy(alpha = 0.45f) else ProButtonPalette.Violet.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .horizontalLazyStackCard(
                                listState = quickRowState,
                                itemKey = fontName,
                                enabled = fontStackingOn,
                                startAnchorPx = hStartPx,
                                endInsetPx = hEndPx,
                                itemGapPx = hPillGapPx,
                                peekStepPx = hPeekPx * 0.7f,
                            )
                            .tactilePressScale(pillSrc, pressedScale = 0.95f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                when {
                                    busy -> "Installing $fontName…"
                                    alreadyInstalled -> "✓ $fontName"
                                    else -> "+ $fontName"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (alreadyInstalled) ProButtonPalette.Emerald else ProButtonPalette.Violet,
                            )
                        }
                    }
                }
            }
        }

        // Custom imported fonts horizontal stacked specimen deck
        if (filteredCustom.isNotEmpty()) {
            Text(
                "YOUR IMPORTED FONTS (${filteredCustom.size})",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
                color = fgColor.copy(alpha = 0.65f),
            )
            LazyRow(
                state = customRowState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 10.dp),
            ) {
                items(filteredCustom, key = { it.path }) { entry ->
                    val selected = selectedCustomPath == entry.path
                    val cfFamily = remember(entry.path) {
                        CustomFontRegistry.loadTypeface(entry.path)?.let { FontFamily(it) } ?: FontFamily.SansSerif
                    }
                    val cardSrc = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { onSelectCustomPath(entry.path) },
                        interactionSource = cardSrc,
                        shape = RoundedCornerShape(15.dp),
                        color = if (selected) ProButtonPalette.Violet.copy(alpha = 0.16f) else fgColor.copy(alpha = 0.05f),
                        border = BorderStroke(
                            if (selected) 1.6.dp else 0.8.dp,
                            if (selected) ProButtonPalette.Violet else fgColor.copy(alpha = 0.12f),
                        ),
                        modifier = Modifier
                            .width(142.dp)
                            .horizontalLazyStackCard(
                                listState = customRowState,
                                itemKey = entry.path,
                                enabled = fontStackingOn,
                                startAnchorPx = hStartPx,
                                endInsetPx = hEndPx,
                                itemGapPx = hCardGapPx,
                                peekStepPx = hPeekPx,
                            )
                            .tactilePressScale(cardSrc, pressedScale = 0.96f),
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 11.dp, end = 8.dp, top = 8.dp, bottom = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "Aa",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = cfFamily,
                                        fontSize = 22.sp,
                                    ),
                                    color = if (selected) ProButtonPalette.Violet else fgColor,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(fgColor.copy(alpha = 0.06f))
                                        .clickable {
                                            CustomFontRegistry.deleteFont(entry.path)
                                            if (selectedCustomPath == entry.path) onSelectCustomPath("")
                                            fonts = CustomFontRegistry.listFonts(context)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove font", tint = fgColor.copy(alpha = 0.6f), modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                entry.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) ProButtonPalette.Violet else fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Category filter tabs for built-in styles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FontGalleryCategory.entries.forEach { cat ->
                AppChip(
                    selected = activeCategory == cat,
                    onClick = { activeCategory = cat },
                    label = cat.label,
                    tint = ProButtonPalette.ElectricBlue,
                )
            }
        }

        // Horizontal stacked specimen deck with large "Aa" glyph rendered in each font's real typeface
        if (filteredBuiltIn.isEmpty()) {
            Text(
                "No fonts match \"$searchQuery\"",
                style = MaterialTheme.typography.bodySmall,
                color = fgColor.copy(alpha = 0.62f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            LazyRow(
                state = builtInRowState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 10.dp),
            ) {
                items(filteredBuiltIn, key = { it.name }) { font ->
                    val selected = selectedCustomPath.isBlank() && selectedFont == font
                    val family = remember(font) { FontFamily(font.typeface) }
                    val cardSrc = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { onSelectFont(font) },
                        interactionSource = cardSrc,
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ProButtonPalette.ElectricBlue.copy(alpha = 0.15f) else fgColor.copy(alpha = 0.05f),
                        border = BorderStroke(
                            if (selected) 1.6.dp else 0.8.dp,
                            if (selected) ProButtonPalette.ElectricBlue else fgColor.copy(alpha = 0.12f),
                        ),
                        modifier = Modifier
                            .width(146.dp)
                            .horizontalLazyStackCard(
                                listState = builtInRowState,
                                itemKey = font.name,
                                enabled = fontStackingOn,
                                startAnchorPx = hStartPx,
                                endInsetPx = hEndPx,
                                itemGapPx = hCardGapPx,
                                peekStepPx = hPeekPx,
                            )
                            .tactilePressScale(cardSrc, pressedScale = 0.96f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "Aa",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = family,
                                        fontSize = 24.sp,
                                    ),
                                    color = if (selected) ProButtonPalette.ElectricBlue else fgColor,
                                )
                                if (selected) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = ProButtonPalette.ElectricBlue,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                font.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = family),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) ProButtonPalette.ElectricBlue else fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                font.galleryCategory().label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = fgColor.copy(alpha = 0.54f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        status?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = ProButtonPalette.Emerald)
        }
    }
    if (showLinkDialog) {
        ImportFontFromLinkDialog(
            onDismiss = { showLinkDialog = false },
            onImported = { imported ->
                showLinkDialog = false
                fonts = CustomFontRegistry.listFonts(context)
                onSelectCustomPath(imported.path)
                status = "Imported ${imported.displayName}"
            },
        )
    }
}

/** Spacious visual Font Studio modal usable directly from the Editor's inline Text box & toolbars. */
@Composable
fun EditorFontStudioDialog(
    selectedFont: TextFont,
    selectedCustomPath: String,
    onSelectFont: (TextFont) -> Unit,
    onSelectCustomPath: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Font Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Preview, search, or import handwriting & text typefaces",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                HandwritingFontGallery(
                    title = "Typeface",
                    selectedFont = selectedFont,
                    selectedCustomPath = selectedCustomPath,
                    fgColor = MaterialTheme.colorScheme.onSurface,
                    onSelectFont = { font ->
                        onSelectFont(font)
                    },
                    onSelectCustomPath = { path ->
                        onSelectCustomPath(path)
                    },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProButtonPalette.ElectricBlue,
                    contentColor = Color.White,
                ),
            ) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun CustomHandwritingFontPicker(
    selectedPath: String,
    fgColor: Color,
    selectedFont: TextFont = TextFont.CURSIVE,
    onSelectFont: ((TextFont) -> Unit)? = null,
    onSelect: (String) -> Unit,
) {
    HandwritingFontGallery(
        title = "Handwriting & Text Font",
        selectedFont = selectedFont,
        selectedCustomPath = selectedPath,
        fgColor = fgColor,
        onSelectFont = { font ->
            onSelectFont?.invoke(font)
            onSelect("")
        },
        onSelectCustomPath = onSelect,
    )
}

private val PopularGoogleFontLinks = listOf(
    "Caveat" to "https://fonts.google.com/specimen/Caveat",
    "Patrick Hand" to "https://fonts.google.com/specimen/Patrick+Hand",
    "Kalam" to "https://fonts.google.com/specimen/Kalam",
    "Playfair Display" to "https://fonts.google.com/specimen/Playfair+Display",
    "JetBrains Mono" to "https://fonts.google.com/specimen/JetBrains+Mono",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportFontFromLinkDialog(
    onDismiss: () -> Unit,
    onImported: (CustomFontRegistry.InstalledFont) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun submit(targetUrl: String) {
        if (loading) return
        val clean = targetUrl.trim()
        if (clean.isBlank()) {
            errorMsg = "Paste a direct .ttf/.otf or Google Fonts link"
            return
        }
        loading = true
        errorMsg = null
        scope.launch {
            val res = CustomFontRegistry.importFontFromUrl(context, clean)
            loading = false
            res.onSuccess { onImported(it) }
                .onFailure { err -> errorMsg = err.message ?: "Could not download font from link" }
        }
    }

    AppDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Import Font from Link", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Paste a direct .ttf/.otf HTTPS link or any Google Fonts page URL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; errorMsg = null },
                    singleLine = true,
                    enabled = !loading,
                    label = { Text("Font URL (HTTPS)") },
                    placeholder = { Text("https://fonts.google.com/specimen/Caveat") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "QUICK GOOGLE FONTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PopularGoogleFontLinks.forEach { (label, sampleUrl) ->
                            AppChip(
                                selected = url.trim() == sampleUrl,
                                onClick = { if (!loading) { url = sampleUrl; errorMsg = null } },
                                label = label,
                                tint = ProButtonPalette.Violet,
                            )
                        }
                    }
                }
                if (loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = ProButtonPalette.ElectricBlue,
                        )
                        Text(
                            "Downloading & verifying font…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                errorMsg?.let { msg ->
                    Text(
                        msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !loading && url.isNotBlank(),
                onClick = { submit(url) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProButtonPalette.ElectricBlue,
                    contentColor = Color.White,
                ),
            ) {
                Text(if (loading) "Importing…" else "Import Font", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(enabled = !loading, onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AutoTextCardContent(vm: EditorViewModel, fgColor: Color) {
    val store = vm.notebookSettings
    val settings by vm.settingsFlow.collectAsStateWithLifecycle()
    val td = settings.toolDefaults
    Text(
        "Write naturally — pauses automatically convert your handwriting into editable text with spell check and dynamic bold.",
        style = MaterialTheme.typography.bodySmall,
        color = fgColor.copy(alpha = 0.78f),
    )
    SheetToggleLine("Align converted text to paper lines", td.alignHandwriting, fgColor) { enabled ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(alignHandwriting = enabled)) }
    }
    SheetToggleLine("Dynamic bold (auto-bold large writing)", td.dynamicBoldHandwriting, fgColor) { enabled ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(dynamicBoldHandwriting = enabled)) }
    }
    SheetToggleLine("Auto spell check", td.autoSpellCheck, fgColor) { enabled ->
        store.update { it.copy(toolDefaults = it.toolDefaults.copy(autoSpellCheck = enabled)) }
    }
    Text("Recognition language", style = MaterialTheme.typography.titleSmall, color = fgColor)
    var showAutoLangPicker by remember { mutableStateOf(false) }
    val activeAutoLang = remember(td.handwritingLanguage) {
        HandwritingRecognizer.findLanguage(td.handwritingLanguage)
    }
    val quickAutoLangs = remember(activeAutoLang.tag) {
        val base = HandwritingRecognizer.quickLanguages
        if (base.any { it.tag.equals(activeAutoLang.tag, ignoreCase = true) }) base else listOf(activeAutoLang) + base.take(9)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        quickAutoLangs.forEach { lang ->
            AppChip(
                selected = activeAutoLang.tag.equals(lang.tag, ignoreCase = true),
                onClick = { store.update { it.copy(toolDefaults = it.toolDefaults.copy(handwritingLanguage = lang.tag)) } },
                label = lang.nativeName,
                tint = ProButtonPalette.ElectricBlue,
            )
        }
        AppChip(
            selected = false,
            onClick = { showAutoLangPicker = true },
            label = "All ${HandwritingRecognizer.supportedLanguages.size}+ languages…",
            tint = ProButtonPalette.Violet,
        )
    }
    if (showAutoLangPicker) {
        com.pronotes.app.ui.HandwritingLanguagePickerDialog(
            selectedTag = td.handwritingLanguage,
            onDismiss = { showAutoLangPicker = false },
            onSelect = { lang ->
                store.update { it.copy(toolDefaults = it.toolDefaults.copy(handwritingLanguage = lang.tag)) }
                showAutoLangPicker = false
            },
        )
    }
    val activeConvertedFont = remember(td.autoScript) {
        TextFont.entries.find { it.name == td.autoScript } ?: TextFont.CURSIVE
    }
    HandwritingFontGallery(
        title = "Converted text font",
        selectedFont = activeConvertedFont,
        selectedCustomPath = td.customHandwritingFontPath,
        fgColor = fgColor,
        onSelectFont = { font ->
            store.update { it.copy(toolDefaults = it.toolDefaults.copy(autoScript = font.name, customHandwritingFontPath = "")) }
        },
        onSelectCustomPath = { path ->
            store.update { it.copy(toolDefaults = it.toolDefaults.copy(customHandwritingFontPath = path)) }
        },
    )
}
