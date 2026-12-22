package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Immutable
data class TiltState(val x: Float = 0f, val y: Float = 0f)

/**
 * Lightweight accelerometer tilt listener for subtle brass foil shimmer and card parallax.
 * Automatically pauses when the app is backgrounded to conserve battery.
 */
@Composable
fun rememberDeviceTilt(enabled: Boolean = true): State<TiltState> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tiltState = remember { mutableStateOf(TiltState()) }

    DisposableEffect(context, lifecycleOwner, enabled) {
        if (!enabled) {
            tiltState.value = TiltState()
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose {}
        }

        var smoothedX = 0f
        var smoothedY = 0f
        val alpha = 0.12f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                val rawY = ((event.values[1] - 4.5f) / 9.81f).coerceIn(-1f, 1f)
                smoothedX += alpha * (rawX - smoothedX)
                smoothedY += alpha * (rawY - smoothedY)
                tiltState.value = TiltState(smoothedX, smoothedY)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        }

        fun unregister() {
            sensorManager.unregisterListener(listener)
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    return tiltState
}

object PaperHaptics {
    fun softTick(view: View, enabled: Boolean) {
        if (!enabled) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        )
    }

    fun claspClick(view: View, enabled: Boolean) {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun confirmSeal(view: View, enabled: Boolean) {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    /** A tiny, crisp paper-contact tick for selecting tabs, cards and list rows. */
    fun paperSelect(view: View, enabled: Boolean) {
        if (!enabled) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else HapticFeedbackConstants.CLOCK_TICK
        )
    }

    /** Soft compression used when a paper panel begins to open or a drawer slides out. */
    fun paperLift(view: View, enabled: Boolean) {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    /** A slightly firmer landing when a fold, record or drawer settles into place. */
    fun paperSettle(view: View, enabled: Boolean) {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    /** A wax-seal press: a slightly weightier tactile landing. */
    fun waxCrack(view: View, enabled: Boolean) = paperSettle(view, enabled)

    /** Paper crease / fold contact. */
    fun paperFold(view: View, enabled: Boolean) = paperLift(view, enabled)

    /** Soft paper sliding across a desk. */
    fun paperTear(view: View, enabled: Boolean) = paperSelect(view, enabled)

    /** A restrained double confirmation for sealing, saving or completing an action. */
    fun paperSeal(view: View, enabled: Boolean) = confirmSeal(view, enabled)

    /** Eyes-closed gentle vibration cues for breathing (1 soft buzz = inhale, 2 gentle taps = exhale). */
    fun breathCue(context: Context, isInhale: Boolean, enabled: Boolean) {
        if (!enabled) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (isInhale) {
                VibrationEffect.createOneShot(45L, 70)
            } else {
                VibrationEffect.createWaveform(longArrayOf(0L, 28L, 110L, 28L), intArrayOf(0, 60, 0, 48), -1)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            if (isInhale) vibrator.vibrate(40L) else vibrator.vibrate(longArrayOf(0L, 28L, 100L, 28L), -1)
        }
    }
}
