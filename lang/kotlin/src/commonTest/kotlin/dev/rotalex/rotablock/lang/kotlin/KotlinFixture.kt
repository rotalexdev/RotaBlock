package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockProjectionService
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.engine.EngineProjectionService
import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.ParsedFile

/** One Kotlin source projected through the real adapter, mapping and engine. */
internal class KotlinFixture(val text: String) {
    val service: BlockProjectionService = EngineProjectionService(registrations())
    val mapping: BlockMapping = KotlinBlockMapping()
    val parsed: ParsedFile = TreeSitterKotlin.adapter().parse(text, VERSION)
    val tree: BlockTree = service.project(parsed, TreeSitterKotlin.id)

    val topLevel: List<BlockNode> get() = tree.root.slots.flatMap { it.children }

    fun elements(container: BlockNode): List<BlockNode> = container.slots.flatMap { it.children }

    fun compile(edit: BlockEdit): List<DocumentEdit> = service.compile(edit, tree, text)

    fun apply(edit: BlockEdit): String = apply(compile(edit))

    fun apply(edits: List<DocumentEdit>): String = edits.fold(text) { current, edit ->
        current.replaceRange(edit.offset, edit.offset + edit.oldLength, edit.newText)
    }

    private companion object {
        const val VERSION = 1L

        fun registrations(): ExtensionPoint<BlockMapping> =
            ExtensionPoint<BlockMapping>("test.kotlin.mappings").apply { register(KotlinBlockMapping()) }
    }
}
