package dev.rotalex.rotablock.ui.block

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.core.block.BlockId
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test
import kotlin.test.assertEquals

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

    @Test
    fun blockOutline() {
        runDesktopComposeUiTest(width = 244, height = 300) {
            setContent {
                MaterialTheme(colorScheme = appScheme) {
                    Surface(color = Color(0xFFEEF4F4)) {
                        BlockOutline(
                            rows = outlineRows(previewTree.root),
                            selected = BlockId("pair"),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun blockCanvasDark() {
        runDesktopComposeUiTest(width = 620, height = 420) {
            setContent {
                MaterialTheme(colorScheme = appDarkScheme) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        BlockCanvas(tree = previewTree)
                    }
                }
            }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun blockCanvasGuidesDots() {
        runDesktopComposeUiTest(width = 620, height = 420) {
            setContent { BlockCanvas(tree = previewTree, background = CanvasBackground.Dots) }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun blockCanvasGuidesLines() {
        runDesktopComposeUiTest(width = 620, height = 420) {
            setContent { BlockCanvas(tree = previewTree, background = CanvasBackground.Lines) }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun outlineRowClickReportsTheBlock() {
        var picked: BlockId? = null
        runDesktopComposeUiTest(width = 244, height = 300) {
            setContent {
                MaterialTheme(colorScheme = appScheme) {
                    BlockOutline(
                        rows = outlineRows(previewTree.root),
                        onSelect = { picked = it },
                    )
                }
            }
            onNodeWithText("\"path\"").performClick()
        }
        assertEquals(BlockId("pair"), picked)
    }
}

private val appScheme = lightColorScheme(
    primary = Color(0xFF006A70),
    secondary = Color(0xFF4A6365),
    secondaryContainer = Color(0xFFCCE8EA),
    tertiary = Color(0xFF4F6079),
    error = Color(0xFFBA1A1A),
    onSurface = Color(0xFF161D1E),
    onSurfaceVariant = Color(0xFF46504F),
    outline = Color(0xFF6F7978),
    outlineVariant = Color(0xFFD2DEDE),
)

private val appDarkScheme = darkColorScheme(
    primary = Color(0xFF7ED3D9),
    secondary = Color(0xFFB4CCCE),
    secondaryContainer = Color(0xFF35494B),
    tertiary = Color(0xFFBAC8DD),
    error = Color(0xFFFFB4AB),
    onSurface = Color(0xFFDFE8E8),
    onSurfaceVariant = Color(0xFFC0CDCC),
    outline = Color(0xFF8A9A98),
    outlineVariant = Color(0xFF3E4D4C),
)
