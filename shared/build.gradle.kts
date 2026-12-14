// The stuff both apps are made of: the broadcaster node engine, the node
// settings, and the Compose screen that drives them. The Android and desktop
// apps are just shells around this.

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
        compileSdk = 37
        minSdk = 28
    }

    jvm()

    sourceSets {
        // The node engine and the shared screen use java.io.File and the
        // vendored broadcaster core, which both JVM targets can eat. So they
        // live in this intermediate source set instead of commonMain.
        val jvmCommon by creating {
            dependsOn(commonMain.get())
        }
        androidMain.get().dependsOn(jvmCommon)
        jvmMain.get().dependsOn(jvmCommon)

        commonMain.dependencies {
            val composeVersion = libs.versions.compose.get()
            val material3Version = libs.versions.material3.get()
            // api so the Android and desktop apps can build on the shared UI.
            api("org.jetbrains.compose.runtime:runtime:$composeVersion")
            api("org.jetbrains.compose.foundation:foundation:$composeVersion")
            api("org.jetbrains.compose.material3:material3:$material3Version")
            api("org.jetbrains.compose.ui:ui:$composeVersion")
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
        }
        jvmCommon.dependencies {
            api(project(":broadcaster"))
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }
        jvmTest.dependencies {
            implementation(libs.junit)
        }
    }
}
