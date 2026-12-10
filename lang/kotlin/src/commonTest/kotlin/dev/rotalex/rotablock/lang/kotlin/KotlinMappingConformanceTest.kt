package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.testkit.MappingConformance

class KotlinMappingConformanceTest : MappingConformance() {
    override fun mapping(): BlockMapping = KotlinBlockMapping()
}
