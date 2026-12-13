package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.language.DocumentEdit
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class TextEditsSpec : StringSpec({
    "anEditEndingExactlyAtTheLimitIsAccepted" {
        TextEdits.normalize(listOf(DocumentEdit(5, 1, "x")), limit = 6) shouldBe
            listOf(DocumentEdit(5, 1, "x"))
    }

    "anEditPastTheLimitThrows" {
        shouldThrow<IllegalStateException> {
            TextEdits.normalize(listOf(DocumentEdit(5, 2, "x")), limit = 6)
        }
    }

    "adjacentInsertionAndDeletionDoNotOverlap" {
        TextEdits.normalize(listOf(DocumentEdit(3, 2, ""), DocumentEdit(5, 0, "x")), limit = 10) shouldBe
            listOf(DocumentEdit(5, 0, "x"), DocumentEdit(3, 2, ""))
    }

    "overlappingEditsThrow" {
        shouldThrow<IllegalStateException> {
            TextEdits.normalize(listOf(DocumentEdit(2, 3, ""), DocumentEdit(4, 0, "x")), limit = 10)
        }
    }

    "adjacentDeletionsMergeIntoOne" {
        TextEdits.normalize(listOf(DocumentEdit(1, 1, ""), DocumentEdit(2, 1, "")), limit = 10) shouldBe
            listOf(DocumentEdit(1, 2, ""))
    }
})
