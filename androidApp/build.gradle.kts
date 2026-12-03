plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.realtannervoltage.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.realtannervoltage.android"
        minSdk = 24
        targetSdk = 36
        versionCode = rootProject.property("androidVersionCode").toString().toInt()
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
}
