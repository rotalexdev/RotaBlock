package dev.rotalex.rotablock.lang.json

import dev.rotalex.rotablock.core.language.DomNode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class IncrementalParseTest {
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

    private fun shape(node: DomNode): List<String> =
        listOf("${node.kind.id}|${node.range.start}:${node.range.end}|${node.text()}") +
            node.children.flatMap { child -> shape(child) }

    @Test
    fun sequentialParsesMatchFreshParses() {
        val adapter = TreeSitterJson.adapter()
        val before = document(200)
        val after = document(200, changedValue = 7)

        adapter.parse(before, 1L)
        val reused = adapter.parse(after, 2L)
        val fresh = TreeSitterJson.adapter().parse(after, 2L)

        assertEquals(shape(fresh.root), shape(reused.root))
    }

    @Test
    fun sequentialParsesSurviveStructuralEdits() {
        val adapter = TreeSitterJson.adapter()
        adapter.parse("""{"a": [1, 2]}""", 1L)
        val reused = adapter.parse("""{"a": [1, 2, {"b": true}]}""", 2L)
        val fresh = TreeSitterJson.adapter().parse("""{"a": [1, 2, {"b": true}]}""", 2L)

        assertEquals(shape(fresh.root), shape(reused.root))
    }
}

class IncrementalParseProbeTest {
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

    private fun medianMillis(runs: Int, block: () -> Unit): Double {
        val samples = List(runs) {
            val start = System.nanoTime()
            block()
            (System.nanoTime() - start) / 1_000_000.0
        }.sorted()
        return samples[samples.size / 2]
    }

    @Test
    fun parseTimingsAreRecorded() {
        val members = 2000
        val before = document(members)
        val after = document(members, changedValue = 1)
        val fullMillis = medianMillis(5) { TreeSitterJson.adapter().parse(after, 2L) }
        val adapter = TreeSitterJson.adapter()
        adapter.parse(before, 1L)
        val incrementalMillis = medianMillis(5) { adapter.parse(after, 2L) }

        val line = "JSON_PARSE_BUDGET members=$members fullParseMs=$fullMillis incrementalParseMs=$incrementalMillis"
        println(line)
        val output = File("build/budget-probe/incremental-parse-timings.txt")
        output.parentFile.mkdirs()
        output.writeText(line + "\n")
    }
}
