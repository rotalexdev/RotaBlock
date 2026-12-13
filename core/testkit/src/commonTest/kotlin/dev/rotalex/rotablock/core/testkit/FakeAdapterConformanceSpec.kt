package dev.rotalex.rotablock.core.testkit

import dev.rotalex.rotablock.core.language.LanguageAdapter

class FakeAdapterConformanceSpec : AdapterConformance() {
    override fun adapter(): LanguageAdapter = FakeLanguageAdapter()
}
