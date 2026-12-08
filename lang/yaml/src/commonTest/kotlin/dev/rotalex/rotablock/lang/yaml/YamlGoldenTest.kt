package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class YamlGoldenTest {

    private fun pairs(fixture: YamlFixture): List<BlockNode> = fixture.elements(fixture.topLevel.single())

    @Test
    fun deletingTheFirstPairTakesItsLineBreak() {
        val fixture = YamlFixture("a: 1\nb: 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairs(fixture)[0].id)))

        assertEquals("b: 2\n", result)
    }

    @Test
    fun deletingTheLastPairTakesThePrecedingLineBreak() {
        val fixture = YamlFixture("a: 1\nb: 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairs(fixture)[1].id)))

        assertEquals("a: 1\n", result)
    }

    @Test
    fun deletingAMiddleSequenceItemTakesItsLine() {
        val fixture = YamlFixture("list:\n  - 1\n  - 2\n  - 3\n")
        val sequence = pairs(fixture).single().slots.single().children.single()
        val items = fixture.elements(sequence)

        val result = fixture.apply(BlockEdit.Delete(BlockRef(items[1].id)))

        assertEquals("list:\n  - 1\n  - 3\n", result)
    }

    @Test
    fun insertingIntoAnEmptyDocumentAddsNoSeparator() {
        val fixture = YamlFixture("")

        val result = fixture.apply(insertPair(fixture, index = 0))

        assertEquals("key: value", result)
    }

    @Test
    fun insertingAfterAPairAddsALineBreak() {
        val fixture = YamlFixture("a: 1")

        val result = fixture.apply(insertPair(fixture, index = 1))

        assertEquals("a: 1\nkey: value", result)
    }

    @Test
    fun aBlockMappingProjectsItsPairsInOrder() {
        val fixture = YamlFixture("a: 1\nb:\n  - x\n  - y\n")
        val mapping = fixture.topLevel.single()

        assertEquals(listOf("a", "b"), pairs(fixture).map { it.fields.first().text })
        assertEquals(ValueKind.ARRAY, pairs(fixture)[1].slots.single().children.single().valueKind)
    }

    @Test
    fun aBlockMappingValueKindIsObject() {
        val fixture = YamlFixture("a: 1\n")

        assertEquals(ValueKind.OBJECT, fixture.topLevel.single().valueKind)
    }

    private fun insertPair(fixture: YamlFixture, index: Int): BlockEdit.InsertTemplate {
        val owner = if (index == 0 && fixture.topLevel.isEmpty()) {
            fixture.tree.root
        } else {
            fixture.topLevel.single()
        }
        val template = BlockTemplate("pair", YamlKinds.BLOCK_PAIR, "key: value", "")
        return BlockEdit.InsertTemplate(SlotRef(BlockRef(owner.id), owner.slots.size - 1, index), template)
    }
}
