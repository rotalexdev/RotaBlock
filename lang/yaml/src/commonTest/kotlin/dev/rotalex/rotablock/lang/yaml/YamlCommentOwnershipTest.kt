package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class YamlCommentOwnershipTest {
    private fun pairNamed(fixture: YamlFixture, key: String): BlockNode {
        val document = fixture.topLevel.single()
        return fixture.elements(document).single { element -> element.fields.firstOrNull()?.text == key }
    }

    private fun documentOf(fixture: YamlFixture): BlockNode = fixture.topLevel.single()

    @Test
    fun deletingAPairRemovesItsLeadingComment() {
        val fixture = YamlFixture("a: 1\n# about b\nb: 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairNamed(fixture, "b").id)))

        assertEquals("a: 1\n", result)
    }

    @Test
    fun deletingAPairLeavesTheCommentThatFollowsIt() {
        val fixture = YamlFixture("a: 1\nb: 2\n# trailing\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(pairNamed(fixture, "b").id)))

        assertEquals("a: 1\n# trailing\n", result)
    }

    @Test
    fun movingAPairMovesItsLeadingComment() {
        val fixture = YamlFixture("a: 1\n# about b\nb: 2\n")
        val document = documentOf(fixture)
        val edits = fixture.service.compile(
            BlockEdit.Move(BlockRef(pairNamed(fixture, "b").id), SlotRef(BlockRef(document.id), 0, 0)),
            fixture.tree,
            fixture.text,
        )

        val result = fixture.apply(edits)

        assertEquals("# about b\nb: 2\na: 1\n", result)
    }

    @Test
    fun aCommentSeparatedFromThePreviousPairByASyntaxTokenSurvivesTheDelete() {
        val fixture = YamlFixture("{a: 1, # about b\nb: 2}\n")
        val edits = fixture.service.compile(
            BlockEdit.Delete(BlockRef(pairNamed(fixture, "b").id)),
            fixture.tree,
            fixture.text,
        )

        val result = fixture.apply(edits)

        assertTrue(result.contains("# about b"), result)
        assertTrue(!result.contains("b: 2"), result)
    }
}
