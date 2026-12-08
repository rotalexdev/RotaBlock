package dev.rotalex.rotablock.ui.block

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockSlot
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange

@Preview(widthDp = 620, heightDp = 420)
@Composable
private fun BlockCanvasPreview() {
    BlockCanvas(tree = previewTree)
}

@Preview(widthDp = 620, heightDp = 260)
@Composable
private fun BlockFieldFocusPreview() {
    BlockCanvas(tree = previewTree, focus = BlockFocus.Field(BlockId("pair"), 0))
}

@Preview(widthDp = 620, heightDp = 260)
@Composable
private fun BlockGhostPreview() {
    BlockCanvas(tree = emptyPreviewTree, focus = BlockFocus.Slot(BlockId("object"), 0))
}

private fun previewLeaf(id: String, text: String, kind: String, valueKind: ValueKind): BlockNode {
    val range = TextRange(0, text.length)
    return BlockNode(
        id = BlockId(id),
        kind = NodeKind(kind),
        category = SlotCategory.EXPRESSION,
        anchor = null,
        range = range,
        parts = listOf(BlockPart.Field(BlockField(role = "text", text = text, editable = true, range = range))),
        valueKind = valueKind,
    )
}

private fun previewPair(): BlockNode = BlockNode(
    id = BlockId("pair"),
    kind = NodeKind("pair"),
    category = SlotCategory.DECLARATION,
    anchor = null,
    range = TextRange(0, 0),
    parts = listOf(
        BlockPart.Field(
            BlockField(
                role = "key",
                text = "\"path\"",
                editable = true,
                range = TextRange(1, 7),
            ),
        ),
        BlockPart.Field(BlockField.chrome("syntax", ":")),
        BlockPart.Slot(
            BlockSlot(
                category = SlotCategory.EXPRESSION,
                children = listOf(previewLeaf("value", "\"/greeting\"", "string", ValueKind.STRING)),
                multiple = false,
                range = null,
                valueKind = ValueKind.STRING,
                expects = "value",
            ),
        ),
    ),
)

private fun previewObject(children: List<BlockNode>, expects: String?): BlockNode = BlockNode(
    id = BlockId("object"),
    kind = NodeKind("object"),
    category = SlotCategory.EXPRESSION,
    anchor = null,
    range = TextRange(0, 0),
    parts = listOf(
        BlockPart.Field(BlockField.chrome("syntax", "{")),
        BlockPart.Slot(
            BlockSlot(
                category = SlotCategory.DECLARATION,
                children = children,
                multiple = true,
                range = null,
                valueKind = ValueKind.UNKNOWN,
                expects = expects,
            ),
        ),
        BlockPart.Field(BlockField.chrome("syntax", "}")),
    ),
    valueKind = ValueKind.OBJECT,
)

private fun previewRoot(child: BlockNode): BlockTree = BlockTree(
    root = BlockNode(
        id = BlockId("root"),
        kind = NodeKind.ROOT,
        category = SlotCategory.OPAQUE,
        anchor = null,
        range = TextRange(0, 0),
        parts = listOf(
            BlockPart.Slot(
                BlockSlot(
                    category = SlotCategory.OPAQUE,
                    children = listOf(child),
                    multiple = true,
                    range = null,
                    valueKind = ValueKind.UNKNOWN,
                ),
            ),
        ),
    ),
    version = 1L,
    language = LanguageId("preview"),
)

internal val previewTree: BlockTree = previewRoot(previewObject(children = listOf(previewPair()), expects = "member"))

internal val emptyPreviewTree: BlockTree = previewRoot(previewObject(children = emptyList(), expects = "member"))
