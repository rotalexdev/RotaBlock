package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.language.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditorStoreSystemClipboardTest {
    @Test
    fun pastedTextAppendsAtTheDocumentContainer() {
        val store = EditorStore("[1, 2]")

        assertTrue(store.pasteTextAtFocus("3"))

        assertEquals("[1, 2, 3]", store.snapshot.text)
    }

    @Test
    fun anInsertedTemplateAtTheFocusUsesTheOffer() {
        val store = EditorStore("""{"a": 1}""")
        val member = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")

        assertTrue(store.insertTemplateAtFocus(member))

        assertEquals("""{"a": 1, "key": null}""", store.snapshot.text)
    }
}
