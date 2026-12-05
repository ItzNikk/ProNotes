package com.pronotes.app.editor

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Lightweight offline math evaluator for handwritten "Write to Math" recognition.
 */
object MathSolver {
    private const val superscripts = "\u2070\u00B9\u00B2\u00B3\u2074\u2075\u2076\u2077\u2078\u2079\u207A\u207B"
    private val raisedRun = Regex("[$superscripts]+")

    private fun normalizePowers(input: String): String = raisedRun.replace(input) { match ->
        val exponent = match.value.map { "0123456789+-"[superscripts.indexOf(it)] }.joinToString("")
        "^($exponent)"
    }
    private val multiplicationX = Regex("(?<=[0-9)])\\s+[xX]\\s+(?=[0-9(])")
    private val variable = Regex("(?<![a-z])[a-z](?![a-z])", RegexOption.IGNORE_CASE)

    internal fun solveHandwritten(raw: String): String? {
        val input = raw.trim().trimEnd('?', '\uFF1F').trimEnd().replace('\uFF1D', '=')
        if ('=' !in input || input.length > 200) return null
        val solution = solveExpression(input) ?: return null
        return solution.substringAfterLast('=').trim()
    }

    fun solveExpression(raw: String): String? {
        val trimmed = normalizePowers(raw.trim())
            .replace('\u2215', '/').replace('\u2044', '/').replace('\uFF0F', '/')
            .replace('\uFF0B', '+').replace('\uFF0D', '-').replace('\uFF1D', '=')
            .replace('\u22C5', '*').replace('\u2217', '*')
            .replace('\u00F7', '/').replace("**", "^").replace('\uFF3E', '^')
            .replace(Regex("\\bdiv\\b", RegexOption.IGNORE_CASE), "/")
            .replace("\u221B", "cbrt").replace("\u2074", "^4")
            .replace("\u00BD", "(1/2)").replace("\u00BC", "(1/4)").replace("\u00BE", "(3/4)")
            .replace("\u2153", "(1/3)").replace("\u2154", "(2/3)")
            .replace('\u2011', '-').replace('\u204E', '*')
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
            solveEquation(trimmed)?.let { return it }
        }

        val cleaned = trimmed
            .replace(Regex("(?<=\\d)[lI](?=\\d)|(?<=^)[lI](?=\\s*[+\\-*/])"), "1")
            .replace(Regex("(\\d|\\))\\s*[xX]\\s*(\\d|\\()"), "$1 * $2")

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

    /** Verify the polynomial fit and each root against the original expression. */
    private fun solveEquation(eq: String): String? {
        val parts = eq.split("=", limit = 2).map { it.trim() }
        if (parts.size != 2 || parts.any { it.isEmpty() }) return null
        val variables = variable.findAll(eq).map { it.value.lowercase() }.filter { it != "e" }.distinct().toList()
        val symbol = variables.singleOrNull() ?: return null
        val token = Regex("(?<![a-z])$symbol(?![a-z])", RegexOption.IGNORE_CASE)
        fun evalAt(side: String, x: Double): Double = Parser(side.replace(token) { "($x)" }).parse()
        fun residual(x: Double): Double = evalAt(parts[0], x) - evalAt(parts[1], x)

        val roots = runCatching {
            val c = residual(0.0)
            val plus = residual(1.0)
            val minus = residual(-1.0)
            val a = (plus + minus) / 2 - c
            val b = (plus - minus) / 2
            require(listOf(a, b, c).all(Double::isFinite))
            for (x in listOf(-3.0, -2.0, 0.5, 2.0, 4.0)) {
                val expected = (a * x + b) * x + c
                require(abs(residual(x) - expected) <= 1e-7 * maxOf(1.0, abs(expected)))
            }
            val answers = if (abs(a) < 1e-10) {
                require(abs(b) >= 1e-10)
                listOf(-c / b)
            } else {
                val discriminant = b * b - 4 * a * c
                if (discriminant < 0) return "$eq -> $symbol = No real roots"
                val q = -0.5 * (b + java.lang.Math.copySign(sqrt(discriminant), b))
                if (q == 0.0) listOf(0.0) else listOf(q / a, c / q)
            }
            require(answers.all { x ->
                if (!x.isFinite()) false else {
                    val left = evalAt(parts[0], x)
                    val right = evalAt(parts[1], x)
                    abs(left - right) <= 1e-7 * maxOf(1.0, abs(left), abs(right))
                }
            })
            answers.sorted().map(::formatNum).distinct()
        }.getOrNull() ?: return null
        return "$eq -> $symbol = ${roots.joinToString(", ")}"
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
                    eatWord("mod") -> x % parseFactor()
                    ch == '('.code || ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code -> x * parseFactor()
                    else -> return x
                }
            }
        }

        private fun eatWord(word: String): Boolean {
            if (!s.regionMatches(pos, word, 0, word.length, ignoreCase = true)) return false
            val end = pos + word.length
            if (s.getOrNull(end)?.isLetter() == true) return false
            repeat(word.length) { nextChar() }
            return true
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
                var value = s.substring(startPos, pos).toDouble()
                if (ch == 'E'.code || ch == 'e'.code) {
                    var end = pos + 1
                    if (s.getOrNull(end) in listOf('+', '-')) end++
                    val digits = end
                    while (s.getOrNull(end)?.isDigit() == true) end++
                    if (end > digits) {
                        value = s.substring(startPos, end).toDouble()
                        while (pos < end) nextChar()
                    }
                }
                x = value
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
                            "exp" -> kotlin.math.exp(arg)
                            "floor" -> kotlin.math.floor(arg)
                            "ceil" -> kotlin.math.ceil(arg)
                            else -> error("Unknown func: $func")
                        }
                    }
                }
            } else {
                error("Unexpected: $ch")
            }
            if (eat('!'.code)) {
                require(x in 0.0..170.0 && x == x.roundToInt().toDouble())
                x = (2..x.toInt()).fold(1.0) { acc, factor -> acc * factor }
            }
            if (eat('%'.code)) x /= 100.0
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
