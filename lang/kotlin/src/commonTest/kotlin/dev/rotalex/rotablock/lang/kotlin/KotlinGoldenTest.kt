package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinGoldenTest {

    private fun classBody(fixture: KotlinFixture): BlockNode {
        val klass = fixture.topLevel.single()
        return klass.slots.flatMap { it.children }.single { it.kind == KotlinKinds.CLASS_BODY }
    }

    private fun members(fixture: KotlinFixture): List<BlockNode> =
        fixture.elements(classBody(fixture))

    @Test
    fun aClassProjectsItsPropertiesInOrder() {
        val fixture = KotlinFixture("class A { val x: Int = 1; val s: String = \"a\" }\n")

        assertEquals(2, members(fixture).size)
    }

    @Test
    fun deletingTheFirstMemberTakesItsLineBreak() {
        val fixture = KotlinFixture("class A {\n    val x: Int = 1\n    val s: String = \"a\"\n}\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(members(fixture)[0].id)))

        assertEquals("class A {\n    val s: String = \"a\"\n}\n", result)
    }

    @Test
    fun insertingAMemberAfterAnotherAddsALineBreak() {
        val fixture = KotlinFixture("class A { val x: Int = 1 }\n")
        val body = classBody(fixture)

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(body.id), 0, 1),
                BlockTemplate("member", KotlinKinds.PROPERTY_DECLARATION, "val y: Int = 2", ""),
            ),
        )

        assertEquals("class A { val x: Int = 1\nval y: Int = 2 }\n", result)
    }
}
