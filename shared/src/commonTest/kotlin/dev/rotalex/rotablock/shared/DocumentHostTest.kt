package dev.rotalex.rotablock.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DocumentHostTest {
    @Test
    fun startsWithoutRequestsOrOpenedText() {
        val host = DocumentHost()
        assertNull(host.openedText)
        assertFalse(host.canOpen)
        assertFalse(host.canSave)
    }

    @Test
    fun reportsOpenOnlyWhenAnOpenRequestIsRegistered() {
        val host = DocumentHost()
        host.openRequest = {}
        assertTrue(host.canOpen)
        assertFalse(host.canSave)
    }

    @Test
    fun reportsSaveAndDeliversTheTextWhenASaveRequestIsRegistered() {
        val host = DocumentHost()
        var saved: String? = null
        host.saveRequest = { text -> saved = text }
        assertTrue(host.canSave)
        host.saveRequest?.invoke("""{"a": 1}""")
        assertEquals("""{"a": 1}""", saved)
    }

    @Test
    fun anOpenedTextIsHeldForTheWorkspace() {
        val host = DocumentHost()
        host.openedText = """{"b": 2}"""
        assertEquals("""{"b": 2}""", host.openedText)
    }
}
