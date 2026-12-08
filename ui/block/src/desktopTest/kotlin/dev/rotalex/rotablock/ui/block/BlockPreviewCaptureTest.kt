package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runDesktopComposeUiTest
import dev.rotalex.rotablock.core.block.BlockId
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class BlockPreviewCaptureTest {
    @Test
    fun blockCanvas() {
        runDesktopComposeUiTest(width = 620, height = 420) {
            setContent { BlockCanvas(tree = previewTree) }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun blockFieldFocus() {
        runDesktopComposeUiTest(width = 620, height = 260) {
            setContent { BlockCanvas(tree = previewTree, focus = BlockFocus.Field(BlockId("pair"), 0)) }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun blockGhost() {
        runDesktopComposeUiTest(width = 620, height = 260) {
            setContent { BlockCanvas(tree = emptyPreviewTree, focus = BlockFocus.Slot(BlockId("object"), 0)) }
            onRoot().captureRoboImage()
        }
    }
}
