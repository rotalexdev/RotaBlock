package dev.rotalex.rotablock.parser.treesitter

import dev.rotalex.rotablock.core.language.Document
import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.LanguageAdapter
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.ParsedFile
import dev.rotalex.rotablock.core.language.TextRange
import io.github.treesitter.ktreesitter.InputEdit
import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Node as SyntaxNode
import io.github.treesitter.ktreesitter.Parser
import io.github.treesitter.ktreesitter.Point
import io.github.treesitter.ktreesitter.Tree

/**
 * The adapter that turns any tree-sitter grammar into a neutral tree.
 *
 * It is written once for every grammar: the grammar arrives as data and the adapter applies the same rules
 * to all of them. Named children become nodes and anonymous tokens are dropped, because only the former
 * carry structure; a token the parser had to invent to finish a production is not dropped, because it names
 * the position where the text is incomplete. Kinds are namespaced by [language], so two grammars may use the
 * same type name without colliding, and both a node the parser could not understand and a missing token
 * become [NodeKind.ERROR]. Byte offsets never leave this class: every range is converted to UTF-16 code
 * units through [Document].
 *
 * Consecutive parses on one instance reuse the previous native tree: the adapter diffs the previous
 * source against the new one, edits the old tree with that exact change, and lets the parser reuse the
 * untouched subtree ranges. Any doubt falls back to a full parse, so reuse can only cost time, never
 * correctness. Parses on one instance are expected to be sequential, as the hosts call them.
 *
 * @param language the language this adapter serves and the namespace of the kinds it produces.
 * @param grammar the tree-sitter grammar to parse with.
 */
class TreeSitterAdapter(
    override val language: LanguageId,
    private val grammar: Language,
) : LanguageAdapter {
    private var parser: Parser? = null
    private var lastDocument: Document? = null
    private var lastTree: Tree? = null

    override fun parse(source: CharSequence, version: Long): ParsedFile {
        val document = Document(source, version)
        val tree = parseTree(document)
        lastDocument = document
        lastTree = tree
        return ParsedFile(document.text, version, convert(tree.rootNode, document, isRoot = true))
    }

    private fun parseTree(document: Document): Tree {
        val usingParser = parser ?: Parser(grammar).also { parser = it }
        val text = document.text.toString()
        val previousDocument = lastDocument
        val previousTree = lastTree
        if (previousDocument == null || previousTree == null) {
            return usingParser.parse(text, InputEncoding.UTF_8)
        }
        return try {
            val edit = incrementalEdit(previousDocument, document)
            when {
                edit == null && previousDocument.text.toString() == text -> previousTree
                edit != null -> {
                    previousTree.edit(edit)
                    usingParser.parse(text, InputEncoding.UTF_8, previousTree)
                }
                else -> usingParser.parse(text, InputEncoding.UTF_8)
            }
        } catch (failure: Exception) {
            lastDocument = null
            lastTree = null
            usingParser.parse(text, InputEncoding.UTF_8)
        }
    }

    private fun incrementalEdit(previous: Document, next: Document): InputEdit? {
        val oldText = previous.text
        val newText = next.text
        var prefix = 0
        val limit = minOf(oldText.length, newText.length)
        while (prefix < limit && oldText[prefix] == newText[prefix]) prefix++
        var suffix = 0
        while (suffix < limit - prefix &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]) {
            suffix++
        }
        if (prefix == oldText.length && prefix == newText.length) return null
        val oldEnd = oldText.length - suffix
        val newEnd = newText.length - suffix
        return InputEdit(
            startByte = previous.byteOffset(prefix).toUInt(),
            oldEndByte = previous.byteOffset(oldEnd).toUInt(),
            newEndByte = next.byteOffset(newEnd).toUInt(),
            startPoint = pointAt(previous, prefix),
            oldEndPoint = pointAt(previous, oldEnd),
            newEndPoint = pointAt(next, newEnd),
        )
    }

    private fun pointAt(document: Document, charOffset: Int): Point {
        val text = document.text
        var row = 0
        var lineStart = 0
        for (index in 0 until charOffset) {
            if (text[index] == '\n') {
                row++
                lineStart = index + 1
            }
        }
        val column = document.byteOffset(charOffset) - document.byteOffset(lineStart)
        return Point(row.toUInt(), column.toUInt())
    }

    private fun convert(node: SyntaxNode, document: Document, isRoot: Boolean): DomNode {
        val range = TextRange(
            document.charOffset(node.startByte.toInt()),
            document.charOffset(node.endByte.toInt()),
        )
        val children = node.children.mapNotNull { child ->
            when {
                child.isMissing -> {
                    val missing = TextRange(
                        document.charOffset(child.startByte.toInt()),
                        document.charOffset(child.endByte.toInt()),
                    )
                    DomNode(NodeKind.ERROR, missing, document.text)
                }
                child.isNamed -> convert(child, document, isRoot = false)
                else -> null
            }
        }
        return DomNode(kindOf(node, isRoot), range, document.text, children)
    }

    private fun kindOf(node: SyntaxNode, isRoot: Boolean): NodeKind = when {
        node.isError -> NodeKind.ERROR
        isRoot -> NodeKind.ROOT
        else -> NodeKind("${language.id}.${node.type}")
    }
}
