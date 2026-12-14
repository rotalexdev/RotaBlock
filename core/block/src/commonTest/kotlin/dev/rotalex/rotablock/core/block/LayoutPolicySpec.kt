package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class LayoutPolicySpec : StringSpec({
    val element = TextRange(1, 2)
    "theNaivePolicyHasNoSeparatorIndentOrEdits" {
        LayoutPolicy.NONE.separator shouldBe SeparatorStyle.None
        LayoutPolicy.NONE.indent shouldBe IndentStyle.None
        (!LayoutPolicy.NONE.trailingSeparator) shouldBe true
        (LayoutPolicy.NONE.onDelete(element, LayoutContext(element, null, null)).isEmpty()) shouldBe true
        (LayoutPolicy.NONE.onInsert(1, "x", LayoutContext(element, null, null)).isEmpty()) shouldBe true
    }
    "aCustomSeparatorCarriesBothSides" {
        val custom = SeparatorStyle.Custom(leading = ", ", trailing = " -> ")
        custom.leading shouldBe ", "
        custom.trailing shouldBe " -> "
    }
    "anIndentUnitIsPositive" {
        IndentStyle.Spaces(4).unit shouldBe 4
        shouldThrow<IllegalArgumentException> { IndentStyle.Spaces(0) }
    }
    "theContextReportsTheNeighboursItWasGiven" {
        val previous = TextRange(0, 1)
        val next = TextRange(3, 4)
        val context = LayoutContext(element, previous, next)
        context.element shouldBe element
        context.previous shouldBe previous
        context.next shouldBe next
    }
    "aPolicyAnswersForOwnedSyntaxWithAbsoluteEdits" {
        val policy = object : LayoutPolicy {
            override val separator: SeparatorStyle = SeparatorStyle.Comma
            override val trailingSeparator: Boolean = false
            override val indent: IndentStyle = IndentStyle.None
            override fun onDelete(elementRange: TextRange, context: LayoutContext): List<DocumentEdit> =
                listOf(DocumentEdit(elementRange.end, 1, ""))
            override fun onInsert(offset: Int, elementText: String, context: LayoutContext): List<DocumentEdit> =
                listOf(DocumentEdit(offset + elementText.length, 0, ", "))
        }
        val context = LayoutContext(element, null, null)
        policy.onDelete(element, context) shouldBe listOf(DocumentEdit(2, 1, ""))
        policy.onInsert(1, "xy", context) shouldBe listOf(DocumentEdit(3, 0, ", "))
    }
})
