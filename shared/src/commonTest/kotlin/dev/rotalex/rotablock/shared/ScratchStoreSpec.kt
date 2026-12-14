package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.SlotCategory
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ScratchStoreSpec : StringSpec({
    "anEmptyLaneEncodesToNothing" {
        encodeLane(emptyList()) shouldBe ""
        decodeLane("").size shouldBe 0
    }

    "aLaneRoundTripsTextsWithSeparatorsAndNewlines" {
        val entries = listOf(
            ParkedEntry("a:b\nc:d", SlotCategory.STATEMENT),
            ParkedEntry("", SlotCategory.EXPRESSION),
            ParkedEntry("return x;", SlotCategory.STATEMENT),
        )

        decodeLane(encodeLane(entries)).map { entry -> entry.text } shouldBe entries.map { entry -> entry.text }
        decodeLane(encodeLane(entries)).map { entry -> entry.category } shouldBe entries.map { entry -> entry.category }
    }

    "malformedLaneTextDecodesToAnEmptyLane" {
        decodeLane("garbage").size shouldBe 0
        decodeLane("9:STATEMENT").size shouldBe 0
        decodeLane("4:NOPE0:").size shouldBe 0
    }

    "lanesRoundTripKeyedByDocument" {
        val lanes = mapOf(
            "/some/path/file.java" to listOf(ParkedEntry("int x;", SlotCategory.DECLARATION)),
            "doc-3" to listOf(ParkedEntry("1", SlotCategory.EXPRESSION), ParkedEntry("2", SlotCategory.EXPRESSION)),
        )

        val decoded = decodeLanes(encodeLanes(lanes))
        decoded.keys shouldBe lanes.keys
        decoded["/some/path/file.java"]?.single()?.text shouldBe "int x;"
        decoded["doc-3"]?.map { entry -> entry.text } shouldBe listOf("1", "2")
    }

    "malformedLanesTextDecodesToNoLanes" {
        decodeLanes("not a lane").size shouldBe 0
        decodeLanes("3:abc").size shouldBe 0
    }
})
