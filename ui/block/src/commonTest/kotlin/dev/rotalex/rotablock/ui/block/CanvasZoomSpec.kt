package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class CanvasZoomSpec : StringSpec({
    "zoomClampsToTheReadableRange" {
        CanvasZoom.clamp(0.1f) shouldBe CanvasZoom.MIN
        CanvasZoom.clamp(9f) shouldBe CanvasZoom.MAX
        CanvasZoom.clamp(1.25f) shouldBe 1.25f
    }
    "scalingMultipliesAndClamps" {
        CanvasZoom.scaled(1f, 1.1f) shouldBe 1.1f
        CanvasZoom.scaled(2.4f, 2f) shouldBe CanvasZoom.MAX
        CanvasZoom.scaled(0.7f, 0.5f) shouldBe CanvasZoom.MIN
    }
    "anchoredZoomKeepsTheContentPointUnderTheCentroid" {
        var applied: Float? = null
        var scrolled: Pair<Float, Float>? = null
        val centroid = Offset(100f, 80f)
        val next = CanvasZoom.anchored(
            zoom = 1f,
            factor = 2f,
            centroid = centroid,
            scroll = Offset(50f, 40f),
            contentSize = Size(1000f, 800f),
            onScroll = { x, y -> scrolled = x to y },
            setZoom = { candidate -> applied = candidate },
        )

        next shouldBe 2f
        applied shouldBe 2f
        val (nextX, nextY) = scrolled!!
        (nextX + centroid.x) shouldBe (50f + centroid.x) * 2f
        (nextY + centroid.y) shouldBe (40f + centroid.y) * 2f
    }
    "anchoredZoomDoesNothingAtTheClamp" {
        var applied: Float? = null
        val next = CanvasZoom.anchored(
            zoom = CanvasZoom.MAX,
            factor = 2f,
            centroid = Offset(10f, 10f),
            scroll = Offset.Zero,
            contentSize = Size(100f, 100f),
            onScroll = { _, _ -> error("must not scroll") },
            setZoom = { candidate -> applied = candidate },
        )

        next shouldBe CanvasZoom.MAX
        applied shouldBe null
    }
    "theGridScalesWithZoom" {
        CanvasZoom.gridFor(1f, 4f) shouldBe 4f
        CanvasZoom.gridFor(2f, 4f) shouldBe 8f
        (CanvasZoom.gridFor(0.6f, 4f) < CanvasZoom.gridFor(1f, 4f)) shouldBe true
    }
})
