package io.github.realtannervoltage.shared.ui

/**
 * SHA-256 fingerprint of the certificate the official builds are signed
 * with. It was pulled straight out of the release APK's v2 signing block,
 * so anything whose signature matches this came from the project's release
 * keystore. A fingerprint is public info, publishing it leaks nothing.
 */
const val officialCertSha256 = "F7CF8B0EB7C0014836D6B56D72E99D64BCA0F5D38759F8D249FB357AA81AA147"

/**
 * [fingerprint] is the uppercase hex SHA-256 of the app's signing
 * certificate, or null when the platform can't or won't say.
 */
fun isOfficialFingerprint(fingerprint: String?): Boolean =
    fingerprint != null && fingerprint.equals(officialCertSha256, ignoreCase = true)
