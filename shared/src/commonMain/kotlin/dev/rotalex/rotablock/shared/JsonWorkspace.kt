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
import dev.rotalex.rotablock.core.language.adapterFor
import dev.rotalex.rotablock.lang.json.JsonBlockMapping
import dev.rotalex.rotablock.lang.json.TreeSitterJson

/**
 * The JSON workspace the application ships with: the grammar, the mapping registered for it and the service
 * that projects one through the other.
 *
 * Registration happens once, when this object is first touched, because an extension point appends and a
 * second registration would make the engine see the same mapping twice.
 */
object JsonWorkspace {
    /** The adapter over the bundled JSON grammar. */
    val adapter: LanguageAdapter = TreeSitterJson.adapter()

    /** The projection service both halves of the engine share. */
    val service: BlockProjectionService = EngineProjectionService()

    /** Projects [text] at [version] into the blocks of the JSON language, reusing [previous] where it can. */
    fun project(text: String, version: Long = 1L, previous: BlockTree? = null): BlockTree {
        val resolved = LANGUAGE_ADAPTER_EP.adapterFor(TreeSitterJson.id) ?: adapter
        return service.project(resolved.parse(text, version), TreeSitterJson.id, previous)
    }

    /**
     * Applies [edit] to [text], which must be the text [tree] was projected from.
     *
     * The result is the new document text. An edit that no longer resolves returns [text] unchanged,
     * because a reference that has gone stale must not remove content.
     */
    fun apply(edit: BlockEdit, tree: BlockTree, text: String): String {
        val edits = service.compile(edit, tree)
        if (edits.isEmpty()) return text
        return Document(text).edit(edits).text.toString()
    }

    private val compiler = EditCompiler()

    /**
     * Splits the element [id] at [offset] when the JSON layout policy has a rule for it, or returns `null`.
     *
     * JSON has no element that splits, so this answers `null` for every offset and `Enter` only commits. The
     * parameter list exists so the store can be given a language that does split.
     */
    fun split(id: BlockId, offset: Int, tree: BlockTree, text: String): String? {
        val edits = compiler.split(id, offset, tree)
        if (edits.isEmpty()) return null
        return Document(text).edit(edits).text.toString()
    }

    init {
        LANGUAGE_ADAPTER_EP.register(adapter)
        BLOCK_MAPPING_EP.register(JsonBlockMapping())
    }
}
