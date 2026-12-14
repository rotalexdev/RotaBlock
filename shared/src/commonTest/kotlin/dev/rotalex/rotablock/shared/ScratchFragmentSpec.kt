package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ScratchFragmentSpec : StringSpec({
    fun pageText(store: EditorStore, wrapper: ScratchWrapper, text: String): String? {
        val page = scratchPageBlock(store.snapshot.tree, wrapper, text) ?: return null
        return scratchTextOf(store.snapshot.text, page)
    }

    "aJavaStatementProjectsInsideItsWrapper" {
        val wrapper = scratchWrapperFor(TreeSitterJava.id, SlotCategory.STATEMENT)!!
        val store = EditorStore(wrapper.wrap("int x = 1;"), language = TreeSitterJava.id)

        pageText(store, wrapper, "int x = 1;") shouldBe "int x = 1;"
    }

    "aJavaDeclarationProjectsInsideItsWrapper" {
        val wrapper = scratchWrapperFor(TreeSitterJava.id, SlotCategory.DECLARATION)!!
        val store = EditorStore(wrapper.wrap("int field;"), language = TreeSitterJava.id)

        pageText(store, wrapper, "int field;") shouldBe "int field;"
    }

    "aJavaExpressionProjectsInsideItsReturnWrapper" {
        val wrapper = scratchWrapperFor(TreeSitterJava.id, SlotCategory.EXPRESSION)!!
        val store = EditorStore(wrapper.wrap("a + b"), language = TreeSitterJava.id)

        pageText(store, wrapper, "a + b") shouldBe "a + b"
    }

    "aKotlinStatementProjectsInsideItsWrapper" {
        val wrapper = scratchWrapperFor(TreeSitterKotlin.id, SlotCategory.STATEMENT)!!
        val store = EditorStore(wrapper.wrap("val x = 1"), language = TreeSitterKotlin.id)

        pageText(store, wrapper, "val x = 1") shouldBe "val x = 1"
    }

    "aJsonValueIsItsOwnFragment" {
        val wrapper = scratchWrapperFor(TreeSitterJson.id, SlotCategory.EXPRESSION)!!
        val store = EditorStore(wrapper.wrap("""{"a": 1}"""), language = TreeSitterJson.id)

        pageText(store, wrapper, """{"a": 1}""") shouldBe """{"a": 1}"""
    }

    "anUnsupportedCategoryHasNoWrapper" {
        scratchWrapperFor(TreeSitterJava.id, SlotCategory.NAME) shouldBe null
    }

    "editingAFieldInsideTheFragmentSyncsBackThroughThePageBlock" {
        val wrapper = scratchWrapperFor(TreeSitterJava.id, SlotCategory.STATEMENT)!!
        val store = EditorStore(wrapper.wrap("int x = 1;"), language = TreeSitterJava.id)
        val page = scratchPageBlock(store.snapshot.tree, wrapper, "int x = 1;")!!
        fun nameFieldOf(block: BlockNode): Pair<BlockNode, Int>? {
            val index = block.fields.indexOfFirst { field -> field.editable && field.role == "name" }
            if (index >= 0) return block to index
            block.slots.forEach { slot ->
                slot.children.forEach { child -> nameFieldOf(child)?.let { return it } }
            }
            return null
        }
        val (owner, index) = nameFieldOf(page)!!

        store.edit(BlockEdit.SetField(BlockRef(owner.id), index, "y"))
        store.commit()

        val edited = store.snapshot.tree.block(page.id)!!
        scratchTextOf(store.snapshot.text, edited) shouldBe "int y = 1;"
    }

    "thePageBlockIsFoundOnTheInitialProjection" {
        val wrapper = scratchWrapperFor(TreeSitterJava.id, SlotCategory.STATEMENT)!!
        val store = EditorStore(wrapper.wrap("g();"), language = TreeSitterJava.id)

        scratchPageBlock(store.snapshot.tree, wrapper, "g();") shouldNotBe null
    }
})
