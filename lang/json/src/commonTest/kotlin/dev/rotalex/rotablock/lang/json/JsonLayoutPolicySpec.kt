package dev.rotalex.rotablock.lang.json

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JsonLayoutPolicySpec : StringSpec({
    val fixture = JsonFixture("""{"a": 1, "b": 2}""")

    fun insertAt(index: Int): String {
        val document = fixture.topLevel.single()
        return fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(document.id), 0, index),
                BlockTemplate("member", JsonKinds.PAIR, "\"key\": null", ""),
            ),
        )
    }
    "aMemberInsertedBetweenTwoMembersIsSeparatedAfterIt" {
        insertAt(1) shouldBe """{"a": 1, "key": null, "b": 2}"""
    }
    "aMemberAppendedAfterTheLastOneIsSeparatedBeforeIt" {
        insertAt(2) shouldBe """{"a": 1, "b": 2, "key": null}"""
    }
    "aMemberInsertedIntoAnEmptyObjectCarriesNoSeparator" {
        (JsonFixture("{}").let { empty ->
            val document = empty.topLevel.single()
            empty.apply(
                BlockEdit.InsertTemplate(
                    SlotRef(BlockRef(document.id), 0, 0),
                    BlockTemplate("member", JsonKinds.PAIR, "\"key\": null", ""),
                ),
            )
        }) shouldBe """{"key": null}"""
    }
})
