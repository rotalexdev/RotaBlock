package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

class InsertionSilhouetteTest {
    @Test
    fun theSilhouetteCentersOnTheInsertionLine() {
        val line = Rect(Offset(20f, 100f), Offset(200f, 104f))

        val silhouette = silhouetteRect(line, height = 48f)

        assertEquals(78f, silhouette.top)
        assertEquals(126f, silhouette.bottom)
        assertEquals(20f, silhouette.left)
        assertEquals(200f, silhouette.right)
    }

    @Test
    fun theSilhouetteNeverShrinksBelowTheLine() {
        val line = Rect(Offset(20f, 100f), Size(180f, 4f))

        val silhouette = silhouetteRect(line, height = 2f)

        assertEquals(100f, silhouette.top)
        assertEquals(104f, silhouette.bottom)
    }
}
