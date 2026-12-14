package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.ui.block.displayLabel
import dev.rotalex.rotablock.ui.block.outlineRows
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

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
    }

    "kotlinTopLevelFunctionsComeBeforeClassGroups" {
        val store = EditorStore(
            "fun top() { g() }\nclass C { fun m() { g() } }\n",
            language = TreeSitterKotlin.id,
        )

        val rows = groupedOutlineRows(store.snapshot.tree.root)

        rows.size shouldBe 2
        rows[0].block.kind.id.endsWith("function_declaration") shouldBe true
        rows[1].block.kind.id.endsWith("class_declaration") shouldBe true
        rows[1].children.map { row -> row.block.kind.id.substringAfterLast('.') } shouldBe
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

    "aJsonDocumentFallsBackToThePlainTree" {
        val store = EditorStore("""{"a": [1, 2]}""", language = TreeSitterJson.id)

        val grouped = groupedOutlineRows(store.snapshot.tree.root)
        val plain = outlineRows(store.snapshot.tree.root)

        grouped.map { row -> row.block.id } shouldBe plain.map { row -> row.block.id }
    }

    "aKotlinFileWithOnlyAPropertyFallsBackToThePlainTree" {
        val store = EditorStore("val x: Int = 1\n", language = TreeSitterKotlin.id)

        val grouped = groupedOutlineRows(store.snapshot.tree.root)
        val plain = outlineRows(store.snapshot.tree.root)

        grouped.map { row -> row.block.id } shouldBe plain.map { row -> row.block.id }
    }
})
