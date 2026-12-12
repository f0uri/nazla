package com.youssef.nazla.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** The labels the design spec adds on top of the first pass. */
data class ExtraStrings(
    val sectionThisWeek: String,
    val sectionOlder: String,
    val storage: String,
    val storageUsed: String,
    val settingsDownload: String,
    val settingsQuality: String,
    val qualityBest: String,
    val quality1080: String,
    val quality720: String,
    val settingsWifiOnly: String,
    val settingsInterface: String,
    val settingsFeedbackRow: String,
    val versionFoot: String,
    val errWifiOnly: String,
    val qualityTitle: String,
    val settingsTextSize: String,
    val playingNow: String
)

private val ArExtra = ExtraStrings(
    sectionThisWeek = "هذا الأسبوع",
    sectionOlder = "أقدم",
    storage = "المساحة المستعملة: %s من %s.",
    storageUsed = "المساحة المستعملة: %s.",
    settingsDownload = "التنزيل",
    settingsQuality = "الجودة",
    qualityBest = "أفضل جودة",
    quality1080 = "1080p",
    quality720 = "720p",
    settingsWifiOnly = "واي فاي فقط",
    settingsInterface = "الواجهة",
    settingsFeedbackRow = "الصوت والاهتزاز",
    versionFoot = "الإصدار %s · تحقق من التحديث يدويًا.",
    errWifiOnly = "التنزيل مضبوط على واي فاي فقط.",
    qualityTitle = "الجودة",
    settingsTextSize = "حجم الخط",
    playingNow = "قيد التشغيل"
)

private val EnExtra = ExtraStrings(
    sectionThisWeek = "This week",
    sectionOlder = "Older",
    storage = "Used: %s of %s.",
    storageUsed = "Used: %s.",
    settingsDownload = "Download",
    settingsQuality = "Quality",
    qualityBest = "Best available",
    quality1080 = "1080p",
    quality720 = "720p",
    settingsWifiOnly = "Wi-Fi only",
    settingsInterface = "Interface",
    settingsFeedbackRow = "Sound and haptics",
    versionFoot = "Version %s · Check for updates manually.",
    errWifiOnly = "Downloads are set to Wi-Fi only.",
    qualityTitle = "Quality",
    settingsTextSize = "Text size",
    playingNow = "Playing"
)

fun extraFor(english: Boolean): ExtraStrings = if (english) EnExtra else ArExtra

val LocalExtra = staticCompositionLocalOf { ArExtra }
