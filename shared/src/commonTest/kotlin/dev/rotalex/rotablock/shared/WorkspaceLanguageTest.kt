package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkspaceLanguageTest {

    private fun shape(node: BlockNode): List<String> =
        listOf("${node.id.value}|${node.kind.id}|${node.range.start}:${node.range.end}|${node.fields.map { it.text }}") +
            node.slots.flatMap { slot -> slot.children.flatMap { shape(it) } }

    @Test
    fun projectsYamlThroughItsOwnMapping() {
        val tree = JsonWorkspace.project("a: 1\n", language = TreeSitterYaml.id)

        assertEquals(TreeSitterYaml.id, tree.language)
        assertEquals(ValueKind.OBJECT, tree.root.slots.flatMap { it.children }.single().valueKind)
    }

    @Test
    fun aPreviousTreeFromAnotherLanguageNeverLeaksIntoTheProjection() {
        val jsonTree = JsonWorkspace.project("{\"a\": 1}")
        val yamlText = "a: 1\n"
        val incremental = JsonWorkspace.project(
            yamlText,
            version = jsonTree.version + 1,
            previous = jsonTree,
            language = TreeSitterYaml.id,
        )
        val full = JsonWorkspace.project(yamlText, version = jsonTree.version + 1, language = TreeSitterYaml.id)

        assertEquals(shape(full.root), shape(incremental.root))
    }

    @Test
    fun theStoreEditsYamlInItsOwnLanguage() {
        val store = EditorStore("a: 1\n", language = TreeSitterYaml.id)
        val mapping = store.snapshot.tree.root.slots.flatMap { it.children }.single()
        val pair = mapping.slots.flatMap { it.children }.single()

        store.delete(pair.id)

        assertEquals("\n", store.snapshot.text)
        assertEquals(TreeSitterYaml.id, store.snapshot.tree.language)
    }

    @Test
    fun theStoreDefaultsToJsonAsBefore() {
        val store = EditorStore("{\"a\": 1}")

        assertEquals(TreeSitterJson.id, store.snapshot.tree.language)
    }
}
