package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class EditorStoreSpec : StringSpec({
    val text = """{"path": "/greeting", "cached": true}"""

    fun members(tree: BlockTree): List<BlockNode> {
        val document = tree.root.slots.flatMap { slot -> slot.children }.single()
        return document.slots.flatMap { slot -> slot.children }
    }

    fun keyOf(store: EditorStore): BlockFocus.Field {
        val member = members(store.snapshot.tree).first()
        return BlockFocus.Field(member.id, member.fields.indexOfFirst { field -> field.editable })
    }

    fun keyText(tree: BlockTree): String =
        members(tree).first().fields.first { field -> field.editable }.text
    "aStoreStartsWithTheProjectionOfItsText" {
        val store = EditorStore(text)

        store.snapshot.text shouldBe text
        store.snapshot.version shouldBe 1L
        keyText(store.snapshot.tree) shouldBe "path"
        store.focus shouldBe null
    }
    "anEditStaysInTheDraftAndLeavesTheSnapshotAlone" {
        val store = EditorStore(text)
        val key = keyOf(store)

        store.edit(BlockEdit.SetField(BlockRef(key.id), key.index, "route"))

        store.draftText shouldBe """{"route": "/greeting", "cached": true}"""
        store.snapshot.text shouldBe text
        keyText(store.snapshot.tree) shouldBe "path"
    }
    "aCommitAdvancesTheVersionAndReprojects" {
        val store = EditorStore(text)
        val key = keyOf(store)
        store.edit(BlockEdit.SetField(BlockRef(key.id), key.index, "route"))

        store.commit()

        store.snapshot.text shouldBe """{"route": "/greeting", "cached": true}"""
        store.snapshot.version shouldBe 2L
        keyText(store.snapshot.tree) shouldBe "route"
        store.draftText shouldBe null
    }
    "aCommitWithoutAChangeKeepsTheVersion" {
        val store = EditorStore(text)

        store.commit()

        store.snapshot.version shouldBe 1L
    }
    "theNextKeystrokeCompilesAgainstTheSnapshotTheFieldWasOpenedOn" {
        val store = EditorStore(text)
        val key = keyOf(store)

        store.edit(BlockEdit.SetField(BlockRef(key.id), key.index, "route"))
        store.edit(BlockEdit.SetField(BlockRef(key.id), key.index, "pathx"))
        store.commit()

        store.snapshot.text shouldBe """{"pathx": "/greeting", "cached": true}"""
    }
    "anEditThatNoLongerResolvesLeavesTheSnapshotAlone" {
        val store = EditorStore(text)

        store.edit(BlockEdit.SetField(BlockRef(BlockId("absent")), 0, "x"))
        store.commit()

        store.snapshot.text shouldBe text
        store.snapshot.version shouldBe 1L
    }
    "movingTheFocusAwayFoldsTheDraft" {
        val store = EditorStore(text)
        val key = keyOf(store)
        store.focusOn(key)
        store.edit(BlockEdit.SetField(BlockRef(key.id), key.index, "route"))

        store.focusOn(BlockFocus.Block(key.id))

        store.snapshot.text shouldBe """{"route": "/greeting", "cached": true}"""
    }
    "movingToAnotherFieldFoldsTheDraftToo" {
        val store = EditorStore(text)
        val key = keyOf(store)
        val value = members(store.snapshot.tree).first().slots.flatMap { slot -> slot.children }.single()
        val valueField = BlockFocus.Field(value.id, value.fields.indexOfFirst { field -> field.editable })
        store.focusOn(key)
        store.edit(BlockEdit.SetField(BlockRef(key.id), key.index, "route"))

        store.focusOn(valueField)

        store.snapshot.text shouldBe """{"route": "/greeting", "cached": true}"""
        store.snapshot.version shouldBe 2L
    }
    "theFocusSurvivesTheCommitOfItsOwnField" {
        val store = EditorStore(text)
        val key = keyOf(store)
        store.focusOn(key)
        store.edit(BlockEdit.SetField(BlockRef(key.id), key.index, "route"))

        store.commit()

        store.focus shouldBe key
        store.focus shouldNotBe null
    }
})
