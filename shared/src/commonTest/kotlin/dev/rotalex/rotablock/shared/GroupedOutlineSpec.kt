package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.ui.block.displayLabel
import dev.rotalex.rotablock.ui.block.outlineRows
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class GroupedOutlineSpec : StringSpec({
    "aJavaClassGroupsItsMethodsAndLeavesFieldsToTheVariablesSection" {
        val store = EditorStore(
            "class C { int f; void a() { g(); } int b() { return 1; } }\n",
            language = TreeSitterJava.id,
        )

        val rows = groupedOutlineRows(store.snapshot.tree.root)

        rows.size shouldBe 1
        rows.single().block.kind.id.endsWith("class_declaration") shouldBe true
        rows.single().children.map { row -> row.block.kind.id.substringAfterLast('.') } shouldBe
            listOf("method_declaration", "method_declaration")
        rows.single().group shouldBe true
        rows.single().children.all { row -> !row.group } shouldBe true
    }

    "kotlinTopLevelFunctionsComeBeforeClassGroups" {
        val store = EditorStore(
            "fun top() { g() }\nclass C { fun m() { g() } }\n",
            language = TreeSitterKotlin.id,
        )

        val rows = groupedOutlineRows(store.snapshot.tree.root)

        rows.size shouldBe 3
        rows[0].group shouldBe true
        rows[1].block.kind.id.endsWith("function_declaration") shouldBe true
        rows[2].block.kind.id.endsWith("class_declaration") shouldBe true
        rows[2].children.map { row -> row.block.kind.id.substringAfterLast('.') } shouldBe
            listOf("function_declaration")
    }

    "aNestedClassGroupsInsideItsOuterClass" {
        val store = EditorStore(
            "class Outer { class Inner { void m() { g(); } } void top() { g(); } }\n",
            language = TreeSitterJava.id,
        )

        val rows = groupedOutlineRows(store.snapshot.tree.root)
        val outer = rows.single()
        val kinds = outer.children.map { row -> row.block.kind.id.substringAfterLast('.') }

        kinds.contains("class_declaration") shouldBe true
        kinds.contains("method_declaration") shouldBe true
        val inner = outer.children.single { row -> row.block.kind.id.endsWith("class_declaration") }
        inner.children.map { row -> row.block.kind.id.substringAfterLast('.') } shouldBe
            listOf("method_declaration")
    }

    "aFunctionKeepsItsInnerBlocksAsRows" {
        val store = EditorStore(
            "class C { void m() { g(); h(); } }\n",
            language = TreeSitterJava.id,
        )

        val rows = groupedOutlineRows(store.snapshot.tree.root)
        val method = rows.single().children.single()

        method.children.isNotEmpty() shouldBe true
    }

    "addingAJavaMethodInsertsAPageableDeclarationIntoTheClassBody" {
        val store = EditorStore("class C { void a() { g(); } }\n", language = TreeSitterJava.id)
        val classBlock = groupedOutlineRows(store.snapshot.tree.root).single().block
        val target = functionCreationTarget(classBlock)

        target shouldNotBe null
        target!!.template.id shouldBe "method"
        store.insertTemplateAt(
            SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount),
            target.template,
        )

        store.snapshot.text.contains("void method()") shouldBe true
        val created = store.snapshot.tree.block(target.ownerId)!!.slots[target.slotIndex]
            .children[target.childCount]
        isPageBlock(created) shouldBe true
    }

    "addingAKotlinFunctionInsertsAPageableDeclarationIntoTheClassBody" {
        val store = EditorStore("class C { fun a() { g() } }\n", language = TreeSitterKotlin.id)
        val classBlock = groupedOutlineRows(store.snapshot.tree.root)
            .single { row -> row.block.kind.id.endsWith("class_declaration") }.block
        val target = functionCreationTarget(classBlock)

        target shouldNotBe null
        target!!.template.id shouldBe "function"
        store.insertTemplateAt(
            SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount),
            target.template,
        )

        store.snapshot.text.contains("fun function()") shouldBe true
        val created = store.snapshot.tree.block(target.ownerId)!!.slots[target.slotIndex]
            .children[target.childCount]
        isPageBlock(created) shouldBe true
    }

    "aKotlinFileWithAFunctionStartsWithAFileHeaderGroup" {
        val store = EditorStore("fun top() { g() }\n", language = TreeSitterKotlin.id)

        val rows = groupedOutlineRows(store.snapshot.tree.root)

        rows.size shouldBe 2
        rows[0].group shouldBe true
        rows[0].block.id shouldBe store.snapshot.tree.root.id
        rows[1].block.kind.id.endsWith("function_declaration") shouldBe true
    }

    "aKotlinFileWithoutFunctionsStillOffersTheFileHeader" {
        val store = EditorStore("val x: Int = 1\n", language = TreeSitterKotlin.id)

        val rows = groupedOutlineRows(store.snapshot.tree.root)

        rows.first().group shouldBe true
        rows.first().block.id shouldBe store.snapshot.tree.root.id
    }

    "aJavaFileHasNoFileHeader" {
        val store = EditorStore("class C { void m() { g(); } }\n", language = TreeSitterJava.id)

        val rows = groupedOutlineRows(store.snapshot.tree.root)

        rows.single().group shouldBe true
        rows.single().block.kind.id.endsWith("class_declaration") shouldBe true
    }

    "addingAFileLevelFunctionInsertsAPageableDeclaration" {
        val store = EditorStore("val x: Int = 1\n", language = TreeSitterKotlin.id)
        val target = fileFunctionTarget(store.snapshot.tree.root)

        target shouldNotBe null
        target!!.template.id shouldBe "function"
        store.insertTemplateAt(
            SlotRef(BlockRef(target.ownerId), target.slotIndex, target.childCount),
            target.template,
        )

        store.snapshot.text.contains("fun function()") shouldBe true
        val created = store.snapshot.tree.block(target.ownerId)!!.slots[target.slotIndex]
            .children[target.childCount]
        isPageBlock(created) shouldBe true
    }

    "aJsonDocumentFallsBackToThePlainTree" {
        val store = EditorStore("""{"a": [1, 2]}""", language = TreeSitterJson.id)

        val grouped = groupedOutlineRows(store.snapshot.tree.root)
        val plain = outlineRows(store.snapshot.tree.root)

        grouped.map { row -> row.block.id } shouldBe plain.map { row -> row.block.id }
    }

    "aKotlinFileWithOnlyAPropertyKeepsItsPlainRowsAfterTheHeader" {
        val store = EditorStore("val x: Int = 1\n", language = TreeSitterKotlin.id)

        val grouped = groupedOutlineRows(store.snapshot.tree.root)
        val plain = outlineRows(store.snapshot.tree.root)

        grouped.first().group shouldBe true
        grouped.drop(1).map { row -> row.block.id } shouldBe plain.filter { row -> !row.block.variable }.map { row -> row.block.id }
    }
})
