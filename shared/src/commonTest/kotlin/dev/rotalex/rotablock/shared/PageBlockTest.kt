package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PageBlockTest {
    private fun allBlocks(store: EditorStore): List<BlockNode> {
        val found = mutableListOf<BlockNode>()
        fun visit(block: BlockNode) {
            found.add(block)
            block.slots.forEach { slot -> slot.children.forEach(::visit) }
        }
        visit(store.snapshot.tree.root)
        return found
    }

    @Test
    fun javaMethodsAndConstructorsOpenPagesButClassesDoNot() {
        val store = EditorStore(
            "class C {\n    C() {\n    }\n\n    int sum() {\n        return 1;\n    }\n}\n",
            language = TreeSitterJava.id,
        )
        val blocks = allBlocks(store)

        assertTrue(blocks.filter { it.kind.id.endsWith("method_declaration") }.all(::isPageBlock))
        assertTrue(blocks.filter { it.kind.id.endsWith("constructor_declaration") }.all(::isPageBlock))
        assertTrue(blocks.any { it.kind.id.endsWith("method_declaration") })
        assertTrue(blocks.any { it.kind.id.endsWith("constructor_declaration") })
        assertTrue(blocks.filter { it.kind.id.endsWith("class_declaration") }.none(::isPageBlock))
    }

    @Test
    fun kotlinFunctionsAndSecondaryConstructorsOpenPages() {
        val store = EditorStore(
            "class C {\n    constructor() {\n    }\n\n    fun greet(): String {\n        return \"hi\"\n    }\n}\n",
            language = TreeSitterKotlin.id,
        )
        val blocks = allBlocks(store)

        assertTrue(blocks.filter { it.kind.id.endsWith("function_declaration") }.all(::isPageBlock))
        assertTrue(blocks.filter { it.kind.id.endsWith("secondary_constructor") }.all(::isPageBlock))
        assertTrue(blocks.any { it.kind.id.endsWith("function_declaration") })
        assertTrue(blocks.filter { it.kind.id.endsWith("class_declaration") }.none(::isPageBlock))
    }

    @Test
    fun jsonHasNoPages() {
        val store = EditorStore("{\"a\": 1}\n")

        assertTrue(allBlocks(store).none(::isPageBlock))
        assertFalse(isPageBlock(store.snapshot.tree.root))
    }
}
