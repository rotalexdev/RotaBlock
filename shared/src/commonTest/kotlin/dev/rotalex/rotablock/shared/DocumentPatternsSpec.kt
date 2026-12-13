package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.withClue

class DocumentPatternsSpec : StringSpec({
    fun hasError(block: BlockNode): Boolean =
        block.isError || block.slots.any { slot -> slot.children.any(::hasError) }
    "everyPatternProjectsWithoutErrors" {
        documentPatterns.forEach { pattern ->
            val store = EditorStore(pattern.text, language = pattern.language)
            withClue(pattern.name) { (hasError(store.snapshot.tree.root)) shouldBe false }
        }
    }
    "patternsCoverEveryFormat" {
        documentFormats.forEach { language ->
            (documentPatterns.any { pattern -> pattern.language == language }) shouldBe true
        }
    }
})
