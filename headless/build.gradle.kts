plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

application {
    mainClass = "io.github.realtannervoltage.headless.MainKt"
}

tasks.test {
    useJUnit()
}
