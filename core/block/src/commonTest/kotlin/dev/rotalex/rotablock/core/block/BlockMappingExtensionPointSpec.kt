package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockMappingExtensionPointSpec : StringSpec({
    fun mapping(language: String) = object : BlockMapping {
        override val languages: Set<LanguageId> = setOf(LanguageId(language))
        override val handles: Set<NodeKind> = emptySet()
        override val categories: Map<NodeKind, SlotCategory> = emptyMap()
        override val layout: LayoutPolicy = LayoutPolicy.NONE
    }
    "theBlockMappingPointIsAnExtensionPoint" {
        (BLOCK_MAPPING_EP is dev.rotalex.rotablock.core.language.ExtensionPoint<BlockMapping>) shouldBe true
    }
    "registrationsAreExplicitAndOrdered" {
        val point = dev.rotalex.rotablock.core.language.ExtensionPoint<BlockMapping>("test.mappings")
        val first = mapping("kotlin")
        val second = mapping("markdown")
        point.register(first)
        point.register(second)
        point.extensions() shouldBe listOf(first, second)
    }
    "theBlockMappingPointStartsEmpty" {
        (BLOCK_MAPPING_EP.extensions().isEmpty()) shouldBe true
    }
})
