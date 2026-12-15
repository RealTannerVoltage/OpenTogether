package io.github.realtannervoltage.desktop

import io.github.realtannervoltage.shared.node.NodeEngine
import io.github.realtannervoltage.shared.ui.isOfficialFingerprint
import java.io.File
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.jar.JarFile

/**
 * Desktop builds are only "official" when the jar this class actually runs
 * from is signed with the project's release key. Unsigned jars (gradle run,
 * self-built tarballs) fail the check and that's the point.
 */
fun isOfficialDesktopBuild(): Boolean = isOfficialFingerprint(desktopSigningFingerprint())

private fun desktopSigningFingerprint(): String? {
    val jarFile = codeSourceJar() ?: return null
    return try {
        JarFile(jarFile, true).use { jar ->
            val entryName = NodeEngine::class.java.name.replace('.', '/') + ".class"
            val entry = jar.getJarEntry(entryName) ?: return null
            // reading the whole entry is what makes the JarFile verify it;
            // codeSigners stays null until that has happened
            jar.getInputStream(entry).use { stream ->
                val buffer = ByteArray(8192)
                while (stream.read(buffer) != -1) {
                    // gulp
                }
            }
            val certs = entry.codeSigners
                ?.flatMap { it.signerCertPath.certificates }
                ?.filterIsInstance<X509Certificate>()
                ?: return null
            val cert = certs.firstOrNull() ?: return null
            MessageDigest.getInstance("SHA-256")
                .digest(cert.encoded)
                .joinToString("") { "%02X".format(it) }
        }
    } catch (t: Throwable) {
        null
    }
}

private fun codeSourceJar(): File? {
    val location = NodeEngine::class.java.protectionDomain.codeSource?.location ?: return null
    val file = try {
        File(location.toURI())
    } catch (t: Throwable) {
        return null
    }
    return if (file.isFile) file else null
}
