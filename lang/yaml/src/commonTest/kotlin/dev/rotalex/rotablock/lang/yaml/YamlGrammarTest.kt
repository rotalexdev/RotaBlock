package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.language.NodeKind
import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Parser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class YamlGrammarTest {

    @Test
    fun parsesABlockMapping() {
        val parser = Parser(Language(yamlLanguage()))

        val tree = parser.parse("key: value\n", InputEncoding.UTF_8)

        assertEquals("stream", tree.rootNode.type)
    }

    @Test
    fun theAdapterProducesTheNeutralRootWithoutErrors() {
        val parsed = TreeSitterYaml.adapter().parse("key: value\nlist:\n  - 1\n", 1L)

        assertEquals(NodeKind.ROOT, parsed.root.kind)
        assertTrue(parsed.root.children.none { it.kind == NodeKind.ERROR })
    }
}
