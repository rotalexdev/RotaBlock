package dev.rotalex.rotablock.lang.json

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JsonTemplateSpec : StringSpec({
    "anObjectOffersTheMemberTemplate" {
        val objectBlock = JsonFixture("""{"a": 1}""").topLevel.single()
        val templates = objectBlock.slot().templates
        templates.map { it.insertionText } shouldBe listOf("\"key\": null")
        templates.map { it.kind } shouldBe listOf(JsonKinds.PAIR)
    }
    "anEmptyObjectOffersTheMemberTemplate" {
        val objectBlock = JsonFixture("{}").topLevel.single()
        objectBlock.slot().templates.map { it.insertionText } shouldBe listOf("\"key\": null")
    }
    "anArrayOffersTheElementTemplate" {
        val arrayBlock = JsonFixture("""[1]""").topLevel.single()
        val templates = arrayBlock.slot().templates
        templates.map { it.insertionText } shouldBe listOf("null")
        templates.map { it.kind } shouldBe listOf(JsonKinds.NULL)
    }
    "theRootOffersTheValueTemplate" {
        val root = JsonFixture("""{}""").tree.root
        root.slot().templates.map { it.insertionText } shouldBe listOf("null")
    }
    "aSingularSlotOffersNothing" {
        val member = JsonFixture("""{"a": 1}""").topLevel.single().slot().children.single()
        member.slot().templates shouldBe emptyList()
    }
})


private fun BlockNode.slot() = slots.single()
