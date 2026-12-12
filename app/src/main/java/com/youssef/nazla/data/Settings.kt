package com.youssef.nazla.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Tiny SharedPreferences wrapper. No DataStore, no extra dependency. */
class Settings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("nazla", Context.MODE_PRIVATE)

    // Shared, not per instance: the activity and the view model each build a Settings,
    // and a change made through one has to be visible to the other straight away.
    private val _theme = shared.theme
    val theme: StateFlow<Int> = _theme

    private val _english = shared.english
    val english: StateFlow<Boolean> = _english

    private val _sound = shared.sound
    val sound: StateFlow<Boolean> = _sound

    private val _haptics = shared.haptics
    val haptics: StateFlow<Boolean> = _haptics

    init {
        shared.load(prefs)
    }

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

    /** The spec's single "sound and haptics" switch drives both. */
    fun setFeedback(value: Boolean) {
        setSound(value)
        setHaptics(value)
    }

    private val _wifiOnly = shared.wifiOnly
    val wifiOnly: StateFlow<Boolean> = _wifiOnly

    fun setWifiOnly(value: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ONLY, value).apply()
        _wifiOnly.value = value
    }

    private val _loop = shared.loop
    val loop: StateFlow<Boolean> = _loop

    fun setLoop(value: Boolean) {
        prefs.edit().putBoolean(KEY_LOOP, value).apply()
        _loop.value = value
    }

    private val _textStep = shared.textStep
    val textStep: StateFlow<Int> = _textStep

    fun setTextStep(value: Int) {
        prefs.edit().putInt(KEY_TEXT_STEP, value).apply()
        _textStep.value = value
    }

    private val _quality = shared.quality
    val quality: StateFlow<String> = _quality

    fun setQuality(value: String) {
        prefs.edit().putString(KEY_QUALITY, value).apply()
        _quality.value = value
    }

    fun languageTag(): String = prefs.getString(KEY_LANG, "ar") ?: "ar"

    private class Shared {
        val theme = MutableStateFlow(THEME_SYSTEM)
        val english = MutableStateFlow(false)
        val sound = MutableStateFlow(true)
        val haptics = MutableStateFlow(true)
        val wifiOnly = MutableStateFlow(false)
        val quality = MutableStateFlow("best")
        val textStep = MutableStateFlow(DEFAULT_TEXT_STEP)
        val loop = MutableStateFlow(false)
        var loaded = false

        fun load(prefs: android.content.SharedPreferences) {
            if (loaded) return
            theme.value = prefs.getInt(KEY_THEME, THEME_SYSTEM)
            english.value = prefs.getString(KEY_LANG, "ar") == "en"
            sound.value = prefs.getBoolean(KEY_SOUND, true)
            haptics.value = prefs.getBoolean(KEY_HAPTICS, true)
            wifiOnly.value = prefs.getBoolean(KEY_WIFI_ONLY, false)
            quality.value = prefs.getString(KEY_QUALITY, "best") ?: "best"
            textStep.value = prefs.getInt(KEY_TEXT_STEP, DEFAULT_TEXT_STEP)
            loop.value = prefs.getBoolean(KEY_LOOP, false)
            loaded = true
        }
    }

    companion object {
        private val shared = Shared()
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
        private const val KEY_THEME = "theme"
        private const val KEY_LANG = "lang"
        private const val KEY_SOUND = "sound"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_WIFI_ONLY = "wifi_only"
        private const val KEY_QUALITY = "quality"
        private const val KEY_TEXT_STEP = "text_step_v2"
        private const val KEY_LOOP = "loop"
        const val DEFAULT_TEXT_STEP = 3
    }
}
