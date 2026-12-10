package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTransferAction
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.DragAndDropTransferable
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.geometry.Offset
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent

@OptIn(ExperimentalComposeUiApi::class)
actual fun templateTransferData(payload: String): DragAndDropTransferData =
    DragAndDropTransferData(
        transferable = DragAndDropTransferable(StringSelection(payload)),
        supportedActions = listOf(DragAndDropTransferAction.Copy),
    )

@OptIn(ExperimentalComposeUiApi::class)
actual fun DragAndDropEvent.templatePayload(): String? =
    awtTransferable.takeIf { it.isDataFlavorSupported(DataFlavor.stringFlavor) }
        ?.getTransferData(DataFlavor.stringFlavor) as? String

@OptIn(ExperimentalComposeUiApi::class)
actual fun DragAndDropEvent.dropPosition(): Offset? = when (val event = nativeEvent) {
    is DropTargetDragEvent -> Offset(event.location.x.toFloat(), event.location.y.toFloat())
    is DropTargetDropEvent -> Offset(event.location.x.toFloat(), event.location.y.toFloat())
    else -> null
}
