package dev.rotalex.rotablock.core.testkit

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.LanguageAdapter
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.ParsedFile
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/**
 * The suite every [LanguageAdapter] must pass before its language is considered supported.
 *
 * A consumer extends this class in its own test source set and supplies the adapter under test. The suite
 * covers what every adapter owes the rest of the framework regardless of grammar: it is total over any
 * text, it reports ranges inside the document in UTF-16 code units, it keeps children ordered and
 * disjoint, it is deterministic, and it marks what it cannot parse with [NodeKind.ERROR].
 */
abstract class AdapterConformance : StringSpec() {
    /** The adapter under test, created fresh for each test. */
    protected abstract fun adapter(): LanguageAdapter

    /** Texts the adapter must parse without failing, in addition to the defaults. */
    protected open fun samples(): List<String> = listOf("", "a", "a\nb", "aé€\uD83D\uDE00z", "\n\n")

    /** Texts the adapter cannot fully parse and must therefore mark with [NodeKind.ERROR]. */
    protected open fun malformedSamples(): List<String> = listOf("???")

    init {
        "parsesEverySampleAtTheRequestedVersion" {
            samples().forEach { sample ->
                val file = adapter().parse(sample, VERSION)
                file.documentVersion shouldBe VERSION
                file.text() shouldBe sample
                file.root.range shouldBe TextRange(0, sample.length)
                file.root.kind shouldBe NodeKind.ROOT
            }
        }

        "keepsEveryNodeRangeInsideTheDocument" {
            everyText().forEach { sample ->
                walk(adapter().parse(sample, VERSION).root).forEach { node ->
                    withClue(
                        "Node ${node.kind.id} has ${node.range} outside a document of ${sample.length} characters.",
                    ) {
                        (node.range.start >= 0 && node.range.end <= sample.length) shouldBe true
                    }
                    node.text() shouldBe sample.substring(node.range.start, node.range.end)
                }
            }
        }

        "ordersChildrenWithoutOverlapAndInsideTheirParent" {
            everyText().forEach { sample ->
                walk(adapter().parse(sample, VERSION).root).forEach { node ->
                    var previousEnd = node.range.start
                    node.children.forEach { child ->
                        withClue("Children of ${node.kind.id} overlap at ${child.range}.") {
                            (child.range.start >= previousEnd) shouldBe true
                        }
                        withClue("Child ${child.kind.id} ends outside its parent ${node.kind.id}.") {
                            (child.range.end <= node.range.end) shouldBe true
                        }
                        previousEnd = child.range.end
                    }
                }
            }
        }

        "keepsUtf16RangesAcrossAstralCharacters" {
            val sample = "a\uD83D\uDE00b"
            val file = adapter().parse(sample, VERSION)
            file.root.range.length shouldBe 4
            walk(file.root).forEach { node ->
                node.text() shouldBe sample.substring(node.range.start, node.range.end)
            }
        }

        "parsesTheSameTextTheSameWayEveryTime" {
            everyText().forEach { sample ->
                val first = dump(adapter().parse(sample, VERSION).root)
                val second = dump(adapter().parse(sample, VERSION).root)
                second shouldBe first
            }
        }

        "marksWhatItCannotParseAsAnError" {
            malformedSamples().forEach { sample ->
                val file = adapter().parse(sample, VERSION)
                file.text() shouldBe sample
                withClue("Malformed text \"$sample\" produced no ${NodeKind.ERROR.id} node.") {
                    walk(file.root).any { it.kind == NodeKind.ERROR } shouldBe true
                }
            }
        }
    }

    private fun everyText(): List<String> = samples() + malformedSamples()

    private fun walk(node: DomNode): List<DomNode> = buildList {
        add(node)
        node.children.forEach { addAll(walk(it)) }
    }

    private fun dump(node: DomNode): String =
        "${node.kind.id}${node.range.start}-${node.range.end}(${node.children.joinToString(",") { dump(it) }})"

    private companion object {
        const val VERSION = 7L
    }
}
