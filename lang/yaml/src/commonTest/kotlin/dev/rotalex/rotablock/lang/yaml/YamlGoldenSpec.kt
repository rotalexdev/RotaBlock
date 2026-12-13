package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class YamlGoldenSpec : StringSpec({
    fun pairs(fixture: YamlFixture): List<BlockNode> = fixture.elements(fixture.topLevel.single())















    fun insertPair(fixture: YamlFixture, index: Int): BlockEdit.InsertTemplate {
        val owner = if (index == 0 && fixture.topLevel.isEmpty()) {
            fixture.tree.root
        } else {
            fixture.topLevel.single()
        }
        val template = BlockTemplate("pair", YamlKinds.BLOCK_PAIR, "key: value", "")
        return BlockEdit.InsertTemplate(SlotRef(BlockRef(owner.id), owner.slots.size - 1, index), template)
    }
    "deletingTheFirstPairTakesItsLineBreak" {
        val fixture = YamlFixture("a: 1\nb: 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairs(fixture)[0].id)))

        result shouldBe "b: 2\n"
    }
    "deletingTheLastPairTakesThePrecedingLineBreak" {
        val fixture = YamlFixture("a: 1\nb: 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairs(fixture)[1].id)))

        result shouldBe "a: 1\n"
    }
    "deletingAMiddleSequenceItemTakesItsLine" {
        val fixture = YamlFixture("list:\n  - 1\n  - 2\n  - 3\n")
        val sequence = pairs(fixture).single().slots.single().children.single()
        val items = fixture.elements(sequence)

        val result = fixture.apply(BlockEdit.Delete(BlockRef(items[1].id)))

        result shouldBe "list:\n  - 1\n  - 3\n"
    }
    "insertingIntoAnEmptyDocumentAddsNoSeparator" {
        val fixture = YamlFixture("")

        val result = fixture.apply(insertPair(fixture, index = 0))

        result shouldBe "key: value"
    }
    "insertingAfterAPairAddsALineBreak" {
        val fixture = YamlFixture("a: 1")

        val result = fixture.apply(insertPair(fixture, index = 1))

        result shouldBe "a: 1\nkey: value"
    }
    "aBlockMappingProjectsItsPairsInOrder" {
        val fixture = YamlFixture("a: 1\nb:\n  - x\n  - y\n")
        val mapping = fixture.topLevel.single()

        pairs(fixture).map { it.fields.first().text } shouldBe listOf("a", "b")
        pairs(fixture)[1].slots.single().children.single().valueKind shouldBe ValueKind.ARRAY
    }
    "aBlockMappingValueKindIsObject" {
        val fixture = YamlFixture("a: 1\n")

        fixture.topLevel.single().valueKind shouldBe ValueKind.OBJECT
    }
})
