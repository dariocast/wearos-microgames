package com.wearos.arcanedungeon.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay

val LocalWearHaptics = staticCompositionLocalOf<WearHapticsController?> { null }

/**
 * Pure abstraction for combat tactile feedback so [GameViewModel] stays JVM-testable.
 */
interface BattleHaptics {
    fun hitNormal()
    fun hitSuperEffective()
    fun hitTaken()
    suspend fun playSealSequence(captured: Boolean)
}

/**
 * Wear OS tactile feedback controller for rotary detents, combat impacts, and Seal pulses.
 */
class WearHapticsController(context: Context) : BattleHaptics {

    private val vibrator: Vibrator? = resolveVibrator(context.applicationContext ?: context)

    fun tickDetent() {
        vibratePredefinedOrFallback(
            effectId = VibrationEffect.EFFECT_TICK,
            fallbackDurationMs = 12L,
            fallbackAmplitude = 85,
        )
    }

    override fun hitNormal() {
        vibratePredefinedOrFallback(
            effectId = VibrationEffect.EFFECT_CLICK,
            fallbackDurationMs = 24L,
            fallbackAmplitude = 175,
        )
    }

    override fun hitSuperEffective() {
        vibrateWaveform(
            timings = longArrayOf(0L, 28L, 45L, 38L),
            amplitudes = intArrayOf(0, 220, 0, 255),
        )
    }

    override fun hitTaken() {
        vibrateOneShot(durationMs = 55L, amplitude = 190)
    }

    override suspend fun playSealSequence(captured: Boolean) {
        repeat(3) { pulseIndex ->
            vibrateOneShot(durationMs = 45L, amplitude = 175)
            if (pulseIndex < 2) {
                delay(SEAL_PULSE_INTERVAL_MS)
            } else {
                delay(SEAL_OUTCOME_DELAY_MS)
            }
        }
        if (captured) {
            vibrateWaveform(
                timings = longArrayOf(0L, 55L, 65L, 95L),
                amplitudes = intArrayOf(0, 210, 0, 255),
            )
        } else {
            vibrateWaveform(
                timings = longArrayOf(0L, 70L, 40L, 35L),
                amplitudes = intArrayOf(0, 220, 0, 120),
            )
        }
    }

    private fun vibratePredefinedOrFallback(
        effectId: Int,
        fallbackDurationMs: Long,
        fallbackAmplitude: Int,
    ) {
        val vib = activeVibrator() ?: return
        val supported = vib.areAllEffectsSupported(effectId) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES
        if (supported) {
            vib.vibrate(VibrationEffect.createPredefined(effectId))
        } else {
            vib.vibrate(VibrationEffect.createOneShot(fallbackDurationMs, fallbackAmplitude))
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val vib = activeVibrator() ?: return
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        val vib = activeVibrator() ?: return
        vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
    }

    private fun activeVibrator(): Vibrator? {
        val vib = vibrator ?: return null
        return if (vib.hasVibrator()) vib else null
    }

    private companion object {
        const val SEAL_PULSE_INTERVAL_MS = 450L
        const val SEAL_OUTCOME_DELAY_MS = 450L

        fun resolveVibrator(context: Context): Vibrator? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
    }
}
