import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// The release key lives outside the repository.
val signing = Properties().apply {
    val file = File(System.getProperty("user.home"), ".config/noventa/signing.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

// So does the address of your own server, if you have one: SERVER=host.name
// -Pserver= builds an APK to hand out, with no address inside.
val server = providers.gradleProperty("server").orNull ?: Properties().apply {
    val file = File(System.getProperty("user.home"), ".config/noventa/deploy.env")
    if (file.exists()) file.inputStream().use { load(it) }
}.getProperty("SERVER", "")

android {
    namespace = "app.noventa.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "app.noventa"
        minSdk = 28
        targetSdk = 35
        versionCode = 16
        versionName = "3.3"
        // Lets that web page know the app is already installed.
        val quote = "\\\""
        resValue(
            "string",
            "asset_statements",
            if (server.isEmpty()) "[]" else
                "[{${quote}relation$quote: [${quote}delegate_permission/common.handle_all_urls$quote], " +
                    "${quote}target$quote: {${quote}namespace$quote: ${quote}web$quote, ${quote}site$quote: ${quote}https://$server$quote}}]",
        )
    }
    signingConfigs {
        if (signing.isNotEmpty()) {
            create("release") {
                storeFile = File(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("storePassword")
            }
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.findByName("release") }
    }
    buildFeatures { resValues = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":shared"))
}
