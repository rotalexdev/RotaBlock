@file:OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)

import org.gradle.api.attributes.java.TargetJvmVersion

plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library.compose)
    alias(libs.plugins.roborazzi)
}

roborazzi {
    separateOutputDirs.set(true)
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
            implementation(libs.filekit.dialogs.compose)
            implementation(rootLibs.kotlinx.coroutines.core)
            implementation(rootLibs.jetbrains.compose.material.icons.extended)
            implementation(rootLibs.jetbrains.compose.ui.tooling.preview)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        named("desktopTest") {
            dependencies {
                implementation(libs.roborazzi.compose.desktop)
            }
        }
    }
}

afterEvaluate {
    listOf("desktopTestCompileClasspath", "desktopTestRuntimeClasspath").forEach { name ->
        configurations.named(name) {
            attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 17)
        }
    }
}
