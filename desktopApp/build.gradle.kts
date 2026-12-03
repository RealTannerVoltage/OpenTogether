plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

dependencies {
    implementation(project(":shared"))
    implementation("org.jetbrains.compose.desktop:desktop-jvm:${libs.versions.compose.get()}")
}

compose.desktop {
    application {
        mainClass = "io.github.realtannervoltage.desktop.MainKt"
    }
}
