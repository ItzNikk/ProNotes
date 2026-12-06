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

    // 60% Neutral Canvas + 30% Structural Surfaces
    val LightCanvas = Color(0xFFF6F8FC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightContainer = Color(0xFFEEF2FA)
    val LightContainerHigh = Color(0xFFF9FAFE)
    val LightOutline = Color(0xFFD9E1F0)
    val LightInk = Color(0xFF121726)
    val LightInkMuted = Color(0xFF566076)

    val DarkCanvas = Color(0xFF0B0D14)
    val DarkSurface = Color(0xFF131722)
    val DarkContainer = Color(0xFF1A1F2E)
    val DarkContainerHigh = Color(0xFF21273A)
    val DarkOutline = Color(0xFF2B334A)
    val DarkInk = Color(0xFFF3F6FC)
    val DarkInkMuted = Color(0xFFA4AFC7)

    fun cobalt(dark: Boolean): Color = if (dark) CobaltDark else CobaltLight
    fun periwinkle(dark: Boolean): Color = if (dark) PeriwinkleDark else PeriwinkleLight
    fun sky(dark: Boolean): Color = if (dark) SkyDark else SkyLight
    fun amber(dark: Boolean): Color = if (dark) AmberDark else AmberLight
    fun emerald(dark: Boolean): Color = if (dark) EmeraldDark else EmeraldLight
    fun coral(dark: Boolean): Color = if (dark) CoralDark else CoralLight

    /** Signature Google-AI-era luminous spectral strip used sparingly on active borders & highlights. */
    fun energyColors(dark: Boolean): List<Color> = if (dark) {
        listOf(CobaltDark, PeriwinkleDark, CoralDark, AmberDark, EmeraldDark)
    } else {
        listOf(CobaltLight, PeriwinkleLight, CoralLight, AmberLight, EmeraldLight)
    }

    /** Crisp editorial title gradient: high-contrast indigo-to-periwinkle (never washed-out rainbow). */
    fun titleGradient(dark: Boolean, primary: Color): List<Color> = if (dark) {
        listOf(
            Color(0xFFF1F5FF),
            lerp(primary, Color(0xFF93C5FD), 0.55f),
            Color(0xFFC4B5FD),
        )
    } else {
        listOf(
            Color(0xFF14213D),
            lerp(primary, CobaltLight, 0.45f),
            Color(0xFF5B4BDB),
        )
    }

    /** Subtle translucent spectral border brush for floating chrome & active containers. */
    fun energyBorderBrush(dark: Boolean, alpha: Float = if (dark) 0.42f else 0.34f): Brush =
        Brush.linearGradient(
            colors = energyColors(dark).map { it.copy(alpha = alpha) },
        )

    /** Soft top-edge sheen for floating frosted glass docks and sheets. */
    fun chromeSheenBrush(dark: Boolean): Brush = Brush.horizontalGradient(
        colors = listOf(
            cobalt(dark).copy(alpha = if (dark) 0.14f else 0.10f),
            periwinkle(dark).copy(alpha = if (dark) 0.12f else 0.08f),
            sky(dark).copy(alpha = if (dark) 0.12f else 0.08f),
            emerald(dark).copy(alpha = if (dark) 0.10f else 0.06f),
        ),
    )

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
        StudioPrism.energyBorderBrush(dark, alpha = if (dark) 0.72f else 0.58f)
    } else {
        Brush.linearGradient(listOf(scheme.outlineVariant, scheme.outlineVariant))
    }
    val cardFill = if (enabled) {
        if (dark) Color(0xFF151A28) else Color(0xFFFFFFFF)
    } else {
        scheme.surfaceContainerLow
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardFill)
            .border(width = if (enabled) 1.5.dp else 1.dp, brush = borderBrush, shape = RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Miniature luminous energy strip preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        colors = if (dark) {
                            listOf(Color(0xFF13192B), Color(0xFF1D1B36), Color(0xFF13222B))
                        } else {
                            listOf(Color(0xFFEEF4FF), Color(0xFFF5F0FF), Color(0xFFECFAF5))
                        },
                    ),
                )
                .border(1.dp, StudioPrism.energyBorderBrush(dark, alpha = 0.35f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Studio Prism",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            brush = Brush.linearGradient(StudioPrism.titleGradient(dark, StudioPrism.cobalt(dark))),
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "Luminous glass · Mixed fonts · Calm motion",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dark) StudioPrism.DarkInkMuted else StudioPrism.LightInkMuted,
                        maxLines = 1,
                    )
                }
                // Playful spectral color dots echoing Google AI-era color rhythm
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioPrism.energyColors(dark).forEach { dotColor ->
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
            }
            // Subtle bottom spectral hairline
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.5.dp),
            ) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(StudioPrism.energyColors(dark)),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height * 0.5f),
                    alpha = if (enabled) 0.92f else 0.55f,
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
                    text = "Try the playful, modern, connected redesign across every screen — editorial serif headings, luminous glass chrome, colorful accents, and no neighbor bounce.",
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
                    checkedTrackColor = StudioPrism.cobalt(dark),
                ),
            )
        }
    }
}
