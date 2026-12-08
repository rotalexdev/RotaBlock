package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.testkit.MappingConformance

class YamlMappingConformanceTest : MappingConformance() {
    override fun mapping(): BlockMapping = YamlBlockMapping()
}
