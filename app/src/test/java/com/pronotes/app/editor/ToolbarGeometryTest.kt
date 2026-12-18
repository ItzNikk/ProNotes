package com.pronotes.app.editor

import com.pronotes.app.data.ToolbarDock
import com.pronotes.app.data.ToolbarStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class ToolbarGeometryTest {
    @Test
    fun narrowToolbarKeepsTheActiveToolAndMovesTheOthersToOverflow() {
        val tools = listOf(Tool.PEN, Tool.HIGHLIGHTER, Tool.ERASER, Tool.LASSO)
        val layout = ToolbarGeometry.computeAdaptiveLayout(
            dockEdge = ToolbarDock.TOP,
            style = ToolbarStyle.FIXED_BAR,
            visibleTools = tools,
            activeTool = Tool.LASSO,
            availablePx = 296,
            slotExtentPx = 50,
            reservedPx = 230,
            minimumSlots = 1,
        )

        assertEquals(listOf(Tool.LASSO), layout.pinnedTools)
        assertEquals(tools.dropLast(1), layout.overflowTools)
    }
}
