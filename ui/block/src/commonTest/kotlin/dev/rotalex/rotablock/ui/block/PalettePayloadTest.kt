package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.language.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PalettePayloadTest {
    @Test
    fun aTemplateSurvivesThePayloadRoundTrip() {
        val template = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")

        val decoded = decodeTemplatePayload(encodeTemplatePayload(template))

        assertEquals(template.id, decoded?.id)
        assertEquals(template.kind, decoded?.kind)
        assertEquals(template.prefix, decoded?.prefix)
        assertEquals(template.suffix, decoded?.suffix)
    }

    @Test
    fun aWrapTemplateKeepsItsPrefixAndSuffix() {
        val template = BlockTemplate("wrap", NodeKind("json.object"), "{ ", " }")

        val decoded = decodeTemplatePayload(encodeTemplatePayload(template))

        assertEquals("{ ", decoded?.prefix)
        assertEquals(" }", decoded?.suffix)
    }

    @Test
    fun foreignTextIsNotATemplatePayload() {
        assertNull(decodeTemplatePayload("hello from another app"))
        assertNull(decodeTemplatePayload(""))
    }
}
