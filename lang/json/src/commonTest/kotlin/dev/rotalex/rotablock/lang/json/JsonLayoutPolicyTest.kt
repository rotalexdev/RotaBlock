package dev.rotalex.rotablock.lang.json

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class JsonLayoutPolicyTest {
    private val fixture = JsonFixture("""{"a": 1, "b": 2}""")

    private fun insertAt(index: Int): String {
        val document = fixture.topLevel.single()
        return fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(document.id), 0, index),
                BlockTemplate("member", JsonKinds.PAIR, "\"key\": null", ""),
            ),
        )
    }

    @Test
    fun aMemberInsertedBetweenTwoMembersIsSeparatedAfterIt() {
        assertEquals("""{"a": 1, "key": null, "b": 2}""", insertAt(1))
    }

    @Test
    fun aMemberAppendedAfterTheLastOneIsSeparatedBeforeIt() {
        assertEquals("""{"a": 1, "b": 2, "key": null}""", insertAt(2))
    }

    @Test
    fun aMemberInsertedIntoAnEmptyObjectCarriesNoSeparator() {
        assertEquals("""{"key": null}""", JsonFixture("{}").let { empty ->
            val document = empty.topLevel.single()
            empty.apply(
                BlockEdit.InsertTemplate(
                    SlotRef(BlockRef(document.id), 0, 0),
                    BlockTemplate("member", JsonKinds.PAIR, "\"key\": null", ""),
                ),
            )
        })
    }
}
