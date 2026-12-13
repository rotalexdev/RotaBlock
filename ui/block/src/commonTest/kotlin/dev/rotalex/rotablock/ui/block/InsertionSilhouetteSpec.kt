package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class InsertionSilhouetteSpec : StringSpec({
    "theSilhouetteCentersOnTheInsertionLine" {
        val line = Rect(Offset(20f, 100f), Offset(200f, 104f))

        val silhouette = silhouetteRect(line, height = 48f)

        silhouette.top shouldBe 78f
        silhouette.bottom shouldBe 126f
        silhouette.left shouldBe 20f
        silhouette.right shouldBe 200f
    }
    "theSilhouetteNeverShrinksBelowTheLine" {
        val line = Rect(Offset(20f, 100f), Size(180f, 4f))

        val silhouette = silhouetteRect(line, height = 2f)

        silhouette.top shouldBe 100f
        silhouette.bottom shouldBe 104f
    }
})
