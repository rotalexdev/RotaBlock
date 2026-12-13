package dev.rotalex.rotablock.ui.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ViewportCullingSpec : StringSpec({
    "repeatedTextsAreMeasuredOnce" {
        var calls = 0
        val sizer = CachingTextSizer(TextSizer { text, _ ->
            calls++
            text.length * 10f
        })

        sizer.width("abcd", BlockTextStyle.CHIP) shouldBe 40f
        sizer.width("abcd", BlockTextStyle.CHIP) shouldBe 40f
        calls shouldBe 1
    }
    "theSameTextInAnotherStyleMeasuresAgain" {
        var calls = 0
        val sizer = CachingTextSizer(TextSizer { _, _ ->
            calls++
            1f
        })

        sizer.width("abcd", BlockTextStyle.CHIP)
        sizer.width("abcd", BlockTextStyle.TOKEN)

        calls shouldBe 2
    }
    "theVisibleWindowCoversTheViewportInContentCoordinates" {
        val visible = visibleContentRect(
            scrollX = 100,
            scrollY = 200,
            viewportWidth = 400,
            viewportHeight = 300,
            paddingPx = 16f,
            margin = 256f,
        )

        visible.left shouldBe 100f - 16f - 256f
        visible.top shouldBe 200f - 16f - 256f
        visible.right shouldBe visible.left + 400 + 512f
        visible.bottom shouldBe visible.top + 300 + 512f
        (visible.contains(androidx.compose.ui.geometry.Offset(150f, 250f))) shouldBe true
    }
})
