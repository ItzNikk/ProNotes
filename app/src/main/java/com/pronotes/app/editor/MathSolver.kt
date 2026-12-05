package com.pronotes.app.editor

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Offline Apple Notes-style math engine for handwritten "Write to Math" & Lasso Solve.
 * Supports arithmetic, percentages (including `150 + 20%` and `20% of 150`), powers/roots,
 * scientific & trig functions, combinatorics (`nCr`/`nPr`), absolute value bars (`|x|`),
 * unit conversions (`5 km to mi`, `100 f to c`), multi-line variables (`x = 5`, `2x + 3 =`),
 * and linear, quadratic & numeric root equation solving.
 */
object MathSolver {
    private const val superscripts = "\u2070\u00B9\u00B2\u00B3\u2074\u2075\u2076\u2077\u2078\u2079\u207A\u207B"
    private val raisedRun = Regex("[$superscripts]+")
    private val multiplicationX = Regex("(?<=[0-9)])\\s+[xX]\\s+(?=[0-9(])")
    private val variableToken = Regex("(?<![a-zA-Z])[a-zA-Z](?![a-zA-Z])")
    private val assignmentPattern = Regex("^([a-zA-Z][a-zA-Z0-9_]{0,11})\\s*=\\s*(.+)$")
    private val unitConversionPattern = Regex(
        "^([+-]?[0-9]+(?:\\.[0-9]+)?)\\s*([°a-zA-Z/]+)\\s+(?:to|in|->|=>)\\s+([°a-zA-Z/]+)$",
        RegexOption.IGNORE_CASE,
    )
    private val percentOfPattern = Regex(
        "^([0-9]+(?:\\.[0-9]+)?)\\s*%\\s*of\\s*(.+)$",
        RegexOption.IGNORE_CASE,
    )
    private val percentAddSubPattern = Regex(
        "^([0-9]+(?:\\.[0-9]+)?)\\s*([+-])\\s*([0-9]+(?:\\.[0-9]+)?)\\s*%$",
    )
    private val combPermPattern = Regex(
        "(?<=\\b|\\s|^)([0-9]+)\\s*(n?[cCpP]r?)\\s*([0-9]+)(?=\\b|\\s|$)",
    )
    private val absBarsPattern = Regex("\\|([^|]+)\\|")

    private val reservedWords = setOf(
        "pi", "tau", "e", "phi", "sin", "cos", "tan", "asin", "acos", "atan",
        "sinh", "cosh", "tanh", "sqrt", "cbrt", "log", "log2", "ln", "abs",
        "exp", "floor", "ceil", "round", "mod", "div", "of", "to", "in",
    )

    private fun normalizePowers(input: String): String = raisedRun.replace(input) { match ->
        val exponent = match.value.map { "0123456789+-"[superscripts.indexOf(it)] }.joinToString("")
        "^($exponent)"
    }

    private fun normalizeBase(raw: String): String {
        var s = normalizePowers(raw.trim())
            .replace('\u2215', '/').replace('\u2044', '/').replace('\uFF0F', '/')
            .replace('\uFF0B', '+').replace('\uFF0D', '-').replace('\uFF1D', '=')
            .replace('\u22C5', '*').replace('\u2217', '*')
            .replace('\u00F7', '/').replace("**", "^").replace('\uFF3E', '^')
            .replace(Regex("\\bdiv\\b", RegexOption.IGNORE_CASE), "/")
            .replace("\u221B", "cbrt")
            .replace("\u00BD", "(1/2)").replace("\u00BC", "(1/4)").replace("\u00BE", "(3/4)")
            .replace("\u2153", "(1/3)").replace("\u2154", "(2/3)")
            .replace('\u2011', '-').replace('\u204E', '*')
            .replace(Regex("(?<=\\d),(?=\\d{3}(?!\\d))"), "")
            .replace(Regex("(?<=\\d)\\s*:\\s*(?=\\d)"), "/")
            .replace(multiplicationX, "*")
            .replace('−', '-').replace('–', '-').replace('—', '-')
            .replace('×', '*').replace('÷', '/').replace('·', '*')
            .replace("√", "sqrt")
            .replace("π", "pi")
            .replace("τ", "tau")
            .replace("φ", "phi")
            .replace("°", "")
        // Convert |expr| into abs(expr) iteratively for nested or multiple pairs
        repeat(3) {
            val next = absBarsPattern.replace(s, "abs($1)")
            if (next == s) return@repeat
            s = next
        }
        return s.trim()
    }

    /**
     * Extracts a variable definition like `x = 5` or `rate = 12 * 4` so subsequent equations
     * on the same page can reference it automatically.
     */
    fun extractVariableAssignment(raw: String, existing: Map<String, Double> = emptyMap()): Pair<String, Double>? {
        val normalized = normalizeBase(raw).trimEnd('?', '\uFF1F').trim()
        if (normalized.isBlank() || normalized.length > 160) return null
        val m = assignmentPattern.matchEntire(normalized) ?: return null
        val name = m.groupValues[1].lowercase(Locale.US)
        if (name in reservedWords) return null
        val rhs = m.groupValues[2].trim()
        if (rhs.isEmpty() || '=' in rhs) return null
        // Do not treat `x = x + 1` as an assignment; that belongs to equation solving.
        if (Regex("(?<![a-zA-Z0-9_])$name(?![a-zA-Z0-9_])", RegexOption.IGNORE_CASE).containsMatchIn(rhs)) return null
        val value = evalWithVariables(rhs, existing) ?: return null
        if (!value.isFinite()) return null
        return name to value
    }

    internal fun solveHandwritten(raw: String, variables: Map<String, Double> = emptyMap()): String? {
        val input = raw.trim().trimEnd('?', '\uFF1F').trimEnd().replace('\uFF1D', '=')
        if ('=' !in input || input.length > 220) return null
        val solution = solveExpression(input, variables) ?: return null
        return solution.substringAfterLast('=').trim()
    }

    fun solveExpression(raw: String, variables: Map<String, Double> = emptyMap()): String? {
        val rawNorm = normalizeBase(raw)
        if (rawNorm.isBlank() || rawNorm.length > 220) return null

        val queryNoTrailingEq = rawNorm.removeSuffix("?").trimEnd().removeSuffix("=").trim()

        // 1. Unit conversions: e.g. "5 km to mi =" or "100 f to c ="
        solveUnitConversion(queryNoTrailingEq)?.let { return it }

        // 2. Percentage helpers BEFORE rewriting "% of":
        //    - "20% of 150" / "15% of (200 + 40)"
        percentOfPattern.matchEntire(queryNoTrailingEq)?.let { m ->
            val pct = m.groupValues[1].toDoubleOrNull() ?: return@let
            val total = evalWithVariables(m.groupValues[2].trim(), variables) ?: return@let
            if (total.isFinite()) return "$queryNoTrailingEq = ${formatNum(pct / 100.0 * total)}"
        }
        //    - "150 + 20%" = 180, "200 - 15%" = 170
        percentAddSubPattern.matchEntire(queryNoTrailingEq)?.let { m ->
            val base = m.groupValues[1].toDoubleOrNull() ?: return@let
            val op = m.groupValues[2]
            val pct = m.groupValues[3].toDoubleOrNull() ?: return@let
            val delta = base * (pct / 100.0)
            val ans = if (op == "+") base + delta else base - delta
            if (ans.isFinite()) return "$queryNoTrailingEq = ${formatNum(ans)}"
        }

        val trimmed = rawNorm.replace(Regex("%\\s*of\\s*", RegexOption.IGNORE_CASE), "%*")

        // 3. Equation solving when '=' sits between two non-empty sides and contains an unknown variable:
        //    e.g. "2x + 3 = 7", "x^2 - 5x + 6 = 0", "x^3 = 27"
        if (trimmed.contains('=') && !trimmed.endsWith('=')) {
            val eqSides = trimmed.split("=", limit = 2).map { it.trim() }
            if (eqSides.size == 2 && eqSides.all { it.isNotEmpty() }) {
                val unknownVars = findUnknownVariables(trimmed, variables)
                if (unknownVars.size == 1) {
                    solveEquation(trimmed, unknownVars.first(), variables)?.let { return it }
                }
            }
        }

        val cleaned = preprocessArithmetic(queryNoTrailingEq)
        if (cleaned.isBlank()) return null
        val substituted = substituteVariables(cleaned, variables)
        if (!Regex("\\d").containsMatchIn(substituted) && !Regex("\\b(pi|tau|phi|e)\\b", RegexOption.IGNORE_CASE).containsMatchIn(substituted)) {
            return null
        }
        val value = evalParsed(substituted) ?: return null
        if (!value.isFinite()) return null
        return "$cleaned = ${formatNum(value)}"
    }

    private fun preprocessArithmetic(input: String): String {
        var s = input
            .replace(Regex("%\\s*of\\s*", RegexOption.IGNORE_CASE), "%*")
            .replace(Regex("(?<=\\d)[lI](?=\\d)|(?<=^)[lI](?=\\s*[+\\-*/])"), "1")
            .replace(Regex("(\\d|\\))\\s*[xX]\\s*(\\d|\\()"), "$1 * $2")
        // Expand combinatorics tokens like "5C2", "10 nCr 3", "5P2", "6 nPr 2"
        s = combPermPattern.replace(s) { m ->
            val n = m.groupValues[1].toIntOrNull() ?: return@replace m.value
            val op = m.groupValues[2].lowercase(Locale.US)
            val r = m.groupValues[3].toIntOrNull() ?: return@replace m.value
            val isComb = op == "c" || op == "ncr"
            val isPerm = op == "p" || op == "npr"
            if (!isComb && !isPerm) return@replace m.value
            val res = if (isComb) nCr(n, r) else nPr(n, r)
            if (res != null && res.isFinite()) formatNum(res) else m.value
        }
        // Auto-balance trailing missing ')' from handwriting OCR
        val open = s.count { it == '(' }
        val close = s.count { it == ')' }
        if (open > close && open - close <= 3) {
            s += ")".repeat(open - close)
        }
        return s.trim()
    }

    private fun substituteVariables(expr: String, variables: Map<String, Double>): String {
        if (variables.isEmpty()) return expr
        var out = expr
        // Substitute longer names first to avoid partial shadowing
        for ((name, value) in variables.entries.sortedByDescending { it.key.length }) {
            if (name in reservedWords || !value.isFinite()) continue
            val regex = Regex("(?<![a-zA-Z_])${Regex.escape(name)}(?![a-zA-Z0-9_])", RegexOption.IGNORE_CASE)
            out = regex.replace(out) { "(${value})" }
        }
        return out
    }

    private fun evalWithVariables(expr: String, variables: Map<String, Double>): Double? {
        val cleaned = preprocessArithmetic(expr)
        val substituted = substituteVariables(cleaned, variables)
        return evalParsed(substituted)
    }

    private fun evalParsed(expr: String): Double? =
        runCatching { Parser(expr).parse() }.getOrNull()?.takeIf(Double::isFinite)

    private fun findUnknownVariables(eq: String, knownVariables: Map<String, Double>): List<String> {
        val known = knownVariables.keys.mapTo(hashSetOf()) { it.lowercase(Locale.US) }
        return variableToken.findAll(eq)
            .map { it.value.lowercase(Locale.US) }
            .filter { it !in reservedWords && it !in known }
            .distinct()
            .toList()
    }

    private fun nCr(n: Int, r: Int): Double? {
        if (n < 0 || r < 0 || r > n || n > 170) return null
        val k = minOf(r, n - r)
        var res = 1.0
        for (i in 1..k) {
            res = res * (n - k + i) / i
        }
        return res
    }

    private fun nPr(n: Int, r: Int): Double? {
        if (n < 0 || r < 0 || r > n || n > 170) return null
        var res = 1.0
        for (i in 0 until r) res *= (n - i)
        return res
    }

    private fun formatNum(value: Double): String {
        val clean = if (abs(value) < 1e-12) 0.0 else value
        if (abs(clean) >= 1e12 || (clean != 0.0 && abs(clean) < 1e-4)) {
            return String.format(Locale.US, "%.4e", clean)
                .replace(Regex("0+e"), "e")
                .replace(".e", "e")
        }
        val rounded = round(clean)
        return if (abs(clean - rounded) < 1e-6 && abs(rounded) < Long.MAX_VALUE.toDouble()) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", clean).trimEnd('0').trimEnd('.')
        }
    }

    // --------------------------------------------------------- Unit Conversions

    private data class UnitDef(val group: String, val toBase: Double, val label: String)

    private val unitMap: Map<String, UnitDef> = mapOf(
        // Length (base: meter)
        "mm" to UnitDef("len", 0.001, "mm"),
        "cm" to UnitDef("len", 0.01, "cm"),
        "m" to UnitDef("len", 1.0, "m"),
        "km" to UnitDef("len", 1000.0, "km"),
        "in" to UnitDef("len", 0.0254, "in"),
        "inch" to UnitDef("len", 0.0254, "in"),
        "inches" to UnitDef("len", 0.0254, "in"),
        "ft" to UnitDef("len", 0.3048, "ft"),
        "yd" to UnitDef("len", 0.9144, "yd"),
        "mi" to UnitDef("len", 1609.344, "mi"),
        "mile" to UnitDef("len", 1609.344, "mi"),
        "miles" to UnitDef("len", 1609.344, "mi"),
        // Mass (base: kilogram)
        "mg" to UnitDef("mass", 1e-6, "mg"),
        "g" to UnitDef("mass", 0.001, "g"),
        "kg" to UnitDef("mass", 1.0, "kg"),
        "oz" to UnitDef("mass", 0.028349523125, "oz"),
        "lb" to UnitDef("mass", 0.45359237, "lb"),
        "lbs" to UnitDef("mass", 0.45359237, "lb"),
        // Volume (base: liter)
        "ml" to UnitDef("vol", 0.001, "mL"),
        "l" to UnitDef("vol", 1.0, "L"),
        "gal" to UnitDef("vol", 3.785411784, "gal"),
        "cup" to UnitDef("vol", 0.2365882365, "cup"),
        "cups" to UnitDef("vol", 0.2365882365, "cups"),
        // Time (base: second)
        "ms" to UnitDef("time", 0.001, "ms"),
        "s" to UnitDef("time", 1.0, "s"),
        "sec" to UnitDef("time", 1.0, "s"),
        "min" to UnitDef("time", 60.0, "min"),
        "mins" to UnitDef("time", 60.0, "min"),
        "h" to UnitDef("time", 3600.0, "hr"),
        "hr" to UnitDef("time", 3600.0, "hr"),
        "hrs" to UnitDef("time", 3600.0, "hr"),
        "day" to UnitDef("time", 86400.0, "days"),
        "days" to UnitDef("time", 86400.0, "days"),
        // Data (base: byte, decimal/binary standard 1024)
        "b" to UnitDef("data", 1.0, "B"),
        "kb" to UnitDef("data", 1024.0, "KB"),
        "mb" to UnitDef("data", 1024.0 * 1024.0, "MB"),
        "gb" to UnitDef("data", 1024.0 * 1024.0 * 1024.0, "GB"),
        "tb" to UnitDef("data", 1024.0 * 1024.0 * 1024.0 * 1024.0, "TB"),
        // Speed (base: m/s)
        "m/s" to UnitDef("speed", 1.0, "m/s"),
        "km/h" to UnitDef("speed", 1.0 / 3.6, "km/h"),
        "kph" to UnitDef("speed", 1.0 / 3.6, "km/h"),
        "mph" to UnitDef("speed", 0.44704, "mph"),
        // Angle (base: radian)
        "rad" to UnitDef("angle", 1.0, "rad"),
        "deg" to UnitDef("angle", PI / 180.0, "deg"),
    )

    private fun solveUnitConversion(query: String): String? {
        val m = unitConversionPattern.matchEntire(query.trim()) ?: return null
        val amount = m.groupValues[1].toDoubleOrNull() ?: return null
        val fromRaw = m.groupValues[2].lowercase(Locale.US).removePrefix("°")
        val toRaw = m.groupValues[3].lowercase(Locale.US).removePrefix("°")
        if (fromRaw == toRaw) return null

        // Temperature conversions
        val tempUnits = setOf("c", "f", "k")
        if (fromRaw in tempUnits && toRaw in tempUnits) {
            val celsius = when (fromRaw) {
                "c" -> amount
                "f" -> (amount - 32.0) * 5.0 / 9.0
                "k" -> amount - 273.15
                else -> return null
            }
            val converted = when (toRaw) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> return null
            }
            val suffix = when (toRaw) {
                "c" -> "°C"
                "f" -> "°F"
                else -> "K"
            }
            return "$query = ${formatNum(converted)} $suffix"
        }

        val from = unitMap[fromRaw] ?: return null
        val to = unitMap[toRaw] ?: return null
        if (from.group != to.group) return null
        val converted = amount * from.toBase / to.toBase
        if (!converted.isFinite()) return null
        return "$query = ${formatNum(converted)} ${to.label}"
    }

    // --------------------------------------------------------- Equation Solver

    /** Solves linear, quadratic, and smooth 1-variable equations (with verification against residual). */
    private fun solveEquation(eq: String, symbol: String, knownVariables: Map<String, Double>): String? {
        val parts = eq.split("=", limit = 2).map { preprocessArithmetic(it.trim()) }
        if (parts.size != 2 || parts.any { it.isEmpty() }) return null
        val leftBase = substituteVariables(parts[0], knownVariables)
        val rightBase = substituteVariables(parts[1], knownVariables)
        val token = Regex("(?<![a-zA-Z])${Regex.escape(symbol)}(?![a-zA-Z])", RegexOption.IGNORE_CASE)
        fun evalAt(side: String, x: Double): Double = Parser(side.replace(token) { "($x)" }).parse()
        fun residual(x: Double): Double = evalAt(leftBase, x) - evalAt(rightBase, x)
        fun verified(x: Double): Boolean {
            if (!x.isFinite()) return false
            val l = runCatching { evalAt(leftBase, x) }.getOrNull() ?: return false
            val r = runCatching { evalAt(rightBase, x) }.getOrNull() ?: return false
            return l.isFinite() && r.isFinite() && abs(l - r) <= 1e-6 * maxOf(1.0, abs(l), abs(r))
        }

        // Fast exact path for linear & quadratic polynomials
        val polyRoots = runCatching {
            val c = residual(0.0)
            val plus = residual(1.0)
            val minus = residual(-1.0)
            val a = (plus + minus) / 2.0 - c
            val b = (plus - minus) / 2.0
            require(listOf(a, b, c).all(Double::isFinite))
            for (x in listOf(-3.0, -2.0, 0.5, 2.0, 4.0)) {
                val expected = (a * x + b) * x + c
                require(abs(residual(x) - expected) <= 1e-7 * maxOf(1.0, abs(expected)))
            }
            val answers = if (abs(a) < 1e-10) {
                require(abs(b) >= 1e-10)
                listOf(-c / b)
            } else {
                val discriminant = b * b - 4.0 * a * c
                if (discriminant < 0.0) return "$eq -> $symbol = No real roots"
                val q = -0.5 * (b + java.lang.Math.copySign(sqrt(discriminant), b))
                if (q == 0.0) listOf(0.0) else listOf(q / a, c / q)
            }
            require(answers.all(::verified))
            answers.sorted().map(::formatNum).distinct()
        }.getOrNull()
        if (polyRoots != null && polyRoots.isNotEmpty()) {
            return "$eq -> $symbol = ${polyRoots.joinToString(", ")}"
        }

        // Generalized numeric root finder (bracketed bisection + secant polish) for cubics, roots, exponentials:
        // e.g. x^3 = 27 -> 3, 2^x = 16 -> 4, sqrt(x) = 5 -> 25
        val numericRoots = mutableListOf<Double>()
        val probePoints = doubleArrayOf(
            -1000.0, -250.0, -64.0, -25.0, -10.0, -5.0, -3.0, -2.0, -1.0, -0.5,
            0.0, 0.25, 0.5, 1.0, 1.5, 2.0, 3.0, 4.0, 5.0, 8.0, 10.0, 16.0, 25.0, 50.0, 100.0, 250.0, 1000.0,
        )
        fun addUnique(root: Double) {
            if (!verified(root)) return
            val snapped = if (abs(root - round(root)) < 1e-5 && verified(round(root))) round(root) else root
            if (numericRoots.none { abs(it - snapped) < 1e-4 }) numericRoots += snapped
        }
        for (i in 0 until probePoints.lastIndex) {
            val x0 = probePoints[i]
            val x1 = probePoints[i + 1]
            val f0 = runCatching { residual(x0) }.getOrNull()?.takeIf(Double::isFinite) ?: continue
            if (abs(f0) < 1e-7) addUnique(x0)
            val f1 = runCatching { residual(x1) }.getOrNull()?.takeIf(Double::isFinite) ?: continue
            if (abs(f1) < 1e-7) addUnique(x1)
            if ((f0 < 0.0 && f1 > 0.0) || (f0 > 0.0 && f1 < 0.0)) {
                var lo = x0
                var hi = x1
                var flo = f0
                repeat(64) {
                    val mid = 0.5 * (lo + hi)
                    val fmid = runCatching { residual(mid) }.getOrNull()?.takeIf(Double::isFinite) ?: return@repeat
                    if (abs(fmid) < 1e-10) {
                        lo = mid; hi = mid; return@repeat
                    }
                    if ((flo < 0.0 && fmid < 0.0) || (flo > 0.0 && fmid > 0.0)) {
                        lo = mid; flo = fmid
                    } else {
                        hi = mid
                    }
                }
                addUnique(0.5 * (lo + hi))
            }
        }
        if (numericRoots.isEmpty()) return null
        val formatted = numericRoots.sorted().take(4).map(::formatNum).distinct()
        return "$eq -> $symbol = ${formatted.joinToString(", ")}"
    }

    // --------------------------------------------------------- Recursive Descent Parser

    private class Parser(private val s: String) {
        private var pos = -1
        private var ch = 0

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            while (ch == ' '.code) nextChar()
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
                    eatWord("mod") -> {
                        val d = parseFactor()
                        if (abs(d) < 1e-12) Double.NaN else x % d
                    }
                    ch == '('.code || ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code -> x * parseFactor()
                    else -> return x
                }
            }
        }

        private fun eatWord(word: String): Boolean {
            while (ch == ' '.code) nextChar()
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
            while (ch == ' '.code) nextChar()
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
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code || ch in '0'.code..'9'.code) nextChar()
                val func = s.substring(startPos, pos).lowercase(Locale.US)
                x = when (func) {
                    "pi" -> PI
                    "tau" -> 2.0 * PI
                    "phi" -> 1.618033988749895
                    "e" -> Math.E
                    else -> {
                        val arg = parseFactor()
                        when (func) {
                            "sqrt" -> sqrt(arg)
                            "cbrt" -> Math.cbrt(arg)
                            "sin" -> sin(Math.toRadians(arg))
                            "cos" -> cos(Math.toRadians(arg))
                            "tan" -> tan(Math.toRadians(arg))
                            "asin" -> Math.toDegrees(asin(arg))
                            "acos" -> Math.toDegrees(acos(arg))
                            "atan" -> Math.toDegrees(atan(arg))
                            "sinh" -> sinh(arg)
                            "cosh" -> cosh(arg)
                            "tanh" -> tanh(arg)
                            "log", "log10" -> log10(arg)
                            "log2" -> log2(arg)
                            "ln" -> ln(arg)
                            "abs" -> abs(arg)
                            "exp" -> exp(arg)
                            "floor" -> floor(arg)
                            "ceil" -> ceil(arg)
                            "round" -> round(arg)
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
