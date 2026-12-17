package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinVariableSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(fixture: KotlinFixture, kind: dev.rotalex.rotablock.core.language.NodeKind): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind == kind }
    }

    "propertyDeclarationsProjectAsVariables" {
        val fixture = KotlinFixture("val top: Int = 1\nfun m() { var local = 2; local = 3 }\n")

        blocksOfKind(fixture, KotlinKinds.PROPERTY_DECLARATION).size shouldBe 2
        blocksOfKind(fixture, KotlinKinds.PROPERTY_DECLARATION).all { block -> block.variable } shouldBe true
        blocksOfKind(fixture, KotlinKinds.FUNCTION_DECLARATION).single().variable shouldBe false
    }

    "aFunctionBodyOffersComposeTemplates" {
        val fixture = KotlinFixture("fun m() { g() }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)

        val ids = blocks.flatMap { block -> block.slots }
            .flatMap { slot -> slot.templates }
            .map { template -> template.id }
        listOf("column", "row", "box", "text", "button", "text-field", "spacer")
            .all { id -> id in ids } shouldBe true
    }

    "aFunctionBodyOffersALocalPropertyTemplate" {
        val fixture = KotlinFixture("fun m() { g() }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)

        blocks.flatMap { block -> block.slots }
            .flatMap { slot -> slot.templates }
            .any { template -> template.id == "local-property" } shouldBe true
    }

    "aSourceFileOffersAFunctionTemplate" {
        val fixture = KotlinFixture("val existing: Int = 1\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)

        blocks.flatMap { block -> block.slots }
            .flatMap { slot -> slot.templates }
            .any { template -> template.id == "function" } shouldBe true
    }

    "aSourceFileOffersAPropertyTemplate" {
        val fixture = KotlinFixture("val existing: Int = 1\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)

        blocks.flatMap { block -> block.slots }
            .flatMap { slot -> slot.templates }
            .any { template -> template.id == "property" } shouldBe true
    }
})
