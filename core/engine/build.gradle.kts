import info.solidsoft.gradle.pitest.PitestPluginExtension

plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library)
    id("java")
    alias(libs.plugins.pitest)
}

kotlin {
    android {
        namespace = "dev.rotalex.rotablock.core.engine"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:block"))
        }
        commonTest.dependencies {
            implementation(libs.kotest.framework.engine)
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotest.runner.junit5)
            implementation(project(":core:testkit"))
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

val desktopMainSourceSet = sourceSets["desktopMain"]
val desktopTestSourceSet = sourceSets["desktopTest"]
val pitestVersionValue = "1.30.2"
val pitestJunit5VersionValue = "1.2.3"

extensions.configure<PitestPluginExtension> {
    targetClasses.set(setOf("dev.rotalex.rotablock.core.engine.*"))
    pitestVersion.set(pitestVersionValue)
    junit5PluginVersion.set(pitestJunit5VersionValue)
    threads.set(4)
    outputFormats.set(setOf("XML", "HTML"))
    timestampedReports.set(false)
    mainSourceSets.set(listOf(desktopMainSourceSet))
    testSourceSets.set(listOf(desktopTestSourceSet))
}
