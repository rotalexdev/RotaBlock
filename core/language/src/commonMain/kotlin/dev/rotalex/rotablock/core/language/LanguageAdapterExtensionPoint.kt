package dev.rotalex.rotablock.core.language

/**
 * The one language adapter point: adapters are registered here explicitly and in order.
 *
 * There is no service loader, no reflection and no global mutable singleton; registration is the only way
 * an adapter enters a host.
 */
val LANGUAGE_ADAPTER_EP: ExtensionPoint<LanguageAdapter> = ExtensionPoint("language.adapter")
