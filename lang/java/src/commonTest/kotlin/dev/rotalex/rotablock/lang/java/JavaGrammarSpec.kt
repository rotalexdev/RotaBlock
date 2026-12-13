package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.language.NodeKind
import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Parser
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaGrammarSpec : StringSpec({
    "parsesAClass" {
        val parser = Parser(Language(javaLanguage()))

        val tree = parser.parse("class A { int x; }\n", InputEncoding.UTF_8)

        tree.rootNode.type shouldBe "program"
    }
    "theAdapterProducesTheNeutralRootWithoutErrors" {
        val parsed = TreeSitterJava.adapter().parse("class A { int x; }\n", 1L)

        parsed.root.kind shouldBe NodeKind.ROOT
        (parsed.root.children.none { it.kind == NodeKind.ERROR }) shouldBe true
    }
})
