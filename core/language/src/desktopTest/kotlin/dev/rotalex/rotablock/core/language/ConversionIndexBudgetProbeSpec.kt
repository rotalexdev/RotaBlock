package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ConversionIndexBudgetProbeSpec : StringSpec({
    "conversionIndexBuildIsRecordedAndRoundTrips" {
        val text = document(2000)
        val millis = medianMillis(5) {
            val document = Document(text)
            document.charOffset(document.utf8.size)
        }
        val probe = Document(text)
        probe.charOffset(probe.utf8.size) shouldBe text.length
        probe.byteOffset(probe.length) shouldBe probe.utf8.size

        val line = "LANGUAGE_BUDGET lines=2000 conversionIndexMs=$millis"
        println(line)
        val output = File("build/budget-probe/conversion-index-timings.txt")
        output.parentFile.mkdirs()
        output.writeText(line + "\n")

    }
}) {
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


}
