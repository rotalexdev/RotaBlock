package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.assertions.throwables.shouldThrow

class DocumentSpec : StringSpec({
    "copiesItsTextAndStartsAtVersionZero" {
        val source = StringBuilder("abc")
        val document = Document(source)
        source.append("def")
        document.text.toString() shouldBe "abc"
        document.length shouldBe 3
        document.version shouldBe 0L

    }
    "rejectsNegativeVersion" {
        shouldThrow<IllegalArgumentException> { Document("abc", -1L) }

    }
    "lengthCountsUtf16CodeUnits" {
        Document("a\uD83D\uDE00").length shouldBe 3
        Document("é").length shouldBe 1

    }
    "editReturnsTheNextVersionAndLeavesThePreviousOneIntact" {
        val document = Document("abc")
        val edited = document.edit(listOf(DocumentEdit(1, 1, "XY")))
        edited.text.toString() shouldBe "aXYc"
        edited.version shouldBe 1L
        document.text.toString() shouldBe "abc"
        document.version shouldBe 0L

    }
    "editAppliesSeveralDisjointEditsInAscendingOrder" {
        val edited = Document("abcdef").edit(
            listOf(
                DocumentEdit(4, 2, "Z"),
                DocumentEdit(0, 1, "A"),
            ),
        )
        edited.text.toString() shouldBe "AbcdZ"

    }
    "editAppliesAnInsertionAndADeletionThatTouch" {
        val edited = Document("abc").edit(
            listOf(
                DocumentEdit(1, 2, ""),
                DocumentEdit(3, 0, "!"),
            ),
        )
        edited.text.toString() shouldBe "a!"

    }
    "editRejectsAnOutOfBoundsBatchWithoutApplyingIt" {
        val document = Document("abc")
        shouldThrow<IllegalArgumentException> {
            document.edit(
                listOf(
                    DocumentEdit(0, 1, "X"),
                    DocumentEdit(2, 5, "Y"),
                ),
            )
        }
        document.text.toString() shouldBe "abc"

    }
    "editRejectsOverlappingEdits" {
        shouldThrow<IllegalArgumentException> {
            Document("abcdef").edit(
                listOf(
                    DocumentEdit(0, 3, "X"),
                    DocumentEdit(2, 2, "Y"),
                ),
            )
        }

    }
    "editRejectsTwoInsertionsAtTheSameOffset" {
        shouldThrow<IllegalArgumentException> {
            Document("abc").edit(
                listOf(
                    DocumentEdit(1, 0, "X"),
                    DocumentEdit(1, 0, "Y"),
                ),
            )
        }

    }
    "emptyBatchStillAdvancesTheVersion" {
        val edited = Document("abc").edit(emptyList())
        edited.text.toString() shouldBe "abc"
        edited.version shouldBe 1L

    }
    "sliceReturnsTheCoveredText" {
        Document("abcde").slice(TextRange(1, 4)) shouldBe "bcd"
        Document("abcde").slice(TextRange(5, 5)) shouldBe ""

    }
    "sliceRejectsARangePastTheEnd" {
        shouldThrow<IllegalArgumentException> { Document("abc").slice(TextRange(1, 4)) }

    }
    "lineOfCountsLineFeedsBeforeTheOffset" {
        val document = Document("ab\ncd\n")
        document.lineOf(0) shouldBe 0
        document.lineOf(2) shouldBe 0
        document.lineOf(3) shouldBe 1
        document.lineOf(5) shouldBe 1
        document.lineOf(6) shouldBe 2

    }
    "lineOfRejectsAnOffsetOutsideTheDocument" {
        shouldThrow<IllegalArgumentException> { Document("abc").lineOf(4) }
        shouldThrow<IllegalArgumentException> { Document("abc").lineOf(-1) }

    }
    "offsetOfCombinesLineStartAndColumn" {
        val document = Document("ab\ncd\n")
        document.offsetOf(0, 0) shouldBe 0
        document.offsetOf(1, 0) shouldBe 3
        document.offsetOf(1, 2) shouldBe 5
        document.offsetOf(2, 0) shouldBe 6

    }
    "offsetOfRejectsAnUnknownLineOrAColumnPastTheEnd" {
        val document = Document("ab\ncd")
        shouldThrow<IllegalArgumentException> { document.offsetOf(2, 0) }
        shouldThrow<IllegalArgumentException> { document.offsetOf(0, 3) }
        shouldThrow<IllegalArgumentException> { document.offsetOf(0, -1) }

    }
    "byteOffsetCountsUtf8BytesOfEveryCharacterBeforeTheOffset" {
        val document = Document("aé€\uD83D\uDE00z")
        document.byteOffset(0) shouldBe 0
        document.byteOffset(1) shouldBe 1
        document.byteOffset(2) shouldBe 3
        document.byteOffset(3) shouldBe 6
        document.byteOffset(5) shouldBe 10
        document.byteOffset(6) shouldBe 11

    }
    "byteOffsetCountsBoundaryCodePointsAtTheirExactSizes" {
        val text = "\u007F\u0080\u07FF\u0800\uFFFF\uD800\uDC00x"
        val document = Document(text)
        document.byteOffset(1) shouldBe 1
        document.byteOffset(2) shouldBe 3
        document.byteOffset(3) shouldBe 5
        document.byteOffset(4) shouldBe 8
        document.byteOffset(5) shouldBe 11
        document.byteOffset(6) shouldBe 11
        document.byteOffset(7) shouldBe 15
        document.byteOffset(8) shouldBe 16
        document.charOffset(11) shouldBe 5
        document.charOffset(15) shouldBe 7
        (document.utf8).toList() shouldBe (text.encodeToByteArray()).toList()
    }
    "byteOffsetInsideAPairAfterAsciiReturnsThatCharactersFirstByte" {
        val document = Document("a\uD83D\uDE00z")
        document.byteOffset(2) shouldBe 1
        document.byteOffset(3) shouldBe 5
    }
    "aSupplementaryCharacterPastTheFirstCountsFourBytes" {
        val document = Document("a\uD801\uDC37z")
        document.byteOffset(3) shouldBe 5
        document.byteOffset(4) shouldBe 6
    }
    "aLoneHighSurrogateAtTheEndCountsAsOneReplacementByte" {
        val document = Document("a\uD800")
        document.byteOffset(2) shouldBe 2
        document.charOffset(2) shouldBe 2
    }
    "byteOffsetRoundsDownInsideASurrogatePair" {
        val document = Document("\uD83D\uDE00z")
        document.byteOffset(1) shouldBe 0
        document.byteOffset(2) shouldBe 4

    }
    "charOffsetRoundsDownInsideAMultiByteCharacter" {
        val document = Document("aé€\uD83D\uDE00z")
        document.charOffset(2) shouldBe 1
        document.charOffset(4) shouldBe 2
        document.charOffset(7) shouldBe 3
        document.charOffset(10) shouldBe 5
        document.charOffset(11) shouldBe 6

    }
    "byteAndCharOffsetsRoundTripAtEveryCodePointBoundary" {
        val text = "aé€\uD83D\uDE00z\nnext"
        val document = Document(text)
        var offset = 0
        while (offset <= document.length) {
            val insidePair = offset in 1 until document.length &&
                text[offset - 1].isHighSurrogate() &&
                text[offset].isLowSurrogate()
            if (!insidePair) {
                document.charOffset(document.byteOffset(offset)) shouldBe offset
            }
            offset += 1
        }

    }
    "byteOffsetsRejectOffsetsOutsideTheDocument" {
        val document = Document("abc")
        shouldThrow<IllegalArgumentException> { document.byteOffset(4) }
        shouldThrow<IllegalArgumentException> { document.charOffset(4) }

    }
    "utf8MatchesTheStandardEncodingOfWellFormedText" {
        val text = "aé€\uD83D\uDE00z\nnext"
        (Document(text).utf8).toList() shouldBe (text.encodeToByteArray()).toList()

    }
    "utf8IsComputedOncePerDocument" {
        val document = Document("abc")
        document.utf8 shouldBeSameInstanceAs document.utf8

    }
    "utf8ReplacesALoneSurrogateTheWayThePlatformEncoderDoes" {
        val text = "a\uD800b"
        val document = Document(text)
        (document.utf8).toList() shouldBe (text.encodeToByteArray()).toList()
        document.charOffset(1) shouldBe 1
        document.charOffset(2) shouldBe 2
        document.charOffset(3) shouldBe 3
        document.byteOffset(1) shouldBe 1
        document.byteOffset(2) shouldBe 2

    }
    "editedDocumentRecomputesItsIndexes" {
        val edited = Document("ab\ncd").edit(listOf(DocumentEdit(2, 1, "\n\n")))
        edited.text.toString() shouldBe "ab\n\ncd"
        edited.lineOf(3) shouldBe 1
        edited.byteOffset(5) shouldBe 5

    }
    "indexLookupsStayCorrectPastTheFirstCheckpoint" {
        val text = "x".repeat(200) + "é\n" + "y".repeat(100)
        val document = Document(text)
        document.byteOffset(200) shouldBe 200
        document.byteOffset(201) shouldBe 202
        document.charOffset(202) shouldBe 201
        document.lineOf(201) shouldBe 0
        document.lineOf(202) shouldBe 1
        document.utf8.size shouldBe 303

    }
})
