package dev.rotalex.rotablock.lang.yaml

internal object YamlNative {
    external fun yamlLanguage(): Long
}

internal actual fun yamlLanguage(): Long {
    System.loadLibrary("ktreesitter-yaml")
    return YamlNative.yamlLanguage()
}
