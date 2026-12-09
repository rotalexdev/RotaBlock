package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class YamlLayoutPolicyTest {
    private val fixture = YamlFixture("a: 1\nb: 2\n")

    private fun insertAt(index: Int): String {
        val document = fixture.topLevel.single()
        return fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(document.id), 0, index),
                BlockTemplate("pair", YamlKinds.BLOCK_PAIR, "key: value", ""),
            ),
        )
    }

    @Test
    fun aPairInsertedBetweenTwoPairsStartsOnItsOwnLine() {
        assertEquals("a: 1\nkey: value\nb: 2\n", insertAt(1))
    }

    @Test
    fun aPairAppendedAfterTheLastOneEndsOnItsOwnLine() {
        assertEquals("a: 1\nb: 2\nkey: value\n", insertAt(2))
    }
}
