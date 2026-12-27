import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keys = Properties().apply { rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }

android {
    namespace = "org.trailcompanion.at"
    compileSdk = 35
    defaultConfig {
        applicationId = "org.trailcompanion.at"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
        // the offline map has its own release tag, so app updates never need to re-upload it
        buildConfigField("String", "MAP_URL", "\"https://github.com/TheRealCongo/AT-Trail-Companion/releases/download/map-1/at.pmtiles\"")
        buildConfigField("String", "REPORT_URL", "\"https://at-companion-post.anvilco.workers.dev\"")
        manifestPlaceholders["cleartext"] = "false"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }
    signingConfigs {
        create("release") {
            if (keys.getProperty("storeFile") != null) {
                storeFile = rootProject.file(keys.getProperty("storeFile"))
                storePassword = keys.getProperty("storePassword")
                keyAlias = keys.getProperty("keyAlias")
                keyPassword = keys.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        debug {
            // test builds fetch the map from a server on the development PC (10.0.2.2 is the emulator's name for it)
            buildConfigField("String", "MAP_URL", "\"http://10.0.2.2:8765/at.pmtiles\"")
            buildConfigField("String", "REPORT_URL", "\"http://10.0.2.2:8765/report\"")
            manifestPlaceholders["cleartext"] = "true"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    androidResources { noCompress += listOf("pbf") }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("org.maplibre.gl:android-sdk:11.13.5")
}
