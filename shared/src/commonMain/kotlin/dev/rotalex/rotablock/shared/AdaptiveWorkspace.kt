package dev.rotalex.rotablock.shared

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.ui.block.BlockCanvas
import dev.rotalex.rotablock.ui.block.CanvasBackground
import dev.rotalex.rotablock.ui.block.PalettePayload
import dev.rotalex.rotablock.ui.block.encodePalettePayload
import dev.rotalex.rotablock.ui.block.templateTransferData
import dev.rotalex.rotablock.ui.block.BlockFocus
import dev.rotalex.rotablock.ui.block.BlockOutline
import dev.rotalex.rotablock.ui.block.OutlineRow
import dev.rotalex.rotablock.ui.block.displayLabel
import dev.rotalex.rotablock.ui.block.searchBlocks
import dev.rotalex.rotablock.ui.block.subtreeTree
import dev.rotalex.rotablock.ui.block.variableBlocks
import dev.rotalex.rotablock.ui.block.variableLabel

@Composable
internal fun AdaptiveWorkspace(
    store: EditorStore,
    canvasBackground: CanvasBackground = CanvasBackground.None,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val rows = remember(store.snapshot.tree) { groupedOutlineRows(store.snapshot.tree.root) }
        val variables = remember(store.snapshot.tree) { variableBlocks(store.snapshot.tree.root) }
        var variableFormId by remember(store) { mutableStateOf<BlockId?>(null) }
        var scratchEditIndex by remember(store) { mutableStateOf<Int?>(null) }
        val scratchSession = remember(store, scratchEditIndex) {
            val index = scratchEditIndex
            val entry = index?.let { store.parkedEntries.getOrNull(it) }
            if (entry == null) {
                null
            } else {
                scratchWrapperFor(store.snapshot.tree.language, entry.category)?.let { wrapper ->
                    val fragmentStore = EditorStore(
                        wrapper.wrap(entry.text),
                        language = store.snapshot.tree.language,
                    )
                    scratchPageBlock(fragmentStore.snapshot.tree, wrapper, entry.text)?.let { page ->
                        ScratchSession(fragmentStore, wrapper, page.id)
                    }
                }
            }
        }
        LaunchedEffect(scratchSession?.store?.snapshot?.version, scratchEditIndex) {
            val session = scratchSession ?: return@LaunchedEffect
            val index = scratchEditIndex ?: return@LaunchedEffect
            val page = session.store.snapshot.tree.block(session.pageId) ?: return@LaunchedEffect
            store.replaceParked(index, scratchTextOf(session.store.snapshot.text, page), page.category)
        }
        val offer = store.insertOffer()
        val slotCategory = offer?.let { candidate ->
            store.snapshot.tree.block(candidate.reference.owner.id)
                ?.slots?.getOrNull(candidate.reference.slotIndex)?.category
        }
        val symbols = remember(store.snapshot.tree, offer, slotCategory) {
            if (offer != null && slotCategory != null && symbolSlotAccepts(slotCategory)) {
                store.symbols()
            } else {
                emptyList()
            }
        }
        val symbolCategory = if (slotCategory == SlotCategory.OPAQUE || slotCategory == null) {
            SlotCategory.EXPRESSION
        } else {
            slotCategory
        }
        val setSymbols = remember(store.snapshot.tree, offer, slotCategory) {
            if (offer != null && slotCategory != null && symbolSetSlotAccepts(slotCategory)) {
                store.symbols()
            } else {
                emptyList()
            }
        }
        var content by remember { mutableStateOf(ContentPane.Blocks) }
        var showOutline by remember { mutableStateOf(false) }
        var pageId by remember(store) { mutableStateOf<BlockId?>(null) }
        val pageBlock = pageId?.let { id -> store.snapshot.tree.block(id) }
        val creationTarget = remember(store.snapshot.tree, pageBlock?.id) {
            variableCreationTarget(store.snapshot.tree.root, pageBlock)
        }
        val pageTree = pageId?.let { id -> subtreeTree(store.snapshot.tree, id) }
        fun activateRow(id: BlockId) {
            val block = store.snapshot.tree.block(id)
            store.focusOn(BlockFocus.Block(id))
            pageId = if (block != null && isPageBlock(block)) id else null
        }
        val session = scratchSession
        if (session != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                PageHeader(label = "Scratch", onClose = { scratchEditIndex = null })
                EditorCanvas(
                    store = session.store,
                    canvasBackground = canvasBackground,
                    pageTree = subtreeTree(session.store.snapshot.tree, session.pageId),
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                )
            }
        } else when (val layout = workspaceLayout(maxWidth.value.toInt())) {
            WorkspaceLayout.Single -> SingleWorkspace(
                store = store,
                canvasBackground = canvasBackground,
                symbols = symbols,
                symbolCategory = symbolCategory,
                setSymbols = setSymbols,
                pageTree = pageTree,
                pageLabel = pageBlock?.let { block -> displayLabel(block) },
                onActivateRow = { id -> activateRow(id) },
                onVariableSelect = { id ->
                    store.focusOn(BlockFocus.Block(id))
                    variableFormId = id
                },
                onEditScratch = { index -> scratchEditIndex = index },
                onAddFunction = { classId ->
                    val classBlock = store.snapshot.tree.block(classId)
                    val target = classBlock?.let { block ->
                        functionCreationTarget(block) ?: fileFunctionTarget(block)
                    }
                    if (target != null) {
                        val reference = SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount)
                        store.insertTemplateAt(reference, target.template)
                        val created = store.snapshot.tree.block(target.ownerId)
                            ?.slots?.getOrNull(target.slotIndex)?.children?.getOrNull(target.childCount)
                        created?.let { activateRow(it.id) }
                    }
                },
                onAddVariable = {
                    creationTarget?.let { target ->
                        val reference = SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount)
                        store.insertTemplateAt(reference, target.template)
                        val created = store.snapshot.tree.block(target.ownerId)
                            ?.slots?.getOrNull(target.slotIndex)?.children?.getOrNull(target.childCount)
                        created?.let { variableFormId = it.id }
                    }
                },
                onClosePage = { pageId = null },
                rows = rows,
                variables = variables,
                creationTarget = creationTarget,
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
                canvasBackground = canvasBackground,
                symbols = symbols,
                symbolCategory = symbolCategory,
                setSymbols = setSymbols,
                pageTree = pageTree,
                pageLabel = pageBlock?.let { block -> displayLabel(block) },
                onActivateRow = { id -> activateRow(id) },
                onVariableSelect = { id ->
                    store.focusOn(BlockFocus.Block(id))
                    variableFormId = id
                },
                onEditScratch = { index -> scratchEditIndex = index },
                onAddFunction = { classId ->
                    val classBlock = store.snapshot.tree.block(classId)
                    val target = classBlock?.let { block ->
                        functionCreationTarget(block) ?: fileFunctionTarget(block)
                    }
                    if (target != null) {
                        val reference = SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount)
                        store.insertTemplateAt(reference, target.template)
                        val created = store.snapshot.tree.block(target.ownerId)
                            ?.slots?.getOrNull(target.slotIndex)?.children?.getOrNull(target.childCount)
                        created?.let { activateRow(it.id) }
                    }
                },
                onAddVariable = {
                    creationTarget?.let { target ->
                        val reference = SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount)
                        store.insertTemplateAt(reference, target.template)
                        val created = store.snapshot.tree.block(target.ownerId)
                            ?.slots?.getOrNull(target.slotIndex)?.children?.getOrNull(target.childCount)
                        created?.let { variableFormId = it.id }
                    }
                },
                onClosePage = { pageId = null },
                rows = rows,
                variables = variables,
                creationTarget = creationTarget,
                offer = offer,
                outlineWidthDp = layout.outlineWidthDp,
                content = content,
                onSelect = { picked ->
                    store.commit()
                    content = picked
                },
            )
        }
        variableFormId?.let { id ->
            store.snapshot.tree.block(id)?.let { block ->
                VariableFormDialog(store = store, block = block, onDismiss = { variableFormId = null })
            }
        }
    }
}

private val CONTENT_BOTTOM_INSET = 64.dp

private val COMPACT_CANVAS_ORIGIN_START = 8.dp
private val COMPACT_CANVAS_ORIGIN_TOP = 8.dp
private val SIDE_CANVAS_ORIGIN_START = 28.dp
private val SIDE_CANVAS_ORIGIN_TOP = 20.dp

private enum class ContentPane(val label: String) {
    Blocks("Blocks"),
    Code("Code"),
    Preview("Preview"),
}

private enum class CompactPane(val label: String) {
    Blocks("Blocks"),
    Code("Code"),
    Preview("Preview"),
    Outline("Outline"),
}

private val ContentPane.compact: CompactPane
    get() = when (this) {
        ContentPane.Blocks -> CompactPane.Blocks
        ContentPane.Code -> CompactPane.Code
        ContentPane.Preview -> CompactPane.Preview
    }

private val CompactPane.content: ContentPane
    get() = when (this) {
        CompactPane.Blocks, CompactPane.Outline -> ContentPane.Blocks
        CompactPane.Code -> ContentPane.Code
        CompactPane.Preview -> ContentPane.Preview
    }

/** Whether [block] opens as its own page from the outline: a function or constructor declaration. */
internal fun isPageBlock(block: BlockNode): Boolean {
    val kind = block.kind.id
    return kind.endsWith("method_declaration") ||
        kind.endsWith("constructor_declaration") ||
        kind.endsWith("function_declaration") ||
        kind.endsWith("secondary_constructor")
}

@Composable
private fun PageHeader(label: String, onClose: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(end = 8.dp),
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Back to outline")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                text = "Page",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleWorkspace(
    store: EditorStore,
    canvasBackground: CanvasBackground,
    symbols: List<String>,
    symbolCategory: SlotCategory,
    setSymbols: List<String>,
    pageTree: BlockTree?,
    pageLabel: String?,
    onActivateRow: (BlockId) -> Unit,
    onVariableSelect: (BlockId) -> Unit,
    onAddVariable: () -> Unit,
    onEditScratch: (Int) -> Unit,
    onAddFunction: (BlockId) -> Unit,
    onClosePage: () -> Unit,
    rows: List<OutlineRow>,
    variables: List<BlockNode>,
    creationTarget: VariableCreationTarget?,
    offer: InsertOffer?,
    content: ContentPane,
    showOutline: Boolean,
    selected: CompactPane,
    onSelect: (CompactPane) -> Unit,
) {
    var inserting by remember { mutableStateOf(false) }
    val blocksShown = !showOutline && content == ContentPane.Blocks
    val sheetState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
    )
    LaunchedEffect(offer) {
        if (offer == null) inserting = false
    }
    LaunchedEffect(inserting, offer) {
        if (inserting && offer != null) {
            sheetState.bottomSheetState.expand()
        } else {
            sheetState.bottomSheetState.hide()
        }
    }
    BottomSheetScaffold(
        scaffoldState = sheetState,
        sheetContent = {
            if (offer != null) {
                InsertSheet(
                    templates = offer.templates,
                    categories = offer.templates.associateWith { template -> store.templateCategory(template) },
                    onPick = { template ->
                        inserting = false
                        store.insertTemplate(offer, template)
                    },
                    onDismiss = { inserting = false },
                    symbols = symbols,
                    symbolCategory = symbolCategory,
                    onPickSymbol = { name ->
                        inserting = false
                        store.insertSymbolAt(offer.reference, name)
                    },
                    setSymbols = setSymbols,
                    onPickSetSymbol = { text ->
                        inserting = false
                        store.insertSymbolAt(offer.reference, text)
                    },
                )
            }
        },
        sheetDragHandle = { BottomSheetDefaults.DragHandle() },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PaneSegmentStrip(
                options = CompactPane.entries,
                selected = selected,
                icon = { pane ->
                    when (pane) {
                        CompactPane.Blocks -> Icons.Filled.ViewModule
                        CompactPane.Code -> Icons.Filled.Code
                        CompactPane.Preview -> Icons.Filled.PhoneAndroid
                        CompactPane.Outline -> Icons.Filled.List
                    }
                },
                label = { pane -> pane.label },
                onSelect = { picked ->
                    inserting = false
                    onSelect(picked)
                },
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    showOutline -> OutlinePane(
                        rows = rows,
                        variables = variables,
                        creationTarget = creationTarget,
                        onVariableSelect = onVariableSelect,
                        onAddVariable = onAddVariable,
                        onAddFunction = onAddFunction,
                        selected = store.focus?.id,
                        onSelect = { id ->
                            onActivateRow(id)
                            onSelect(CompactPane.Blocks)
                        },
                        bottomInset = CONTENT_BOTTOM_INSET,
                        modifier = Modifier.fillMaxSize(),
                    )
                    content == ContentPane.Code -> CodePane(
                        store = store,
                        bottomInset = CONTENT_BOTTOM_INSET,
                        modifier = Modifier.fillMaxSize(),
                    )
                    content == ContentPane.Preview -> PreviewPane(
                        store = store,
                        bottomInset = CONTENT_BOTTOM_INSET,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> Column(
                        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                    ) {
                        if (pageTree != null) {
                            PageHeader(label = pageLabel.orEmpty(), onClose = onClosePage)
                        }
                        ScratchLane(store, onEdit = onEditScratch)
                        EditorCanvas(
                            store = store,
                            canvasBackground = canvasBackground,
                            pageTree = pageTree,
                            onAppendInto = { owner, slot ->
                                store.focusOn(BlockFocus.Slot(owner, slot))
                                inserting = true
                            },
                            modifier = Modifier.fillMaxSize().padding(
                                start = COMPACT_CANVAS_ORIGIN_START,
                                top = COMPACT_CANVAS_ORIGIN_TOP,
                                bottom = CONTENT_BOTTOM_INSET,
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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> PaneSegmentStrip(
    options: List<T>,
    selected: T,
    icon: (T) -> ImageVector,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    icon = { Icon(icon(option), contentDescription = label(option)) },
                ) {
                    Text(label(option))
                }
            }
        }
    }
}

@Composable
private fun SideWorkspace(
    store: EditorStore,
    canvasBackground: CanvasBackground,
    symbols: List<String>,
    symbolCategory: SlotCategory,
    setSymbols: List<String>,
    pageTree: BlockTree?,
    pageLabel: String?,
    onActivateRow: (BlockId) -> Unit,
    onVariableSelect: (BlockId) -> Unit,
    onAddVariable: () -> Unit,
    onEditScratch: (Int) -> Unit,
    onAddFunction: (BlockId) -> Unit,
    onClosePage: () -> Unit,
    rows: List<OutlineRow>,
    variables: List<BlockNode>,
    creationTarget: VariableCreationTarget?,
    offer: InsertOffer?,
    outlineWidthDp: Int,
    content: ContentPane,
    onSelect: (ContentPane) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PaneSegmentStrip(
            options = ContentPane.entries,
            selected = content,
            icon = { pane ->
                when (pane) {
                    ContentPane.Blocks -> Icons.Filled.ViewModule
                    ContentPane.Code -> Icons.Filled.Code
                    ContentPane.Preview -> Icons.Filled.PhoneAndroid
                }
            },
            label = { pane -> pane.label },
            onSelect = onSelect,
        )
    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Column(modifier = Modifier.width(outlineWidthDp.dp).fillMaxHeight()) {
            if (offer != null) {
                InsertTray(
                    templates = offer.templates,
                    categories = offer.templates.associateWith { template -> store.templateCategory(template) },
                    onPick = { template -> store.insertTemplate(offer, template) },
                    symbols = symbols,
                    symbolCategory = symbolCategory,
                    onPickSymbol = { name -> store.insertSymbolAt(offer.reference, name) },
                    setSymbols = setSymbols,
                    onPickSetSymbol = { text -> store.insertSymbolAt(offer.reference, text) },
                )
                HorizontalHairline()
            }
            OutlinePane(
                rows = rows,
                variables = variables,
                creationTarget = creationTarget,
                onVariableSelect = onVariableSelect,
                onAddVariable = onAddVariable,
                onAddFunction = onAddFunction,
                selected = store.focus?.id,
                onSelect = onActivateRow,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
        Hairline()
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (pageTree != null) {
                PageHeader(label = pageLabel.orEmpty(), onClose = onClosePage)
            }
            ScratchLane(store, onEdit = onEditScratch)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (content) {
                ContentPane.Blocks -> Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                ) {
                    EditorCanvas(
                        store = store,
                        canvasBackground = canvasBackground,
                        pageTree = pageTree,
                        modifier = Modifier.fillMaxSize().padding(
                            start = SIDE_CANVAS_ORIGIN_START,
                            top = SIDE_CANVAS_ORIGIN_TOP,
                            bottom = CONTENT_BOTTOM_INSET,
                        ),
                    )
                }
                ContentPane.Code -> CodePane(
                    store = store,
                    bottomInset = CONTENT_BOTTOM_INSET,
                    modifier = Modifier.fillMaxSize(),
                )
                ContentPane.Preview -> PreviewPane(
                    store = store,
                    bottomInset = CONTENT_BOTTOM_INSET,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            }
        }
        }
    }
}

@Composable
private fun OutlinePane(
    rows: List<OutlineRow>,
    selected: BlockId? = null,
    onSelect: (BlockId) -> Unit = {},
    variables: List<BlockNode> = emptyList(),
    creationTarget: VariableCreationTarget? = null,
    onVariableSelect: (BlockId) -> Unit = {},
    onAddVariable: () -> Unit = {},
    onAddFunction: (BlockId) -> Unit = {},
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    Surface(color = RotaBlockColors.outlineSurface, modifier = modifier) {
        Column(modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp)) {
            if (variables.isNotEmpty() || creationTarget != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Variables",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    if (creationTarget != null) {
                        IconButton(onClick = onAddVariable) {
                            Icon(Icons.Filled.Add, contentDescription = "Add variable")
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .heightIn(max = 160.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                ) {
                    variables.forEach { block ->
                        Text(
                            text = variableLabel(block),
                            color = if (selected == block.id) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onVariableSelect(block.id) }
                                .padding(vertical = 6.dp),
                        )
                    }
                }
                HorizontalHairline()
            }
            BlockOutline(
                rows = rows,
                selected = selected,
                onSelect = onSelect,
                onAddToGroup = onAddFunction,
                modifier = Modifier.weight(1f).padding(bottom = 12.dp + bottomInset),
            )
        }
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
private fun ScratchLane(store: EditorStore, onEdit: (Int) -> Unit = {}) {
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
                val editable = category != null &&
                    scratchWrapperFor(store.snapshot.tree.language, category) != null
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
                        modifier = Modifier.weight(1f).then(
                            if (editable) Modifier.clickable { onEdit(index) } else Modifier,
                        ),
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
private fun EditorCanvas(
    store: EditorStore,
    canvasBackground: CanvasBackground,
    pageTree: BlockTree? = null,
    modifier: Modifier = Modifier,
    onAppendInto: (BlockId, Int) -> Unit = { owner, slot -> store.focusOn(BlockFocus.Slot(owner, slot)) },
) {
    BlockCanvas(
        tree = pageTree ?: store.snapshot.tree,
        background = canvasBackground,
        completionSymbols = store.symbols(),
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
        onAppendInto = onAppendInto,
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
