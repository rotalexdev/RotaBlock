package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class VariableFacetsSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun all(store: EditorStore): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(store.snapshot.tree.root, blocks)
        return blocks
    }

    fun initializerText(store: EditorStore, block: BlockNode): String? {
        val reference = variableFacetsOf(block).initializer ?: return null
        val child = store.snapshot.tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
            ?.children?.getOrNull(reference.index) ?: return null
        return store.snapshot.text.substring(child.range.start, child.range.end)
    }

    "aJavaFieldExposesNameTypeAndInitializerFacets" {
        val store = EditorStore(
            "class C { int count = 0; long total; String label; }\n",
            language = TreeSitterJava.id,
        )
        val field = all(store).single { block -> block.variable && block.kind.id.endsWith("field_declaration") &&
            store.snapshot.text.substring(block.range.start, block.range.end).contains("count") }

        val facets = variableFacetsOf(field)
        facets.name?.text shouldBe "count"
        facets.type?.text shouldBe "int"
        initializerText(store, field) shouldBe "0"
    }

    "aJavaDeclarationWithoutInitializerHasNoInitializerFacet" {
        val store = EditorStore(
            "class C { long total; }\n",
            language = TreeSitterJava.id,
        )
        val field = all(store).single { block -> block.variable }

        val facets = variableFacetsOf(field)
        facets.name?.text shouldBe "total"
        facets.type?.text shouldBe "long"
        facets.initializer shouldBe null
    }

    "aKotlinPropertyExposesNameTypeAndInitializerFacets" {
        val store = EditorStore("val total: Long = 0\n", language = TreeSitterKotlin.id)
        val property = all(store).single { block -> block.variable }

        val facets = variableFacetsOf(property)
        facets.name?.text shouldBe "total"
        facets.type?.text shouldBe "Long"
        initializerText(store, property) shouldBe "0"
    }

    "creatingAJavaFieldInsertsAVariableDeclarationWithFacets" {
        val store = EditorStore("class C { int existing; }\n", language = TreeSitterJava.id)
        val target = variableCreationTarget(store.snapshot.tree.root)

        target shouldNotBe null
        target!!.template.id shouldBe "field"
        store.insertTemplateAt(
            SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount),
            target.template,
        )

        store.snapshot.text.contains("int name;") shouldBe true
        val created = all(store).filter { block -> block.variable }.last()
        variableFacetsOf(created).name?.text shouldBe "name"
        variableFacetsOf(created).type?.text shouldBe "int"
    }

    "creatingAKotlinPropertyInsertsAVariableDeclarationWithFacets" {
        val store = EditorStore("val existing: Int = 1\n", language = TreeSitterKotlin.id)
        val target = variableCreationTarget(store.snapshot.tree.root)

        target shouldNotBe null
        target!!.template.id shouldBe "property"
        store.insertTemplateAt(
            SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount),
            target.template,
        )

        store.snapshot.text.contains("val name: Int = 0") shouldBe true
        val created = all(store).filter { block -> block.variable }.last()
        variableFacetsOf(created).name?.text shouldBe "name"
        variableFacetsOf(created).type?.text shouldBe "Int"
    }

    "creatingAJavaLocalInAnOpenFunctionPageInsertsIntoItsBody" {
        val store = EditorStore(
            "class C { void m() { int a = 1; } }\n",
            language = TreeSitterJava.id,
        )
        val method = all(store).single { block -> block.kind.id.endsWith("method_declaration") }
        val target = variableCreationTarget(store.snapshot.tree.root, method)

        target shouldNotBe null
        target!!.template.id shouldBe "local-variable"
        store.insertTemplateAt(
            SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount),
            target.template,
        )

        store.snapshot.text.contains("int name;") shouldBe true
        val created = all(store).filter { block -> block.variable }.last()
        variableFacetsOf(created).name?.text shouldBe "name"
        variableFacetsOf(created).type?.text shouldBe "int"
    }

    "creatingAKotlinLocalInAnOpenFunctionPageInsertsIntoItsBody" {
        val store = EditorStore("fun m() { val a = 1 }\n", language = TreeSitterKotlin.id)
        val function = all(store).single { block -> block.kind.id.endsWith("function_declaration") }
        val target = variableCreationTarget(store.snapshot.tree.root, function)

        target shouldNotBe null
        target!!.template.id shouldBe "local-property"
        store.insertTemplateAt(
            SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount),
            target.template,
        )

        store.snapshot.text.contains("val name: Int = 0") shouldBe true
        val created = all(store).filter { block -> block.variable }.last()
        variableFacetsOf(created).name?.text shouldBe "name"
    }

    "aJsonDocumentHasNoCreationTarget" {
        val store = EditorStore("{}")

        variableCreationTarget(store.snapshot.tree.root) shouldBe null
    }

    "typeSymbolsHarvestTypeFieldsInDocumentOrderWithoutDuplicates" {
        val store = EditorStore(
            "class C { int a; long b; int c; String label; }\n",
            language = TreeSitterJava.id,
        )

        store.typeSymbols() shouldBe listOf("int", "long", "String")
    }

    "aMethodHasANameFacetButIsNoVariable" {
        val store = EditorStore("class C { void m() { g(); } }\n", language = TreeSitterJava.id)
        val method = all(store).single { block -> block.kind.id.endsWith("method_declaration") }

        variableFacetsOf(method).name?.text shouldNotBe null
        all(store).filter { block -> block.variable }.size shouldBe 0
    }
})
