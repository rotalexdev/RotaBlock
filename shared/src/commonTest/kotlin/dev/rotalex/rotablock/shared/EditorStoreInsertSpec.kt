package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import io.kotest.matchers.types.shouldBeInstanceOf

class EditorStoreInsertSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode = tree.root.slots.flatMap { slot -> slot.children }.single()

    fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun BlockNode.keyIndex(): Int = fields.indexOfFirst { field -> field.editable }
    "aMemberInsertsItsSiblingAfter" {
        val store = EditorStore("""{"a": 1}""")
        val first = members(store.snapshot.tree).single()

        store.insertAfter(first.id)

        store.snapshot.text shouldBe """{"a": 1, "key": null}"""
        store.snapshot.version shouldBe 2L
        members(store.snapshot.tree).size shouldBe 2
    }
    "theCreatedMemberTakesTheFocusOnItsKey" {
        val store = EditorStore("""{"a": 1}""")
        store.insertAfter(members(store.snapshot.tree).single().id)

        val created = members(store.snapshot.tree).last()
        val focus = store.focus.shouldBeInstanceOf<BlockFocus.Field>()
        focus.id shouldBe created.id
        focus.index shouldBe created.keyIndex()
        created.fields[focus.index].text shouldBe "key"
    }
    "anEmptySlotAppendsTheTemplate" {
        val store = EditorStore("{}")

        store.insertInto(document(store.snapshot.tree).id, 0)

        store.snapshot.text shouldBe """{"key": null}"""
        store.snapshot.version shouldBe 2L
    }
    "aSlotThatCannotHoldSeveralChildrenInsertsNothing" {
        val store = EditorStore("""{"a": 1}""")
        val value = members(store.snapshot.tree).single().slots.single().children.single()

        store.insertAfter(value.id)

        store.snapshot.text shouldBe """{"a": 1}"""
        store.snapshot.version shouldBe 1L
        store.focus shouldBe null
    }
    "insertAfterAJumpInsertsNothing" {
        val store = EditorStore(
            "class C {\n    int m() {\n        int a = 1;\n        return a;\n    }\n}\n",
            language = TreeSitterJava.id,
        )
        val blocks = mutableListOf<dev.rotalex.rotablock.core.block.BlockNode>()
        fun collect(block: dev.rotalex.rotablock.core.block.BlockNode) {
            blocks += block
            block.slots.forEach { slot -> slot.children.forEach(::collect) }
        }
        collect(store.snapshot.tree.root)
        val jump = blocks.single { block -> block.kind.id.endsWith("return_statement") }

        store.insertAfter(jump.id)

        store.snapshot.text shouldBe "class C {\n    int m() {\n        int a = 1;\n        return a;\n    }\n}\n"
        store.snapshot.version shouldBe 1L
    }
    "noInsertOfferStandsAfterAJump" {
        val store = EditorStore(
            "class C {\n    int m() {\n        int a = 1;\n        return a;\n    }\n}\n",
            language = TreeSitterJava.id,
        )
        val blocks = mutableListOf<dev.rotalex.rotablock.core.block.BlockNode>()
        fun collect(block: dev.rotalex.rotablock.core.block.BlockNode) {
            blocks += block
            block.slots.forEach { slot -> slot.children.forEach(::collect) }
        }
        collect(store.snapshot.tree.root)
        val body = blocks.single { block ->
            block.kind.id.substringAfter('.') == "block" &&
                block.slots.flatMap { slot -> slot.children }.any { child -> child.kind.id.endsWith("return_statement") }
        }
        val bodySlot = body.slots.indexOfFirst { slot ->
            slot.children.any { child -> child.kind.id.endsWith("return_statement") }
        }

        store.focusOn(BlockFocus.Slot(body.id, bodySlot))

        store.insertOffer() shouldBe null
    }
    "anInsertOfferStandsAfterAnOrdinaryStatement" {
        val store = EditorStore(
            "class C {\n    void m() {\n        g();\n    }\n}\n",
            language = TreeSitterJava.id,
        )
        val blocks = mutableListOf<dev.rotalex.rotablock.core.block.BlockNode>()
        fun collect(block: dev.rotalex.rotablock.core.block.BlockNode) {
            blocks += block
            block.slots.forEach { slot -> slot.children.forEach(::collect) }
        }
        collect(store.snapshot.tree.root)
        val body = blocks.single { block ->
            block.kind.id.substringAfter('.') == "block" &&
                block.slots.flatMap { slot -> slot.children }.any { child -> child.kind.id.endsWith("expression_statement") }
        }
        val bodySlot = body.slots.indexOfFirst { slot ->
            slot.children.any { child -> child.kind.id.endsWith("expression_statement") }
        }

        store.focusOn(BlockFocus.Slot(body.id, bodySlot))

        store.insertOffer() shouldNotBe null
    }
    "insertingFoldsTheOpenDraftFirst" {
        val store = EditorStore("""{"a": 1, "b": 2}""")
        val first = members(store.snapshot.tree).first()
        val second = members(store.snapshot.tree).last()
        store.focusOn(BlockFocus.Field(first.id, first.keyIndex()))
        store.edit(BlockEdit.SetField(BlockRef(first.id), first.keyIndex(), "aa"))

        store.insertAfter(second.id)

        store.snapshot.text shouldBe """{"aa": 1, "b": 2, "key": null}"""
        store.draftText shouldBe null
    }
})
