package dev.rotalex.rotablock.ui.block

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.core.block.BlockId

@Preview(widthDp = 244, heightDp = 420)
@Composable
private fun BlockOutlinePreview() {
    Surface(color = Color(0xFFEEF4F4)) {
        BlockOutline(
            rows = outlineRows(previewTree.root),
            selected = BlockId("pair"),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
        )
    }
}
