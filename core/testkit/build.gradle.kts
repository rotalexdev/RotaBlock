plugins {
    alias(rootLibs.plugins.convention.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "dev.rotalex.rotablock.core.testkit"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:language"))
            api(project(":core:block"))
            api(libs.kotest.framework.engine)
            api(libs.kotest.assertions.core)
        }
        commonTest.dependencies {
            implementation(libs.kotest.runner.junit5)
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
