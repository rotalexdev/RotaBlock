package dev.rotalex.rotablock.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.shared.EditorStore
import dev.rotalex.rotablock.ui.block.BlockFocus
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceBudgetProbeTest {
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

    private fun medianMillis(runs: Int, warmup: Int, block: () -> Unit): Double {
        repeat(warmup) { block() }
        val samples = List(runs) {
            val start = System.nanoTime()
            block()
            (System.nanoTime() - start) / 1_000_000.0
        }.sorted()
        return samples[samples.size / 2]
    }

    private fun middleValueField(store: EditorStore): BlockNode {
        val document = store.snapshot.tree.root.slots.flatMap { slot -> slot.children }.single()
        val pair = document.slots.flatMap { slot -> slot.children }[1000]
        return pair.slots.single().children.single()
    }

    @Test
    fun deviceTimingsAreRecorded() {
        val members = 2000
        val text = document(members)
        val coldStartMillis = medianMillis(runs = 5, warmup = 1) { EditorStore(text) }
        val keystrokeMillis = medianMillis(runs = 5, warmup = 1) {
            val store = EditorStore(text)
            val value = middleValueField(store)
            store.focusOn(BlockFocus.Field(value.id, 0))
            store.edit(BlockEdit.SetField(BlockRef(value.id), 0, "7"))
            store.commit()
        }
        val edited = EditorStore(text)
        val value = middleValueField(edited)
        edited.focusOn(BlockFocus.Field(value.id, 0))
        edited.edit(BlockEdit.SetField(BlockRef(value.id), 0, "7"))
        edited.commit()
        val reparsed = EditorStore(edited.snapshot.text)
        assertEquals(shape(reparsed.snapshot.tree.root), shape(edited.snapshot.tree.root))

        val line = "DEVICE_BUDGET members=$members coldStartMs=$coldStartMillis keystrokeMs=$keystrokeMillis"
        println(line)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.cacheDir, "device-budget.txt").writeText(line + "\n")
    }
}
