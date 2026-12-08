package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.block.BLOCK_MAPPING_EP
import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.ValueKindOracle
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.ParsedFile

/**
 * Projects a parsed file into a tree of blocks.
 *
 * The one registered mapping that serves the requested language is used; with no such mapping every node
 * still becomes an opaque block, so a language without a mapping is readable rather than a dead end. Two
 * mappings serving one language fail resolution rather than the first one winning. Two projections of
 * the same source with the same registrations produce the same tree, ids included.
 */
class BlockProjector(
    private val mappings: ExtensionPoint<BlockMapping> = BLOCK_MAPPING_EP,
    private val oracle: ValueKindOracle? = null,
) {
    /** Projects [parsed] for [language], mirroring its document version. */
    fun project(parsed: ParsedFile, language: LanguageId): BlockTree = project(parsed, language, previous = null)

    /**
     * Projects [parsed] for [language], reusing the unchanged subtrees of [previous] where it can.
     *
     * Reuse applies only when [parsed] is the version immediately after [previous] and a subtree's kind,
     * range and text are unchanged; anything else is projected in full, so the result matches a full
     * projection of the same document.
     */
    fun project(parsed: ParsedFile, language: LanguageId, previous: BlockTree?): BlockTree {
        val mapping = MappingResolver.mappingFor(mappings, language)
        val reusable = previous?.takeIf { parsed.documentVersion == it.version + 1 }
        val context = EngineProjectionContext(parsed.text(), mapping, oracle, reusable)
        return BlockTree(context.projectNode(parsed.root), parsed.documentVersion, language)
    }
}
