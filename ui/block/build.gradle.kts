@file:OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)

import org.gradle.api.attributes.java.TargetJvmVersion

plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library.compose)
    alias(libs.plugins.roborazzi)
}

roborazzi {
    separateOutputDirs.set(true)
    outputDir.set(file("src/desktopTest/snapshots"))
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
            implementation(libs.kotest.framework.engine)
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotest.runner.junit5)
        }
        named("desktopTest") {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.roborazzi.compose.desktop)
                implementation(project(":core:engine"))
                implementation(project(":lang:java"))
                implementation(project(":lang:kotlin"))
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

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
