package com.youssef.nazla.update

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * The update is ours only if it carries the certificate this install was signed with.
 *
 * GitHub serves the release asset, and the app trusts the tag it reads there. That trust is
 * worth one check the phone can make by itself: the signature. An APK signed by another key
 * can never replace this one (Android refuses it), but the app should say so before it hands
 * the file to the installer, not leave him with a system error.
 */
object ApkSignature {

    /** SHA-256 of the release certificate, lowercase hex: the key every Nazla APK carries. */
    const val RELEASE_CERT_SHA256 =
        "4f04a66d61d0aa1c6fdf955b011b17340117d857ad4e334bba4e4d37dc01aea0"

    /** SHA-256 of the certificate that signed the APK at [path], or null when it cannot be read. */
    fun certificateSha256(context: Context, path: File): String? = runCatching {
        if (!path.exists() || path.length() <= 0L) return null
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                path.absolutePath,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(path.absolutePath, flags)
        } ?: return null
        @Suppress("DEPRECATION")
        val signatures: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.signingInfo?.apkContentsSigners
        } else {
            archive.signatures
        }
        val certificate = signatures?.firstOrNull()?.toByteArray() ?: return null
        MessageDigest.getInstance("SHA-256").digest(certificate)
            .joinToString("") { byte -> "%02x".format(byte) }
    }.getOrNull()

    /** True when the file is signed by [RELEASE_CERT_SHA256]. A file that cannot be read is not. */
    fun isOurs(context: Context, path: File): Boolean =
        certificateSha256(context, path)?.equals(RELEASE_CERT_SHA256, ignoreCase = true) == true
}
