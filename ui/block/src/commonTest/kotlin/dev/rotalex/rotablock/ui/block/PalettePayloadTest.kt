package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PalettePayloadTest {
    @Test
    fun aTemplateSurvivesThePayloadRoundTrip() {
        val template = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")

        val decoded = decodePalettePayload(encodePalettePayload(PalettePayload.Template(template)))

        assertEquals(PalettePayload.Template(template), decoded)
    }

    @Test
    fun aWrapTemplateKeepsItsPrefixAndSuffix() {
        val template = BlockTemplate("wrap", NodeKind("json.object"), "{ ", " }")

        val decoded = decodePalettePayload(encodePalettePayload(PalettePayload.Template(template)))

        assertEquals(PalettePayload.Template(template), decoded)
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
