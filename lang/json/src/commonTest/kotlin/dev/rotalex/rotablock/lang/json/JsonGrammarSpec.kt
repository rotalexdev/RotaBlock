package dev.rotalex.rotablock.lang.json

import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Parser
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JsonGrammarSpec : StringSpec({
    "parsesAnObject" {
        val parser = Parser(Language(jsonLanguage()))

        val tree = parser.parse("""{"a": 1}""", InputEncoding.UTF_8)

        tree.rootNode.type shouldBe "document"
    }
    "parsesAnEmptyArray" {
        val parser = Parser(Language(jsonLanguage()))

        val tree = parser.parse("[]", InputEncoding.UTF_8)

        tree.rootNode.type shouldBe "document"
        tree.rootNode.namedChildren.count() shouldBe 1
    }
})
