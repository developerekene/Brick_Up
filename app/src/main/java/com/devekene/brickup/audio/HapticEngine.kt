package com.devekene.brickup.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticImpact {
  LIGHT,
  MEDIUM,
  HEAVY,
}

class HapticEngine(context: Context) {

  private val vibrator: Vibrator? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      mgr?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
  }.getOrNull()

  @Volatile var enabled: Boolean = true
  private var lastLightPulseMs: Long = 0L

  fun trigger(impact: HapticImpact) {
    if (!enabled) return
    val vib = vibrator ?: return
    if (!vib.hasVibrator()) return

    val now = System.currentTimeMillis()
    if (impact == HapticImpact.LIGHT && now - lastLightPulseMs < 24L) {
      return
    }
    if (impact == HapticImpact.LIGHT) {
      lastLightPulseMs = now
    }

    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val (ms, amp) = when (impact) {
          HapticImpact.LIGHT -> 12L to 70
          HapticImpact.MEDIUM -> 22L to 145
          HapticImpact.HEAVY -> 45L to 235
        }
        vib.vibrate(VibrationEffect.createOneShot(ms, amp))
      } else {
        @Suppress("DEPRECATION")
        val ms = when (impact) {
          HapticImpact.LIGHT -> 12L
          HapticImpact.MEDIUM -> 22L
          HapticImpact.HEAVY -> 45L
        }
        @Suppress("DEPRECATION")
        vib.vibrate(ms)
      }
    }
  }
}
