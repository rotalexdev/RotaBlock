package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PalettePayloadTest {
    private fun templateOf(payload: PalettePayload?): BlockTemplate? =
        (payload as? PalettePayload.Template)?.template

    @Test
    fun aTemplateSurvivesThePayloadRoundTrip() {
        val template = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")

        val decoded = templateOf(decodePalettePayload(encodePalettePayload(PalettePayload.Template(template))))

        assertEquals(template.id, decoded?.id)
        assertEquals(template.kind, decoded?.kind)
        assertEquals(template.prefix, decoded?.prefix)
        assertEquals(template.suffix, decoded?.suffix)
    }

    @Test
    fun aWrapTemplateKeepsItsPrefixAndSuffix() {
        val template = BlockTemplate("wrap", NodeKind("json.object"), "{ ", " }")

        val decoded = templateOf(decodePalettePayload(encodePalettePayload(PalettePayload.Template(template))))

        assertEquals("{ ", decoded?.prefix)
        assertEquals(" }", decoded?.suffix)
    }

    @Test
    fun aParkedBlockSurvivesThePayloadRoundTrip() {
        val payload = PalettePayload.Parked("{ \"a\": 1 }", SlotCategory.EXPRESSION)

        assertEquals(payload, decodePalettePayload(encodePalettePayload(payload)))
    }

    @Test
    fun foreignTextIsNotAPalettePayload() {
        assertNull(decodePalettePayload("hello from another app"))
        assertNull(decodePalettePayload(""))
        assertNull(decodePalettePayload("parked\u0001NOT_A_CATEGORY\u0001text"))
    }
}
