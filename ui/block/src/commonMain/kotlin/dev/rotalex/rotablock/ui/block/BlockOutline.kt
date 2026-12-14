package dev.rotalex.rotablock.ui.block

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.SlotCategory

/**
 * The document as an outline: one row per block of [rows], each showing a category dot, its label and
 * the size of its subtree, with its nested rows below it behind a guide per level.
 *
 * The outline is a view of the same projection the surface renders, so the two never disagree.
 *
 * @param rows the rows to show, in document order.
 * @param modifier the modifier applied to the column holding the rows.
 * @param selected the block the surface has focused, drawn with the selection tint; null when nothing is focused.
 * @param onSelect called with a row's block when the row is activated.
 * @param onAddToGroup called with a group row's block when its trailing add action is activated, or
 * `null` when rows offer no add action.
 */
@Composable
fun BlockOutline(
    rows: List<OutlineRow>,
    modifier: Modifier = Modifier,
    selected: BlockId? = null,
    onSelect: (BlockId) -> Unit = {},
    onAddToGroup: ((BlockId) -> Unit)? = null,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        rows.forEach { row ->
            OutlineRowView(row, depth = 0, selected = selected, onSelect = onSelect, onAddToGroup = onAddToGroup)
        }
    }
}

@Composable
private fun OutlineRowView(
    row: OutlineRow,
    depth: Int,
    selected: BlockId?,
    onSelect: (BlockId) -> Unit,
    onAddToGroup: ((BlockId) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val label = displayLabel(row.block)
    val isSelected = row.block.id == selected
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                for (level in 0 until depth) {
                    val x = (GUIDE_START_DP + level * GUIDE_STEP_DP + GUIDE_STEP_DP / 2f).dp.toPx()
                    drawLine(colors.outlineVariant, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                }
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = (GUIDE_START_DP + depth * GUIDE_STEP_DP).dp, end = 6.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
                .clickable { onSelect(row.block.id) }
                .semantics {
                    contentDescription = label
                    role = Role.Button
                }
                .padding(horizontal = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(glyphColor(row.block.category, colors)),
            )
            Text(
                text = label,
                color = colors.onSurface,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f).padding(start = 9.dp, top = 6.dp, bottom = 6.dp),
            )
            Text(
                text = blockCount(row.descendantCount),
                color = colors.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
            )
            if (row.group && onAddToGroup != null) {
                IconButton(onClick = { onAddToGroup(row.block.id) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add function")
                }
            }
        }
    }
    row.children.forEach { child ->
        OutlineRowView(child, depth + 1, selected, onSelect, onAddToGroup)
    }
}

private fun blockCount(count: Int): String = if (count == 1) "1 block" else "$count blocks"

private fun glyphColor(category: SlotCategory, colors: ColorScheme): Color = when (category) {
    SlotCategory.STATEMENT -> colors.primary
    SlotCategory.EXPRESSION -> colors.tertiary
    SlotCategory.DECLARATION -> colors.secondary
    SlotCategory.TYPE -> colors.error
    SlotCategory.NAME, SlotCategory.PARAMETER, SlotCategory.ARGUMENT -> colors.onSurfaceVariant
    SlotCategory.MODIFIER -> colors.outline
    SlotCategory.OPAQUE -> colors.outlineVariant
}

private const val GUIDE_START_DP = 4
private const val GUIDE_STEP_DP = 12
