package com.youssef.nazla.ui

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View

/**
 * One place for the tap click and the haptic tick.
 *
 * Both go through the platform's own calls, so the system settings decide:
 * playSoundEffect(CLICK) stays silent when the phone's touch sounds are off,
 * and performHapticFeedback(KEYBOARD_TAP) does nothing when haptics are off.
 * Nothing is forced on. The in-app switch only narrows it further.
 */
object Feedback {
    @Volatile
    var enabled: Boolean = true

    fun tap(view: View) {
        if (!enabled) return
        view.playSoundEffect(SoundEffectConstants.CLICK)
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
}
