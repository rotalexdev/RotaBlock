plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library.compose)
    alias(rootLibs.plugins.ksp)
    alias(libs.plugins.paparazzi)
}

kotlin {
    android {
        namespace = "dev.rotalex.rotablock.shared"
        withHostTest {
            isIncludeAndroidResources = true
        }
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
            implementation(rootLibs.jetbrains.compose.material.icons.extended)
            implementation(rootLibs.androidx.datastore.preferences)
            implementation(rootLibs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(rootLibs.kotlinx.coroutines.core)
            implementation(rootLibs.jetbrains.compose.ui.tooling.preview)
        }
        getByName("androidHostTest") {
            dependencies {
                implementation(libs.paparazzi)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotest.framework.engine)
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotest.runner.junit5)
            implementation(libs.mockk)
        }
        desktopTest.dependencies {
            implementation(libs.turbine)
        }
    }
}

dependencies {
    add("kspAndroid", rootLibs.androidx.room.compiler)
    add("kspDesktop", rootLibs.androidx.room.compiler)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    if (name == "testAndroidHostTest") {
        filter {
            includeTestsMatching("dev.rotalex.rotablock.shared.DashboardPaparazziSpec")
        }
    }
}
