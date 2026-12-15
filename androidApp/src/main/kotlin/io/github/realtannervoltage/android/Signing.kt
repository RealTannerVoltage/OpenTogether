package io.github.realtannervoltage.android

import android.content.Context
import android.content.pm.PackageManager
import io.github.realtannervoltage.shared.ui.isOfficialFingerprint
import java.security.MessageDigest

/**
 * SHA-256 of this install's signing certificate, uppercase hex, or null if
 * the package manager won't say. GET_SIGNING_CERTIFICATES needs API 28 and
 * the app's minSdk is 28, so no version dance required.
 */
fun appSigningFingerprint(context: Context): String? {
    return try {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES,
        )
        val cert = info.signingInfo?.apkContentsSigners?.firstOrNull() ?: return null
        MessageDigest.getInstance("SHA-256")
            .digest(cert.toByteArray())
            .joinToString("") { "%02X".format(it) }
    } catch (t: Throwable) {
        null
    }
}

fun isOfficialAppBuild(context: Context): Boolean =
    isOfficialFingerprint(appSigningFingerprint(context))
