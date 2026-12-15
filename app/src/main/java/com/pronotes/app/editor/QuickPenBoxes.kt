package com.pronotes.app.editor

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.PenPreset
import androidx.compose.ui.draw.clip

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun QuickPenBoxes(vm: EditorViewModel, settings: AppSettings) {
    val prefs = LocalContext.current.getSharedPreferences("quick-pens", 0)
    val scope = if (settings.localPens) vm.noteId else "global"
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val travel = (maxHeight - 154.dp).coerceAtLeast(0.dp)
        repeat(if (settings.twoPenBoxes) 2 else 1) { side ->
            key(scope, side, settings.twoPenBoxes) {
                val key = scope + "/" + side
                var right by remember { mutableStateOf(if (settings.twoPenBoxes) side == 1 else prefs.getBoolean(key+"right", true)) }
                var y by remember { mutableStateOf(prefs.getFloat(key+"y", .5f)) }
                Surface(
                    Modifier.align(if (right) Alignment.TopEnd else Alignment.TopStart)
                        .offset(y = 12.dp + travel * y),
                    shape = if (right) RoundedCornerShape(16.dp, 0.dp, 0.dp, 16.dp) else RoundedCornerShape(0.dp, 16.dp, 16.dp, 0.dp),
                    shadowElevation = 3.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = .97f)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(66.dp, 30.dp).pointerInput(travel) {
                            var dx = 0f
                            detectDragGestures(
                                onDragStart = { dx = 0f },
                                onDragEnd = {
                                    if (!settings.twoPenBoxes && kotlin.math.abs(dx) > 40.dp.toPx()) right = dx > 0
                                    prefs.edit().putFloat(key+"y", y).putBoolean(key+"right", right).apply()
                                }
                            ) { change, delta ->
                                change.consume()
                                dx += delta.x
                                y = (y + delta.y / travel.toPx().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            }
                        }, contentAlignment = Alignment.Center) { Box(Modifier.size(24.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .45f), RoundedCornerShape(4.dp))) }
                        repeat(2) { index ->
                            val id = key + "/" + index
                            var preset by remember {
                                mutableStateOf(prefs.getString(id, null)?.split('|')?.let {
                                    runCatching { PenPreset(it[0], it[1].toInt(), it[2].toFloat()) }.getOrNull()
                                })
                            }
                            val p = preset
                            val marker = p?.type == "HIGHLIGHTER"
                            val kind = if (marker) Tool.HIGHLIGHTER else Tool.PEN
                            val style = if (marker) vm.highlighterStyle else vm.penStyle
                            val active = p != null && vm.tool == kind && p.color == style.color &&
                                p.size == style.size && (marker || vm.penType.name == p.type)
                            var menu by remember { mutableStateOf(false) }
                            fun save(tool: Tool) {
                                val highlighter = tool == Tool.HIGHLIGHTER
                                val current = if (highlighter) vm.highlighterStyle else vm.penStyle
                                val next = PenPreset(if (highlighter) "HIGHLIGHTER" else vm.penType.name, current.color, current.size)
                                preset = next
                                prefs.edit().putString(id, listOf(next.type, next.color, next.size).joinToString("|")).apply()
                                menu = false
                            }
                            Box(Modifier.size(66.dp, 48.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color(0xFFFFDE75) else Color.Transparent)
                                .combinedClickable(
                                    onClickLabel = if (p == null) "Save current tool" else "Use " + p.type,
                                    onLongClickLabel = "Manage shortcut",
                                    onLongClick = { menu = true },
                                    onClick = {
                                        when {
                                            p == null -> if (vm.tool == Tool.HIGHLIGHTER || vm.tool == Tool.PEN) save(vm.tool) else menu = true
                                            marker -> {
                                                vm.updateStyle(kind, vm.highlighterStyle.copy(color = p.color, size = p.size))
                                                vm.tool = kind
                                            }
                                            else -> vm.applyPreset(p)
                                        }
                                    }
                                ), contentAlignment = Alignment.Center) {
                                if (p == null) {
                                    Text("+", fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
                                } else {
                                    val ink = Color(p.color).copy(alpha = 1f)
                                    val outline = if (active) Color(0xFF3B3022) else MaterialTheme.colorScheme.onSurface
                                    val extension by androidx.compose.animation.core.animateFloatAsState(
                                        if (active) 0f else 8f, label = "Quick pen tip")
                                    Canvas(Modifier.fillMaxSize()) {
                                        // The writing tip always points toward the sheet.
                                        scale(if (right) 1f else -1f, 1f) {
                                            val x = (4f + extension).dp.toPx()
                                            val mid = size.height / 2
                                            val half = if (marker) 11.dp.toPx() else 8.dp.toPx()
                                            val neck = x + 15.dp.toPx()
                                            val barrel = Path().apply {
                                                moveTo(size.width, mid - half)
                                                lineTo(neck, mid - half)
                                                lineTo(neck, mid + half)
                                                lineTo(size.width, mid + half)
                                                close()
                                            }
                                            drawPath(barrel, ink)
                                            drawPath(barrel, outline, style = Stroke(1.dp.toPx()))
                                            val tip = Path().apply {
                                                moveTo(neck, mid - half)
                                                if (marker) {
                                                    lineTo(x, mid - 4.dp.toPx())
                                                    lineTo(x, mid + 6.dp.toPx())
                                                } else lineTo(x, mid)
                                                lineTo(neck, mid + half)
                                                close()
                                            }
                                            drawPath(tip, if (marker) ink else Color(0xFFE1E6EE))
                                            drawPath(tip, outline, style = Stroke(1.dp.toPx()))
                                            if (!marker) drawCircle(outline, 1.8.dp.toPx(), Offset(x, mid))
                                        }
                                    }
                                    Text(p.size.toString().removeSuffix(".0"),
                                        Modifier.align(if (right) Alignment.CenterEnd else Alignment.CenterStart)
                                            .padding(horizontal = 5.dp), fontSize = 10.sp, maxLines = 1,
                                        color = if (com.pronotes.app.ui.contrastRatio(ink, Color.White) >= 4.5f) Color.White else Color.Black)
                                }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(text = { Text("Save current pen") }, onClick = { save(Tool.PEN) })
                                    DropdownMenuItem(text = { Text("Save current highlighter") }, onClick = { save(Tool.HIGHLIGHTER) })
                                    if (p != null) DropdownMenuItem(text = { Text("Clear slot") }, onClick = {
                                        prefs.edit().remove(id).apply()
                                        preset = null
                                        menu = false
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
