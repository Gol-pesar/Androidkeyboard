package com.example.ime

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.model.KeyAction
import com.example.domain.model.KeyboardSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KeyboardFeedbackManager(context: Context) {

    private val feedbackScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val hasVibrator: Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)

    fun performKeyFeedback(settings: KeyboardSettings, action: KeyAction) {
        if (!settings.hapticEnabled && !settings.soundEnabled) return
        val doHaptic = settings.hapticEnabled && hasVibrator
        val duration = settings.hapticDurationMs.toLong()
        val doSound = settings.soundEnabled

        // Run off Main Thread so Huawei/OEM Vibrator or AudioManager Binder IPC never stutters typing
        feedbackScope.launch {
            if (doHaptic) vibrate(duration)
            if (doSound) playSound(action)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(durationMs: Long) {
        val vib = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs.coerceIn(5L, 60L),
                        VibrationEffect.DEFAULT_AMPLITUDE
                    )
                )
            } else {
                vib.vibrate(durationMs.coerceIn(5L, 60L))
            }
        }
    }

    private fun playSound(action: KeyAction) {
        val am = audioManager ?: return
        val effect = when (action) {
            KeyAction.Backspace -> AudioManager.FX_KEYPRESS_DELETE
            KeyAction.Space -> AudioManager.FX_KEYPRESS_SPACEBAR
            KeyAction.Enter -> AudioManager.FX_KEYPRESS_RETURN
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        runCatching { am.playSoundEffect(effect, 0.35f) }
    }
}
