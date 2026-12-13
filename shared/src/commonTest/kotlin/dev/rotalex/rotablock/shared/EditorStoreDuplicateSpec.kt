package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class EditorStoreDuplicateSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun BlockNode.keyText(): String =
        fields.first { field -> field.editable }.text
    "duplicatingAnArrayElementInsertsItsCopyAfterIt" {
        val store = EditorStore("[1, 2]")
        val first = children(store.snapshot.tree).first()

        store.duplicate(first.id)

        store.snapshot.text shouldBe "[1, 1, 2]"
        store.snapshot.version shouldBe 2L
        children(store.snapshot.tree).size shouldBe 3
    }
    "duplicatingAMemberCopiesItsKeyAndValue" {
        val store = EditorStore("""{"a": 1}""")
        val member = children(store.snapshot.tree).single()

        store.duplicate(member.id)

        val members = children(store.snapshot.tree)
        members.size shouldBe 2
        members[1].keyText() shouldBe members[0].keyText()
        store.snapshot.version shouldBe 2L
    }
    "theCopyTakesTheFocus" {
        val store = EditorStore("[1, 2]")
        store.duplicate(children(store.snapshot.tree).first().id)

        val copy = children(store.snapshot.tree)[1]
        val focus = store.focus.shouldBeInstanceOf<BlockFocus.Field>()
        focus.id shouldBe copy.id
    }
    "duplicatingTheDocumentInsertsNothing" {
        val store = EditorStore("""{"a": 1}""")

        store.duplicate(document(store.snapshot.tree).id)

        store.snapshot.text shouldBe """{"a": 1}"""
        children(store.snapshot.tree).size shouldBe 1
    }
    "duplicatingIntoASingleChildSlotInsertsNothing" {
        val store = EditorStore("""{"a": 1}""")
        val value = children(store.snapshot.tree).single().slots.single().children.single()

        store.duplicate(value.id)

        store.snapshot.text shouldBe """{"a": 1}"""
    }
})
