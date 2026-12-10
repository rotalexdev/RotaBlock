package dev.rotalex.rotablock.lang.java

internal object JavaNative {
    external fun javaLanguage(): Long
}

internal actual fun javaLanguage(): Long {
    System.loadLibrary("ktreesitter-java")
    return JavaNative.javaLanguage()
}
