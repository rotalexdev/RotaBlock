package dev.rotalex.rotablock.ui.block

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.rotalex.rotablock.core.block.BlockId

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
