package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.language.NodeKind
import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Parser
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinGrammarSpec : StringSpec({
    "parsesAClass" {
        val parser = Parser(Language(kotlinLanguage()))

        val tree = parser.parse("class A { val x: Int = 1 }\n", InputEncoding.UTF_8)

        tree.rootNode.type shouldBe "source_file"
    }
    "theAdapterProducesTheNeutralRootWithoutErrors" {
        val parsed = TreeSitterKotlin.adapter().parse("class A { val x: Int = 1 }\n", 1L)

        parsed.root.kind shouldBe NodeKind.ROOT
        (parsed.root.children.none { it.kind == NodeKind.ERROR }) shouldBe true
    }
})
