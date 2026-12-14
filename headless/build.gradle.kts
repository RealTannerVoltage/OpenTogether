// Headless test harness: exercises the vendored broadcaster core on the JVM
// with DonutSMP as the live guinea pig. No UI, no sign-in, no drama.

plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(project(":broadcaster"))
    testImplementation(libs.junit)
}

tasks.withType<Test>().configureEach {
    testLogging {
        events("passed", "skipped", "failed")
    }
}
