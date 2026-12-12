package com.youssef.nazla.ui

import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View

/**
 * The tap click and the haptic tick, in one place, on every press.
 *
 * Both go through the platform calls, so the phone's own settings still decide:
 * the click stays silent when touch sounds are off, the tick does nothing when
 * haptics are off. The two in-app switches only narrow it further.
 */
object Feedback {
    @Volatile
    var sound: Boolean = true

    @Volatile
    var haptics: Boolean = true

    fun tap(view: View) {
        if (sound && systemSoundOn(view)) view.playSoundEffect(SoundEffectConstants.CLICK)
        if (haptics && systemHapticsOn(view)) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun systemSoundOn(view: View): Boolean = runCatching {
        Settings.System.getInt(view.context.contentResolver, Settings.System.SOUND_EFFECTS_ENABLED, 1) == 1
    }.getOrDefault(true)

    private fun systemHapticsOn(view: View): Boolean = runCatching {
        Settings.System.getInt(view.context.contentResolver, "haptic_feedback_enabled", 1) == 1
    }.getOrDefault(true)
}
