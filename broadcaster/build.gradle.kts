// Vendored from https://github.com/MCXboxBroadcast/Broadcaster (GPL-3.0), core module.
// Adapted for OpenTogether: static BuildData and a file-based player-history fallback.

plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    api(libs.gson)
    api(libs.java.websocket)
    api(libs.minecraftauth)
    api(libs.protocol.codec)

    api(libs.nethernet.transport) {
        // Only used for server signing keys, which we don't need
        exclude(group = "org.bouncycastle")
    }

    // sqlite-jdbc only ships desktop natives; the vendored storage code falls
    // back to a file-based store when it can't load. Keep it off the Android
    // runtime classpath.
    compileOnly(libs.sqlite)

    annotationProcessor(libs.configurate.`interface`.ap)
    api(libs.configurate.`interface`)
    implementation(libs.configurate.yaml)
}
