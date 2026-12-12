package com.youssef.nazla.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** The download list, stored as JSON in SharedPreferences. */
class HistoryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("nazla_history", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(read())
    val items: StateFlow<List<DownloadItem>> = _items

    fun add(item: DownloadItem) {
        val next = listOf(item) + _items.value
        _items.value = next
        write(next)
    }

    fun remove(uri: String) {
        val next = _items.value.filterNot { it.uri == uri }
        _items.value = next
        write(next)
    }

    fun clear() {
        _items.value = emptyList()
        write(emptyList())
    }

    private fun read(): List<DownloadItem> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                DownloadItem(
                    code = obj.optString("code"),
                    title = obj.optString("title"),
                    author = obj.optString("author"),
                    path = obj.optString("path"),
                    uri = obj.optString("uri"),
                    sizeBytes = obj.optLong("size"),
                    savedAt = obj.optLong("savedAt"),
                    thumbnail = obj.optString("thumb"),
                    quality = obj.optString("quality"),
                    sourceUrl = obj.optString("source")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun write(items: List<DownloadItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("code", item.code)
                    put("title", item.title)
                    put("author", item.author)
                    put("path", item.path)
                    put("uri", item.uri)
                    put("size", item.sizeBytes)
                    put("savedAt", item.savedAt)
                    put("thumb", item.thumbnail)
                    put("quality", item.quality)
                    put("source", item.sourceUrl)
                }
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "items"
    }
}
