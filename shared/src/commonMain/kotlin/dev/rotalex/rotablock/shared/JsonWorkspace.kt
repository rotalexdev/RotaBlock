package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BLOCK_MAPPING_EP
import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockProjectionService
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.engine.EditCompiler
import dev.rotalex.rotablock.core.engine.EngineProjectionService
import dev.rotalex.rotablock.core.language.Document
import dev.rotalex.rotablock.core.language.LANGUAGE_ADAPTER_EP
import dev.rotalex.rotablock.core.language.LanguageAdapter
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.adapterFor
import dev.rotalex.rotablock.lang.json.JsonBlockMapping
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import dev.rotalex.rotablock.lang.yaml.YamlBlockMapping
import dev.rotalex.rotablock.lang.java.JavaBlockMapping
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.KotlinBlockMapping
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin

/**
 * The workspace the application ships with: the grammars, the mappings registered for them and the service
 * that projects one through the other.
 *
 * Registration happens once, when this object is first touched, because an extension point appends and a
 * second registration would make the engine see the same mapping twice.
 */
object JsonWorkspace {
    /** The adapter over the bundled JSON grammar. */
    val adapter: LanguageAdapter = TreeSitterJson.adapter()

    /** The adapter over the bundled YAML grammar. */
    val yamlAdapter: LanguageAdapter = TreeSitterYaml.adapter()

    /** The adapter over the bundled Java grammar. */
    val javaAdapter: LanguageAdapter = TreeSitterJava.adapter()

    /** The adapter over the bundled Kotlin grammar. */
    val kotlinAdapter: LanguageAdapter = TreeSitterKotlin.adapter()

    /** The projection service both halves of the engine share. */
    val service: BlockProjectionService = EngineProjectionService()

    /** The JSON mapping the workspace ships. */
    val jsonMapping: JsonBlockMapping = JsonBlockMapping()

    /** The YAML mapping the workspace ships. */
    val yamlMapping: YamlBlockMapping = YamlBlockMapping()

    /** The Java mapping the workspace ships. */
    val javaMapping: JavaBlockMapping = JavaBlockMapping()

    /** The Kotlin mapping the workspace ships. */
    val kotlinMapping: KotlinBlockMapping = KotlinBlockMapping()

    /** Projects [text] at [version] into the blocks of [language], reusing [previous] where it can. */
    fun project(
        text: String,
        version: Long = 1L,
        previous: BlockTree? = null,
        language: LanguageId = TreeSitterJson.id,
    ): BlockTree {
        val resolved = LANGUAGE_ADAPTER_EP.adapterFor(language)
            ?: when (language) {
                TreeSitterYaml.id -> yamlAdapter
                TreeSitterJava.id -> javaAdapter
                TreeSitterKotlin.id -> kotlinAdapter
                else -> adapter
            }
        return service.project(resolved.parse(text, version), language, previous)
    }

    /**
     * Applies [edit] to [text], which must be the text [tree] was projected from.
     *
     * The result is the new document text. An edit that no longer resolves returns [text] unchanged,
     * because a reference that has gone stale must not remove content.
     */
    fun apply(edit: BlockEdit, tree: BlockTree, text: String): String {
        val edits = service.compile(edit, tree, text)
        if (edits.isEmpty()) return text
        return Document(text).edit(edits).text.toString()
    }

    private val compiler = EditCompiler()

    /**
     * Splits the element [id] at [offset] when its language's layout policy has a rule for it, or returns `null`.
     *
     * Neither bundled language splits an element, so this answers `null` for every offset and `Enter` only
     * commits. The parameter list exists so the store can be given a language that does split.
     */
    fun split(id: BlockId, offset: Int, tree: BlockTree, text: String): String? {
        val edits = compiler.split(id, offset, tree)
        if (edits.isEmpty()) return null
        return Document(text).edit(edits).text.toString()
    }

    init {
        LANGUAGE_ADAPTER_EP.register(adapter)
        LANGUAGE_ADAPTER_EP.register(yamlAdapter)
        LANGUAGE_ADAPTER_EP.register(javaAdapter)
        LANGUAGE_ADAPTER_EP.register(kotlinAdapter)
        BLOCK_MAPPING_EP.register(jsonMapping)
        BLOCK_MAPPING_EP.register(yamlMapping)
        BLOCK_MAPPING_EP.register(javaMapping)
        BLOCK_MAPPING_EP.register(kotlinMapping)
    }
}
