package dev.rotalex.rotablock.ui.block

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
    "theGridScalesWithZoom" {
        CanvasZoom.gridFor(1f, 4f) shouldBe 4f
        CanvasZoom.gridFor(2f, 4f) shouldBe 8f
        (CanvasZoom.gridFor(0.6f, 4f) < CanvasZoom.gridFor(1f, 4f)) shouldBe true
    }
})
