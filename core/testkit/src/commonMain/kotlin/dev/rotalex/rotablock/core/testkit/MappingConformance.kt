package dev.rotalex.rotablock.core.testkit

import dev.rotalex.rotablock.core.block.BlockMapping
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/**
 * The suite every [BlockMapping] must pass before its language is considered supported.
 *
 * A consumer extends this class in its own test source set and supplies the mapping under test. The suite
 * covers what every mapping owes the engine regardless of language: each kind it decomposes declares the
 * category its blocks will carry, so a slot can decide whether it may hold them.
 */
abstract class MappingConformance : StringSpec() {
    /** The mapping under test. */
    protected abstract fun mapping(): BlockMapping

    init {
        "declaresACategoryForEveryHandledKind" {
            checkDeclaresACategoryForEveryHandledKind()
        }
    }

    /** Fails when the mapping under test handles a kind without declaring its category. */
    protected fun checkDeclaresACategoryForEveryHandledKind() {
        val subject = mapping()
        val missing = subject.handles - subject.categories.keys
        withClue("The mapping handles ${missing.map { it.id }} without declaring a category.") {
            missing.isEmpty() shouldBe true
        }
    }
}
