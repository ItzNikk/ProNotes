package com.pronotes.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.AccentColor

/**
 * CompositionLocal toggling the experimental "Studio Prism" whole-app UI refresh.
 *
 * Inspired by Google's AI-era visual identity:
 * - Calm 60/30/10 neutral canvases paired with luminous spectral "energy" cues
 * - Editorial serif headlines mixed cleanly with crisp humanist sans-serif controls & tabular numbers
 * - Playful yet professional jewel-tone color coding across Library, Editor, Reader, and Settings
 * - Calmer, connected motion with neighbor wave bounce disabled
 */
val LocalStudioPrismUi = compositionLocalOf { false }

@Immutable
object StudioPrism {
    // 10% curated spectral accents (Light / Dark optically balanced pairs)
    val CobaltLight = Color(0xFF2B6EF2)
    val CobaltDark = Color(0xFF70A4FF)

    val PeriwinkleLight = Color(0xFF6B5CFF)
    val PeriwinkleDark = Color(0xFFA799FF)

    val SkyLight = Color(0xFF0284C7)
    val SkyDark = Color(0xFF56D4F5)

    val AmberLight = Color(0xFFD97706)
    val AmberDark = Color(0xFFFCD34D)

    val EmeraldLight = Color(0xFF059669)
    val EmeraldDark = Color(0xFF34D399)

    val CoralLight = Color(0xFFE11D48)
    val CoralDark = Color(0xFFFB7185)

    val TangerineLight = Color(0xFFEA580C)
    val TangerineDark = Color(0xFFFB923C)

    val BerryLight = Color(0xFFC026D3)
    val BerryDark = Color(0xFFE879F9)

    val MintLight = Color(0xFF0D9488)
    val MintDark = Color(0xFF2DD4BF)

    // 60% Neutral Canvas + 30% Structural Surfaces
    val LightCanvas = Color(0xFFF7F6FB)
    val LightSurface = Color(0xFFFFFFFF)
    val LightContainer = Color(0xFFF0EEF8)
    val LightContainerHigh = Color(0xFFFAF9FE)
    val LightOutline = Color(0xFFDCD8EC)
    val LightInk = Color(0xFF151624)
    val LightInkMuted = Color(0xFF5A5E75)

    val DarkCanvas = Color(0xFF0B0C14)
    val DarkSurface = Color(0xFF141624)
    val DarkContainer = Color(0xFF1C1F32)
    val DarkContainerHigh = Color(0xFF23273E)
    val DarkOutline = Color(0xFF303654)
    val DarkInk = Color(0xFFF5F5FC)
    val DarkInkMuted = Color(0xFFA7AEC8)

    fun cobalt(dark: Boolean): Color = if (dark) CobaltDark else CobaltLight
    fun periwinkle(dark: Boolean): Color = if (dark) PeriwinkleDark else PeriwinkleLight
    fun sky(dark: Boolean): Color = if (dark) SkyDark else SkyLight
    fun amber(dark: Boolean): Color = if (dark) AmberDark else AmberLight
    fun emerald(dark: Boolean): Color = if (dark) EmeraldDark else EmeraldLight
    fun coral(dark: Boolean): Color = if (dark) CoralDark else CoralLight
    fun tangerine(dark: Boolean): Color = if (dark) TangerineDark else TangerineLight
    fun berry(dark: Boolean): Color = if (dark) BerryDark else BerryLight
    fun mint(dark: Boolean): Color = if (dark) MintDark else MintLight

    /** Signature multi-spectrum jewel strip (not just blue!) used across borders, docks, and highlights. */
    fun energyColors(dark: Boolean): List<Color> = if (dark) {
        listOf(CoralDark, TangerineDark, AmberDark, EmeraldDark, SkyDark, PeriwinkleDark)
    } else {
        listOf(CoralLight, TangerineLight, AmberLight, EmeraldLight, SkyLight, PeriwinkleLight)
    }

    /** Playful 6-color cycle for dropdown icon badges, tags, and interactive cards. */
    fun paletteCycle(dark: Boolean): List<Color> = if (dark) {
        listOf(TangerineDark, BerryDark, MintDark, PeriwinkleDark, AmberDark, CoralDark)
    } else {
        listOf(TangerineLight, BerryLight, MintLight, PeriwinkleLight, AmberLight, CoralLight)
    }

    fun accentAt(index: Int, dark: Boolean): Color {
        val list = paletteCycle(dark)
        return list[Math.floorMod(index, list.size)]
    }

    /** Luminous multi-hue horizontal spectral gradient for Studio Prism borders & accent handles. */
    fun spectralBorderBrush(dark: Boolean, alpha: Float = 0.5f): Brush =
        Brush.horizontalGradient(energyColors(dark).map { it.copy(alpha = alpha) })

    /** Playful multi-hue editorial title gradient: warm plum-berry through periwinkle to tangerine/sky. */
    fun titleGradient(dark: Boolean, primary: Color): List<Color> = if (dark) {
        listOf(
            Color(0xFFFFD6E7),
            Color(0xFFC4B5FD),
            Color(0xFF7DD3FC),
            Color(0xFFFDE68A),
        )
    } else {
        listOf(
            Color(0xFFBE185D),
            Color(0xFF6D28D9),
            lerp(primary, SkyLight, 0.35f),
            Color(0xFFD97706),
        )
    }

    /** Sleek sculptural high-contrast solid surface for floating '+' and primary circular buttons. */
    fun sculpturalFabContainer(dark: Boolean): Color = if (dark) DarkInk else LightInk

    fun sculpturalFabContent(dark: Boolean): Color = if (dark) DarkCanvas else Color.White

    fun sculpturalFabBorder(dark: Boolean): Color =
        if (dark) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f)

    /** Vibrant multi-color gradient brush retained for legacy/accent highlights. */
    fun fabGradientBrush(dark: Boolean): Brush = Brush.linearGradient(
        colors = if (dark) {
            listOf(CoralDark, BerryDark, PeriwinkleDark)
        } else {
            listOf(CoralLight, BerryLight, PeriwinkleLight)
        },
    )

    /** Subtle translucent spectral border brush for floating chrome & active containers. */
    fun energyBorderBrush(dark: Boolean, alpha: Float = if (dark) 0.52f else 0.44f): Brush =
        Brush.linearGradient(
            colors = energyColors(dark).map { it.copy(alpha = alpha) },
        )

    /** Soft top-edge sheen for floating frosted glass docks and sheets. */
    fun chromeSheenBrush(dark: Boolean): Brush = Brush.horizontalGradient(
        colors = listOf(
            coral(dark).copy(alpha = if (dark) 0.22f else 0.16f),
            tangerine(dark).copy(alpha = if (dark) 0.18f else 0.13f),
            berry(dark).copy(alpha = if (dark) 0.20f else 0.14f),
            mint(dark).copy(alpha = if (dark) 0.18f else 0.13f),
            sky(dark).copy(alpha = if (dark) 0.18f else 0.13f),
        ),
    )

    /**
     * Google AI-era luminous energy aura border: calm periwinkle -> electric sky -> warm coral -> soft mint.
     * Used sparingly on high-focus floating surfaces (Quick Actions, ink cycle HUD, active morphs)
     * so calm frosted surfaces carry quiet luminous energy without noisy clutter.
     */
    fun aiEnergyAuraBrush(dark: Boolean, alpha: Float = if (dark) 0.72f else 0.56f): Brush =
        Brush.linearGradient(
            colors = if (dark) {
                listOf(
                    PeriwinkleDark.copy(alpha = alpha),
                    SkyDark.copy(alpha = alpha * 0.95f),
                    CoralDark.copy(alpha = alpha * 0.88f),
                    MintDark.copy(alpha = alpha * 0.90f),
                )
            } else {
                listOf(
                    PeriwinkleLight.copy(alpha = alpha),
                    SkyLight.copy(alpha = alpha * 0.92f),
                    CoralLight.copy(alpha = alpha * 0.85f),
                    MintLight.copy(alpha = alpha * 0.88f),
                )
            },
        )

    /** Soft luminous surface wash echoing Google's translucent AI-era layering over porcelain/obsidian glass. */
    fun aiAmbientSurfaceWash(dark: Boolean, accent: Color): Brush = Brush.linearGradient(
        colors = if (dark) {
            listOf(
                lerp(DarkSurface, accent, 0.14f).copy(alpha = 0.97f),
                DarkSurface.copy(alpha = 0.97f),
                lerp(DarkSurface, PeriwinkleDark, 0.10f).copy(alpha = 0.97f),
            )
        } else {
            listOf(
                lerp(LightSurface, accent, 0.09f).copy(alpha = 0.98f),
                LightSurface.copy(alpha = 0.98f),
                lerp(LightSurface, SkyLight, 0.06f).copy(alpha = 0.98f),
            )
        },
    )

    /** Google Material 3 Expressive tactile spring for floating chrome and morphing controls. */
    fun expressiveFloatSpring(): SpringSpec<Float> =
        spring(dampingRatio = 0.74f, stiffness = 480f)

    /** Google Material 3 Expressive shape-morph spring for corner radius transitions. */
    fun expressiveDpSpring(): SpringSpec<Dp> =
        spring(dampingRatio = 0.72f, stiffness = 500f)

    /** Contrasting M3 Expressive shape morph: idle circular pill morphs into a sculptural squircle when active. */
    fun morphingCornerDp(selected: Boolean, idleDp: Dp = 24.dp, activeDp: Dp = 15.dp): Dp =
        if (selected) activeDp else idleDp

    fun lightScheme(accent: AccentColor): ColorScheme {
        val seed = if (accent == AccentColor.GRAPHITE) CobaltLight else lerp(CobaltLight, Color(accent.argb), 0.55f)
        return lightColorScheme(
            primary = seed,
            onPrimary = Color.White,
            primaryContainer = lerp(seed, LightSurface, 0.84f),
            onPrimaryContainer = lerp(seed, Color(0xFF0E172A), 0.52f),
            secondary = PeriwinkleLight,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF2E1E78),
            tertiary = CoralLight,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFE4EC),
            onTertiaryContainer = Color(0xFF6B0F2A),
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = LightContainer,
            onSurfaceVariant = LightInkMuted,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFBFCFF),
            surfaceContainer = LightContainer,
            surfaceContainerHigh = LightContainerHigh,
            surfaceContainerHighest = Color(0xFFE4EAF7),
            outline = Color(0xFF94A3B8),
            outlineVariant = LightOutline,
            error = Color(0xFFDC2626),
        )
    }

    fun darkScheme(accent: AccentColor): ColorScheme {
        val seed = if (accent == AccentColor.GRAPHITE) CobaltDark else lerp(CobaltDark, Color(accent.argb), 0.42f)
        return darkColorScheme(
            primary = seed,
            onPrimary = Color(0xFF081020),
            primaryContainer = lerp(DarkSurface, seed, 0.28f),
            onPrimaryContainer = Color(0xFFEAF2FF),
            secondary = PeriwinkleDark,
            onSecondary = Color(0xFF140D33),
            secondaryContainer = Color(0xFF252042),
            onSecondaryContainer = Color(0xFFEDE9FE),
            tertiary = CoralDark,
            onTertiary = Color(0xFF3B0818),
            tertiaryContainer = Color(0xFF3A1826),
            onTertiaryContainer = Color(0xFFFFE4EC),
            background = DarkCanvas,
            onBackground = DarkInk,
            surface = DarkSurface,
            onSurface = DarkInk,
            surfaceVariant = DarkContainer,
            onSurfaceVariant = DarkInkMuted,
            surfaceContainerLowest = Color(0xFF080A10),
            surfaceContainerLow = Color(0xFF10131D),
            surfaceContainer = DarkContainer,
            surfaceContainerHigh = DarkContainerHigh,
            surfaceContainerHighest = Color(0xFF2A3148),
            outline = Color(0xFF5D6985),
            outlineVariant = DarkOutline,
            error = Color(0xFFF87171),
        )
    }
}

/**
 * Subtle Nothing-style micro dot-matrix pattern for Studio Prism hero cards and banners.
 */
@Composable
fun StudioPrismDotMatrix(
    color: Color,
    modifier: Modifier = Modifier,
    spacingDp: Float = 9f,
    radiusDp: Float = 1.15f,
) {
    Canvas(modifier = modifier) {
        val step = spacingDp.dp.toPx().coerceAtLeast(4f)
        val r = radiusDp.dp.toPx().coerceAtLeast(0.8f)
        var y = step * 0.5f
        while (y < size.height) {
            var x = step * 0.5f
            while (x < size.width) {
                drawCircle(color = color, radius = r, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

/**
 * Interactive preview card for Settings -> Look & Feel allowing users to toggle
 * the experimental Studio Prism UI refresh with an immediate miniature visual preview.
 */
@Composable
fun StudioPrismPreviewCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val borderBrush = if (enabled) {
        StudioPrism.energyBorderBrush(dark, alpha = if (dark) 0.78f else 0.65f)
    } else {
        Brush.linearGradient(listOf(scheme.outlineVariant, scheme.outlineVariant))
    }
    val cardFill = if (enabled) {
        if (dark) Color(0xFF161828) else Color(0xFFFFFFFF)
    } else {
        scheme.surfaceContainerLow
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(cardFill)
            .border(width = if (enabled) 1.5.dp else 1.dp, brush = borderBrush, shape = RoundedCornerShape(28.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Miniature luminous energy strip preview with subtle Nothing-style dot matrix
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = if (dark) {
                            listOf(Color(0xFF23162D), Color(0xFF1B1936), Color(0xFF14242C))
                        } else {
                            listOf(Color(0xFFFFF0F5), Color(0xFFF5EEFF), Color(0xFFECFDF7))
                        },
                    ),
                )
                .border(1.dp, StudioPrism.energyBorderBrush(dark, alpha = 0.42f), RoundedCornerShape(20.dp)),
        ) {
            StudioPrismDotMatrix(
                color = (if (dark) Color.White else StudioPrism.BerryLight).copy(alpha = if (dark) 0.08f else 0.07f),
                modifier = Modifier.matchParentSize(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Studio Prism",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            brush = Brush.linearGradient(StudioPrism.titleGradient(dark, StudioPrism.berry(dark))),
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "MIXED FONTS · PLAYFUL COLOR · PLUSH GLASS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = if (dark) StudioPrism.DarkInkMuted else StudioPrism.LightInkMuted,
                        maxLines = 1,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioPrism.energyColors(dark).forEach { dotColor ->
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp),
            ) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(StudioPrism.energyColors(dark)),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height * 0.5f),
                    alpha = if (enabled) 0.94f else 0.58f,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Studio Prism UI (Experimental)",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = if (enabled) FontFamily.Serif else MaterialTheme.typography.titleSmall.fontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = scheme.onSurface,
                )
                Text(
                    text = "Playful multi-color studio with mixed Serif + Nothing-style Mono fonts, plush rounded chrome, refreshed icons, and calm motion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(4.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = StudioPrism.berry(dark),
                ),
            )
        }
    }
}
