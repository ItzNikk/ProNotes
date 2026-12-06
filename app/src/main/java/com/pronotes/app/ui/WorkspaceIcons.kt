package com.pronotes.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

/** Rounded workspace navigation icons; drawing-tool glyphs keep their original renderer. */
@Composable
fun WorkspaceIcon(icon: ProIcon, tint: Color, modifier: Modifier = Modifier) {
    if (LocalStudioPrismUi.current && supportsStudioPrismDuotone(icon)) {
        StudioPrismDuotoneIcon(icon = icon, tint = tint, modifier = modifier)
        return
    }
    val vector = when (icon) {
        ProIcon.SETTINGS -> Icons.Rounded.Tune
        ProIcon.PEN -> Icons.Rounded.Draw
        ProIcon.LASSO -> Icons.Rounded.Gesture
        ProIcon.DOCUMENT -> Icons.AutoMirrored.Rounded.Article
        ProIcon.TOOLBAR -> Icons.Rounded.DashboardCustomize
        ProIcon.PALETTE -> Icons.Rounded.Palette
        ProIcon.FOLDER -> Icons.Rounded.FolderOpen
        ProIcon.INFO -> Icons.Rounded.Info
        ProIcon.HEART -> Icons.Rounded.FavoriteBorder
        ProIcon.STAR -> Icons.Rounded.StarOutline
        ProIcon.DOWNLOAD -> Icons.Rounded.Download
        ProIcon.RESTORE -> Icons.Rounded.History
        ProIcon.HOME -> Icons.Rounded.Home
        ProIcon.BOOK -> Icons.AutoMirrored.Rounded.MenuBook
        ProIcon.BOOKMARK -> Icons.Rounded.BookmarkBorder
        ProIcon.ADD -> Icons.Rounded.Add
        ProIcon.SHARE -> Icons.Rounded.Share
        ProIcon.MORE -> Icons.Rounded.MoreHoriz
        ProIcon.CLOSE -> Icons.Rounded.Close
        else -> null
    }
    if (vector != null) Icon(vector, null, modifier, tint = tint)
    else ProIconView(icon, tint, modifier)
}

internal fun supportsStudioPrismDuotone(icon: ProIcon): Boolean = when (icon) {
    ProIcon.SETTINGS,
    ProIcon.SEARCH,
    ProIcon.SIDEBAR,
    ProIcon.HOME,
    ProIcon.DOCUMENT,
    ProIcon.FOLDER,
    ProIcon.BOOK,
    ProIcon.BOOKMARK,
    ProIcon.STAR,
    ProIcon.HEART,
    ProIcon.PALETTE,
    ProIcon.TOOLBAR,
    ProIcon.RESTORE,
    ProIcon.SHARE,
    ProIcon.DOWNLOAD,
    ProIcon.ADD,
    ProIcon.CLOSE,
    ProIcon.MORE,
    ProIcon.INFO,
    ProIcon.PEN,
    ProIcon.LASSO,
    ProIcon.UNDO,
    ProIcon.REDO,
    ProIcon.PAGES,
    ProIcon.FOCUS,
    ProIcon.WEBLINK,
    ProIcon.SLIDESHOW,
    ProIcon.SPLIT,
    ProIcon.FIT_MAP,
    ProIcon.FLASHCARDS,
    ProIcon.TEMPLATE,
    ProIcon.PDF_EXPORT,
    ProIcon.HOVER_LABEL,
    -> true
    else -> false
}

/**
 * Playful, plush rounded duotone icon pack for Studio Prism UI (non-tool chrome icons only).
 * Pairs soft tinted geometric fills with friendly thick rounded strokes.
 */
@Composable
private fun StudioPrismDuotoneIcon(icon: ProIcon, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val fill = tint.copy(alpha = 0.24f)
            val stroke = Stroke(width = 2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (icon) {
                ProIcon.SETTINGS -> {
                    drawRoundRect(fill, Offset(3f, 5.5f), Size(18f, 4f), CornerRadius(2f))
                    drawRoundRect(fill, Offset(3f, 14.5f), Size(18f, 4f), CornerRadius(2f))
                    drawLine(tint, Offset(4f, 7.5f), Offset(20f, 7.5f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(4f, 16.5f), Offset(20f, 16.5f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawCircle(tint, radius = 3.1f, center = Offset(9.2f, 7.5f))
                    drawCircle(tint, radius = 3.1f, center = Offset(15.2f, 16.5f))
                }
                ProIcon.SEARCH -> {
                    drawCircle(fill, radius = 7.2f, center = Offset(10.8f, 10.8f))
                    drawCircle(tint, radius = 7.2f, center = Offset(10.8f, 10.8f), style = stroke)
                    drawLine(tint, Offset(16.2f, 16.2f), Offset(20.6f, 20.6f), strokeWidth = 2.5f, cap = StrokeCap.Round)
                    drawCircle(tint.copy(alpha = 0.7f), radius = 1.25f, center = Offset(8.4f, 8.4f))
                }
                ProIcon.SIDEBAR -> {
                    drawRoundRect(fill, Offset(3f, 4f), Size(6.8f, 16f), CornerRadius(3.5f))
                    drawRoundRect(tint, Offset(3f, 4f), Size(18f, 16f), CornerRadius(4.2f), style = stroke)
                    drawLine(tint, Offset(9.8f, 4.5f), Offset(9.8f, 19.5f), strokeWidth = 1.9f)
                    drawLine(tint, Offset(13.2f, 9.5f), Offset(17.6f, 9.5f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(13.2f, 14f), Offset(16.2f, 14f), strokeWidth = 2f, cap = StrokeCap.Round)
                }
                ProIcon.HOME -> {
                    val house = Path().apply {
                        moveTo(4f, 11.2f)
                        lineTo(12f, 4.2f)
                        lineTo(20f, 11.2f)
                        lineTo(20f, 18.8f)
                        quadraticTo(20f, 20.5f, 18.2f, 20.5f)
                        lineTo(5.8f, 20.5f)
                        quadraticTo(4f, 20.5f, 4f, 18.8f)
                        close()
                    }
                    drawPath(house, fill)
                    drawPath(house, tint, style = stroke)
                    drawRoundRect(tint, Offset(9.7f, 13.8f), Size(4.6f, 6.7f), CornerRadius(2.3f))
                }
                ProIcon.DOCUMENT -> {
                    drawRoundRect(fill, Offset(5f, 3.2f), Size(14f, 17.6f), CornerRadius(4.2f))
                    drawRoundRect(tint, Offset(5f, 3.2f), Size(14f, 17.6f), CornerRadius(4.2f), style = stroke)
                    drawLine(tint, Offset(8.6f, 9f), Offset(15.4f, 9f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(8.6f, 13f), Offset(15.4f, 13f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(8.6f, 16.8f), Offset(12.6f, 16.8f), strokeWidth = 2f, cap = StrokeCap.Round)
                }
                ProIcon.FOLDER -> {
                    val body = Path().apply {
                        moveTo(3.2f, 8.2f)
                        quadraticTo(3.2f, 5.4f, 6f, 5.4f)
                        lineTo(9.8f, 5.4f)
                        lineTo(11.6f, 7.6f)
                        lineTo(18.2f, 7.6f)
                        quadraticTo(20.8f, 7.6f, 20.8f, 10.2f)
                        lineTo(20.8f, 17.4f)
                        quadraticTo(20.8f, 19.8f, 18.4f, 19.8f)
                        lineTo(5.6f, 19.8f)
                        quadraticTo(3.2f, 19.8f, 3.2f, 17.4f)
                        close()
                    }
                    drawPath(body, fill)
                    drawPath(body, tint, style = stroke)
                    drawLine(tint, Offset(7.2f, 13.8f), Offset(16.8f, 13.8f), strokeWidth = 1.9f, cap = StrokeCap.Round)
                }
                ProIcon.BOOK -> {
                    drawRoundRect(fill, Offset(3.2f, 5f), Size(8.4f, 14f), CornerRadius(3f))
                    drawRoundRect(fill, Offset(12.4f, 5f), Size(8.4f, 14f), CornerRadius(3f))
                    drawRoundRect(tint, Offset(3.2f, 5f), Size(8.8f, 14f), CornerRadius(3f), style = stroke)
                    drawRoundRect(tint, Offset(12f, 5f), Size(8.8f, 14f), CornerRadius(3f), style = stroke)
                    drawCircle(tint, radius = 1.3f, center = Offset(12f, 19.2f))
                }
                ProIcon.BOOKMARK -> {
                    val rib = Path().apply {
                        moveTo(6.5f, 4.5f)
                        quadraticTo(6.5f, 3.2f, 8f, 3.2f)
                        lineTo(16f, 3.2f)
                        quadraticTo(17.5f, 3.2f, 17.5f, 4.5f)
                        lineTo(17.5f, 20.4f)
                        lineTo(12f, 16.5f)
                        lineTo(6.5f, 20.4f)
                        close()
                    }
                    drawPath(rib, fill)
                    drawPath(rib, tint, style = stroke)
                }
                ProIcon.STAR -> {
                    val star = Path().apply {
                        moveTo(12f, 3.2f)
                        lineTo(14.7f, 8.9f)
                        lineTo(20.9f, 9.7f)
                        lineTo(16.3f, 14.1f)
                        lineTo(17.5f, 20.2f)
                        lineTo(12f, 17.2f)
                        lineTo(6.5f, 20.2f)
                        lineTo(7.7f, 14.1f)
                        lineTo(3.1f, 9.7f)
                        lineTo(9.3f, 8.9f)
                        close()
                    }
                    drawPath(star, fill)
                    drawPath(star, tint, style = stroke)
                }
                ProIcon.HEART -> {
                    val heart = Path().apply {
                        moveTo(12f, 20.2f)
                        cubicTo(6.2f, 16.2f, 3.2f, 12.6f, 3.2f, 8.8f)
                        cubicTo(3.2f, 5.8f, 5.5f, 3.8f, 8.2f, 3.8f)
                        cubicTo(10f, 3.8f, 11.4f, 4.8f, 12f, 6.2f)
                        cubicTo(12.6f, 4.8f, 14f, 3.8f, 15.8f, 3.8f)
                        cubicTo(18.5f, 3.8f, 20.8f, 5.8f, 20.8f, 8.8f)
                        cubicTo(20.8f, 12.6f, 17.8f, 16.2f, 12f, 20.2f)
                        close()
                    }
                    drawPath(heart, fill)
                    drawPath(heart, tint, style = stroke)
                }
                ProIcon.PALETTE -> {
                    drawCircle(fill, radius = 8.8f, center = Offset(12f, 12f))
                    drawCircle(tint, radius = 8.8f, center = Offset(12f, 12f), style = stroke)
                    drawCircle(tint, radius = 1.65f, center = Offset(8.5f, 9.2f))
                    drawCircle(tint, radius = 1.65f, center = Offset(12.8f, 7.6f))
                    drawCircle(tint, radius = 1.65f, center = Offset(16.1f, 10.6f))
                    drawCircle(tint, radius = 2.1f, center = Offset(14.6f, 15.5f))
                }
                ProIcon.TOOLBAR -> {
                    drawRoundRect(tint, Offset(4f, 4f), Size(6.8f, 6.8f), CornerRadius(2.4f))
                    drawRoundRect(fill, Offset(13.2f, 4f), Size(6.8f, 6.8f), CornerRadius(2.4f))
                    drawRoundRect(tint, Offset(13.2f, 4f), Size(6.8f, 6.8f), CornerRadius(2.4f), style = stroke)
                    drawRoundRect(fill, Offset(4f, 13.2f), Size(6.8f, 6.8f), CornerRadius(2.4f))
                    drawRoundRect(tint, Offset(4f, 13.2f), Size(6.8f, 6.8f), CornerRadius(2.4f), style = stroke)
                    drawRoundRect(fill, Offset(13.2f, 13.2f), Size(6.8f, 6.8f), CornerRadius(2.4f))
                    drawRoundRect(tint, Offset(13.2f, 13.2f), Size(6.8f, 6.8f), CornerRadius(2.4f), style = stroke)
                }
                ProIcon.RESTORE -> {
                    drawCircle(fill, radius = 8.4f, center = Offset(12f, 12f))
                    drawCircle(tint, radius = 8.4f, center = Offset(12f, 12f), style = stroke)
                    drawLine(tint, Offset(12f, 7.8f), Offset(12f, 12.2f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(12f, 12.2f), Offset(15.4f, 14.2f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                }
                ProIcon.SHARE -> {
                    drawLine(tint, Offset(8.5f, 11f), Offset(15.5f, 7f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(8.5f, 13f), Offset(15.5f, 17f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawCircle(fill, radius = 3.2f, center = Offset(6.5f, 12f))
                    drawCircle(tint, radius = 2.6f, center = Offset(6.5f, 12f), style = stroke)
                    drawCircle(tint, radius = 2.6f, center = Offset(17.2f, 6.4f))
                    drawCircle(tint, radius = 2.6f, center = Offset(17.2f, 17.6f))
                }
                ProIcon.DOWNLOAD -> {
                    drawRoundRect(fill, Offset(4.5f, 15.2f), Size(15f, 5f), CornerRadius(2.5f))
                    drawLine(tint, Offset(12f, 4.2f), Offset(12f, 14.2f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(8.2f, 10.6f), Offset(12f, 14.4f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(15.8f, 10.6f), Offset(12f, 14.4f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(5.5f, 19.2f), Offset(18.5f, 19.2f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                }
                ProIcon.ADD -> {
                    drawCircle(fill, radius = 9.5f, center = Offset(12f, 12f))
                    drawLine(tint, Offset(12f, 6.6f), Offset(12f, 17.4f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(6.6f, 12f), Offset(17.4f, 12f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                }
                ProIcon.CLOSE -> {
                    drawCircle(fill, radius = 9.5f, center = Offset(12f, 12f))
                    drawLine(tint, Offset(8.2f, 8.2f), Offset(15.8f, 15.8f), strokeWidth = 2.3f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(15.8f, 8.2f), Offset(8.2f, 15.8f), strokeWidth = 2.3f, cap = StrokeCap.Round)
                }
                ProIcon.MORE -> {
                    drawCircle(tint, radius = 2.2f, center = Offset(5.6f, 12f))
                    drawCircle(fill, radius = 3.1f, center = Offset(12f, 12f))
                    drawCircle(tint, radius = 2.2f, center = Offset(12f, 12f))
                    drawCircle(tint, radius = 2.2f, center = Offset(18.4f, 12f))
                }
                ProIcon.INFO -> {
                    drawCircle(fill, radius = 9f, center = Offset(12f, 12f))
                    drawCircle(tint, radius = 9f, center = Offset(12f, 12f), style = stroke)
                    drawCircle(tint, radius = 1.35f, center = Offset(12f, 8.1f))
                    drawLine(tint, Offset(12f, 11.4f), Offset(12f, 16.2f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                }
                ProIcon.PEN -> {
                    val nib = Path().apply {
                        moveTo(5.2f, 18.8f)
                        lineTo(7.4f, 12.2f)
                        lineTo(15.6f, 4.2f)
                        lineTo(19.8f, 8.4f)
                        lineTo(11.8f, 16.6f)
                        close()
                    }
                    drawPath(nib, fill)
                    drawPath(nib, tint, style = stroke)
                    drawCircle(tint, radius = 1.35f, center = Offset(15.4f, 8.6f))
                }
                ProIcon.LASSO -> {
                    drawOval(fill, Offset(4f, 5.2f), Size(16f, 11.2f))
                    drawOval(tint, Offset(4f, 5.2f), Size(16f, 11.2f), style = stroke)
                    drawCircle(tint, radius = 2.1f, center = Offset(11.2f, 17.8f))
                }
                ProIcon.UNDO -> {
                    drawCircle(fill, radius = 8.4f, center = Offset(12.5f, 12.5f))
                    val arc = Path().apply {
                        moveTo(8.5f, 5.5f)
                        lineTo(4.2f, 9.6f)
                        lineTo(8.5f, 13.7f)
                        moveTo(5.2f, 9.6f)
                        lineTo(14.2f, 9.6f)
                        cubicTo(18.2f, 9.6f, 19.8f, 12.2f, 19.8f, 14.8f)
                        cubicTo(19.8f, 17.6f, 17.6f, 19.6f, 14.5f, 19.6f)
                        lineTo(11f, 19.6f)
                    }
                    drawPath(arc, tint, style = stroke)
                }
                ProIcon.REDO -> {
                    drawCircle(fill, radius = 8.4f, center = Offset(11.5f, 12.5f))
                    val arc = Path().apply {
                        moveTo(15.5f, 5.5f)
                        lineTo(19.8f, 9.6f)
                        lineTo(15.5f, 13.7f)
                        moveTo(18.8f, 9.6f)
                        lineTo(9.8f, 9.6f)
                        cubicTo(5.8f, 9.6f, 4.2f, 12.2f, 4.2f, 14.8f)
                        cubicTo(4.2f, 17.6f, 6.4f, 19.6f, 9.5f, 19.6f)
                        lineTo(13f, 19.6f)
                    }
                    drawPath(arc, tint, style = stroke)
                }
                ProIcon.PAGES -> {
                    drawRoundRect(fill, Offset(3.8f, 3.8f), Size(7.2f, 7.2f), CornerRadius(2.6f))
                    drawRoundRect(tint, Offset(3.8f, 3.8f), Size(7.2f, 7.2f), CornerRadius(2.6f), style = stroke)
                    drawRoundRect(fill, Offset(13f, 3.8f), Size(7.2f, 7.2f), CornerRadius(2.6f))
                    drawRoundRect(tint, Offset(13f, 3.8f), Size(7.2f, 7.2f), CornerRadius(2.6f), style = stroke)
                    drawRoundRect(fill, Offset(3.8f, 13f), Size(7.2f, 7.2f), CornerRadius(2.6f))
                    drawRoundRect(tint, Offset(3.8f, 13f), Size(7.2f, 7.2f), CornerRadius(2.6f), style = stroke)
                    drawRoundRect(tint, Offset(13f, 13f), Size(7.2f, 7.2f), CornerRadius(2.6f))
                }
                ProIcon.FOCUS -> {
                    drawRoundRect(fill, Offset(7.2f, 7.2f), Size(9.6f, 9.6f), CornerRadius(3.4f))
                    val corners = Path().apply {
                        moveTo(4f, 8.8f); lineTo(4f, 5.8f); quadraticTo(4f, 4f, 5.8f, 4f); lineTo(8.8f, 4f)
                        moveTo(15.2f, 4f); lineTo(18.2f, 4f); quadraticTo(20f, 4f, 20f, 5.8f); lineTo(20f, 8.8f)
                        moveTo(20f, 15.2f); lineTo(20f, 18.2f); quadraticTo(20f, 20f, 18.2f, 20f); lineTo(15.2f, 20f)
                        moveTo(8.8f, 20f); lineTo(5.8f, 20f); quadraticTo(4f, 20f, 4f, 18.2f); lineTo(4f, 15.2f)
                    }
                    drawPath(corners, tint, style = stroke)
                    drawCircle(tint, radius = 2.1f, center = Offset(12f, 12f))
                }
                ProIcon.WEBLINK -> {
                    drawRoundRect(fill, Offset(3.2f, 7.6f), Size(10f, 8.8f), CornerRadius(4.4f))
                    drawRoundRect(tint, Offset(3.2f, 7.6f), Size(10f, 8.8f), CornerRadius(4.4f), style = stroke)
                    drawRoundRect(tint, Offset(10.8f, 7.6f), Size(10f, 8.8f), CornerRadius(4.4f), style = stroke)
                }
                ProIcon.SLIDESHOW -> {
                    drawRoundRect(fill, Offset(3.2f, 4.4f), Size(17.6f, 12.2f), CornerRadius(3.8f))
                    drawRoundRect(tint, Offset(3.2f, 4.4f), Size(17.6f, 12.2f), CornerRadius(3.8f), style = stroke)
                    val play = Path().apply {
                        moveTo(10.2f, 8.2f); lineTo(15.2f, 10.5f); lineTo(10.2f, 12.8f); close()
                    }
                    drawPath(play, tint)
                    drawLine(tint, Offset(12f, 16.8f), Offset(12f, 20.2f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(8.2f, 20.2f), Offset(15.8f, 20.2f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                }
                ProIcon.SPLIT -> {
                    drawRoundRect(fill, Offset(3.2f, 4.4f), Size(8.4f, 15.2f), CornerRadius(3.4f))
                    drawRoundRect(tint, Offset(3.2f, 4.4f), Size(17.6f, 15.2f), CornerRadius(4f), style = stroke)
                    drawLine(tint, Offset(12f, 4.8f), Offset(12f, 19.2f), strokeWidth = 2f)
                }
                ProIcon.FIT_MAP -> {
                    drawRoundRect(fill, Offset(7.6f, 7.6f), Size(8.8f, 8.8f), CornerRadius(3f))
                    drawRoundRect(tint, Offset(7.6f, 7.6f), Size(8.8f, 8.8f), CornerRadius(3f), style = stroke)
                    val frame = Path().apply {
                        moveTo(4f, 8.2f); lineTo(4f, 5.4f); quadraticTo(4f, 4f, 5.4f, 4f); lineTo(8.2f, 4f)
                        moveTo(15.8f, 4f); lineTo(18.6f, 4f); quadraticTo(20f, 4f, 20f, 5.4f); lineTo(20f, 8.2f)
                        moveTo(20f, 15.8f); lineTo(20f, 18.6f); quadraticTo(20f, 20f, 18.6f, 20f); lineTo(15.8f, 20f)
                        moveTo(8.2f, 20f); lineTo(5.4f, 20f); quadraticTo(4f, 20f, 4f, 18.6f); lineTo(4f, 15.8f)
                    }
                    drawPath(frame, tint, style = stroke)
                }
                ProIcon.FLASHCARDS -> {
                    drawRoundRect(fill, Offset(4f, 6.4f), Size(13.2f, 13.8f), CornerRadius(3.6f))
                    drawRoundRect(tint, Offset(4f, 6.4f), Size(13.2f, 13.8f), CornerRadius(3.6f), style = stroke)
                    val back = Path().apply {
                        moveTo(8.4f, 4f); lineTo(17.4f, 4f); quadraticTo(20f, 4f, 20f, 6.6f); lineTo(20f, 16.6f)
                    }
                    drawPath(back, tint, style = stroke)
                    drawCircle(tint, radius = 2.1f, center = Offset(10.6f, 13.3f))
                }
                ProIcon.TEMPLATE -> {
                    drawRoundRect(fill, Offset(4f, 4f), Size(16f, 5.6f), CornerRadius(2.8f))
                    drawRoundRect(tint, Offset(4f, 4f), Size(16f, 16f), CornerRadius(4f), style = stroke)
                    drawLine(tint, Offset(4.4f, 9.8f), Offset(19.6f, 9.8f), strokeWidth = 1.9f)
                    drawLine(tint, Offset(10.5f, 9.8f), Offset(10.5f, 19.6f), strokeWidth = 1.9f)
                }
                ProIcon.PDF_EXPORT -> {
                    drawRoundRect(fill, Offset(5f, 3.4f), Size(14f, 17.2f), CornerRadius(4f))
                    drawRoundRect(tint, Offset(5f, 3.4f), Size(14f, 17.2f), CornerRadius(4f), style = stroke)
                    drawLine(tint, Offset(12f, 8f), Offset(12f, 15.6f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(9.2f, 12.8f), Offset(12f, 15.8f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(14.8f, 12.8f), Offset(12f, 15.8f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                }
                ProIcon.HOVER_LABEL -> {
                    drawRoundRect(fill, Offset(3.8f, 4.5f), Size(16.4f, 8.2f), CornerRadius(4.1f))
                    drawRoundRect(tint, Offset(3.8f, 4.5f), Size(16.4f, 8.2f), CornerRadius(4.1f), style = stroke)
                    drawLine(tint, Offset(8f, 8.6f), Offset(16f, 8.6f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(12f, 13f), Offset(12f, 19.2f), strokeWidth = 2f, cap = StrokeCap.Round)
                }
                else -> Unit
            }
        }
    }
}

/** Clean resize-and-rotate selection glyph: framed box with corner nodes, diagonal scale arrow, and curved rotation arc. */
@Composable
fun TransformSelectionIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val thin = Stroke(1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)

            // Clean selection frame on lower-left quadrant (leaves top-right open for rotation arc)
            val frame = Path().apply {
                moveTo(3.5f, 11.5f)
                lineTo(3.5f, 19.5f)
                lineTo(14.5f, 19.5f)
                lineTo(14.5f, 14.5f)
                moveTo(3.5f, 8.5f)
                lineTo(10.5f, 8.5f)
            }
            drawPath(frame, tint, style = thin)

            // Crisp corner resize handle nodes
            drawCircle(tint, radius = 1.65f, center = Offset(3.5f, 8.5f))
            drawCircle(tint, radius = 1.65f, center = Offset(3.5f, 19.5f))
            drawCircle(tint, radius = 1.65f, center = Offset(14.5f, 19.5f))

            // Diagonal resize arrow inside frame
            val resize = Path().apply {
                moveTo(6.6f, 16.4f)
                lineTo(12.2f, 10.8f)
                moveTo(9.4f, 10.8f)
                lineTo(12.2f, 10.8f)
                lineTo(12.2f, 13.6f)
            }
            drawPath(resize, tint, style = stroke)

            // Graceful clockwise rotation arc sweeping cleanly around top-right corner
            drawArc(
                color = tint,
                startAngle = -88f,
                sweepAngle = 112f,
                useCenter = false,
                topLeft = Offset(7.5f, 3.0f),
                size = Size(13.0f, 13.0f),
                style = stroke,
            )
            // Crisp rotation arrowhead at arc end (~24 deg)
            val rotHead = Path().apply {
                moveTo(17.4f, 11.1f)
                lineTo(19.9f, 12.6f)
                lineTo(21.4f, 9.9f)
            }
            drawPath(rotHead, tint, style = stroke)
        }
    }
}
