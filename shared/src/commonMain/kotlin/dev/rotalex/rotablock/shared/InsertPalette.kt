package dev.rotalex.rotablock.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.ui.block.PalettePayload
import dev.rotalex.rotablock.ui.block.encodePalettePayload
import dev.rotalex.rotablock.ui.block.templateTransferData

@Composable
internal fun InsertButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onPrimaryContainer
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = ink,
        modifier = modifier.size(52.dp),
    ) {
        Canvas(Modifier.size(18.dp)) {
            val stroke = 2.dp.toPx()
            drawLine(ink, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), stroke, StrokeCap.Round)
            drawLine(ink, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), stroke, StrokeCap.Round)
        }
    }
}

@Composable
internal fun InsertTray(
    templates: List<BlockTemplate>,
    onPick: (BlockTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = RotaBlockColors.outlineSurface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "INSERT",
                    color = RotaBlockColors.mutedInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = templateCount(templates.size),
                    color = RotaBlockColors.mutedInk,
                    fontSize = 10.sp,
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = "Tap to insert at the focused slot.",
                color = RotaBlockColors.mutedInk,
                fontSize = 10.sp,
            )
            Spacer(Modifier.height(10.dp))
            TemplateGrid(templates = templates, onPick = onPick)
        }
    }
}

private fun templateCount(count: Int): String = if (count == 1) "1 block" else "$count blocks"

@Composable
internal fun InsertSheet(
    templates: List<BlockTemplate>,
    onPick: (BlockTemplate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        shadowElevation = 16.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Surface(
                color = RotaBlockColors.hairline,
                shape = RoundedCornerShape(2.dp),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .align(Alignment.CenterHorizontally)
                    .size(width = 32.dp, height = 4.dp),
            ) {}
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Insert block",
                    color = RotaBlockColors.strongInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                EditorIconAction(label = "Close", onClick = onDismiss) { tint -> CloseGlyph(tint) }
            }
            Text(
                text = "Tap a shape to insert it at the focused position.",
                color = RotaBlockColors.mutedInk,
                fontSize = 11.sp,
            )
            TemplateGrid(
                templates = templates,
                onPick = onPick,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
            )
        }
    }
}

@Composable
private fun TemplateGrid(
    templates: List<BlockTemplate>,
    onPick: (BlockTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        for (row in templates.chunked(2)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                for (template in row) {
                    TemplateChip(
                        template = template,
                        onClick = { onPick(template) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TemplateChip(template: BlockTemplate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(7.dp),
        modifier = modifier
            .dragAndDropSource(transferData = {
                templateTransferData(encodePalettePayload(PalettePayload.Template(template)))
            })
            .height(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
            Text(
                text = template.insertionText,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(widthDp = 411, heightDp = 240)
@Composable
private fun InsertSheetPreview() {
    RotaBlockTheme {
        InsertSheet(
            templates = listOf(
                BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", ""),
                BlockTemplate("value", NodeKind("json.null"), "null", ""),
            ),
            onPick = {},
            onDismiss = {},
        )
    }
}

@Preview(widthDp = 244, heightDp = 300)
@Composable
private fun InsertTrayPreview() {
    RotaBlockTheme {
        InsertTray(
            templates = listOf(
                BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", ""),
                BlockTemplate("object", NodeKind("json.object"), "{ }", ""),
                BlockTemplate("array", NodeKind("json.array"), "[ ]", ""),
                BlockTemplate("value", NodeKind("json.null"), "null", ""),
            ),
            onPick = {},
        )
    }
}
