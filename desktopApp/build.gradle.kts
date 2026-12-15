import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.nio.file.Files
import java.security.MessageDigest

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

val desktopPackageVersion = "1.0.0"
val desktopPackageRelease = "1"

dependencies {
    implementation(project(":shared"))
    // currentOs pulls in the skiko native for whatever machine is building,
    // plain desktop-jvm does not.
    implementation(compose.desktop.currentOs)
    // used to whisper _NET_WM_MOVERESIZE at the window manager so fluxbox
    // stops pretending our title bar is decoration
    implementation("net.java.dev.jna:jna-platform:5.15.0")
}

compose.desktop {
    application {
        mainClass = "io.github.realtannervoltage.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.AppImage)
            packageName = "OpenTogether"
            packageVersion = desktopPackageVersion
            description = "OpenTogether desktop broadcaster"
            vendor = "OpenTogether"
        }
    }
}

val isLinux = System.getProperty("os.name").lowercase().contains("linux")
if (isLinux) {
    val appImage = layout.buildDirectory.dir("compose/binaries/main/app/OpenTogether")
    val distDir = layout.buildDirectory.dir("compose/binaries/main")

    val packageTarGz = tasks.register<Tar>("packageTarGz") {
        group = "distribution"
        description = "Bundles the desktop app image into a portable .tar.gz"
        dependsOn(tasks.named("packageAppImage"))
        destinationDirectory.set(distDir.map { it.dir("targz") })
        archiveFileName.set("opentogether-$desktopPackageVersion-linux-x64.tar.gz")
        compression = Compression.GZIP
        from(appImage) { into("opentogether-$desktopPackageVersion") }
    }

    val packagePacman = tasks.register("packagePacman") {
        group = "distribution"
        description = "Builds an Arch Linux .pkg.tar.zst from the desktop app image"
        dependsOn(tasks.named("packageAppImage"))
        inputs.dir(appImage)
        val iconSource = rootProject.file("assets/icon.png")
        inputs.file(iconSource)
        val stagingDir = layout.buildDirectory.dir("tmp/packagePacman/staging").get().asFile
        val pkgFile = distDir.map {
            it.file("pacman/opentogether-$desktopPackageVersion-$desktopPackageRelease-x86_64.pkg.tar.zst")
        }
        outputs.file(pkgFile)
        val pkgVersion = desktopPackageVersion
        val pkgRelease = desktopPackageRelease

        doLast {
            val staging = stagingDir
            staging.deleteRecursively()
            staging.mkdirs()

            appImage.get().asFile.copyRecursively(File(staging, "opt/opentogether"))
            // copyRecursively does not preserve executable bits
            File(staging, "opt/opentogether/bin/OpenTogether").setExecutable(true, false)

            val launcher = File(staging, "usr/bin/opentogether")
            launcher.parentFile.mkdirs()
            launcher.writeText("#!/bin/sh\nexec /opt/opentogether/bin/OpenTogether \"\$@\"\n")
            launcher.setExecutable(true, false)

            File(staging, "usr/share/applications/opentogether.desktop").apply {
                parentFile.mkdirs()
                writeText(
                    """
                    [Desktop Entry]
                    Type=Application
                    Name=OpenTogether
                    Comment=Broadcast a Minecraft Bedrock server to your Xbox friends list
                    Exec=/usr/bin/opentogether
                    Icon=opentogether
                    Terminal=false
                    Categories=Network;Game;
                    """ .trimIndent() + "\n"
                )
            }

            val icon = File(staging, "usr/share/icons/hicolor/1024x1024/apps/opentogether.png")
            icon.parentFile.mkdirs()
            iconSource.copyTo(icon, overwrite = true)

            val installedSize = staging.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
            val builddate = System.currentTimeMillis() / 1000

            File(staging, ".PKGINFO").writeText(
                """
                pkgname = opentogether
                pkgver = $pkgVersion-$pkgRelease
                pkgdesc = Compose Desktop app that runs the MCXboxBroadcast broadcaster node
                url = https://github.com/RealTannerVoltage/OpenTogether
                builddate = $builddate
                packager = OpenTogether dev build <https://github.com/RealTannerVoltage/OpenTogether>
                size = $installedSize
                arch = x86_64
                license = GPL-3.0
                depend = gtk3
                depend = libxtst
                depend = fontconfig
                xdata = pkgtype=pkg
                """.trimIndent() + "\n"
            )

            val digest = MessageDigest.getInstance("SHA-256")
            fun sha256(file: File): String =
                digest.digest(file.readBytes()).joinToString("") { "%02x".format(it) }

            fun mtime(file: File): String {
                val millis = Files.getLastModifiedTime(file.toPath()).toMillis()
                return "${millis / 1000}.${(millis % 1000) * 1_000_000}"
            }

            val mtree = StringBuilder("#mtree\n/set type=file uid=0 gid=0 mode=644\n")
            staging.walkTopDown()
                .sortedBy { it.relativeTo(staging).path }
                .forEach { file ->
                    val rel = file.relativeTo(staging).path
                    if (rel.isEmpty()) return@forEach
                    if (file.isDirectory) {
                        mtree.append("$rel/ type=dir time=${mtime(file)}\n")
                    } else {
                        val mode = if (file.canExecute()) 755 else 644
                        mtree.append("$rel time=${mtime(file)} size=${file.length()} mode=$mode sha256digest=${sha256(file)}\n")
                    }
                }
            File(staging, ".MTREE").writeText(mtree.toString())

            val outFile = pkgFile.get().asFile
            outFile.parentFile.mkdirs()
            val process = ProcessBuilder(
                "tar", "--zstd", "-cf", outFile.absolutePath, ".PKGINFO", ".MTREE", "opt", "usr"
            ).directory(staging).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            val code = process.waitFor()
            if (code != 0) {
                throw GradleException("tar --zstd failed ($code): $output")
            }
        }
    }

    tasks.configureEach {
        if (name == "packageDistributionForCurrentOS") {
            dependsOn(packageTarGz, packagePacman)
        }
    }
}
