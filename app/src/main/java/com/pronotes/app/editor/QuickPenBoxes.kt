package com.pronotes.app.editor

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import com.pronotes.app.ui.appCardShape

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun QuickPenBoxes(vm: EditorViewModel, settings: AppSettings) {
    val prefs = LocalContext.current.getSharedPreferences("quick-pens", 0)
    val scope = if (settings.localPens) vm.noteId else "global"
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val travel = (maxHeight - 168.dp).coerceAtLeast(0.dp)
        repeat(if (settings.twoPenBoxes) 2 else 1) { side ->
            key(scope, side, settings.twoPenBoxes) {
                val key = scope + "/" + side
                var right by remember { mutableStateOf(if (settings.twoPenBoxes) side == 1 else prefs.getBoolean(key+"right", true)) }
                var y by remember { mutableStateOf(prefs.getFloat(key+"y", .5f)) }
                Surface(
                    Modifier.align(if (right) Alignment.TopEnd else Alignment.TopStart)
                        .offset(y = 12.dp + travel * y).padding(horizontal = 6.dp),
                    shape = appCardShape(), shadowElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = .97f)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(48.dp, 40.dp).pointerInput(travel) {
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
                        }, contentAlignment = Alignment.Center) { Text("≡") }
                        repeat(2) { index ->
                            val id = key + "/" + index
                            var preset by remember {
                                mutableStateOf(prefs.getString(id, null)?.split('|')?.let {
                                    runCatching { PenPreset(it[0], it[1].toInt(), it[2].toFloat()) }.getOrNull()
                                })
                            }
                            fun save() {
                                val p = PenPreset(vm.penType.name, vm.penStyle.color, vm.penStyle.size)
                                preset = p
                                prefs.edit().putString(id, listOf(p.type, p.color, p.size).joinToString("|")).apply()
                            }
                            val p = preset
                            Box(Modifier.size(48.dp).combinedClickable(
                                onClickLabel = if (p == null) "Save current pen" else "Use " + p.type,
                                onLongClickLabel = "Replace with current pen",
                                onLongClick = { save() },
                                onClick = { if (p == null) save() else vm.applyPreset(p) }
                            ), contentAlignment = Alignment.Center) {
                                if (p == null) Text("+") else {
                                    val color = Color(p.color)
                                    Box(Modifier.size(32.dp).background(color, CircleShape)
                                        .border(1.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
                                        contentAlignment = Alignment.Center) {
                                        Text(p.size.toString().removeSuffix(".0"), style = MaterialTheme.typography.labelSmall,
                                            color = if (com.pronotes.app.ui.contrastRatio(color, Color.White) >= 4.5f) Color.White else Color.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
