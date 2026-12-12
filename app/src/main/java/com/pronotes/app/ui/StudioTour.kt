package com.pronotes.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.sin

private data class Chapter(val name: String, val title: String, val tip: String, val tint: Color)
private val chapters = listOf(
    Chapter("Documents", "Start with a notebook", "Tap + in Documents to create a notebook or import a PDF. Use folders to keep each subject together.", Color(0xFFB6A4FF)),
    Chapter("Ink", "Put pen to paper", "Choose a pen in the toolbar. Tap it again to adjust the nib, color and stroke width.", Color(0xFF85CFFF)),
    Chapter("PDF", "Mark the important part", "Open a PDF, select the highlighter and drag across a line. Pinch to zoom in for finer notes.", Color(0xFFFFCC8E)),
    Chapter("Flashcards", "Turn notes into recall", "Open Flashcards, choose Capture question and draw a box. Add an answer, then review and rate how easily you recalled it.", Color(0xFF8DE4D1)),
)

@Composable
fun FeatureGuideScreen(isBeginnerFlow: Boolean = false, onFinish: () -> Unit) {
    val reduce = LocalReduceMotion.current
    var practice by rememberSaveable { mutableStateOf(false) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var restart by remember { mutableIntStateOf(0) }
    val chapter = chapters[index]
    val progress = remember(index, restart, reduce) { Animatable(if (reduce) 1f else 0f) }
    val playing = !paused && !reduce && !practice
    LaunchedEffect(index, restart, playing, reduce) {
        if (playing) {
            progress.animateTo(1f, tween(((1f - progress.value) * 7200).toInt(), easing = LinearEasing))
            if (index < chapters.lastIndex) index++ else paused = true
        }
    }
    Dialog(onDismissRequest = { if (practice) practice = false else onFinish() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ForceHighRefreshDialogWindow()
        if (practice) {
            HandsOnGuide(isBeginnerFlow, onFinish)
        } else {
            val ink = Color(0xFF111125)
            Box(Modifier.fillMaxSize().background(ink)
                .background(Brush.radialGradient(listOf(chapter.tint.copy(alpha = .19f), Color.Transparent)))
                .systemBarsPadding(), contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = 780.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("PRO NOTES    /    TOUR", Modifier.weight(1f), color = Color.White,
                            letterSpacing = 1.8.sp, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onFinish) { Text(if (isBeginnerFlow) "Skip" else "Close", color = Color.White) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        chapters.forEachIndexed { n, scene ->
                            Box(Modifier.weight(1f).height(44.dp).semantics { contentDescription = scene.name }
                                .clickable { index = n; restart++ }, contentAlignment = Alignment.Center) {
                                LinearProgressIndicator(progress = { when { n < index -> 1f; n == index -> progress.value; else -> 0f } },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                                    color = chapter.tint, trackColor = Color.White.copy(alpha = .18f))
                            }
                        }
                    }
                    TourScene(index, chapter.tint, progress)
                    Text("0${index + 1}   /   ${chapter.name.uppercase()}", color = chapter.tint,
                        fontSize = 12.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                    Text(chapter.title, color = Color.White, style = ProFontVoice.heroDisplay().copy(fontSize = 31.sp, lineHeight = 36.sp))
                    Text(chapter.tip, color = Color(0xFFDEDEEE), style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.heightIn(min = 78.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { if (index > 0) index-- else { restart++; paused = false } }) {
                            Text(if (index > 0) "Back" else "Replay", color = Color.White)
                        }
                        if (!reduce) TextButton(onClick = {
                            if (progress.value >= 1f) { restart++; index = 0; paused = false } else paused = !paused
                        }) { Text(if (playing) "Pause" else if (progress.value >= 1f) "Replay" else "Play", color = chapter.tint) }
                        Button(onClick = { if (index == chapters.lastIndex) onFinish() else index++ },
                            colors = ButtonDefaults.buttonColors(containerColor = chapter.tint, contentColor = ink)) {
                            Text(if (index == chapters.lastIndex) "Done" else "Next")
                        }
                    }
                    TextButton(onClick = { practice = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Try the interactive lessons", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun TourScene(scene: Int, accent: Color, progress: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(1.94f).clip(RoundedCornerShape(26.dp))
        .background(Color(0xFF21213B))) {
        val t = progress.value
        val unit = size.width / 600f
        val ink = Color(0xFF26254B)
        val violet = Color(0xFF674BCC)
        fun phase(start: Float, duration: Float): Float {
            val x = ((t - start) / duration).coerceIn(0f, 1f)
            return x * x * (3 - 2 * x)
        }
        scale(unit, unit, Offset.Zero) {
            fun panel(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = 14f) =
                drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))
            fun pen(x: Float, y: Float) {
                rotate(38f, Offset(x, y)) {
                    panel(x - 7, y - 142, 14f, 133f, ink)
                    panel(x - 7, y - 120, 14f, 9f, accent)
                    drawLine(ink, Offset(x, y - 12), Offset(x, y), 5f, StrokeCap.Round)
                }
            }
            drawCircle(accent.copy(alpha = .13f), 214f, Offset(305f, 140f))
            translate(0f, 42f * (1f - phase(0f, .14f))) {
                panel(77f, 30f, 446f, 256f, Color(0x66070719), 24f)
                panel(77f, 22f, 446f, 256f, Color(0xFFF9F9FF), 24f)
                panel(101f, 43f, 95f, 9f, ink)
                repeat(3) { drawCircle(if (it == 1) violet else ink.copy(alpha = .2f), 5f, Offset(432f + 21 * it, 48f)) }
                when (scene) {
                    0 -> {
                        val p = phase(.28f, .34f)
                        repeat(3) { i ->
                            val x = 110f + i * 134
                            val y = 86f + if (i == 2) 220f * (1 - p) else 0f
                            panel(x, y, 108f, 140f, listOf(violet, Color(0xFF288E89), Color(0xFFE28561))[i])
                            panel(x + 10, y, 4f, 140f, Color.Black.copy(alpha = .15f))
                            panel(x + 26, y + 30, 62f, 9f, Color.White)
                            panel(x + 26, y + 48, 37f, 5f, Color.White.copy(alpha = .6f))
                        }
                        val center = Offset(484f, 238f)
                        drawCircle(violet, 23f + 6f * sin(phase(.1f, .28f) * 3.14f), center)
                        drawLine(Color.White, center - Offset(10f, 0f), center + Offset(10f, 0f), 3f)
                        drawLine(Color.White, center - Offset(0f, 10f), center + Offset(0f, 10f), 3f)
                    }
                    1 -> {
                        repeat(6) { panel(112f, 91f + 28 * it, 376f, 1.5f, ink.copy(alpha = .12f)) }
                        val n = (phase(.12f, .68f) * 180).toInt()
                        fun point(i: Int) = Offset(138f + i * 1.7f, 171f - 40f * sin(i * .091f) - i * .13f)
                        val path = Path().apply {
                            moveTo(138f, 171f)
                            for (i in 1..n) { val pt = point(i); lineTo(pt.x, pt.y) }
                        }
                        drawPath(path, violet, style = Stroke(width = 6f, cap = StrokeCap.Round))
                        pen(point(n).x, point(n).y)
                    }
                    2 -> {
                        panel(121f, 80f, 183f, 18f, ink)
                        repeat(7) { panel(121f, 118f + it * 18, if (it % 3 == 2) 211f else 340f, 7f, ink.copy(alpha = .4f)) }
                        val x = 282f * phase(.17f, .54f)
                        panel(118f, 131f, x, 18f, Color(0x99FFBA34), 4f)
                        pen(118f + x, 140f)
                    }
                    else -> {
                        val p = phase(.26f, .36f)
                        panel(130f, 72f, 340f, 130f, Color(0xFFE9E4FF))
                        panel(160f, 94f, 213f, 11f, ink)
                        panel(160f, 118f, 137f, 8f, ink.copy(alpha = .44f))
                        panel(160f, 154f, 236f * p, 12f, violet)
                        repeat(4) { i ->
                            val color = listOf(Color(0xFFFFB0C6), Color(0xFFFFD793), accent, Color(0xFFB3B5FE))[i]
                            panel(130f + i * 87, 216f, 79f, 34f, color.copy(alpha = p))
                        }
                        drawCircle(ink.copy(alpha = phase(.65f, .15f)), 8f, Offset(343f, 233f))
                    }
                }
            }
        }
    }
}