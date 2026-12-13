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

val pitestVersionValue = "1.30.2"
val pitestJunit5VersionValue = "1.2.3"

val pitestClasspath = configurations.create("pitestClasspath")

dependencies {
    add("pitestClasspath", "org.pitest:pitest-command-line:$pitestVersionValue")
    add("pitestClasspath", "org.pitest:pitest-junit5-plugin:$pitestJunit5VersionValue")
    add("pitestClasspath", "org.junit.platform:junit-platform-launcher:1.13.4")
}

tasks.register<JavaExec>("pitestDesktop") {
    group = "verification"
    description = "Runs PIT mutation testing over the desktop classes and tests"
    classpath = pitestClasspath
    mainClass.set("org.pitest.mutationtest.commandline.MutationCoverageReport")

    val desktopTarget = kotlin.targets.getByName("desktop")
    val desktopMain = desktopTarget.compilations["main"]
    val desktopTest = desktopTarget.compilations["test"]
    dependsOn(desktopMain.compileTaskProvider, desktopTest.compileTaskProvider)

    val reportDir = layout.buildDirectory.dir("reports/pitest").get().asFile
    doFirst {
        println("PIT classpath: " + pitestClasspath.files.joinToString(",") { it.name })
        val mutablePaths = desktopMain.output.allOutputs.files.joinToString(",") { it.absolutePath }
        val testClasspath = (
            configurations.getByName("desktopTestRuntimeClasspath").files +
                desktopTest.output.allOutputs.files
            ).joinToString(",") { it.absolutePath }
        args = listOf(
            "--targetClasses=dev.rotalex.rotablock.core.engine.*",
            "--targetTests=dev.rotalex.rotablock.core.engine.*",
            "--sourceDirs=src/commonMain/kotlin,src/desktopMain/kotlin",
            "--reportDir=$reportDir",
            "--outputFormats=XML,HTML",
            "--timestampedReports=false",
            "--threads=4",
            "--mutableCodePaths=$mutablePaths",
            "--classPath=$testClasspath",
        )
    }
}
