package com.pronotes.app.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pronotes.app.ui.ProFontVoice
import com.pronotes.app.ui.tactilePressScale
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Immutable
data class CalcHistoryEntry(
    val expression: String,
    val result: String,
)

/**
 * Pure, unit-testable recursive-descent arithmetic & scientific expression evaluator
 * powering the floating Quick Calculator in the editor toolbar.
 */
object QuickCalculatorEngine {

    fun evaluate(rawExpression: String): Double? {
        val cleaned = rawExpression
            .replace(" ", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", PI.toString())
        if (cleaned.isBlank()) return null
        return runCatching {
            val parser = Parser(cleaned)
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) return null
            if (value.isNaN() || value.isInfinite()) null else value
        }.getOrNull()
    }

    fun evaluateFormatted(rawExpression: String): String? {
        val v = evaluate(rawExpression) ?: return null
        return formatNumber(v)
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val cleanZero = if (abs(value) < 1e-12) 0.0 else value
        if (abs(cleanZero) >= 1e11 || (cleanZero != 0.0 && abs(cleanZero) < 1e-7)) {
            return String.format(java.util.Locale.US, "%.6g", cleanZero)
        }
        return runCatching {
            val bd = BigDecimal.valueOf(cleanZero)
                .round(MathContext(10, RoundingMode.HALF_UP))
                .stripTrailingZeros()
            val plain = bd.toPlainString()
            if (plain == "-0") "0" else plain
        }.getOrElse { cleanZero.toString() }
    }

    fun appendToken(current: String, token: String): String {
        if (current == "Error") return if (token in setOf("+", "−", "×", "÷", "^", "%")) "" else token
        val ops = setOf('+', '−', '×', '÷', '^')
        if (token.length == 1 && token[0] in ops) {
            if (current.isEmpty()) {
                return if (token == "−") "−" else ""
            }
            val last = current.last()
            if (last in ops) {
                return current.dropLast(1) + token
            }
            if (last == '(') {
                return if (token == "−") current + token else current
            }
        }
        if (token == ".") {
            val tail = current.takeLastWhile { it.isDigit() || it == '.' }
            if ('.' in tail) return current
            return if (tail.isEmpty()) current + "0." else current + "."
        }
        if (token == "(" && current.isNotEmpty() && (current.last().isDigit() || current.last() == ')' || current.last() == 'π')) {
            return "$current×("
        }
        if (token == "π" && current.isNotEmpty() && (current.last().isDigit() || current.last() == ')' || current.last() == 'π')) {
            return "$current×π"
        }
        if (token == "√(" && current.isNotEmpty() && (current.last().isDigit() || current.last() == ')' || current.last() == 'π')) {
            return "$current×√("
        }
        return current + token
    }

    fun toggleSign(current: String): String {
        if (current.isBlank() || current == "Error") return "−"
        return if (current.startsWith("−")) current.drop(1) else "−$current"
    }

    fun backspace(current: String): String {
        if (current.isEmpty() || current == "Error") return ""
        return when {
            current.endsWith("√(") -> current.dropLast(2)
            else -> current.dropLast(1)
        }
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        private fun peek(): Char? = s.getOrNull(pos)

        private fun consume(expected: Char): Boolean {
            if (peek() == expected) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                left = when {
                    consume('+') -> left + parseTerm()
                    consume('-') -> left - parseTerm()
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (true) {
                left = when {
                    consume('*') -> left * parsePower()
                    consume('/') -> {
                        val denom = parsePower()
                        if (abs(denom) < 1e-15) throw ArithmeticException("Division by zero")
                        left / denom
                    }
                    else -> return left
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (consume('^')) {
                val exp = parsePower()
                base.pow(exp)
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            return when {
                consume('+') -> parseUnary()
                consume('-') -> -parseUnary()
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Double {
            var v = parsePrimary()
            while (consume('%')) {
                v /= 100.0
            }
            return v
        }

        private fun parsePrimary(): Double {
            // Square root: √(...) or sqrt(...)
            if (consume('√')) {
                val v = if (consume('(')) {
                    val inner = parseExpression()
                    consume(')')
                    inner
                } else {
                    parseUnary()
                }
                if (v < 0.0) throw ArithmeticException("Negative sqrt")
                return sqrt(v)
            }
            if (s.startsWith("sqrt", pos)) {
                pos += 4
                val v = if (consume('(')) {
                    val inner = parseExpression()
                    consume(')')
                    inner
                } else {
                    parseUnary()
                }
                if (v < 0.0) throw ArithmeticException("Negative sqrt")
                return sqrt(v)
            }
            if (consume('(')) {
                val inner = parseExpression()
                // Auto-close unclosed trailing parenthesis for smooth live preview
                consume(')')
                return inner
            }
            return parseNumber()
        }

        private fun parseNumber(): Double {
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (pos == start) throw IllegalArgumentException("Unexpected char at $pos")
            return s.substring(start, pos).toDouble()
        }
    }
}

/** Crisp custom geometric calculator glyph for the editor toolbar (zero icon-pack risk). */
@Composable
fun QuickCalculatorGlyph(
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp),
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.09f
        val pad = stroke * 0.8f
        val w = size.width - pad * 2f
        val h = size.height - pad * 2f
        drawRoundRect(
            color = tint,
            topLeft = Offset(pad, pad),
            size = Size(w, h),
            cornerRadius = CornerRadius(size.minDimension * 0.18f),
            style = Stroke(width = stroke),
        )
        // Display screen strip
        drawRoundRect(
            color = tint.copy(alpha = 0.28f),
            topLeft = Offset(pad + w * 0.16f, pad + h * 0.14f),
            size = Size(w * 0.68f, h * 0.22f),
            cornerRadius = CornerRadius(size.minDimension * 0.06f),
        )
        // 3x2 tactile key dots
        val dotR = size.minDimension * 0.055f
        val cols = listOf(0.27f, 0.50f, 0.73f)
        val rows = listOf(0.54f, 0.76f)
        for (ry in rows) {
            for (cx in cols) {
                drawCircle(
                    color = tint,
                    radius = dotR,
                    center = Offset(pad + w * cx, pad + h * ry),
                )
            }
        }
    }
}

/** Tactile toolbar button that toggles the floating Quick Calculator. */
@Composable
fun QuickCalculatorToolbarButton(
    active: Boolean,
    fgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (active) accent.copy(alpha = 0.20f) else Color.Transparent)
            .then(
                if (active) {
                    Modifier.border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(13.dp))
                } else {
                    Modifier
                },
            )
            .tactilePressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        QuickCalculatorGlyph(
            tint = if (active) accent else fgColor.copy(alpha = 0.88f),
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Draggable, collapsible Floating Quick Calculator anchored inside the Editor viewport.
 * Lets users calculate mid-note and stamp results directly onto the canvas page.
 */
@Composable
fun FloatingQuickCalculator(
    visible: Boolean,
    areaSize: IntSize,
    darkUi: Boolean,
    onInsertToCanvas: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val scheme = MaterialTheme.colorScheme

    var expression by remember { mutableStateOf("") }
    var lastEvaluatedResult by remember { mutableStateOf("0") }
    var minimized by remember { mutableStateOf(false) }
    var showSciRow by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<CalcHistoryEntry>() }

    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var initializedPos by remember { mutableStateOf(false) }
    var offsetX by remember { mutableIntStateOf(24) }
    var offsetY by remember { mutableIntStateOf(72) }

    val marginPx = (12f * density).roundToInt()
    val effectiveOffset = remember(offsetX, offsetY, cardSize, areaSize, initializedPos) {
        if (!initializedPos && areaSize.width > 0) {
            val defaultW = if (cardSize.width > 0) cardSize.width else (284f * density).roundToInt()
            val startX = (areaSize.width - defaultW - (20f * density).roundToInt()).coerceAtLeast(marginPx)
            val startY = (76f * density).roundToInt()
            ToolbarGeometry.clampFloatingOffset(
                desiredX = startX,
                desiredY = startY,
                pillSize = if (cardSize.width > 0) cardSize else IntSize(defaultW, (360f * density).roundToInt()),
                areaSize = areaSize,
                marginPx = marginPx,
            )
        } else {
            ToolbarGeometry.clampFloatingOffset(
                desiredX = offsetX,
                desiredY = offsetY,
                pillSize = cardSize,
                areaSize = areaSize,
                marginPx = marginPx,
            )
        }
    }

    val livePreview = remember(expression) {
        if (expression.isBlank()) null else QuickCalculatorEngine.evaluateFormatted(expression)
    }

    fun commitEquals() {
        if (expression.isBlank()) return
        val res = QuickCalculatorEngine.evaluateFormatted(expression)
        if (res != null) {
            history.add(0, CalcHistoryEntry(expression = expression, result = res))
            if (history.size > 10) history.removeAt(history.lastIndex)
            lastEvaluatedResult = res
            expression = res
        } else {
            lastEvaluatedResult = "Error"
        }
    }

    fun copyResult() {
        val toCopy = livePreview ?: lastEvaluatedResult
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Calculation", toCopy))
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
        modifier = modifier
            .offset { effectiveOffset }
            .onSizeChanged { cardSize = it },
    ) {
        val bg = if (darkUi) Color(0xF5151827) else Color(0xFAFFFFFF)
        val fg = if (darkUi) Color(0xFFF4F6FF) else Color(0xFF141827)
        val panelBg = if (darkUi) Color(0xFF0E111C) else Color(0xFFF3F5FA)
        val borderCol = if (darkUi) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)

        val dragModifier = Modifier.pointerInput(areaSize, cardSize) {
            detectDragGestures(
                onDragStart = {
                    if (!initializedPos) {
                        offsetX = effectiveOffset.x
                        offsetY = effectiveOffset.y
                        initializedPos = true
                    }
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val clamped = ToolbarGeometry.clampFloatingOffset(
                        desiredX = offsetX + dragAmount.x.roundToInt(),
                        desiredY = offsetY + dragAmount.y.roundToInt(),
                        pillSize = cardSize,
                        areaSize = areaSize,
                        marginPx = marginPx,
                    )
                    offsetX = clamped.x
                    offsetY = clamped.y
                },
            )
        }

        if (minimized) {
            Surface(
                shape = CircleShape,
                color = bg,
                border = BorderStroke(1.2.dp, scheme.primary.copy(alpha = 0.45f)),
                shadowElevation = 14.dp,
                modifier = dragModifier.clickable { minimized = false },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickCalculatorGlyph(tint = scheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = livePreview ?: lastEvaluatedResult,
                        style = ProFontVoice.metricMono().copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = fg,
                        maxLines = 1,
                    )
                    Icon(
                        Icons.Rounded.ExpandMore,
                        contentDescription = "Expand calculator",
                        tint = fg.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(fg.copy(alpha = 0.08f))
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = fg.copy(alpha = 0.72f), modifier = Modifier.size(13.dp))
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = bg,
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = 18.dp,
                modifier = Modifier.width(284.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Draggable title bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .then(dragModifier)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(scheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            QuickCalculatorGlyph(tint = scheme.primary, modifier = Modifier.size(16.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick Calculator",
                                style = ProFontVoice.bookTitle().copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = fg,
                                maxLines = 1,
                            )
                            Text(
                                text = "DRAG TO MOVE",
                                style = ProFontVoice.microMeta().copy(fontSize = 8.5.sp),
                                color = fg.copy(alpha = 0.48f),
                                maxLines = 1,
                            )
                        }
                        Surface(
                            onClick = { showSciRow = !showSciRow },
                            shape = RoundedCornerShape(9.dp),
                            color = if (showSciRow) scheme.primary.copy(alpha = 0.18f) else fg.copy(alpha = 0.06f),
                        ) {
                            Text(
                                text = "fx",
                                style = ProFontVoice.whisperItalic().copy(fontSize = 12.sp),
                                color = if (showSciRow) scheme.primary else fg.copy(alpha = 0.75f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(fg.copy(alpha = 0.07f))
                                .clickable { minimized = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.ExpandLess, contentDescription = "Minimize", tint = fg.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(fg.copy(alpha = 0.07f))
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = fg.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Display screen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(panelBg)
                            .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        if (history.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                history.take(5).forEach { entry ->
                                    Surface(
                                        onClick = {
                                            expression = QuickCalculatorEngine.appendToken(expression, entry.result)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = fg.copy(alpha = 0.06f),
                                    ) {
                                        Text(
                                            text = "${entry.expression}=${entry.result}",
                                            style = ProFontVoice.metricMono().copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                            color = fg.copy(alpha = 0.62f),
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        Text(
                            text = expression.ifBlank { "0" },
                            style = ProFontVoice.metricMono().copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            color = fg.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = livePreview ?: lastEvaluatedResult,
                            style = ProFontVoice.metricMono().copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Quick Insert / Copy strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            onClick = {
                                val answer = livePreview ?: lastEvaluatedResult
                                if (answer != "Error") onInsertToCanvas(answer)
                            },
                            shape = RoundedCornerShape(11.dp),
                            color = scheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.PostAdd, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Insert Result",
                                    style = ProFontVoice.actionLabel().copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                    color = scheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                val answer = livePreview ?: lastEvaluatedResult
                                if (answer != "Error") {
                                    val text = if (expression.isNotBlank() && expression != answer) {
                                        "$expression = $answer"
                                    } else {
                                        answer
                                    }
                                    onInsertToCanvas(text)
                                }
                            },
                            shape = RoundedCornerShape(11.dp),
                            color = fg.copy(alpha = 0.06f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Insert Eq.",
                                    style = ProFontVoice.actionLabel().copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                    color = fg.copy(alpha = 0.84f),
                                    maxLines = 1,
                                )
                            }
                        }
                        Surface(
                            onClick = { copyResult() },
                            shape = RoundedCornerShape(11.dp),
                            color = fg.copy(alpha = 0.06f),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = fg.copy(alpha = 0.78f), modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    // Optional scientific mini-row
                    AnimatedVisibility(visible = showSciRow) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            val sciKeys = listOf("(" to "(", ")" to ")", "√" to "√(", "x²" to "^2", "π" to "π", "^" to "^")
                            sciKeys.forEach { (label, tok) ->
                                CalcKeyButton(
                                    label = label,
                                    bg = fg.copy(alpha = 0.07f),
                                    fg = fg.copy(alpha = 0.86f),
                                    height = 34.dp,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    expression = QuickCalculatorEngine.appendToken(expression, tok)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Main 4x5 tactile keypad
                    val numBg = if (darkUi) Color(0xFF1F2437) else Color(0xFFF3F4F8)
                    val opBg = scheme.primary.copy(alpha = if (darkUi) 0.22f else 0.12f)
                    val opFg = if (darkUi) Color(0xFFFFB26B) else scheme.primary
                    val utilBg = if (darkUi) Color(0xFF282E44) else Color(0xFFE7EAF2)

                    val rows: List<List<Triple<String, Color, Color>>> = listOf(
                        listOf(
                            Triple("AC", Color(0xFFEF4444).copy(alpha = 0.16f), Color(0xFFEF4444)),
                            Triple("⌫", utilBg, fg),
                            Triple("%", utilBg, fg),
                            Triple("÷", opBg, opFg),
                        ),
                        listOf(
                            Triple("7", numBg, fg),
                            Triple("8", numBg, fg),
                            Triple("9", numBg, fg),
                            Triple("×", opBg, opFg),
                        ),
                        listOf(
                            Triple("4", numBg, fg),
                            Triple("5", numBg, fg),
                            Triple("6", numBg, fg),
                            Triple("−", opBg, opFg),
                        ),
                        listOf(
                            Triple("1", numBg, fg),
                            Triple("2", numBg, fg),
                            Triple("3", numBg, fg),
                            Triple("+", opBg, opFg),
                        ),
                        listOf(
                            Triple("±", utilBg, fg),
                            Triple("0", numBg, fg),
                            Triple(".", numBg, fg),
                            Triple("=", scheme.primary, Color.White),
                        ),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                row.forEach { (key, keyBg, keyFg) ->
                                    CalcKeyButton(
                                        label = key,
                                        bg = keyBg,
                                        fg = keyFg,
                                        height = 40.dp,
                                        fontSize = if (key in setOf("AC", "±")) 13.sp else 16.sp,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        when (key) {
                                            "AC" -> {
                                                expression = ""
                                                lastEvaluatedResult = "0"
                                            }
                                            "⌫" -> expression = QuickCalculatorEngine.backspace(expression)
                                            "±" -> expression = QuickCalculatorEngine.toggleSign(expression)
                                            "=" -> commitEquals()
                                            else -> expression = QuickCalculatorEngine.appendToken(expression, key)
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
}

@Composable
private fun CalcKeyButton(
    label: String,
    bg: Color,
    fg: Color,
    height: androidx.compose.ui.unit.Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .tactilePressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = ProFontVoice.metricMono().copy(fontSize = fontSize, fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
        )
    }
}
