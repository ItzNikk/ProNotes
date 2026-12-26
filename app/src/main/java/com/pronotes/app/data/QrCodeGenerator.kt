package com.pronotes.app.data

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/**
 * Pure-Kotlin, zero-dependency QR Code matrix generator (Byte mode, ECC Level L, Mask 0).
 * Supports Versions 1–8 (up to 192 UTF-8 bytes) — ideal for ProNotes pairing URIs.
 */
object QrCodeGenerator {

    // (totalDataCodewords, ecCodewordsPerBlock, numBlocks) for ECC Level L
    private data class VersionSpec(val version: Int, val dataBytes: Int, val ecPerBlock: Int, val blocks: Int)

    private val specs = listOf(
        VersionSpec(1, 19, 7, 1),
        VersionSpec(2, 34, 10, 1),
        VersionSpec(3, 55, 15, 1),
        VersionSpec(4, 80, 20, 1),
        VersionSpec(5, 108, 26, 1),
        VersionSpec(6, 136, 18, 2),
        VersionSpec(7, 156, 20, 2),
        VersionSpec(8, 194, 24, 2),
    )

    private val alignmentCenters = mapOf(
        1 to intArrayOf(),
        2 to intArrayOf(6, 18),
        3 to intArrayOf(6, 22),
        4 to intArrayOf(6, 26),
        5 to intArrayOf(6, 30),
        6 to intArrayOf(6, 34),
        7 to intArrayOf(6, 22, 38),
        8 to intArrayOf(6, 24, 42),
    )

    // GF(256) log / exp tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) gfExp[i] = gfExp[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeEc(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val buf = IntArray(data.size + ecLen)
        System.arraycopy(data, 0, buf, 0, data.size)
        for (i in data.indices) {
            val coef = buf[i]
            if (coef != 0) {
                for (j in 1 until gen.size) {
                    buf[i + j] = buf[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return buf.copyOfRange(data.size, buf.size)
    }

    fun encode(text: String): Array<BooleanArray>? {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = specs.firstOrNull { bytes.size + 2 <= it.dataBytes } ?: return null

        val bits = ArrayList<Int>(spec.dataBytes * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value shr i) and 1)
        }

        // Byte mode indicator (0100) + 8-bit length (versions 1–9)
        appendBits(0b0100, 4)
        appendBits(bytes.size, 8)
        for (b in bytes) appendBits(b.toInt() and 0xFF, 8)

        val capacityBits = spec.dataBytes * 8
        val terminator = minOf(4, capacityBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val dataCodewords = IntArray(spec.dataBytes)
        val usedBytes = bits.size / 8
        for (i in 0 until usedBytes) {
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i * 8 + b]
            dataCodewords[i] = v
        }
        val pad = intArrayOf(0xEC, 0x11)
        for (i in usedBytes until spec.dataBytes) dataCodewords[i] = pad[(i - usedBytes) % 2]

        // Split into blocks & compute EC
        val blockSize = spec.dataBytes / spec.blocks
        val dataBlocks = Array(spec.blocks) { i ->
            dataCodewords.copyOfRange(i * blockSize, (i + 1) * blockSize)
        }
        val ecBlocks = Array(spec.blocks) { i -> rsComputeEc(dataBlocks[i], spec.ecPerBlock) }

        val finalBytes = ArrayList<Int>(spec.dataBytes + spec.blocks * spec.ecPerBlock)
        for (i in 0 until blockSize) for (b in 0 until spec.blocks) finalBytes.add(dataBlocks[b][i])
        for (i in 0 until spec.ecPerBlock) for (b in 0 until spec.blocks) finalBytes.add(ecBlocks[b][i])

        val size = 17 + 4 * spec.version
        val modules = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunc[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) for (dc in -1..7) {
                val r = top + dr; val c = left + dc
                val inOuter = dr in 0..6 && dc in 0..6
                val dark = inOuter && (dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4))
                setFunc(r, c, dark)
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // Alignment patterns
        val centers = alignmentCenters[spec.version] ?: intArrayOf()
        for (cr in centers) for (cc in centers) {
            if ((cr == 6 && cc == 6) || (cr == 6 && cc == size - 7) || (cr == size - 7 && cc == 6)) continue
            for (dr in -2..2) for (dc in -2..2) {
                val dark = maxOf(abs(dr), abs(dc)) != 1
                setFunc(cr + dr, cc + dc, dark)
            }
        }

        // Dark module & reserve format info
        setFunc(4 * spec.version + 9, 8, true)
        for (i in 0..8) {
            if (i != 6) {
                if (!isFunc[8][i]) setFunc(8, i, false)
                if (!isFunc[i][8]) setFunc(i, 8, false)
            }
        }
        for (i in 0..7) {
            if (!isFunc[8][size - 1 - i]) setFunc(8, size - 1 - i, false)
            if (!isFunc[size - 1 - i][8]) setFunc(size - 1 - i, 8, false)
        }

        // Version info (version >= 7)
        if (spec.version >= 7) {
            val vBits = computeVersionInfo(spec.version)
            for (i in 0 until 18) {
                val bit = ((vBits shr i) and 1) == 1
                val r = i / 3; val c = size - 11 + (i % 3)
                setFunc(r, c, bit)
                setFunc(c, r, bit)
            }
        }

        // Place data bits in zigzag columns
        var bitIdx = 0
        val totalBits = finalBytes.size * 8
        var col = size - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val c = col - dx
                    if (!isFunc[r][c]) {
                        val rawBit = if (bitIdx < totalBits) {
                            ((finalBytes[bitIdx / 8] shr (7 - (bitIdx % 8))) and 1) == 1
                        } else false
                        bitIdx++
                        // Mask 0: (r + c) % 2 == 0
                        val masked = if ((r + c) % 2 == 0) !rawBit else rawBit
                        modules[r][c] = masked
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Write format info for ECC L (01) + Mask 0 (000) -> 01000
        val fmt = computeFormatInfo(0b01_000)
        for (i in 0..5) setFunc(8, i, ((fmt shr i) and 1) == 1)
        setFunc(8, 7, ((fmt shr 6) and 1) == 1)
        setFunc(8, 8, ((fmt shr 7) and 1) == 1)
        setFunc(7, 8, ((fmt shr 8) and 1) == 1)
        for (i in 9..14) setFunc(14 - i, 8, ((fmt shr i) and 1) == 1)
        for (i in 0..7) setFunc(size - 1 - i, 8, ((fmt shr i) and 1) == 1)
        for (i in 8..14) setFunc(8, size - 15 + i, ((fmt shr i) and 1) == 1)

        return modules
    }

    private fun computeFormatInfo(data: Int): Int {
        var rem = data shl 10
        val poly = 0b10100110111
        for (i in 4 downTo 0) {
            if (((rem shr (i + 10)) and 1) != 0) rem = rem xor (poly shl i)
        }
        return ((data shl 10) or rem) xor 0b101010000010010
    }

    private fun computeVersionInfo(version: Int): Int {
        var rem = version shl 12
        val poly = 0b1111100100101
        for (i in 5 downTo 0) {
            if (((rem shr (i + 12)) and 1) != 0) rem = rem xor (poly shl i)
        }
        return (version shl 12) or rem
    }

    fun toBitmap(text: String, scale: Int = 10, quietZone: Int = 4): Bitmap? {
        val m = encode(text) ?: return null
        val n = m.size
        val dim = (n + quietZone * 2) * scale
        val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        for (r in 0 until n) for (c in 0 until n) {
            if (m[r][c]) {
                val x0 = (c + quietZone) * scale
                val y0 = (r + quietZone) * scale
                for (y in y0 until y0 + scale) {
                    for (x in x0 until x0 + scale) bmp.setPixel(x, y, Color.BLACK)
                }
            }
        }
        return bmp
    }
}
