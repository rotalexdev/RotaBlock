package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditorStoreFileHeaderTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun blocksOfKind(tree: BlockTree, suffix: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(tree.root, blocks)
        return blocks.filter { block -> block.kind.id.endsWith(suffix) }
    }

    @Test
    fun theJavaFileContainerIsTheStaticHeader() {
        val store = EditorStore("class C {\n    int x;\n}\n", language = TreeSitterJava.id)
        val file = store.snapshot.tree.root

        assertEquals("Java file", file.label)
        assertFalse(store.canDelete(file.id))
    }

    @Test
    fun theKotlinFileContainerIsTheStaticHeader() {
        val store = EditorStore("class C {\n    val x: Int = 1\n}\n", language = TreeSitterKotlin.id)
        val file = store.snapshot.tree.root

        assertEquals("Kotlin file", file.label)
        assertFalse(store.canDelete(file.id))
    }

    @Test
    fun theJsonFileContainerIsTheStaticHeader() {
        val store = EditorStore("""{"a": 1}""")
        val file = store.snapshot.tree.root

        assertEquals("JSON file", file.label)
        assertFalse(store.canDelete(file.id))
    }

    @Test
    fun theYamlFileContainerIsTheStaticHeader() {
        val store = EditorStore("a: 1\n", language = TreeSitterYaml.id)
        val file = store.snapshot.tree.root

        assertEquals("YAML file", file.label)
        assertFalse(store.canDelete(file.id))
    }

    @Test
    fun aDeclarationInsideTheFileStaysDeletable() {
        val store = EditorStore("class C {\n    int x;\n}\n", language = TreeSitterJava.id)
        val declaration = blocksOfKind(store.snapshot.tree, "field_declaration").single()

        assertTrue(store.canDelete(declaration.id))
    }

    @Test
    fun javaImportsAreDeclarations() {
        val store = EditorStore(
            "import java.util.List;\n\nclass C {\n    List<String> names;\n}\n",
            language = TreeSitterJava.id,
        )

        val imports = blocksOfKind(store.snapshot.tree, "import_declaration")

        assertEquals(1, imports.size)
        assertEquals(SlotCategory.DECLARATION, imports.single().category)
        assertTrue(store.canDelete(imports.single().id))
    }

    @Test
    fun kotlinImportsAreDeclarations() {
        val store = EditorStore(
            "import kotlin.math.PI\n\nclass C {\n    val names: List<String> = emptyList()\n}\n",
            language = TreeSitterKotlin.id,
        )

        val imports = blocksOfKind(store.snapshot.tree, "import_header")

        assertEquals(1, imports.size)
        assertEquals(SlotCategory.DECLARATION, imports.single().category)
        assertTrue(store.canDelete(imports.single().id))
    }
}
