package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class DocumentNamingSpec : StringSpec({
    "aFreeNameIsUsedAsIs" {
        uniqueDocumentName(TreeSitterJson.id, emptySet()) shouldBe "Untitled.json"
    }
    "takenNamesCountUp" {
        val taken = setOf("Untitled.yaml", "Untitled 2.yaml")

        uniqueDocumentName(TreeSitterYaml.id, taken) shouldBe "Untitled 3.yaml"
    }
})
