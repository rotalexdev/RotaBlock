package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.json.TreeSitterJson
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class StoredDocumentSpec : StringSpec({
    "aSessionDocumentRoundTripsThroughItsStoredForm" {
        val document = SessionDocument("doc-1", "a.json", TreeSitterJson.id, "{\"a\": 1}")

        val stored = document.toStored()

        stored.id shouldBe "doc-1"
        stored.name shouldBe "a.json"
        stored.language shouldBe TreeSitterJson.id.id
        stored.text shouldBe "{\"a\": 1}"
        stored.filePath shouldBe null
        stored.toSession() shouldBe document
    }
})
