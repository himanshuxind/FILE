import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.gushu.nativeapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gushu.nativeapp"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}


// Package the exact Instrument typefaces used by the Gushux web design system.
// Downloaded at build time so the installed APK renders the fonts offline.
tasks.register("downloadGushuxFonts") {
    val fontDir = layout.projectDirectory.dir("src/main/res/font").asFile
    val licenseDir = layout.projectDirectory.dir("src/main/assets/font-licenses").asFile
    outputs.files(
        file("$fontDir/instrument_sans.ttf"),
        file("$fontDir/instrument_serif.ttf"),
        file("$licenseDir/OFL-Instrument-Sans.txt"),
        file("$licenseDir/OFL-Instrument-Serif.txt")
    )
    doLast {
        fontDir.mkdirs()
        licenseDir.mkdirs()
        val downloads = mapOf(
            File(fontDir, "instrument_sans.ttf") to "https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/InstrumentSans%5Bwdth%2Cwght%5D.ttf",
            File(fontDir, "instrument_serif.ttf") to "https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentserif/InstrumentSerif-Regular.ttf",
            File(licenseDir, "OFL-Instrument-Sans.txt") to "https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/OFL.txt",
            File(licenseDir, "OFL-Instrument-Serif.txt") to "https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentserif/OFL.txt"
        )
        downloads.forEach { (destination, source) ->
            if (!destination.exists() || destination.length() == 0L) {
                val connection = URL(source).openConnection()
                connection.setRequestProperty("User-Agent", "Gushux-Android-Build")
                connection.getInputStream().use { input ->
                    destination.outputStream().use { output -> input.copyTo(output) }
                }
            }
            check(destination.exists() && destination.length() > 1000L) {
                "Required Gushux font asset is missing or incomplete: ${destination.name}"
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn("downloadGushuxFonts")
}
