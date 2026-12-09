package prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sqrt
import org.jetbrains.compose.ui.tooling.preview.Preview
private enum class ValueKind { BOOLEAN, NUMBER, STRING, OBJECT, ARRAY, TYPE, NULL, UNKNOWN }

private enum class SlotCategory { STATEMENT, EXPRESSION, TYPE, DECLARATION, NAME, MODIFIER, PARAMETER, ARGUMENT, OPAQUE }

private enum class FieldSpacing { Normal, TightRight, TightLeft }

private enum class BlockTextStyle { TOKEN, CHIP, GHOST }

private class BlockId(val value: String)

private class NodeKind(val id: String) {
    companion object {
        val ROOT = NodeKind("root")
        val OBJECT = NodeKind("json.object")
        val ARRAY = NodeKind("json.array")
        val PAIR = NodeKind("json.pair")
        val STRING = NodeKind("json.string")
        val NUMBER = NodeKind("json.number")
        val TRUE = NodeKind("json.true")
        val FALSE = NodeKind("json.false")
        val NULL = NodeKind("json.null")
    }
}

private class TextRange(val start: Int, val end: Int) {
    val length: Int get() = end - start
}

private class BlockField(
    val role: String,
    val text: String,
    val editable: Boolean,
    val range: TextRange?,
    val spacing: FieldSpacing = FieldSpacing.Normal,
)

private class BlockSlot(
    val category: SlotCategory,
    val children: List<BlockNode>,
    val multiple: Boolean,
    val range: TextRange?,
    val valueKind: ValueKind,
    val expects: String? = null,
)

private class BlockPart(val field: BlockField?, val slot: BlockSlot?)

private fun fieldPart(field: BlockField): BlockPart = BlockPart(field, null)

private fun slotPart(slot: BlockSlot): BlockPart = BlockPart(null, slot)

private class BlockNode(
    val id: BlockId,
    val kind: NodeKind,
    val category: SlotCategory,
    val range: TextRange,
    val parts: List<BlockPart>,
    val valueKind: ValueKind = ValueKind.UNKNOWN,
    val isError: Boolean = false,
) {
    val fields: List<BlockField>
    val slots: List<BlockSlot>

    init {
        val foundFields = mutableListOf<BlockField>()
        val foundSlots = mutableListOf<BlockSlot>()
        var index = 0
        while (index < parts.size) {
            val part = parts[index]
            val field = part.field
            val slot = part.slot
            if (field != null) {
                foundFields.add(field)
            }
            if (slot != null) {
                foundSlots.add(slot)
            }
            index += 1
        }
        fields = foundFields
        slots = foundSlots
    }
}

private class BlockTree(val root: BlockNode, val version: Long, val language: String)

private class SlotGhost(val category: SlotCategory, val label: String, val boolean: Boolean)

private enum class LineKind { TOKENS, HOLE, CHILDREN }

private class BlockLine(
    val kind: LineKind,
    val fields: List<BlockField>,
    val slotIndex: Int,
    val ghost: SlotGhost?,
    val blocks: List<BlockNode>,
)

private fun linesOf(block: BlockNode): List<BlockLine> {
    val lines = mutableListOf<BlockLine>()
    val pending = mutableListOf<BlockField>()
    var slotIndex = 0
    var index = 0
    while (index < block.parts.size) {
        val part = block.parts[index]
        val field = part.field
        val slot = part.slot
        if (field != null) {
            pending.add(field)
        } else if (slot != null) {
            if (pending.isNotEmpty()) {
                lines.add(BlockLine(LineKind.TOKENS, pending.toList(), -1, null, emptyList()))
                pending.clear()
            }
            val ghost = ghostOf(slot)
            if (ghost == null) {
                lines.add(BlockLine(LineKind.CHILDREN, emptyList(), slotIndex, null, slot.children))
            } else {
                lines.add(BlockLine(LineKind.HOLE, emptyList(), slotIndex, ghost, emptyList()))
            }
            slotIndex += 1
        }
        index += 1
    }
    if (pending.isNotEmpty()) {
        lines.add(BlockLine(LineKind.TOKENS, pending.toList(), -1, null, emptyList()))
    }
    return lines
}

private fun ghostOf(slot: BlockSlot): SlotGhost? {
    if (slot.children.isNotEmpty()) return null
    val label = slot.expects ?: labelOf(slot.category, slot.valueKind)
    return SlotGhost(slot.category, label, slot.valueKind == ValueKind.BOOLEAN)
}

private fun labelOf(category: SlotCategory, valueKind: ValueKind): String = when (valueKind) {
    ValueKind.OBJECT -> "object"
    ValueKind.ARRAY -> "array"
    ValueKind.STRING -> "text"
    ValueKind.NUMBER -> "number"
    ValueKind.BOOLEAN -> "boolean"
    ValueKind.NULL -> "null"
    ValueKind.TYPE -> "type"
    ValueKind.UNKNOWN -> when (category) {
        SlotCategory.STATEMENT -> "statement"
        SlotCategory.EXPRESSION -> "expression"
        SlotCategory.TYPE -> "type"
        SlotCategory.DECLARATION -> "declaration"
        SlotCategory.NAME -> "name"
        SlotCategory.MODIFIER -> "modifier"
        SlotCategory.PARAMETER -> "parameter"
        SlotCategory.ARGUMENT -> "argument"
        SlotCategory.OPAQUE -> "value"
    }
}
private class BlockMetrics(val grid: Float = 4f) {
    val tokenGap: Float = 2 * grid
    val tightGap: Float = 0f
    val corner: Float = grid
    val notchWidth: Float = 9 * grid
    val notchHeight: Float = 2 * grid
    val notchOffset: Float = 3 * grid
    val mouthIndent: Float = notchOffset + corner
    val minWidth: Float = 2 * grid
    val minBarHeight: Float = 6 * grid
    val barPadding: Float = 4 * grid
    val chipHeight: Float = 8 * grid
    val chipPaddingX: Float = 2 * grid
    val barHeight: Float = chipHeight + 2 * (2 * grid)
    val hexCut: Float = notchHeight
    val hatWidth: Float = 24 * grid
    val hatControl: Float = 5.5f * grid
}

private class BlockCorner(val point: Offset, val radius: Float)

private class PlacedToken(
    val text: String,
    val rect: Rect,
    val style: BlockTextStyle,
    val chip: Boolean,
    val valueKind: ValueKind,
    val blockId: BlockId,
    val fieldIndex: Int,
    val role: String,
    val lead: Float,
)

private class PlacedGhost(
    val label: String,
    val rect: Rect,
    val boolean: Boolean,
    val blockId: BlockId,
    val slotIndex: Int,
)

private class PlacedBlock(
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
) {
    val hasMouth: Boolean get() = children.isNotEmpty() || closeHeight > 0f

    val boolean: Boolean get() = block.valueKind == ValueKind.BOOLEAN && !hasMouth

    val isError: Boolean get() = block.isError
}

private class BlockLayout(
    val blocks: List<PlacedBlock>,
    val width: Float,
    val height: Float,
    val ghost: PlacedGhost?,
)

private class TokenSpec(
    val text: String,
    val style: BlockTextStyle,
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
)

private class Form(
    val block: BlockNode,
    val open: List<TokenSpec>,
    val closing: List<TokenSpec>,
    val mouth: List<Form>,
    val ghost: GhostSpec?,
) {
    val hasMouth: Boolean get() = mouth.isNotEmpty() || closing.isNotEmpty()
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

private class BlockTextSizer(private val measurer: TextMeasurer, private val style: TextStyle) {
    fun width(text: String): Float = measurer.measure(text, style).size.width.toFloat()
}

private fun displayText(field: BlockField): String {
    if (field.editable) return field.text
    return field.text.trim().replace(WHITESPACE, " ").trim()
}

private val WHITESPACE = Regex("\\s+")

private fun tokenOf(
    field: BlockField,
    owner: ValueKind,
    pointed: Boolean,
    sizer: BlockTextSizer,
    metrics: BlockMetrics,
    blockId: BlockId,
    fieldIndex: Int,
): TokenSpec? {
    val text = displayText(field)
    if (text.isEmpty()) return null
    val style = if (field.editable) BlockTextStyle.CHIP else BlockTextStyle.TOKEN
    val lead = if (pointed && field.editable && owner == ValueKind.BOOLEAN) metrics.hexCut else 0f
    val width = sizer.width(text) + if (field.editable) metrics.chipPaddingX * 2 else 0f
    return TokenSpec(text, style, field.editable, owner, blockId, fieldIndex, field.role, lead, width + lead * 2, field.spacing)
}

private fun tokensOf(
    block: BlockNode,
    fields: List<BlockField>,
    sizer: BlockTextSizer,
    metrics: BlockMetrics,
    pointed: Boolean,
): List<TokenSpec> {
    val specs = mutableListOf<TokenSpec>()
    var position = 0
    while (position < fields.size) {
        val field = fields[position]
        var fieldIndex = -1
        var lookup = 0
        while (lookup < block.fields.size) {
            if (block.fields[lookup] === field) {
                fieldIndex = lookup
            }
            lookup += 1
        }
        if (fieldIndex < 0) fieldIndex = position
        val spec = tokenOf(field, block.valueKind, pointed, sizer, metrics, block.id, fieldIndex)
        if (spec != null) specs.add(spec)
        position += 1
    }
    return specs
}

private fun formOf(block: BlockNode, sizer: BlockTextSizer, metrics: BlockMetrics): Form {
    val open = mutableListOf<TokenSpec>()
    val closing = mutableListOf<TokenSpec>()
    val mouth = mutableListOf<Form>()
    var ghost: GhostSpec? = null
    var seenSlot = false
    val lines = linesOf(block)
    var index = 0
    while (index < lines.size) {
        val line = lines[index]
        if (line.kind == LineKind.TOKENS) {
            val specs = tokensOf(block, line.fields, sizer, metrics, false)
            if (seenSlot) {
                closing.addAll(specs)
            } else {
                open.addAll(specs)
            }
        } else if (line.kind == LineKind.HOLE) {
            seenSlot = true
            val hole = line.ghost
            if (hole != null) {
                val width = sizer.width(hole.label) + metrics.chipPaddingX * 2 +
                    if (hole.boolean) metrics.hexCut * 2 else 0f
                ghost = GhostSpec(hole.label, width, hole.boolean, block.id, line.slotIndex)
            }
        } else {
            seenSlot = true
            var singular = false
            val slot = if (line.slotIndex >= 0 && line.slotIndex < block.slots.size) block.slots[line.slotIndex] else null
            if (slot != null && !slot.multiple) singular = true
            val inline = if (line.blocks.size == 1) line.blocks[0] else null
            if (inline != null && singular && inline.slots.isEmpty()) {
                open.addAll(tokensOf(inline, inline.fields, sizer, metrics, inline.valueKind == ValueKind.BOOLEAN))
            } else {
                var child = 0
                while (child < line.blocks.size) {
                    mouth.add(formOf(line.blocks[child], sizer, metrics))
                    child += 1
                }
            }
        }
        index += 1
    }
    return reduce(Form(block, open, closing, mouth, ghost))
}

private fun reduce(start: Form): Form {
    var form = start
    while (true) {
        if (form.open.isEmpty() && form.closing.isEmpty() && form.ghost == null && form.mouth.size == 1) {
            form = form.mouth[0]
            continue
        }
        val child = if (form.mouth.size == 1) form.mouth[0] else null
        if (child != null && form.open.isNotEmpty() && form.closing.isEmpty() && form.ghost == null &&
            form.block.category == SlotCategory.DECLARATION && (child.hasMouth || child.ghost != null)
        ) {
            val merged = mutableListOf<TokenSpec>()
            merged.addAll(form.open)
            merged.addAll(child.open)
            form = Form(child.block, merged, child.closing, child.mouth, child.ghost)
            continue
        }
        return form
    }
}

private fun gapBetween(left: TokenSpec, right: TokenSpec, metrics: BlockMetrics): Float {
    if (left.spacing == FieldSpacing.TightRight || right.spacing == FieldSpacing.TightLeft) {
        return metrics.tightGap
    }
    return metrics.tokenGap
}

private fun gapAfter(token: TokenSpec, metrics: BlockMetrics): Float {
    if (token.spacing == FieldSpacing.TightRight) return metrics.tightGap
    return metrics.tokenGap
}

private fun rowWidth(tokens: List<TokenSpec>, metrics: BlockMetrics): Float {
    if (tokens.isEmpty()) return 0f
    var content = 0f
    var index = 0
    while (index < tokens.size) {
        content += tokens[index].width
        if (index > 0) content += gapBetween(tokens[index - 1], tokens[index], metrics)
        index += 1
    }
    return metrics.barPadding * 2 + content
}

private fun measure(form: Form, metrics: BlockMetrics): Measured {
    val openHeight = if (form.open.isEmpty() && form.ghost == null) metrics.minBarHeight else metrics.barHeight
    val closeHeight = if (!form.hasMouth) 0f else metrics.barHeight
    val kids = mutableListOf<Measured>()
    var index = 0
    while (index < form.mouth.size) {
        kids.add(measure(form.mouth[index], metrics))
        index += 1
    }
    var mouthHeight = 0f
    var widest = 0f
    index = 0
    while (index < kids.size) {
        mouthHeight += kids[index].body
        if (kids[index].width > widest) widest = kids[index].width
        index += 1
    }
    var ghostWidth = 0f
    val spec = form.ghost
    if (spec != null) {
        ghostWidth = spec.width
        if (form.open.isNotEmpty()) ghostWidth += gapAfter(form.open[form.open.size - 1], metrics)
    }
    val mouthWidth = if (kids.isEmpty()) 0f else metrics.mouthIndent + widest
    val boolean = form.block.valueKind == ValueKind.BOOLEAN && !form.hasMouth
    val lead = if (boolean) metrics.hexCut else 0f
    val width = maxOf(
        metrics.minWidth,
        maxOf(lead * 2 + rowWidth(form.open, metrics) + ghostWidth, rowWidth(form.closing, metrics)),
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
    var ghost: PlacedGhost? = null
    val spec = node.form.ghost
    if (spec != null) {
        val origin = x + node.lead
        var start = origin + metrics.barPadding
        if (tokens.isNotEmpty()) {
            start = tokens[tokens.size - 1].rect.right + gapAfter(node.form.open[node.form.open.size - 1], metrics)
        }
        ghost = PlacedGhost(spec.label, Rect(start, barTop, start + spec.width, barTop + metrics.chipHeight), spec.boolean, spec.blockId, spec.slotIndex)
    }
    val children = mutableListOf<PlacedBlock>()
    var childY = y + node.openHeight
    var index = 0
    while (index < node.form.mouth.size) {
        val child = node.form.mouth[index]
        val last = index == node.form.mouth.size - 1
        val placed = place(measure(child, metrics), x + metrics.mouthIndent, childY, metrics, index > 0, !last, false)
        children.add(placed)
        childY = placed.rect.bottom
        index += 1
    }
    val closeTop = y + node.openHeight + node.mouthHeight
    var closingTokens: List<PlacedToken> = emptyList()
    if (node.closeHeight != 0f) {
        closingTokens = placeRow(node.form.closing, x, closeTop + (node.closeHeight - metrics.chipHeight) / 2f, metrics)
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
    )
}

private fun placeRow(tokens: List<TokenSpec>, x: Float, top: Float, metrics: BlockMetrics): List<PlacedToken> {
    var cursor = x + metrics.barPadding
    val placed = mutableListOf<PlacedToken>()
    var index = 0
    while (index < tokens.size) {
        val token = tokens[index]
        val rect = Rect(cursor, top, cursor + token.width, top + metrics.chipHeight)
        cursor = rect.right + if (index + 1 < tokens.size) gapBetween(token, tokens[index + 1], metrics) else gapAfter(token, metrics)
        placed.add(PlacedToken(token.text, rect, token.style, token.chip, token.valueKind, token.blockId, token.fieldIndex, token.role, token.lead))
        index += 1
    }
    return placed
}

private fun layoutBlocks(tree: BlockTree, sizer: BlockTextSizer, metrics: BlockMetrics): BlockLayout {
    val top = mutableListOf<BlockNode>()
    var slotIndex = 0
    while (slotIndex < tree.root.slots.size) {
        val slot = tree.root.slots[slotIndex]
        top.addAll(slot.children)
        slotIndex += 1
    }
    if (top.isEmpty()) {
        var emptyIndex = -1
        var search = 0
        while (search < tree.root.slots.size) {
            if (emptyIndex < 0 && tree.root.slots[search].children.isEmpty()) emptyIndex = search
            search += 1
        }
        val emptySlot = if (emptyIndex >= 0) tree.root.slots[emptyIndex] else null
        var ghost: PlacedGhost? = null
        if (emptySlot != null) {
            val hole = ghostOf(emptySlot)
            if (hole != null) {
                val width = sizer.width(hole.label) + metrics.chipPaddingX * 2 + if (hole.boolean) metrics.hexCut * 2 else 0f
                ghost = PlacedGhost(hole.label, Rect(Offset.Zero, Size(width, metrics.chipHeight)), hole.boolean, tree.root.id, emptyIndex)
            }
        }
        return BlockLayout(emptyList(), if (ghost == null) 0f else ghost.rect.right, if (ghost == null) 0f else ghost.rect.bottom, ghost)
    }
    val measured = mutableListOf<Measured>()
    var index = 0
    while (index < top.size) {
        measured.add(measure(formOf(top[index], sizer, metrics), metrics))
        index += 1
    }
    var y = metrics.hatControl * 0.75f
    var right = 0f
    val placed = mutableListOf<PlacedBlock>()
    index = 0
    while (index < measured.size) {
        val node = measured[index]
        val last = index == measured.size - 1
        val boolean = node.lead > 0f
        val block = place(node, 0f, y, metrics, index > 0 && !boolean, !last && !boolean, index == 0 && !boolean)
        placed.add(block)
        y = block.rect.bottom
        if (block.rect.right > right) right = block.rect.right
        index += 1
    }
    return BlockLayout(placed, right, placed[placed.size - 1].rect.bottom, null)
}

private fun outlineOf(block: PlacedBlock, metrics: BlockMetrics): List<BlockCorner> {
    val x = block.rect.left
    val y = block.rect.top
    val right = block.rect.right
    val bottom = block.rect.bottom
    val radius = metrics.corner
    val notchLeft = x + metrics.notchOffset
    val notchRight = notchLeft + metrics.notchWidth
    val depth = metrics.notchHeight
    val mouthLeft = x + metrics.mouthIndent
    val openBottom = y + block.openHeight
    val mouthFloor = bottom - block.closeHeight
    val corners = mutableListOf<BlockCorner>()

    if (block.boolean) {
        val cut = metrics.hexCut
        val middle = (y + bottom) / 2f
        corners.add(BlockCorner(Offset(x + cut, y), radius))
        corners.add(BlockCorner(Offset(right - cut, y), radius))
        corners.add(BlockCorner(Offset(right, middle), 0f))
        corners.add(BlockCorner(Offset(right - cut, bottom), radius))
        corners.add(BlockCorner(Offset(x + cut, bottom), radius))
        corners.add(BlockCorner(Offset(x, middle), 0f))
        return corners
    }

    corners.add(BlockCorner(Offset(x, y), radius))
    if (block.notch) {
        corners.add(BlockCorner(Offset(notchLeft, y), 0f))
        corners.add(BlockCorner(Offset(notchLeft, y + depth), radius))
        corners.add(BlockCorner(Offset(notchRight, y + depth), radius))
        corners.add(BlockCorner(Offset(notchRight, y), 0f))
    }
    corners.add(BlockCorner(Offset(right, y), radius))
    if (block.hasMouth) {
        corners.add(BlockCorner(Offset(right, openBottom), radius))
        corners.add(BlockCorner(Offset(mouthLeft, openBottom), radius))
        corners.add(BlockCorner(Offset(mouthLeft, mouthFloor), radius))
        corners.add(BlockCorner(Offset(right, mouthFloor), radius))
    }
    corners.add(BlockCorner(Offset(right, bottom), radius))
    if (block.tab) {
        corners.add(BlockCorner(Offset(notchRight, bottom), 0f))
        corners.add(BlockCorner(Offset(notchRight, bottom + depth), radius))
        corners.add(BlockCorner(Offset(notchLeft, bottom + depth), radius))
        corners.add(BlockCorner(Offset(notchLeft, bottom), 0f))
    }
    corners.add(BlockCorner(Offset(x, bottom), radius))
    return corners
}
private val DeclarationBlock = Color(0xFFC2185B)
private val ObjectBlock = Color(0xFF2F6CA8)
private val ArrayBlock = Color(0xFF2E9D8E)
private val BooleanBlock = Color(0xFFC87F1E)
private val OtherBlock = Color(0xFF4A4A4A)
private val OnBlockText = Color(0xFFFFFFFF)
private val GhostBorder = Color(0xFF9E9E9E)
private val GhostText = Color(0xFF6E6E6E)
private val ErrorBlock = Color(0xFFB3261E)

private fun blockFill(category: SlotCategory, valueKind: ValueKind, isError: Boolean): Color {
    if (isError) return ErrorBlock
    if (valueKind == ValueKind.OBJECT) return ObjectBlock
    if (valueKind == ValueKind.ARRAY) return ArrayBlock
    if (valueKind == ValueKind.BOOLEAN) return BooleanBlock
    if (category == SlotCategory.DECLARATION) return DeclarationBlock
    if (category == SlotCategory.EXPRESSION) return ObjectBlock
    if (category == SlotCategory.STATEMENT) return ArrayBlock
    return OtherBlock
}

private fun strokeOf(fill: Color): Color = lerp(fill, Color.Black, 0.25f)

private fun chipOf(fill: Color): Color = lerp(fill, Color.White, 0.18f)

private fun Offset.stepTowards(target: Offset, distance: Float): Offset {
    val dx = target.x - x
    val dy = target.y - y
    val length = sqrt(dx * dx + dy * dy)
    if (length == 0f) return this
    return Offset(x + dx / length * distance, y + dy / length * distance)
}

private fun silhouetteOf(block: PlacedBlock, metrics: BlockMetrics): Path {
    val corners = outlineOf(block, metrics)
    val path = Path()
    val count = corners.size
    fun before(index: Int): Offset {
        val corner = corners[index]
        if (corner.radius == 0f) return corner.point
        return corner.point.stepTowards(corners[(index + count - 1) % count].point, corner.radius)
    }
    fun after(index: Int): Offset {
        val corner = corners[index]
        if (corner.radius == 0f) return corner.point
        return corner.point.stepTowards(corners[(index + 1) % count].point, corner.radius)
    }
    val start = before(0)
    path.moveTo(start.x, start.y)
    var index = 0
    while (index < corners.size) {
        val corner = corners[index]
        val isHatTop = block.hat && index == 1
        if (isHatTop) {
            val from = after(0)
            val to = before(1)
            val raised = corners[0].point.y - metrics.hatControl
            val span = (to.x - from.x) * 0.25f
            path.cubicTo(from.x + span, raised, to.x - span, raised, to.x, to.y)
        } else {
            val entry = before(index)
            path.lineTo(entry.x, entry.y)
            if (corner.radius > 0f) {
                val exit = after(index)
                path.quadraticBezierTo(corner.point.x, corner.point.y, exit.x, exit.y)
            }
        }
        index += 1
    }
    path.close()
    return path
}

private fun hexagonOf(rect: Rect, metrics: BlockMetrics): Path {
    val cut = metrics.hexCut
    val middle = rect.center.y
    val path = Path()
    path.moveTo(rect.left + cut, rect.top)
    path.lineTo(rect.right - cut, rect.top)
    path.lineTo(rect.right, middle)
    path.lineTo(rect.right - cut, rect.bottom)
    path.lineTo(rect.left + cut, rect.bottom)
    path.lineTo(rect.left, middle)
    path.close()
    return path
}

private fun DrawScope.paintToken(
    token: PlacedToken,
    fill: Color,
    pointedChip: Boolean,
    measurer: TextMeasurer,
    textStyle: TextStyle,
    metrics: BlockMetrics,
) {
    val radius = CornerRadius(metrics.corner, metrics.corner)
    if (token.chip) {
        if (pointedChip && token.lead > 0f) {
            drawPath(hexagonOf(token.rect, metrics), chipOf(fill))
        } else {
            drawRoundRect(chipOf(fill), topLeft = token.rect.topLeft, size = token.rect.size, cornerRadius = radius)
        }
    }
    val inset = if (token.chip) metrics.chipPaddingX else 0f
    val measured = measurer.measure(token.text, textStyle)
    drawText(
        textMeasurer = measurer,
        text = token.text,
        topLeft = Offset(
            x = token.rect.left + inset + token.lead,
            y = token.rect.top + (token.rect.height - measured.size.height) / 2f,
        ),
        style = textStyle,
    )
}

private fun DrawScope.paintGhost(
    ghost: PlacedGhost,
    measurer: TextMeasurer,
    textStyle: TextStyle,
    metrics: BlockMetrics,
) {
    val stroke = Stroke(width = metrics.grid / 2f)
    if (ghost.boolean) {
        drawPath(hexagonOf(ghost.rect, metrics), GhostBorder, style = stroke)
    } else {
        drawRoundRect(
            color = GhostBorder,
            topLeft = ghost.rect.topLeft,
            size = ghost.rect.size,
            cornerRadius = CornerRadius(metrics.corner, metrics.corner),
            style = stroke,
        )
    }
    val measured = measurer.measure(ghost.label, textStyle)
    drawText(
        textMeasurer = measurer,
        text = ghost.label,
        topLeft = Offset(
            x = ghost.rect.left + metrics.chipPaddingX,
            y = ghost.rect.top + (ghost.rect.height - measured.size.height) / 2f,
        ),
        style = textStyle.copy(color = GhostText),
    )
}

private fun DrawScope.paintBlock(
    block: PlacedBlock,
    measurer: TextMeasurer,
    textStyle: TextStyle,
    metrics: BlockMetrics,
) {
    val fill = blockFill(block.block.category, block.block.valueKind, block.isError)
    val silhouette = silhouetteOf(block, metrics)
    drawPath(silhouette, fill)
    drawPath(silhouette, strokeOf(fill), style = Stroke(width = metrics.grid / 4f))
    val pointedChip = !block.boolean
    var index = 0
    while (index < block.tokens.size) {
        paintToken(block.tokens[index], fill, pointedChip, measurer, textStyle, metrics)
        index += 1
    }
    index = 0
    while (index < block.closingTokens.size) {
        paintToken(block.closingTokens[index], fill, pointedChip, measurer, textStyle, metrics)
        index += 1
    }
    val ghost = block.ghost
    if (ghost != null) {
        paintGhost(ghost, measurer, textStyle, metrics)
    }
    index = 0
    while (index < block.children.size) {
        paintBlock(block.children[index], measurer, textStyle, metrics)
        index += 1
    }
}

@Composable
private fun BlockSurface(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val grid = with(density) { 4.dp.toPx() }
    val metrics = remember(grid) { BlockMetrics(grid) }
    val textStyle = remember(grid) {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = with(density) { (grid * 3).toSp() },
            color = OnBlockText,
        )
    }
    val sizer = remember(measurer, textStyle) { BlockTextSizer(measurer, textStyle) }
    val layout = remember(sizer, metrics) { layoutBlocks(sampleTree(), sizer, metrics) }
    val width = with(density) { layout.width.toDp() }
    val height = with(density) { layout.height.toDp() }
    Box(modifier) {
        Canvas(modifier = Modifier.size(width, height)) {
            var index = 0
            while (index < layout.blocks.size) {
                paintBlock(layout.blocks[index], measurer, textStyle, metrics)
                index += 1
            }
            val ghost = layout.ghost
            if (ghost != null) {
                paintGhost(ghost, measurer, textStyle, metrics)
            }
        }
    }
}
private fun chrome(role: String, text: String, spacing: FieldSpacing = FieldSpacing.Normal): BlockField =
    BlockField(role, text, false, null, spacing)

private fun chip(role: String, text: String): BlockField = BlockField(role, text, true, null)

private fun jsonNode(
    id: String,
    kind: NodeKind,
    category: SlotCategory,
    valueKind: ValueKind,
    parts: List<BlockPart>,
): BlockNode = BlockNode(BlockId(id), kind, category, TextRange(0, 0), parts, valueKind)

private fun quotedNode(id: String, text: String): BlockNode = jsonNode(
    id,
    NodeKind.STRING,
    SlotCategory.EXPRESSION,
    ValueKind.STRING,
    listOf(
        fieldPart(chrome("openQuote", "\"", FieldSpacing.TightRight)),
        fieldPart(chip("value", text)),
        fieldPart(chrome("closeQuote", "\"", FieldSpacing.TightLeft)),
    ),
)

private fun literalNode(id: String, text: String, kind: NodeKind, valueKind: ValueKind): BlockNode = jsonNode(
    id,
    kind,
    SlotCategory.EXPRESSION,
    valueKind,
    listOf(fieldPart(chip("literal", text))),
)

private fun pairNode(id: String, key: String, value: BlockNode, valueKind: ValueKind): BlockNode = jsonNode(
    id,
    NodeKind.PAIR,
    SlotCategory.DECLARATION,
    ValueKind.UNKNOWN,
    listOf(
        fieldPart(chrome("openQuote", "\"", FieldSpacing.TightRight)),
        fieldPart(chip("key", key)),
        fieldPart(chrome("closeQuote", "\"", FieldSpacing.TightLeft)),
        fieldPart(chrome("separator", ":", FieldSpacing.TightLeft)),
        slotPart(BlockSlot(SlotCategory.EXPRESSION, listOf(value), false, null, valueKind)),
    ),
)

private fun objectNode(id: String, children: List<BlockNode>): BlockNode = jsonNode(
    id,
    NodeKind.OBJECT,
    SlotCategory.DECLARATION,
    ValueKind.OBJECT,
    listOf(
        fieldPart(chrome("open", "{")),
        slotPart(BlockSlot(SlotCategory.DECLARATION, children, true, null, ValueKind.UNKNOWN)),
        fieldPart(chrome("close", "}")),
    ),
)

private fun arrayNode(id: String, children: List<BlockNode>): BlockNode = jsonNode(
    id,
    NodeKind.ARRAY,
    SlotCategory.EXPRESSION,
    ValueKind.ARRAY,
    listOf(
        fieldPart(chrome("open", "[")),
        slotPart(BlockSlot(SlotCategory.EXPRESSION, children, true, null, ValueKind.UNKNOWN)),
        fieldPart(chrome("close", "]")),
    ),
)

private fun sampleTree(): BlockTree {
    val greeting = quotedNode("s1", "greeting")
    val path = pairNode("p1", "path", greeting, ValueKind.STRING)
    val cached = pairNode("p2", "cached", literalNode("n1", "true", NodeKind.TRUE, ValueKind.BOOLEAN), ValueKind.BOOLEAN)
    val status = pairNode("p4", "status", literalNode("n2", "200", NodeKind.NUMBER, ValueKind.NUMBER), ValueKind.NUMBER)
    val itemsMember = pairNode(
        "p6",
        "items",
        arrayNode(
            "a1",
            listOf(
                literalNode("n3", "1", NodeKind.NUMBER, ValueKind.NUMBER),
                literalNode("n4", "2", NodeKind.NUMBER, ValueKind.NUMBER),
            ),
        ),
        ValueKind.ARRAY,
    )
    val body = pairNode("p5", "body", objectNode("o3", listOf(itemsMember)), ValueKind.OBJECT)
    val handler = pairNode("p3", "handler", objectNode("o2", listOf(status, body)), ValueKind.OBJECT)
    val outer = objectNode("o1", listOf(path, cached, handler))
    val root = jsonNode(
        "root",
        NodeKind.ROOT,
        SlotCategory.OPAQUE,
        ValueKind.UNKNOWN,
        listOf(
            fieldPart(chrome("open", "")),
            slotPart(BlockSlot(SlotCategory.OPAQUE, listOf(outer), true, null, ValueKind.UNKNOWN)),
        ),
    )
    return BlockTree(root, 1L, "json")
}
private val ShellScheme = lightColorScheme(
    primary = Color(0xFF006A70),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9CF1F7),
    onPrimaryContainer = Color(0xFF002022),
    secondary = Color(0xFF4A6365),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8EA),
    onSecondaryContainer = Color(0xFF051F21),
    tertiary = Color(0xFF4F6079),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6FAFA),
    onBackground = Color(0xFF161D1E),
    surface = Color(0xFFFBFDFD),
    onSurface = Color(0xFF161D1E),
    surfaceVariant = Color(0xFFE3EBEB),
    onSurfaceVariant = Color(0xFF46504F),
    outline = Color(0xFF6F7978),
    outlineVariant = Color(0xFFD2DEDE),
    error = Color(0xFFBA1A1A),
)

private val PaperSurface = Color(0xFFFBFDFD)
private val ChromeSurface = Color(0xFFF2F7F7)
private val OutlineSurface = Color(0xFFEEF4F4)
private val CodeSurface = Color(0xFFFCFEFE)
private val HairlineColor = Color(0xFFDCE5E5)
private val MutedInk = Color(0xFF687473)
private val StrongInk = Color(0xFF1B2423)
private val SelectionTint = Color(0xFFD6EDEF)

private enum class ShellMode { Blocks, Code, Split }

@Composable
private fun desktopShell(mode: ShellMode, titleBar: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ShellScheme) {
        Surface(color = ShellScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                titleBar()
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HairlineColor))
                Box(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Sidebar(showInsert = mode != ShellMode.Code)
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(HairlineColor))
                        Box(modifier = Modifier.weight(1f)) {
                            when (mode) {
                                ShellMode.Blocks -> BlocksPane()
                                ShellMode.Code -> CodePane()
                                ShellMode.Split -> SplitPane()
                            }
                            ModeSwitch(mode, Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp))
                        }
                    }
                }
                DesktopStatusBar(mode)
            }
        }
    }
}

@Composable
private fun Sidebar(showInsert: Boolean) {
    Column(modifier = Modifier.width(244.dp).fillMaxHeight().background(OutlineSurface)) {
        if (showInsert) {
            InsertTray()
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HairlineColor))
        }
        OutlinePane(Modifier.weight(1f))
    }
}

@Composable
private fun InsertTray() {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("INSERT", color = MutedInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("7 blocks", color = MutedInk, fontSize = 10.sp)
        }
        Spacer(Modifier.height(5.dp))
        Text("Drag a block into any slot", color = MutedInk, fontSize = 10.sp)
        Spacer(Modifier.height(10.dp))
        PaletteChip(DeclarationBlock, "\"key\": value", Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            PaletteChip(ObjectBlock, "{ }", Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            PaletteChip(ArrayBlock, "[ ]", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            PaletteChip(ObjectBlock, "\"text\"", Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            PaletteChip(ObjectBlock, "123", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            PaletteChip(BooleanBlock, "true", Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            PaletteChip(ObjectBlock, "null", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun PaletteChip(fill: Color, label: String, modifier: Modifier = Modifier, height: Dp = 28.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(7.dp))
            .background(fill)
            .border(1.dp, strokeOf(fill), RoundedCornerShape(7.dp)),
    ) {
        Text(
            label,
            color = OnBlockText,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun OutlinePane(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("OUTLINE", color = MutedInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("15 blocks", color = MutedInk, fontSize = 10.sp)
        }
        Spacer(Modifier.height(8.dp))
        OutlineRow(0, DeclarationBlock, "path", "\"/greeting\"", false)
        OutlineRow(0, DeclarationBlock, "cached", "true", false)
        OutlineRow(0, DeclarationBlock, "handler", "{ 2 }", true)
        OutlineRow(1, DeclarationBlock, "status", "200", false)
        OutlineRow(1, DeclarationBlock, "body", "{ 1 }", false)
        OutlineRow(2, DeclarationBlock, "items", "[ 2 ]", false)
        OutlineRow(3, ObjectBlock, "1", "number", false)
        OutlineRow(3, ObjectBlock, "2", "number", false)
    }
}

@Composable
private fun OutlineRow(depth: Int, tint: Color, label: String, detail: String, selected: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) SelectionTint else Color.Transparent)
            .padding(start = 4.dp, end = 6.dp),
    ) {
        var level = 0
        while (level < depth) {
            OutlineGuide()
            level += 1
        }
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(tint))
        Spacer(Modifier.width(9.dp))
        Text(
            label,
            color = StrongInk,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
        )
        Text(detail, color = MutedInk, fontSize = 10.sp)
    }
}

@Composable
private fun OutlineGuide() {
    Canvas(Modifier.size(12.dp, 28.dp)) {
        drawLine(HairlineColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1f)
    }
}

@Composable
private fun BlocksPane() {
    Box(modifier = Modifier.fillMaxSize().background(PaperSurface)) {
        Box(modifier = Modifier.padding(start = 44.dp, top = 36.dp)) {
            BlockSurface()
        }
    }
}

@Composable
private fun SplitPane() {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(PaperSurface)) {
            Box(modifier = Modifier.padding(start = 32.dp, top = 30.dp)) {
                BlockSurface()
            }
        }
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(HairlineColor))
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            CodePane()
        }
    }
}

@Composable
private fun ModeSwitch(mode: ShellMode, modifier: Modifier = Modifier) {
    Surface(
        color = ShellScheme.surface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp,
        modifier = modifier.border(1.dp, HairlineColor, RoundedCornerShape(24.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
        ) {
            ModeButton(mode == ShellMode.Blocks) { BlocksGlyph(it) }
            Spacer(Modifier.width(2.dp))
            ModeButton(mode == ShellMode.Code) { CodeGlyph(it) }
            Spacer(Modifier.width(2.dp))
            ModeButton(mode == ShellMode.Split) { SplitGlyph(it) }
        }
    }
}

@Composable
private fun ModeButton(selected: Boolean, content: @Composable (Color) -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp, 32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) ShellScheme.primaryContainer else Color.Transparent),
    ) {
        content(if (selected) ShellScheme.onPrimaryContainer else MutedInk)
    }
}

@Composable
private fun BlocksGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val cell = size.width / 2.6f
        val gap = (size.width - cell * 2) / 3f
        var row = 0
        while (row < 2) {
            var column = 0
            while (column < 2) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(gap + column * (cell + gap), gap + row * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(1.6f, 1.6f),
                    style = Stroke(width = 1.5f),
                )
                column += 1
            }
            row += 1
        }
    }
}

@Composable
private fun CodeGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val u = size.minDimension / 24f
        drawLine(tint, Offset(9f * u, 7f * u), Offset(4f * u, 12f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(4f * u, 12f * u), Offset(9f * u, 17f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(15f * u, 7f * u), Offset(20f * u, 12f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(20f * u, 12f * u), Offset(15f * u, 17f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
    }
}

@Composable
private fun SplitGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        drawRoundRect(
            color = tint,
            topLeft = Offset(1.5f, 3f),
            size = Size(size.width - 3f, size.height - 6f),
            cornerRadius = CornerRadius(2.4f, 2.4f),
            style = Stroke(width = 1.6f),
        )
        drawLine(tint, Offset(size.width / 2f, 3f), Offset(size.width / 2f, size.height - 3f), strokeWidth = 1.6f)
    }
}

@Composable
private fun FolderOpenGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val u = size.minDimension / 24f
        val path = Path()
        path.moveTo(3f * u, 7f * u)
        path.lineTo(10f * u, 7f * u)
        path.lineTo(12f * u, 9f * u)
        path.lineTo(21f * u, 9f * u)
        path.lineTo(21f * u, 19f * u)
        path.lineTo(3f * u, 19f * u)
        path.close()
        drawPath(path, tint, style = Stroke(width = 1.6f * u))
        drawLine(tint, Offset(3f * u, 11f * u), Offset(21f * u, 11f * u), strokeWidth = 1.4f * u)
    }
}

@Composable
private fun SaveGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val u = size.minDimension / 24f
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * u, 3f * u),
            size = Size(16f * u, 18f * u),
            cornerRadius = CornerRadius(2f * u, 2f * u),
            style = Stroke(width = 1.6f * u),
        )
        drawRect(tint, topLeft = Offset(8f * u, 3f * u), size = Size(8f * u, 6f * u), style = Stroke(width = 1.4f * u))
        drawRect(tint, topLeft = Offset(8f * u, 13f * u), size = Size(8f * u, 8f * u), style = Stroke(width = 1.4f * u))
    }
}

@Composable
private fun DesktopStatusBar(mode: ShellMode) {
    Column(modifier = Modifier.fillMaxWidth().background(ChromeSurface)) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HairlineColor))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 14.dp),
        ) {
            Text("document.json", color = MutedInk, fontSize = 11.sp)
            Text(" · JSON · UTF-8", color = MutedInk, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(
                when (mode) {
                    ShellMode.Blocks -> "15 blocks · 10 lines"
                    ShellMode.Code -> "Ln 1, Col 1 · 10 lines"
                    ShellMode.Split -> "Ln 1, Col 1 · Blocks + Code"
                },
                color = MutedInk,
                fontSize = 11.sp,
            )
        }
    }
}
private enum class AndroidMode { Blocks, Code }

@Composable
private fun AndroidShell(mode: AndroidMode, insert: Boolean = false) {
    MaterialTheme(colorScheme = ShellScheme) {
        Surface(color = ShellScheme.background, modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    AndroidStatusBar()
                    AndroidTopBar()
                    Box(modifier = Modifier.weight(1f)) {
                        when (mode) {
                            AndroidMode.Blocks -> AndroidBlocksPane()
                            AndroidMode.Code -> CodePane()
                        }
                        AndroidModeSwitch(mode, Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))
                        if (mode == AndroidMode.Blocks) {
                            InsertFab(Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 14.dp))
                        }
                    }
                    AndroidGestureBar()
                }
                if (insert) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
                    AndroidInsertSheet(Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
}

@Composable
private fun InsertFab(modifier: Modifier = Modifier) {
    Surface(
        color = ShellScheme.primaryContainer,
        shape = CircleShape,
        shadowElevation = 6.dp,
        modifier = modifier.size(52.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(18.dp)) {
                drawLine(
                    ShellScheme.onPrimaryContainer,
                    Offset(size.width / 2f, 1f),
                    Offset(size.width / 2f, size.height - 1f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    ShellScheme.onPrimaryContainer,
                    Offset(1f, size.height / 2f),
                    Offset(size.width - 1f, size.height / 2f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun AndroidInsertSheet(modifier: Modifier = Modifier) {
    Surface(
        color = ShellScheme.surface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        shadowElevation = 16.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(HairlineColor)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))
            Text("Insert block", color = StrongInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text("Tap to insert at the cursor, or drag onto a slot", color = MutedInk, fontSize = 11.sp)
            Spacer(Modifier.height(14.dp))
            PaletteChip(DeclarationBlock, "\"key\": value", Modifier.fillMaxWidth(), height = 34.dp)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                PaletteChip(ObjectBlock, "{ }", Modifier.weight(1f), height = 34.dp)
                Spacer(Modifier.width(8.dp))
                PaletteChip(ArrayBlock, "[ ]", Modifier.weight(1f), height = 34.dp)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                PaletteChip(ObjectBlock, "\"text\"", Modifier.weight(1f), height = 34.dp)
                Spacer(Modifier.width(8.dp))
                PaletteChip(ObjectBlock, "123", Modifier.weight(1f), height = 34.dp)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                PaletteChip(BooleanBlock, "true", Modifier.weight(1f), height = 34.dp)
                Spacer(Modifier.width(8.dp))
                PaletteChip(ObjectBlock, "null", Modifier.weight(1f), height = 34.dp)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AndroidStatusBar() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(30.dp).background(ShellScheme.surface).padding(horizontal = 18.dp),
    ) {
        Text("9:41", color = StrongInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        SignalGlyph()
        Spacer(Modifier.width(6.dp))
        WifiGlyph()
        Spacer(Modifier.width(6.dp))
        BatteryGlyph()
    }
}

@Composable
private fun SignalGlyph() {
    Canvas(Modifier.size(width = 15.dp, height = 11.dp)) {
        var index = 0
        while (index < 4) {
            val barWidth = size.width / 7f
            val barHeight = size.height * (0.35f + index * 0.2f)
            drawRoundRect(
                color = StrongInk,
                topLeft = Offset(index * (barWidth + barWidth * 0.5f), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(0.8f, 0.8f),
            )
            index += 1
        }
    }
}

@Composable
private fun WifiGlyph() {
    Canvas(Modifier.size(width = 14.dp, height = 11.dp)) {
        val stroke = Stroke(width = 1.5f, cap = StrokeCap.Round)
        val centerX = size.width / 2f
        val baseY = size.height * 0.86f
        var ring = 0
        while (ring < 2) {
            val radius = (size.width * 0.46f) - ring * (size.width * 0.22f)
            drawArc(
                color = StrongInk,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(centerX - radius, baseY - radius),
                size = Size(radius * 2f, radius * 2f),
                style = stroke,
            )
            ring += 1
        }
        drawCircle(StrongInk, radius = size.width * 0.1f, center = Offset(centerX, baseY))
    }
}

@Composable
private fun BatteryGlyph() {
    Canvas(Modifier.size(width = 21.dp, height = 11.dp)) {
        drawRoundRect(
            color = StrongInk.copy(alpha = 0.45f),
            topLeft = Offset(0.5f, 0.5f),
            size = Size(size.width - 4f, size.height - 1f),
            cornerRadius = CornerRadius(2.6f, 2.6f),
            style = Stroke(width = 1f),
        )
        drawRoundRect(
            color = StrongInk,
            topLeft = Offset(2.2f, 2.2f),
            size = Size(size.width - 7.4f, size.height - 4.4f),
            cornerRadius = CornerRadius(1.4f, 1.4f),
        )
        drawRoundRect(
            color = StrongInk.copy(alpha = 0.45f),
            topLeft = Offset(size.width - 3f, size.height * 0.32f),
            size = Size(2f, size.height * 0.36f),
            cornerRadius = CornerRadius(1f, 1f),
        )
    }
}

@Composable
private fun AndroidTopBar() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(54.dp).background(ShellScheme.surface).padding(start = 18.dp, end = 10.dp),
    ) {
        Column {
            Text("document.json", color = StrongInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("JSON · 15 blocks", color = MutedInk, fontSize = 11.sp)
        }
        Spacer(Modifier.weight(1f))
        AndroidAction { FolderOpenGlyph(Color(0xFF3D4A49)) }
        AndroidAction { MoreVertGlyph() }
    }
}

@Composable
private fun AndroidAction(content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)),
    ) {
        content()
    }
}

@Composable
private fun MoreVertGlyph() {
    Canvas(Modifier.size(16.dp)) {
        var index = 0
        while (index < 3) {
            drawCircle(Color(0xFF3D4A49), radius = 1.5f, center = Offset(size.width / 2f, 2f + index * 6f))
            index += 1
        }
    }
}

@Composable
private fun AndroidBlocksPane() {
    Box(modifier = Modifier.fillMaxSize().background(PaperSurface)) {
        Box(modifier = Modifier.padding(start = 24.dp, top = 24.dp)) {
            BlockSurface()
        }
    }
}

@Composable
private fun AndroidModeSwitch(mode: AndroidMode, modifier: Modifier = Modifier) {
    Surface(
        color = ShellScheme.surface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
        ) {
            AndroidModeButton(mode == AndroidMode.Blocks) { BlocksGlyph(it) }
            Spacer(Modifier.width(2.dp))
            AndroidModeButton(mode == AndroidMode.Code) { CodeGlyph(it) }
        }
    }
}

@Composable
private fun AndroidModeButton(selected: Boolean, content: @Composable (Color) -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp, 34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (selected) ShellScheme.primaryContainer else Color.Transparent),
    ) {
        content(if (selected) ShellScheme.onPrimaryContainer else MutedInk)
    }
}

@Composable
private fun AndroidGestureBar() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().height(24.dp).background(ShellScheme.surface),
    ) {
        Box(modifier = Modifier.size(128.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(StrongInk.copy(alpha = 0.8f)))
    }
}

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun AndroidBlocksPreview() {
    AndroidShell(AndroidMode.Blocks)
}

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun AndroidCodePreview() {
    AndroidShell(AndroidMode.Code)
}

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun AndroidInsertPreview() {
    AndroidShell(AndroidMode.Blocks, insert = true)
}
private class CodeLines(val lines: List<AnnotatedString>, val lineCount: List<Int>)

@Composable
private fun CodePane() {
    val code = remember { highlightedJson() }
    Row(modifier = Modifier.fillMaxSize().background(CodeSurface).padding(start = 20.dp, top = 28.dp, end = 20.dp)) {
        Column(horizontalAlignment = Alignment.End) {
            var index = 0
            while (index < code.lineCount.size) {
                Text("${code.lineCount[index]}", color = MutedInk.copy(alpha = 0.55f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.height(4.dp))
                index += 1
            }
        }
        Spacer(Modifier.width(14.dp))
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(HairlineColor))
        Spacer(Modifier.width(14.dp))
        Column {
            var index = 0
            while (index < code.lines.size) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (index == 1) SelectionTint else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(code.lines[index], fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                Spacer(Modifier.height(1.dp))
                index += 1
            }
        }
    }
}

private fun highlightedJson(): CodeLines {
    val key = SpanStyle(color = Color(0xFF0B5C8A), fontWeight = FontWeight.SemiBold)
    val string = SpanStyle(color = Color(0xFF1B6B3A))
    val number = SpanStyle(color = Color(0xFF9A5B00))
    val bool = SpanStyle(color = Color(0xFF6B3FB8), fontWeight = FontWeight.SemiBold)
    val punct = SpanStyle(color = Color(0xFF5C6665))
    fun line(vararg parts: Pair<String, SpanStyle>): AnnotatedString = buildAnnotatedString {
        var index = 0
        while (index < parts.size) {
            val part = parts[index]
            withStyle(part.second) { append(part.first) }
            index += 1
        }
    }
    val lines = listOf(
        line("{" to punct),
        line("  " to punct, "\"path\"" to key, ": " to punct, "\"/greeting\"" to string, "," to punct),
        line("  " to punct, "\"cached\"" to key, ": " to punct, "true" to bool, "," to punct),
        line("  " to punct, "\"handler\"" to key, ": " to punct, "{" to punct),
        line("    " to punct, "\"status\"" to key, ": " to punct, "200" to number, "," to punct),
        line("    " to punct, "\"body\"" to key, ": " to punct, "{" to punct),
        line("      " to punct, "\"items\"" to key, ": " to punct, "[" to punct, "1" to number, ", " to punct, "2" to number, "]" to punct),
        line("    " to punct, "}" to punct),
        line("  " to punct, "}" to punct),
        line("}" to punct),
    )
    val counts = mutableListOf<Int>()
    var number2 = 1
    while (number2 <= lines.size) {
        counts.add(number2)
        number2 += 1
    }
    return CodeLines(lines, counts)
}
