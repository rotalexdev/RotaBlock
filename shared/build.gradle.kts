plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library.compose)
    alias(rootLibs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "dev.rotalex.rotablock.shared"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:language"))
            api(project(":core:block"))
            implementation(project(":core:engine"))
            implementation(project(":ui:block"))
            implementation(project(":lang:json"))
            implementation(project(":lang:yaml"))
            implementation(project(":lang:java"))
            implementation(project(":lang:kotlin"))
            implementation(libs.filekit.dialogs.compose)
            implementation(rootLibs.jetbrains.androidx.navigation3.ui)
            implementation(rootLibs.kotlinx.serialization.core)
            implementation(rootLibs.kotlinx.coroutines.core)
            implementation(rootLibs.jetbrains.compose.ui.tooling.preview)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
