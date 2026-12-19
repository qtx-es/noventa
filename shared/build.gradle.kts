import java.util.Properties

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.compose")
}

// The address of your own server, if you have one: SERVER=host.name in ~/.config/noventa/deploy.env.
// -Pserver= builds an APK to hand out, with no address inside.
val server = providers.gradleProperty("server").orNull ?: Properties().apply {
    val file = File(System.getProperty("user.home"), ".config/noventa/deploy.env")
    if (file.exists()) file.inputStream().use { load(it) }
}.getProperty("SERVER", "")

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
            implementation("androidx.work:work-runtime-ktx:2.10.1")
        }
        androidUnitTest.dependencies {
            implementation("junit:junit:4.13.2")
        }
    }
}

android {
    namespace = "app.noventa"
    compileSdk = 35
    defaultConfig {
        minSdk = 28
        resValue("string", "server_url", if (server.isEmpty()) "" else "https://$server")
    }
    buildFeatures { resValues = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
