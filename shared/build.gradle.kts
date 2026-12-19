import java.util.Properties
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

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
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "noventa"
        browser { commonWebpackConfig { outputFileName = "noventa.js" } }
        binaries.executable()
    }
    jvm("desktop") {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }
    sourceSets {
        // What the browser and the desktop share: both draw with Skia.
        val skikoMain by creating { dependsOn(commonMain.get()) }
        wasmJsMain.get().dependsOn(skikoMain)
        val desktopMain by getting { dependsOn(skikoMain) }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel:2.9.1")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
            implementation("androidx.work:work-runtime-ktx:2.10.1")
        }
        desktopMain.dependencies {
            implementation(compose.desktop.common)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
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

compose.resources {
    packageOfResClass = "app.noventa.res"
    publicResClass = false
}

// The service worker's cache name changes with every build, so a new version replaces the old one.
tasks.named<ProcessResources>("wasmJsProcessResources") {
    // Never up to date: the stamp below must be new on every build, or browsers would keep the old app.
    outputs.upToDateWhen { false }
    filesMatching("sw.js") { filter { it.replace("__BUILD__", System.currentTimeMillis().toString()) } }
}
