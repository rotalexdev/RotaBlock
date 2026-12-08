package dev.rotalex.rotablock.core.language

/**
 * The contract a host implements to make one language available to the framework.
 *
 * An adapter is total over malformed input: [parse] returns a [ParsedFile] for any text and marks the
 * regions it cannot parse with [NodeKind.ERROR] instead of throwing, so an editor can always place a
 * caret.
 */
interface LanguageAdapter {
    /** The language this adapter serves. */
    val language: LanguageId

    /** Parses [source] at [version] into the neutral tree, for any input at all. */
    fun parse(source: CharSequence, version: Long): ParsedFile
}

/**
 * Resolves the one adapter registered for [language], or `null` when none is.
 *
 * Two adapters claiming the same language are a registry conflict: resolution fails instead of taking the
 * first registration, so a packaging mistake surfaces immediately rather than as a parser chosen by chance.
 */
fun ExtensionPoint<LanguageAdapter>.adapterFor(language: LanguageId): LanguageAdapter? {
    val claimants = extensions().filter { it.language == language }
    check(claimants.size <= 1) {
        "Conflicting language adapters for language '${language.id}': " +
            "${claimants.size} adapters claim it, but exactly one may be registered."
    }
    return claimants.singleOrNull()
}
