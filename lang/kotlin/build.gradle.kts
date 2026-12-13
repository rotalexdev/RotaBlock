plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library)
    id("dev.rotalex.rotablock.jni")
}

kotlin {
    android {
        namespace = "dev.rotalex.rotablock.lang.kotlin"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:block"))
            api(project(":parser:tree-sitter"))
            api(libs.ktreesitter)
        }
        commonTest.dependencies {
            implementation(project(":core:engine"))
            implementation(project(":core:testkit"))
            implementation(libs.kotest.framework.engine)
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotest.runner.junit5)
        }
    }
}

rotablockJni {
    jvm {
        cmakeLists = "src/desktopMain/jni/CMakeLists.txt"
    }

    android {
        abis.set(setOf("arm64-v8a", "armeabi-v7a", "x86_64"))
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
