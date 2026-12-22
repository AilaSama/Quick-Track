package com.aila.quicktrack.ui.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object DeviceHaptics {

    fun vibrateLongPress(context: Context) {
        vibrateEffect(context, predefinedEffect = VibrationEffect.EFFECT_HEAVY_CLICK, fallbackMs = 35L)
    }

    fun vibrateConfirm(context: Context) {
        vibrateEffect(context, predefinedEffect = VibrationEffect.EFFECT_CLICK, fallbackMs = 24L)
    }

    private fun vibrateEffect(context: Context, predefinedEffect: Int, fallbackMs: Long) {
        runCatching {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(predefinedEffect))
            } else {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(fallbackMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
