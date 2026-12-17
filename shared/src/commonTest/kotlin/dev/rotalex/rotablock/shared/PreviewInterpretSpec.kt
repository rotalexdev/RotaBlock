package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class PreviewInterpretSpec : StringSpec({
    "theTemplateScreenInterpretsToItsColumn" {
        val store = EditorStore(
            """
            fun HomeScreen() {
                Column {
                    Text(text = "Hello from RotaBlock")
                    Button(onClick = {}) {
                        Text(text = "Tap me")
                    }
                }
            }
            """.trimIndent() + "\n",
            language = TreeSitterKotlin.id,
        )

        val node = previewTreeOf(store.snapshot.tree)
        error("PREVIEW_SHAPE: " + describe(node))

        val column = node.shouldBeInstanceOf<PreviewNode.Column>()
        column.children.size shouldBe 1.also { check(describe(node) == "x") }
        val inner = column.children.single().shouldBeInstanceOf<PreviewNode.Column>()
        inner.children[0].shouldBeInstanceOf<PreviewNode.Text>().text shouldBe "Hello from RotaBlock"
        inner.children[1].shouldBeInstanceOf<PreviewNode.Button>().label shouldBe "Tap me"
    }
    "anUnsupportedCallBecomesANamedPlaceholder" {
        val store = EditorStore(
            """
            fun HomeScreen() {
                Column {
                    LazyColumn {
                    }
                }
            }
            """.trimIndent() + "\n",
            language = TreeSitterKotlin.id,
        )

        val node = previewTreeOf(store.snapshot.tree)
        error("PREVIEW_SHAPE: " + describe(node))
        val column = node.shouldBeInstanceOf<PreviewNode.Column>()
        val inner = column.children.single().shouldBeInstanceOf<PreviewNode.Column>()

        inner.children.single().shouldBeInstanceOf<PreviewNode.Unsupported>().name shouldBe "LazyColumn"
    }
    "aJsonDocumentHasNoPreview" {
        val store = EditorStore("""{"a": 1}""")

        (previewTreeOf(store.snapshot.tree) == null) shouldBe true
    }
    "aKotlinFileWithoutAScreenHasNoPreview" {
        val store = EditorStore("fun helper() { g() }\n", language = TreeSitterKotlin.id)

        (previewTreeOf(store.snapshot.tree) == null) shouldBe true
    }
})

private fun describe(node: PreviewNode?): String = when (node) {
    null -> "null"
    is PreviewNode.Column -> "Column" + node.children.map { describe(it) }
    is PreviewNode.Row -> "Row" + node.children.map { describe(it) }
    is PreviewNode.Box -> "Box" + node.children.map { describe(it) }
    is PreviewNode.Text -> "Text(" + node.text + ")"
    is PreviewNode.Button -> "Button(" + node.label + ")"
    is PreviewNode.TextField -> "TextField(" + node.value + ")"
    is PreviewNode.Spacer -> "Spacer"
    is PreviewNode.Unsupported -> "Unsupported(" + node.name + ")"
}
