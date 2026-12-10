package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind

/** The transfer data a palette chip offers while it is dragged: [payload] under a private flavor. */
expect fun templateTransferData(payload: String): DragAndDropTransferData

/** The payload this event carries when it comes from a palette chip, or `null` for anything else. */
expect fun DragAndDropEvent.templatePayload(): String?

/** Where this event sits in root coordinates, or `null` when the platform reports no position. */
expect fun DragAndDropEvent.dropPosition(): Offset?

/** What a palette drag carries: a template to insert, or a parked block to put back. */
sealed interface PalettePayload {
    /** A palette [template] to insert at the drop slot. */
    data class Template(val template: BlockTemplate) : PalettePayload

    /** A parked block's own [text], with the [category] a slot must accept to take it. */
    data class Parked(val text: String, val category: SlotCategory) : PalettePayload
}

/** Encodes [payload] as the text a palette drag carries. */
fun encodePalettePayload(payload: PalettePayload): String = when (payload) {
    is PalettePayload.Template -> listOf(
        "template",
        payload.template.id,
        payload.template.kind.id,
        payload.template.prefix,
        payload.template.suffix,
    ).joinToString("\u0001")
    is PalettePayload.Parked -> listOf("parked", payload.category.name, payload.text)
        .joinToString("\u0001")
}

/** Decodes a drag payload, or `null` when the text carries no palette payload. */
fun decodePalettePayload(payload: String): PalettePayload? = when (payload.substringBefore('\u0001')) {
    "template" -> {
        val parts = payload.split('\u0001')
        if (parts.size != 5 || parts[1].isBlank()) {
            null
        } else {
            PalettePayload.Template(BlockTemplate(parts[1], NodeKind(parts[2]), parts[3], parts[4]))
        }
    }
    "parked" -> {
        val categoryName = payload.substringAfter('\u0001').substringBefore('\u0001')
        val category = SlotCategory.entries.firstOrNull { entry -> entry.name == categoryName }
        if (category == null || '\u0001' !in payload.substringAfter('\u0001')) {
            null
        } else {
            PalettePayload.Parked(
                payload.substringAfter('\u0001').substringAfter('\u0001'),
                category,
            )
        }
    }
    else -> null
}
