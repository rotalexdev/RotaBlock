package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaOperatorValueKindSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(fixture: JavaFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }

    fun byOperator(fixture: JavaFixture, operator: String): BlockNode =
        blocksOfKind(fixture, "binary_expression").single { block ->
            fixture.text.substring(block.range.start, block.range.end).contains(operator)
        }
    "comparisonOperatorsProduceBoolean" {
        val fixture = JavaFixture(
            """
            class C {
                boolean a() { return 1 < 2; }
                boolean b() { return x == y; }
                boolean c() { return p && q; }
            }
            """.trimIndent() + "\n",
        )

        (byOperator(fixture, "<").valueKind) shouldBe ValueKind.BOOLEAN
        byOperator(fixture, "==").valueKind shouldBe ValueKind.BOOLEAN
        byOperator(fixture, "&&").valueKind shouldBe ValueKind.BOOLEAN
    }
    "arithmeticOperatorsProduceNumber" {
        val fixture = JavaFixture(
            """
            class C {
                int s() { return 1 + 2; }
                int m() { return 3 * 4; }
            }
            """.trimIndent() + "\n",
        )

        byOperator(fixture, "+").valueKind shouldBe ValueKind.NUMBER
        byOperator(fixture, "*").valueKind shouldBe ValueKind.NUMBER
    }
    "unaryOperatorsProduceTheirKind" {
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

        (unary.single { block ->
            fixture.text.substring(block.range.start, block.range.end).startsWith("!")
        }.valueKind) shouldBe ValueKind.BOOLEAN
        (unary.single { block ->
            fixture.text.substring(block.range.start, block.range.end).startsWith("-")
        }.valueKind) shouldBe ValueKind.NUMBER
        (blocksOfKind(fixture, "instanceof_expression").all { block ->
            block.valueKind == ValueKind.BOOLEAN
        }) shouldBe true
    }
})
