package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaCastValueKindSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "castsProduceTheKindOfTheirTargetType" {
        val fixture = JavaFixture(
            """
            class C {
                int a() { return (int) x; }
                boolean b() { return (boolean) y; }
                String c() { return (String) z; }
                Object d() { return (Object) w; }
                int[] e() { return (int[]) v; }
            }
            """.trimIndent() + "\n",
        )
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val casts = blocks.filter { block -> block.kind.id.substringAfter('.') == "cast_expression" }
        fun castStartingWith(prefix: String): BlockNode = casts.single { block ->
            fixture.text.substring(block.range.start, block.range.end).startsWith(prefix)
        }

        castStartingWith("(int) ").valueKind shouldBe ValueKind.NUMBER
        castStartingWith("(boolean) ").valueKind shouldBe ValueKind.BOOLEAN
        castStartingWith("(String) ").valueKind shouldBe ValueKind.STRING
        castStartingWith("(Object) ").valueKind shouldBe ValueKind.OBJECT
        castStartingWith("(int[])").valueKind shouldBe ValueKind.ARRAY
    }
})
