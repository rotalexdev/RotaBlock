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
        namespace = "dev.rotalex.rotablock.ui.block"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:block"))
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
