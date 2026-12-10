package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaCastValueKindTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    @Test
    fun castsProduceTheKindOfTheirTargetType() {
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

        assertEquals(ValueKind.NUMBER, castStartingWith("(int) ").valueKind)
        assertEquals(ValueKind.BOOLEAN, castStartingWith("(boolean) ").valueKind)
        assertEquals(ValueKind.STRING, castStartingWith("(String) ").valueKind)
        assertEquals(ValueKind.OBJECT, castStartingWith("(Object) ").valueKind)
        assertEquals(ValueKind.ARRAY, castStartingWith("(int[])").valueKind)
    }
}
