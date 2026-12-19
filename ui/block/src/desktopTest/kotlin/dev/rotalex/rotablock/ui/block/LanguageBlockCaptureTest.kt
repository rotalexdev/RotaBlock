package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runDesktopComposeUiTest
import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.engine.EngineProjectionService
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.lang.java.JavaBlockMapping
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.KotlinBlockMapping
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class LanguageBlockCaptureTest {
    private fun treeOf(text: String, mapping: BlockMapping, id: dev.rotalex.rotablock.core.language.LanguageId, adapter: dev.rotalex.rotablock.core.language.LanguageAdapter): BlockTree {
        val point = ExtensionPoint<BlockMapping>("capture.mappings").apply { register(mapping) }
        val service = EngineProjectionService(point)
        return service.project(adapter.parse(text, 1L), id)
    }

    private fun capture(name: String, width: Int = 900, height: Int = 640, content: @androidx.compose.runtime.Composable () -> Unit) {
        runDesktopComposeUiTest(width = width, height = height) {
            setContent(content)
            onRoot().captureRoboImage(filePath = "src/desktopTest/snapshots/desktop/$name.png")
        }
    }

    @Test
    fun javaCanvas() {
        val text = """
            class Point {
                int x;
                int y;

                int sum() {
                    int total = x + y;
                    if (total > 0) {
                        return total;
                    }
                    return 0;
                }

                void print() {
                    System.out.println("sum=" + sum());
                }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, JavaBlockMapping(), TreeSitterJava.id, TreeSitterJava.adapter())
        capture("javaCanvas") { BlockCanvas(tree = tree) }
    }

    @Test
    fun kotlinCanvas() {
        val text = """
            class Greeter(val name: String) {
                fun greet(): String {
                    val message = "Hello, " + name
                    if (message.isNotEmpty()) {
                        return message
                    }
                    return "Hi"
                }
            }

            fun main() {
                val names = listOf("Ada", "Alan")
                names.forEach { println(it) }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, KotlinBlockMapping(), TreeSitterKotlin.id, TreeSitterKotlin.adapter())
        capture("kotlinCanvas") { BlockCanvas(tree = tree) }
    }

    @Test
    fun javaCallChain() {
        val text = """
            class Demo {
                void run() {
                    StringBuilder sb = new StringBuilder();
                    sb.append("a").append("b").append("c");
                    int result = Math.max(1, 2) + 3;
                }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, JavaBlockMapping(), TreeSitterJava.id, TreeSitterJava.adapter())
        capture("javaCallChain", height = 420) { BlockCanvas(tree = tree) }
    }

    @Test
    fun kotlinControlFlow() {
        val text = """
            fun grade(score: Int): String {
                if (score >= 90) {
                    return "A"
                } else if (score >= 75) {
                    return "B"
                } else {
                    return "C"
                }
            }

            fun count() {
                var total = 0
                for (item in listOf(1, 2, 3)) {
                    total += item
                }
                while (total < 10) {
                    total++
                }
                when (total) {
                    10 -> println("ten")
                    else -> println("other")
                }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, KotlinBlockMapping(), TreeSitterKotlin.id, TreeSitterKotlin.adapter())
        capture("kotlinControlFlow", height = 1400) { BlockCanvas(tree = tree) }
    }

    @Test
    fun kotlinExceptions() {
        val text = """
            fun read(): Int {
                try {
                    return parse("42")
                } catch (e: NumberFormatException) {
                    println(e.message)
                    return 0
                } finally {
                    println("done")
                }
            }

            fun fail() {
                throw IllegalStateException("bad")
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, KotlinBlockMapping(), TreeSitterKotlin.id, TreeSitterKotlin.adapter())
        capture("kotlinExceptions", height = 760) { BlockCanvas(tree = tree) }
    }

    @Test
    fun kotlinTypes() {
        val text = """
            class Box<T>(val value: T) {
                fun describe(): String {
                    val text = value as? String ?: "none"
                    val count: Int = (value as Int) + 1
                    return "${'$'}text:${'$'}count"
                }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, KotlinBlockMapping(), TreeSitterKotlin.id, TreeSitterKotlin.adapter())
        capture("kotlinTypes", height = 640) { BlockCanvas(tree = tree) }
    }

    @Test
    fun kotlinChains() {
        val text = """
            data class User(val name: String, val age: Int)

            fun make() {
                val user = User(name = "Ada", age = 36)
                val label = user.name.trim().uppercase().replace("A", "a")
                println(label)
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, KotlinBlockMapping(), TreeSitterKotlin.id, TreeSitterKotlin.adapter())
        capture("kotlinChains", height = 640) { BlockCanvas(tree = tree) }
    }

    @Test
    fun javaControlFlow() {
        val text = """
            class Flow {
                int grade(int score) {
                    if (score >= 90) {
                        return 4;
                    } else if (score >= 75) {
                        return 3;
                    } else {
                        return 2;
                    }
                }

                void loop() {
                    for (int i = 0; i < 3; i++) {
                        System.out.println(i);
                    }
                    while (true) {
                        break;
                    }
                }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, JavaBlockMapping(), TreeSitterJava.id, TreeSitterJava.adapter())
        capture("javaControlFlow", height = 1400) { BlockCanvas(tree = tree) }
    }

    @Test
    fun javaExceptions() {
        val text = """
            class Store {
                String[] names = {"Ada", "Alan"};

                int read(String raw) {
                    try {
                        return Integer.parseInt(raw);
                    } catch (NumberFormatException e) {
                        return -1;
                    }
                }

                void show() {
                    Object value = (String) names[0];
                    System.out.println(value);
                }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, JavaBlockMapping(), TreeSitterJava.id, TreeSitterJava.adapter())
        capture("javaExceptions", height = 1100) { BlockCanvas(tree = tree) }
    }

    @Test
    fun kotlinLambdas() {
        val text = """
            fun main() {
                val items = listOf(1, 2, 3)
                items.forEach {
                    println(it)
                }
                val doubled = items.map { value ->
                    value * 2
                }
            }
        """.trimIndent() + "\n"
        val tree = treeOf(text, KotlinBlockMapping(), TreeSitterKotlin.id, TreeSitterKotlin.adapter())
        capture("kotlinLambdas", height = 520) { BlockCanvas(tree = tree) }
    }
}
