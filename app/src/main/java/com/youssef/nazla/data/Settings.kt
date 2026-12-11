package com.youssef.nazla.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Tiny SharedPreferences wrapper. No DataStore, no extra dependency. */
class Settings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("nazla", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(prefs.getInt(KEY_THEME, THEME_SYSTEM))
    val theme: StateFlow<Int> = _theme

    private val _english = MutableStateFlow(prefs.getString(KEY_LANG, "ar") == "en")
    val english: StateFlow<Boolean> = _english

    private val _hideSystem = MutableStateFlow(prefs.getBoolean(KEY_HIDE_SYSTEM, true))
    val hideSystem: StateFlow<Boolean> = _hideSystem

    private val _autoScan = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SCAN, true))
    val autoScan: StateFlow<Boolean> = _autoScan

    private val _feedback = MutableStateFlow(prefs.getBoolean(KEY_FEEDBACK, true))
    val feedback: StateFlow<Boolean> = _feedback

    fun setTheme(value: Int) {
        prefs.edit().putInt(KEY_THEME, value).apply()
        _theme.value = value
    }

    fun setEnglish(value: Boolean) {
        prefs.edit().putString(KEY_LANG, if (value) "en" else "ar").apply()
        _english.value = value
    }

    fun setHideSystem(value: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_SYSTEM, value).apply()
        _hideSystem.value = value
    }

    fun setAutoScan(value: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SCAN, value).apply()
        _autoScan.value = value
    }

    fun setFeedback(value: Boolean) {
        prefs.edit().putBoolean(KEY_FEEDBACK, value).apply()
        _feedback.value = value
    }

    fun languageTag(): String = prefs.getString(KEY_LANG, "ar") ?: "ar"

    companion object {
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
        private const val KEY_THEME = "theme"
        private const val KEY_LANG = "lang"
        private const val KEY_HIDE_SYSTEM = "hide_system"
        private const val KEY_AUTO_SCAN = "auto_scan"
        private const val KEY_FEEDBACK = "feedback"
    }
}
