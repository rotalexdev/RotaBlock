package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class PageBlockSpec : StringSpec({
    fun allBlocks(store: EditorStore): List<BlockNode> {
        val found = mutableListOf<BlockNode>()
        fun visit(block: BlockNode) {
            found.add(block)
            block.slots.forEach { slot -> slot.children.forEach(::visit) }
        }
        visit(store.snapshot.tree.root)
        return found
    }
    "javaMethodsAndConstructorsOpenPagesButClassesDoNot" {
        val store = EditorStore(
            "class C {\n    C() {\n    }\n\n    int sum() {\n        return 1;\n    }\n}\n",
            language = TreeSitterJava.id,
        )
        val blocks = allBlocks(store)

        (blocks.filter { it.kind.id.endsWith("method_declaration") }.all(::isPageBlock)) shouldBe true
        (blocks.filter { it.kind.id.endsWith("constructor_declaration") }.all(::isPageBlock)) shouldBe true
        (blocks.any { it.kind.id.endsWith("method_declaration") }) shouldBe true
        (blocks.any { it.kind.id.endsWith("constructor_declaration") }) shouldBe true
        (blocks.filter { it.kind.id.endsWith("class_declaration") }.none(::isPageBlock)) shouldBe true
    }
    "kotlinFunctionsAndSecondaryConstructorsOpenPages" {
        val store = EditorStore(
            "class C {\n    constructor() {\n    }\n\n    fun greet(): String {\n        return \"hi\"\n    }\n}\n",
            language = TreeSitterKotlin.id,
        )
        val blocks = allBlocks(store)

        (blocks.filter { it.kind.id.endsWith("function_declaration") }.all(::isPageBlock)) shouldBe true
        (blocks.filter { it.kind.id.endsWith("secondary_constructor") }.all(::isPageBlock)) shouldBe true
        (blocks.any { it.kind.id.endsWith("function_declaration") }) shouldBe true
        (blocks.filter { it.kind.id.endsWith("class_declaration") }.none(::isPageBlock)) shouldBe true
    }
    "jsonHasNoPages" {
        val store = EditorStore("{\"a\": 1}\n")

        (allBlocks(store).none(::isPageBlock)) shouldBe true
        (isPageBlock(store.snapshot.tree.root)) shouldBe false
    }
})
