package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.language.LanguageAdapter
import dev.rotalex.rotablock.core.testkit.AdapterConformance

class JavaAdapterConformanceTest : AdapterConformance() {
    override fun adapter(): LanguageAdapter = TreeSitterJava.adapter()

    override fun samples(): List<String> = listOf(
        "",
        "class A { int x; }\n",
        "class A { void m() { return; } }\n",
        "class A { int x = 1; String s = \"é€\uD83D\uDE00\"; }\n",
        "class A { /* block */ void m() { if (true) { return; } } }\n",
        "package p.q;\n\nclass A {}\n",
    )

    override fun malformedSamples(): List<String> = listOf(
        "class {",
        "class A { void m( }",
        "class A { String s = \"unterminated; }",
        "class A { int x = ; }",
    )
}
