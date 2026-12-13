package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreFileHeaderSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(tree: BlockTree, suffix: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(tree.root, blocks)
        return blocks.filter { block -> block.kind.id.endsWith(suffix) }
    }
    "theJavaFileContainerIsTheStaticHeader" {
        val store = EditorStore("class C {\n    int x;\n}\n", language = TreeSitterJava.id)
        val file = store.snapshot.tree.root

        file.label shouldBe "Java file"
        (store.canDelete(file.id)) shouldBe false
    }
    "theKotlinFileContainerIsTheStaticHeader" {
        val store = EditorStore("class C {\n    val x: Int = 1\n}\n", language = TreeSitterKotlin.id)
        val file = store.snapshot.tree.root

        file.label shouldBe "Kotlin file"
        (store.canDelete(file.id)) shouldBe false
    }
    "theJsonFileContainerIsTheStaticHeader" {
        val store = EditorStore("""{"a": 1}""")
        val file = store.snapshot.tree.root

        file.label shouldBe "JSON file"
        (store.canDelete(file.id)) shouldBe false
    }
    "theYamlFileContainerIsTheStaticHeader" {
        val store = EditorStore("a: 1\n", language = TreeSitterYaml.id)
        val file = store.snapshot.tree.root

        file.label shouldBe "YAML file"
        (store.canDelete(file.id)) shouldBe false
    }
    "aDeclarationInsideTheFileStaysDeletable" {
        val store = EditorStore("class C {\n    int x;\n}\n", language = TreeSitterJava.id)
        val declaration = blocksOfKind(store.snapshot.tree, "field_declaration").single()

        (store.canDelete(declaration.id)) shouldBe true
    }
    "javaImportsAreDeclarations" {
        val store = EditorStore(
            "import java.util.List;\n\nclass C {\n    List<String> names;\n}\n",
            language = TreeSitterJava.id,
        )

        val imports = blocksOfKind(store.snapshot.tree, "import_declaration")

        imports.size shouldBe 1
        imports.single().category shouldBe SlotCategory.DECLARATION
        (store.canDelete(imports.single().id)) shouldBe true
    }
    "kotlinImportsAreDeclarations" {
        val store = EditorStore(
            "import kotlin.math.PI\n\nclass C {\n    val names: List<String> = emptyList()\n}\n",
            language = TreeSitterKotlin.id,
        )

        val imports = blocksOfKind(store.snapshot.tree, "import_header")

        imports.size shouldBe 1
        imports.single().category shouldBe SlotCategory.DECLARATION
        (store.canDelete(imports.single().id)) shouldBe true
    }
})
