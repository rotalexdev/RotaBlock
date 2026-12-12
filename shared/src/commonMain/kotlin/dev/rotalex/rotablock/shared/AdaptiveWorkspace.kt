package dev.rotalex.rotablock.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.ui.block.BlockCanvas
import dev.rotalex.rotablock.ui.block.PalettePayload
import dev.rotalex.rotablock.ui.block.encodePalettePayload
import dev.rotalex.rotablock.ui.block.templateTransferData
import dev.rotalex.rotablock.ui.block.BlockFocus
import dev.rotalex.rotablock.ui.block.BlockOutline
import dev.rotalex.rotablock.ui.block.OutlineRow
import dev.rotalex.rotablock.ui.block.outlineRows
import dev.rotalex.rotablock.ui.block.searchBlocks

@Composable
internal fun AdaptiveWorkspace(store: EditorStore, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val rows = remember(store.snapshot.tree) { outlineRows(store.snapshot.tree.root) }
        val offer = store.insertOffer()
        var content by remember { mutableStateOf(ContentPane.Blocks) }
        var showOutline by remember { mutableStateOf(false) }
        when (val layout = workspaceLayout(maxWidth.value.toInt())) {
            WorkspaceLayout.Single -> SingleWorkspace(
                store = store,
                rows = rows,
                offer = offer,
                content = content,
                showOutline = showOutline,
                selected = if (showOutline) CompactPane.Outline else content.compact,
                onSelect = { picked ->
                    store.commit()
                    showOutline = picked == CompactPane.Outline
                    if (picked != CompactPane.Outline) content = picked.content
                },
            )
            is WorkspaceLayout.Side -> SideWorkspace(
                store = store,
                rows = rows,
                offer = offer,
                outlineWidthDp = layout.outlineWidthDp,
                content = content,
                onSelect = { picked ->
                    store.commit()
                    content = picked
                },
            )
        }
    }
}

private val FLOATING_CONTROLS_INSET = 64.dp

private val COMPACT_CANVAS_ORIGIN_START = 8.dp
private val COMPACT_CANVAS_ORIGIN_TOP = 8.dp
private val SIDE_CANVAS_ORIGIN_START = 28.dp
private val SIDE_CANVAS_ORIGIN_TOP = 20.dp

private enum class ContentPane(val label: String) {
    Blocks("Blocks"),
    Code("Code"),
}

private enum class CompactPane(val label: String) {
    Blocks("Blocks"),
    Code("Code"),
    Outline("Outline"),
}

private val ContentPane.compact: CompactPane
    get() = when (this) {
        ContentPane.Blocks -> CompactPane.Blocks
        ContentPane.Code -> CompactPane.Code
    }

private val CompactPane.content: ContentPane
    get() = when (this) {
        CompactPane.Blocks, CompactPane.Outline -> ContentPane.Blocks
        CompactPane.Code -> ContentPane.Code
    }

@Composable
private fun SingleWorkspace(
    store: EditorStore,
    rows: List<OutlineRow>,
    offer: InsertOffer?,
    content: ContentPane,
    showOutline: Boolean,
    selected: CompactPane,
    onSelect: (CompactPane) -> Unit,
) {
    var inserting by remember { mutableStateOf(false) }
    val blocksShown = !showOutline && content == ContentPane.Blocks
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            showOutline -> OutlinePane(
                rows = rows,
                selected = store.focus?.id,
                onSelect = { id ->
                    store.focusOn(BlockFocus.Block(id))
                    onSelect(CompactPane.Blocks)
                },
                bottomInset = FLOATING_CONTROLS_INSET,
                modifier = Modifier.fillMaxSize(),
            )
            content == ContentPane.Code -> CodePane(
                store = store,
                bottomInset = FLOATING_CONTROLS_INSET,
                modifier = Modifier.fillMaxSize(),
            )
            else -> Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                ScratchLane(store)
                EditorCanvas(
                    store = store,
                    modifier = Modifier.fillMaxSize().padding(
                        start = COMPACT_CANVAS_ORIGIN_START,
                        top = COMPACT_CANVAS_ORIGIN_TOP,
                        bottom = FLOATING_CONTROLS_INSET,
                    ),
                )
            }
        }
        if (blocksShown && offer != null && !inserting) {
            InsertButton(
                onClick = { inserting = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 14.dp),
            )
        }
        if (!inserting) {
            GlyphSwitch(
                options = CompactPane.entries,
                selected = selected,
                label = { pane -> pane.label },
                glyph = { pane, tint ->
                    when (pane) {
                        CompactPane.Blocks -> BlocksGlyph(tint)
                        CompactPane.Code -> CodeGlyph(tint)
                        CompactPane.Outline -> OutlineGlyph(tint)
                    }
                },
                onSelect = { picked ->
                    inserting = false
                    onSelect(picked)
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
            )
        }
        if (inserting && blocksShown && offer != null) {
            InsertSheet(
                templates = offer.templates,
                categories = offer.templates.associateWith { template -> store.templateCategory(template) },
                onPick = { template ->
                    inserting = false
                    store.insertTemplate(offer, template)
                },
                onDismiss = { inserting = false },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun <T> GlyphSwitch(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    glyph: @Composable (T, Color) -> Unit,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, RotaBlockColors.hairline),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
        ) {
            for (option in options) {
                ModeButton(
                    selected = selected == option,
                    label = label(option),
                    onClick = { onSelect(option) },
                ) { tint -> glyph(option, tint) }
            }
        }
    }
}

@Composable
private fun ModeButton(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 44.dp, height = 34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Button
            },
    ) {
        content(if (selected) MaterialTheme.colorScheme.onPrimaryContainer else RotaBlockColors.mutedInk)
    }
}

@Composable
private fun SideWorkspace(
    store: EditorStore,
    rows: List<OutlineRow>,
    offer: InsertOffer?,
    outlineWidthDp: Int,
    content: ContentPane,
    onSelect: (ContentPane) -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.width(outlineWidthDp.dp).fillMaxHeight()) {
            if (offer != null) {
                InsertTray(
                    templates = offer.templates,
                    categories = offer.templates.associateWith { template -> store.templateCategory(template) },
                    onPick = { template -> store.insertTemplate(offer, template) },
                )
                HorizontalHairline()
            }
            OutlinePane(
                rows = rows,
                selected = store.focus?.id,
                onSelect = { id -> store.focusOn(BlockFocus.Block(id)) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
        Hairline()
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            ScratchLane(store)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (content) {
                ContentPane.Blocks -> Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                ) {
                    EditorCanvas(
                        store = store,
                        modifier = Modifier.fillMaxSize().padding(
                            start = SIDE_CANVAS_ORIGIN_START,
                            top = SIDE_CANVAS_ORIGIN_TOP,
                            bottom = FLOATING_CONTROLS_INSET,
                        ),
                    )
                }
                ContentPane.Code -> CodePane(
                    store = store,
                    bottomInset = FLOATING_CONTROLS_INSET,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            GlyphSwitch(
                options = listOf(ContentPane.Blocks, ContentPane.Code),
                selected = content,
                label = { pane -> pane.label },
                glyph = { pane, tint ->
                    when (pane) {
                        ContentPane.Blocks -> BlocksGlyph(tint)
                        ContentPane.Code -> CodeGlyph(tint)
                    }
                },
                onSelect = onSelect,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
            )
            }
        }
    }
}

@Composable
private fun OutlinePane(
    rows: List<OutlineRow>,
    selected: BlockId? = null,
    onSelect: (BlockId) -> Unit = {},
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    Surface(color = RotaBlockColors.outlineSurface, modifier = modifier) {
        BlockOutline(
            rows = rows,
            selected = selected,
            onSelect = onSelect,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 12.dp + bottomInset),
        )
    }
}

@Composable
private fun Hairline() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(RotaBlockColors.hairline),
    )
}

@Composable
private fun HorizontalHairline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(RotaBlockColors.hairline),
    )
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScratchLane(store: EditorStore) {
    if (store.scratchBlocks.isEmpty()) return
    Surface(color = RotaBlockColors.outlineSurface, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = "SCRATCH · ${store.scratchBlocks.size} parked here — drag one back or press Add",
                color = RotaBlockColors.mutedInk,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(6.dp))
            store.scratchBlocks.forEachIndexed { index, text ->
                val category = store.parkedCategory(index)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).then(
                        if (category != null) {
                            Modifier.dragAndDropSource(transferData = {
                                templateTransferData(
                                    encodePalettePayload(PalettePayload.Parked(text, category)),
                                )
                            })
                        } else {
                            Modifier
                        },
                    ),
                ) {
                    Text(
                        text = text,
                        color = RotaBlockColors.strongInk,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (store.canInsertFromScratch(index)) {
                        Text(
                            text = "Add",
                            color = RotaBlockColors.mutedInk,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable { store.insertFromScratch(index) }.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "Discard",
                        color = RotaBlockColors.mutedInk,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { store.takeFromScratch(index) }.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorCanvas(store: EditorStore, modifier: Modifier = Modifier) {
    BlockCanvas(
        tree = store.snapshot.tree,
        focus = store.focus,
        selection = store.selection,
        onFocus = { next -> store.focusOn(next) },
        onEdit = { edit -> store.edit(edit) },
        onCommit = { store.commit() },
        onInsertAfter = { block -> store.insertAfter(block) },
        onAddNote = { block -> store.addNote(block) },
        canAddNoteBlock = { block -> store.canAddNote(block) },
        onPaletteDrop = { payload, reference ->
            when (payload) {
                is PalettePayload.Template -> store.insertTemplateAt(reference, payload.template)
                is PalettePayload.Parked -> store.insertParkedAt(reference, payload.text, payload.category)
            }
        },
        paletteAccepts = { payload, reference ->
            when (payload) {
                is PalettePayload.Template -> store.acceptsTemplateAt(reference, payload.template)
                is PalettePayload.Parked -> store.acceptsParkedAt(reference, payload.text, payload.category)
            }
        },
        onInsertInto = { owner, slot -> store.insertInto(owner, slot) },
        onReplaceWithText = { owner, slot, text -> store.replaceWithText(owner, slot, text) },
        onDelete = { block -> store.delete(block) },
        onDuplicate = { block -> store.duplicate(block) },
        onWrapOffer = { block -> store.wrapOffer(block) },
        onWrap = { block, template -> store.wrap(block, template) },
        canDuplicateBlock = { block -> store.canDuplicate(block) },
        canDeleteBlock = { block -> store.canDelete(block) },
        onCopy = { block -> store.copyBlock(block) },
        onCut = { block -> store.cutBlock(block) },
        canPasteAfterBlock = { block -> store.canPasteAfter(block) },
        onPasteAfter = { block -> store.pasteAfter(block) },
        onPasteInto = { owner, slot -> store.pasteInto(owner, slot) },
        onPasteTextAtFocus = { text -> store.pasteTextAtFocus(text) },
        onInsertTemplateAtFocus = { template -> store.insertTemplateAtFocus(template) },
        canPasteIntoBlock = { owner, slot -> store.canPasteInto(owner, slot) },
        onExtendSelection = { forward -> store.extendSelection(forward) },
        onDeleteRange = { store.deleteSelectionRange() },
        onMoveRange = { range, reference -> store.moveRange(range, reference) },
        onPark = { block -> store.parkBlock(block) },
        onWrapRange = { template -> store.wrapSelectionRange(template) },
        selectionRangeOffer = { store.selectionRange() },
        onSearch = { query -> searchBlocks(store.snapshot.tree, query) },
        findBarContent = { state ->
            FindBar(
                state = state,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp),
            )
        },
        onUndo = { store.undo() },
        onRedo = { store.redo() },
        onSplit = { caret -> store.splitAt(caret) },
        onMove = { move -> store.move(move) },
        onClearSelection = { store.clearSelection() },
        onSelectAll = { store.selectAll() },
        modifier = modifier,
    )
}
