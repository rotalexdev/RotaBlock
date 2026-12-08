package dev.rotalex.rotablock.shared

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runDesktopComposeUiTest
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppFrameCaptureTest {
    @Test
    fun desktopMac() {
        runDesktopComposeUiTest(width = 1280, height = 800) {
            setContent { RotaBlockApp(windowStyle = WindowControlsStyle.Mac) }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun desktopWindows() {
        runDesktopComposeUiTest(width = 1280, height = 800) {
            setContent { RotaBlockApp(windowStyle = WindowControlsStyle.Windows) }
            onRoot().captureRoboImage()
        }
    }

    @Test
    fun phone() {
        runDesktopComposeUiTest(width = 411, height = 891) {
            setContent { RotaBlockApp() }
            onRoot().captureRoboImage()
        }
    }
}
