package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class ExtensionPointSpec : StringSpec({
    "startsWithoutExtensions" {
        (ExtensionPoint<String>("mapping").extensions().isEmpty()) shouldBe true

    }
    "keepsTheRegistrationOrder" {
        val point = ExtensionPoint<String>("mapping")
        point.register("first")
        point.register("second")
        point.extensions() shouldBe listOf("first", "second")

    }
    "exposesItsId" {
        (ExtensionPoint<String>("block-mapping").id) shouldBe "block-mapping"

    }
    "rejectsBlankId" {
        shouldThrow<IllegalArgumentException> { ExtensionPoint<String>("  ") }

    }
    "pointsAreIndependent" {
        val first = ExtensionPoint<String>("first")
        val second = ExtensionPoint<String>("second")
        first.register("value")
        second.extensions().isEmpty() shouldBe true

    }
    "anExtensionSnapshotDoesNotChangeAfterLaterRegistrations" {
        val point = ExtensionPoint<String>("mapping")
        point.register("first")
        val snapshot = point.extensions()
        point.register("second")
        snapshot shouldBe listOf("first")
        point.extensions() shouldBe listOf("first", "second")

    }
})
