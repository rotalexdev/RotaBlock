package dev.rotalex.rotablock.lang.kotlin

internal object KotlinNative {
    external fun kotlinLanguage(): Long
}

internal actual fun kotlinLanguage(): Long {
    System.loadLibrary("ktreesitter-kotlin")
    return KotlinNative.kotlinLanguage()
}
