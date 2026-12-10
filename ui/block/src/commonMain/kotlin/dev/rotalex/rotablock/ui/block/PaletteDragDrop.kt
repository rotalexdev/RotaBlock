package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.language.NodeKind

/** The transfer data a palette chip offers while it is dragged: [payload] under a private flavor. */
expect fun templateTransferData(payload: String): DragAndDropTransferData

/** The payload this event carries when it comes from a palette chip, or `null` for anything else. */
expect fun DragAndDropEvent.templatePayload(): String?

/** Where this event sits in root coordinates, or `null` when the platform reports no position. */
expect fun DragAndDropEvent.dropPosition(): Offset?

/** Encodes [template] as the text a palette drag carries. */
fun encodeTemplatePayload(template: BlockTemplate): String =
    listOf(template.id, template.kind.id, template.prefix, template.suffix).joinToString("\u0001")

/** Decodes a drag payload back into its template, or `null` when the text carries no template. */
fun decodeTemplatePayload(payload: String): BlockTemplate? {
    val parts = payload.split('\u0001')
    if (parts.size != 4 || parts[0].isBlank()) return null
    return BlockTemplate(parts[0], NodeKind(parts[1]), parts[2], parts[3])
}
