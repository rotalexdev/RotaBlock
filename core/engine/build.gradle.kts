plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library)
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

val desktopMainSourceSet = kotlin.sourceSets["desktopMain"]
val desktopTestSourceSet = kotlin.sourceSets["desktopTest"]

pitest {
    targetClasses = setOf("dev.rotalex.rotablock.core.engine.*")
    pitestVersion = libs.versions.pitest.get()
    junit5PluginVersion = libs.versions.pitestJunit5.get()
    threads = 4
    outputFormats = setOf("XML", "HTML")
    timestampedReports = false
    mainSourceSets = listOf(desktopMainSourceSet)
    testSourceSets = listOf(desktopTestSourceSet)
}
