import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.runtime)
    implementation(compose.material3)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
}

compose.desktop {
    application {
        mainClass = "app.noventa.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.AppImage)
            packageName = "Noventa"
            // The installers need three numbers, with the first above zero.
            packageVersion = "3.3.0"
            description = "A training diary for P90X and your own plans."
            vendor = "Noventa"
            linux { iconFile.set(project.file("src/main/resources/icon.png")) }
            // The JDK modules the app needs, so that the installer stays small.
            modules("java.prefs", "java.desktop", "jdk.unsupported")
        }
    }
}
