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

    val releaseStoreFile = System.getenv("ANDROID_KEYSTORE_FILE")?.let { file(it) }

    signingConfigs {
        if (releaseStoreFile != null && releaseStoreFile.exists()) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = "opentogether"
                keyPassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            }
        }
    }

    packaging {
        // Netty ships META-INF/INDEX.LIST in every jar, and eight copies of
        // one file is seven too many for AGP. Keep one, drop the rest.
        resources.excludes.add("META-INF/INDEX.LIST")
        resources.excludes.add("META-INF/io.netty.versions.properties")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val config = signingConfigs.findByName("release")
            signingConfig = config ?: signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation(project(":broadcaster"))
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.material.icons)
    implementation(libs.kotlinx.coroutines.android)
}
