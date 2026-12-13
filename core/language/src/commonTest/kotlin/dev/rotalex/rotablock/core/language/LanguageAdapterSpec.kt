package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.assertions.throwables.shouldThrow

class LanguageAdapterSpec : StringSpec({
    "exposesItsLanguage" {
        adapter.language shouldBe LanguageId("parentheses")

    }
    "returnsAParsedFileForEmptyInput" {
        val parsed = adapter.parse("", 1L)
        parsed.text() shouldBe ""
        parsed.documentVersion shouldBe 1L

    }
    "returnsAParsedFileForMalformedInputInsteadOfThrowing" {
        val parsed = adapter.parse(")((", 3L)
        parsed.text() shouldBe ")(("
        parsed.documentVersion shouldBe 3L

    }
    "marksUnparsableRegionsWithTheErrorKind" {
        val parsed = adapter.parse(")", 1L)
        parsed.root.children.map { it.kind } shouldBe listOf(NodeKind.ERROR)

    }
    "leavesBalancedInputWithoutErrorRegions" {
        adapter.parse("(())", 1L).root.children.isEmpty() shouldBe true

    }
    "resolvesToNullWhenNoAdapterClaimsTheLanguage" {
        val point = ExtensionPoint<LanguageAdapter>("test.adapters")
        point.adapterFor(LanguageId("parentheses")) shouldBe null

    }
    "resolvesToTheOneRegisteredAdapter" {
        val point = ExtensionPoint<LanguageAdapter>("test.adapters")
        point.register(adapter)
        point.adapterFor(LanguageId("parentheses")) shouldBeSameInstanceAs adapter

    }
    "twoAdaptersForOneLanguageFailResolutionInsteadOfTheFirstWinning" {
        val point = ExtensionPoint<LanguageAdapter>("test.adapters")
        point.register(ParenthesisAdapter())
        point.register(ParenthesisAdapter())
        val error = shouldThrow<IllegalStateException> { point.adapterFor(LanguageId("parentheses")) }
        error.message.orEmpty().contains("parentheses") shouldBe true

    }
    "theLanguageAdapterPointCarriesItsId" {
        LANGUAGE_ADAPTER_EP.id shouldBe "language.adapter"

    }
    "coversTheWholeSourceWithItsRoot" {
        val parsed = adapter.parse("(a)", 1L)
        parsed.root.range shouldBe TextRange(0, 3)
        parsed.root.text() shouldBe "(a)"

    }
}) {
    private val adapter = ParenthesisAdapter()




















}


private class ParenthesisAdapter : LanguageAdapter {
    override val language: LanguageId = LanguageId("parentheses")

    override fun parse(source: CharSequence, version: Long): ParsedFile {
        val errors = mutableListOf<DomNode>()
        var depth = 0
        source.forEachIndexed { index, char ->
            when (char) {
                '(' -> depth += 1
                ')' -> if (depth == 0) {
                    errors += DomNode(NodeKind.ERROR, TextRange(index, index + 1), source)
                } else {
                    depth -= 1
                }
            }
        }
        val root = DomNode(NodeKind.ROOT, TextRange(0, source.length), source, errors)
        return ParsedFile(source, version, root)
    }
}
