package dev.rotalex.rotablock.shared

import kotlin.test.Test
import kotlin.test.assertEquals

class WorkspaceLayoutTest {
    @Test
    fun compactWidthShowsOnePane() {
        assertEquals(WorkspaceLayout.Single, workspaceLayout(411))
    }

    @Test
    fun widthBelowTheSideThresholdStaysSingle() {
        assertEquals(WorkspaceLayout.Single, workspaceLayout(599))
    }

    @Test
    fun mediumWidthShowsTheNarrowOutline() {
        assertEquals(WorkspaceLayout.Side(200), workspaceLayout(600))
        assertEquals(WorkspaceLayout.Side(200), workspaceLayout(839))
    }

    @Test
    fun expandedWidthShowsTheWideOutline() {
        assertEquals(WorkspaceLayout.Side(244), workspaceLayout(840))
        assertEquals(WorkspaceLayout.Side(244), workspaceLayout(1280))
    }
}
