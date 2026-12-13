package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class WorkspaceLanguageSpec : StringSpec({
    fun shape(node: BlockNode): List<String> =
        listOf("${node.id.value}|${node.kind.id}|${node.range.start}:${node.range.end}|${node.fields.map { it.text }}") +
            node.slots.flatMap { slot -> slot.children.flatMap { shape(it) } }
    "projectsYamlThroughItsOwnMapping" {
        val tree = JsonWorkspace.project("a: 1\n", language = TreeSitterYaml.id)

        tree.language shouldBe TreeSitterYaml.id
        tree.root.slots.flatMap { it.children }.single().valueKind shouldBe ValueKind.OBJECT
    }
    "aPreviousTreeFromAnotherLanguageNeverLeaksIntoTheProjection" {
        val jsonTree = JsonWorkspace.project("{\"a\": 1}")
        val yamlText = "a: 1\n"
        val incremental = JsonWorkspace.project(
            yamlText,
            version = jsonTree.version + 1,
            previous = jsonTree,
            language = TreeSitterYaml.id,
        )
        val full = JsonWorkspace.project(yamlText, version = jsonTree.version + 1, language = TreeSitterYaml.id)

        shape(incremental.root) shouldBe shape(full.root)
    }
    "theStoreEditsYamlInItsOwnLanguage" {
        val store = EditorStore("a: 1\n", language = TreeSitterYaml.id)
        val mapping = store.snapshot.tree.root.slots.flatMap { it.children }.single()
        val pair = mapping.slots.flatMap { it.children }.single()

        store.delete(pair.id)

        store.snapshot.text shouldBe "\n"
        store.snapshot.tree.language shouldBe TreeSitterYaml.id
    }
    "theStoreDefaultsToJsonAsBefore" {
        val store = EditorStore("{\"a\": 1}")

        store.snapshot.tree.language shouldBe TreeSitterJson.id
    }
})
