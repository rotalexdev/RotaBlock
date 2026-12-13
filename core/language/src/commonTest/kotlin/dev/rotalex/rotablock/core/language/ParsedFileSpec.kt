package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class ParsedFileSpec : StringSpec({
    "textReturnsTheWholeSource" {
        ParsedFile(source, 1L, root).text() shouldBe "f(1)"

    }
    "exposesTheDocumentVersion" {
        ParsedFile(source, 7L, root).documentVersion shouldBe 7L

    }
    "exposesItsRoot" {
        ParsedFile(source, 1L, root).root shouldBeSameInstanceAs root

    }
    "parsesAnEmptyDocument" {
        val empty = ""
        val emptyRoot = DomNode(NodeKind.ROOT, TextRange(0, 0), empty)
        ParsedFile(empty, 2L, emptyRoot).text() shouldBe ""

    }
}) {
    private val source = "f(1)"
    private val root = DomNode(NodeKind.ROOT, TextRange(0, source.length), source)








}
