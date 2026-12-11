package com.youssef.nazla.risk

import com.youssef.nazla.data.AppFacts
import com.youssef.nazla.data.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskEngineTest {

    private fun app(
        permissions: Set<String> = emptySet(),
        installer: String? = "com.android.vending",
        targetSdk: Int = 35,
        lastUpdate: Long = System.currentTimeMillis(),
        debuggable: Boolean = false
    ) = AppFacts(
        packageName = "com.example.app",
        label = "Example",
        isSystem = false,
        isDebuggable = debuggable,
        installerPackage = installer,
        installSourceLabel = if (installer == null) "" else "Google Play",
        firstInstall = lastUpdate,
        lastUpdate = lastUpdate,
        targetSdk = targetSdk,
        versionName = "1.0",
        versionCode = 1L,
        permissions = permissions,
        signatureSha256 = null,
        enabled = true
    )

    private val twoYearsAgo = System.currentTimeMillis() - 730L * 24L * 60L * 60L * 1000L

    @Test
    fun plainAppIsFine() {
        val read = RiskEngine.evaluate(app(permissions = setOf("android.permission.VIBRATE")))
        assertEquals(RiskLevel.FINE, read.level)
        assertTrue(read.reasons.isNotEmpty())
    }

    @Test
    fun cameraMicrophoneAndContactsIsHigh() {
        val read = RiskEngine.evaluate(
            app(
                permissions = setOf(
                    "android.permission.CAMERA",
                    "android.permission.RECORD_AUDIO",
                    "android.permission.READ_CONTACTS",
                    "android.permission.INTERNET"
                )
            )
        )
        assertEquals(RiskLevel.HIGH, read.level)
    }

    @Test
    fun cameraWithInternetIsWatch() {
        val read = RiskEngine.evaluate(
            app(permissions = setOf("android.permission.CAMERA", "android.permission.INTERNET"))
        )
        assertEquals(RiskLevel.WATCH, read.level)
    }

    @Test
    fun backgroundLocationAloneIsWatch() {
        val read = RiskEngine.evaluate(
            app(permissions = setOf("android.permission.ACCESS_BACKGROUND_LOCATION"))
        )
        assertEquals(RiskLevel.WATCH, read.level)
    }

    @Test
    fun debuggableIsHigh() {
        assertEquals(RiskLevel.HIGH, RiskEngine.evaluate(app(debuggable = true)).level)
    }

    @Test
    fun oldTargetSdkIsWatch() {
        assertEquals(RiskLevel.WATCH, RiskEngine.evaluate(app(targetSdk = 28)).level)
    }

    @Test
    fun oldUpdateIsWatch() {
        assertEquals(RiskLevel.WATCH, RiskEngine.evaluate(app(lastUpdate = twoYearsAgo)).level)
    }

    @Test
    fun sideloadedWithInternetAndSensitiveIsHigh() {
        val read = RiskEngine.evaluate(
            app(
                installer = null,
                permissions = setOf("android.permission.CAMERA", "android.permission.INTERNET")
            )
        )
        assertEquals(RiskLevel.HIGH, read.level)
    }

    @Test
    fun manageExternalStorageIsHigh() {
        assertEquals(
            RiskLevel.HIGH,
            RiskEngine.evaluate(app(permissions = setOf("android.permission.MANAGE_EXTERNAL_STORAGE"))).level
        )
    }

    @Test
    fun smsWithInternetIsHigh() {
        assertEquals(
            RiskLevel.HIGH,
            RiskEngine.evaluate(
                app(permissions = setOf("android.permission.READ_SMS", "android.permission.INTERNET"))
            ).level
        )
    }

    @Test
    fun installPackagesFromSideloadIsHigh() {
        assertEquals(
            RiskLevel.HIGH,
            RiskEngine.evaluate(
                app(
                    installer = null,
                    permissions = setOf(
                        "android.permission.REQUEST_INSTALL_PACKAGES",
                        "android.permission.INTERNET"
                    )
                )
            ).level
        )
    }

    @Test
    fun notificationsOnlyIsFine() {
        assertEquals(
            RiskLevel.FINE,
            RiskEngine.evaluate(
                app(
                    permissions = setOf(
                        "android.permission.POST_NOTIFICATIONS",
                        "android.permission.INTERNET"
                    )
                )
            ).level
        )
    }
}
