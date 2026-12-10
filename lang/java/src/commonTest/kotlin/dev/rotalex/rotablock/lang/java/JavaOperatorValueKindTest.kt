package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JavaOperatorValueKindTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun blocksOfKind(fixture: JavaFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }

    private fun byOperator(fixture: JavaFixture, operator: String): BlockNode =
        blocksOfKind(fixture, "binary_expression").single { block ->
            fixture.text.substring(block.range.start, block.range.end).contains(operator)
        }

    @Test
    fun comparisonOperatorsProduceBoolean() {
        val fixture = JavaFixture(
            """
            class C {
                boolean a() { return 1 < 2; }
                boolean b() { return x == y; }
                boolean c() { return p && q; }
            }
            """.trimIndent() + "\n",
        )

        assertEquals(ValueKind.BOOLEAN, byOperator(fixture, "<").valueKind)
        assertEquals(ValueKind.BOOLEAN, byOperator(fixture, "==").valueKind)
        assertEquals(ValueKind.BOOLEAN, byOperator(fixture, "&&").valueKind)
    }

    @Test
    fun arithmeticOperatorsProduceNumber() {
        val fixture = JavaFixture(
            """
            class C {
                int s() { return 1 + 2; }
                int m() { return 3 * 4; }
            }
            """.trimIndent() + "\n",
        )

        assertEquals(ValueKind.NUMBER, byOperator(fixture, "+").valueKind)
        assertEquals(ValueKind.NUMBER, byOperator(fixture, "*").valueKind)
    }

    @Test
    fun unaryOperatorsProduceTheirKind() {
        val fixture = JavaFixture(
            """
            class C {
                boolean n() { return !flag; }
                int u() { return -x; }
                boolean i() { return x instanceof String; }
            }
            """.trimIndent() + "\n",
        )
        val unary = blocksOfKind(fixture, "unary_expression")

        assertEquals(ValueKind.BOOLEAN, unary.single { block ->
            fixture.text.substring(block.range.start, block.range.end).startsWith("!")
        }.valueKind)
        assertEquals(ValueKind.NUMBER, unary.single { block ->
            fixture.text.substring(block.range.start, block.range.end).startsWith("-")
        }.valueKind)
        assertTrue(blocksOfKind(fixture, "instanceof_expression").all { block ->
            block.valueKind == ValueKind.BOOLEAN
        })
    }
}
