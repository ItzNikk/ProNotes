package com.pronotes.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathSolverUnitTest {

    @Test
    fun solvesBasicArithmeticAndPercentExpressions() {
        assertEquals("42", MathSolver.solveHandwritten("6 * 7 ="))
        assertEquals("42", MathSolver.solveHandwritten("6 x 7 ="))
        assertEquals("120", MathSolver.solveHandwritten("5! ="))
        assertEquals("40", MathSolver.solveHandwritten("20% of 200 ="))
        assertEquals("180", MathSolver.solveHandwritten("150 + 20% ="))
        assertEquals("170", MathSolver.solveHandwritten("200 - 15% ="))
        assertEquals("12", MathSolver.solveHandwritten("|-7| + 5 ="))
    }

    @Test
    fun solvesUnitConversions() {
        assertEquals("100 cm", MathSolver.solveHandwritten("1 m to cm ="))
        assertEquals("10 km", MathSolver.solveHandwritten("10000 m in km ="))
        assertEquals("212 °F", MathSolver.solveHandwritten("100 C to F ="))
        assertEquals("0 °C", MathSolver.solveHandwritten("32 F to C ="))
        assertEquals("1024 MB", MathSolver.solveHandwritten("1 GB to MB ="))
        assertEquals("120 min", MathSolver.solveHandwritten("2 hr to min ="))
    }

    @Test
    fun solvesCombinatoricsAndScientificFunctions() {
        assertEquals("10", MathSolver.solveHandwritten("5C2 ="))
        assertEquals("120", MathSolver.solveHandwritten("10 nCr 3 ="))
        assertEquals("20", MathSolver.solveHandwritten("5P2 ="))
        assertEquals("30", MathSolver.solveHandwritten("asin(0.5) ="))
        assertEquals("4", MathSolver.solveHandwritten("log2(16) ="))
        assertEquals("1", MathSolver.solveHandwritten("sin(90°) ="))
        // Missing closing parenthesis from handwriting OCR
        assertEquals("5", MathSolver.solveHandwritten("sqrt(25 ="))
    }

    @Test
    fun supportsVariableAssignmentsAndSubstitution() {
        val vars = mutableMapOf<String, Double>()
        val xAssign = MathSolver.extractVariableAssignment("x = 5", vars)
        assertNotNull(xAssign)
        assertEquals("x", xAssign!!.first)
        assertEquals(5.0, xAssign.second, 1e-6)
        vars[xAssign.first] = xAssign.second

        val yAssign = MathSolver.extractVariableAssignment("y = 2x + 3", vars)
        assertNotNull(yAssign)
        assertEquals("y", yAssign!!.first)
        assertEquals(13.0, yAssign.second, 1e-6)
        vars[yAssign.first] = yAssign.second

        assertEquals("23", MathSolver.solveHandwritten("2x + y =", vars))
        assertEquals("14", MathSolver.solveHandwritten("x + 9 =", vars))
        // Expressions ending with '=' should NOT be treated as variable assignments
        assertNull(MathSolver.extractVariableAssignment("2x + 3 =", vars))
    }

    @Test
    fun solvesLinearQuadraticAndTranscendentalEquations() {
        assertEquals("2x + 3 = 13 -> x = 5", MathSolver.solveExpression("2x + 3 = 13"))
        assertEquals("5", MathSolver.solveHandwritten("2x + 3 = 13"))
        assertEquals("x^2 - 5x + 6 = 0 -> x = 2, 3", MathSolver.solveExpression("x^2 - 5x + 6 = 0"))
        assertEquals("x^3 = 27 -> x = 3", MathSolver.solveExpression("x^3 = 27"))
        assertEquals("2^x = 16 -> x = 4", MathSolver.solveExpression("2^x = 16"))
        assertEquals("sqrt(x) = 5 -> x = 25", MathSolver.solveExpression("sqrt(x) = 5"))
    }

    @Test
    fun compatibleInkDeviceMatchesLenovoLegionY900AndNotSamsungOrPixel() {
        // GitHub #8: Lenovo Legion Y900 (TB570FU, Dimensity 9000 MT6983)
        assertTrue(
            CompatibleInkDevice.matchesHardware(
                manufacturer = "LENOVO",
                brand = "Lenovo",
                model = "TB570FU",
                device = "TB570FU",
                product = "TB570FU_PRC",
                board = "mt6983",
                hardware = "mt6983",
                socModel = "MT6983",
            ),
        )
        // MediaTek Dimensity 9000 even if brand is customized
        assertTrue(
            CompatibleInkDevice.matchesHardware(
                manufacturer = "Custom",
                brand = "Tab",
                model = "Y900",
                device = "generic",
                product = "generic",
                board = "k6983v1_64",
                hardware = "mt6983",
                socModel = "MT6983",
            ),
        )
        // Samsung Galaxy Tab S7+ must keep standard hardware ink path
        assertFalse(
            CompatibleInkDevice.matchesHardware(
                manufacturer = "samsung",
                brand = "samsung",
                model = "SM-T970",
                device = "gts7xlwifi",
                product = "gts7xlwifixx",
                board = "kona",
                hardware = "qcom",
                socModel = "SM8250",
            ),
        )
        // Google Pixel Tablet
        assertFalse(
            CompatibleInkDevice.matchesHardware(
                manufacturer = "Google",
                brand = "google",
                model = "Pixel Tablet",
                device = "tangorpro",
                product = "tangorpro",
                board = "tangorpro",
                hardware = "tangorpro",
                socModel = "Tensor G2",
            ),
        )
    }
}
