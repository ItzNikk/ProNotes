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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.kyant.shapes.Capsule
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioContextMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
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
    val base = LocalCornerRoundness.current.value
    val radius = (base + offsetDp).coerceIn(8f, 32f)
    return RoundedCornerShape(radius.dp)
}

@Composable
fun appPillShape(): Shape {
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
    containerColor: Color?,
    contentColor: Color?,
): Pair<Color, Color> {
    val base = containerColor ?: when (role) {
        SurfaceRole.Chrome, SurfaceRole.Popover -> scheme.surfaceContainerHigh
        SurfaceRole.Frost, SurfaceRole.Sheet -> scheme.surface
        SurfaceRole.Control, SurfaceRole.Capsule -> scheme.surfaceVariant
    }
    val bg = when {
        classicAppearance -> base.copy(alpha = 1f)
        role == SurfaceRole.Chrome || role == SurfaceRole.Popover -> {
            val a = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.88f else 0.95f
            if (base.alpha > a) base.copy(alpha = a) else base
        }
        else -> base
    }
    val fg = contentColor ?: readableSurfaceText(bg, scheme.onSurface)
    return bg to fg
}

internal fun Modifier.liquidGlassGlow(
    glow: Float,
    shape: Shape,
    color: Color,
    reduceEffects: Boolean,
    maxElevation: Dp = 10.dp,
    borderWidth: Dp = 0.dp,
): Modifier {
    if (glow <= 0.01f || reduceEffects) return this
    val withShadow = this.shadow(
        elevation = maxElevation * glow,
        shape = shape,
        clip = false,
        ambientColor = color.copy(alpha = 0.35f * glow),
        spotColor = color.copy(alpha = 0.35f * glow),
    )
    return if (borderWidth > 0.dp) {
        withShadow.border(borderWidth, color.copy(alpha = 0.28f * glow), shape)
    } else {
        withShadow
    }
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
    val useGlasmio = LocalLiquidGlassExperimental.current &&
        (role == SurfaceRole.Control || role == SurfaceRole.Capsule || role == SurfaceRole.Chrome ||
            role == SurfaceRole.Popover || role == SurfaceRole.Sheet)
    val (bg, fg) = resolveSurfaceColors(role, scheme, classic, containerColor, contentColor)

    if (useGlasmio) {
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        val glassGlow = LocalLiquidGlassGlow.current.coerceIn(0.0f, 1.0f)
        val tintedSurface = (containerColor ?: bg).let {
            it.copy(alpha = (it.alpha * glassTransparency).coerceIn(0.08f, 1f))
        }
        val glowMod = Modifier.liquidGlassGlow(
            glow = glassGlow,
            shape = shape,
            color = scheme.primary,
            reduceEffects = reduceEffects,
            maxElevation = 10.dp,
            borderWidth = 0.75.dp,
        )
        GlassSurface(
            modifier = modifier.then(glowMod),
            backdrop = LocalGlassBackdrop.current,
            shape = shape,
            navigationSurfaceColor = tintedSurface,
            emphasis = GlassEmphasis.Regular,
            enabled = enabled,
            sampleBackdrop = (role == SurfaceRole.Chrome || role == SurfaceRole.Popover) && !LocalInDialogWindow.current,
            onClick = onClick,
        ) {
            CompositionLocalProvider(LocalContentColor provides fg) {
                Box(Modifier.padding(contentPadding), content = content)
            }
        }
        return
    }

    val baseElevation = if (shadowElevation > 0.dp) shadowElevation else when (role) {
        SurfaceRole.Popover -> 12.dp
        SurfaceRole.Sheet -> 8.dp
        SurfaceRole.Chrome -> 4.dp
        SurfaceRole.Capsule, SurfaceRole.Control -> 2.dp
        else -> 0.dp
    }
    val effectiveElevation = if (reduceEffects) 0.dp else baseElevation
    val resolvedBorderColor = when {
        borderColor != null -> borderColor
        role == SurfaceRole.Chrome || role == SurfaceRole.Popover || role == SurfaceRole.Sheet ->
            scheme.outlineVariant.copy(alpha = 0.72f)
        else -> null
    }
    val stroke = resolvedBorderColor?.let { BorderStroke(0.85.dp, it) }

    val interactionSource = remember { MutableInteractionSource() }
    val pressModifier = if (onClick != null) {
        Modifier.tactilePressScale(interactionSource, enabled = enabled, pressedScale = 0.965f)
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
    val reduceEffects = LocalReduceEffects.current
    val bg = containerColor ?: if (hero) scheme.surfaceContainerHigh else scheme.surface
    val fg = readableSurfaceText(bg, scheme.onSurface)

    val glassEnabled = LocalLiquidGlassExperimental.current
    if (glassEnabled && hero) {
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        val glassGlow = LocalLiquidGlassGlow.current.coerceIn(0.0f, 1.0f)
        val tintedCard = (containerColor ?: bg).let {
            it.copy(alpha = (it.alpha * glassTransparency).coerceIn(0.08f, 1f))
        }
        val glowMod = Modifier.liquidGlassGlow(
            glow = glassGlow,
            shape = shape,
            color = scheme.primary,
            reduceEffects = reduceEffects,
            maxElevation = 10.dp,
            borderWidth = 0.75.dp,
        )
        GlassSurface(
            modifier = modifier.then(glowMod),
            backdrop = LocalGlassBackdrop.current,
            shape = shape,
            navigationSurfaceColor = tintedCard,
            emphasis = if (hero) GlassEmphasis.Prominent else GlassEmphasis.Regular,
            sampleBackdrop = !LocalInDialogWindow.current,
            onClick = onClick,
        ) {
            CompositionLocalProvider(LocalContentColor provides fg) {
                Column(Modifier.padding(contentPadding), content = content)
            }
        }
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    val cardMod = modifier
        .then(if (onClick != null) Modifier.tactilePressScale(interactionSource, pressedScale = 0.985f) else Modifier)
        .then(if (!reduceEffects) Modifier.shadow(if (hero) 4.dp else 1.dp, shape, clip = false) else Modifier)
        .clip(shape)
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
        shape = shape,
        color = if (glassEnabled) bg.copy(alpha = bg.alpha * LocalLiquidGlassTransparency.current) else bg,
        contentColor = fg,
        border = BorderStroke(1.dp, scheme.outlineVariant),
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
    AppSurface(
        modifier = modifier,
        role = SurfaceRole.Popover,
        shape = shape,
        shadowElevation = if (reduceEffects) 0.dp else 18.dp,
        borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (reduceEffects) 0.18f else 0.08f),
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
        val display = view.display ?: return@SideEffect
        val bestMode = display.supportedModes.maxByOrNull { it.refreshRate }
        if (bestMode != null && bestMode.refreshRate > 61f) {
            val lp = window.attributes
            if (lp.preferredDisplayModeId != bestMode.modeId || lp.preferredRefreshRate != bestMode.refreshRate) {
                lp.preferredDisplayModeId = bestMode.modeId
                lp.preferredRefreshRate = bestMode.refreshRate
                window.attributes = lp
            }
        }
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
    val enterProgress = remember { androidx.compose.animation.core.Animatable(if (reduceMotion) 1f else 0f) }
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
        if (reduceMotion) {
            onDismissRequest()
            return
        }
        dismissing = true
        scope.launch {
            enterProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 155, easing = androidx.compose.animation.core.FastOutLinearInEasing),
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
            if (reduceMotion) enterProgress.snapTo(1f)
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
                            alpha = (p / 0.72f).coerceIn(0f, 1f)
                            val s = 0.28f + 0.72f * p
                            scaleX = s
                            scaleY = s
                            transformOrigin = anchorSnapshot.first
                            translationX = (1f - p) * anchorSnapshot.second * 0.34f
                            translationY = (1f - p) * anchorSnapshot.third * 0.34f
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (title != null) {
                            CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                            ) {
                                Box(Modifier.fillMaxWidth()) { title() }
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
 * Primary rounded pill button. When experimental Liquid Glass is enabled in Settings, delegates
 * directly to prebuilt [GlasmioButton] / [GlassSurface]; otherwise uses clean Material 3 styling.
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
    val reduceEffects = LocalReduceEffects.current
    val useGlasmio = LocalLiquidGlassExperimental.current
    val activeTint = tint ?: scheme.primary
    val fg = when {
        selected -> if (contrastRatio(activeTint, Color(0xFF0F172A)) > contrastRatio(activeTint, Color.White)) Color(0xFF0F172A) else Color.White
        tint != null && !dark -> lerp(tint, scheme.onSurface, 0.35f)
        tint != null && dark -> lerp(tint, Color.White, 0.52f)
        else -> scheme.onSurface
    }

    if (useGlasmio) {
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        val glassGlow = LocalLiquidGlassGlow.current.coerceIn(0.0f, 1.0f)
        val navColor = when {
            selected -> activeTint.copy(alpha = (0.55f + 0.45f * glassTransparency).coerceIn(0.25f, 1f))
            tint != null -> tint.copy(alpha = ((if (dark) 0.28f else 0.18f) * glassTransparency).coerceIn(0.06f, 0.65f))
            else -> null
        }
        val glowMod = Modifier.liquidGlassGlow(
            glow = glassGlow,
            shape = Capsule(),
            color = activeTint,
            reduceEffects = reduceEffects,
            maxElevation = 8.dp,
        )
        val sample = selected && !LocalInDialogWindow.current
        if (onClick != null) {
            GlasmioButton(
                onClick = onClick,
                modifier = modifier.then(glowMod),
                backdrop = LocalGlassBackdrop.current,
                navigationSurfaceColor = navColor,
                emphasis = if (selected) GlassEmphasis.Prominent else GlassEmphasis.Regular,
                sampleBackdrop = sample,
                size = GlasmioButtonSize.Medium,
            ) {
                CompositionLocalProvider(LocalContentColor provides fg) {
                    content()
                }
            }
        } else {
            GlassSurface(
                modifier = modifier.then(glowMod),
                backdrop = LocalGlassBackdrop.current,
                shape = Capsule(),
                navigationSurfaceColor = navColor,
                emphasis = if (selected) GlassEmphasis.Prominent else GlassEmphasis.Regular,
                sampleBackdrop = sample,
            ) {
                Row(
                    modifier = Modifier.padding(contentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CompositionLocalProvider(LocalContentColor provides fg) {
                        content()
                    }
                }
            }
        }
        return
    }

    val bg by animateColorAsState(
        targetValue = when {
            selected -> activeTint
            tint != null -> tint.copy(alpha = if (dark) 0.22f else 0.14f)
            else -> scheme.surfaceVariant
        },
        animationSpec = ProMotion.quickTween(reduceMotion, 150),
        label = "pillBg",
    )
    val shape = appPillShape()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && onClick != null && !reduceMotion) 0.955f else 1f,
        animationSpec = ProMotion.snappySpring(reduceMotion, perfMode, motionStyle),
        label = "pillScale",
    )
    val borderCol by animateColorAsState(
        targetValue = when {
            selected -> activeTint
            tint != null -> tint.copy(alpha = 0.40f)
            else -> scheme.outlineVariant.copy(alpha = 0.65f)
        },
        animationSpec = ProMotion.quickTween(reduceMotion, 150),
        label = "pillBorder",
    )
    Row(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .then(
                if (!reduceEffects) {
                    Modifier.shadow(
                        elevation = if (selected) 4.dp else 1.dp,
                        shape = shape,
                        ambientColor = if (selected) activeTint.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.10f),
                        spotColor = if (selected) activeTint.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.10f),
                    )
                } else Modifier,
            )
            .clip(shape)
            .background(bg)
            .border(1.dp, borderCol, shape)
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
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            content()
        }
    }
}

/** Shared button wrapper: uses prebuilt [GlasmioButton] when experimental Liquid Glass is enabled, else Material [androidx.compose.material3.Button]. */
@Composable
fun AppActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    if (LocalLiquidGlassExperimental.current) {
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        val glassGlow = LocalLiquidGlassGlow.current.coerceIn(0.0f, 1.0f)
        val scheme = MaterialTheme.colorScheme
        val glowColor = if (destructive) scheme.error else scheme.primary
        val glowMod = Modifier.liquidGlassGlow(
            glow = glassGlow,
            shape = CircleShape,
            color = glowColor,
            reduceEffects = LocalReduceEffects.current,
            maxElevation = 8.dp,
        )
        GlasmioButton(
            onClick = onClick,
            modifier = modifier
                .then(glowMod)
                .graphicsLayer { alpha = (0.65f + 0.35f * glassTransparency).coerceIn(0.65f, 1f) },
            backdrop = LocalGlassBackdrop.current,
            enabled = enabled,
            emphasis = if (outlined) GlassEmphasis.Regular else GlassEmphasis.Prominent,
            sampleBackdrop = !LocalInDialogWindow.current,
            destructive = destructive,
            content = content,
        )
    } else if (outlined) {
        androidx.compose.material3.OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = CircleShape,
            content = content,
        )
    } else {
        androidx.compose.material3.Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = CircleShape,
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
    AnimatedGradientText(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        durationMs = 2200,
        pulseAlpha = true,
    )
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
    val softHazeStyle = remember {
        HazeStyle(
            backgroundColor = Color.Transparent,
            tints = emptyList(),
            blurRadius = 8.dp,
            noiseFactor = 0f,
        )
    }
    val peakAlpha = if (liveBlur) 0.24f else 0.56f
    val gradient = remember(surfaceColor, top, peakAlpha) {
        if (top) {
            Brush.verticalGradient(
                0.00f to surfaceColor.copy(alpha = peakAlpha),
                0.28f to surfaceColor.copy(alpha = peakAlpha * 0.68f),
                0.56f to surfaceColor.copy(alpha = peakAlpha * 0.30f),
                0.82f to surfaceColor.copy(alpha = peakAlpha * 0.08f),
                1.00f to Color.Transparent,
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.22f to surfaceColor.copy(alpha = peakAlpha * 0.08f),
                0.50f to surfaceColor.copy(alpha = peakAlpha * 0.30f),
                0.78f to surfaceColor.copy(alpha = peakAlpha * 0.68f),
                1.00f to surfaceColor.copy(alpha = peakAlpha),
            )
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .then(
                if (liveBlur) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = softHazeStyle,
                    ) {
                        if (Build.VERSION.SDK_INT >= 35) {
                            progressive = HazeProgressive.verticalGradient(
                                startIntensity = if (top) 0.55f else 0f,
                                endIntensity = if (top) 0f else 0.55f,
                                preferPerformance = true,
                            )
                        }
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
                if (active) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = softHazeStyle,
                    ) {
                        if (Build.VERSION.SDK_INT >= 35) {
                            progressive = HazeProgressive.verticalGradient(
                                startIntensity = 0.52f,
                                endIntensity = 0f,
                                preferPerformance = true,
                            )
                        }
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
    AppPill(
        modifier = modifier,
        selected = selected,
        tint = tint,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AppToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalLiquidGlassExperimental.current) {
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        val glassGlow = LocalLiquidGlassGlow.current.coerceIn(0.0f, 1.0f)
        val reduceEffects = LocalReduceEffects.current
        val glowMod = if (checked && enabled) {
            Modifier.liquidGlassGlow(
                glow = glassGlow * 0.7f,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                reduceEffects = reduceEffects,
                maxElevation = 8.dp,
            )
        } else {
            Modifier
        }
        GlasmioSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier
                .then(glowMod)
                .graphicsLayer { alpha = (0.72f + 0.28f * glassTransparency).coerceIn(0.72f, 1f) },
            enabled = enabled,
            backdrop = LocalGlassBackdrop.current,
        )
        return
    }

    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val perfMode = LocalPerformanceMode.current
    val motionStyle = LocalMotionStyle.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = ProMotion.snappySpring(reduceMotion, perfMode, motionStyle),
        label = "toggleThumbPos",
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> scheme.primary.copy(alpha = 0.38f)
            !enabled -> scheme.surfaceVariant.copy(alpha = 0.55f)
            checked -> scheme.primary
            else -> scheme.surfaceVariant
        },
        animationSpec = ProMotion.quickTween(reduceMotion, 160),
        label = "toggleTrackColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) scheme.primary.copy(alpha = 0.35f) else scheme.outlineVariant.copy(alpha = 0.72f),
        animationSpec = ProMotion.quickTween(reduceMotion, 160),
        label = "toggleBorderColor",
    )
    val thumbStretch by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 1.18f else 1f,
        animationSpec = ProMotion.snappySpring(reduceMotion, perfMode, motionStyle),
        label = "toggleStretch",
    )
    val thumbWidthDp = 22.dp
    val trackWidthDp = 48.dp
    val trackHeightDp = 28.dp
    val padDp = 3.dp
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .size(width = trackWidthDp, height = trackHeightDp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.9.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(padDp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(thumbWidthDp)
                .graphicsLayer {
                    val travelPx = with(density) { (trackWidthDp - padDp * 2 - thumbWidthDp).toPx() }
                    translationX = travelPx * thumbProgress
                    scaleX = thumbStretch
                    scaleY = if (pressed && enabled && !reduceMotion) 0.94f else 1f
                }
                .shadow(if (enabled) 2.5.dp else 0.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(if (checked) scheme.onPrimary else Color.White),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbProgress > 0.35f) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .graphicsLayer {
                            val a = ((thumbProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
                            alpha = a
                            scaleX = a
                            scaleY = a
                        }
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.85f)),
                )
            }
        }
    }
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
    if (LocalLiquidGlassExperimental.current) {
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        val glassGlow = LocalLiquidGlassGlow.current.coerceIn(0.0f, 1.0f)
        val glowMod = if (enabled) {
            Modifier.liquidGlassGlow(
                glow = glassGlow * 0.55f,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                reduceEffects = LocalReduceEffects.current,
                maxElevation = 6.dp,
            )
        } else {
            Modifier
        }
        GlasmioSlider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .then(glowMod)
                .graphicsLayer { alpha = (0.75f + 0.25f * glassTransparency).coerceIn(0.75f, 1f) },
            valueRange = valueRange,
            enabled = enabled,
            backdrop = LocalGlassBackdrop.current,
        )
        return
    }

    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val dragged by interaction.collectIsDraggedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val active = dragged || pressed
    val reduceMotion = LocalReduceMotion.current

    val thumbScale by animateFloatAsState(
        targetValue = if (active) 1.24f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "sliderThumbScale",
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (active) 0.24f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(140),
        label = "sliderHalo",
    )
    val trackHeightDp by animateDpAsState(
        targetValue = if (active) 8.dp else 6.dp,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "sliderTrackH",
    )
    val accentStart = scheme.primary
    val accentEnd = scheme.tertiary
    val inactiveTrack = scheme.onSurface.copy(alpha = if (enabled) 0.12f else 0.06f)

    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        enabled = enabled,
        modifier = modifier,
        interactionSource = interaction,
        thumb = {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (haloAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                scaleX = thumbScale
                                scaleY = thumbScale
                            }
                            .clip(CircleShape)
                            .background(accentStart.copy(alpha = haloAlpha)),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = thumbScale
                            scaleY = thumbScale
                        }
                        .shadow(if (active) 6.dp else 3.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.5.dp, if (enabled) accentStart else scheme.outline, CircleShape),
                )
            }
        },
        track = { sliderState ->
            val rangeSpan = (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(1e-5f)
            val fraction = ((sliderState.value - sliderState.valueRange.start) / rangeSpan).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackHeightDp),
                ) {
                    val h = size.height
                    val radius = h / 2f
                    drawRoundRect(
                        color = inactiveTrack,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                    )
                    val fillW = (size.width * fraction).coerceAtLeast(h.coerceAtMost(size.width))
                    if (fraction > 0.002f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = if (enabled) listOf(accentStart, accentEnd) else listOf(scheme.outline, scheme.outline),
                                startX = 0f,
                                endX = size.width.coerceAtLeast(1f),
                            ),
                            size = androidx.compose.ui.geometry.Size(fillW, h),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                        )
                    }
                }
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
                color = scheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(0.75.dp, scheme.primary.copy(alpha = 0.25f)),
            ) {
                Text(
                    valueText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        AppSlider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@Composable
fun AppSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val track = scheme.surfaceVariant
    val pillBg = scheme.surfaceContainerHigh
    val shape = appPillShape()
    val reduceMotion = LocalReduceMotion.current
    val perfMode = LocalPerformanceMode.current
    val motionStyle = LocalMotionStyle.current
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val animatedIndex by animateFloatAsState(
        targetValue = clampedIndex.toFloat(),
        animationSpec = ProMotion.snappySpring(reduceMotion, perfMode, motionStyle),
        label = "segThumb",
    )
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(track)
            .selectableGroup()
            .padding(3.dp),
    ) {
        val count = options.size
        val gap = 3.dp
        val segWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(1.dp)
        val density = LocalDensity.current
        // Smooth GPU-sliding active pill indicator
        Box(
            modifier = Modifier
                .width(segWidth)
                .height(44.dp)
                .graphicsLayer {
                    val stepPx = with(density) { (segWidth + gap).toPx() }
                    translationX = animatedIndex * stepPx
                }
                .then(
                    if (!LocalReduceEffects.current) {
                        Modifier.shadow(2.dp, shape, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.14f))
                    } else Modifier,
                )
                .clip(shape)
                .background(pillBg)
                .border(0.75.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            options.forEachIndexed { i, label ->
                val sel = i == clampedIndex
                val textColor by animateColorAsState(
                    targetValue = if (sel) scheme.onSurface else scheme.onSurfaceVariant,
                    animationSpec = ProMotion.quickTween(reduceMotion, 130),
                    label = "segText$i",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .selectable(selected = sel, role = Role.Tab, onClick = { onSelect(i) })
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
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
    val onClick: () -> Unit,
)

private val ContextMenuShape = RoundedCornerShape(18.dp)
private val ContextMenuRowShape = RoundedCornerShape(11.dp)

/**
 * Applies native Android 12+ blur-behind to a Compose Popup window and requests high refresh
 * rate so scrolling and menu transitions stay locked at 120Hz without jank.
 */
@Composable
internal fun ApplySmoothBlurredPopupWindow(enableBlur: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enableBlur) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val root = view.rootView
                val lp = root.layoutParams as? android.view.WindowManager.LayoutParams
                if (lp != null) {
                    val wm = view.context.getSystemService(android.content.Context.WINDOW_SERVICE) as? android.view.WindowManager
                    var changed = false
                    if (enableBlur) {
                        if ((lp.flags and android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND) == 0) {
                            lp.flags = lp.flags or android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                            changed = true
                        }
                        if (lp.blurBehindRadius != 32) {
                            lp.blurBehindRadius = 32
                            changed = true
                        }
                    }
                    if (changed && root.isAttachedToWindow) {
                        wm?.updateViewLayout(root, lp)
                    }
                }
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
) {
    var mounted by remember { mutableStateOf(expanded) }
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    val scrollStacking = LocalScrollStacking.current
    val progress = remember { Animatable(if (expanded) 1f else 0f) }

    LaunchedEffect(expanded, reduceMotion) {
        if (expanded) {
            mounted = true
            if (reduceMotion) {
                progress.snapTo(1f)
            } else {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 620f,
                    ),
                )
            }
        } else if (mounted) {
            if (reduceMotion) {
                progress.snapTo(0f)
            } else {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(145, easing = FastOutSlowInEasing),
                )
            }
            mounted = false
        }
    }

    if (!mounted && !expanded) return

    if (LocalLiquidGlassExperimental.current) {
        val density = LocalDensity.current
        val scheme = MaterialTheme.colorScheme
        val isDark = scheme.background.luminance() < 0.45f
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        val glassGlow = LocalLiquidGlassGlow.current.coerceIn(0.0f, 1.0f)
        val yOffsetPx = remember(density, showCaret) {
            with(density) { (if (showCaret) 38.dp else 44.dp).roundToPx() }
        }
        val menuShape = remember { RoundedCornerShape(18.dp) }
        val glassBg = remember(isDark, reduceEffects, glassTransparency, scheme.surfaceContainerHigh) {
            when {
                reduceEffects -> scheme.surfaceContainerHigh
                isDark -> Color(0xFF0E1320).copy(alpha = (0.72f + 0.22f * glassTransparency).coerceIn(0.72f, 0.94f))
                else -> Color(0xFFF8FAFF).copy(alpha = (0.76f + 0.20f * glassTransparency).coerceIn(0.76f, 0.96f))
            }
        }
        val borderCol = remember(isDark, glassGlow) {
            if (isDark) Color.White.copy(alpha = (0.16f + 0.14f * glassGlow).coerceIn(0.16f, 0.30f))
            else Color.White.copy(alpha = (0.55f + 0.25f * glassGlow).coerceIn(0.55f, 0.80f))
        }
        val glowMod = Modifier.liquidGlassGlow(
            glow = glassGlow * 0.85f,
            shape = menuShape,
            color = scheme.primary,
            reduceEffects = reduceEffects,
            maxElevation = 10.dp,
            borderWidth = 0.75.dp,
        )
        Popup(
            alignment = Alignment.TopEnd,
            offset = IntOffset(0, yOffsetPx),
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = true),
        ) {
            ApplySmoothBlurredPopupWindow(enableBlur = !reduceEffects)
            var actionFired by remember(expanded) { mutableStateOf(false) }
            val menuBoundsHolder = remember { AnchorBoundsHolder() }
            Surface(
                shape = menuShape,
                color = glassBg,
                border = BorderStroke(0.75.dp, borderCol),
                shadowElevation = if (reduceEffects) 6.dp else 12.dp,
                modifier = modifier
                    .widthIn(min = 216.dp, max = 264.dp)
                    .heightIn(max = 360.dp)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            val size = coords.size
                            if (size.width > 0 && size.height > 0 && menuBoundsHolder.rect == null) {
                                val pos = coords.localToWindow(Offset.Zero)
                                menuBoundsHolder.rect = Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height)
                            }
                        }
                    }
                    .then(glowMod)
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1f)
                        alpha = (p / 0.65f).coerceIn(0f, 1f)
                        val sc = 0.22f + 0.78f * p
                        scaleX = sc
                        scaleY = sc
                        val a = anchorBoundsInWindow
                        val m = menuBoundsHolder.rect
                        val pivotX: Float
                        val pivotY: Float
                        val dx: Float
                        val dy: Float
                        if (a != null && m != null && m.width > 1f && m.height > 1f) {
                            pivotX = ((a.center.x - m.left) / m.width).coerceIn(0.04f, 0.96f)
                            pivotY = ((a.center.y - m.top) / m.height).coerceIn(0f, 1f)
                            dx = (a.center.x - m.center.x) * 0.22f
                            dy = (a.center.y - m.center.y) * 0.22f
                        } else {
                            pivotX = 0.92f
                            pivotY = 0f
                            dx = 0f
                            dy = -22f
                        }
                        translationX = (1f - p) * dx
                        translationY = (1f - p) * dy
                        transformOrigin = TransformOrigin(pivotX, pivotY)
                        compositingStrategy = CompositingStrategy.Offscreen
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                ) {
                    items.forEach { item ->
                        val itemColor = when {
                            !item.enabled -> scheme.onSurface.copy(alpha = 0.38f)
                            item.destructive -> scheme.error
                            item.selected -> scheme.primary
                            else -> scheme.onSurface
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.enabled) {
                                    if (!actionFired) {
                                        actionFired = true
                                        onDismissRequest()
                                        item.onClick()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (item.icon != null) {
                                Box(
                                    modifier = Modifier.size(18.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CompositionLocalProvider(LocalContentColor provides itemColor) {
                                        item.icon.invoke()
                                    }
                                }
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = itemColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (item.selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.45f
    val density = LocalDensity.current
    val yOffsetPx = remember(density, showCaret) { with(density) { (if (showCaret) 38.dp else 44.dp).roundToPx() } }
    val bottomInsetPx = remember(density) { with(density) { 8.dp.toPx() } }
    val itemGapPx = remember(density) { with(density) { 3.dp.toPx() } }
    val peekStepPx = remember(density) { with(density) { 5.dp.toPx() } }

    // Frosted translucent surface with subtle ambient glass rim
    val glassBg = remember(isDark, reduceEffects, scheme.surfaceContainerHigh) {
        when {
            reduceEffects -> scheme.surfaceContainerHigh
            isDark -> Color(0xDC0B0D14)
            else -> Color(0xEAF8FAFF)
        }
    }
    val rowBg = remember(isDark) {
        if (isDark) Color(0xFF141824).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.76f)
    }
    val borderCol = remember(isDark, scheme.outlineVariant) {
        if (isDark) Color.White.copy(alpha = 0.13f) else scheme.outlineVariant.copy(alpha = 0.55f)
    }
    val topHighlight = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.90f)
    }
    val selectedRowBg = remember { ProButtonPalette.ElectricBlue.copy(alpha = 0.16f) }
    val disabledColor = scheme.onSurface.copy(alpha = 0.38f)

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, yOffsetPx),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        ApplySmoothBlurredPopupWindow(enableBlur = !reduceEffects)
        val listState = rememberLazyListState()
        val canScrollDown by remember(listState) { derivedStateOf { listState.canScrollForward } }
        var actionFired by remember(expanded) { mutableStateOf(false) }
        val stackEnabled = scrollStacking && items.size >= 2
        val menuBoundsHolder = remember { AnchorBoundsHolder() }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = modifier
                .width(238.dp)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        val size = coords.size
                        if (size.width > 0 && size.height > 0 && menuBoundsHolder.rect == null) {
                            val pos = coords.localToWindow(Offset.Zero)
                            menuBoundsHolder.rect = Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height)
                        }
                    }
                }
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    alpha = (p / 0.65f).coerceIn(0f, 1f)
                    val sc = 0.22f + 0.78f * p
                    scaleX = sc
                    scaleY = sc
                    val a = anchorBoundsInWindow
                    val m = menuBoundsHolder.rect
                    val pivotX: Float
                    val pivotY: Float
                    val dx: Float
                    val dy: Float
                    if (a != null && m != null && m.width > 1f && m.height > 1f) {
                        pivotX = ((a.center.x - m.left) / m.width).coerceIn(0.04f, 0.96f)
                        pivotY = ((a.center.y - m.top) / m.height).coerceIn(0f, 1f)
                        dx = (a.center.x - m.center.x) * 0.22f
                        dy = (a.center.y - m.center.y) * 0.22f
                    } else {
                        pivotX = 0.92f
                        pivotY = 0f
                        dx = 0f
                        dy = -22f
                    }
                    translationX = (1f - p) * dx
                    translationY = (1f - p) * dy
                    transformOrigin = TransformOrigin(pivotX, pivotY)
                    compositingStrategy = CompositingStrategy.Offscreen
                },
        ) {
            if (showCaret) {
                Canvas(
                    modifier = Modifier
                        .padding(end = caretEndPadding)
                        .size(width = 18.dp, height = 8.dp),
                ) {
                    val tri = Path().apply {
                        moveTo(0f, size.height + 1f)
                        lineTo(size.width * 0.5f, 0f)
                        lineTo(size.width, size.height + 1f)
                        close()
                    }
                    drawPath(tri, glassBg)
                    val strokePath = Path().apply {
                        moveTo(0.5f, size.height)
                        lineTo(size.width * 0.5f, 0.5f)
                        lineTo(size.width - 0.5f, size.height)
                    }
                    drawPath(
                        strokePath,
                        borderCol,
                        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 288.dp)
                        .shadow(
                            elevation = if (reduceEffects) 2.dp else 14.dp,
                            shape = ContextMenuShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.16f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.22f),
                        )
                        .clip(ContextMenuShape)
                        .background(glassBg)
                        .background(
                            remember(topHighlight, isDark) {
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to topHighlight,
                                        0.18f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = if (isDark) 0.20f else 0.04f),
                                    ),
                                )
                            },
                        )
                        .border(BorderStroke(1.dp, borderCol), ContextMenuShape),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(
                            top = 7.dp,
                            bottom = if (canScrollDown) 14.dp else 7.dp,
                            start = 6.dp,
                            end = 6.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        itemsIndexed(items, key = { idx, it -> "${idx}_${it.label}" }) { idx, item ->
                            val color = when {
                                !item.enabled -> disabledColor
                                item.destructive -> scheme.error
                                item.selected -> ProButtonPalette.ElectricBlue
                                else -> scheme.onSurface
                            }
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
                                    .heightIn(min = 42.dp)
                                    .clip(ContextMenuRowShape)
                                    .background(
                                        when {
                                            item.selected -> selectedRowBg
                                            stackEnabled -> rowBg
                                            else -> Color.Transparent
                                        },
                                    )
                                    .clickable(enabled = item.enabled) {
                                        if (!actionFired) {
                                            actionFired = true
                                            onDismissRequest()
                                            item.onClick()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                when {
                                    item.iconVector != null -> {
                                        Icon(
                                            imageVector = item.iconVector,
                                            contentDescription = null,
                                            tint = color,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    item.icon != null -> {
                                        CompositionLocalProvider(LocalContentColor provides color) {
                                            item.icon.invoke()
                                        }
                                    }
                                }
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = color,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (item.selected) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = ProButtonPalette.ElectricBlue,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Soft frosted fade along the bottom edge while more stacked items lie below (never at top)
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

                // Bottom-only stacked deck layers peeking neatly beneath EVERY dropdown (never at top)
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
        }
    }
}

internal class AnchorBoundsHolder(var rect: Rect? = null)

@Composable
fun AppMenuButton(
    items: List<AppMenuItem>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    role: SurfaceRole = SurfaceRole.Control,
    shape: Shape = appPillShape(),
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    buttonContent: @Composable BoxScope.() -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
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
                .onGloballyPositioned { if (it.isAttached) anchorHolder.rect = it.boundsInWindow() }
                .graphicsLayer { scaleX = openScale; scaleY = openScale },
            onClick = {
                val now = android.os.SystemClock.uptimeMillis()
                if (expanded) {
                    expanded = false
                    lastDismissMs = now
                } else if (now - lastDismissMs > 180L) {
                    expanded = true
                }
            },
            onClickLabel = contentDescription,
            content = buttonContent,
        )
        AppContextMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                lastDismissMs = android.os.SystemClock.uptimeMillis()
            },
            items = items,
            caretEndPadding = 12.dp,
            anchorBoundsInWindow = anchorHolder.rect,
        )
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
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { if (it.isAttached) anchorHolder.rect = it.boundsInWindow() }
                .clip(RoundedCornerShape(12.dp))
                .background(rowBg)
                .clickable { expanded = !expanded }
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
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (expanded) 0.16f else 0.09f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRot },
            )
        }
        AppContextMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            caretEndPadding = 16.dp,
            anchorBoundsInWindow = anchorHolder.rect,
            items = options.mapIndexed { idx, opt ->
                AppMenuItem(
                    label = opt,
                    selected = opt == value,
                    onClick = { onPick(idx) },
                )
            },
        )
    }
}

@Immutable
data class AppTabItem(
    val label: String,
    val icon: (@Composable () -> Unit)? = null,
)

@Composable
fun AppNavigationBar(
    tabs: List<AppTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    applyBottomInset: Boolean = false,
) {
    val navPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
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
            shadowElevation = 10.dp,
            contentPadding = PaddingValues(6.dp),
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { idx, tab ->
                    val accent = listOf(ProButtonPalette.ElectricBlue, ProButtonPalette.MintTeal, ProButtonPalette.Violet, ProButtonPalette.WarmAmber, MaterialTheme.colorScheme.error)[idx % 5]
                    AppPill(
                        selected = idx == selectedIndex,
                        tint = accent,
                        onClick = { onSelect(idx) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        if (tab.icon != null) {
                            tab.icon.invoke()
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(tab.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerColor = if (LocalLiquidGlassExperimental.current) {
        val glassTransparency = LocalLiquidGlassTransparency.current.coerceIn(0.1f, 1.0f)
        scheme.surface.copy(alpha = (0.78f + 0.20f * glassTransparency).coerceIn(0.75f, 0.98f))
    } else {
        scheme.surface
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = containerColor,
        contentColor = scheme.onSurface,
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

    LaunchedEffect(autoCycle, cards.size) {
        if (!autoCycle || cards.size <= 1) return@LaunchedEffect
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

            val reduceMotion = LocalReduceMotion.current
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
