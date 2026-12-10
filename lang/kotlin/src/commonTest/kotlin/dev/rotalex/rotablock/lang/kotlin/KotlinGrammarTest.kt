package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.language.NodeKind
import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Parser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KotlinGrammarTest {

    @Test
    fun parsesAClass() {
        val parser = Parser(Language(kotlinLanguage()))

        val tree = parser.parse("class A { val x: Int = 1 }\n", InputEncoding.UTF_8)

        assertEquals("source_file", tree.rootNode.type)
    }

    @Test
    fun theAdapterProducesTheNeutralRootWithoutErrors() {
        val parsed = TreeSitterKotlin.adapter().parse("class A { val x: Int = 1 }\n", 1L)

        assertEquals(NodeKind.ROOT, parsed.root.kind)
        assertTrue(parsed.root.children.none { it.kind == NodeKind.ERROR })
    }
}
