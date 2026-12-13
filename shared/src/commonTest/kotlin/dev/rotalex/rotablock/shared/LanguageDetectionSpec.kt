package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class LanguageDetectionSpec : StringSpec({
    "yamlExtensionsSelectYaml" {
        languageForFileName("config.yaml") shouldBe TreeSitterYaml.id
        languageForFileName("config.yml") shouldBe TreeSitterYaml.id
        languageForFileName("CONFIG.YAML") shouldBe TreeSitterYaml.id
    }
    "jsonAndAnythingElseSelectJson" {
        languageForFileName("data.json") shouldBe TreeSitterJson.id
        languageForFileName("archive.yaml.txt") shouldBe TreeSitterJson.id
        languageForFileName("no-extension") shouldBe TreeSitterJson.id
        languageForFileName(null) shouldBe TreeSitterJson.id
    }
})
