package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockPartSpec : StringSpec({
    "aFieldPartCarriesAField" {
        val field = BlockField.chrome("open", "(")
        val part = BlockPart.Field(field)
        part.field shouldBe field
    }
    "aSlotPartCarriesASlot" {
        val slot = BlockSlot(SlotCategory.OPAQUE, emptyList(), false, null, ValueKind.UNKNOWN)
        val part = BlockPart.Slot(slot)
        part.slot shouldBe slot
    }
    "partsAreADistinguishableClosedSet" {
        val parts: List<BlockPart> = listOf(
            BlockPart.Field(BlockField.chrome("open", "(")),
            BlockPart.Slot(BlockSlot(SlotCategory.OPAQUE, emptyList(), false, null, ValueKind.UNKNOWN)),
        )
        (parts.filterIsInstance<BlockPart.Field>().size) shouldBe 1
        (parts.filterIsInstance<BlockPart.Slot>().size) shouldBe 1
        (parts[0] is BlockPart.Field) shouldBe true
    }
})
