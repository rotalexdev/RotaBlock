package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import dev.rotalex.rotablock.ui.block.reanchor
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditingRoundTripSpec : StringSpec({
    val text = """{"path": "/greeting", "cached": true}"""

    fun tree(): BlockTree = JsonWorkspace.project(text)

    fun document(tree: BlockTree): BlockNode = tree.root.slots.flatMap { slot -> slot.children }.single()

    fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun valueOf(member: BlockNode): BlockNode = member.slots.flatMap { slot -> slot.children }.single()
    "renamingAKeyKeepsTheCaretInItsField" {
        val tree = tree()
        val member = members(tree).first()
        val focus = BlockFocus.Field(member.id, member.fields.indexOfFirst { field -> field.editable })

        val next = JsonWorkspace.apply(BlockEdit.SetField(BlockRef(member.id), focus.index, "route"), tree, text)

        next shouldBe """{"route": "/greeting", "cached": true}"""
        reanchor(focus, JsonWorkspace.project(next)) shouldBe focus
    }
    "changingAValueKeepsTheCaretInTheValue" {
        val tree = tree()
        val value = valueOf(members(tree).first())
        val focus = BlockFocus.Field(value.id, value.fields.indexOfFirst { field -> field.editable })

        val next = JsonWorkspace.apply(BlockEdit.SetField(BlockRef(value.id), focus.index, "ping"), tree, text)

        next shouldBe """{"path": "ping", "cached": true}"""
        reanchor(focus, JsonWorkspace.project(next)) shouldBe focus
    }
    "anEditThatNoLongerResolvesLeavesTheTextAlone" {
        val tree = tree()

        val next = JsonWorkspace.apply(BlockEdit.SetField(BlockRef(BlockId("absent")), 0, "x"), tree, text)

        next shouldBe text
    }
})
