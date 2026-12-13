package dev.rotalex.rotablock.lang.json

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JsonGoldenSpec : StringSpec({
























    fun insertMember(fixture: JsonFixture, index: Int): BlockEdit.InsertTemplate =
        BlockEdit.InsertTemplate(
            SlotRef(BlockRef(fixture.topLevel.single().id), 0, index),
            BlockTemplate("member", JsonKinds.PAIR, "\"key\": null", ""),
        )

    fun assertParsesClean(text: String): BlockNode {
        val reparsed = JsonFixture(text)
        withClue("The document \"$text\" still contains an error after the edit.") {
            (!containsError(reparsed.topLevel.single())) shouldBe true
        }
        return reparsed.topLevel.single()
    }

    fun containsError(block: BlockNode): Boolean =
        block.kind == NodeKind.ERROR || block.slots.any { slot -> slot.children.any(::containsError) }
    "deletingTheFirstMemberTakesItsTrailingSeparator" {
        val fixture = JsonFixture("{\"a\": 1, \"b\": 2}")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(fixture.elements(fixture.topLevel.single())[0].id)))

        result shouldBe "{\"b\": 2}"
    }
    "deletingTheLastMemberTakesThePrecedingSeparator" {
        val fixture = JsonFixture("{\"a\": 1, \"b\": 2}")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(fixture.elements(fixture.topLevel.single())[1].id)))

        result shouldBe "{\"a\": 1}"
    }
    "insertingIntoAnEmptyObjectAddsNoSeparator" {
        val fixture = JsonFixture("{}")

        val result = fixture.apply(insertMember(fixture, index = 0))

        result shouldBe "{\"key\": null}"
    }
    "insertingAfterAMemberAddsTheSeparator" {
        val fixture = JsonFixture("{\"a\": 1}")

        val result = fixture.apply(insertMember(fixture, index = 1))

        result shouldBe "{\"a\": 1, \"key\": null}"
    }
    "movingAnElementKeepsBothDisjointEdits" {
        val fixture = JsonFixture("[1, 2]")
        val array = fixture.topLevel.single()
        val values = fixture.elements(array)

        val edits = fixture.compile(BlockEdit.Move(BlockRef(values[0].id), SlotRef(BlockRef(array.id), 0, values.size)))

        fixture.apply(edits) shouldBe "[2, 1]"
        edits.size shouldBe 2
    }
    "deletingEveryMemberInTurnNeverLeavesAnInvalidDocument" {
        listOf("{\"a\":1,\"b\":2,\"c\":3}", "{\"a\":1}", "[1,2,3]", "[1]").forEach { text ->
            val probe = JsonFixture(text)
            val container = probe.topLevel.single()
            probe.elements(container).forEachIndexed { index, _ ->
                val fixture = JsonFixture(text)
                val victim = fixture.elements(fixture.topLevel.single())[index]
                assertParsesClean(fixture.apply(BlockEdit.Delete(BlockRef(victim.id))))
            }
        }
    }
    "aTrailingCommaIsNotAnElement" {
        val fixture = JsonFixture("[1, 2,]")
        val array = fixture.topLevel.single()

        fixture.elements(array).size shouldBe 2
    }
    "aTrailingCommaInAnObjectIsNotAMember" {
        val fixture = JsonFixture("{\"a\": 1,}")
        val document = fixture.topLevel.single()

        fixture.elements(document).size shouldBe 1
    }
    "aDocumentThatIsAnErrorBecomesOneEditableBlockThatRepairsInPlace" {
        val fixture = JsonFixture("???")
        val error = fixture.topLevel.single()

        error.kind shouldBe NodeKind.ERROR

        val repaired = fixture.apply(BlockEdit.SetField(BlockRef(error.id), 0, "{\"a\": 1}"))

        repaired shouldBe "{\"a\": 1}"
        assertParsesClean(repaired)
    }
    "aStringLiteralCutsItsQuotesIntoChrome" {
        val fixture = JsonFixture("{\"a\": \"x\"}")
        val literal = fixture.elements(fixture.elements(fixture.topLevel.single()).single()).single()

        literal.fields.map { it.text } shouldBe listOf("\"", "x", "\"")
        literal.fields.map { it.editable } shouldBe listOf(false, true, false)
    }
    "editingAStringLiteralKeepsItQuoted" {
        val fixture = JsonFixture("{\"a\": \"x\"}")
        val literal = fixture.elements(fixture.elements(fixture.topLevel.single()).single()).single()

        val result = fixture.apply(BlockEdit.SetField(BlockRef(literal.id), 1, "a b"))

        result shouldBe "{\"a\": \"a b\"}"
        assertParsesClean(result)
    }
    "documentsRoundTripByteForByte" {
        listOf(
            "{\n  \"a\": [1, 2],\n  \"b\": {\"c\": null}\n}\n",
            "{\"a\":[1,2],\"b\":true}",
            "{\"a\":, [1,}",
            "",
        ).forEach { text ->
            val parsed = TreeSitterJson.adapter().parse(text, 1L)

            parsed.text() shouldBe text
            parsed.root.range.length shouldBe text.length
        }
    }
})
