package com.youssef.nazla.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Reads what PackageManager really exposes: declared permissions, install source,
 * targetSdk, install and update dates, the debuggable flag and the signing
 * certificate. It never claims to see traffic, trackers or live behaviour.
 */
class PackageRepository(private val context: Context) {

    private val iconCache = LruCache<String, ImageBitmap>(220)

    suspend fun scan(includeSystem: Boolean): List<AppFacts> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
        val packages = try {
            pm.getInstalledPackages(flags)
        } catch (e: Exception) {
            emptyList()
        }
        packages.mapNotNull { info ->
            val app = info.applicationInfo ?: return@mapNotNull null
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem && !includeSystem) return@mapNotNull null
            val installer = installerOf(pm, info.packageName)
            AppFacts(
                packageName = info.packageName,
                label = runCatching { pm.getApplicationLabel(app).toString() }
                    .getOrDefault(info.packageName),
                isSystem = isSystem,
                isDebuggable = (app.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
                installerPackage = installer,
                installSourceLabel = sourceLabel(pm, installer),
                firstInstall = info.firstInstallTime,
                lastUpdate = info.lastUpdateTime,
                targetSdk = app.targetSdkVersion,
                versionName = info.versionName,
                versionCode = versionCodeOf(info),
                permissions = info.requestedPermissions?.toSet() ?: emptySet(),
                signatureSha256 = signatureOf(info),
                enabled = app.enabled
            )
        }.sortedBy { it.label.lowercase() }
    }

    suspend fun icon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(packageName)?.let { return@withContext it }
        val bitmap = runCatching {
            val pm = context.packageManager
            val drawable = pm.getApplicationIcon(packageName)
            drawable.toBitmap(width = 96, height = 96).asImageBitmap()
        }.getOrNull()
        if (bitmap != null) iconCache.put(packageName, bitmap)
        bitmap
    }

    /** "" means: installed from outside a store (a direct APK). */
    fun sourceLabel(pm: PackageManager, installer: String?): String {
        if (installer == null || installer == "null") return ""
        if (installer == "com.android.vending") return "Google Play"
        if (installer == "com.google.android.packageinstaller" ||
            installer == "com.android.packageinstaller"
        ) return ""
        return runCatching {
            val ai = pm.getApplicationInfo(installer, 0)
            pm.getApplicationLabel(ai).toString()
        }.getOrDefault(installer)
    }

    private fun installerOf(pm: PackageManager, packageName: String): String? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.getInstallSourceInfo(packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(packageName)
        }
    }.getOrNull()

    private fun versionCodeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    private fun signatureOf(info: PackageInfo): String? = runCatching {
        val signers: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }
        val bytes = signers?.firstOrNull()?.toByteArray() ?: return@runCatching null
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString(":") { "%02X".format(it) }
    }.getOrNull()
}
