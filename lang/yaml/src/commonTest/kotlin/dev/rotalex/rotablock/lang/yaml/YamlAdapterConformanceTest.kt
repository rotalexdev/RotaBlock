package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.language.LanguageAdapter
import dev.rotalex.rotablock.core.testkit.AdapterConformance

class YamlAdapterConformanceTest : AdapterConformance() {
    override fun adapter(): LanguageAdapter = TreeSitterYaml.adapter()

    override fun samples(): List<String> = listOf(
        "",
        "key: value\n",
        "list:\n  - 1\n  - 2\n",
        "nested:\n  inner: true\n",
        "flow: {a: 1, b: [x, y]}\n",
        "key: \"é€\uD83D\uDE00\"\n",
        "# comment\nkey: |\n  block\n",
    )

    override fun malformedSamples(): List<String> = listOf(
        "key: [",
        "list:\n  - [\n",
        "key: \"unterminated\n",
        "a: {b: 1\n",
        "a: [1, }\n",
    )
}
