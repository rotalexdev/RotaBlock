package dev.rotalex.rotablock.ui.block

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CanvasGuideTest {
    @Test
    fun guidesLandOnTheSpacingMultiplesInsideTheRange() {
        assertEquals(listOf(24f, 48f, 72f), guidePositions(10f, 80f, 24f))
        assertEquals(listOf(0f, 24f, 48f), guidePositions(0f, 48f, 24f))
        assertEquals(listOf(48f), guidePositions(48f, 48f + 1f, 24f))
    }

    @Test
    fun guidesAlignToTheContentOriginWhileScrolling() {
        assertEquals(listOf(48f, 72f), guidePositions(30f, 80f, 24f))
        assertEquals(listOf(-24f, 0f, 24f), guidePositions(-30f, 30f, 24f))
    }

    @Test
    fun noGuidesWithoutASpacingOrInsideAnEmptyRange() {
        assertTrue(guidePositions(0f, 100f, 0f).isEmpty())
        assertTrue(guidePositions(0f, 100f, -24f).isEmpty())
        assertTrue(guidePositions(50f, 50f, 24f).isEmpty())
        assertTrue(guidePositions(80f, 10f, 24f).isEmpty())
    }
}
