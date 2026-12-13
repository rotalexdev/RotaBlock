package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.withClue

class YamlCommentOwnershipSpec : StringSpec({
    fun pairNamed(fixture: YamlFixture, key: String): BlockNode {
        val document = fixture.topLevel.single()
        return fixture.elements(document).single { element -> element.fields.firstOrNull()?.text == key }
    }

    fun documentOf(fixture: YamlFixture): BlockNode = fixture.topLevel.single()
    "deletingAPairRemovesItsLeadingComment" {
        val fixture = YamlFixture("a: 1\n# about b\nb: 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairNamed(fixture, "b").id)))

        result shouldBe "a: 1\n"
    }
    "deletingAPairLeavesTheCommentThatFollowsIt" {
        val fixture = YamlFixture("a: 1\nb: 2\n# trailing\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairNamed(fixture, "b").id)))

        result shouldBe "a: 1\n# trailing\n"
    }
    "movingAPairMovesItsLeadingComment" {
        val fixture = YamlFixture("a: 1\n# about b\nb: 2\n")
        val document = documentOf(fixture)
        val edits = fixture.service.compile(
            BlockEdit.Move(BlockRef(pairNamed(fixture, "b").id), SlotRef(BlockRef(document.id), 0, 0)),
            fixture.tree,
            fixture.text,
        )

        val result = fixture.apply(edits)

        result shouldBe "# about b\nb: 2\na: 1\n"
    }
    "aCommentSeparatedFromThePreviousPairByASyntaxTokenSurvivesTheDelete" {
        val fixture = YamlFixture("{a: 1, # about b\nb: 2}\n")
        val edits = fixture.service.compile(
            BlockEdit.Delete(BlockRef(pairNamed(fixture, "b").id)),
            fixture.tree,
            fixture.text,
        )

        val result = fixture.apply(edits)

        withClue(result) { (result.contains("# about b")) shouldBe true }
        withClue(result) { (!result.contains("b: 2")) shouldBe true }
    }
})
