package dev.rotalex.rotablock.desktop

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.rotalex.rotablock.shared.RotaBlockApp
import dev.rotalex.rotablock.shared.WindowActions
import dev.rotalex.rotablock.shared.WindowControlsStyle

fun main() = application {
    val windowState = rememberWindowState(size = DpSize(1280.dp, 800.dp))
    Window(
        onCloseRequest = ::exitApplication,
        undecorated = true,
        title = "RotaBlock",
        state = windowState,
    ) {
        RotaBlockApp(
            windowStyle = if (System.getProperty("os.name").lowercase().contains("mac")) {
                WindowControlsStyle.Mac
            } else {
                WindowControlsStyle.Windows
            },
            windowActions = WindowActions(
                onMinimize = { windowState.isMinimized = true },
                onToggleMaximize = {
                    windowState.placement =
                        if (windowState.placement == WindowPlacement.Maximized) {
                            WindowPlacement.Floating
                        } else {
                            WindowPlacement.Maximized
                        }
                },
                onClose = ::exitApplication,
                maximized = windowState.placement == WindowPlacement.Maximized,
            ),
            titleBarDrag = { content -> WindowDraggableArea { content() } },
        )
    }
}
