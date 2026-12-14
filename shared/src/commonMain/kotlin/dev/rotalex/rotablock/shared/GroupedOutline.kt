package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.ui.block.OutlineRow
import dev.rotalex.rotablock.ui.block.outlineRow
import dev.rotalex.rotablock.ui.block.outlineRows

private val CLASS_SUFFIXES = listOf(
    "class_declaration",
    "interface_declaration",
    "enum_declaration",
    "record_declaration",
    "annotation_declaration",
    "object_declaration",
)

private val FILE_WRAPPERS = setOf("program", "source_file")
private val BODY_WRAPPERS = setOf("class_body", "interface_body", "enum_body")

private fun suffixOf(block: BlockNode): String = block.kind.id.substringAfterLast('.')

private fun isClassBlock(block: BlockNode): Boolean =
    CLASS_SUFFIXES.any { suffix -> block.kind.id.endsWith(suffix) }

private fun expand(blocks: List<BlockNode>, transparent: Set<String>): List<BlockNode> =
    blocks.flatMap { block ->
        if (suffixOf(block) in transparent) {
            expand(block.slots.flatMap { slot -> slot.children }, transparent)
        } else {
            listOf(block)
        }
    }

/**
 * The outline rows for [root], grouped by class or object with top-level functions first.
 *
 * File-level functions come first in document order, then one group per class-like declaration
 * holding its functions (each keeping its inner block tree), nested class groups and any other
 * members; variable declarations are left out because the Variables section already lists them.
 * A document with neither functions nor classes falls back to the plain recursive [outlineRows].
 */
internal fun groupedOutlineRows(root: BlockNode): List<OutlineRow> {
    fun groupRow(classBlock: BlockNode): OutlineRow {
        val bodies = classBlock.slots.flatMap { slot -> slot.children }
            .filter { block -> suffixOf(block) in BODY_WRAPPERS }
        val members = expand(bodies.flatMap { body -> body.slots.flatMap { slot -> slot.children } }, BODY_WRAPPERS)
        val children = members.filter(::isPageBlock).map(::outlineRow) +
            members.filter(::isClassBlock).map(::groupRow) +
            members.filter { member ->
                !isPageBlock(member) && !isClassBlock(member) && !member.variable
            }.map(::outlineRow)
        return OutlineRow(classBlock, 1 + children.sumOf { row -> row.descendantCount }, children)
    }

    val members = expand(root.slots.flatMap { slot -> slot.children }, FILE_WRAPPERS)
    val functions = members.filter(::isPageBlock)
    val groups = members.filter(::isClassBlock)
    if (functions.isEmpty() && groups.isEmpty()) {
        return outlineRows(root)
    }
    val others = members.filter { member ->
        !isPageBlock(member) && !isClassBlock(member) && !member.variable
    }
    return functions.map(::outlineRow) + groups.map(::groupRow) + others.map(::outlineRow)
}
