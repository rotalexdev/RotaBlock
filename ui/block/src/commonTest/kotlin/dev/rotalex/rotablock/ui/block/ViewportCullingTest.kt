package dev.rotalex.rotablock.ui.block

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ViewportCullingTest {
    @Test
    fun repeatedTextsAreMeasuredOnce() {
        var calls = 0
        val sizer = CachingTextSizer(TextSizer { text, _ ->
            calls++
            text.length * 10f
        })

        assertEquals(40f, sizer.width("abcd", BlockTextStyle.CHIP))
        assertEquals(40f, sizer.width("abcd", BlockTextStyle.CHIP))
        assertEquals(1, calls)
    }

    @Test
    fun theSameTextInAnotherStyleMeasuresAgain() {
        var calls = 0
        val sizer = CachingTextSizer(TextSizer { _, _ ->
            calls++
            1f
        })

        sizer.width("abcd", BlockTextStyle.CHIP)
        sizer.width("abcd", BlockTextStyle.TOKEN)

        assertEquals(2, calls)
    }

    @Test
    fun theVisibleWindowCoversTheViewportInContentCoordinates() {
        val visible = visibleContentRect(
            scrollX = 100,
            scrollY = 200,
            viewportWidth = 400,
            viewportHeight = 300,
            paddingPx = 16f,
            margin = 256f,
        )

        assertEquals(100f - 16f - 256f, visible.left)
        assertEquals(200f - 16f - 256f, visible.top)
        assertEquals(visible.left + 400 + 512f, visible.right)
        assertEquals(visible.top + 300 + 512f, visible.bottom)
        assertTrue(visible.contains(androidx.compose.ui.geometry.Offset(150f, 250f)))
    }
}
