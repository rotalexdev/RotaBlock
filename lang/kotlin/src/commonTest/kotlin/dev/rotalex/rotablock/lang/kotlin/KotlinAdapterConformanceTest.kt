package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.language.LanguageAdapter
import dev.rotalex.rotablock.core.testkit.AdapterConformance

class KotlinAdapterConformanceTest : AdapterConformance() {
    override fun adapter(): LanguageAdapter = TreeSitterKotlin.adapter()

    override fun samples(): List<String> = listOf(
        "",
        "class A { val x: Int = 1 }\n",
        "fun main() { return }\n",
        "class A { val s = \"é€\uD83D\uDE00\" }\n",
        "package p.q\n\nclass A\n",
        "fun f(x: Int) = if (x > 0) x else -x\n",
    )

    override fun malformedSamples(): List<String> = listOf(
        "class {",
        "fun f( }",
        "class A { val s = \"unterminated }",
        "class A { val x: = 1 }",
    )
}
