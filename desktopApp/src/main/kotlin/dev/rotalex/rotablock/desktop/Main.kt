package dev.rotalex.rotablock.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.rotalex.rotablock.shared.DocumentHost
import dev.rotalex.rotablock.shared.RotaBlockApp
import javax.swing.JFileChooser

fun main() = application {
    val host = remember {
        DocumentHost().apply {
            openRequest = { pickTextToOpen()?.let { openedText = it } }
            saveRequest = { text -> pickTextToSave(text) }
        }
    }
    Window(
        onCloseRequest = ::exitApplication,
        title = "RotaBlock",
        state = rememberWindowState(size = DpSize(1280.dp, 800.dp)),
    ) {
        RotaBlockApp(host = host)
    }
}

private fun pickTextToOpen(): String? {
    val chooser = JFileChooser()
    if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return null
    return chooser.selectedFile.readText()
}

private fun pickTextToSave(text: String) {
    val chooser = JFileChooser()
    if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return
    chooser.selectedFile.writeText(text)
}
