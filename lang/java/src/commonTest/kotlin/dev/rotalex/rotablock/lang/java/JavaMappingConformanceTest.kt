package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.testkit.MappingConformance

class JavaMappingConformanceTest : MappingConformance() {
    override fun mapping(): BlockMapping = JavaBlockMapping()
}
