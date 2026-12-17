package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.shared.apptemplate.androidComposeProject
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class AndroidAppTemplateSpec : StringSpec({
    "theProjectCarriesTheFilesAnAndroidBuildNeeds" {
        val files = androidComposeProject("Demo", "com.example.demo").associateBy { file -> file.path }

        files.keys shouldBe setOf(
            "settings.gradle.kts",
            "build.gradle.kts",
            "app/build.gradle.kts",
            "app/src/main/AndroidManifest.xml",
            "app/src/main/java/com/example/demo/MainActivity.kt",
            "app/src/main/res/resources.properties",
            "README.md",
            ".gitignore",
            "gradle.properties",
        )
    }
    "theManifestDeclaresTheMainActivityAsLauncher" {
        val manifest = androidComposeProject("Demo", "com.example.demo")
            .single { file -> file.path.endsWith("AndroidManifest.xml") }.text

        manifest.contains("android:name=\".MainActivity\"") shouldBe true
        manifest.contains("android.intent.action.MAIN") shouldBe true
        manifest.contains("android:label=\"Demo\"") shouldBe true
    }
    "theMainActivitySetsContentWithAnEditableScreen" {
        val main = androidComposeProject("Demo", "com.example.demo")
            .single { file -> file.path.endsWith("MainActivity.kt") }.text

        main.contains("package com.example.demo") shouldBe true
        main.contains("setContent") shouldBe true
        main.contains("fun HomeScreen()") shouldBe true
        main.contains("Text(text = \"Hello from RotaBlock\")") shouldBe true
        main.contains("Button(onClick = {})") shouldBe true
    }
    "noTemplatePlaceholderLeaksIntoAnyFile" {
        val files = androidComposeProject("Demo", "com.example.demo")

        files.all { file -> '$' !in file.text || file.path == "README.md" } shouldBe true
        files.single { file -> file.path == "README.md" }.text.contains("./gradlew :app:assembleDebug") shouldBe true
    }
    "blankNamesAreRejected" {
        shouldThrow<IllegalArgumentException> { androidComposeProject("", "com.example.demo") }
        shouldThrow<IllegalArgumentException> { androidComposeProject("Demo", " ") }
    }
})
