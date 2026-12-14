plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "io.github.realtannervoltage.shared"
        compileSdk = 36
        minSdk = 24
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            val composeVersion = libs.versions.compose.get()
            val material3Version = libs.versions.material3.get()
            // api so that the Android and desktop apps can build their own
            // Compose screens on top of the shared UI module.
            api("org.jetbrains.compose.runtime:runtime:$composeVersion")
            api("org.jetbrains.compose.foundation:foundation:$composeVersion")
            api("org.jetbrains.compose.material3:material3:$material3Version")
            api("org.jetbrains.compose.ui:ui:$composeVersion")
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }
    }
}
