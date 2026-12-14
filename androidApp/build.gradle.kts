plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.realtannervoltage.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.realtannervoltage.android"
        // Android 9+. The vendored MCXboxBroadcast core was adapted to run
        // without java.net.http (Android 14+) via a connection-based fallback.
        minSdk = 28
        targetSdk = 37
        versionCode = rootProject.property("androidVersionCode").toString().toInt()
        versionName = if (rootProject.hasProperty("androidVersionName")) {
            rootProject.property("androidVersionName").toString()
        } else {
            "1.0.0"
        }
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":broadcaster"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
}
