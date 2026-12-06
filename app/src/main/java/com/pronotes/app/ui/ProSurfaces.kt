package com.pronotes.app.ui

import kotlinx.coroutines.launch

import android.os.Build
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean Material 3 surface roles used across Pro Notes (borderless/hairline tonal architecture).
 */
enum class SurfaceRole {
    Chrome,
    Frost,
    Control,
    Capsule,
    Popover,
    Sheet,
}

@Composable
fun appCardShape(offsetDp: Float = 0f): RoundedCornerShape {
    val expressive = LocalMaterial3Expressive.current
    val base = LocalCornerRoundness.current.value + (if (expressive) 6f else 0f)
    val radius = (base + offsetDp).coerceIn(8f, 34f)
    return RoundedCornerShape(radius.dp)
}

@Composable
fun appPillShape(): Shape {
    val expressive = LocalMaterial3Expressive.current
    if (expressive) return CircleShape
    val base = LocalCornerRoundness.current.value
    val radius = if (base <= 12f) (base * 1.15f).coerceAtMost(14f) else 999f
    return RoundedCornerShape(radius.dp)
}

@Composable
fun appContentBottomPadding(extra: Dp = 16.dp): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return 96.dp + navBottom + extra
}

@androidx.annotation.RequiresApi(31)
private object Api31BlurHelper {
    fun createBlur(radiusPx: Float): androidx.compose.ui.graphics.RenderEffect =
        android.graphics.RenderEffect.createBlurEffect(
            radiusPx,
            radiusPx,
            android.graphics.Shader.TileMode.CLAMP,
        ).asComposeRenderEffect()
}

/** Applies native Android 12+ blur when active and Classic appearance is off. */
@Composable
fun Modifier.appBackdropBlur(enabled: Boolean, radiusDp: Dp = 14.dp): Modifier {
    val classic = LocalClassicAppearance.current
    if (!enabled || !LocalLiveBlur.current || classic || LocalReduceEffects.current || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    val radiusPx = with(LocalDensity.current) { radiusDp.toPx() }.coerceAtLeast(1f)
    val blur = remember(radiusPx) { Api31BlurHelper.createBlur(radiusPx) }
    return graphicsLayer { renderEffect = blur }
}

private fun readableSurfaceText(background: Color, preferred: Color): Color {
    if (contrastRatio(background, preferred) >= 4.5f) return preferred
    return if (contrastRatio(background, Color.White) >= contrastRatio(background, Color.Black)) Color.White else Color.Black
}

private fun resolveSurfaceColors(
    role: SurfaceRole,
    scheme: androidx.compose.material3.ColorScheme,
    classicAppearance: Boolean,
    studioPrism: Boolean,
    containerColor: Color?,
    contentColor: Color?,
): Pair<Color, Color> {
    val dark = scheme.background.luminance() < 0.5f
    val base = containerColor ?: when (role) {
        SurfaceRole.Chrome, SurfaceRole.Popover ->
            if (studioPrism) (if (dark) Color(0xFF151926) else Color(0xFFFFFFFF)) else scheme.surfaceContainerHigh
        SurfaceRole.Frost, SurfaceRole.Sheet -> scheme.surface
        SurfaceRole.Control, SurfaceRole.Capsule ->
            if (studioPrism) (if (dark) Color(0xFF1C2133) else Color(0xFFEEF2FA)) else scheme.surfaceVariant
    }
    val bg = when {
        classicAppearance -> base.copy(alpha = 1f)
        studioPrism && (role == SurfaceRole.Chrome || role == SurfaceRole.Popover || role == SurfaceRole.Sheet) -> {
            val a = if (dark) 0.88f else 0.92f
            if (base.alpha > a) base.copy(alpha = a) else base
        }
        role == SurfaceRole.Chrome || role == SurfaceRole.Popover -> {
            val a = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.88f else 0.95f
            if (base.alpha > a) base.copy(alpha = a) else base
        }
        else -> base
    }
    val fg = contentColor ?: readableSurfaceText(bg, scheme.onSurface)
    return bg to fg
}

/**
 * Primary surface wrapper with crisp tonal layering and configurable shadow/blur policies.
 */
@Composable
fun AppSurface(
    modifier: Modifier = Modifier,
    role: SurfaceRole = SurfaceRole.Frost,
    shape: Shape = appCardShape(),
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    shadowElevation: Dp = 0.dp,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val classic = LocalClassicAppearance.current
    val reduceEffects = LocalReduceEffects.current
    val expressive = LocalMaterial3Expressive.current
    val studioPrism = LocalStudioPrismUi.current
    val dark = scheme.background.luminance() < 0.5f
    val (bg, fg) = resolveSurfaceColors(role, scheme, classic, studioPrism, containerColor, contentColor)

    val baseElevation = if (shadowElevation > 0.dp) shadowElevation else when (role) {
        SurfaceRole.Popover -> if (expressive) 14.dp else 12.dp
        SurfaceRole.Sheet -> if (expressive) 10.dp else 8.dp
        SurfaceRole.Chrome -> if (expressive) 6.dp else 4.dp
        SurfaceRole.Capsule, SurfaceRole.Control -> if (studioPrism) 0.dp else if (expressive) 3.dp else 2.dp
        else -> 0.dp
    }
    val effectiveElevation = if (reduceEffects) 0.dp else baseElevation
    val resolvedBorderColor = when {
        borderColor != null -> borderColor
        studioPrism && (role == SurfaceRole.Control || role == SurfaceRole.Capsule) ->
            scheme.outlineVariant.copy(alpha = if (dark) 0.65f else 0.78f)
        expressive && (role == SurfaceRole.Chrome || role == SurfaceRole.Popover || role == SurfaceRole.Sheet) ->
            scheme.primary.copy(alpha = 0.24f)
        role == SurfaceRole.Chrome || role == SurfaceRole.Popover || role == SurfaceRole.Sheet ->
            scheme.outlineVariant.copy(alpha = 0.72f)
        else -> null
    }
    val stroke = when {
        studioPrism && borderColor == null && !reduceEffects &&
            (role == SurfaceRole.Chrome || role == SurfaceRole.Popover || role == SurfaceRole.Sheet) ->
            BorderStroke(1.dp, StudioPrism.energyBorderBrush(dark, alpha = if (dark) 0.34f else 0.26f))
        else -> resolvedBorderColor?.let { BorderStroke(if (expressive || studioPrism) 1.dp else 0.85.dp, it) }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressModifier = if (onClick != null) {
        Modifier.tactilePressScale(interactionSource, enabled = enabled, pressedScale = if (studioPrism) 0.96f else if (expressive) 0.94f else 0.965f)
    } else Modifier
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = Role.Button,
            onClick = onClick,
        )
    } else Modifier

    Surface(
        modifier = modifier
            .then(pressModifier)
            .then(if (effectiveElevation > 0.dp) Modifier.shadow(effectiveElevation, shape, clip = false) else Modifier)
            .clip(shape)
            .then(clickModifier),
        shape = shape,
        color = bg,
        contentColor = fg,
        border = stroke,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Box(Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = appCardShape(),
    hero: Boolean = false,
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val reduceEffects = LocalReduceEffects.current
    val expressive = LocalMaterial3Expressive.current
    val studioPrism = LocalStudioPrismUi.current
    val minimalMono = LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val resolvedShape = when {
        studioPrism && shape == appCardShape() -> RoundedCornerShape(26.dp)
        expressive && shape == appCardShape() -> RoundedCornerShape(28.dp)
        else -> shape
    }
    val bg = containerColor ?: when {
        minimalMono && hero -> Color(0xFF141418)
        minimalMono -> scheme.surfaceContainerLow
        studioPrism && hero -> lerp(scheme.surface, StudioPrism.berry(dark), if (dark) 0.14f else 0.06f)
        studioPrism -> scheme.surface.copy(alpha = if (dark) 0.92f else 0.98f)
        expressive && hero -> lerp(scheme.primaryContainer, scheme.tertiaryContainer, 0.35f)
        expressive -> lerp(scheme.surfaceContainerHigh, scheme.primaryContainer, 0.22f)
        hero -> scheme.surfaceContainerHigh
        else -> scheme.surface
    }
    val fg = readableSurfaceText(bg, scheme.onSurface)

    val interactionSource = remember { MutableInteractionSource() }
    val cardMod = modifier
        .then(if (onClick != null) Modifier.tactilePressScale(interactionSource, pressedScale = if (expressive) 0.94f else 0.975f) else Modifier)
        .then(if (!reduceEffects) Modifier.shadow(if (hero) 6.dp else if (expressive || studioPrism) 4.dp else 1.dp, resolvedShape, clip = false) else Modifier)
        .clip(resolvedShape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
            } else Modifier,
        )

    Surface(
        modifier = cardMod,
        shape = resolvedShape,
        color = bg,
        contentColor = fg,
        border = when {
            studioPrism && hero -> BorderStroke(1.25.dp, StudioPrism.spectralBorderBrush(dark, alpha = if (dark) 0.50f else 0.38f))
            studioPrism -> BorderStroke(1.1.dp, StudioPrism.spectralBorderBrush(dark, alpha = if (dark) 0.28f else 0.20f))
            else -> BorderStroke(
                if (expressive) 1.5.dp else 1.dp,
                when {
                    minimalMono && hero -> scheme.primary.copy(alpha = 0.42f)
                    minimalMono -> scheme.outlineVariant
                    expressive -> scheme.primary.copy(alpha = if (hero) 0.48f else 0.24f)
                    else -> scheme.outlineVariant
                },
            )
        },
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun AppDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = appCardShape(2f),
    content: @Composable BoxScope.() -> Unit,
) {
    val reduceEffects = LocalReduceEffects.current
    val studioPrism = LocalStudioPrismUi.current
    val resolvedShape = if (studioPrism) RoundedCornerShape(30.dp) else shape
    AppSurface(
        modifier = modifier,
        role = SurfaceRole.Popover,
        shape = resolvedShape,
        shadowElevation = if (reduceEffects) 0.dp else if (studioPrism) 22.dp else 18.dp,
        borderColor = if (studioPrism) null else MaterialTheme.colorScheme.onSurface.copy(alpha = if (reduceEffects) 0.18f else 0.08f),
        content = content,
    )
}

/**
 * Requests the highest supported display refresh rate (120Hz/144Hz) on Compose Dialog windows,
 * which otherwise default to 60Hz on LTPO/Samsung/Pixel panels.
 */
@Composable
fun ForceHighRefreshDialogWindow() {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window ?: return@SideEffect
        val disp = DisplayRefreshController.displayOf(view)
        val pref = com.pronotes.app.data.SettingsStore.get(view.context).settings.value.screenRefreshRate
        DisplayRefreshController.applyToWindow(window, disp, pref)
    }
}

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val perfMode = LocalPerformanceMode.current
    val motionStyle = LocalMotionStyle.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val enterProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    var dismissing by remember { mutableStateOf(false) }

    // Capture the tap coordinates at open time so the dialog springs out of & returns back into the trigger.
    val anchorSnapshot = remember {
        val tap = WindowAnchorTracker.lastTapWindow
        val win = WindowAnchorTracker.windowSize
        if (tap != null && win.width > 0 && win.height > 0) {
            val px = (tap.x / win.width.toFloat()).coerceIn(0.08f, 0.92f)
            val py = (tap.y / win.height.toFloat()).coerceIn(0.08f, 0.92f)
            val dx = tap.x - win.width * 0.5f
            val dy = tap.y - win.height * 0.5f
            Triple(TransformOrigin(px, py), dx, dy)
        } else {
            Triple(TransformOrigin.Center, 0f, 36f)
        }
    }

    fun dismissAnimated() {
        if (dismissing) return
        dismissing = true
        scope.launch {
            enterProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) 80 else 155,
                    easing = androidx.compose.animation.core.FastOutLinearInEasing,
                ),
            )
            onDismissRequest()
        }
    }

    Dialog(
        onDismissRequest = ::dismissAnimated,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ForceHighRefreshDialogWindow()
        LaunchedEffect(reduceMotion) {
            if (reduceMotion) enterProgress.animateTo(1f, tween(95, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            else enterProgress.animateTo(1f, ProMotion.sheetSpring(false, perfMode, motionStyle))
        }
        CompositionLocalProvider(LocalInDialogWindow provides true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = enterProgress.value.coerceIn(0f, 1f) },
            ) {
                LiveDialogBackdrop()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = ::dismissAnimated,
                    )
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppDialogSurface(
                    modifier = modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = enterProgress.value.coerceIn(0f, 1.04f)
                            if (reduceMotion) {
                                alpha = p.coerceIn(0f, 1f)
                                scaleX = 1f
                                scaleY = 1f
                                translationX = 0f
                                translationY = 0f
                            } else {
                                alpha = (p / 0.72f).coerceIn(0f, 1f)
                                val s = 0.28f + 0.72f * p
                                scaleX = s
                                scaleY = s
                                transformOrigin = anchorSnapshot.first
                                translationX = (1f - p) * anchorSnapshot.second * 0.34f
                                translationY = (1f - p) * anchorSnapshot.third * 0.34f
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    val studioPrismDialog = LocalStudioPrismUi.current
                    val dialogDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
                    Column(
                        modifier = Modifier.padding(horizontal = if (studioPrismDialog) 24.dp else 22.dp, vertical = if (studioPrismDialog) 22.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (studioPrismDialog) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .width(42.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(StudioPrism.spectralBorderBrush(dialogDark, alpha = 0.88f)),
                            )
                        }
                        if (title != null) {
                            CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                            ) {
                                if (studioPrismDialog) {
                                    androidx.compose.material3.ProvideTextStyle(
                                        MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    ) {
                                        Box(Modifier.fillMaxWidth()) { title() }
                                    }
                                } else {
                                    Box(Modifier.fillMaxWidth()) { title() }
                                }
                            }
                        }
                        if (text != null) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .heightIn(max = 520.dp),
                            ) {
                                text()
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dismissButton?.invoke()
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Primary Material 3 pill surface/button used across toolbars and compact controls.
 */
@Composable
fun AppPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.4f
    val reduceMotion = LocalReduceMotion.current
    val perfMode = LocalPerformanceMode.current
    val motionStyle = LocalMotionStyle.current
    val activeTint = tint ?: scheme.primary
    val fg = when {
        selected -> if (contrastRatio(activeTint, Color(0xFF0F172A)) > contrastRatio(activeTint, Color.White)) Color(0xFF0F172A) else Color.White
        tint != null && !dark -> lerp(tint, scheme.onSurface, 0.35f)
        tint != null && dark -> lerp(tint, Color.White, 0.52f)
        else -> scheme.onSurface
    }
    val bg by animateColorAsState(
        targetValue = when {
            selected -> activeTint
            tint != null -> tint.copy(alpha = if (dark) 0.22f else 0.14f)
            else -> scheme.surfaceContainerHigh
        },
        animationSpec = ProMotion.quickTween(reduceMotion, 150),
        label = "pillBg",
    )
    val shape = appPillShape()
    val waveKey = remember { Any() }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && onClick != null && !reduceMotion) 0.96f else 1f,
        animationSpec = ProMotion.snappySpring(reduceMotion, perfMode, motionStyle),
        label = "pillScale",
    )
    val borderCol by animateColorAsState(
        targetValue = when {
            selected -> activeTint
            tint != null -> tint.copy(alpha = 0.38f)
            else -> scheme.outlineVariant.copy(alpha = 0.55f)
        },
        animationSpec = ProMotion.quickTween(reduceMotion, 150),
        label = "pillBorder",
    )
    val scaledMod = modifier
        .then(if (onClick != null) Modifier.craftTouchWave(waveKey) else Modifier)
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
    val tonal = if (selected) 3.dp else 1.dp
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = scaledMod,
            shape = shape,
            color = bg,
            contentColor = fg,
            tonalElevation = tonal,
            border = BorderStroke(1.dp, borderCol),
            interactionSource = interactionSource,
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        }
    } else {
        Surface(
            modifier = scaledMod,
            shape = shape,
            color = bg,
            contentColor = fg,
            tonalElevation = tonal,
            border = BorderStroke(1.dp, borderCol),
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

/** Shared Material 3 action button supporting filled, outlined, and destructive variants. */
@Composable
fun AppActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val expressive = LocalMaterial3Expressive.current
    val studioPrism = LocalStudioPrismUi.current
    val waveKey = remember { Any() }
    val interactionSource = remember { MutableInteractionSource() }
    val pressMod = modifier
        .craftTouchWave(waveKey)
        .tactilePressScale(interactionSource, enabled = enabled, pressedScale = 0.94f)
    val btnShape = when {
        studioPrism -> CircleShape
        expressive -> RoundedCornerShape(18.dp)
        else -> CircleShape
    }
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            modifier = pressMod,
            enabled = enabled,
            shape = btnShape,
            interactionSource = interactionSource,
            colors = if (destructive) {
                ButtonDefaults.outlinedButtonColors(contentColor = scheme.error)
            } else if (studioPrism) {
                ButtonDefaults.outlinedButtonColors(contentColor = StudioPrism.berry(dark))
            } else {
                ButtonDefaults.outlinedButtonColors()
            },
            border = when {
                destructive -> BorderStroke(1.dp, scheme.error.copy(alpha = if (enabled) 0.7f else 0.3f))
                studioPrism -> BorderStroke(1.15.dp, StudioPrism.berry(dark).copy(alpha = if (enabled) 0.45f else 0.2f))
                else -> ButtonDefaults.outlinedButtonBorder(enabled)
            },
            content = content,
        )
    } else {
        Button(
            onClick = onClick,
            modifier = pressMod,
            enabled = enabled,
            shape = btnShape,
            interactionSource = interactionSource,
            colors = when {
                destructive -> ButtonDefaults.buttonColors(
                    containerColor = if (studioPrism) StudioPrism.coral(dark) else scheme.error,
                    contentColor = Color.White,
                )
                studioPrism -> ButtonDefaults.buttonColors(
                    containerColor = StudioPrism.berry(dark),
                    contentColor = Color.White,
                )
                else -> ButtonDefaults.buttonColors()
            },
            content = content,
        )
    }
}

/**
 * High-performance omnidirectional multi-colour gradient text rendered purely in the GPU draw phase
 * (zero per-frame text relayout or Compose recomposition). Colors flow continuously from top, bottom,
 * left, right, and every diagonal via a rotating 2D Lissajous gradient + counter-orbiting color washes.
 * Respects [LocalReduceMotion] and lifecycle state.
 */
@Composable
fun AnimatedGradientText(
    text: String,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
    modifier: Modifier = Modifier,
    colors: List<Color>? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    durationMs: Int = 2200,
    pulseAlpha: Boolean = true,
) {
    val reduceMotion = LocalReduceMotion.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val lifecycleState = lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val animate = !reduceMotion && lifecycleState.value == androidx.lifecycle.Lifecycle.State.RESUMED

    val palette = remember(colors, dark) {
        if (!colors.isNullOrEmpty()) {
            if (colors.size >= 2) colors + colors.first() else listOf(colors.first(), colors.first())
        } else if (dark) {
            listOf(
                Color(0xFFFF4D8D), // Vivid rose-magenta
                Color(0xFFFF8A3D), // Warm tangerine
                Color(0xFFFACC15), // Luminous gold
                Color(0xFF34D399), // Radiant emerald
                Color(0xFF22D3EE), // Bright cyan
                Color(0xFF60A5FA), // Electric sky blue
                Color(0xFFA855F7), // Vivid violet
                Color(0xFFFF4D8D), // Seamless wrap
            )
        } else {
            listOf(
                Color(0xFFE11D48), // Deep crimson-rose
                Color(0xFFEA580C), // Vivid orange
                Color(0xFFD97706), // Rich amber
                Color(0xFF059669), // Rich emerald
                Color(0xFF0891B2), // Vivid cyan-teal
                Color(0xFF2563EB), // Electric cobalt
                Color(0xFF7C3AED), // Deep violet
                Color(0xFFE11D48), // Seamless wrap
            )
        }
    }

    val transition = if (animate) rememberInfiniteTransition(label = "animGradOmni") else null
    val cycleMs = (durationMs * 3).coerceAtLeast(5400)
    // Primary 360-degree directional sweep phase (sweeps left, top, right, bottom & every diagonal).
    val anglePhaseState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "animGradAngle",
    )
    // Secondary incommensurate drift phase so top/bottom & diagonal color washes never feel repetitive.
    val driftPhaseState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (cycleMs * 1.45f).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "animGradDrift",
    )
    val pulseState = if (transition != null && pulseAlpha) {
        transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "animGradPulse",
        )
    } else null

    val solidStyle = remember(style) { style.copy(color = Color.White) }

    Text(
        text = text,
        style = solidStyle,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                alpha = pulseState?.value ?: 1f
            }
            .drawWithCache {
                val w = size.width.coerceAtLeast(160f)
                val h = size.height.coerceAtLeast(28f)
                val field = maxOf(w, h) * 1.85f
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                // Pre-cached omnidirectional base field (rotated + 2D-translated purely on GPU).
                val baseBrush = Brush.linearGradient(
                    colors = palette,
                    start = Offset(-field, -field * 0.45f),
                    end = Offset(field, field * 0.45f),
                    tileMode = TileMode.Mirror,
                )
                val orbRadius = maxOf(w * 0.65f, h * 2.4f)
                val topWashColor = palette[palette.size / 3]
                val bottomWashColor = palette[(palette.size * 2) / 3]
                val topOrbBrush = Brush.radialGradient(
                    colors = listOf(topWashColor.copy(alpha = 0.72f), topWashColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset.Zero,
                    radius = orbRadius,
                )
                val bottomOrbBrush = Brush.radialGradient(
                    colors = listOf(bottomWashColor.copy(alpha = 0.68f), bottomWashColor.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset.Zero,
                    radius = orbRadius,
                )
                onDrawWithContent {
                    drawContent()
                    val t1 = anglePhaseState?.value ?: 0f
                    val t2 = driftPhaseState?.value ?: 0f
                    val rad1 = (t1 * 2.0 * PI)
                    val rad2 = (t2 * 2.0 * PI)
                    val angleDeg = t1 * 360f
                    val shiftX = (cos(rad1) * w * 0.55f + sin(rad2) * w * 0.35f).toFloat()
                    val shiftY = (sin(rad1) * h * 1.6f + cos(rad2) * h * 1.1f).toFloat()

                    // 1. Rotating & 2D-drifting full-spectrum base fills the text glyphs cleanly.
                    withTransform({
                        rotate(degrees = angleDeg, pivot = Offset(cx, cy))
                        translate(left = shiftX, top = shiftY)
                    }) {
                        drawRect(
                            brush = baseBrush,
                            topLeft = Offset(cx - field, cy - field),
                            size = androidx.compose.ui.geometry.Size(field * 2f, field * 2f),
                            blendMode = BlendMode.SrcIn,
                        )
                    }

                    // 2. Top-to-bottom & corner-sweeping radial color wash (clipped strictly to text glyphs via SrcAtop).
                    val orb1X = cx + (cos(rad2) * w * 0.62f).toFloat()
                    val orb1Y = cy + (sin(rad1 * 2.0) * h * 1.75f).toFloat()
                    withTransform({ translate(left = orb1X, top = orb1Y) }) {
                        drawCircle(
                            brush = topOrbBrush,
                            radius = orbRadius,
                            center = Offset.Zero,
                            blendMode = BlendMode.SrcAtop,
                        )
                    }

                    // 3. Opposing bottom-to-top & reverse-diagonal color wash.
                    val orb2X = cx - (sin(rad1) * w * 0.62f).toFloat()
                    val orb2Y = cy - (cos(rad2 * 2.0) * h * 1.75f).toFloat()
                    withTransform({ translate(left = orb2X, top = orb2Y) }) {
                        drawCircle(
                            brush = bottomOrbBrush,
                            radius = orbRadius,
                            center = Offset.Zero,
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                }
            },
    )
}

/**
 * Animated sweeping multi-colour gradient placeholder text for search and prompt inputs.
 */
@Composable
fun AnimatedGradientSearchPlaceholder(
    text: String = "What are you looking for?",
    modifier: Modifier = Modifier,
) {
    val g = LocalTitleGradient.current
    if (g != null) {
        AnimatedGradientText(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = modifier,
            colors = g,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            durationMs = 2200,
            pulseAlpha = true,
        )
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
    }
}

/**
 * Ultra-soft, high-performance edge blur + feathered gradient fade that extends seamlessly from the
 * screen edge (behind system bars, with zero seam or hard top strip).
 */
@Composable
fun SoftEdgeBackdrop(
    top: Boolean,
    hazeState: HazeState?,
    surfaceColor: Color,
    modifier: Modifier = Modifier,
    extraHeight: Dp = 74.dp,
) {
    val classic = LocalClassicAppearance.current
    val reduceEffects = LocalReduceEffects.current
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }
    val liveBlur = LocalLiveBlur.current && !classic && !reduceEffects && hazeState != null && !isRobolectric
    val insetPadding = if (top) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }
    val totalHeight = insetPadding + extraHeight
    val softHazeStyle = remember(surfaceColor) {
        HazeStyle(
            backgroundColor = surfaceColor.copy(alpha = 0.01f),
            tints = emptyList(),
            blurRadius = 12.dp,
            noiseFactor = 0f,
        )
    }
    val peakAlpha = if (liveBlur) 0.34f else 0.72f
    val gradient = remember(surfaceColor, top, peakAlpha) {
        if (top) {
            Brush.verticalGradient(
                0.00f to surfaceColor.copy(alpha = peakAlpha),
                0.35f to surfaceColor.copy(alpha = peakAlpha * 0.65f),
                0.68f to surfaceColor.copy(alpha = peakAlpha * 0.24f),
                1.00f to Color.Transparent,
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.32f to surfaceColor.copy(alpha = peakAlpha * 0.24f),
                0.65f to surfaceColor.copy(alpha = peakAlpha * 0.65f),
                1.00f to surfaceColor.copy(alpha = peakAlpha),
            )
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .then(
                if (liveBlur && Build.VERSION.SDK_INT >= 31) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = softHazeStyle,
                    ) {
                        progressive = HazeProgressive.verticalGradient(
                            startIntensity = if (top) 0.72f else 0f,
                            endIntensity = if (top) 0f else 0.72f,
                            preferPerformance = true,
                        )
                    }
                } else Modifier,
            )
            .background(gradient),
    )
}

/**
 * Soft progressive top scroll blur powered by Haze (single-pass alpha-masked blur)
 * with a whisper-light feathered edge fade.
 */
@Composable
fun TopScrollCloudyBackdrop(
    scrolled: Boolean,
    enabled: Boolean,
    height: Dp = 64.dp,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    aurora: Boolean = false,
) {
    val classic = LocalClassicAppearance.current
    val reduceEffects = LocalReduceEffects.current
    val liveBlur = LocalLiveBlur.current
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }
    val active = enabled && scrolled && !classic && !reduceEffects && liveBlur && hazeState != null && !isRobolectric
    val scrimAlpha by animateFloatAsState(
        targetValue = if (scrolled) (if (active) 0.14f else 0.34f) else 0f,
        animationSpec = tween(220),
        label = "topScrimAlpha",
    )
    if (scrimAlpha <= 0.01f) return
    val surface = MaterialTheme.colorScheme.surface
    val softHazeStyle = remember {
        HazeStyle(
            backgroundColor = Color.Transparent,
            tints = emptyList(),
            blurRadius = 8.dp,
            noiseFactor = 0f,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (active && Build.VERSION.SDK_INT >= 31) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = softHazeStyle,
                    ) {
                        progressive = HazeProgressive.verticalGradient(
                            startIntensity = 0.52f,
                            endIntensity = 0f,
                            preferPerformance = true,
                        )
                    }
                } else Modifier,
            )
            .background(
                Brush.verticalGradient(
                    0.0f to surface.copy(alpha = scrimAlpha),
                    0.38f to surface.copy(alpha = scrimAlpha * 0.48f),
                    0.74f to surface.copy(alpha = scrimAlpha * 0.14f),
                    1.0f to Color.Transparent,
                ),
            ),
    )
}

@Composable
fun AppChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    tint: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val expressive = LocalMaterial3Expressive.current
    val studioPrism = LocalStudioPrismUi.current
    val reduceMotion = LocalReduceMotion.current
    val activeTint = tint ?: if (studioPrism) StudioPrism.berry(dark) else scheme.primary
    val waveKey = remember { Any() }
    val interactionSource = remember { MutableInteractionSource() }
    val selectedContent = if (contrastRatio(activeTint, Color(0xFF0F172A)) > contrastRatio(activeTint, Color.White)) {
        Color(0xFF0F172A)
    } else {
        Color.White
    }
    // Material 3 Expressive shape morph; Studio Prism uses plush rounded pill capsules
    val morphCorner by androidx.compose.animation.core.animateDpAsState(
        targetValue = when {
            studioPrism -> 999.dp
            selected -> 28.dp
            expressive -> 12.dp
            else -> 16.dp
        },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.56f, stiffness = 460f),
        label = "chipMorph",
    )
    FilterChip(
        selected = selected,
        onClick = onClick,
        interactionSource = interactionSource,
        label = {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier
            .craftTouchWave(waveKey)
            .tactilePressScale(interactionSource, pressedScale = 0.93f),
        leadingIcon = when {
            leadingIcon != null -> leadingIcon
            selected -> {
                {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                }
            }
            else -> null
        },
        shape = RoundedCornerShape(morphCorner),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = when {
                studioPrism -> activeTint.copy(alpha = if (dark) 0.14f else 0.08f)
                expressive -> scheme.primaryContainer.copy(alpha = 0.42f)
                else -> scheme.surfaceContainerHigh
            },
            labelColor = scheme.onSurface,
            iconColor = if (studioPrism) activeTint else scheme.onSurfaceVariant,
            selectedContainerColor = activeTint,
            selectedLabelColor = selectedContent,
            selectedLeadingIconColor = selectedContent,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = if (studioPrism) activeTint.copy(alpha = if (dark) 0.34f else 0.24f) else scheme.outlineVariant.copy(alpha = 0.65f),
            selectedBorderColor = activeTint,
        ),
    )
}

@Composable
fun AppToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val expressive = LocalMaterial3Expressive.current
    val studioPrism = LocalStudioPrismUi.current
    val reduceMotion = LocalReduceMotion.current
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val prismAccent = StudioPrism.berry(dark)
    val thumbScale by animateFloatAsState(
        targetValue = if ((expressive || studioPrism) && checked) 1.06f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "toggleScale",
    )
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.graphicsLayer { scaleX = thumbScale; scaleY = thumbScale },
        enabled = enabled,
        colors = when {
            studioPrism -> SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = prismAccent,
                checkedIconColor = prismAccent,
                uncheckedThumbColor = scheme.onSurfaceVariant,
                uncheckedTrackColor = prismAccent.copy(alpha = if (dark) 0.18f else 0.10f),
                uncheckedBorderColor = prismAccent.copy(alpha = if (dark) 0.42f else 0.30f),
            )
            expressive -> SwitchDefaults.colors(
                checkedThumbColor = scheme.onPrimary,
                checkedTrackColor = scheme.primary,
                uncheckedTrackColor = scheme.primaryContainer.copy(alpha = 0.35f),
                uncheckedBorderColor = scheme.primary.copy(alpha = 0.45f),
            )
            else -> SwitchDefaults.colors()
        },
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            }
        } else null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalMaterial3Expressive.current
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val dragged by interaction.collectIsDraggedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val wavePhase = remember { Animatable(0f) }
    LaunchedEffect(expressive, reduceMotion, dragged, pressed) {
        if (expressive && !reduceMotion && (dragged || pressed)) {
            while (true) {
                wavePhase.animateTo(
                    targetValue = wavePhase.value + (Math.PI * 2.0).toFloat(),
                    animationSpec = tween(durationMillis = 900, easing = LinearEasing),
                )
            }
        }
    }
    val colors = SliderDefaults.colors(
        thumbColor = scheme.primary,
        activeTrackColor = scheme.primary,
        inactiveTrackColor = scheme.surfaceContainerHighest,
        activeTickColor = scheme.onPrimary,
        inactiveTickColor = scheme.onSurfaceVariant,
    )
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        enabled = enabled,
        modifier = modifier,
        interactionSource = interaction,
        colors = colors,
        thumb = {
            if (expressive) {
                Box(
                    Modifier
                        .size(width = 6.dp, height = 28.dp)
                        .clip(CircleShape)
                        .background(if (enabled) scheme.primary else scheme.onSurface.copy(alpha = 0.38f)),
                )
            } else {
                SliderDefaults.Thumb(
                    interactionSource = interaction,
                    colors = colors,
                    enabled = enabled,
                )
            }
        },
        track = { sliderState ->
            if (expressive && !reduceMotion) {
                val span = (sliderState.valueRange.endInclusive - sliderState.valueRange.start).takeIf { it > 0f } ?: 1f
                val fraction = ((sliderState.value - sliderState.valueRange.start) / span).coerceIn(0f, 1f)
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                ) {
                    val cy = size.height * 0.5f
                    val gap = 8.dp.toPx()
                    val thumbX = (size.width * fraction).coerceIn(0f, size.width)
                    val activeEnd = (thumbX - gap).coerceAtLeast(0f)
                    val inactiveStart = (thumbX + gap).coerceAtMost(size.width)
                    val trackStroke = 4.5.dp.toPx()
                    val activeColor = if (enabled) scheme.primary else scheme.onSurface.copy(alpha = 0.38f)
                    val inactiveColor = if (enabled) scheme.surfaceContainerHighest else scheme.onSurface.copy(alpha = 0.14f)

                    if (inactiveStart < size.width - 2f) {
                        drawLine(
                            color = inactiveColor,
                            start = Offset(inactiveStart, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = trackStroke,
                            cap = StrokeCap.Round,
                        )
                    }
                    if (activeEnd > 2f) {
                        val amp = 4.2.dp.toPx()
                        val wavelength = 18.dp.toPx()
                        val path = androidx.compose.ui.graphics.Path()
                        val step = 3.dp.toPx()
                        var x = 0f
                        val startY = cy + kotlin.math.sin(wavePhase.value) * amp
                        path.moveTo(0f, startY)
                        while (x < activeEnd) {
                            x = (x + step).coerceAtMost(activeEnd)
                            val y = cy + kotlin.math.sin((x / wavelength) * (Math.PI * 2.0).toFloat() + wavePhase.value) * amp
                            path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = activeColor,
                            style = Stroke(width = trackStroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
            } else {
                SliderDefaults.Track(
                    sliderState = sliderState,
                    colors = colors,
                    enabled = enabled,
                )
            }
        },
    )
}

@Composable
fun AppSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val studioPrism = LocalStudioPrismUi.current
    val prismAccent = StudioPrism.tangerine(dark)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f).padding(end = 10.dp),
            )
            Surface(
                shape = CircleShape,
                color = (if (studioPrism) prismAccent else scheme.primary).copy(alpha = if (dark) 0.20f else 0.12f),
                border = BorderStroke(0.9.dp, (if (studioPrism) prismAccent else scheme.primary).copy(alpha = if (dark) 0.40f else 0.28f)),
            ) {
                Text(
                    valueText,
                    style = if (studioPrism) {
                        MaterialTheme.typography.labelMedium.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        )
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    fontWeight = FontWeight.Bold,
                    color = if (studioPrism) prismAccent else scheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        AppSlider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val expressive = LocalMaterial3Expressive.current
    val studioPrism = LocalStudioPrismUi.current
    val reduceMotion = LocalReduceMotion.current
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth(),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == clampedIndex
            val prismAccent = StudioPrism.accentAt(i, dark)
            val segScale by animateFloatAsState(
                targetValue = if (sel && (expressive || studioPrism)) 1.02f else 1f,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 460f),
                label = "segScale",
            )
            SegmentedButton(
                selected = sel,
                onClick = { onSelect(i) },
                modifier = Modifier.graphicsLayer { scaleX = segScale; scaleY = segScale },
                shape = SegmentedButtonDefaults.itemShape(
                    index = i,
                    count = options.size,
                    baseShape = when {
                        studioPrism -> CircleShape
                        expressive -> RoundedCornerShape(24.dp)
                        else -> SegmentedButtonDefaults.baseShape
                    },
                ),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = when {
                        studioPrism -> prismAccent.copy(alpha = if (dark) 0.28f else 0.16f)
                        expressive -> scheme.primaryContainer
                        else -> scheme.secondaryContainer
                    },
                    activeContentColor = when {
                        studioPrism -> if (dark) Color.White else prismAccent
                        expressive -> scheme.onPrimaryContainer
                        else -> scheme.onSecondaryContainer
                    },
                    inactiveContainerColor = if (studioPrism) scheme.surface.copy(alpha = if (dark) 0.65f else 0.88f) else scheme.surfaceContainerLow,
                    inactiveContentColor = scheme.onSurfaceVariant,
                    activeBorderColor = when {
                        studioPrism -> prismAccent.copy(alpha = 0.55f)
                        expressive -> scheme.primary.copy(alpha = 0.45f)
                        else -> scheme.outlineVariant
                    },
                    inactiveBorderColor = scheme.outlineVariant.copy(alpha = 0.55f),
                ),
                icon = {
                    if (sel && (expressive || studioPrism)) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                },
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Immutable
data class AppMenuItem(
    val label: String,
    val selected: Boolean = false,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val icon: (@Composable () -> Unit)? = null,
    val iconVector: ImageVector? = null,
    val dividerBefore: Boolean = false,
    val sectionLabel: String? = null,
    val onClick: () -> Unit,
)

internal object PopupMenuCoordinator {
    private var currentDismiss: (() -> Unit)? = null
    private var currentOwner: Any? = null

    fun activate(owner: Any, dismiss: () -> Unit) {
        if (currentOwner !== owner) {
            runCatching { currentDismiss?.invoke() }
        }
        currentOwner = owner
        currentDismiss = dismiss
    }

    fun release(owner: Any) {
        if (currentOwner === owner) {
            currentOwner = null
            currentDismiss = null
        }
    }
}

private val ContextMenuShape = RoundedCornerShape(20.dp)
private val ContextMenuExpressiveShape = RoundedCornerShape(26.dp)
private val ContextMenuRowShape = RoundedCornerShape(12.dp)
private val ContextMenuExpressiveRowShape = RoundedCornerShape(16.dp)

/**
 * Applies native Android 12+ blur-behind to a Compose Popup window and requests high refresh
 * rate so scrolling and menu transitions stay locked at 120Hz without jank.
 */
@Composable
internal fun ApplySmoothBlurredPopupWindow(enableBlur: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enableBlur) {
        runCatching {
            val root = view.rootView
            val lp = root.layoutParams as? android.view.WindowManager.LayoutParams
            if (lp != null) {
                val wm = view.context.getSystemService(android.content.Context.WINDOW_SERVICE) as? android.view.WindowManager
                val pref = com.pronotes.app.data.SettingsStore.get(view.context).settings.value.screenRefreshRate
                var changed = DisplayRefreshController.applyToLayoutParams(DisplayRefreshController.displayOf(view), lp, pref)
                if (enableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if ((lp.flags and android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND) == 0) {
                        lp.flags = lp.flags or android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                        changed = true
                    }
                    if (lp.blurBehindRadius != 64) {
                        lp.blurBehindRadius = 64
                        changed = true
                    }
                    if ((lp.flags and android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND) == 0) {
                        lp.flags = lp.flags or android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND
                        changed = true
                    }
                    if (lp.dimAmount != 0.08f) {
                        lp.dimAmount = 0.08f
                        changed = true
                    }
                }
                if (changed && root.isAttachedToWindow) {
                    wm?.updateViewLayout(root, lp)
                }
                DisplayRefreshController.boostView(root, pref)
            }
        }
        onDispose { }
    }
}

/**
 * Silky 120Hz frosted-glass context menu with GPU-only open/close animation and
 * bottom-only card stacking when scrolling long menus (top edge never stacks).
 */
@Composable
fun AppContextMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<AppMenuItem>,
    modifier: Modifier = Modifier,
    showCaret: Boolean = true,
    caretEndPadding: Dp = 14.dp,
    anchorBoundsInWindow: Rect? = null,
    onClosed: (() -> Unit)? = null,
) {
    val menuOwner = remember { Any() }
    var mounted by remember { mutableStateOf(expanded) }
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    val scrollStacking = LocalScrollStacking.current
    val expressive = LocalMaterial3Expressive.current
    val minimalMonoDark = LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val progress = remember { Animatable(if (expanded) 1f else 0f) }

    DisposableEffect(menuOwner) {
        onDispose { PopupMenuCoordinator.release(menuOwner) }
    }

    LaunchedEffect(expanded, reduceMotion, expressive) {
        if (expanded) {
            PopupMenuCoordinator.activate(menuOwner, onDismissRequest)
            mounted = true
            if (reduceMotion) {
                progress.animateTo(1f, tween(90, easing = FastOutSlowInEasing))
            } else {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = if (expressive) 0.68f else 0.80f,
                        stiffness = if (expressive) 480f else 580f,
                    ),
                )
            }
        } else if (mounted) {
            PopupMenuCoordinator.release(menuOwner)
            if (reduceMotion) {
                progress.animateTo(0f, tween(75, easing = FastOutSlowInEasing))
            } else {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(155, easing = FastOutSlowInEasing),
                )
            }
            mounted = false
            onClosed?.invoke()
        }
    }

    if (!mounted && !expanded) return

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.45f
    val density = LocalDensity.current
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val screenW = config.screenWidthDp
    val screenH = config.screenHeightDp
    val menuWidthDp = remember(screenW) {
        if (screenW < 420) 276.dp else 304.dp
    }
    val maxMenuHeightDp = remember(screenH) {
        (screenH * 0.72f).coerceIn(340f, 580f).dp
    }

    val anchorH = anchorBoundsInWindow?.height ?: with(density) { 40.dp.toPx() }
    val winSize = WindowAnchorTracker.windowSize
    val screenHPx = if (winSize.height > 0) winSize.height.toFloat() else with(density) { screenH.dp.toPx() }
    val screenWPx = if (winSize.width > 0) winSize.width.toFloat() else with(density) { screenW.dp.toPx() }
    val openUpward = anchorBoundsInWindow != null && anchorBoundsInWindow.bottom > screenHPx * 0.62f
    val alignLeft = anchorBoundsInWindow != null && anchorBoundsInWindow.center.x < screenWPx * 0.48f
    val popupAlignment = when {
        openUpward && alignLeft -> Alignment.BottomStart
        openUpward && !alignLeft -> Alignment.BottomEnd
        !openUpward && alignLeft -> Alignment.TopStart
        else -> Alignment.TopEnd
    }
    val yGapPx = with(density) { (if (showCaret) 2.dp else 4.dp).toPx() }
    val yOffsetPx = if (openUpward) {
        -(anchorH + yGapPx).toInt()
    } else {
        (anchorH + yGapPx).toInt()
    }

    val bottomInsetPx = remember(density) { with(density) { 8.dp.toPx() } }
    val itemGapPx = remember(density) { with(density) { 3.dp.toPx() } }
    val peekStepPx = remember(density) { with(density) { 5.dp.toPx() } }
    val liveBlurActive = LocalLiveBlur.current && !reduceEffects && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val studioPrismMenu = LocalStudioPrismUi.current
    val menuShape = when {
        studioPrismMenu -> RoundedCornerShape(30.dp)
        expressive -> RoundedCornerShape(26.dp)
        else -> ContextMenuShape
    }
    val rowShape = when {
        studioPrismMenu -> RoundedCornerShape(18.dp)
        expressive -> RoundedCornerShape(16.dp)
        else -> ContextMenuRowShape
    }

    // High-opacity frosted live-blur surface (never transparent/washed out; rich frosted scrim over live blur)
    val glassBg = remember(isDark, liveBlurActive, reduceEffects, minimalMonoDark, studioPrismMenu, scheme.surfaceContainerHigh) {
        val alpha = if (liveBlurActive) 0.94f else 1.0f
        when {
            reduceEffects -> scheme.surfaceContainerHigh.copy(alpha = 1.0f)
            studioPrismMenu && isDark -> Color(0xFF151726).copy(alpha = alpha)
            studioPrismMenu -> Color(0xFFFFFFFF).copy(alpha = alpha)
            minimalMonoDark -> Color(0xFF0E0E12).copy(alpha = alpha)
            isDark -> Color(0xFF141720).copy(alpha = alpha)
            else -> Color(0xFFF6F8FC).copy(alpha = alpha)
        }
    }
    val rowBg = remember(isDark, minimalMonoDark, studioPrismMenu) {
        when {
            studioPrismMenu && isDark -> Color(0xFF1E2236).copy(alpha = 0.72f)
            studioPrismMenu -> Color(0xFFF6F5FC).copy(alpha = 0.85f)
            minimalMonoDark -> Color(0xFF16161C).copy(alpha = 0.96f)
            isDark -> Color(0xFF1B202E).copy(alpha = 0.95f)
            else -> Color.White.copy(alpha = 0.96f)
        }
    }
    val borderCol = remember(isDark, minimalMonoDark, expressive, scheme.outlineVariant) {
        when {
            minimalMonoDark -> Color.Black
            expressive -> scheme.outlineVariant.copy(alpha = 0.55f)
            isDark -> Color.White.copy(alpha = 0.14f)
            else -> scheme.outlineVariant.copy(alpha = 0.55f)
        }
    }
    val topHighlight = remember(isDark, minimalMonoDark) {
        when {
            minimalMonoDark -> Color.White.copy(alpha = 0.05f)
            isDark -> Color.White.copy(alpha = 0.08f)
            else -> Color.White.copy(alpha = 0.94f)
        }
    }
    val selectedColor = when {
        studioPrismMenu -> StudioPrism.berry(isDark)
        minimalMonoDark -> scheme.primary
        else -> ProButtonPalette.ElectricBlue
    }
    val selectedRowBg = remember(selectedColor) { selectedColor.copy(alpha = 0.15f) }
    val disabledColor = scheme.onSurface.copy(alpha = 0.38f)

    Popup(
        alignment = popupAlignment,
        offset = IntOffset(0, yOffsetPx),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        ApplySmoothBlurredPopupWindow(enableBlur = liveBlurActive)
        val listState = rememberLazyListState()
        val canScrollDown by remember(listState) { derivedStateOf { listState.canScrollForward } }
        var actionFired by remember(expanded) { mutableStateOf(false) }
        val stackEnabled = scrollStacking && !studioPrismMenu && items.size >= 3
        val menuBoundsHolder = remember { AnchorBoundsHolder() }

        val dynamicCaretPadDp = remember(anchorBoundsInWindow, menuBoundsHolder.rect, alignLeft, density) {
            val a = anchorBoundsInWindow
            val m = menuBoundsHolder.rect
            if (a != null && m != null && m.width > 1f) {
                val distPx = if (alignLeft) (a.center.x - m.left - with(density) { 9.dp.toPx() })
                else (m.right - a.center.x - with(density) { 9.dp.toPx() })
                with(density) { distPx.toDp() }.coerceIn(8.dp, menuWidthDp - 28.dp)
            } else {
                caretEndPadding
            }
        }

        Column(
            horizontalAlignment = if (alignLeft) Alignment.Start else Alignment.End,
            modifier = modifier
                .width(menuWidthDp)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        val size = coords.size
                        if (size.width > 0 && size.height > 0) {
                            val pos = coords.localToWindow(Offset.Zero)
                            menuBoundsHolder.rect = Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height)
                        }
                    }
                }
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1.04f)
                    if (reduceMotion) {
                        alpha = p.coerceIn(0f, 1f)
                        scaleX = 1f
                        scaleY = 1f
                        translationY = 0f
                    } else {
                        alpha = (p / 0.55f).coerceIn(0f, 1f)
                        val sc = 0.18f + 0.82f * p
                        scaleX = sc
                        scaleY = sc
                        val a = anchorBoundsInWindow
                        val m = menuBoundsHolder.rect
                        val pivotX = if (a != null && m != null && m.width > 1f) {
                            ((a.center.x - m.left) / m.width).coerceIn(0.06f, 0.94f)
                        } else if (alignLeft) {
                            0.08f
                        } else {
                            0.92f
                        }
                        val pivotY = if (openUpward) 1f else 0f
                        val dy = if (openUpward) 18f else -18f
                        translationY = (1f - p) * dy
                        transformOrigin = TransformOrigin(pivotX, pivotY)
                    }
                    compositingStrategy = CompositingStrategy.Offscreen
                },
        ) {
            @Composable
            fun CaretArrow(pointingUp: Boolean) {
                if (!showCaret) return
                Canvas(
                    modifier = Modifier
                        .padding(
                            start = if (alignLeft) dynamicCaretPadDp else 0.dp,
                            end = if (alignLeft) 0.dp else dynamicCaretPadDp,
                        )
                        .size(width = 18.dp, height = 8.dp),
                ) {
                    val tri = Path().apply {
                        if (pointingUp) {
                            moveTo(0f, size.height + 1.5f)
                            lineTo(size.width * 0.5f, 0f)
                            lineTo(size.width, size.height + 1.5f)
                        } else {
                            moveTo(0f, -1.5f)
                            lineTo(size.width * 0.5f, size.height)
                            lineTo(size.width, -1.5f)
                        }
                        close()
                    }
                    drawPath(tri, glassBg)
                    val strokePath = Path().apply {
                        if (pointingUp) {
                            moveTo(0.5f, size.height)
                            lineTo(size.width * 0.5f, 0.5f)
                            lineTo(size.width - 0.5f, size.height)
                        } else {
                            moveTo(0.5f, 0f)
                            lineTo(size.width * 0.5f, size.height - 0.5f)
                            lineTo(size.width - 0.5f, 0f)
                        }
                    }
                    drawPath(
                        strokePath,
                        borderCol,
                        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }

            if (!openUpward) CaretArrow(pointingUp = true)

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxMenuHeightDp)
                        .shadow(
                            elevation = if (reduceEffects) 2.dp else if (studioPrismMenu) 20.dp else 16.dp,
                            shape = menuShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.20f),
                        )
                        .clip(menuShape)
                        .background(glassBg)
                        .background(
                            remember(topHighlight, isDark, studioPrismMenu) {
                                if (studioPrismMenu) {
                                    StudioPrism.chromeSheenBrush(isDark)
                                } else {
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0f to topHighlight,
                                            0.16f to Color.Transparent,
                                            1f to Color.Black.copy(alpha = if (isDark) 0.18f else 0.03f),
                                        ),
                                    )
                                }
                            },
                        )
                        .then(
                            if (studioPrismMenu) {
                                Modifier.border(
                                    BorderStroke(1.35.dp, StudioPrism.energyBorderBrush(isDark, alpha = if (isDark) 0.64f else 0.56f)),
                                    menuShape,
                                )
                            } else {
                                Modifier.border(BorderStroke(1.dp, borderCol), menuShape)
                            },
                        ),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(
                            top = if (studioPrismMenu) 12.dp else 8.dp,
                            bottom = if (canScrollDown) 16.dp else if (studioPrismMenu) 10.dp else 8.dp,
                            start = if (studioPrismMenu) 9.dp else 7.dp,
                            end = if (studioPrismMenu) 9.dp else 7.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (studioPrismMenu) 5.dp else 3.dp),
                    ) {
                        if (studioPrismMenu) {
                            item(key = "prism-menu-cap") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 3.5.dp)
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(StudioPrism.energyColors(isDark))),
                                    )
                                }
                            }
                        }
                        itemsIndexed(items, key = { idx, it -> "${idx}_${it.label}" }) { idx, item ->
                            val rowAccent = when {
                                item.destructive -> StudioPrism.coral(isDark)
                                else -> StudioPrism.accentAt(idx, isDark)
                            }
                            val color = when {
                                !item.enabled -> disabledColor
                                item.destructive -> if (studioPrismMenu) StudioPrism.coral(isDark) else scheme.error
                                item.selected -> if (studioPrismMenu) rowAccent else selectedColor
                                else -> scheme.onSurface
                            }
                            if (item.dividerBefore && idx > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = scheme.onSurface.copy(alpha = 0.09f),
                                )
                            }
                            if (!item.sectionLabel.isNullOrBlank()) {
                                Text(
                                    text = item.sectionLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (studioPrismMenu) rowAccent else scheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 10.dp, top = if (idx == 0) 2.dp else 6.dp, bottom = 2.dp),
                                )
                            }
                            val rowInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bottomOnlyDropdownStack(
                                        listState = listState,
                                        itemKey = "${idx}_${item.label}",
                                        enabled = stackEnabled,
                                        bottomInsetPx = bottomInsetPx,
                                        itemGapPx = itemGapPx,
                                        peekStepPx = peekStepPx,
                                    )
                                    .tactilePressScale(rowInteraction, enabled = item.enabled, pressedScale = 0.965f)
                                    .heightIn(min = if (studioPrismMenu) 48.dp else 44.dp)
                                    .clip(rowShape)
                                    .background(
                                        when {
                                            item.selected && studioPrismMenu -> rowAccent.copy(alpha = if (isDark) 0.22f else 0.14f)
                                            item.selected -> selectedRowBg
                                            studioPrismMenu -> rowBg
                                            stackEnabled -> rowBg
                                            else -> Color.Transparent
                                        },
                                    )
                                    .then(
                                        if (studioPrismMenu && item.selected) {
                                            Modifier.border(1.dp, rowAccent.copy(alpha = 0.48f), rowShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable(
                                        interactionSource = rowInteraction,
                                        indication = androidx.compose.foundation.LocalIndication.current,
                                        enabled = item.enabled,
                                    ) {
                                        if (!actionFired) {
                                            actionFired = true
                                            onDismissRequest()
                                            item.onClick()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = if (studioPrismMenu) 8.dp else 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp),
                            ) {
                                if (studioPrismMenu && (item.iconVector != null || item.icon != null)) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(rowAccent.copy(alpha = if (isDark) 0.24f else 0.15f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (item.iconVector != null) {
                                            Icon(
                                                imageVector = item.iconVector,
                                                contentDescription = null,
                                                tint = rowAccent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        } else if (item.icon != null) {
                                            CompositionLocalProvider(LocalContentColor provides rowAccent) {
                                                item.icon.invoke()
                                            }
                                        }
                                    }
                                } else {
                                    when {
                                        item.iconVector != null -> {
                                            Icon(
                                                imageVector = item.iconVector,
                                                contentDescription = null,
                                                tint = color,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        item.icon != null -> {
                                            CompositionLocalProvider(LocalContentColor provides color) {
                                                item.icon.invoke()
                                            }
                                        }
                                    }
                                }
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (item.selected || studioPrismMenu) FontWeight.SemiBold else FontWeight.Medium,
                                    color = color,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (item.selected) {
                                    if (studioPrismMenu) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(rowAccent),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = if (isDark) Color(0xFF0B0C14) else Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = selectedColor,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (canScrollDown) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(28.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, glassBg.copy(alpha = 0.92f)),
                                    ),
                                ),
                        )
                    }
                }

                if (stackEnabled) {
                    val deckShape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(5.dp)
                            .clip(deckShape)
                            .background(glassBg.copy(alpha = if (isDark) 0.72f else 0.78f))
                            .border(BorderStroke(0.8.dp, borderCol.copy(alpha = 0.75f)), deckShape),
                    )
                    if (items.size >= 4 || canScrollDown) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.83f)
                                .height(4.dp)
                                .clip(deckShape)
                                .background(glassBg.copy(alpha = if (isDark) 0.48f else 0.56f))
                                .border(BorderStroke(0.7.dp, borderCol.copy(alpha = 0.50f)), deckShape),
                        )
                    }
                }
            }

            if (openUpward) CaretArrow(pointingUp = false)
        }
    }
}

internal class AnchorBoundsHolder(
    var coords: androidx.compose.ui.layout.LayoutCoordinates? = null,
    var rect: Rect? = null,
) {
    fun resolve(): Rect? {
        val c = coords
        if (c != null && c.isAttached) {
            rect = c.boundsInWindow()
        }
        return rect
    }
}

@Composable
fun AppMenuButton(
    items: List<AppMenuItem> = emptyList(),
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    role: SurfaceRole = SurfaceRole.Control,
    shape: Shape = appPillShape(),
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    itemsProvider: (() -> List<AppMenuItem>)? = null,
    buttonContent: @Composable BoxScope.() -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var menuMounted by remember { mutableStateOf(false) }
    var lastDismissMs by remember { mutableStateOf(0L) }
    val anchorHolder = remember { AnchorBoundsHolder() }
    val reduceMotion = LocalReduceMotion.current
    val openScale by animateFloatAsState(
        targetValue = if (expanded) 0.94f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 560f),
        label = "menuBtnScale",
    )
    Box(modifier = modifier) {
        AppSurface(
            role = role,
            shape = shape,
            containerColor = containerColor,
            borderColor = if (expanded) ProButtonPalette.ElectricBlue.copy(alpha = 0.65f) else null,
            contentPadding = contentPadding,
            modifier = Modifier
                .onGloballyPositioned { anchorHolder.coords = it }
                .then(
                    if (expanded || openScale != 1f) Modifier.graphicsLayer { scaleX = openScale; scaleY = openScale }
                    else Modifier,
                ),
            onClick = {
                val now = android.os.SystemClock.uptimeMillis()
                if (expanded) {
                    expanded = false
                    lastDismissMs = now
                } else if (now - lastDismissMs > 180L) {
                    anchorHolder.resolve()
                    menuMounted = true
                    expanded = true
                }
            },
            onClickLabel = contentDescription,
            content = buttonContent,
        )
        if (expanded || menuMounted) {
            val resolvedItems = remember(expanded, items, itemsProvider) {
                itemsProvider?.invoke() ?: items
            }
            AppContextMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                    lastDismissMs = android.os.SystemClock.uptimeMillis()
                },
                onClosed = { if (!expanded) menuMounted = false },
                items = resolvedItems,
                caretEndPadding = 12.dp,
                anchorBoundsInWindow = anchorHolder.rect,
            )
        }
    }
}

@Composable
fun AppChoiceRow(
    title: String,
    value: String,
    options: List<String>,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var menuMounted by remember { mutableStateOf(false) }
    val anchorHolder = remember { AnchorBoundsHolder() }
    val reduceMotion = LocalReduceMotion.current
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.80f, stiffness = 540f),
        label = "choiceChevron",
    )
    val rowBg by animateColorAsState(
        targetValue = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
        animationSpec = if (reduceMotion) snap() else tween(140),
        label = "choiceBg",
    )
    val rowInteraction = remember { MutableInteractionSource() }
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { anchorHolder.coords = it }
                .tactilePressScale(rowInteraction, pressedScale = 0.98f)
                .clip(RoundedCornerShape(12.dp))
                .background(rowBg)
                .clickable(
                    interactionSource = rowInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                ) {
                    if (!expanded) {
                        anchorHolder.resolve()
                        menuMounted = true
                        expanded = true
                    } else {
                        expanded = false
                    }
                }
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            val choicePrism = LocalStudioPrismUi.current
            val choiceDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
            val choiceAccent = if (choicePrism) StudioPrism.berry(choiceDark) else MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .clip(if (choicePrism) CircleShape else RoundedCornerShape(8.dp))
                    .background(choiceAccent.copy(alpha = if (expanded) 0.20f else 0.12f))
                    .padding(horizontal = if (choicePrism) 12.dp else 9.dp, vertical = if (choicePrism) 5.dp else 4.dp),
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.labelMedium,
                    color = choiceAccent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = if (expanded) choiceAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRot },
            )
        }
        if (expanded || menuMounted) {
            val menuItems = remember(options, value, onPick) {
                options.mapIndexed { idx, opt ->
                    AppMenuItem(
                        label = opt,
                        selected = opt == value,
                        onClick = { onPick(idx) },
                    )
                }
            }
            AppContextMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                onClosed = { if (!expanded) menuMounted = false },
                caretEndPadding = 16.dp,
                anchorBoundsInWindow = anchorHolder.rect,
                items = menuItems,
            )
        }
    }
}

@Immutable
data class AppTabItem(
    val label: String,
    val icon: (@Composable () -> Unit)? = null,
)

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedDockElement(key: String): Modifier {
    if (LocalReduceMotion.current) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visScope = LocalAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@sharedDockElement.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = visScope,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.84f, stiffness = 560f) },
        )
    }
}

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCardElement(key: String): Modifier {
    // ProMotion.documentEnter uses cover-tap WindowAnchorTracker origin without SharedTransition lookahead overhead per scrolled item
    return this
}

@Composable
fun Modifier.scrollRevealItem(key: Any = Unit): Modifier {
    val enabled = LocalScrollRevealExperimental.current
    val reduceMotion = LocalReduceMotion.current
    if (!enabled || reduceMotion) return this
    val reveal = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        reveal.snapTo(0f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        )
    }
    return this.graphicsLayer {
        val p = reveal.value.coerceIn(0f, 1f)
        alpha = 0.15f + 0.85f * p
        val s = 0.92f + 0.08f * p
        scaleX = s
        scaleY = s
        translationY = (1f - p) * 28f
    }
}

@Composable
fun AppNavigationBar(
    tabs: List<AppTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    applyBottomInset: Boolean = false,
) {
    val navPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val expressive = LocalMaterial3Expressive.current
    val studioPrism = LocalStudioPrismUi.current
    val minimalMono = LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .padding(bottom = if (applyBottomInset) navPad else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppSurface(
            role = SurfaceRole.Chrome,
            shape = appPillShape(),
            containerColor = if (expressive && !minimalMono && !studioPrism) lerp(scheme.surfaceContainerHigh, scheme.primaryContainer, 0.32f) else null,
            borderColor = if (expressive && !minimalMono && !studioPrism) scheme.primary.copy(alpha = 0.42f) else null,
            shadowElevation = if (expressive || studioPrism) 14.dp else 10.dp,
            contentPadding = PaddingValues(if (expressive || studioPrism) 8.dp else 6.dp),
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(if (expressive || studioPrism) 6.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { idx, tab ->
                    val accent = when {
                        minimalMono -> scheme.primary
                        studioPrism -> StudioPrism.accentAt(idx, dark)
                        else -> listOf(ProButtonPalette.ElectricBlue, ProButtonPalette.MintTeal, ProButtonPalette.Violet, ProButtonPalette.WarmAmber, scheme.error)[idx % 5]
                    }
                    AppPill(
                        selected = idx == selectedIndex,
                        tint = accent,
                        onClick = { onSelect(idx) },
                        contentPadding = PaddingValues(horizontal = if (expressive || studioPrism) 18.dp else 16.dp, vertical = if (expressive || studioPrism) 11.dp else 10.dp),
                        modifier = Modifier,
                    ) {
                        if (tab.icon != null) {
                            tab.icon.invoke()
                        } else {
                            Text(tab.label, style = MaterialTheme.typography.labelLarge, fontWeight = if (expressive || studioPrism) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val studioPrism = LocalStudioPrismUi.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = if (studioPrism) RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp) else androidx.compose.material3.BottomSheetDefaults.ExpandedShape,
        containerColor = if (studioPrism) scheme.surface.copy(alpha = if (dark) 0.96f else 0.98f) else scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        dragHandle = if (studioPrism) {
            {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 10.dp)
                        .width(46.dp)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(StudioPrism.spectralBorderBrush(dark, alpha = 0.88f)),
                )
            }
        } else {
            { androidx.compose.material3.BottomSheetDefaults.DragHandle() }
        },
        modifier = modifier,
        content = content,
    )
}

@Immutable
data class FanCardSpec(
    val id: Int,
    val title: String,
    val subtitle: String,
    val primary: Color,
    val secondary: Color,
    val rim: Color,
)

private val DefaultFanCards = listOf(
    FanCardSpec(0, "Due Today", "Active spaced recall queue", Color(0xFF0044EA), Color(0xFF0032B5), Color(0xFF4BA6FF)),
    FanCardSpec(1, "Visual Cutouts", "Image occlusion & diagram cards", Color(0xFF00A3F5), Color(0xFF0077CC), Color(0xFF8BE2FF)),
    FanCardSpec(2, "Quick Quiz", "Prompt & answer flip review", Color(0xFFFF8C00), Color(0xFFD96400), Color(0xFFFFCF6E)),
    FanCardSpec(3, "Mastered", "Scheduled long-term memory", Color(0xFFF01E6B), Color(0xFFC20E4F), Color(0xFFFF86B4)),
)

/**
 * Fanned rounded card deck for Flashcards review decks without glow or stretch effects.
 */
@Composable
fun FannedColorfulCardsDeck(
    modifier: Modifier = Modifier,
    cards: List<FanCardSpec> = DefaultFanCards,
    autoCycle: Boolean = false,
    showLabels: Boolean = true,
    compact: Boolean = false,
    onFrontCardClick: ((Int) -> Unit)? = null,
) {
    if (cards.isEmpty()) return
    var frontIndex by remember(cards.size) { mutableIntStateOf(0) }
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(autoCycle, reduceMotion, cards.size) {
        if (!autoCycle || reduceMotion || cards.size <= 1) return@LaunchedEffect
        while (true) {
            delay(2600L)
            frontIndex = (frontIndex + 1) % cards.size
        }
    }

    val cardW = if (compact) 114.dp else 188.dp
    val cardH = if (compact) 144.dp else 238.dp
    val boxW = if (compact) 210.dp else 330.dp
    val boxH = if (compact) 172.dp else 274.dp

    Box(
        modifier = modifier.size(boxW, boxH),
        contentAlignment = Alignment.Center,
    ) {
        cards.forEachIndexed { cardIdx, spec ->
            val slot = (cardIdx - frontIndex).mod(cards.size)
            val targetAngle = when (slot) {
                0 -> -7.5f
                1 -> 6.5f
                2 -> 17.5f
                else -> 28.5f
            }
            val targetTx = when (slot) {
                0 -> if (compact) -28f else -46f
                1 -> if (compact) 0f else 2f
                2 -> if (compact) 24f else 44f
                else -> if (compact) 46f else 82f
            }
            val targetTy = when (slot) {
                0 -> if (compact) -4f else -8f
                1 -> if (compact) 2f else 4f
                2 -> if (compact) 8f else 14f
                else -> if (compact) 14f else 24f
            }
            val targetScale = when (slot) {
                0 -> 1.0f
                1 -> 0.94f
                2 -> 0.88f
                else -> 0.82f
            }

            val reduceEffects = LocalReduceEffects.current
            val rot by animateFloatAsState(
                targetValue = targetAngle,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 220f),
                label = "fanRot$cardIdx",
            )
            val tx by animateFloatAsState(
                targetValue = targetTx,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.76f, stiffness = 220f),
                label = "fanTx$cardIdx",
            )
            val ty by animateFloatAsState(
                targetValue = targetTy,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.76f, stiffness = 220f),
                label = "fanTy$cardIdx",
            )
            val sc by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 240f),
                label = "fanSc$cardIdx",
            )
            val cornerRadius = if (compact) 20.dp else 28.dp
            val shape = RoundedCornerShape(cornerRadius)

            Box(
                modifier = Modifier
                    .zIndex((cards.size - slot).toFloat())
                    .size(cardW, cardH)
                    .graphicsLayer {
                        translationX = tx.dp.toPx()
                        translationY = ty.dp.toPx()
                        rotationZ = rot
                        scaleX = sc
                        scaleY = sc
                        transformOrigin = TransformOrigin(0.5f, 0.88f)
                    }
                    .then(
                        if (reduceEffects) Modifier
                        else Modifier.shadow(
                            elevation = (12 - slot * 2).coerceAtLeast(2).dp,
                            shape = shape,
                            ambientColor = Color.Black.copy(alpha = 0.18f),
                            spotColor = Color.Black.copy(alpha = 0.24f),
                        ),
                    )
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(spec.primary, spec.secondary),
                            start = Offset(0f, 0f),
                            end = Offset(450f, 620f),
                        ),
                    )
                    .border(1.2.dp, spec.rim.copy(alpha = 0.78f), shape)
                    .clickable {
                        if (slot == 0 && onFrontCardClick != null) {
                            onFrontCardClick(spec.id)
                        } else {
                            frontIndex = (frontIndex + 1) % cards.size
                        }
                    },
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.10f),
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(300f, 450f),
                            ),
                        ),
                )
                if (showLabels && slot == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (compact) 12.dp else 18.dp),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = 3.dp),
                        ) {
                            Text(
                                "0${spec.id + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
                        Text(
                            spec.title,
                            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!compact) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                spec.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
