package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml

/**
 * The host's language policy: the file name extension decides, and anything unrecognized is JSON.
 *
 * Detection lives in the host and never in the engine: a document's language is chosen once, when the
 * host opens it, and the tree carries it from then on.
 */
fun languageForFileName(fileName: String?): LanguageId {
    val extension = fileName?.substringAfterLast('.', "")?.lowercase()
    return when (extension) {
        "yaml", "yml" -> TreeSitterYaml.id
        "java" -> TreeSitterJava.id
        "kt", "kts" -> TreeSitterKotlin.id
        else -> TreeSitterJson.id
    }
}
