package dev.rotalex.rotablock.shared

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class WorkspaceLayoutSpec : StringSpec({
    "compactWidthShowsOnePane" {
        workspaceLayout(411) shouldBe WorkspaceLayout.Single
    }
    "widthBelowTheSideThresholdStaysSingle" {
        workspaceLayout(599) shouldBe WorkspaceLayout.Single
    }
    "mediumWidthShowsTheNarrowOutline" {
        workspaceLayout(600) shouldBe WorkspaceLayout.Side(200)
        workspaceLayout(839) shouldBe WorkspaceLayout.Side(200)
    }
    "expandedWidthShowsTheWideOutline" {
        workspaceLayout(840) shouldBe WorkspaceLayout.Side(244)
        workspaceLayout(1280) shouldBe WorkspaceLayout.Side(244)
    }
})
