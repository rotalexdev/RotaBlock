package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreSystemClipboardSpec : StringSpec({
    "pastedTextAppendsAtTheDocumentContainer" {
        val store = EditorStore("[1, 2]")

        (store.pasteTextAtFocus("3")) shouldBe true

        store.snapshot.text shouldBe "[1, 2, 3]"
    }
    "anInsertedTemplateAtTheFocusUsesTheOffer" {
        val store = EditorStore("""{"a": 1}""")
        val member = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")

        (store.insertTemplateAtFocus(member)) shouldBe true

        store.snapshot.text shouldBe """{"a": 1, "key": null}"""
    }
})
