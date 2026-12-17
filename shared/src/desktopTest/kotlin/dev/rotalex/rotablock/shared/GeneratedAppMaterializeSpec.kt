package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.shared.apptemplate.androidComposeProject
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.io.File

class GeneratedAppMaterializeSpec : StringSpec({
    "theGeneratedProjectIsMaterializedForCi" {
        val target = System.getenv("GENERATED_APP_DIR")?.let { File(it) }
            ?: File("/tmp/opencode/generated-app")
        val files = androidComposeProject("DemoApp", "com.example.demo")
        files.forEach { file ->
            val out = File(target, file.path)
            out.parentFile?.mkdirs()
            out.writeText(file.text)
        }
        File(target, "app/src/main/java/com/example/demo/MainActivity.kt").exists() shouldBe true
        File(target, "settings.gradle.kts").exists() shouldBe true
    }
})
