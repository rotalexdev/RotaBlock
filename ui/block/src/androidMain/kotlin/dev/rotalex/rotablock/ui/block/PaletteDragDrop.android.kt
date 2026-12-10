package dev.rotalex.rotablock.ui.block

import android.content.ClipData
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.geometry.Offset

actual fun templateTransferData(payload: String): DragAndDropTransferData =
    DragAndDropTransferData(ClipData.newPlainText("rotablock-template", payload))

actual fun DragAndDropEvent.templatePayload(): String? =
    toAndroidDragEvent().clipData?.getItemAt(0)?.text?.toString()

actual fun DragAndDropEvent.dropPosition(): Offset? =
    toAndroidDragEvent().let { event -> Offset(event.x, event.y) }
