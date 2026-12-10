package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class YamlLiteralValueKindTest {
    @Test
    fun scalarValuesCarryTheirKind() {
        val fixture = YamlFixture("a: 1\nb: text\nc: true\nd: null\ne: 'q'\nf: 1.5\n")
        val document = fixture.topLevel.single()
        val values = fixture.elements(document).map { pair -> pair.slots.single().children.single() }

        assertEquals(
            listOf(
                ValueKind.NUMBER,
                ValueKind.STRING,
                ValueKind.BOOLEAN,
                ValueKind.NULL,
                ValueKind.STRING,
                ValueKind.NUMBER,
            ),
            values.map { value -> value.valueKind },
        )
    }
}
