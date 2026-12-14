package dev.rotalex.rotablock.shared

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.ui.block.completionSuggestions

/** One editable facet field of a variable declaration: where it lives and the text it carries. */
internal class VariableField(val blockId: BlockId, val index: Int, val text: String, val end: Int?)

/** The facets a variable form edits on one declaration block; every facet is present only when found. */
internal class VariableFacets(
    val name: VariableField?,
    val type: VariableField?,
    val initializer: SlotRef?,
)

/**
 * The facets of the variable declaration [block], discovered from the projection alone.
 *
 * Name and type are the first editable fields carrying those roles anywhere in the subtree;
 * the initializer is the first slot child in document order that starts at or after the name
 * field's end, which is the value slot in both the Java declarator and the Kotlin property
 * shapes while type and name wrappers fall before it.
 */
internal fun variableFacetsOf(block: BlockNode): VariableFacets {
    fun fieldOf(role: String): VariableField? {
        fun visit(node: BlockNode): VariableField? {
            val index = node.fields.indexOfFirst { field -> field.editable && field.role == role }
            if (index >= 0) {
                val field = node.fields[index]
                return VariableField(node.id, index, field.text, field.range?.end)
            }
            node.slots.forEach { slot ->
                slot.children.forEach { child -> visit(child)?.let { return it } }
            }
            return null
        }
        return visit(block)
    }

    fun initializerOf(from: Int): SlotRef? {
        fun visit(node: BlockNode): SlotRef? {
            node.slots.forEachIndexed { slotIndex, slot ->
                slot.children.forEachIndexed { childIndex, child ->
                    if (child.range.start >= from) {
                        return SlotRef(BlockRef(node.id), slotIndex, childIndex)
                    }
                }
            }
            node.slots.forEach { slot ->
                slot.children.forEach { child -> visit(child)?.let { return it } }
            }
            return null
        }
        return visit(block)
    }

    val name = fieldOf("name")
    val type = fieldOf("type")
    return VariableFacets(name, type, name?.end?.let { end -> initializerOf(end) })
}

/**
 * Where a new variable declaration may be created: the first declaration slot in document order
 * that offers a field or property template, with the child count an append inserts at.
 */
internal class VariableCreationTarget(
    val ownerId: BlockId,
    val slotIndex: Int,
    val template: BlockTemplate,
    val childCount: Int,
)

/**
 * The first [VariableCreationTarget] for a new variable, or `null` when no container offers one.
 *
 * With a function [pageBlock] open, the target is the local template its body offers, so the
 * outline adds the variable to that function; a page whose body offers none keeps the field
 * target below [root].
 */
internal fun variableCreationTarget(root: BlockNode, pageBlock: BlockNode? = null): VariableCreationTarget? {
    if (pageBlock != null) {
        localTarget(pageBlock)?.let { return it }
    }
    return fieldTarget(root)
}

private fun fieldTarget(root: BlockNode): VariableCreationTarget? {
    fun visit(node: BlockNode): VariableCreationTarget? {
        node.slots.forEachIndexed { slotIndex, slot ->
            if (slot.multiple && slot.category == SlotCategory.DECLARATION) {
                slot.templates.firstOrNull { template ->
                    template.kind.id.endsWith("field_declaration") ||
                        template.kind.id.endsWith("property_declaration")
                }?.let { template ->
                    return VariableCreationTarget(node.id, slotIndex, template, slot.children.size)
                }
            }
        }
        node.slots.forEach { slot ->
            slot.children.forEach { child -> visit(child)?.let { return it } }
        }
        return null
    }
    return visit(root)
}

private fun localTarget(pageBlock: BlockNode): VariableCreationTarget? {
    fun visit(node: BlockNode): VariableCreationTarget? {
        node.slots.forEachIndexed { slotIndex, slot ->
            if (slot.multiple && slot.category == SlotCategory.STATEMENT) {
                slot.templates.firstOrNull { template ->
                    template.kind.id.endsWith("local_variable_declaration") ||
                        template.kind.id.endsWith("property_declaration")
                }?.let { template ->
                    return VariableCreationTarget(node.id, slotIndex, template, slot.children.size)
                }
            }
        }
        node.slots.forEach { slot ->
            slot.children.forEach { child -> visit(child)?.let { return it } }
        }
        return null
    }
    return visit(pageBlock)
}

/** The form that edits one variable declaration's name, type and initializer facets. */
@Composable
internal fun VariableFormDialog(store: EditorStore, block: BlockNode, onDismiss: () -> Unit) {
    val facets = remember(block.id) { variableFacetsOf(block) }
    val initialInitializer = remember(block.id, facets.initializer) {
        facets.initializer?.let { reference ->
            val tree = store.snapshot.tree
            val child = tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
                ?.children?.getOrNull(reference.index)
            child?.let { node ->
                store.snapshot.text
                    .substring(node.range.start.coerceIn(0, store.snapshot.text.length), node.range.end.coerceIn(0, store.snapshot.text.length))
            }
        }
    }
    var nameText by remember(block.id) { mutableStateOf(facets.name?.text.orEmpty()) }
    var typeText by remember(block.id) { mutableStateOf(facets.type?.text.orEmpty()) }
    var initializerText by remember(block.id) { mutableStateOf(initialInitializer.orEmpty()) }
    val changed = (facets.name != null && nameText != facets.name.text) ||
        (facets.type != null && typeText != facets.type.text) ||
        (facets.initializer != null && initializerText != initialInitializer.orEmpty())
    val valid = facets.name == null || nameText.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Variable") },
        text = {
            Column {
                if (facets.name != null) {
                    FacetField(
                        label = "Name",
                        value = nameText,
                        onChange = { nameText = it },
                        suggestions = completionSuggestions(store.symbols(), nameText),
                    )
                }
                if (facets.type != null) {
                    FacetField(
                        label = "Type",
                        value = typeText,
                        onChange = { typeText = it },
                        suggestions = completionSuggestions(store.typeSymbols(), typeText),
                    )
                }
                if (facets.initializer != null) {
                    FacetField(
                        label = "Initializer",
                        value = initializerText,
                        onChange = { initializerText = it },
                        suggestions = completionSuggestions(store.symbols(), initializerText),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = changed && valid,
                onClick = {
                    if (facets.name != null && nameText != facets.name.text) {
                        store.edit(BlockEdit.SetField(BlockRef(facets.name.blockId), facets.name.index, nameText))
                        store.commit()
                    }
                    if (facets.type != null && typeText != facets.type.text) {
                        store.edit(BlockEdit.SetField(BlockRef(facets.type.blockId), facets.type.index, typeText))
                        store.commit()
                    }
                    if (facets.initializer != null && initializerText != initialInitializer.orEmpty()) {
                        store.edit(BlockEdit.ReplaceWithText(facets.initializer, initializerText))
                        store.commit()
                    }
                    onDismiss()
                },
            ) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun FacetField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    suggestions: List<String>,
) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true)
    if (suggestions.isNotEmpty()) {
        Row(modifier = androidx.compose.ui.Modifier.horizontalScroll(rememberScrollState())) {
            suggestions.forEach { suggestion ->
                TextButton(onClick = { onChange(suggestion) }) { Text(suggestion) }
            }
        }
    }
}
