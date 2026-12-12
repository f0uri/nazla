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

    private val _sound = MutableStateFlow(prefs.getBoolean(KEY_SOUND, true))
    val sound: StateFlow<Boolean> = _sound

    private val _haptics = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS, true))
    val haptics: StateFlow<Boolean> = _haptics

    fun setTheme(value: Int) {
        prefs.edit().putInt(KEY_THEME, value).apply()
        _theme.value = value
    }

    fun setEnglish(value: Boolean) {
        prefs.edit().putString(KEY_LANG, if (value) "en" else "ar").apply()
        _english.value = value
    }

    fun setSound(value: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, value).apply()
        _sound.value = value
    }

    fun setHaptics(value: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, value).apply()
        _haptics.value = value
    }

    fun languageTag(): String = prefs.getString(KEY_LANG, "ar") ?: "ar"

    companion object {
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
        private const val KEY_THEME = "theme"
        private const val KEY_LANG = "lang"
        private const val KEY_SOUND = "sound"
        private const val KEY_HAPTICS = "haptics"
    }
}
