package com.pronotes.app.editor

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Lightweight offline math evaluator for handwritten "Write to Math" recognition.
 */
object MathSolver {
    private val multiplicationX = Regex("(?<=[0-9)])\\s+[xX]\\s+(?=[0-9(])")
    private val implicitProduct = Regex("(?<=[0-9)])\\s*(?=\\(|sqrt\\b|cbrt\\b|pi\\b)")
    private val variable = Regex("(?<![a-z])[a-z](?![a-z])", RegexOption.IGNORE_CASE)

    internal fun solveHandwritten(raw: String): String? {
        val input = raw.trim().trimEnd('?', '\uFF1F').trimEnd().replace('\uFF1D', '=')
        if ('=' !in input || input.length > 200) return null
        val solution = solveExpression(input) ?: return null
        return solution.substringAfterLast('=').trim()
    }

    fun solveExpression(raw: String): String? {
        val trimmed = raw.trim()
            .replace('\u2215', '/').replace('\u2044', '/').replace('\uFF0F', '/')
            .replace('\uFF0B', '+').replace('\uFF0D', '-').replace('\uFF1D', '=')
            .replace('\u22C5', '*').replace('\u2217', '*')
            .replace("\u221B", "cbrt").replace("\u2074", "^4")
            .replace(Regex("(?<=\\d),(?=\\d{3}(?!\\d))"), "")
            .replace(Regex("(?<=\\d)\\s*:\\s*(?=\\d)"), "/")
            .replace(Regex("%\\s*of\\s*", RegexOption.IGNORE_CASE), "%*")
            .replace(multiplicationX, "*")
            .replace('−', '-').replace('–', '-').replace('—', '-')
            .replace('×', '*').replace('÷', '/').replace('·', '*')
            .replace("²", "^2").replace("³", "^3")
            .replace("√", "sqrt").replace("π", "pi")
        if (trimmed.isBlank() || trimmed.length > 200) return null

        // Percentage helper: e.g. "20% of 150"
        Regex("^([0-9]+(?:\\.[0-9]+)?)\\s*%\\s*of\\s*([0-9]+(?:\\.[0-9]+)?)$", RegexOption.IGNORE_CASE)
            .find(trimmed)?.let { m ->
                val pct = m.groupValues[1].toDoubleOrNull() ?: return@let
                val total = m.groupValues[2].toDoubleOrNull() ?: return@let
                return "$trimmed = ${formatNum(pct / 100.0 * total)}"
            }

        // Linear equation helper: e.g. "2x + 3 = 7" or "x - 5 = 10"
        if (trimmed.contains('=') && Regex("[a-zA-Z]").containsMatchIn(trimmed)) {
            solveLinearEquation(trimmed)?.let { return it }
        }

        val cleaned = trimmed
            .replace(Regex("(?<=\\d)[lI](?=\\d)|(?<=^)[lI](?=\\s*[+\\-*/])"), "1")
            .replace(Regex("(\\d|\\))\\s*[xX]\\s*(\\d|\\()"), "$1 * $2")
            .replace(implicitProduct, "*")
            .removeSuffix("?").trimEnd().removeSuffix("=")
            .trim()
        if (cleaned.isBlank() || !Regex("\\d").containsMatchIn(cleaned)) return null
        val value = runCatching { Parser(cleaned).parse() }.getOrNull() ?: return null
        if (!value.isFinite()) return null
        return "$cleaned = ${formatNum(value)}"
    }

    private fun formatNum(value: Double): String =
        if (abs(value - value.toLong()) < 1e-6) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }

    private fun solveLinearEquation(eq: String): String? {
        val parts = eq.split("=", limit = 2)
        if (parts.size != 2) return null
        val varChar = variable.find(eq)?.value?.singleOrNull() ?: return null
        val lhs = parts[0].trim()
        val rhs = parts[1].trim()
        if (lhs.isBlank() || rhs.isBlank()) return null

        fun evalAt(side: String, xVal: Double): Double? {
            val sub = side
                .replace(Regex("(\\d)\\s*$varChar"), "$1*($xVal)")
                .replace(varChar.toString(), "($xVal)")
            return runCatching { Parser(sub).parse() }.getOrNull()
        }

        val f0 = (evalAt(lhs, 0.0) ?: return null) - (evalAt(rhs, 0.0) ?: return null)
        val f1 = (evalAt(lhs, 1.0) ?: return null) - (evalAt(rhs, 1.0) ?: return null)
        val slope = f1 - f0
        if (!slope.isFinite() || abs(slope) < 1e-9) return null
        for (sample in listOf(-2.0, -1.0, 2.0, 3.0)) {
            val actual = (evalAt(lhs, sample) ?: return null) - (evalAt(rhs, sample) ?: return null)
            val expected = f0 + sample * slope
            if (!actual.isFinite() || abs(actual - expected) > 1e-7 * maxOf(1.0, abs(expected))) return null
        }
        val root = -f0 / slope
        if (!root.isFinite()) return null
        return "$eq  ⇒  $varChar = ${formatNum(root)}"
    }

    private class Parser(private val s: String) {
        private var pos = -1
        private var ch = 0

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < s.length) error("Unexpected char")
            return x
        }

        private fun nextChar() {
            ch = if (++pos < s.length) s[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (abs(d) < 1e-12) Double.NaN else x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                require(eat(')'.code))
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = s.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = s.substring(startPos, pos).lowercase()
                x = when (func) {
                    "pi" -> PI
                    "e" -> Math.E
                    else -> {
                        val arg = parseFactor()
                        when (func) {
                            "sqrt" -> sqrt(arg)
                            "cbrt" -> Math.cbrt(arg)
                            "sin" -> sin(Math.toRadians(arg))
                            "cos" -> cos(Math.toRadians(arg))
                            "tan" -> tan(Math.toRadians(arg))
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            "abs" -> abs(arg)
                            else -> error("Unknown func: $func")
                        }
                    }
                }
            } else {
                error("Unexpected: $ch")
            }
            if (eat('%'.code)) x /= 100.0
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
