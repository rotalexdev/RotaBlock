plugins {
    alias(rootLibs.plugins.convention.android.application.compose)
}

val rotablockVersion = providers.gradleProperty("rotablockVersion")
val rotablockVersionCode = providers.gradleProperty("rotablockVersionCode")

android {
    namespace = "dev.rotalex.rotablock.android"

    defaultConfig {
        applicationId = "dev.rotalex.rotablock"
        versionCode = rotablockVersionCode.getOrElse("1").toInt()
        versionName = rotablockVersion.getOrElse("0.1.0")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        generateLocaleConfig = false
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
