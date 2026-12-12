package dev.rotalex.rotablock.core.language

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class ConversionIndexBudgetProbeTest {
    private fun document(lines: Int): String = buildString {
        append("{\n")
        for (index in 0 until lines) {
            append("  \"key").append(index).append("\": 0")
            if (index < lines - 1) append(',')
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
    fun conversionIndexBuildIsRecordedAndRoundTrips() {
        val text = document(2000)
        val millis = medianMillis(5) {
            val document = Document(text)
            document.charOffset(document.utf8.size)
        }
        val probe = Document(text)
        assertEquals(text.length, probe.charOffset(probe.utf8.size))
        assertEquals(probe.utf8.size, probe.byteOffset(probe.length))

        val line = "LANGUAGE_BUDGET lines=2000 conversionIndexMs=$millis"
        println(line)
        val output = File("build/budget-probe/conversion-index-timings.txt")
        output.parentFile.mkdirs()
        output.writeText(line + "\n")
    }
}
