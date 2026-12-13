package dev.rotalex.rotablock.core.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ValueKindSpec : StringSpec({
    "theValueKindSetIsClosed" {
        ValueKind.entries.map { it.name } shouldBe listOf("BOOLEAN", "NUMBER", "STRING", "OBJECT", "ARRAY", "TYPE", "NULL", "UNKNOWN")
    }
})
