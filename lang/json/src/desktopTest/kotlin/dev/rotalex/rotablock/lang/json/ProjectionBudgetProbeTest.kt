package dev.rotalex.rotablock.lang.json

import dev.rotalex.rotablock.core.block.BlockNode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class ProjectionBudgetProbeTest {
    private fun document(members: Int, changedValue: Int = 0): String = buildString {
        append("{\n")
        for (index in 0 until members) {
            append("  \"key").append(index).append("\": ")
            append(if (index == members / 2) changedValue else 0)
            if (index < members - 1) append(',')
            append('\n')
        }
        append('}')
    }

    private fun shape(node: BlockNode): List<String> =
        listOf("${node.id.value}|${node.kind.id}|${node.range.start}:${node.range.end}|${node.fields.map { it.text }}") +
            node.slots.flatMap { slot -> slot.children.flatMap { shape(it) } }

    private fun medianMillis(runs: Int, block: () -> Unit): Double {
        val samples = List(runs) {
            val start = System.nanoTime()
            block()
            (System.nanoTime() - start) / 1_000_000.0
        }.sorted()
        return samples[samples.size / 2]
    }

    @Test
    fun projectionTimingsAreRecordedAndIncrementalMatchesFull() {
        val members = 2000
        val before = document(members)
        val after = document(members, changedValue = 1)
        val fixture = JsonFixture(before)
        val service = fixture.service
        val parsedBefore = fixture.parsed
        service.project(parsedBefore, TreeSitterJson.id)
        val fullMillis = medianMillis(5) { service.project(parsedBefore, TreeSitterJson.id) }
        val parsedAfter = TreeSitterJson.adapter().parse(after, 2L)
        service.project(parsedAfter, TreeSitterJson.id, fixture.tree)
        val incrementalMillis = medianMillis(5) { service.project(parsedAfter, TreeSitterJson.id, fixture.tree) }
        val full = service.project(parsedAfter, TreeSitterJson.id)
        val incremental = service.project(parsedAfter, TreeSitterJson.id, fixture.tree)
        assertEquals(shape(full.root), shape(incremental.root))
        val line = "JSON_BUDGET members=$members fullProjectionMs=$fullMillis incrementalProjectionMs=$incrementalMillis"
        println(line)
        val output = File("build/budget-probe/projection-timings.txt")
        output.parentFile.mkdirs()
        output.writeText(line + "\n")
    }
}
