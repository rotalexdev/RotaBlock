package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml

/** The wrapper that lets parked [text] project as a fragment of a document in its language. */
internal class ScratchWrapper(val prefix: String, val suffix: String) {
    /** The offset the parked text starts at inside the wrapped text. */
    val start: Int get() = prefix.length

    /** The wrapped document text holding [text] verbatim between [prefix] and [suffix]. */
    fun wrap(text: String): String = prefix + text + suffix
}

/**
 * The wrapper for a parked block of [category] in [language], or `null` when the category has
 * no fragment shape: declarations wrap in a class, statements in a body, expressions in a
 * return, and JSON/YAML values stand as their own document.
 */
internal fun scratchWrapperFor(language: LanguageId, category: SlotCategory): ScratchWrapper? =
    when (language) {
        TreeSitterJava.id -> when (category) {
            SlotCategory.DECLARATION -> ScratchWrapper("class Scratch {\n", "\n}\n")
            SlotCategory.STATEMENT -> ScratchWrapper("class Scratch {\n    void scratch() {\n", "\n    }\n}\n")
            SlotCategory.EXPRESSION -> ScratchWrapper(
                "class Scratch {\n    Object scratch() {\n        return (\n",
                "\n        );\n    }\n}\n",
            )
            else -> null
        }
        TreeSitterKotlin.id -> when (category) {
            SlotCategory.DECLARATION -> ScratchWrapper("class Scratch {\n", "\n}\n")
            SlotCategory.STATEMENT -> ScratchWrapper("fun scratch() {\n", "\n}\n")
            SlotCategory.EXPRESSION -> ScratchWrapper("fun scratch(): Any? {\n    return (\n", "\n    )\n}\n")
            else -> null
        }
        TreeSitterJson.id, TreeSitterYaml.id -> ScratchWrapper("", "")
        else -> null
    }

/**
 * The block of [tree] that the parked [text] projected as inside [wrapper]: the block covering
 * exactly the wrapped range when one exists, else the smallest block inside it, else (for a
 * wrapperless JSON/YAML document) the document's own child.
 */
internal fun scratchPageBlock(tree: BlockTree, wrapper: ScratchWrapper, text: String): BlockNode? {
    val start = wrapper.start
    val end = start + text.length
    var exact: BlockNode? = null
    var smallest: BlockNode? = null
    fun visit(node: BlockNode) {
        if (node.range.start == start && node.range.end == end) {
            exact = node
        } else if (node.range.start >= start && node.range.end <= end &&
            (smallest == null || node.range.length < smallest!!.range.length)
        ) {
            smallest = node
        }
        node.slots.forEach { slot -> slot.children.forEach(::visit) }
    }
    visit(tree.root)
    exact?.let { return it }
    if (wrapper.prefix.isEmpty()) {
        tree.root.slots.firstOrNull()?.children?.singleOrNull()?.let { return it }
    }
    return smallest
}

/** One open scratch editing visit: the fragment store, its wrapper and the block being edited. */
internal class ScratchSession(val store: EditorStore, val wrapper: ScratchWrapper, val pageId: BlockId)

/** The text [block] currently covers in [text], clamped to the text's bounds. */
internal fun scratchTextOf(text: String, block: BlockNode): String =
    text.substring(
        block.range.start.coerceIn(0, text.length),
        block.range.end.coerceIn(0, text.length),
    )
