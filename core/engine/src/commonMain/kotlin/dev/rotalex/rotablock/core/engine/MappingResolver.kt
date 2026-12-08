package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.LanguageId

/**
 * Resolves the one mapping registered for a language.
 *
 * Two mappings serving the same language are a registry conflict: resolution fails instead of taking the
 * first registration, so a packaging mistake surfaces immediately rather than as a mysterious projection.
 * A language with no mapping resolves to `null` and still projects wholly opaque.
 */
internal object MappingResolver {
    /** The mapping serving [language], or `null` when none does. Throws when more than one claims it. */
    fun mappingFor(mappings: ExtensionPoint<BlockMapping>, language: LanguageId): BlockMapping? {
        val claimants = mappings.extensions().filter { language in it.languages }
        check(claimants.size <= 1) {
            "Conflicting block mappings for language '${language.id}': " +
                "${claimants.size} mappings claim it, but exactly one may be registered."
        }
        return claimants.singleOrNull()
    }
}
