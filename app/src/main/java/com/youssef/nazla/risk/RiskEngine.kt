package com.youssef.nazla.risk

import com.youssef.nazla.data.AppFacts
import com.youssef.nazla.data.PermGroup
import com.youssef.nazla.data.Reason
import com.youssef.nazla.data.RiskLevel
import com.youssef.nazla.data.RiskRead
import com.youssef.nazla.data.Tx

/**
 * Three levels, no score. Every reason is one fact the system reports:
 * a declared permission, the install source, targetSdk, the update date,
 * or the debuggable flag. Nothing is inferred from behaviour, because
 * Nazla cannot observe behaviour.
 */
object RiskEngine {

    private const val EIGHTEEN_MONTHS_MS = 18L * 30L * 24L * 60L * 60L * 1000L

    fun evaluate(f: AppFacts, now: Long = System.currentTimeMillis()): RiskRead {
        val groups = PermissionCopy.groupsOf(f.permissions)
        val cameraMic = groups.contains(PermGroup.CAMERA_MIC)
        val location = groups.contains(PermGroup.LOCATION)
        val contacts = groups.contains(PermGroup.CONTACTS)
        val messages = groups.contains(PermGroup.MESSAGES_CALLS)
        val files = groups.contains(PermGroup.FILES_MEDIA)
        val backgroundLocation = f.permissions.contains("android.permission.ACCESS_BACKGROUND_LOCATION")
        val manageStorage = f.permissions.contains("android.permission.MANAGE_EXTERNAL_STORAGE")
        val installApps = f.permissions.contains("android.permission.REQUEST_INSTALL_PACKAGES")
        val sensitiveGroups = groups.filter { it != PermGroup.NOTIFICATIONS && it != PermGroup.INTERNET }

        val high = mutableListOf<Reason>()
        val watch = mutableListOf<Reason>()

        // ---- high
        if (cameraMic && (contacts || location)) {
            high += Reason(
                Tx(
                    "كيصور وكيسمع، وكيوصل حتى لجهات الاتصال ولا الموقع.",
                    "Camera and microphone together with contacts or location."
                )
            )
        }
        if (backgroundLocation && (cameraMic || contacts)) {
            high += Reason(
                Tx(
                    "كيطلب الموقع حتى فاش التطبيق مسدود، ومعاه الكاميرا ولا جهات الاتصال.",
                    "Background location combined with camera or contacts."
                )
            )
        }
        if (f.isDebuggable) {
            high += Reason(
                Tx("التطبيق قابل للتصحيح (debuggable)، يعني أي واحد عندو التليفون يقدر يدخل ليه.", "The app is debuggable, so anyone with the phone can attach to it.")
            )
        }
        if (messages && f.hasInternet) {
            high += Reason(
                Tx("كيقرا الرسائل ولا المكالمات، وكيقدر يصيفطهم للإنترنت.", "Reads messages or call log and can send them over the internet.")
            )
        }
        if (manageStorage) {
            high += Reason(
                Tx("كيطلب الوصول لكل الملفات، ماشي غير الصور.", "Asks for access to every file, not only photos.")
            )
        }
        if (f.isSideloaded && f.hasInternet && sensitiveGroups.isNotEmpty()) {
            high += Reason(
                Tx("جا من برا المتجر، وكيطلب الإنترنت وأذونات حساسة.", "Installed from outside a store, with internet and sensitive permissions.")
            )
        }
        if (installApps && f.hasInternet && f.isSideloaded) {
            high += Reason(
                Tx("جا من برا المتجر، وكيطلب يتنصب تطبيقات أخرى.", "Sideloaded, and asks to install other apps.")
            )
        }

        if (high.isNotEmpty()) return RiskRead(RiskLevel.HIGH, high)

        // ---- watch
        if (sensitiveGroups.isNotEmpty() && f.hasInternet) {
            watch += Reason(
                Tx("كيطلب أذونات حساسة، وكيقدر يصيفط البيانات للإنترنت.", "Asks for sensitive permissions and can send data over the internet.")
            )
        }
        if (backgroundLocation) {
            watch += Reason(Tx("كيطلب الموقع حتى فاش التطبيق مسدود.", "Asks for location even when the app is closed."))
        }
        if (messages) {
            watch += Reason(Tx("كيطلب قراية الرسائل ولا سجل المكالمات.", "Asks to read messages or the call log."))
        }
        if (files && !manageStorage) {
            watch += Reason(Tx("كيطلب قراية الصور ولا الملفات.", "Asks to read your photos or files."))
        }
        if (f.targetSdk < 31) {
            watch += Reason(
                Tx(
                    "مبني على نسخة أندرويد قديمة (targetSdk ${f.targetSdk})، يعني ما كيتبعش قواعد الخصوصية الجديدة.",
                    "Built for an old Android version (targetSdk ${f.targetSdk}), so the newer privacy rules do not apply to it."
                )
            )
        }
        if (now - f.lastUpdate > EIGHTEEN_MONTHS_MS) {
            watch += Reason(Tx("آخر تحديث ليه أكثر من 18 شهر.", "Last updated more than 18 months ago."))
        }
        if (f.isSideloaded) {
            watch += Reason(Tx("جا من برا المتجر (APK مباشر).", "Installed from outside a store (direct APK)."))
        }

        if (watch.isNotEmpty()) return RiskRead(RiskLevel.WATCH, watch)

        return RiskRead(
            RiskLevel.FINE,
            listOf(Reason(Tx("ما كيطلبش أذونات حساسة، ولا كيجي من برا المتجر.", "No sensitive permissions, and it comes from a store.")))
        )
    }
}
