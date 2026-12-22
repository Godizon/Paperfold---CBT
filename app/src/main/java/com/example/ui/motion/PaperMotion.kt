package com.example.ui.motion

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

/**
 * Centralized physical motion constants for handcrafted cardstock & pop-up folds.
 */
object PaperMotionSpecs {
    val FlapHingeSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 170f)
    val EnvelopeSlideEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val PopUpRiseSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 140f)
    val GentleSnapSpring = spring<Float>(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)

    fun cameraDistancePx(density: Float): Float = 12f * density
}

@Composable
fun rememberCameraDistancePx(): Float {
    val density = LocalDensity.current.density
    return remember(density) { PaperMotionSpecs.cameraDistancePx(density) }
}

/**
 * Accessible reduced-motion flag respecting both system ANIMATOR_DURATION_SCALE
 * and the in-app "Gentle Motion" toggle.
 */
val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun ProvideReducedMotion(
    appGentleMotion: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemReduced = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale == 0f
    }
    CompositionLocalProvider(
        LocalReducedMotion provides (systemReduced || appGentleMotion),
        content = content
    )
}

/**
 * Renders a genuine double-sided cardstock panel that rotates in 3D space around X or Y.
 * Cleanly swaps front/back faces past 90 degrees and mirrors the back face so artwork/text
 * never appears reversed.
 */
@Composable
fun DoubleSidedFoldBox(
    rotationY: Float = 0f,
    rotationX: Float = 0f,
    modifier: Modifier = Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit
) {
    val cameraDistance = rememberCameraDistancePx()
    val normY = ((rotationY % 360f) + 360f) % 360f
    val normX = ((rotationX % 360f) + 360f) % 360f
    val showingBackY = normY > 90f && normY < 270f
    val showingBackX = normX > 90f && normX < 270f
    val showBack = showingBackY xor showingBackX

    Box(
        modifier = modifier.graphicsLayer {
            this.cameraDistance = cameraDistance
            this.rotationY = rotationY
            this.rotationX = rotationX
        }
    ) {
        if (!showBack) {
            front()
        } else {
            Box(
                modifier = Modifier.graphicsLayer {
                    if (showingBackY) scaleX = -1f
                    if (showingBackX) scaleY = -1f
                }
            ) {
                back()
            }
        }
    }
}

@Immutable
data class TiltOffset(val x: Float = 0f, val y: Float = 0f)

/**
 * Lifecycle-aware, low-power orientation listener for subtle parallax & metallic foil shimmer.
 * Prefers Rotation Vector and gracefully falls back to Accelerometer. Automatically pauses on ON_PAUSE.
 */
@Composable
fun rememberTiltOffset(enabled: Boolean = true): State<TiltOffset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = LocalReducedMotion.current
    val state = remember { mutableStateOf(TiltOffset()) }

    DisposableEffect(context, lifecycleOwner, enabled, reducedMotion) {
        if (!enabled || reducedMotion) {
            state.value = TiltOffset()
            return@DisposableEffect onDispose {}
        }

        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (manager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var smoothX = 0f
        var smoothY = 0f
        val alpha = 0.14f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (rawX, rawY) = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val roll = (orientation[2] / 0.85f).coerceIn(-1f, 1f)
                    val pitch = ((orientation[1] + 0.45f) / 0.85f).coerceIn(-1f, 1f)
                    roll to pitch
                } else {
                    val ax = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                    val ay = ((event.values[1] - 4.5f) / 9.81f).coerceIn(-1f, 1f)
                    ax to ay
                }

                if (abs(rawX - smoothX) > 0.002f || abs(rawY - smoothY) > 0.002f) {
                    smoothX += alpha * (rawX - smoothX)
                    smoothY += alpha * (rawY - smoothY)
                    state.value = TiltOffset(smoothX, smoothY)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun start() {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }

        fun stop() {
            manager.unregisterListener(listener)
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> stop()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            start()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stop()
        }
    }

    return state
}

private const val FOIL_SHIMMER_AGSL = """
    uniform float2 resolution;
    uniform float2 tilt;
    layout(color) uniform half4 highlightColor;
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(resolution, float2(1.0, 1.0));
        float diag = uv.x * 0.72 + uv.y * 0.48;
        float bandCenter = 0.48 + tilt.x * 0.34 + tilt.y * 0.16;
        float dist = abs(diag - bandCenter);
        float sheen = smoothstep(0.24, 0.0, dist);
        float micro = smoothstep(0.06, 0.0, dist) * 0.65;
        float intensity = clamp(sheen * 0.28 + micro * 0.22, 0.0, 0.45);
        return half4(highlightColor.rgb * intensity, intensity);
    }
"""

/**
 * Applies a diagonal metallic foil sheen sweeping smoothly with device tilt.
 * Uses AGSL RuntimeShader on Android 13+ (API 33+) and a smooth linear gradient fallback below.
 */
fun Modifier.foilShimmer(
    tiltX: Float,
    tiltY: Float,
    highlightColor: Color = Color(0xFFFFF3CF),
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this

    val agslShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(FOIL_SHIMMER_AGSL) }.getOrNull()
        } else null
    }

    this.drawWithCache {
        fun fallbackGradient(): Brush {
            val shift = (tiltX * 0.38f + tiltY * 0.18f) * size.width
            return Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    highlightColor.copy(alpha = 0.22f),
                    highlightColor.copy(alpha = 0.38f),
                    highlightColor.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                start = Offset(-size.width * 0.2f + shift, 0f),
                end = Offset(size.width * 0.8f + shift, size.height)
            )
        }

        val brush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
            runCatching {
                agslShader.setFloatUniform("resolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                agslShader.setFloatUniform("tilt", tiltX, tiltY)
                agslShader.setColorUniform(
                    "highlightColor",
                    android.graphics.Color.valueOf(highlightColor.red, highlightColor.green, highlightColor.blue, 1f).toArgb()
                )
                ShaderBrush(agslShader)
            }.getOrElse { fallbackGradient() }
        } else {
            fallbackGradient()
        }
        onDrawWithContent {
            drawContent()
            drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
        }
    }
}

/**
 * Centralized stationery haptics honoring an explicit user toggle.
 */
object PaperHaptics {
    fun softTick(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            HapticFeedbackConstants.TEXT_HANDLE_MOVE
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        runCatching { view.performHapticFeedback(code) }
    }

    fun claspClick(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            HapticFeedbackConstants.KEYBOARD_TAP
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        runCatching { view.performHapticFeedback(code) }
    }

    fun waxCrack(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        runCatching { view.performHapticFeedback(code) }
    }

    fun paperTear(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        runCatching { view.performHapticFeedback(code) }
    }

    /** A tiny, crisp paper-contact tick for selecting tabs, cards and list rows. */
    fun paperSelect(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            HapticFeedbackConstants.TEXT_HANDLE_MOVE
        } else HapticFeedbackConstants.CLOCK_TICK
        runCatching { view.performHapticFeedback(code) }
    }

    /** Soft compression used when a paper panel begins to open or a drawer slides out. */
    fun paperLift(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        runCatching { view.performHapticFeedback(code) }
    }

    /** A slightly firmer landing when a fold, record or drawer settles into place. */
    fun paperSettle(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        runCatching { view.performHapticFeedback(code) }
    }

    fun confirmSeal(view: View, enabled: Boolean = true) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        runCatching { view.performHapticFeedback(code) }
    }

    fun paperFold(view: View, enabled: Boolean = true) = paperLift(view, enabled)

    fun paperSeal(view: View, enabled: Boolean = true) = confirmSeal(view, enabled)

    fun breathCue(context: Context, isInhale: Boolean, enabled: Boolean = true) {
        if (!enabled) return
        if (isInhale) breathInhale(context, enabled) else breathExhale(context, enabled)
    }

    /** Three crisp, delicate crumpled-paper micro-ticks spaced ~55ms apart. */
    fun crumpleBurst(context: Context, enabled: Boolean = true) {
        vibratePulse(
            context = context,
            timings = longArrayOf(0L, 14L, 55L, 16L, 55L, 14L),
            amps = intArrayOf(0, 48, 0, 60, 0, 44),
            enabled = enabled
        )
    }

    /** Whisper-soft single inhale pulse ("cherya vibration"). */
    fun breathInhale(context: Context, enabled: Boolean = true) {
        vibrateOneShot(context, durationMs = 34L, amplitude = 44, enabled = enabled)
    }

    /** Gentle double exhale settling pulse. */
    fun breathExhale(context: Context, enabled: Boolean = true) {
        vibratePulse(
            context = context,
            timings = longArrayOf(0L, 22L, 130L, 20L),
            amps = intArrayOf(0, 38, 0, 28),
            enabled = enabled
        )
    }

    private fun vibrateOneShot(context: Context, durationMs: Long, amplitude: Int, enabled: Boolean) {
        if (!enabled) return
        val vibrator = resolveVibrator(context) ?: return
        runCatching {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 120)))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    private fun vibratePulse(context: Context, timings: LongArray, amps: IntArray, enabled: Boolean) {
        if (!enabled) return
        val vibrator = resolveVibrator(context) ?: return
        runCatching {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}
