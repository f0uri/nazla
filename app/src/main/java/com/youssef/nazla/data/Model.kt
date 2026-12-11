package com.youssef.nazla.data

/** A pair of strings: Moroccan Arabic first, English second. */
data class Tx(val ar: String, val en: String) {
    fun get(english: Boolean): String = if (english) en else ar
}

/** Everything Nazla knows about one installed app, read from PackageManager only. */
data class AppFacts(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isDebuggable: Boolean,
    val installerPackage: String?,
    val installSourceLabel: String,
    val firstInstall: Long,
    val lastUpdate: Long,
    val targetSdk: Int,
    val versionName: String?,
    val versionCode: Long,
    val permissions: Set<String>,
    val signatureSha256: String?,
    val enabled: Boolean
) {
    val hasInternet: Boolean get() = permissions.contains(INTERNET)
    val isSideloaded: Boolean
        get() = installerPackage == null ||
            installerPackage == "null" ||
            installerPackage == "com.android.packageinstaller" ||
            installerPackage == "com.google.android.packageinstaller"

    companion object {
        const val INTERNET = "android.permission.INTERNET"
    }
}

/** Permission groups, in the order they appear on the detail screen. */
enum class PermGroup { CAMERA_MIC, LOCATION, CONTACTS, MESSAGES_CALLS, FILES_MEDIA, CALENDAR, BODY_MOTION, OVERLAY, INSTALL_APPS, INTERNET, NOTIFICATIONS }

enum class RiskLevel { FINE, WATCH, HIGH }

/** One plain-language reason, always backed by a declared permission or a package fact. */
data class Reason(val text: Tx)

data class RiskRead(val level: RiskLevel, val reasons: List<Reason>)
