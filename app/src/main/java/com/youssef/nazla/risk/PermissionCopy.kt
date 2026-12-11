package com.youssef.nazla.risk

import com.youssef.nazla.data.PermGroup
import com.youssef.nazla.data.Tx

/**
 * Android permission name -> group + one plain sentence.
 * Every sentence says what the app MAY do ("kiyqder" / "can"), never what it did.
 */
object PermissionCopy {

    private val map: Map<String, PermGroup> = buildMap {
        listOf(
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO"
        ).forEach { put(it, PermGroup.CAMERA_MIC) }

        listOf(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
            "android.permission.ACCESS_MEDIA_LOCATION"
        ).forEach { put(it, PermGroup.LOCATION) }

        listOf(
            "android.permission.READ_CONTACTS",
            "android.permission.WRITE_CONTACTS",
            "android.permission.GET_ACCOUNTS"
        ).forEach { put(it, PermGroup.CONTACTS) }

        listOf(
            "android.permission.READ_SMS",
            "android.permission.SEND_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_CALL_LOG",
            "android.permission.WRITE_CALL_LOG",
            "android.permission.CALL_PHONE",
            "android.permission.READ_PHONE_STATE",
            "android.permission.READ_PHONE_NUMBERS"
        ).forEach { put(it, PermGroup.MESSAGES_CALLS) }

        listOf(
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.READ_MEDIA_AUDIO",
            "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
        ).forEach { put(it, PermGroup.FILES_MEDIA) }

        listOf(
            "android.permission.READ_CALENDAR",
            "android.permission.WRITE_CALENDAR"
        ).forEach { put(it, PermGroup.CALENDAR) }

        listOf(
            "android.permission.BODY_SENSORS",
            "android.permission.BODY_SENSORS_BACKGROUND",
            "android.permission.ACTIVITY_RECOGNITION"
        ).forEach { put(it, PermGroup.BODY_MOTION) }

        listOf(
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.PACKAGE_USAGE_STATS"
        ).forEach { put(it, PermGroup.OVERLAY) }

        put("android.permission.REQUEST_INSTALL_PACKAGES", PermGroup.INSTALL_APPS)

        listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE"
        ).forEach { put(it, PermGroup.INTERNET) }

        put("android.permission.POST_NOTIFICATIONS", PermGroup.NOTIFICATIONS)
    }

    fun groupOf(permission: String): PermGroup? = map[permission]

    fun groupsOf(permissions: Set<String>): List<PermGroup> =
        permissions.mapNotNull { map[it] }.distinct().sortedBy { it.ordinal }

    fun title(group: PermGroup): Tx = when (group) {
        PermGroup.CAMERA_MIC -> Tx("الكاميرا والميكروفون", "Camera and microphone")
        PermGroup.LOCATION -> Tx("الموقع", "Location")
        PermGroup.CONTACTS -> Tx("جهات الاتصال", "Contacts")
        PermGroup.MESSAGES_CALLS -> Tx("الرسائل والمكالمات", "Messages and calls")
        PermGroup.FILES_MEDIA -> Tx("الملفات والصور", "Files and photos")
        PermGroup.CALENDAR -> Tx("الرزنامة", "Calendar")
        PermGroup.BODY_MOTION -> Tx("الجسم والحركة", "Body and motion")
        PermGroup.OVERLAY -> Tx("فوق التطبيقات", "Above other apps")
        PermGroup.INSTALL_APPS -> Tx("تنصيب تطبيقات", "Installing apps")
        PermGroup.INTERNET -> Tx("الإنترنت", "Internet")
        PermGroup.NOTIFICATIONS -> Tx("الإشعارات", "Notifications")
    }

    fun sentence(group: PermGroup): Tx = when (group) {
        PermGroup.CAMERA_MIC -> Tx("يقدر يصور ويسجل الصوت فأي وقت.", "Can open the camera and record audio at any time.")
        PermGroup.LOCATION -> Tx("يعرف فين كاين، وحتى فاش التطبيق مسدود.", "Can know where you are, even in the background.")
        PermGroup.CONTACTS -> Tx("يقرا الأسماء والأرقام اللي عندك.", "Can read the names and numbers you have.")
        PermGroup.MESSAGES_CALLS -> Tx("يقرا الرسائل ولا سجل المكالمات.", "Can read your messages or call log.")
        PermGroup.FILES_MEDIA -> Tx("يقرا الصور والملفات اللي فالتليفون.", "Can read the photos and files on your phone.")
        PermGroup.CALENDAR -> Tx("يقرا ولا يكتب فالرزنامة.", "Can read or write your calendar.")
        PermGroup.BODY_MOTION -> Tx("يعرف واش كتتحرك ولا واش راقد.", "Can tell when you move or sleep.")
        PermGroup.OVERLAY -> Tx("كيطلب يبان فوق تطبيقات أخرى.", "Asks to draw above other apps.")
        PermGroup.INSTALL_APPS -> Tx("كيطلب يتنصب تطبيقات أخرى.", "Asks to install other apps.")
        PermGroup.INTERNET -> Tx("كيصيفط ويجيب بيانات.", "Sends and receives data.")
        PermGroup.NOTIFICATIONS -> Tx("يصيفط إشعارات.", "Can send you notifications.")
    }
}
