plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library)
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
            implementation(kotlin("test"))
            implementation(libs.kotest.framework.engine)
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotest.runner.junit5)
            implementation(project(":core:testkit")) {
                exclude(group = "org.jetbrains.kotlin", module = "kotlin-test-junit")
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
