package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class PalettePayloadSpec : StringSpec({
    fun templateOf(payload: PalettePayload?): BlockTemplate? =
        (payload as? PalettePayload.Template)?.template
    "aTemplateSurvivesThePayloadRoundTrip" {
        val template = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")

        val decoded = templateOf(decodePalettePayload(encodePalettePayload(PalettePayload.Template(template))))

        decoded?.id shouldBe template.id
        decoded?.kind shouldBe template.kind
        decoded?.prefix shouldBe template.prefix
        decoded?.suffix shouldBe template.suffix
    }
    "aWrapTemplateKeepsItsPrefixAndSuffix" {
        val template = BlockTemplate("wrap", NodeKind("json.object"), "{ ", " }")

        val decoded = templateOf(decodePalettePayload(encodePalettePayload(PalettePayload.Template(template))))

        decoded?.prefix shouldBe "{ "
        decoded?.suffix shouldBe " }"
    }
    "aParkedBlockSurvivesThePayloadRoundTrip" {
        val payload = PalettePayload.Parked("{ \"a\": 1 }", SlotCategory.EXPRESSION)

        decodePalettePayload(encodePalettePayload(payload)) shouldBe payload
    }
    "foreignTextIsNotAPalettePayload" {
        decodePalettePayload("hello from another app") shouldBe null
        decodePalettePayload("") shouldBe null
        decodePalettePayload("parked\u0001NOT_A_CATEGORY\u0001text") shouldBe null
    }
})
