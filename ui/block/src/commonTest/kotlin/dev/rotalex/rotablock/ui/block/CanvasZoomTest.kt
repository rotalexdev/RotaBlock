package dev.rotalex.rotablock.ui.block

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CanvasZoomTest {

    @Test
    fun zoomClampsToTheReadableRange() {
        assertEquals(CanvasZoom.MIN, CanvasZoom.clamp(0.1f))
        assertEquals(CanvasZoom.MAX, CanvasZoom.clamp(9f))
        assertEquals(1.25f, CanvasZoom.clamp(1.25f))
    }

    @Test
    fun scalingMultipliesAndClamps() {
        assertEquals(1.1f, CanvasZoom.scaled(1f, 1.1f))
        assertEquals(CanvasZoom.MAX, CanvasZoom.scaled(2.4f, 2f))
        assertEquals(CanvasZoom.MIN, CanvasZoom.scaled(0.7f, 0.5f))
    }

    @Test
    fun theGridScalesWithZoom() {
        assertEquals(4f, CanvasZoom.gridFor(1f, 4f))
        assertEquals(8f, CanvasZoom.gridFor(2f, 4f))
        assertTrue(CanvasZoom.gridFor(0.6f, 4f) < CanvasZoom.gridFor(1f, 4f))
    }
}
