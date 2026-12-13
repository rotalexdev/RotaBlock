package dev.rotalex.rotablock.ui.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class CanvasGuideSpec : StringSpec({
    "guidesLandOnTheSpacingMultiplesInsideTheRange" {
        guidePositions(10f, 80f, 24f) shouldBe listOf(24f, 48f, 72f)
        guidePositions(0f, 48f, 24f) shouldBe listOf(0f, 24f, 48f)
        guidePositions(48f, 48f + 1f, 24f) shouldBe listOf(48f)
    }
    "guidesAlignToTheContentOriginWhileScrolling" {
        guidePositions(30f, 80f, 24f) shouldBe listOf(48f, 72f)
        guidePositions(-30f, 30f, 24f) shouldBe listOf(-24f, 0f, 24f)
    }
    "noGuidesWithoutASpacingOrInsideAnEmptyRange" {
        (guidePositions(0f, 100f, 0f).isEmpty()) shouldBe true
        (guidePositions(0f, 100f, -24f).isEmpty()) shouldBe true
        (guidePositions(50f, 50f, 24f).isEmpty()) shouldBe true
        (guidePositions(80f, 10f, 24f).isEmpty()) shouldBe true
    }
})
