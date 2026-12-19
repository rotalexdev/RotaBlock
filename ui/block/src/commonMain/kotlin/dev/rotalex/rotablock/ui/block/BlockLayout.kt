package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockSlot
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.block.FieldSpacing
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind

/**
 * One token of a block, placed: its text, the box it occupies and the style it is painted with.
 *
 * @property text the token's text.
 * @property rect the box the token occupies, always one chip tall.
 * @property textRole the grammatical role it is measured and painted with.
 * @property chip whether the token carries a chip background, which only an editable field does.
 * @property valueKind the shape of the value the token carries, which picks the colour of its block.
 * @property blockId the block whose field the token renders, which hoisting and inlining can make differ
 * from the block whose bar carries it.
 * @property fieldIndex the position of that field within the block's fields.
 * @property role the mapping's name for that field, such as a key or a separator.
 * @property lead how far the text is set back from the box's left edge, which a pointed value needs.
 */
class PlacedToken(
    val text: String,
    val rect: Rect,
    val textRole: BlockTextRole,
    val chip: Boolean,
    val valueKind: ValueKind,
    val blockId: BlockId,
    val fieldIndex: Int,
    val role: String,
    val lead: Float = 0f,
)

/**
 * The ghost of an empty slot, placed.
 *
 * @property label the word shown inside it.
 * @property rect the box it occupies.
 * @property boolean whether the slot accepts a boolean, which draws the ghost as a hexagon.
 * @property blockId the block that owns the slot, which is also the block whose bar shows the ghost.
 * @property slotIndex the position of that slot within the block's slots, or `-1` when the projection
 * offers no slot the ghost could fill.
 */
class PlacedGhost(
    val label: String,
    val rect: Rect,
    val boolean: Boolean,
    val blockId: BlockId,
    val slotIndex: Int,
    val valueKind: ValueKind = ValueKind.UNKNOWN,
)

/**
 * The trailing append marker of a slot that already holds children, placed.
 *
 * @property rect the chip it occupies, on its own row after the slot's last child.
 * @property blockId the block that owns the slot appending adds to.
 * @property slotIndex the position of that slot within the block's slots.
 */
class PlacedAppend(
    val rect: Rect,
    val blockId: BlockId,
    val slotIndex: Int,
)

/**
 * One block of the surface, placed: its silhouette, the tokens of its opening and closing bars, its
 * mouth and the notch, tab and hat that join it to what surrounds it.
 *
 * @property block the block this shape paints.
 * @property rect the body, which excludes any tab below it and any hat above it.
 * @property openHeight the height of the opening bar.
 * @property closeHeight the height of the closing bar, zero when the block has no mouth.
 * @property tokens the placed tokens of the opening bar.
 * @property closingTokens the placed tokens of the closing bar.
 * @property children the placed blocks in the mouth, in document order.
 * @property ghost the placed ghost, when the block shows an empty slot.
 * @property notch whether the top edge carries a notch, which the block above it fills.
 * @property tab whether the bottom edge carries a tab, which the block below it cuts.
 * @property hat whether a hat rises above the top edge, which marks where the surface starts.
 * @property append the trailing append marker, when a multiple slot already holding children
 * offers templates to append after its last child.
 * @property depth the socket nesting this block sits at: statements in a mouth sit at zero, and only a
 * value socketed inside another value's socket deepens, so nested reporters darken while statements
 * never do.
 */
class PlacedBlock(
    val block: BlockNode,
    val rect: Rect,
    val openHeight: Float,
    val closeHeight: Float,
    val tokens: List<PlacedToken>,
    val closingTokens: List<PlacedToken>,
    val children: List<PlacedBlock>,
    val ghost: PlacedGhost?,
    val notch: Boolean,
    val tab: Boolean,
    val hat: Boolean,
    val append: PlacedAppend? = null,
    val depth: Int = 0,
) {
    /** Whether the block opens a mouth for its children. */
    val hasMouth: Boolean get() = children.isNotEmpty() || closeHeight > 0f

    /** Whether the block is a boolean value, which ends in a point instead of a corner. */
    val boolean: Boolean get() = block.valueKind == ValueKind.BOOLEAN && !hasMouth

    /** Whether the parser could not read the text this block stands for. */
    val isError: Boolean get() = block.isError
}

/**
 * The whole surface, placed: every top-level block and the bounds the painter has to cover.
 *
 * @property blocks the top-level blocks, in document order.
 * @property width the widest x the painter reaches.
 * @property height the lowest y the painter reaches.
 * @property ghost the ghost of an empty document, `null` once the document holds a block.
 */
class BlockLayout(
    val blocks: List<PlacedBlock>,
    val width: Float,
    val height: Float,
    val ghost: PlacedGhost?,
)

/**
 * Lays [tree] out as a stack of blocks.
 *
 * A block is a bar of tokens, an optional mouth holding its children inside a C, and an optional bar that
 * closes the C. A member whose value is a container lends its key to that container's opening bar, so a
 * nested object reads as `"key": {` above its own contents instead of a bar repeating the container's
 * brace. A member whose value is a single literal keeps that literal on its own bar. Consecutive blocks
 * meet at a notch and never at whitespace, so a stack is one shape and not a list.
 *
 * The result is a pure function of the tree, the [sizer] and the [metrics]: the geometry is verified
 * without Compose running, and the painter draws only the shape it is given. A block whose id is in
 * [collapsed] lays out as its opening bar only, marked with an ellipsis, with no mouth below it.
 *
 * While a drag hovers an accepted [gapTarget], the layout may open [gapHeight] of air at that insertion
 * point, pushing the following siblings down: the list opens up where the block would land.
 */
fun layoutBlocks(
    tree: BlockTree,
    sizer: TextSizer,
    metrics: BlockMetrics = BlockMetrics(),
    collapsed: Set<BlockId> = emptySet(),
    gapTarget: DropTarget? = null,
    gapHeight: Float = 0f,
): BlockLayout {
    val top = tree.root.slots.flatMap { slot -> slot.children }
    if (top.isEmpty()) {
        val emptyIndex = tree.root.slots.indexOfFirst { it.children.isEmpty() }
        val emptySlot = tree.root.slots.getOrNull(emptyIndex)
        val label = emptySlot?.let { slot -> ghostOf(slot)?.label }
        val ghost = label?.let { text ->
            val boolean = emptySlot?.valueKind == ValueKind.BOOLEAN
            val width = maxOf(
                sizer.width(text, BlockTextRole.Hint) + metrics.chipPaddingX * 2 +
                    if (boolean) metrics.hexCut * 2 else 0f,
                metrics.socketMinWidth,
            )
            PlacedGhost(
                label = text,
                rect = Rect(Offset.Zero, Size(width, metrics.chipHeight)),
                boolean = boolean,
                blockId = tree.root.id,
                slotIndex = emptyIndex,
                valueKind = emptySlot?.valueKind ?: ValueKind.UNKNOWN,
            )
        }
        return BlockLayout(emptyList(), ghost?.rect?.right ?: 0f, ghost?.rect?.bottom ?: 0f, ghost)
    }
    var endGap = 0f
    val forms = if (tree.root.label != null) {
        listOf(formOf(tree.root, sizer, metrics, collapsed, gapTarget, gapHeight))
    } else {
        val collected = mutableListOf<Form>()
        tree.root.slots.forEachIndexed { slotIndex, slot ->
            slot.children.forEachIndexed { childIndex, child ->
                collected += formOf(child, sizer, metrics, collapsed, gapTarget, gapHeight).also { form ->
                    if (gapTarget != null && tree.root.id == gapTarget.ownerId &&
                        slotIndex == gapTarget.slotIndex && childIndex == gapTarget.index) {
                        form.gapBefore = gapHeight
                    }
                }
            }
            if (gapTarget != null && tree.root.id == gapTarget.ownerId &&
                slotIndex == gapTarget.slotIndex && gapTarget.index >= slot.children.size) {
                endGap = gapHeight
            }
        }
        collected
    }
    val measured = forms.map { form -> measure(form, metrics) }
    var y = metrics.hatControl * 0.75f
    var right = 0f
    val placed = measured.mapIndexed { index, node ->
        val last = index == measured.lastIndex
        val boolean = node.lead > 0f
        y += node.form.gapBefore
        val block = place(node, 0f, y, metrics, notch = index > 0 && !boolean, tab = !last && !boolean, hat = index == 0 && !boolean)
        y = block.rect.bottom
        right = maxOf(right, block.rect.right)
        block
    }
    val height = placed.last().rect.bottom + endGap
    return BlockLayout(placed, right, height, null)
}

/**
 * The page tree for [blockId] inside [tree]: a synthetic root holding that one block, so the block
 * paints as the single top block under its own hat while every edit still addresses the document tree.
 *
 * Returns `null` when [tree] holds no block with that id.
 */
fun subtreeTree(tree: BlockTree, blockId: BlockId): BlockTree? {
    val block = tree.block(blockId) ?: return null
    val root = BlockNode(
        id = BlockId("page"),
        kind = NodeKind.ROOT,
        category = SlotCategory.OPAQUE,
        anchor = null,
        range = block.range,
        parts = listOf(
            BlockPart.Slot(
                BlockSlot(
                    category = SlotCategory.OPAQUE,
                    children = listOf(block),
                    multiple = true,
                    range = null,
                    valueKind = ValueKind.UNKNOWN,
                ),
            ),
        ),
    )
    return BlockTree(root, tree.version, tree.language)
}

private class TokenSpec(
    val text: String,
    val textRole: BlockTextRole,
    val chip: Boolean,
    val valueKind: ValueKind,
    val blockId: BlockId,
    val fieldIndex: Int,
    val role: String,
    val lead: Float,
    val width: Float,
    val spacing: FieldSpacing,
)

private class GhostSpec(
    val label: String,
    val width: Float,
    val boolean: Boolean,
    val blockId: BlockId,
    val slotIndex: Int,
    val valueKind: ValueKind = ValueKind.UNKNOWN,
)

private class AppendSpec(
    val blockId: BlockId,
    val slotIndex: Int,
    val width: Float,
)

private class Form(
    val block: BlockNode,
    val open: List<TokenSpec>,
    val closing: List<TokenSpec>,
    val mouth: List<Form>,
    val ghost: GhostSpec?,
    val depth: Int = 0,
) {
    var gapBefore: Float = 0f
    var mouthExtra: Float = 0f
    var append: AppendSpec? = null
    val hasMouth: Boolean get() = mouth.isNotEmpty() || closing.isNotEmpty()
}

private fun displayText(field: BlockField): String =
    if (field.editable) field.text else field.text.trim().replace(WHITESPACE, " ").trim()

private val WHITESPACE = Regex("\\s+")

private fun tokenOf(
    field: BlockField,
    owner: ValueKind,
    pointed: Boolean,
    sizer: TextSizer,
    metrics: BlockMetrics,
    blockId: BlockId,
    fieldIndex: Int,
): TokenSpec? {
    val text = displayText(field)
    if (text.isEmpty()) return null
    val role = textRoleOf(field, text)
    val lead = if (pointed && field.editable && owner == ValueKind.BOOLEAN) metrics.hexCut else 0f
    val width = sizer.width(text, role) + if (field.editable) metrics.chipPaddingX * 2 else 0f
    return TokenSpec(text, role, field.editable, owner, blockId, fieldIndex, field.role, lead, width + lead * 2, field.spacing)
}

private fun textRoleOf(field: BlockField, text: String): BlockTextRole = when {
    !field.editable -> if (isKeywordText(text)) BlockTextRole.Keyword else BlockTextRole.Chrome
    field.role == "qualifier" -> BlockTextRole.Qualifier
    field.role == "literal" -> BlockTextRole.Literal
    else -> BlockTextRole.Name
}

private fun isKeywordText(text: String): Boolean =
    text.split(WHITESPACE).any { word -> word.trim('(', ')', '{', '}', ';', ',', ':') in KEYWORDS }

private val KEYWORDS = setOf(
    "else", "catch", "finally", "try", "do", "while", "return", "throw", "val", "var", "is", "as",
    "in", "if", "for", "fun", "class", "object", "interface", "enum", "when", "break", "continue",
    "new", "data", "sealed", "suspend",
)

private fun tokensOf(
    block: BlockNode,
    fields: List<BlockField>,
    sizer: TextSizer,
    metrics: BlockMetrics,
    owners: List<BlockId> = emptyList(),
): List<TokenSpec> = fields.mapIndexedNotNull { position, field ->
    val owner = owners.getOrNull(position)
    val ownerBlock = if (owner != null && owner != block.id) {
        findBlock(block, owner)
    } else {
        block
    }
    val fieldIndex = ownerBlock.fields.indexOf(field).takeIf { it >= 0 } ?: position
    val pointed = ownerBlock.id != block.id && ownerBlock.valueKind == ValueKind.BOOLEAN
    tokenOf(field, ownerBlock.valueKind, pointed, sizer, metrics, ownerBlock.id, fieldIndex)
}

private fun findBlock(root: BlockNode, id: BlockId): BlockNode {
    if (root.id == id) return root
    root.slots.forEach { slot ->
        slot.children.forEach { child ->
            val found = findBlock(child, id)
            if (found.id == id) return found
        }
    }
    return root
}

private fun socketDepthOf(owner: BlockNode, slot: BlockSlot?, child: BlockNode, depth: Int, noMouthYet: Boolean): Int {
    if (slot?.multiple != false || child.isBodyContainer()) return 0
    val reporter = owner.valueKind != ValueKind.UNKNOWN && noMouthYet
    return if (reporter) depth + 1 else 0
}

private fun BlockNode.isBodyContainer(): Boolean {
    val id = kind.id
    return id.endsWith("function_body") || id.endsWith("lambda_literal") ||
        id.endsWith("annotated_lambda") || id.endsWith("statements") ||
        id.endsWith("control_structure_body")
}

private fun formOf(
    block: BlockNode,
    sizer: TextSizer,
    metrics: BlockMetrics,
    collapsed: Set<BlockId> = emptySet(),
    gapTarget: DropTarget? = null,
    gapHeight: Float = 0f,
    depth: Int = 0,
): Form {
    val open = mutableListOf<TokenSpec>()
    val closing = mutableListOf<TokenSpec>()
    val pendingHeader = mutableListOf<TokenSpec>()
    val mouth = mutableListOf<Form>()
    var ghost: GhostSpec? = null
    var append: AppendSpec? = null
    var extraMouth = 0f
    var seenSlot = false
    var stopped = false
    fun collapse() {
        open += TokenSpec(
            text = "…",
            textRole = BlockTextRole.Chrome,
            chip = false,
            valueKind = ValueKind.UNKNOWN,
            blockId = block.id,
            fieldIndex = -1,
            role = "collapsed",
            lead = 0f,
            width = sizer.width("…", BlockTextRole.Chrome),
            spacing = FieldSpacing.Normal,
        )
        append = null
        stopped = true
    }
    val lines = linesOf(block)
    for (index in lines.indices) {
        val line = lines[index]
        if (stopped) continue
        when (line) {
            is BlockLine.Tokens -> {
                val specs = tokensOf(block, line.fields, sizer, metrics, owners = line.owners)
                if (!seenSlot) {
                    open += specs
                } else if (lines.drop(index + 1).any { it is BlockLine.Children }) {
                    pendingHeader += specs
                } else {
                    closing += specs
                }
            }
            is BlockLine.Hole -> {
                if (block.id in collapsed) {
                    collapse()
                    continue
                }
                seenSlot = true
                val ghostKind = block.slots.getOrNull(line.slotIndex)?.valueKind ?: ValueKind.UNKNOWN
                val width = maxOf(
                    sizer.width(line.ghost.label, BlockTextRole.Hint) + metrics.chipPaddingX * 2 +
                        if (line.ghost.boolean) metrics.hexCut * 2 else 0f,
                    metrics.socketMinWidth,
                )
                ghost = GhostSpec(line.ghost.label, width, line.ghost.boolean, block.id, line.slotIndex, ghostKind)
            }
            is BlockLine.Children -> {
                if (block.id in collapsed) {
                    collapse()
                    continue
                }
                seenSlot = true
                val slot = block.slots.getOrNull(line.slotIndex)
                val singular = slot?.multiple == false
                val inline = line.blocks.singleOrNull()?.takeIf { child ->
                    singular && (child.slots.isEmpty() ||
                        (block.category == SlotCategory.DECLARATION && slot?.category == SlotCategory.EXPRESSION &&
                            child.slots.none { inner -> inner.multiple }))
                }
                if (inline != null) {
                    append = null
                    val inlineSpecs = inline.fields.mapIndexed { position, field ->
                        tokenOf(field, inline.valueKind, inline.valueKind == ValueKind.BOOLEAN, sizer, metrics, block.id, position)
                    }.filterNotNull().map { spec ->
                        TokenSpec(spec.text, spec.textRole, spec.chip, spec.valueKind, inline.id, spec.fieldIndex, spec.role, spec.lead, spec.width, spec.spacing)
                    }
                    open += pendingHeader + inlineSpecs
                    pendingHeader.clear()
                } else {
                    val targetHere = gapTarget != null && block.id == gapTarget.ownerId &&
                        line.slotIndex == gapTarget.slotIndex
                    val childForms = line.blocks.mapIndexed { childIndex, child ->
                        formOf(child, sizer, metrics, collapsed, gapTarget, gapHeight, socketDepthOf(block, slot, child, depth, mouth.isEmpty() && closing.isEmpty())).also { form ->
                            if (targetHere && childIndex == gapTarget!!.index) {
                                form.gapBefore = gapHeight
                            }
                        }
                    }.toMutableList()
                    if (pendingHeader.isNotEmpty() && childForms.isNotEmpty()) {
                        val first = childForms.first()
                        childForms[0] = Form(first.block, pendingHeader + first.open, first.closing, first.mouth, first.ghost, first.depth).also { merged ->
                            merged.gapBefore = first.gapBefore
                            merged.mouthExtra = first.mouthExtra
                            merged.append = first.append
                        }
                        pendingHeader.clear()
                    }
                    mouth += childForms
                    if (targetHere && gapTarget!!.index >= line.blocks.size) {
                        extraMouth += gapHeight
                    }
                    append = if (line.blocks.isNotEmpty() && !line.blocks.last().jump && slot?.multiple == true && slot.templates.isNotEmpty()) {
                        AppendSpec(block.id, line.slotIndex, sizer.width("+", BlockTextRole.Hint) + metrics.chipPaddingX * 2)
                    } else {
                        null
                    }
                }
            }
        }
    }
    closing += pendingHeader
    if (block.kind == NodeKind.ROOT && block.label != null) {
        open.add(
            0,
            TokenSpec(
                text = block.label!!,
                textRole = BlockTextRole.Header,
                chip = false,
                valueKind = ValueKind.UNKNOWN,
                blockId = block.id,
                fieldIndex = -1,
                role = "file",
                lead = 0f,
                width = sizer.width(block.label!!, BlockTextRole.Header),
                spacing = FieldSpacing.Normal,
            ),
        )
    }
    val closingLine = if (closing.size == 1 && open.isNotEmpty() && mouth.isEmpty() &&
        closing.single().text.trim().length == 1 && !closing.single().chip
    ) {
        open += closing.single()
        emptyList()
    } else {
        closing
    }
    val form = Form(block, open, closingLine, mouth, ghost, depth)
    form.append = append
    form.mouthExtra = extraMouth
    val reduced = reduce(form)
    if (reduced !== form) {
        reduced.mouthExtra += form.mouthExtra
    }
    return reduced
}

private fun reduce(start: Form): Form {
    var form = start
    while (true) {
        if (form.open.isEmpty() && form.closing.isEmpty() && form.ghost == null && form.mouth.size == 1) {
            val outerAppend = form.append
            form = form.mouth.single()
            if (outerAppend != null) {
                form.append = outerAppend
            }
            continue
        }
        val child = form.mouth.singleOrNull()
        if (child != null && form.open.isNotEmpty() && form.closing.isEmpty() && form.ghost == null &&
            form.block.category == SlotCategory.DECLARATION && (child.hasMouth || child.ghost != null)
        ) {
            form = Form(child.block, form.open + child.open, child.closing, child.mouth, child.ghost, child.depth).also { merged ->
                merged.gapBefore = child.gapBefore
                merged.mouthExtra = child.mouthExtra + form.mouthExtra
                merged.append = child.append ?: form.append
            }
            continue
        }
        return form
    }
}

private class Measured(
    val form: Form,
    val openHeight: Float,
    val closeHeight: Float,
    val mouthHeight: Float,
    val lead: Float,
    val width: Float,
    val body: Float,
)

private fun gapBetween(left: TokenSpec, right: TokenSpec, metrics: BlockMetrics): Float =
    if (left.spacing == FieldSpacing.TightRight || right.spacing == FieldSpacing.TightLeft) {
        metrics.tightGap
    } else {
        metrics.tokenGap
    }

private fun gapAfter(token: TokenSpec, metrics: BlockMetrics): Float =
    if (token.spacing == FieldSpacing.TightRight) metrics.tightGap else metrics.tokenGap

private fun rowWidth(tokens: List<TokenSpec>, metrics: BlockMetrics): Float {
    if (tokens.isEmpty()) return 0f
    val content = tokens.foldIndexed(0f) { index, acc, token ->
        acc + token.width + if (index == 0) 0f else gapBetween(tokens[index - 1], token, metrics)
    }
    return metrics.barPadding * 2 + content
}

private fun measure(form: Form, metrics: BlockMetrics): Measured {
    val openHeight = if (form.open.isEmpty() && form.ghost == null) metrics.minBarHeight else metrics.barHeight
    val closeHeight = if (!form.hasMouth) 0f else metrics.barHeight
    val kids = form.mouth.map { child -> measure(child, metrics) }
    val appendHeight = if (form.append != null && kids.isNotEmpty()) metrics.barHeight else 0f
    val mouthHeight = (if (kids.isEmpty()) {
        form.mouthExtra
    } else {
        kids.fold(form.mouthExtra) { acc, child -> acc + child.body + child.form.gapBefore }
    }) + appendHeight
    val ghostWidth = form.ghost?.let { spec ->
        spec.width + if (form.open.isEmpty()) 0f else gapAfter(form.open.last(), metrics)
    } ?: 0f
    val mouthWidth = if (kids.isEmpty()) {
        0f
    } else {
        metrics.mouthIndent + maxOf(kids.maxOf { it.width }, form.append?.width ?: 0f)
    }
    val boolean = form.block.valueKind == ValueKind.BOOLEAN && !form.hasMouth
    val lead = if (boolean) metrics.hexCut else 0f
    val width = maxOf(
        metrics.minWidth,
        lead * 2 + rowWidth(form.open, metrics) + ghostWidth,
        rowWidth(form.closing, metrics),
        mouthWidth,
    )
    val body = openHeight + mouthHeight + closeHeight
    return Measured(form, openHeight, closeHeight, mouthHeight, lead, width, body)
}

private fun place(
    node: Measured,
    x: Float,
    y: Float,
    metrics: BlockMetrics,
    notch: Boolean,
    tab: Boolean,
    hat: Boolean,
): PlacedBlock {
    val barTop = y + (node.openHeight - metrics.chipHeight) / 2f
    val tokens = placeRow(node.form.open, x + node.lead, barTop, metrics)
    val ghost = node.form.ghost?.let { spec ->
        val origin = x + node.lead
        val start = if (tokens.isEmpty()) origin + metrics.barPadding else tokens.last().rect.right + gapAfter(node.form.open.last(), metrics)
        PlacedGhost(
            label = spec.label,
            rect = Rect(start, barTop, start + spec.width, barTop + metrics.chipHeight),
            boolean = spec.boolean,
            blockId = spec.blockId,
            slotIndex = spec.slotIndex,
            valueKind = spec.valueKind,
        )
    }
    val children = mutableListOf<PlacedBlock>()
    var childY = y + node.openHeight
    node.form.mouth.forEachIndexed { index, child ->
        val last = index == node.form.mouth.lastIndex
        childY += child.gapBefore
        val placed = place(
            measure(child, metrics),
            x + metrics.mouthIndent,
            childY,
            metrics,
            notch = index > 0,
            tab = !last,
            hat = false,
        )
        children += placed
        childY = placed.rect.bottom
    }
    val append = node.form.append?.takeIf { children.isNotEmpty() }?.let { spec ->
        val top = y + node.openHeight + node.mouthHeight - metrics.barHeight +
            (metrics.barHeight - metrics.chipHeight) / 2f
        PlacedAppend(
            rect = Rect(x + metrics.mouthIndent, top, x + metrics.mouthIndent + spec.width, top + metrics.chipHeight),
            blockId = spec.blockId,
            slotIndex = spec.slotIndex,
        )
    }
    val closeTop = y + node.openHeight + node.mouthHeight
    val closingTokens = if (node.closeHeight == 0f) {
        emptyList()
    } else {
        placeRow(node.form.closing, x, closeTop + (node.closeHeight - metrics.chipHeight) / 2f, metrics)
    }
    return PlacedBlock(
        block = node.form.block,
        rect = Rect(x, y, x + node.width, y + node.body),
        openHeight = node.openHeight,
        closeHeight = node.closeHeight,
        tokens = tokens,
        closingTokens = closingTokens,
        children = children,
        ghost = ghost,
        notch = notch,
        tab = tab,
        hat = hat,
        append = append,
        depth = node.form.depth,
    )
}

private fun placeRow(
    tokens: List<TokenSpec>,
    x: Float,
    top: Float,
    metrics: BlockMetrics,
): List<PlacedToken> {
    var cursor = x + metrics.barPadding
    return tokens.mapIndexed { index, token ->
        val rect = Rect(cursor, top, cursor + token.width, top + metrics.chipHeight)
        val next = tokens.getOrNull(index + 1)
        cursor = rect.right + if (next == null) gapAfter(token, metrics) else gapBetween(token, next, metrics)
        PlacedToken(
            text = token.text,
            rect = rect,
            textRole = token.textRole,
            chip = token.chip,
            valueKind = token.valueKind,
            blockId = token.blockId,
            fieldIndex = token.fieldIndex,
            role = token.role,
            lead = token.lead,
        )
    }
}
