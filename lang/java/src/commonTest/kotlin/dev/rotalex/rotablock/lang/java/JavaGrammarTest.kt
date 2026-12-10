package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.language.NodeKind
import io.github.treesitter.ktreesitter.InputEncoding
import io.github.treesitter.ktreesitter.Language
import io.github.treesitter.ktreesitter.Parser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JavaGrammarTest {

    @Test
    fun parsesAClass() {
        val parser = Parser(Language(javaLanguage()))

        val tree = parser.parse("class A { int x; }\n", InputEncoding.UTF_8)

        assertEquals("program", tree.rootNode.type)
    }

    @Test
    fun theAdapterProducesTheNeutralRootWithoutErrors() {
        val parsed = TreeSitterJava.adapter().parse("class A { int x; }\n", 1L)

        assertEquals(NodeKind.ROOT, parsed.root.kind)
        assertTrue(parsed.root.children.none { it.kind == NodeKind.ERROR })
    }
}
