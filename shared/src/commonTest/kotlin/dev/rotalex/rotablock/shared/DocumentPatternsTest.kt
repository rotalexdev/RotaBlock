package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DocumentPatternsTest {
    private fun hasError(block: BlockNode): Boolean =
        block.isError || block.slots.any { slot -> slot.children.any(::hasError) }

    @Test
    fun everyPatternProjectsWithoutErrors() {
        documentPatterns.forEach { pattern ->
            val store = EditorStore(pattern.text, language = pattern.language)
            assertFalse(hasError(store.snapshot.tree.root), pattern.name)
        }
    }

    @Test
    fun patternsCoverEveryFormat() {
        documentFormats.forEach { language ->
            assertTrue(documentPatterns.any { pattern -> pattern.language == language })
        }
    }
}
