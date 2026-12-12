package dev.rotalex.rotablock.shared

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.ui.block.BlockPalette
import dev.rotalex.rotablock.ui.block.PalettePayload
import dev.rotalex.rotablock.ui.block.encodePalettePayload
import dev.rotalex.rotablock.ui.block.templateTransferData

@Composable
internal fun InsertButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.size(52.dp),
    ) {
        Icon(Icons.Filled.Add, contentDescription = "Insert block")
    }
}

@Composable
internal fun InsertTray(
    templates: List<BlockTemplate>,
    categories: Map<BlockTemplate, SlotCategory?>,
    onPick: (BlockTemplate) -> Unit,
    modifier: Modifier = Modifier,
    symbols: List<String> = emptyList(),
    symbolCategory: SlotCategory = SlotCategory.NAME,
    onPickSymbol: (String) -> Unit = {},
    setSymbols: List<String> = emptyList(),
    onPickSetSymbol: (String) -> Unit = {},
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
            if (symbols.isNotEmpty()) {
                SymbolGrid(symbols = symbols, category = symbolCategory, onPick = onPickSymbol)
                Spacer(Modifier.height(10.dp))
            }
            if (setSymbols.isNotEmpty()) {
                SetSymbolGrid(symbols = setSymbols, onPick = onPickSetSymbol)
                Spacer(Modifier.height(10.dp))
            }
            TemplateGrid(templates = templates, categories = categories, onPick = onPick)
        }
    }
}

private fun templateCount(count: Int): String = if (count == 1) "1 block" else "$count blocks"

@Composable
internal fun InsertSheet(
    templates: List<BlockTemplate>,
    categories: Map<BlockTemplate, SlotCategory?>,
    onPick: (BlockTemplate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    symbols: List<String> = emptyList(),
    symbolCategory: SlotCategory = SlotCategory.NAME,
    onPickSymbol: (String) -> Unit = {},
    setSymbols: List<String> = emptyList(),
    onPickSetSymbol: (String) -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Insert block",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close")
            }
        }
        Text(
            text = "Tap a shape to insert it at the focused position.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (symbols.isNotEmpty()) {
            SymbolGrid(
                symbols = symbols,
                category = symbolCategory,
                onPick = onPickSymbol,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }
        if (setSymbols.isNotEmpty()) {
            SetSymbolGrid(
                symbols = setSymbols,
                onPick = onPickSetSymbol,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }
        TemplateGrid(
            templates = templates,
            categories = categories,
            onPick = onPick,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
        )
    }
}

@Composable
private fun SymbolGrid(
    symbols: List<String>,
    category: SlotCategory,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SymbolSection(
        heading = "Symbols",
        entries = symbols.map { name -> name to name },
        category = category,
        onPick = onPick,
        modifier = modifier,
    )
}

@Composable
private fun SetSymbolGrid(
    symbols: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SymbolSection(
        heading = "Assign",
        entries = symbols.map { name -> "set $name" to "$name = " },
        category = SlotCategory.STATEMENT,
        onPick = onPick,
        modifier = modifier,
    )
}

@Composable
private fun SymbolSection(
    heading: String,
    entries: List<Pair<String, String>>,
    category: SlotCategory,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        Text(
            text = heading,
            color = RotaBlockColors.mutedInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
        for (row in entries.chunked(2)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                for ((label, payload) in row) {
                    SymbolChip(
                        label = label,
                        payload = payload,
                        category = category,
                        onClick = { onPick(payload) },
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
private fun SymbolChip(
    label: String,
    payload: String,
    category: SlotCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(7.dp),
        modifier = modifier
            .dragAndDropSource(transferData = {
                templateTransferData(encodePalettePayload(PalettePayload.Parked(payload, category)))
            })
            .height(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TemplateGrid(
    templates: List<BlockTemplate>,
    categories: Map<BlockTemplate, SlotCategory?>,
    onPick: (BlockTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val groups = groupTemplates(templates, query, categories)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = { next -> query = next },
            label = { Text("Search templates") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (groups.isEmpty() && query.isNotBlank()) {
            Text(
                text = "No templates match \"$query\".",
                color = RotaBlockColors.mutedInk,
                fontSize = 11.sp,
            )
        }
        groups.forEach { (category, grouped) ->
            Text(
                text = categoryLabel(category),
                color = RotaBlockColors.mutedInk,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
            )
            for (row in grouped.chunked(2)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    for (template in row) {
                        TemplateChip(
                            template = template,
                            category = category,
                            onClick = { onPick(template) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

internal fun groupTemplates(
    templates: List<BlockTemplate>,
    query: String,
    categories: Map<BlockTemplate, SlotCategory?>,
): List<Pair<SlotCategory?, List<BlockTemplate>>> {
    val needle = query.trim()
    val filtered = if (needle.isEmpty()) {
        templates
    } else {
        templates.filter { template ->
            template.id.contains(needle, ignoreCase = true) ||
                template.kind.id.contains(needle, ignoreCase = true) ||
                template.insertionText.contains(needle, ignoreCase = true)
        }
    }
    val grouped = filtered.groupBy { template -> categories[template] }
    val known = grouped.entries.filter { entry -> entry.key != null }
    val unknown = grouped[null]?.let { listOf(null to it) } ?: emptyList()
    return known.map { entry -> entry.key to entry.value } + unknown
}

internal fun categoryLabel(category: SlotCategory?): String = when (category) {
    SlotCategory.STATEMENT -> "Statements"
    SlotCategory.EXPRESSION -> "Expressions"
    SlotCategory.DECLARATION -> "Declarations"
    SlotCategory.TYPE -> "Types"
    SlotCategory.NAME -> "Names"
    SlotCategory.MODIFIER -> "Modifiers"
    SlotCategory.PARAMETER -> "Parameters"
    SlotCategory.ARGUMENT -> "Arguments"
    SlotCategory.OPAQUE -> "Values"
    null -> "More"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TemplateChip(
    template: BlockTemplate,
    category: SlotCategory?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = remember { BlockPalette() }
    val fill = category?.let { candidate -> palette.fill(candidate, ValueKind.UNKNOWN) }
    Surface(
        onClick = onClick,
        color = fill ?: MaterialTheme.colorScheme.primaryContainer,
        contentColor = fill?.let { palette.onBlock } ?: MaterialTheme.colorScheme.onPrimaryContainer,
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
            categories = emptyMap(),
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
            categories = emptyMap(),
            onPick = {},
        )
    }
}
