package com.youssef.nazla.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data object UpToDate : UpdateState()
    data class Available(val info: UpdateInfo) : UpdateState()
    data class Downloading(val progress: Int) : UpdateState()
    data class Ready(val file: File, val info: UpdateInfo) : UpdateState()
    data class Failed(val reason: String) : UpdateState()
}

/**
 * OTA through GitHub Releases. The tag carries the versionCode (apk-v<N>) and the
 * asset is always the same file name, so the newest release is the only thing
 * that has to be right. Nothing is reported as installed until the installer
 * actually replaces the app.
 */
class UpdateChecker(private val context: Context) {

    /**
     * One system notification per new version, never twice for the same release.
     * Tapping it opens the app on the update screen.
     */
    fun notifyOnce(info: UpdateInfo) {
        val prefs = context.getSharedPreferences("nazla", Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_NOTIFIED, 0L) >= info.versionCode) return
        val manager = context.getSystemService(android.app.NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                CHANNEL,
                "تحديثات نزلة",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
        val open = android.content.Intent(context, com.youssef.nazla.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_update", true)
        }
        val pending = android.app.PendingIntent.getActivity(
            context,
            1,
            open,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val notification = androidx.core.app.NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(com.youssef.nazla.R.mipmap.ic_launcher)
            .setContentTitle("تحديث جديد لنزلة")
            .setContentText("الإصدار ${info.versionName} متوفر الآن")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
        prefs.edit().putLong(KEY_NOTIFIED, info.versionCode).apply()
    }

    private companion object {
        const val CHANNEL = "updates"
        const val NOTIFICATION_ID = 1001
        const val KEY_NOTIFIED = "notified_version"
    }

    private val apiUrl = com.youssef.nazla.BuildConfig.UPDATE_URL

    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "nazla-updater")
        }
        try {
            if (connection.responseCode != 200) {
                throw IllegalStateException("HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "")
            val code = Regex("apk-v(\\d+)").find(tag)?.groupValues?.get(1)?.toLongOrNull()
                ?: throw IllegalStateException("tag: $tag")
            val assets = json.optJSONArray("assets")
            if (assets == null || assets.length() == 0) throw IllegalStateException("no asset")
            val asset = assets.getJSONObject(0)
            val url = asset.optString("browser_download_url", "")
            if (url.isEmpty()) throw IllegalStateException("no url")
            UpdateInfo(
                versionCode = code,
                versionName = json.optString("name", tag),
                downloadUrl = url,
                sizeBytes = asset.optLong("size", 0L)
            )
        } finally {
            connection.disconnect()
        }
    }

    /** The asset downloaded fine but was signed by another key: it is not installed. */
    class BadSignature : Exception("signature")

    suspend fun download(info: UpdateInfo, onProgress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "nazla-${info.versionCode}.apk")
            val connection = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 30000
                setRequestProperty("User-Agent", "nazla-updater")
            }
            try {
                if (connection.responseCode != 200) {
                    throw IllegalStateException("HTTP ${connection.responseCode}")
                }
                val total = connection.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
                connection.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var read: Int
                        var written = 0L
                        while (input.read(buffer).also { read = it } > 0) {
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0) onProgress(((written * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
                if (target.length() <= 0L) throw IllegalStateException("empty file")
                // Signed by the release key, or it goes no further: the file is removed and the
                // screen says why, so he never reaches the system installer with it.
                if (!ApkSignature.isOurs(context, target)) {
                    runCatching { target.delete() }
                    throw BadSignature()
                }
                target
            } finally {
                connection.disconnect()
            }
        }

    fun canInstall(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openInstallPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun install(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
