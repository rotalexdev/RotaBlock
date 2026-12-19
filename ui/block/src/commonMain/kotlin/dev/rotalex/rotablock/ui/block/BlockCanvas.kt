package dev.rotalex.rotablock.ui.block

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.TextRange
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.ui.block.ClipboardAction
import dev.rotalex.rotablock.ui.block.ClipboardIntent
import dev.rotalex.rotablock.ui.block.ContextIntent
import dev.rotalex.rotablock.ui.block.LiftIntent
import dev.rotalex.rotablock.ui.block.liftIntent
import dev.rotalex.rotablock.ui.block.DeleteIntent
import dev.rotalex.rotablock.ui.block.EnterIntent
import kotlin.math.roundToInt

/** The guide pattern painted behind the blocks, drawn over the visible region only. */
enum class CanvasBackground {
    None,
    Dots,
    Lines,
}

/**
 * The projected document painted as a stack of blocks.
 *
 * Every construct is one silhouette: a bar of tokens, a mouth holding its children inside a C, and a bar
 * that closes the C. Consecutive blocks meet at a notch instead of at whitespace, so a document is one
 * connected shape a reader follows instead of a list of cards.
 *
 * Everything is painted on one [Canvas] from a [BlockLayout], so the shapes are paths rather than a tree of
 * layout boxes, and one document costs one draw pass. The surface never writes a document: it reports the
 * focus it resolved through [onFocus] and every edit the user asked for through [onEdit], and the host
 * decides what that means.
 *
 * A focused field opens a text input exactly over the chip it occupies, so typing, the caret, the platform's
 * selection and an IME composition all behave as they do anywhere else. The bar paints no text under that
 * input, because the input is now the only thing showing the value; the projection itself is held still by
 * the host until the field closes, which is what keeps a half-typed value from moving the block it belongs
 * to.
 *
 * @property tree the projection to paint.
 * @property modifier the layout modifier of the scrolling surface.
 * @property palette the three tones and the focus colours.
 * @property background the guide pattern painted behind the blocks.
 * @property completionSymbols the document symbol names offered while a field or slot is typed into.
 * @property focus where the user is, or `null` when nothing is focused.
 * @property onFocus receives every focus the surface resolves, including `null` when it is cleared.
 * @property onEdit receives the intent a typed field asks for.
 * @property onCommit asks the host to fold the open field into the document and keep it open.
 * @property onInsertAfter receives the block `Enter` asks a sibling after.
 * @property onInsertInto receives the block and slot `Enter` asks a child in.
 * @property onAppendInto receives the block and slot the trailing append marker asks to add to.
 * @property onReplaceWithText receives the block, the slot and the text `Enter` types into that slot.
 * @property onDelete receives the block a delete asks the host to remove.
 */
@Suppress("DEPRECATION")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlockCanvas(
    tree: BlockTree,
    modifier: Modifier = Modifier,
    palette: BlockPalette = BlockPalette(),
    background: CanvasBackground = CanvasBackground.None,
    completionSymbols: List<String> = emptyList(),
    focus: BlockFocus? = null,
    selection: TextRange? = null,
    onFocus: (BlockFocus?) -> Unit = {},
    onEdit: (BlockEdit) -> Unit = {},
    onCommit: () -> Unit = {},
    onInsertAfter: (BlockId) -> Unit = {},
    onInsertInto: (BlockId, Int) -> Unit = { _, _ -> },
    onAppendInto: (BlockId, Int) -> Unit = { _, _ -> },
    onReplaceWithText: (BlockId, Int, String) -> Unit = { _, _, _ -> },
    onDelete: (BlockId) -> Unit = {},
    onDuplicate: (BlockId) -> Unit = {},
    onWrapOffer: (BlockId) -> List<BlockTemplate> = { emptyList() },
    onWrap: (BlockId, BlockTemplate) -> Unit = { _, _ -> },
    canDuplicateBlock: (BlockId) -> Boolean = { true },
    canDeleteBlock: (BlockId) -> Boolean = { true },
    onCopy: (BlockId) -> Unit = {},
    onPasteAfter: (BlockId) -> Unit = {},
    onPasteInto: (BlockId, Int) -> Unit = { _, _ -> },
    onPasteTextAtFocus: (String) -> Boolean = { false },
    onInsertTemplateAtFocus: (BlockTemplate) -> Boolean = { false },
    canPasteIntoBlock: (BlockId, Int) -> Boolean = { _, _ -> false },
    onExtendSelection: (Boolean) -> Unit = {},
    onDeleteRange: () -> Unit = {},
    onMoveRange: (Pair<BlockId, Int>, SlotRef) -> Unit = { _, _ -> },
    onPark: (BlockId) -> Unit = {},
    onWrapRange: (BlockTemplate) -> Unit = { _ -> },
    selectionRangeOffer: () -> Pair<BlockId, Int>? = { null },
    onSearch: (String) -> List<BlockId> = { emptyList() },
    findBarContent: @Composable androidx.compose.foundation.layout.BoxScope.(FindBarState) -> Unit = {},
    onCut: (BlockId) -> Unit = {},
    canPasteAfterBlock: (BlockId) -> Boolean = { false },
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onSplit: (Int) -> Unit = {},
    onMove: (BlockEdit.Move) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    onAddNote: (BlockId) -> Unit = {},
    canAddNoteBlock: (BlockId) -> Boolean = { false },
    onPaletteDrop: (PalettePayload, SlotRef) -> Unit = { _, _ -> },
    paletteAccepts: (PalettePayload, SlotRef) -> Boolean = { _, _ -> false },
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var zoom by remember { mutableStateOf(CanvasZoom.DEFAULT) }
    val typography = MaterialTheme.typography.bodyMedium
    val metrics = remember(density, zoom) {
        BlockMetrics(grid = CanvasZoom.gridFor(zoom, with(density) { 4.dp.toPx() }))
    }
    val textStyle = remember(metrics, typography, density) {
        typography.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Normal,
            fontSize = with(density) { (metrics.grid * 3).toSp() },
        )
    }
    val textStyles = remember(textStyle) {
        mapOf(
            BlockTextRole.Keyword to textStyle.copy(fontWeight = FontWeight.Bold),
            BlockTextRole.Name to textStyle.copy(fontWeight = FontWeight.SemiBold),
            BlockTextRole.Qualifier to textStyle,
            BlockTextRole.Chrome to textStyle,
            BlockTextRole.Literal to textStyle.copy(fontWeight = FontWeight.SemiBold),
            BlockTextRole.Hint to textStyle.copy(fontStyle = FontStyle.Italic, fontSize = (textStyle.fontSize.value - 1.5f).sp),
            BlockTextRole.Header to textStyle.copy(fontWeight = FontWeight.SemiBold),
        )
    }
    val sizer = remember(measurer, textStyles) {
        CachingTextSizer(TextSizer { text, role -> measurer.measure(text, textStyles.getValue(role)).size.width.toFloat() })
    }
    var collapsedIds by remember { mutableStateOf<Set<BlockId>>(emptySet()) }
    val layout = remember(tree, sizer, metrics, collapsedIds) {
        layoutBlocks(tree, sizer, metrics, collapsedIds)
    }
    val focusRequester = remember { FocusRequester() }
    val textHeight = remember(measurer, textStyles) { measurer.measure("X", textStyles.getValue(BlockTextRole.Name)).size.height }
    val fieldFocus = focus as? BlockFocus.Field
    val fieldToken = fieldFocus?.let { focusedToken(layout, it) }
    var value by remember(fieldFocus) { mutableStateOf(TextFieldValue(fieldToken?.text.orEmpty())) }
    var menuBlock by remember { mutableStateOf<BlockId?>(null) }
    var findOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findIndex by remember { mutableStateOf(0) }
    var liftedBlock by remember { mutableStateOf<BlockId?>(null) }
    var liftedTargets by remember { mutableStateOf<List<DropTarget>>(emptyList()) }
    var liftedTarget by remember { mutableStateOf<DropTarget?>(null) }
    var menuOffer by remember { mutableStateOf<List<BlockTemplate>>(emptyList()) }
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    var dragged by remember { mutableStateOf<BlockId?>(null) }
    var draggingRange by remember { mutableStateOf<Pair<BlockId, Int>?>(null) }
    var dragPoint by remember { mutableStateOf(Offset.Zero) }
    var dragOrigin by remember { mutableStateOf(Offset.Zero) }
    var canvasOrigin by remember { mutableStateOf(Offset.Zero) }
    var trashSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    var trashOrigin by remember { mutableStateOf<Offset?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    val draggedPlaced = dragged?.let { id -> findPlaced(layout.blocks, id) }
    val dragOffset = if (isDragging && dragged != null) dragPoint - dragOrigin else Offset.Zero
    val dropTarget = dragged?.let { id -> dropTargetAt(layout, tree, dragPoint, metrics) }
    val dropAccepted = dragged != null && dropTarget != null && acceptsDrop(tree, dropTarget, dragged!!)
    var palettePayload by remember { mutableStateOf<PalettePayload?>(null) }
    var paletteReference by remember { mutableStateOf<SlotRef?>(null) }
    val paletteDragTarget = remember(layout, tree, metrics) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                palettePayload = event.templatePayload()?.let(::decodePalettePayload)
            }

            override fun onEntered(event: DragAndDropEvent) = onMoved(event)

            override fun onMoved(event: DragAndDropEvent) {
                val template = palettePayload
                    ?: event.templatePayload()?.let(::decodePalettePayload)
                palettePayload = template
                paletteReference = template?.let { candidate ->
                    targetAt(event)?.takeIf { reference -> paletteAccepts(candidate, reference) }
                }
            }

            override fun onExited(event: DragAndDropEvent) {
                paletteReference = null
            }

            override fun onEnded(event: DragAndDropEvent) {
                palettePayload = null
                paletteReference = null
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                val template = palettePayload
                    ?: event.templatePayload()?.let(::decodePalettePayload)
                    ?: return false
                val reference = paletteReference ?: targetAt(event) ?: return false
                if (!paletteAccepts(template, reference)) return false
                onPaletteDrop(template, reference)
                palettePayload = null
                paletteReference = null
                return true
            }

            private fun targetAt(event: DragAndDropEvent): SlotRef? {
                val local = (event.dropPosition() ?: return null) - canvasOrigin
                val target = dropTargetAt(layout, tree, local, metrics) ?: return null
                return SlotRef(BlockRef(target.ownerId), target.slotIndex, target.index)
            }
        }
    }
    val trashRect = trashOrigin?.let { origin ->
        val pad = with(density) { 12.dp.toPx() }
        androidx.compose.ui.geometry.Rect(
            origin.x - pad,
            origin.y - pad,
            origin.x + trashSize.width + pad,
            origin.y + trashSize.height + pad,
        )
    }
    val gapTarget: DropTarget? = when {
        isDragging && dragged != null && dropAccepted -> dropTarget
        paletteReference != null -> DropTarget(
            paletteReference!!.owner.id,
            paletteReference!!.slotIndex,
            paletteReference!!.index,
        )
        liftedBlock != null -> liftedTarget
        else -> null
    }
    val gapHeight: Float = when {
        gapTarget == null -> 0f
        liftedBlock != null -> liftedBlock!!.let { id ->
            findPlaced(layout.blocks, id)?.rect?.height
        } ?: metrics.barHeight * 2

        paletteReference != null -> metrics.barHeight * 2
        else -> draggedPlaced?.rect?.height ?: metrics.barHeight * 2
    }
    val paintLayout = remember(layout, gapTarget, gapHeight) {
        if (gapTarget == null || gapHeight <= 0f) {
            layout
        } else {
            layoutBlocks(tree, sizer, metrics, collapsedIds, gapTarget, gapHeight)
        }
    }
    val overTrash = isDragging && dragged != null && trashRect?.contains(dragPoint + canvasOrigin) == true
    val slotFocus = focus as? BlockFocus.Slot
    val slotGhost = slotFocus?.let { slot -> focusedGhost(layout, slot) }
    var slotValue by remember(slotFocus) { mutableStateOf(TextFieldValue("")) }
    var slotEditingFor by remember { mutableStateOf<BlockFocus.Slot?>(null) }
    LaunchedEffect(slotFocus) {
        if (slotFocus != slotEditingFor) slotEditingFor = null
    }
    val slotInputOpen = slotInputVisible(slotEditingFor, slotFocus, slotGhost != null)
    val dragRoots = if (draggingRange != null) {
        placedRange(layout.blocks, draggingRange!!)
    } else {
        draggedPlaced?.let { placed -> listOf(placed) } ?: emptyList()
    }
    val fieldTranslation = fieldFocus?.id?.let { id -> inputDragOffset(dragRoots, id, dragOffset) } ?: Offset.Zero
    val slotTranslation = slotFocus?.id?.let { id -> inputDragOffset(dragRoots, id, dragOffset) } ?: Offset.Zero
    fun draggingSkipIds(): Set<BlockId> {
        val range = draggingRange ?: return dragged?.let { setOf(it) } ?: emptySet()
        return placedRange(layout.blocks, range).map { placed -> placed.block.id }.toSet()
    }
    val clipboardManager = LocalClipboardManager.current
    fun copyBlockToSystemClipboard(id: BlockId) {
        val block = tree.block(id) ?: return
        clipboardManager.setText(AnnotatedString(blockText(block)))
    }
    fun pasteFromSystemClipboard(): Boolean {
        val text = clipboardManager.getText()?.text?.takeIf { it.isNotBlank() } ?: return false
        return when (val payload = decodePalettePayload(text)) {
            is PalettePayload.Template -> onInsertTemplateAtFocus(payload.template)
            is PalettePayload.Parked -> onPasteTextAtFocus(payload.text)
            null -> onPasteTextAtFocus(text)
        }
    }
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val zoomScope = androidx.compose.runtime.rememberCoroutineScope()
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(layout, focus?.id) {
        val placed = focus?.id?.let { id -> findPlaced(layout.blocks, id) } ?: return@LaunchedEffect
        val padding = with(density) { 16.dp.toPx() }
        ensureVisible(
            verticalScroll,
            placed.rect.top + padding,
            placed.rect.bottom + padding,
            layout.height + padding * 2,
        )
        ensureVisible(
            horizontalScroll,
            placed.rect.left + padding,
            placed.rect.right + padding,
            layout.width + padding * 2,
        )
    }
    var pendingCommit by remember(fieldFocus) { mutableStateOf(false) }
    val original = remember(fieldFocus) { fieldToken?.text.orEmpty() }
    var fieldWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(fieldFocus) {
        if (fieldFocus != null) {
            fieldWasOpen = true
        } else if (fieldWasOpen) {
            fieldWasOpen = false
            focusRequester.requestFocus()
        }
    }
    fun emit(text: String) {
        val target = fieldFocus ?: return
        onEdit(BlockEdit.SetField(BlockRef(target.id), target.index, text))
    }
    fun commit(): Boolean {
        if (commitWaitsForComposition(value)) {
            pendingCommit = true
            return false
        }
        emit(value.text)
        onCommit()
        return true
    }
    var completionIndex by remember { mutableIntStateOf(0) }
    var completionArmed by remember { mutableStateOf(false) }
    LaunchedEffect(slotValue.text, value.text) {
        completionIndex = 0
        completionArmed = false
    }
    val slotSuggestions = if (slotInputOpen) {
        completionSuggestions(completionSymbols, slotValue.text)
    } else {
        emptyList()
    }
    val fieldSuggestions = if (fieldFocus != null) {
        completionSuggestions(completionSymbols, value.text)
    } else {
        emptyList()
    }
    fun acceptSlotCompletion(name: String) {
        val target = slotFocus ?: return
        slotEditingFor = null
        completionArmed = false
        onReplaceWithText(target.id, target.index, name)
    }
    fun acceptFieldCompletion(name: String) {
        completionArmed = false
        value = TextFieldValue(name)
        commit()
    }
    fun arrow(direction: ArrowDirection): Boolean {
        val selection = value.selection
        val atStart = selection.collapsed && selection.start == 0
        val atEnd = selection.collapsed && selection.start == value.text.length
        return when (val intent = arrowIntent(layout, focus, direction, atStart, atEnd)) {
            ArrowIntent.None -> false
            is ArrowIntent.MoveTo -> {
                if (fieldFocus != null) commit()
                onFocus(intent.target)
                true
            }
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Tab -> {
                        if (fieldFocus != null) commit()
                        onFocus(nextHole(layout, focus, forward = !event.isShiftPressed))
                        true
                    }
                    Key.M -> {
                        if (event.isCtrlPressed || event.isMetaPressed) {
                            false
                        } else {
                            when (val intent = liftIntent(focus)) {
                                LiftIntent.None -> false
                                is LiftIntent.LiftBlock -> {
                                    if (fieldFocus != null) commit()
                                    val targets = legalDropTargets(layout, tree, intent.block)
                                    if (targets.isEmpty()) {
                                        false
                                    } else {
                                        liftedBlock = intent.block
                                        liftedTargets = targets
                                        liftedTarget = stepDropTarget(targets, targetFor(tree, intent.block), forward = true)
                                        onFocus(BlockFocus.Block(intent.block))
                                        true
                                    }
                                }
                            }
                        }
                    }
                    Key.F -> {
                        if (event.isCtrlPressed || event.isMetaPressed) {
                            menuBlock = null
                            findOpen = true
                            true
                        } else {
                            false
                        }
                    }
                    Key.Enter -> when {
                        findOpen && findQuery.isNotBlank() -> {
                            val matches = onSearch(findQuery)
                            if (matches.isEmpty()) {
                                true
                            } else {
                                val forward = !event.isShiftPressed
                                val current = (focus as? BlockFocus.Block)?.id?.takeIf { it in matches }
                                val next = stepMatch(matches, current, forward)
                                findIndex = next?.let { matches.indexOf(it) } ?: 0
                                if (next != null) onFocus(BlockFocus.Block(next))
                                true
                            }
                        }
                        liftedBlock != null -> {
                            val blockId = liftedBlock!!
                            val target = liftedTarget
                            liftedBlock = null
                            liftedTargets = emptyList()
                            liftedTarget = null
                            if (target != null && acceptsDrop(tree, target, blockId)) {
                                onMove(moveFor(target, blockId))
                            }
                            true
                        }
                        else -> when (val intent = enterIntent(focus)) {
                        EnterIntent.None -> false
                        EnterIntent.Commit -> {
                            if (completionArmed && fieldSuggestions.isNotEmpty()) {
                                acceptFieldCompletion(
                                    fieldSuggestions[completionIndex.coerceIn(0, fieldSuggestions.lastIndex)],
                                )
                            } else if (commit()) {
                                onSplit(value.selection.start)
                            }
                            true
                        }
                        is EnterIntent.InsertAfter -> {
                            onInsertAfter(intent.block)
                            true
                        }
                        is EnterIntent.InsertInto -> {
                            when {
                                completionArmed && slotInputOpen && slotSuggestions.isNotEmpty() ->
                                    acceptSlotCompletion(
                                        slotSuggestions[completionIndex.coerceIn(0, slotSuggestions.lastIndex)],
                                    )
                                !slotInputOpen -> slotFocus?.let { slotEditingFor = it }
                                commitWaitsForComposition(slotValue) -> Unit
                                slotFocus != null && slotValue.text.isNotEmpty() -> {
                                    slotEditingFor = null
                                    onReplaceWithText(slotFocus.id, slotFocus.index, slotValue.text)
                                }
                                else -> {
                                    slotEditingFor = null
                                    onInsertInto(intent.owner, intent.slot)
                                }
                            }
                            true
                        }
                        }
                    }
                    Key.F10 -> {
                        if (event.isShiftPressed) {
                            when (val intent = contextIntent(focus)) {
                                ContextIntent.None -> false
                                is ContextIntent.OpenBlock -> {
                                    if (fieldFocus != null) commit()
                                    menuBlock = intent.block
                                    menuOffer = onWrapOffer(intent.block)
                                    val placed = findPlaced(layout.blocks, intent.block)
                                    menuAnchor = placed?.rect?.topLeft ?: Offset.Zero
                                    true
                                }
                            }
                        } else {
                            false
                        }
                    }
                    Key.Equals -> {
                        if ((event.isCtrlPressed || event.isMetaPressed) && !event.isShiftPressed) {
                            zoom = CanvasZoom.scaled(zoom, 1.1f)
                            true
                        } else {
                            false
                        }
                    }
                    Key.Minus -> {
                        if (event.isCtrlPressed || event.isMetaPressed) {
                            zoom = CanvasZoom.scaled(zoom, 0.9f)
                            true
                        } else {
                            false
                        }
                    }
                    Key.Zero -> {
                        if (event.isCtrlPressed || event.isMetaPressed) {
                            zoom = CanvasZoom.DEFAULT
                            true
                        } else {
                            false
                        }
                    }
                    Key.DirectionDown -> if (event.isShiftPressed && liftedBlock == null) {
                        if (fieldFocus != null) commit()
                        onExtendSelection(true)
                        true
                    } else if (liftedBlock != null) {
                        liftedTarget = stepDropTarget(liftedTargets, liftedTarget, forward = true)
                        true
                    } else if (slotInputOpen && slotSuggestions.isNotEmpty()) {
                        completionArmed = true
                        completionIndex = (completionIndex + 1) % slotSuggestions.size
                        true
                    } else if (fieldFocus != null && fieldSuggestions.isNotEmpty()) {
                        completionArmed = true
                        completionIndex = (completionIndex + 1) % fieldSuggestions.size
                        true
                    } else {
                        arrow(ArrowDirection.Down)
                    }
                    Key.DirectionUp -> if (event.isShiftPressed && liftedBlock == null) {
                        if (fieldFocus != null) commit()
                        onExtendSelection(false)
                        true
                    } else if (liftedBlock != null) {
                        liftedTarget = stepDropTarget(liftedTargets, liftedTarget, forward = false)
                        true
                    } else if (slotInputOpen && slotSuggestions.isNotEmpty()) {
                        completionArmed = true
                        completionIndex = (completionIndex - 1 + slotSuggestions.size) % slotSuggestions.size
                        true
                    } else if (fieldFocus != null && fieldSuggestions.isNotEmpty()) {
                        completionArmed = true
                        completionIndex = (completionIndex - 1 + fieldSuggestions.size) % fieldSuggestions.size
                        true
                    } else {
                        arrow(ArrowDirection.Up)
                    }
                    Key.DirectionLeft -> if (liftedBlock != null) {
                        liftedTarget = stepDropTarget(liftedTargets, liftedTarget, forward = false)
                        true
                    } else {
                        arrow(ArrowDirection.Left)
                    }
                    Key.DirectionRight -> if (liftedBlock != null) {
                        liftedTarget = stepDropTarget(liftedTargets, liftedTarget, forward = true)
                        true
                    } else {
                        arrow(ArrowDirection.Right)
                    }
                    Key.Backspace, Key.Delete -> if (selectionRangeOffer() != null) {
                        onDeleteRange()
                        true
                    } else when (val intent = deleteIntent(focus)) {
                        DeleteIntent.None -> when (val preceding = backspaceIntent(layout, focus, value.text)) {
                            BackspaceIntent.None -> false
                            is BackspaceIntent.DeletePreceding -> {
                                onDelete(preceding.block)
                                true
                            }
                        }
                        is DeleteIntent.DeleteBlock -> {
                            onDelete(intent.block)
                            true
                        }
                    }
                    Key.Z -> {
                        if (!(event.isCtrlPressed || event.isMetaPressed)) {
                            false
                        } else {
                            when (undoIntent(focus, event.isShiftPressed)) {
                                UndoIntent.None -> false
                                UndoIntent.Undo -> {
                                    onUndo()
                                    true
                                }
                                UndoIntent.Redo -> {
                                    onRedo()
                                    true
                                }
                            }
                        }
                    }
                    Key.A -> {
                        if (!(event.isCtrlPressed || event.isMetaPressed)) {
                            false
                        } else {
                            when (selectAllIntent(focus)) {
                                SelectAllIntent.None -> false
                                SelectAllIntent.SelectDocument -> {
                                    onSelectAll()
                                    true
                                }
                            }
                        }
                    }
                    Key.D -> {
                        if (!(event.isCtrlPressed || event.isMetaPressed)) {
                            false
                        } else {
                            when (val intent = duplicateIntent(focus)) {
                                DuplicateIntent.None -> false
                                is DuplicateIntent.DuplicateBlock -> {
                                    if (fieldFocus != null) commit()
                                    onDuplicate(intent.block)
                                    true
                                }
                            }
                        }
                    }
                    Key.C -> {
                        if (!(event.isCtrlPressed || event.isMetaPressed)) {
                            false
                        } else {
                            when (val intent = clipboardIntent(focus, ClipboardAction.Copy)) {
                                ClipboardIntent.None -> false
                                is ClipboardIntent.CopyBlock -> {
                                    copyBlockToSystemClipboard(intent.block)
                                    onCopy(intent.block)
                                    true
                                }
                                else -> false
                            }
                        }
                    }
                    Key.X -> {
                        if (!(event.isCtrlPressed || event.isMetaPressed)) {
                            false
                        } else {
                            when (val intent = clipboardIntent(focus, ClipboardAction.Cut)) {
                                ClipboardIntent.None -> false
                                is ClipboardIntent.CutBlock -> {
                                    if (fieldFocus != null) commit()
                                    copyBlockToSystemClipboard(intent.block)
                                    onCut(intent.block)
                                    true
                                }
                                else -> false
                            }
                        }
                    }
                    Key.V -> {
                        if (!(event.isCtrlPressed || event.isMetaPressed)) {
                            false
                        } else {
                            when (val intent = clipboardIntent(focus, ClipboardAction.Paste)) {
                                ClipboardIntent.None -> false
                                is ClipboardIntent.Paste -> {
                                    if (fieldFocus != null) commit()
                                    val after = intent.block
                                    val slot = intent.slot
                                    when {
                                        after != null && canPasteAfterBlock(after) -> {
                                            onPasteAfter(after)
                                            true
                                        }
                                        slot != null && canPasteIntoBlock(slot.first, slot.second) -> {
                                            onPasteInto(slot.first, slot.second)
                                            true
                                        }
                                        else -> pasteFromSystemClipboard()
                                    }
                                }
                                else -> false
                            }
                        }
                    }
                    Key.Escape -> if (findOpen) {
                        findOpen = false
                        true
                    } else if (liftedBlock != null) {
                        liftedBlock = null
                        liftedTargets = emptyList()
                        liftedTarget = null
                        true
                    } else if (completionArmed) {
                        completionArmed = false
                        completionIndex = 0
                        true
                    } else when (escapeIntent(focus, selection != null)) {
                        EscapeIntent.RevertField -> {
                            pendingCommit = false
                            emit(original)
                            onCommit()
                            slotValue = TextFieldValue("")
                            onFocus(null)
                            true
                        }
                        EscapeIntent.ClearSelection -> {
                            onClearSelection()
                            true
                        }
                        EscapeIntent.ClearFocus -> {
                            slotValue = TextFieldValue("")
                            onFocus(null)
                            true
                        }
                    }
                    else -> false
                }
            }
            .onSizeChanged { size -> viewportSize = size }
            .verticalScroll(verticalScroll)
            .horizontalScroll(horizontalScroll)
            .padding(16.dp),
    ) {
        val width = with(density) { paintLayout.width.toDp().coerceAtLeast(1.dp) }
        val height = with(density) { paintLayout.height.toDp().coerceAtLeast(1.dp) }
        Box {
            Canvas(
                modifier = Modifier
                    .size(width = width, height = height)
                    .onGloballyPositioned { coordinates ->
                        canvasOrigin = coordinates.positionInRoot()
                    }
                    .pointerInput(layout, tree) {
                        detectTapGestures(
                            onTap = { point ->
                                focusRequester.requestFocus()
                                val append = appendAt(layout, point)
                                if (append != null) {
                                    onAppendInto(append.blockId, append.slotIndex)
                                    onFocus(BlockFocus.Slot(append.blockId, append.slotIndex))
                                } else {
                                    val target = focusAt(layout, point)
                                    if (target is BlockFocus.Slot) slotEditingFor = target
                                    onFocus(target)
                                }
                            },
                            onLongPress = { point ->
                                val target = focusAt(layout, point)
                                val blockId = when (target) {
                                    is BlockFocus.Block -> target.id
                                    is BlockFocus.Field -> target.id
                                    else -> null
                                }
                                if (blockId != null) {
                                    focusRequester.requestFocus()
                                    onFocus(BlockFocus.Block(blockId))
                                    menuBlock = blockId
                                    menuOffer = onWrapOffer(blockId)
                                    menuAnchor = point
                                }
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { centroid, _, pinchZoom, _ ->
                            if (pinchZoom != 1f) {
                                val next = CanvasZoom.anchored(
                                    zoom = zoom,
                                    factor = pinchZoom,
                                    centroid = centroid,
                                    scroll = Offset(
                                        horizontalScroll.value.toFloat(),
                                        verticalScroll.value.toFloat(),
                                    ),
                                    contentSize = androidx.compose.ui.geometry.Size(
                                        paintLayout.width,
                                        paintLayout.height,
                                    ),
                                    onScroll = { x, y ->
                                        zoomScope.launch {
                                            horizontalScroll.scrollTo(x.toInt())
                                            verticalScroll.scrollTo(y.toInt())
                                        }
                                    },
                                    setZoom = { candidate -> zoom = candidate },
                                )
                                if (next != zoom) {
                                }
                            }
                        }
                    }
                    .pointerInput(layout) {
                        detectDragGestures(
                            onDragStart = { point ->
                                val picked = focusAt(layout, point)?.id
                                val isFileHeader = picked != null && picked == tree.root.id
                                val onAppend = appendAt(layout, point) != null
                                val range = selectionRangeOffer()
                                draggingRange = if (isFileHeader || onAppend) {
                                    null
                                } else {
                                    range?.takeIf { candidate ->
                                        picked != null &&
                                            placedRange(layout.blocks, candidate).any { placed ->
                                                placed.block.id == picked
                                            }
                                    }
                                }
                                dragged = if (isFileHeader || onAppend) null else draggingRange?.first ?: picked
                                dragOrigin = point
                                dragPoint = point
                                isDragging = true
                            },
                            onDrag = { change, delta ->
                                if (dragged == null) return@detectDragGestures
                                change.consume()
                                dragPoint += delta
                            },
                            onDragEnd = {
                                val id = dragged
                                val range = draggingRange
                                val over = trashRect?.contains(dragPoint + canvasOrigin) == true
                                isDragging = false
                                dragged = null
                                draggingRange = null
                                if (range != null) {
                                    if (over) {
                                        onDeleteRange()
                                    } else {
                                        val target = dropTargetAt(layout, tree, dragPoint, metrics)
                                        if (target != null && acceptsDrop(tree, target, range.first)) {
                                            onMoveRange(
                                                range,
                                                SlotRef(BlockRef(target.ownerId), target.slotIndex, target.index),
                                            )
                                        }
                                    }
                                } else if (id != null && over) {
                                    onDelete(id)
                                } else {
                                    val target = dropTargetAt(layout, tree, dragPoint, metrics)
                                    if (id != null && target != null && acceptsDrop(tree, target, id)) {
                                        onMove(moveFor(target, id))
                                    } else if (id != null && !over) {
                                        onPark(id)
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                dragged = null
                                draggingRange = null
                            },
                        )
                    }
                    .dragAndDropTarget(
                        shouldStartDragAndDrop = { event -> event.templatePayload() != null },
                        target = paletteDragTarget,
                    ),
            ) {
                val editing = fieldFocus
                val visible = visibleContentRect(
                    horizontalScroll.value,
                    verticalScroll.value,
                    viewportSize.width,
                    viewportSize.height,
                    with(density) { 16.dp.toPx() },
                    CULL_MARGIN,
                )
                if (background != CanvasBackground.None) {
                    paintCanvasGuides(background, visible, palette, metrics)
                }
                val compatible = compatibleGhosts(paintLayout) { ghost ->
                    when {
                        dragged != null -> ghostAccepts(tree, ghost, dragged!!)
                        palettePayload != null -> paletteAccepts(
                            palettePayload!!,
                            SlotRef(BlockRef(ghost.blockId), ghost.slotIndex, 0),
                        )

                        else -> false
                    }
                }
                val compatibleSet = compatible.toSet()
                paintLayout.blocks.forEach { block ->
                    paintBlock(
                        block,
                        focus,
                        editing,
                        palette,
                        measurer,
                        textStyles,
                        metrics,
                        skipIds = if (isDragging) draggingSkipIds() else emptySet(),
                        visible = visible,
                        highlightedGhosts = compatibleSet,
                    )
                }
                val keyboardTarget = liftedTarget
                if (isDragging && dragged != null && overTrash) {
                } else if (keyboardTarget != null) {
                    val marker = insertionRectFor(layout, tree, keyboardTarget, metrics)
                    if (marker != null) {
                        val liftedHeight = liftedBlock?.let { id ->
                            findPlaced(layout.blocks, id)?.rect?.height
                        } ?: metrics.barHeight * 2
                        drawInsertionSilhouette(marker, liftedHeight, palette, metrics)
                    }
                } else if (paletteReference != null) {
                    val reference = paletteReference!!
                    val marker = insertionRectFor(
                        layout,
                        tree,
                        DropTarget(reference.owner.id, reference.slotIndex, reference.index),
                        metrics,
                    )
                    if (marker != null) {
                        drawInsertionSilhouette(marker, metrics.barHeight * 2, palette, metrics)
                    }
                } else if (isDragging && dragged != null && dropTarget != null && dropAccepted) {
                    val marker = insertionRectFor(layout, tree, dropTarget!!, metrics)
                    if (marker != null) {
                        drawInsertionSilhouette(
                            marker,
                            draggedPlaced?.rect?.height ?: metrics.barHeight * 2,
                            palette,
                            metrics,
                        )
                    }
                }
                if (isDragging && draggedPlaced != null) {
                    translate(left = dragOffset.x, top = dragOffset.y) {
                        val range = draggingRange
                        if (range != null) {
                            placedRange(layout.blocks, range).forEach { placed ->
                                paintDragged(placed, palette, measurer, textStyles, metrics)
                            }
                        } else {
                            paintDragged(draggedPlaced!!, palette, measurer, textStyles, metrics)
                        }
                    }
                }
                val selected = selection?.let { blocksInSelection(layout, it).toSet() }.orEmpty()
                if (selected.isNotEmpty()) {
                    layout.blocks.forEach { block -> tintSelection(block, selected, palette, metrics, visible) }
                }
                paintLayout.ghost?.let { ghost ->
                    val highlighted = focus?.let { it == BlockFocus.Slot(ghost.blockId, ghost.slotIndex) } == true ||
                        ghost in compatibleSet
                    paintGhost(ghost, highlighted, palette, measurer, textStyles, metrics)
                }
            }
            SemanticOverlay(
                layout = layout,
                visible = visibleContentRect(
                    horizontalScroll.value,
                    verticalScroll.value,
                    viewportSize.width,
                    viewportSize.height,
                    with(density) { 16.dp.toPx() },
                    CULL_MARGIN,
                ),
                onFocus = { next ->
                    if (next is BlockFocus.Slot) slotEditingFor = next
                    onFocus(next)
                },
                onContextMenu = { id ->
                    onFocus(BlockFocus.Block(id))
                    menuBlock = id
                    menuOffer = onWrapOffer(id)
                    val placed = findPlaced(layout.blocks, id)
                    menuAnchor = placed?.rect?.topLeft ?: Offset.Zero
                    true
                },
            )
            if (slotInputOpen && slotGhost != null) {
                SlotInput(
                    ghost = slotGhost,
                    translation = slotTranslation,
                    value = slotValue,
                    textHeight = textHeight,
                    onValueChange = { next -> slotValue = next },
                    palette = palette,
                    metrics = metrics,
                    textStyle = textStyles.getValue(BlockTextRole.Hint),
                    suggestions = slotSuggestions,
                    selectedSuggestion = completionIndex.coerceIn(0, (slotSuggestions.size - 1).coerceAtLeast(0)),
                    onPickSuggestion = { name -> acceptSlotCompletion(name) },
                )
            }
            if (fieldFocus != null && fieldToken != null) {
                FieldInput(
                    target = fieldFocus,
                    token = fieldToken,
                    translation = fieldTranslation,
                    value = value,
                    textHeight = textHeight,
                    onValueChange = { next ->
                        value = next
                        val text = fieldEmission(next)
                        if (text != null) {
                            emit(text)
                            if (pendingCommit) {
                                pendingCommit = false
                                onCommit()
                            }
                        }
                    },
                    palette = palette,
                    metrics = metrics,
                    textStyle = textStyles.getValue(fieldToken.textRole),
                    suggestions = fieldSuggestions,
                    selectedSuggestion = completionIndex.coerceIn(0, (fieldSuggestions.size - 1).coerceAtLeast(0)),
                    onPickSuggestion = { name -> acceptFieldCompletion(name) },
                )
            }
        }
    }
    if (findOpen) {
        val matches = onSearch(findQuery)
        findBarContent(
            FindBarState(
                query = findQuery,
                onQuery = { next ->
                    findQuery = next
                    findIndex = 0
                },
                matchCount = matches.size,
                matchIndex = if (matches.isEmpty()) 0 else findIndex + 1,
                onNext = {
                    if (matches.isNotEmpty()) {
                        val current = (focus as? BlockFocus.Block)?.id?.takeIf { it in matches }
                        val next = stepMatch(matches, current, forward = true)
                        findIndex = next?.let { matches.indexOf(it) } ?: 0
                        if (next != null) onFocus(BlockFocus.Block(next))
                    }
                },
                onPrevious = {
                    if (matches.isNotEmpty()) {
                        val current = (focus as? BlockFocus.Block)?.id?.takeIf { it in matches }
                        val next = stepMatch(matches, current, forward = false)
                        findIndex = next?.let { matches.indexOf(it) } ?: 0
                        if (next != null) onFocus(BlockFocus.Block(next))
                    }
                },
                onClose = { findOpen = false },
            ),
        )
    }
    val menuFor = menuBlock
    if (menuFor != null) {
        BlockContextMenu(
            anchor = menuAnchor,
            wrapTemplates = menuOffer,
            canDuplicate = canDuplicateBlock(menuFor),
            canDelete = canDeleteBlock(menuFor),
            canCopy = true,
            canCut = canDeleteBlock(menuFor),
            canPaste = canPasteAfterBlock(menuFor) || clipboardManager.hasText(),
            canCollapse = tree.block(menuFor)?.slots?.any { slot -> slot.children.isNotEmpty() } == true,
            canNote = canAddNoteBlock(menuFor),
            onAddNote = {
                menuBlock = null
                if (fieldFocus != null) commit()
                onAddNote(menuFor)
            },
            collapsed = menuFor in collapsedIds,
            onToggleCollapse = {
                menuBlock = null
                val wasCollapsed = menuFor in collapsedIds
                collapsedIds = if (wasCollapsed) collapsedIds - menuFor else collapsedIds + menuFor
                if (!wasCollapsed) {
                    val current = focus
                    val owner = tree.block(menuFor)!!
                    if (current != null && current.id != menuFor && owner.containsBlock(current.id)) {
                        onFocus(BlockFocus.Block(menuFor))
                    }
                }
            },
            rangeWrapTemplates = if (selectionRangeOffer() != null) onWrapOffer(menuFor) else emptyList(),
            canDeleteRange = selectionRangeOffer() != null,
            onDismiss = { menuBlock = null },
            onDuplicate = {
                menuBlock = null
                onDuplicate(menuFor)
            },
            onDelete = {
                menuBlock = null
                onDelete(menuFor)
            },
            onWrap = { template ->
                menuBlock = null
                if (fieldFocus != null) commit()
                onWrap(menuFor, template)
            },
            onCopy = {
                menuBlock = null
                copyBlockToSystemClipboard(menuFor)
                onCopy(menuFor)
            },
            onCut = {
                menuBlock = null
                if (fieldFocus != null) commit()
                copyBlockToSystemClipboard(menuFor)
                onCut(menuFor)
            },
            onPaste = {
                menuBlock = null
                if (fieldFocus != null) commit()
                if (canPasteAfterBlock(menuFor)) {
                    onPasteAfter(menuFor)
                } else {
                    pasteFromSystemClipboard()
                }
            },
            onDeleteRange = {
                menuBlock = null
                onDeleteRange()
            },
            onWrapRange = { template ->
                menuBlock = null
                if (fieldFocus != null) commit()
                onWrapRange(template)
            },
        )
    }
    if (isDragging && dragged != null) {
        TrashZone(
            highlighted = overTrash,
            onMeasured = { origin, size ->
                trashOrigin = origin
                trashSize = size
            },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
        )
    }
    ZoomControls(
        onZoomIn = { zoom = CanvasZoom.scaled(zoom, 1.1f) },
        onZoomOut = { zoom = CanvasZoom.scaled(zoom, 0.9f) },
        onReset = { zoom = CanvasZoom.DEFAULT },
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 18.dp),
    )
    }
}

@Composable
private fun ZoomControls(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        ZoomButton(label = "Zoom in", onClick = onZoomIn) { tint ->
            Canvas(Modifier.size(16.dp)) {
                val u = size.minDimension / 24f
                val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 5f * u), Offset(12f * u, 19f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
        ZoomButton(label = "Zoom out", onClick = onZoomOut) { tint ->
            Canvas(Modifier.size(16.dp)) {
                val u = size.minDimension / 24f
                drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
            }
        }
        ZoomButton(label = "Reset zoom", onClick = onReset) { tint ->
            Canvas(Modifier.size(16.dp)) {
                val u = size.minDimension / 24f
                drawRect(
                    color = tint,
                    topLeft = Offset(6f * u, 6f * u),
                    size = androidx.compose.ui.geometry.Size(12f * u, 12f * u),
                    style = Stroke(width = 1.8f * u),
                )
            }
        }
    }
}

@Composable
private fun ZoomButton(
    label: String,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Button
            },
    ) {
        Box(contentAlignment = Alignment.Center) { icon(MaterialTheme.colorScheme.onSurface) }
    }
}


@Composable
private fun BlockContextMenu(
    anchor: Offset,
    wrapTemplates: List<BlockTemplate>,
    canDuplicate: Boolean,
    canDelete: Boolean,
    canCopy: Boolean,
    canCut: Boolean,
    canPaste: Boolean,
    canCollapse: Boolean,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    canNote: Boolean,
    onAddNote: () -> Unit,
    rangeWrapTemplates: List<BlockTemplate>,
    canDeleteRange: Boolean,
    onDismiss: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onWrap: (BlockTemplate) -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
    onDeleteRange: () -> Unit,
    onWrapRange: (BlockTemplate) -> Unit,
) {
    Popup(
        alignment = Alignment.TopStart,
        offset = IntOffset(
            x = anchor.x.roundToInt(),
            y = anchor.y.roundToInt(),
        ),
        properties = PopupProperties(focusable = true),
        onDismissRequest = onDismiss,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.width(208.dp).padding(vertical = 6.dp)) {
                if (canCopy) {
                    DropdownMenuItem(text = { Text("Copy") }, onClick = onCopy)
                }
                if (canCut) {
                    DropdownMenuItem(text = { Text("Cut") }, onClick = onCut)
                }
                if (canPaste) {
                    DropdownMenuItem(text = { Text("Paste") }, onClick = onPaste)
                }
                if (canCollapse) {
                    DropdownMenuItem(
                        text = { Text(if (collapsed) "Expand" else "Collapse") },
                        onClick = onToggleCollapse,
                    )
                }
                if (canNote) {
                    DropdownMenuItem(text = { Text("Add note") }, onClick = onAddNote)
                }
                if (canDeleteRange) {
                    DropdownMenuItem(text = { Text("Delete range") }, onClick = onDeleteRange)
                }
                for (template in rangeWrapTemplates) {
                    DropdownMenuItem(
                        text = { Text("Wrap range in ${template.kind.id.substringAfterLast('.')}") },
                        onClick = { onWrapRange(template) },
                    )
                }
                if (canDuplicate) {
                    DropdownMenuItem(
                        text = { Text("Duplicate") },
                        onClick = onDuplicate,
                    )
                }
                for (template in wrapTemplates) {
                    DropdownMenuItem(
                        text = { Text("Wrap in ${template.kind.id.substringAfterLast('.')}") },
                        onClick = { onWrap(template) },
                    )
                }
                if (canDelete) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        onClick = onDelete,
                    )
                }
            }
        }
    }
}

private fun DrawScope.tintSelection(
    block: PlacedBlock,
    selected: Set<BlockId>,
    palette: BlockPalette,
    metrics: BlockMetrics,
    visible: Rect = Rect.Zero,
) {
    if (!visible.overlaps(block.rect)) return
    if (block.block.id in selected) {
        drawPath(silhouetteOf(block, metrics), palette.focusGhost)
    } else {
        block.children.forEach { child -> tintSelection(child, selected, palette, metrics, visible) }
    }
}

private val PlacedBlock.isLiteral: Boolean get() =
    block.kind.id.endsWith("_literal") && !block.kind.id.endsWith("lambda_literal")

private fun PlacedBlock.paintFill(palette: BlockPalette): Color {
    if (isLiteral) return palette.socket
    val base = palette.fill(block.category, block.valueKind, isError)
    return if (block.valueKind != ValueKind.UNKNOWN && !hasMouth) {
        palette.deepened(base, depth)
    } else {
        base
    }
}

private fun DrawScope.paintBlock(
    block: PlacedBlock,
    focus: BlockFocus?,
    editing: BlockFocus.Field?,
    palette: BlockPalette,
    measurer: TextMeasurer,
    textStyles: Map<BlockTextRole, TextStyle>,
    metrics: BlockMetrics,
    skipIds: Set<BlockId> = emptySet(),
    visible: Rect = Rect.Zero,
    highlightedGhosts: Set<PlacedGhost> = emptySet(),
) {
    if (block.block.id in skipIds) return
    if (!visible.overlaps(block.rect)) return
    val fill = block.paintFill(palette)
    val silhouette = silhouetteOf(block, metrics)
    if (focus == BlockFocus.Block(block.block.id)) {
        drawPath(silhouette, palette.focusRing, style = Stroke(width = metrics.grid * 0.55f))
    }
    val raised = block.depth == 0 && !block.isLiteral
    if (raised) {
        withTransform({ translate(0f, metrics.liftShadow) }) {
            drawPath(silhouette, Color.Black.copy(alpha = 0.26f))
        }
    }
    drawPath(silhouette, fill)
    if (raised) bevel(silhouette, block, metrics)
    if (block.isLiteral && block.block.valueKind == ValueKind.TYPE) {
        drawPath(
            silhouette,
            palette.socketText(ValueKind.TYPE).copy(alpha = 0.3f),
            style = Stroke(width = metrics.grid / 4f),
        )
    } else {
        drawPath(silhouette, palette.stroke(fill), style = Stroke(width = metrics.grid * 0.375f))
    }
    val pointedChip = !block.boolean
    block.tokens.forEach { token ->
        paintToken(token, focusedField(focus, token), editing?.let { token.names(it) } == true, fill, pointedChip, palette, measurer, textStyles, metrics)
    }
    block.closingTokens.forEach { token ->
        paintToken(token, focusedField(focus, token), editing?.let { token.names(it) } == true, fill, pointedChip, palette, measurer, textStyles, metrics)
    }
    block.ghost?.let { ghost ->
        val focused = focus == BlockFocus.Slot(ghost.blockId, ghost.slotIndex) || ghost in highlightedGhosts
        paintGhost(ghost, focused, palette, measurer, textStyles, metrics)
    }
    block.children.forEach { child ->
        paintBlock(
            child,
            focus,
            editing,
            palette,
            measurer,
            textStyles,
            metrics,
            skipIds = skipIds,
            visible = visible,
            highlightedGhosts = highlightedGhosts,
        )
    }
    block.append?.let { append ->
        paintAppend(append, focus == BlockFocus.Slot(append.blockId, append.slotIndex), palette, measurer, textStyles, metrics)
    }
}

private fun DrawScope.paintAppend(
    append: PlacedAppend,
    focused: Boolean,
    palette: BlockPalette,
    measurer: TextMeasurer,
    textStyles: Map<BlockTextRole, TextStyle>,
    metrics: BlockMetrics,
) {
    val stroke = Stroke(
        width = metrics.grid / 2f,
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(metrics.grid * 2f, metrics.grid * 1.5f),
        ),
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.18f),
        topLeft = append.rect.topLeft,
        size = append.rect.size,
        cornerRadius = CornerRadius(metrics.corner, metrics.corner),
    )
    if (focused) {
        drawRoundRect(
            color = palette.focusGhost,
            topLeft = append.rect.topLeft,
            size = append.rect.size,
            cornerRadius = CornerRadius(metrics.corner, metrics.corner),
        )
    }
    drawRoundRect(
        color = if (focused) palette.focusRing else palette.ghostBorder,
        topLeft = append.rect.topLeft,
        size = append.rect.size,
        cornerRadius = CornerRadius(metrics.corner, metrics.corner),
        style = stroke,
    )
    val text = measurer.measure("+", textStyles.getValue(BlockTextRole.Hint))
    drawText(
        textLayoutResult = text,
        color = palette.ghostText,
        topLeft = Offset(
            x = append.rect.left + (append.rect.width - text.size.width) / 2f,
            y = append.rect.top + (append.rect.height - text.size.height) / 2f,
        ),
    )
}

private fun focusedField(focus: BlockFocus?, token: PlacedToken): Boolean =
    focus is BlockFocus.Field && focus.id == token.blockId && focus.index == token.fieldIndex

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
    corners.forEachIndexed { index, corner ->
        val entry = before(index)
        path.lineTo(entry.x, entry.y)
        if (corner.radius > 0f) {
            val exit = after(index)
            path.quadraticTo(corner.point.x, corner.point.y, exit.x, exit.y)
        }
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

private fun Offset.stepTowards(target: Offset, distance: Float): Offset {
    val dx = target.x - x
    val dy = target.y - y
    val length = kotlin.math.sqrt(dx * dx + dy * dy)
    if (length == 0f) return this
    return Offset(x + dx / length * distance, y + dy / length * distance)
}

private fun DrawScope.paintToken(
    token: PlacedToken,
    focused: Boolean,
    edited: Boolean,
    fill: Color,
    pointedChip: Boolean,
    palette: BlockPalette,
    measurer: TextMeasurer,
    textStyles: Map<BlockTextRole, TextStyle>,
    metrics: BlockMetrics,
) {
    if (token.chip) {
        val chip = palette.socket
        when {
            token.valueKind == ValueKind.BOOLEAN && pointedChip -> drawPath(hexagonOf(token.rect, metrics), chip)
            token.valueKind == ValueKind.NUMBER ->
                drawRoundRect(chip, topLeft = token.rect.topLeft, size = token.rect.size, cornerRadius = CornerRadius(token.rect.height / 2f, token.rect.height / 2f))
            token.valueKind == ValueKind.STRING || token.valueKind == ValueKind.TYPE ->
                drawRoundRect(chip, topLeft = token.rect.topLeft, size = token.rect.size, cornerRadius = CornerRadius(metrics.grid * 0.75f, metrics.grid * 0.75f))
            else -> drawRoundRect(chip, topLeft = token.rect.topLeft, size = token.rect.size, cornerRadius = CornerRadius(metrics.corner, metrics.corner))
        }
    }
    if (edited) return
    if (focused) {
        drawRoundRect(
            color = palette.focusRing,
            topLeft = Offset(token.rect.left, token.rect.top + metrics.grid / 2f),
            size = Size(metrics.grid / 2f, token.rect.height - metrics.grid),
            cornerRadius = CornerRadius(metrics.grid / 4f, metrics.grid / 4f),
        )
    }
    val inset = if (token.chip) metrics.chipPaddingX else 0f
    val text = measurer.measure(token.text, textStyles.getValue(token.textRole))
    drawText(
        textLayoutResult = text,
        color = when {
            token.chip -> palette.socketText(token.valueKind)
            token.textRole == BlockTextRole.Keyword || token.textRole == BlockTextRole.Name || token.textRole == BlockTextRole.Header -> palette.onBlock
            else -> palette.onBlockDim
        },
        topLeft = Offset(
            x = token.rect.left + inset + token.lead,
            y = token.rect.top + (token.rect.height - text.size.height) / 2f,
        ),
    )
}

internal fun silhouetteRect(line: Rect, height: Float): Rect {
    val grown = maxOf(height, line.height)
    val centerY = line.center.y
    return Rect(line.left, centerY - grown / 2f, line.right, centerY + grown / 2f)
}

private fun DrawScope.drawInsertionSilhouette(rect: Rect, height: Float, palette: BlockPalette, metrics: BlockMetrics) {
    val box = silhouetteRect(rect, height)
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = box.topLeft,
        size = box.size,
        cornerRadius = CornerRadius(metrics.corner, metrics.corner),
    )
    drawRoundRect(
        color = palette.focusRing,
        topLeft = box.topLeft,
        size = box.size,
        cornerRadius = CornerRadius(metrics.corner, metrics.corner),
        style = Stroke(
            width = metrics.grid / 2f,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(metrics.grid * 2f, metrics.grid * 1.5f),
            ),
        ),
    )
}

private fun DrawScope.paintGhost(
    ghost: PlacedGhost,
    focused: Boolean,
    palette: BlockPalette,
    measurer: TextMeasurer,
    textStyles: Map<BlockTextRole, TextStyle>,
    metrics: BlockMetrics,
) {
    val radius = when (ghost.valueKind) {
        ValueKind.NUMBER -> CornerRadius(ghost.rect.height / 2f, ghost.rect.height / 2f)
        ValueKind.STRING, ValueKind.TYPE -> CornerRadius(metrics.grid * 0.75f, metrics.grid * 0.75f)
        ValueKind.OBJECT, ValueKind.ARRAY -> CornerRadius(minOf(ghost.rect.height / 2.4f, metrics.grid * 2f), minOf(ghost.rect.height / 2.4f, metrics.grid * 2f))
        else -> CornerRadius(metrics.corner, metrics.corner)
    }
    if (ghost.boolean) {
        val path = hexagonOf(ghost.rect, metrics)
        drawPath(path, palette.hole)
        if (ghost.valueKind == ValueKind.TYPE) {
            drawPath(path, palette.socket.copy(alpha = 0.5f), style = Stroke(width = metrics.grid * 0.25f))
        }
        if (focused) {
            drawPath(path, palette.focusGhost)
            drawPath(path, palette.focusRing, style = Stroke(width = metrics.grid * 0.55f))
        }
    } else {
        drawRoundRect(
            color = palette.hole,
            topLeft = ghost.rect.topLeft,
            size = ghost.rect.size,
            cornerRadius = radius,
        )
        if (ghost.valueKind == ValueKind.TYPE) {
            drawRoundRect(
                color = palette.socket.copy(alpha = 0.5f),
                topLeft = ghost.rect.topLeft,
                size = ghost.rect.size,
                cornerRadius = radius,
                style = Stroke(width = metrics.grid * 0.25f),
            )
        }
        if (focused) {
            drawRoundRect(
                color = palette.focusGhost,
                topLeft = ghost.rect.topLeft,
                size = ghost.rect.size,
                cornerRadius = radius,
            )
            drawRoundRect(
                color = palette.focusRing,
                topLeft = ghost.rect.topLeft,
                size = ghost.rect.size,
                cornerRadius = radius,
                style = Stroke(width = metrics.grid * 0.55f),
            )
        }
    }
    val text = measurer.measure(ghost.label, textStyles.getValue(BlockTextRole.Hint))
    val pad = metrics.chipPaddingX * 0.875f + if (ghost.boolean) metrics.hexCut else 0f
    drawText(
        textLayoutResult = text,
        color = palette.ghostText.copy(alpha = 0.85f),
        topLeft = Offset(
            x = ghost.rect.left + pad,
            y = ghost.rect.top + (ghost.rect.height - text.size.height) / 2f,
        ),
    )
}

@Composable
private fun SemanticOverlay(
    layout: BlockLayout,
    visible: Rect,
    onFocus: (BlockFocus?) -> Unit,
    onContextMenu: ((BlockId) -> Boolean)? = null,
) {
    val density = LocalDensity.current
    val nodes = remember(layout, visible) {
        semanticNodes(layout).filter { node -> visible.overlaps(node.rect) }
    }
    nodes.forEach { node ->
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(node.rect.left.roundToInt(), node.rect.top.roundToInt())
                }
                .size(
                    width = with(density) { node.rect.width.toDp() },
                    height = with(density) { node.rect.height.toDp() },
                )
                .semantics {
                    contentDescription = node.label
                    onClick(label = "block actions") {
                        onFocus(node.focus)
                        onContextMenu?.invoke(node.focus.id) ?: true
                    }
                },
        )
    }
}

@Composable
private fun FieldInput(
    target: BlockFocus.Field,
    token: PlacedToken,
    translation: Offset,
    value: TextFieldValue,
    textHeight: Int,
    onValueChange: (TextFieldValue) -> Unit,
    palette: BlockPalette,
    metrics: BlockMetrics,
    textStyle: TextStyle,
    suggestions: List<String> = emptyList(),
    selectedSuggestion: Int = 0,
    onPickSuggestion: (String) -> Unit = {},
) {
    val density = LocalDensity.current
    val requester = remember { FocusRequester() }
    val inset = if (token.chip) metrics.chipPaddingX + token.lead else 0f
    val left = token.rect.left + inset + translation.x
    val top = token.rect.top + (token.rect.height - textHeight) / 2f + translation.y
    val width = (token.rect.width - inset * 2f).coerceAtLeast(metrics.minWidth)
    Column(
        modifier = Modifier.offset { IntOffset(left.roundToInt(), top.roundToInt()) },
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle.copy(color = palette.onBlock),
            cursorBrush = SolidColor(palette.focusRing),
            modifier = Modifier
                .width(with(density) { width.toDp() })
                .height(with(density) { textHeight.toDp() })
                .focusRequester(requester),
        )
        if (suggestions.isNotEmpty()) {
            CompletionStrip(suggestions, selectedSuggestion, onPickSuggestion)
        }
    }
    LaunchedEffect(target) { requester.requestFocus() }
}

@Composable
private fun SlotInput(
    ghost: PlacedGhost,
    translation: Offset,
    value: TextFieldValue,
    textHeight: Int,
    onValueChange: (TextFieldValue) -> Unit,
    palette: BlockPalette,
    metrics: BlockMetrics,
    textStyle: TextStyle,
    suggestions: List<String> = emptyList(),
    selectedSuggestion: Int = 0,
    onPickSuggestion: (String) -> Unit = {},
) {
    val density = LocalDensity.current
    val requester = remember { FocusRequester() }
    val left = ghost.rect.left + metrics.chipPaddingX + translation.x
    val top = ghost.rect.top + (ghost.rect.height - textHeight) / 2f + translation.y
    val width = (ghost.rect.width - metrics.chipPaddingX * 2f).coerceAtLeast(metrics.minWidth)
    Column(
        modifier = Modifier.offset { IntOffset(left.roundToInt(), top.roundToInt()) },
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle.copy(color = palette.onBlock),
            cursorBrush = SolidColor(palette.focusRing),
            modifier = Modifier
                .width(with(density) { width.toDp() })
                .height(with(density) { textHeight.toDp() })
                .focusRequester(requester),
        )
        if (suggestions.isNotEmpty()) {
            CompletionStrip(suggestions, selectedSuggestion, onPickSuggestion)
        }
    }
    LaunchedEffect(ghost) { requester.requestFocus() }
}

@Composable
private fun CompletionStrip(suggestions: List<String>, selected: Int, onPick: (String) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 4.dp,
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(6.dp),
        ) {
            suggestions.forEachIndexed { index, name ->
                val picked = index == selected
                Surface(
                    onClick = { onPick(name) },
                    color = if (picked) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (picked) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

private fun blockText(block: BlockNode): String = buildString {
    block.parts.forEach { part ->
        when (part) {
            is BlockPart.Field -> append(part.field.text)
            is BlockPart.Slot -> part.slot.children.forEach { child -> append(blockText(child)) }
        }
    }
}

private fun BlockNode.containsBlock(target: BlockId): Boolean =
    id == target || slots.any { slot -> slot.children.any { child -> child.containsBlock(target) } }

private fun placedRange(blocks: List<PlacedBlock>, range: Pair<BlockId, Int>): List<PlacedBlock> {
    for (block in blocks) {
        val index = block.children.indexOfFirst { child -> child.block.id == range.first }
        if (index >= 0) {
            return block.children.subList(index, minOf(index + range.second, block.children.size))
        }
        val nested = placedRange(block.children, range)
        if (nested.isNotEmpty()) return nested
    }
    return emptyList()
}

private fun findPlaced(blocks: List<PlacedBlock>, id: BlockId): PlacedBlock? {
    for (block in blocks) {
        if (block.block.id == id) return block
        findPlaced(block.children, id)?.let { found -> return found }
    }
    return null
}

private suspend fun ensureVisible(state: ScrollState, start: Float, end: Float, contentLength: Float) {
    if (state.maxValue <= 0) return
    val viewport = contentLength - state.maxValue
    if (viewport <= 0f) return
    val target = when {
        start < state.value -> start
        end > state.value + viewport -> end - viewport
        else -> return
    }
    state.scrollTo(target.toInt().coerceIn(0, state.maxValue))
}

private fun DrawScope.bevel(silhouette: Path, block: PlacedBlock, metrics: BlockMetrics) {
    val edge = metrics.bevelEdge
    val light = Color.White.copy(alpha = 0.24f)
    clipRect(block.rect.left, block.rect.top, block.rect.right, block.rect.top + edge * 1.6f) {
        drawPath(silhouette, light, style = Stroke(width = edge * 2f))
    }
    clipRect(block.rect.left, block.rect.top, block.rect.left + edge * 1.6f, block.rect.bottom) {
        drawPath(silhouette, light.copy(alpha = 0.16f), style = Stroke(width = edge * 2f))
    }
}

private fun DrawScope.paintDragged(
    block: PlacedBlock,
    palette: BlockPalette,
    measurer: TextMeasurer,
    textStyles: Map<BlockTextRole, TextStyle>,
    metrics: BlockMetrics,
) {
    val fill = block.paintFill(palette)
    val silhouette = silhouetteOf(block, metrics)
    withTransform({ translate(0f, metrics.liftShadow) }) {
        drawPath(silhouette, Color.Black.copy(alpha = 0.26f))
    }
    drawPath(silhouette, fill.copy(alpha = 0.85f))
    drawPath(silhouette, palette.stroke(fill).copy(alpha = 0.55f), style = Stroke(width = metrics.grid * 0.5f))
    val pointedChip = !block.boolean
    block.tokens.forEach { token ->
        paintToken(token, focused = false, edited = false, fill, pointedChip, palette, measurer, textStyles, metrics)
    }
    block.closingTokens.forEach { token ->
        paintToken(token, focused = false, edited = false, fill, pointedChip, palette, measurer, textStyles, metrics)
    }
    block.children.forEach { child -> paintDragged(child, palette, measurer, textStyles, metrics) }
}

@Composable
private fun TrashZone(
    highlighted: Boolean,
    onMeasured: (Offset, androidx.compose.ui.geometry.Size) -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = if (highlighted) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    }
    val ink = if (highlighted) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .border(1.dp, ink.copy(alpha = 0.4f), CircleShape)
            .size(56.dp)
            .onGloballyPositioned { coordinates ->
                onMeasured(
                    coordinates.positionInRoot(),
                    androidx.compose.ui.geometry.Size(
                        coordinates.size.width.toFloat(),
                        coordinates.size.height.toFloat(),
                    ),
                )
            },
    ) {
        Canvas(Modifier.size(24.dp)) {
            val u = size.minDimension / 24f
            val stroke = Stroke(width = 1.8f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(ink, Offset(4f * u, 7f * u), Offset(20f * u, 7f * u), strokeWidth = 1.8f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(ink, Offset(9f * u, 7f * u), Offset(10f * u, 20f * u), strokeWidth = 1.8f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(ink, Offset(15f * u, 7f * u), Offset(14f * u, 20f * u), strokeWidth = 1.8f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(ink, Offset(8f * u, 4f * u), Offset(16f * u, 4f * u), strokeWidth = 1.8f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/**
 * What the host's find bar shows: the current query, how many blocks it matches, and the actions.
 */
class FindBarState(
    val query: String,
    val onQuery: (String) -> Unit,
    val matchCount: Int,
    val matchIndex: Int,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onClose: () -> Unit,
)

private val CULL_MARGIN = 256f


/** The guide positions inside [start]..[end]: the multiples of [spacing] the range covers. */
internal fun guidePositions(start: Float, end: Float, spacing: Float): List<Float> {
    if (spacing <= 0f || end <= start) return emptyList()
    val first = kotlin.math.ceil(start / spacing) * spacing
    return buildList {
        var value = first
        while (value <= end) {
            add(value)
            value += spacing
        }
    }
}

private fun DrawScope.paintCanvasGuides(
    background: CanvasBackground,
    visible: Rect,
    palette: BlockPalette,
    metrics: BlockMetrics,
) {
    val spacing = metrics.grid * 6f
    when (background) {
        CanvasBackground.None -> Unit
        CanvasBackground.Dots -> {
            guidePositions(visible.left, visible.right, spacing).forEach { x ->
                guidePositions(visible.top, visible.bottom, spacing).forEach { y ->
                    drawCircle(
                        color = palette.canvasGuide,
                        radius = metrics.grid * 0.6f,
                        center = Offset(x, y),
                    )
                }
            }
        }
        CanvasBackground.Lines -> {
            guidePositions(visible.top, visible.bottom, spacing).forEach { y ->
                drawLine(
                    color = palette.canvasGuide,
                    start = Offset(visible.left, y),
                    end = Offset(visible.right, y),
                    strokeWidth = metrics.grid / 4f,
                )
            }
        }
    }
}

internal fun visibleContentRect(
    scrollX: Int,
    scrollY: Int,
    viewportWidth: Int,
    viewportHeight: Int,
    paddingPx: Float,
    margin: Float,
): Rect {
    val left = scrollX - paddingPx - margin
    val top = scrollY - paddingPx - margin
    return Rect(left, top, left + viewportWidth + margin * 2, top + viewportHeight + margin * 2)
}

private fun Rect.overlaps(other: Rect): Boolean =
    (width == 0f && height == 0f) ||
        (right > other.left && left < other.right && bottom > other.top && top < other.bottom)
