package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class ProjectionContextSpec : StringSpec({
    val source = "f(42)"
    val node = DomNode(NodeKind("Call"), TextRange(0, 5), source)
    "exposesTheSourceItProjects" {
        FakeProjectionContext(source).source.toString() shouldBe source
    }
    "readsTheTextOfANode" {
        FakeProjectionContext(source).textOf(node) shouldBe "f(42)"
    }
    "carveReportsTheNodeItInterleaves" {
        val context = FakeProjectionContext(source)
        context.carve(node)
        context.carved shouldBe listOf(node)
    }
    "childProjectsOneNodeInIsolation" {
        val context = FakeProjectionContext(source)
        val block = context.child(node)!!
        context.projected shouldBe listOf(node)
        block.kind shouldBe NodeKind("Call")
    }
    "theFactoriesKeepWhatTheyAreGiven" {
        val context = FakeProjectionContext(source)
        val block = context.block(NodeKind("Leaf"), TextRange(1, 3), emptyList(), node, "leaf", ValueKind.NUMBER)
        block.label shouldBe "leaf"
        block.valueKind shouldBe ValueKind.NUMBER
        block.anchor shouldBeSameInstanceAs node
        val slot = context.slot(SlotCategory.EXPRESSION, listOf(block), true, TextRange(1, 3), ValueKind.NUMBER)
        slot.children shouldBe listOf(block)
        val field = context.field("value", "42", true, TextRange(2, 4))
        (field.editable) shouldBe true
    }
    "eachBlockGetsItsOwnId" {
        val context = FakeProjectionContext(source)
        val first = context.child(node)!!
        val second = context.child(node)!!
        (first.id != second.id) shouldBe true
    }
})
