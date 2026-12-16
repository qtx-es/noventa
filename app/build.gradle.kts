import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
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
    namespace = "app.noventa"
    compileSdk = 35
    defaultConfig {
        applicationId = "app.noventa"
        minSdk = 28
        targetSdk = 35
        versionCode = 6
        versionName = "1.4.1"
        resValue("string", "server_url", if (server.isEmpty()) "" else "https://$server")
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
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    testImplementation("junit:junit:4.13.2")
}
