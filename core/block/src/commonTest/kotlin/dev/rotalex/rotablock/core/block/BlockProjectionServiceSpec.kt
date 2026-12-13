package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.ParsedFile
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class BlockProjectionServiceSpec : StringSpec({
    val source = "f(42)"
    val language = LanguageId("kotlin")
    val root = BlockNode(BlockId("root"), NodeKind.ROOT, SlotCategory.STATEMENT, null, TextRange(0, 5), emptyList())

    fun parsed() = ParsedFile(source, 7L, DomNode(NodeKind.ROOT, TextRange(0, 5), source))
    "projectsAParsedFileIntoATreeCarryingItsVersion" {
        val tree = FakeService(root).project(parsed(), language)
        tree.version shouldBe 7L
        tree.root shouldBeSameInstanceAs root
    }
    "compilesAnEditAgainstTheTreeItWasDerivedFrom" {
        val service = FakeService(root)
        val edit = BlockEdit.Delete(BlockRef(BlockId("root")))
        service.compile(edit, BlockTree(root, 7L, LanguageId("test"))) shouldBe listOf(DocumentEdit(0, 5, ""))
        service.seenEdit shouldBeSameInstanceAs edit
    }
    "aStaleReferenceCompilesToNoEdits" {
        val service = FakeService(root)
        (service.compile(BlockEdit.Delete(BlockRef(BlockId("gone"))), BlockTree(root, 7L, LanguageId("test"))).isEmpty()) shouldBe true
    }
})

private class FakeService(private val root: BlockNode) : BlockProjectionService {
    var seenEdit: BlockEdit? = null

    override fun project(parsed: ParsedFile, language: LanguageId): BlockTree =
        BlockTree(root, parsed.documentVersion, language)

    override fun compile(edit: BlockEdit, tree: BlockTree): List<DocumentEdit> {
        seenEdit = edit
        return if (tree.block((edit as? BlockEdit.Delete)?.block?.id ?: BlockId("absent")) == null) {
            emptyList()
        } else {
            listOf(DocumentEdit(0, 5, ""))
        }
    }
}
