package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinGoldenSpec : StringSpec({
    fun classBody(fixture: KotlinFixture): BlockNode {
        val klass = fixture.topLevel.single()
        return klass.slots.flatMap { it.children }.single { it.kind == KotlinKinds.CLASS_BODY }
    }

    fun members(fixture: KotlinFixture): List<BlockNode> =
        fixture.elements(classBody(fixture))
    "aClassProjectsItsPropertiesInOrder" {
        val fixture = KotlinFixture("class A { val x: Int = 1; val s: String = \"a\" }\n")

        members(fixture).size shouldBe 2
    }
    "deletingTheFirstMemberTakesItsLineBreak" {
        val fixture = KotlinFixture("class A {\n    val x: Int = 1\n    val s: String = \"a\"\n}\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(members(fixture)[0].id)))

        result shouldBe "class A {\n    val s: String = \"a\"\n}\n"
    }
    "insertingAMemberAfterAnotherAddsALineBreak" {
        val fixture = KotlinFixture("class A { val x: Int = 1 }\n")
        val body = classBody(fixture)

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(body.id), 0, 1),
                BlockTemplate("member", KotlinKinds.PROPERTY_DECLARATION, "val y: Int = 2", ""),
            ),
        )

        result shouldBe "class A { val x: Int = 1\nval y: Int = 2 }\n"
    }
})
