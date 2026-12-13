package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.assertions.throwables.shouldThrow

class DomNodeSpec : StringSpec({
    "textReturnsTheExactSliceOfItsRange" {
        val node = DomNode(NodeKind.ROOT, TextRange(1, 2), source)
        node.text() shouldBe "a"

    }
    "textOfAnEmptyRangeIsEmpty" {
        DomNode(NodeKind.ROOT, TextRange(2, 2), source).text() shouldBe ""

    }
    "keepsChildrenInSourceOrder" {
        val first = DomNode(NodeKind("Identifier"), TextRange(1, 2), source)
        val second = DomNode(NodeKind("Identifier"), TextRange(3, 4), source)
        val root = DomNode(NodeKind.ROOT, TextRange(0, 5), source, listOf(first, second))
        root.children shouldBe listOf(first, second)

    }
    "assignsItselfAsTheParentOfEachChild" {
        val child = DomNode(NodeKind("Identifier"), TextRange(1, 2), source)
        val root = DomNode(NodeKind.ROOT, TextRange(0, 5), source, listOf(child))
        child.parent shouldBeSameInstanceAs root

    }
    "aDetachedNodeHasNoParent" {
        DomNode(NodeKind.ROOT, TextRange(0, 5), source).parent shouldBe null

    }
    "rejectsARangeBeyondTheSource" {
        shouldThrow<IllegalArgumentException> { DomNode(NodeKind.ROOT, TextRange(0, 6), source) }

    }
    "rejectsAChildOutsideItsOwnRange" {
        val child = DomNode(NodeKind("Identifier"), TextRange(4, 5), source)
        shouldThrow<IllegalArgumentException> {
            DomNode(NodeKind.ROOT, TextRange(0, 3), source, listOf(child))
        }

    }
}) {
    private val source = "(a b)"














}
