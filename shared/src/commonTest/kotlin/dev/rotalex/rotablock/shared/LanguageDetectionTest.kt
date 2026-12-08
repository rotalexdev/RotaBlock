package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageDetectionTest {
    @Test
    fun yamlExtensionsSelectYaml() {
        assertEquals(TreeSitterYaml.id, languageForFileName("config.yaml"))
        assertEquals(TreeSitterYaml.id, languageForFileName("config.yml"))
        assertEquals(TreeSitterYaml.id, languageForFileName("CONFIG.YAML"))
    }

    @Test
    fun jsonAndAnythingElseSelectJson() {
        assertEquals(TreeSitterJson.id, languageForFileName("data.json"))
        assertEquals(TreeSitterJson.id, languageForFileName("archive.yaml.txt"))
        assertEquals(TreeSitterJson.id, languageForFileName("no-extension"))
        assertEquals(TreeSitterJson.id, languageForFileName(null))
    }
}
