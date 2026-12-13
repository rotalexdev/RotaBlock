package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.language.NodeKind
import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Parser
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class YamlGrammarSpec : StringSpec({
    "parsesABlockMapping" {
        val parser = Parser(Language(yamlLanguage()))

        val tree = parser.parse("key: value\n", InputEncoding.UTF_8)

        tree.rootNode.type shouldBe "stream"
    }
    "theAdapterProducesTheNeutralRootWithoutErrors" {
        val parsed = TreeSitterYaml.adapter().parse("key: value\nlist:\n  - 1\n", 1L)

        parsed.root.kind shouldBe NodeKind.ROOT
        (parsed.root.children.none { it.kind == NodeKind.ERROR }) shouldBe true
    }
})
