package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import dev.rotalex.rotablock.ui.block.ghostOf
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class ReconciliationSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode = tree.root.slots.flatMap { slot -> slot.children }.single()

    fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun valueOf(member: BlockNode): List<BlockNode> = member.slots.flatMap { slot -> slot.children }

    fun marked(tree: BlockTree): List<BlockNode> {
        val found = mutableListOf<BlockNode>()
        fun walk(node: BlockNode) {
            if (node.isError) found += node
            node.slots.forEach { slot -> slot.children.forEach(::walk) }
        }
        tree.root.slots.forEach { slot -> slot.children.forEach(::walk) }
        return found
    }
    "aSlotThatHoldsSeveralAcceptsEverythingTyped" {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"a\": 1, \"b\": 2")

        store.snapshot.text shouldBe """{"a": 1, "b": 2}"""
        members(store.snapshot.tree).size shouldBe 2
        (marked(store.snapshot.tree).isEmpty()) shouldBe true
    }
    "theFirstOfSeveralTypedNodesTakesTheFocus" {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"a\": 1, \"b\": 2")

        val first = members(store.snapshot.tree).first()
        val focus = store.focus.shouldBeInstanceOf<BlockFocus.Field>()
        focus.id shouldBe first.id
    }
    "theLayoutPolicyOwnsTheSeparatorBetweenTypedNodes" {
        val store = EditorStore("""{"a": 1}""")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"b\": 2")

        store.snapshot.text shouldBe """{"a": 1, "b": 2}"""
    }
    "aMissingValueIsAnAbsenceThatOffersItsGhost" {
        val pair = members(JsonWorkspace.project("""{"a": }""")).single()

        (pair.slots.single().children.isEmpty()) shouldBe true
        ghostOf(pair.slots.single())?.label shouldBe "value"
    }
    "everyEmptyHoleIsNamedByItsMapping" {
        val objectGhost = document(JsonWorkspace.project("{}")).slots.single()
        val arrayGhost = document(JsonWorkspace.project("[]")).slots.single()

        ghostOf(objectGhost)?.label shouldBe "member"
        ghostOf(arrayGhost)?.label shouldBe "element"
    }
    "typingIntoAMissingValueKeepsTheFirstNodeAndSiblingsTheRest" {
        val store = EditorStore("""{"a": }""")
        val pair = members(store.snapshot.tree).single()

        store.replaceWithText(pair.id, 0, "1, 2")

        store.snapshot.text shouldBe """{"a":1, 2 }"""
        val after = members(store.snapshot.tree)
        after.size shouldBe 2
        valueOf(after.first()).single().kind.id shouldBe "json.number"
        (after.last().isError) shouldBe true
    }
    "anUnreadableBlockReparsesIntoStructureOnceItsTextIsCommitted" {
        val store = EditorStore("???")
        val broken = document(store.snapshot.tree)
        (broken.isError) shouldBe true

        store.edit(BlockEdit.SetField(BlockRef(broken.id), 0, """{"b": 2}"""))
        store.commit()

        store.snapshot.text shouldBe """{"b": 2}"""
        (marked(store.snapshot.tree).isEmpty()) shouldBe true
        document(store.snapshot.tree).kind.id shouldBe "json.object"
    }
})
