package dev.rotalex.rotablock.shared.apptemplate

/**
 * The files of a minimal, buildable Android Compose project, generated from blocks.
 *
 * The template is plain text on purpose: the generated project is a real Gradle project a
 * developer can open anywhere, and every source file in it is also a RotaBlock document, so
 * the screen the user edits with blocks is the same Kotlin the project compiles.
 */

/** One file of the generated project: a path relative to the project root and its text. */
class TemplateFile(val path: String, val text: String)

/** The generated project for an app named [appName] with application id [applicationId]. */
fun androidComposeProject(appName: String, applicationId: String): List<TemplateFile> {
    require(applicationId.isNotBlank()) { "An application id is required." }
    require(appName.isNotBlank()) { "An application name is required." }
    val pkg = applicationId
    val mainPath = "app/src/main/java/${pkg.replace('.', '/')}/MainActivity.kt"
    return listOf(
        TemplateFile(
            "settings.gradle.kts",
            """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
                versionCatalogs {
                    create("rootLibs") {
                        from("io.github.alexanderrotela20.catalog:version-catalog:1.2.7")
                    }
                }
            }
            rootProject.name = "$appName"
            include(":app")
            """.trimIndent() + "\n",
        ),
        TemplateFile(
            "build.gradle.kts",
            """
            plugins {
                alias(rootLibs.plugins.android.application) apply false
                alias(rootLibs.plugins.kotlin.serialization) apply false
                alias(rootLibs.plugins.compose.compiler) apply false
                alias(rootLibs.plugins.convention.android.application.compose) apply false
            }
            """.trimIndent() + "\n",
        ),
        TemplateFile(
            "app/build.gradle.kts",
            """
            plugins {
                alias(rootLibs.plugins.android.application)
                alias(rootLibs.plugins.kotlin.serialization)
                alias(rootLibs.plugins.compose.compiler)
                alias(rootLibs.plugins.convention.android.application.compose)
            }

            android {
                namespace = "$pkg"

                defaultConfig {
                    applicationId = "$pkg"
                    versionCode = 1
                    versionName = "1.0"
                }
            }

            dependencies {
                implementation("androidx.activity:activity-compose:1.10.1")
                implementation(rootLibs.androidx.compose.material3)
                implementation(rootLibs.androidx.compose.ui)
                implementation(rootLibs.androidx.compose.foundation)
            }
            """.trimIndent() + "\n",
        ),
        TemplateFile(
            "app/src/main/AndroidManifest.xml",
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">

                <application
                    android:label="$appName"
                    android:theme="@android:style/Theme.Material.Light.NoActionBar">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>

            </manifest>
            """.trimIndent() + "\n",
        ),
        TemplateFile(
            mainPath,
            """
            package $pkg

            import android.os.Bundle
            import androidx.activity.ComponentActivity
            import androidx.activity.compose.setContent
            import androidx.activity.enableEdgeToEdge
            import androidx.compose.foundation.layout.Column
            import androidx.compose.foundation.layout.padding
            import androidx.compose.material3.Button
            import androidx.compose.material3.MaterialTheme
            import androidx.compose.material3.Scaffold
            import androidx.compose.material3.Text
            import androidx.compose.material3.ExperimentalMaterial3Api
            import androidx.compose.material3.TopAppBar
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            class MainActivity : ComponentActivity() {
                override fun onCreate(savedInstanceState: Bundle?) {
                    enableEdgeToEdge()
                    super.onCreate(savedInstanceState)
                    setContent {
                        MaterialTheme {
                            HomeScreen()
                        }
                    }
                }
            }

            @OptIn(ExperimentalMaterial3Api::class)
            @Composable
            fun HomeScreen() {
                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text(text = "$appName") })
                    },
                ) { padding ->
                    Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                        Text(text = "Hello from RotaBlock")
                        Button(onClick = {}) {
                            Text(text = "Tap me")
                        }
                    }
                }
            }
            """.trimIndent() + "\n",
        ),
        TemplateFile(
            "app/src/main/res/resources.properties",
            "unqualifiedResLocale=en\n",
        ),
        TemplateFile(
            "README.md",
            """
            # $appName

            Generated with RotaBlock. The screen in `MainActivity.kt` is edited with blocks
            inside RotaBlock and committed from the same text shown here.

            ## Build

            ${'$'} ./gradlew :app:assembleDebug

            The debug APK lands in `app/build/outputs/apk/debug/`.
            """.trimIndent() + "\n",
        ),
        TemplateFile(
            ".gitignore",
            """
            .gradle/
            build/
            app/build/
            local.properties
            """.trimIndent() + "\n",
        ),
        TemplateFile(
            "gradle.properties",
            """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            kotlin.code.style=official
            android.nonTransitiveRClass=true
            """.trimIndent() + "\n",
        ),
    )
}
