package dev.rotalex.rotablock.core.testkit

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockProjectionService
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.DocumentEdit
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/**
 * What every implementation of [BlockProjectionService] must satisfy when it compiles an intent.
 *
 * The suite is abstract because the language is the consumer's: it asserts the properties of §7.3 that hold
 * for every language, never the text a particular policy produces. A consumer provides the service and one
 * scenario whose edits cover the variants it supports.
 */
abstract class EditCompilerConformance : StringSpec() {
    /** The service under test. */
    protected abstract fun service(): BlockProjectionService

    /** One projected document and representative intents against it. */
    protected abstract fun scenario(): EditScenario

    /**
     * A projection to compile against, with the text it was projected from.
     *
     * @property text the exact document text [tree] was projected from.
     * @property tree the tree the edits are compiled against.
     * @property edits one intent per variant the language supports.
     */
    class EditScenario(val text: String, val tree: BlockTree, val edits: List<BlockEdit>)

    init {
        "everyCompiledListDescendsByOffset" {
            val fixture = scenario()
            fixture.edits.forEach { edit ->
                val offsets = service().compile(edit, fixture.tree).map { it.offset }
                withClue("An edit list must descend: $edit") {
                    offsets shouldBe offsets.sortedDescending()
                }
            }
        }

        "everyCompiledListIsDisjoint" {
            val fixture = scenario()
            fixture.edits.forEach { edit ->
                val compiled = service().compile(edit, fixture.tree)
                compiled.zipWithNext().forEach { (higher, lower) ->
                    withClue("Spans must not overlap: $lower and $higher") {
                        (lower.offset + lower.oldLength <= higher.offset) shouldBe true
                    }
                }
            }
        }

        "everyCompiledListStaysInsideTheDocument" {
            val fixture = scenario()
            fixture.edits.forEach { edit ->
                service().compile(edit, fixture.tree).forEach { documentEdit ->
                    withClue("An edit must stay inside the document: $documentEdit") {
                        (documentEdit.offset + documentEdit.oldLength <= fixture.text.length) shouldBe true
                    }
                }
            }
        }

        "textOutsideTheEditedRangesIsUntouched" {
            val fixture = scenario()
            fixture.edits.forEach { edit ->
                val compiled = service().compile(edit, fixture.tree)
                if (compiled.isEmpty()) return@forEach
                val start = compiled.minOf { it.offset }
                val end = compiled.maxOf { it.offset + it.oldLength }
                val applied = apply(fixture.text, compiled)
                val suffix = fixture.text.length - end
                applied.substring(0, start) shouldBe fixture.text.substring(0, start)
                applied.substring(applied.length - suffix) shouldBe fixture.text.substring(end)
            }
        }

        "compilingTheSameIntentTwiceYieldsTheSameList" {
            val fixture = scenario()
            fixture.edits.forEach { edit ->
                service().compile(edit, fixture.tree) shouldBe service().compile(edit, fixture.tree)
            }
        }

        "aReferenceThatNoLongerResolvesYieldsNoEdit" {
            val fixture = scenario()
            val stale = BlockEdit.Delete(BlockRef(BlockId("absent")))
            service().compile(stale, fixture.tree).isEmpty() shouldBe true
        }
    }

    private fun apply(text: String, edits: List<DocumentEdit>): String {
        val builder = StringBuilder(text)
        edits.forEach { edit -> builder.replace(edit.offset, edit.offset + edit.oldLength, edit.newText) }
        return builder.toString()
    }
}
