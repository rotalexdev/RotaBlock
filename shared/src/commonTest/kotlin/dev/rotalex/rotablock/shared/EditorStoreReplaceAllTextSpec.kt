package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreReplaceAllTextSpec : StringSpec({
    fun hasError(block: BlockNode): Boolean =
        block.isError || block.slots.any { slot -> slot.children.any(::hasError) }
    "applyingNewTextReprojectsAndUndoesInOneStep" {
        val store = EditorStore("""{"a": 1}""")

        store.replaceAllText("{\"b\": [1, 2]}")
        store.snapshot.text shouldBe """{"b": [1, 2]}"""

        store.undo()
        store.snapshot.text shouldBe """{"a": 1}"""
    }
    "malformedTextProjectsErrorsInsteadOfBeingRefused" {
        val store = EditorStore("""{"a": 1}""")

        store.replaceAllText("""{"b": ???}""")

        store.snapshot.text shouldBe """{"b": ???}"""
        (hasError(store.snapshot.tree.root)) shouldBe true
    }
    "applyingTheSameTextChangesNothing" {
        val store = EditorStore("""{"a": 1}""")

        store.replaceAllText("""{"a": 1}""")

        store.snapshot.version shouldBe 1L
    }
})
