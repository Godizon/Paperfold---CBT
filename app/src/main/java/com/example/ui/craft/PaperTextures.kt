package com.example.ui.craft

import android.graphics.Bitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PaperStudio
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

private val paperGrainTileCache = ConcurrentHashMap<String, ImageBitmap>()

/**
 * Generates and caches a seamless tileable cotton-paper grain ImageBitmap globally across
 * the process so repeated surfaces and cold-launch overlays never regenerate pixel arrays.
 */
@Composable
fun rememberPaperGrainTile(
    isDark: Boolean,
    alpha: Float,
    seed: Int = 104729
): ImageBitmap = remember(isDark, (alpha * 100f).roundToInt(), seed) {
    val alphaBucket = (alpha * 100f).roundToInt().coerceIn(1, 12)
    val key = "${if (isDark) 1 else 0}_${alphaBucket}_$seed"
    paperGrainTileCache.getOrPut(key) {
        val resolvedAlpha = alphaBucket / 100f
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(seed)
        val pixels = IntArray(size * size)
        val speckLight = if (isDark) 244 else 255
        val speckDark = if (isDark) 14 else 62

        // Fine organic stipple
        for (i in pixels.indices) {
            val roll = rng.nextFloat()
            val a = when {
                roll > 0.72f -> (resolvedAlpha * 255f * (0.35f + rng.nextFloat() * 0.65f)).toInt()
                roll < 0.16f -> (resolvedAlpha * 220f * rng.nextFloat()).toInt()
                else -> 0
            }.coerceIn(0, 42)
            val shade = if (roll > 0.5f) speckLight else speckDark
            pixels[i] = (a shl 24) or (shade shl 16) or (shade shl 8) or shade
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)

        // Ultra-faint 1px cotton fibers wrapped cleanly on edges
        val canvas = android.graphics.Canvas(bmp)
        val fiberPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1f
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
        }
        repeat(28) {
            val sx = rng.nextFloat() * size
            val sy = rng.nextFloat() * size
            val angle = rng.nextFloat() * Math.PI * 2.0
            val len = 6f + rng.nextFloat() * 14f
            val ex = sx + (cos(angle) * len).toFloat()
            val ey = sy + (sin(angle) * len).toFloat()
            val isLightFiber = rng.nextBoolean()
            val fiberAlpha = ((resolvedAlpha * 255f) * (0.55f + rng.nextFloat() * 0.45f)).toInt().coerceIn(4, 24)
            fiberPaint.color = if (isLightFiber) {
                android.graphics.Color.argb(fiberAlpha, speckLight, speckLight, speckLight)
            } else {
                android.graphics.Color.argb(fiberAlpha, speckDark, speckDark, speckDark)
            }
            canvas.drawLine(sx, sy, ex, ey, fiberPaint)
        }

        bmp.asImageBitmap()
    }
}

/**
 * Overlays a zero-allocation tiled cotton-paper fiber grain at 4–6% alpha.
 */
fun Modifier.paperFiberGrain(
    isDark: Boolean? = null,
    alpha: Float? = null,
    seed: Int = 104729
): Modifier = composed {
    val colors = PaperStudio.colors
    val resolvedDark = isDark ?: colors.isDark
    val resolvedAlpha = (alpha ?: colors.grainAlpha).coerceIn(0.01f, 0.12f)
    val tile = rememberPaperGrainTile(resolvedDark, resolvedAlpha, seed)

    drawWithCache {
        val brush = ShaderBrush(
            ImageShader(
                image = tile,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
        )
        onDrawWithContent {
            drawContent()
            drawRect(brush = brush)
        }
    }
}

/**
 * Deterministic organic hand-torn deckled border shape that never jitters on recomposition.
 */
class DeckledEdgeShape(
    private val seed: Int = 17,
    private val roughnessDp: Dp = 2.6.dp,
    private val segmentDp: Dp = 11.dp
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val rough = with(density) { roughnessDp.toPx() }
        val seg = with(density) { segmentDp.toPx() }.coerceAtLeast(6f)
        val rng = Random(seed)
        val path = Path()

        fun jitter() = (rng.nextFloat() * 2f - 1f) * rough

        // Top edge
        path.moveTo(rough * 0.5f, rough * 0.5f + jitter() * 0.4f)
        var x = seg
        while (x < w - seg * 0.5f) {
            path.lineTo(x, (rough * 0.5f + jitter()).coerceIn(0f, h))
            x += seg
        }
        path.lineTo(w - rough * 0.5f, rough * 0.5f + jitter() * 0.4f)

        // Right edge
        var y = seg
        while (y < h - seg * 0.5f) {
            path.lineTo((w - rough * 0.5f + jitter()).coerceIn(0f, w), y)
            y += seg
        }
        path.lineTo(w - rough * 0.5f, h - rough * 0.5f)

        // Bottom edge
        x = w - seg
        while (x > seg * 0.5f) {
            path.lineTo(x, (h - rough * 0.5f + jitter()).coerceIn(0f, h))
            x -= seg
        }
        path.lineTo(rough * 0.5f, h - rough * 0.5f)

        // Left edge
        y = h - seg
        while (y > seg * 0.5f) {
            path.lineTo((rough * 0.5f + jitter()).coerceIn(0f, w), y)
            y -= seg
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Vintage admission ticket silhouette with semi-circular side notches and scalloped perforated ends.
 */
class PerforatedTicketShape(
    private val notchRadiusDp: Dp = 9.dp,
    private val scallopCountVertical: Int = 6,
    private val scallopDepthDp: Dp = 2.8.dp
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val nr = with(density) { notchRadiusDp.toPx() }.coerceAtMost(h * 0.22f)
        val sd = with(density) { scallopDepthDp.toPx() }
        val r = with(density) { 4.dp.toPx() }
        val path = Path()

        // Top edge
        path.moveTo(r, 0f)
        path.lineTo(w - r, 0f)
        path.quadraticTo(w, 0f, w, r)

        // Right scalloped perforations with center ticket notch
        val halfStep = (h - r * 2f - nr * 2f) / 2f
        val topPerfs = (scallopCountVertical / 2).coerceAtLeast(1)
        val segTop = halfStep / topPerfs
        var cy = r
        repeat(topPerfs) {
            path.quadraticTo(w - sd, cy + segTop * 0.5f, w, cy + segTop)
            cy += segTop
        }
        // Center right semi-circle notch
        path.cubicTo(w - nr * 1.15f, cy, w - nr * 1.15f, cy + nr * 2f, w, cy + nr * 2f)
        cy += nr * 2f
        repeat(topPerfs) {
            path.quadraticTo(w - sd, cy + segTop * 0.5f, w, cy + segTop)
            cy += segTop
        }

        // Bottom edge
        path.lineTo(w, h - r)
        path.quadraticTo(w, h, w - r, h)
        path.lineTo(r, h)
        path.quadraticTo(0f, h, 0f, h - r)

        // Left scalloped perforations with center ticket notch
        cy = h - r
        repeat(topPerfs) {
            path.quadraticTo(sd, cy - segTop * 0.5f, 0f, cy - segTop)
            cy -= segTop
        }
        path.cubicTo(nr * 1.15f, cy, nr * 1.15f, cy - nr * 2f, 0f, cy - nr * 2f)
        cy -= nr * 2f
        repeat(topPerfs) {
            path.quadraticTo(sd, cy - segTop * 0.5f, 0f, cy - segTop)
            cy -= segTop
        }

        path.quadraticTo(0f, 0f, r, 0f)
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Evenly scalloped postage stamp perforation border shape.
 */
class PostageStampShape(
    private val toothSizeDp: Dp = 8.dp,
    private val toothDepthDp: Dp = 2.8.dp
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val tooth = with(density) { toothSizeDp.toPx() }.coerceAtLeast(4f)
        val depth = with(density) { toothDepthDp.toPx() }
        val hCount = (w / tooth).toInt().coerceAtLeast(4)
        val vCount = (h / tooth).toInt().coerceAtLeast(4)
        val stepX = (w - depth * 2f) / hCount
        val stepY = (h - depth * 2f) / vCount

        val path = Path()
        path.moveTo(depth, depth)

        // Top scallops
        for (i in 0 until hCount) {
            val sx = depth + i * stepX
            path.quadraticTo(sx + stepX * 0.5f, 0f, sx + stepX, depth)
        }
        // Right scallops
        for (i in 0 until vCount) {
            val sy = depth + i * stepY
            path.quadraticTo(w, sy + stepY * 0.5f, w - depth, sy + stepY)
        }
        // Bottom scallops
        for (i in hCount - 1 downTo 0) {
            val sx = depth + i * stepX
            path.quadraticTo(sx + stepX * 0.5f, h, sx, h - depth)
        }
        // Left scallops
        for (i in vCount - 1 downTo 0) {
            val sy = depth + i * stepY
            path.quadraticTo(0f, sy + stepY * 0.5f, depth, sy)
        }

        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Quote slip with crisp straight top/sides and a deterministic fibrous hand-torn lower edge.
 */
class TornSlipShape(
    private val seed: Int = 31,
    private val tearAmplitudeDp: Dp = 4.5.dp,
    private val stepDp: Dp = 7.dp
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val amp = with(density) { tearAmplitudeDp.toPx() }.coerceAtMost(h * 0.25f)
        val step = with(density) { stepDp.toPx() }.coerceAtLeast(4f)
        val r = with(density) { 4.dp.toPx() }
        val rng = Random(seed)

        val path = Path()
        path.moveTo(r, 0f)
        path.lineTo(w - r, 0f)
        path.quadraticTo(w, 0f, w, r)
        path.lineTo(w, h - amp)

        var x = w - step
        while (x > step * 0.4f) {
            val dy = rng.nextFloat() * amp
            path.lineTo(x, h - dy)
            x -= step
        }
        path.lineTo(0f, h - amp * 0.6f)
        path.lineTo(0f, r)
        path.quadraticTo(0f, 0f, r, 0f)
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Warm umber dual-layer stationery shadow (tight contact + wider ambient blur) anchored to
 * top-left ~315 degree lighting. Lift and shadow spread dynamically with hinge rotation.
 */
fun Modifier.paperElevationShadow(
    elevationDp: Dp = 4.dp,
    rotationDegrees: Float = 0f,
    shape: Shape = RoundedCornerShape(14.dp)
): Modifier = composed {
    val umber = PaperStudio.colors.shadowUmber
    val hingeFactor = (1f + abs(sin(Math.toRadians(rotationDegrees.toDouble()))).toFloat() * 0.9f)

    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val elevPx = elevationDp.toPx()
        // 315° top-left light throws shadow slightly down-right (+x, +y)
        val contactShift = Offset(elevPx * 0.22f, elevPx * 0.34f)
        val ambientShift = Offset(elevPx * 0.48f * hingeFactor, elevPx * 0.78f * hingeFactor)
        val contactAlpha = (0.14f / hingeFactor).coerceIn(0.05f, 0.16f)
        val ambientAlpha = (0.11f * hingeFactor).coerceIn(0.06f, 0.22f)

        onDrawBehind {
            translate(ambientShift.x, ambientShift.y) {
                drawOutline(outline, color = umber.copy(alpha = ambientAlpha))
            }
            translate(contactShift.x, contactShift.y) {
                drawOutline(outline, color = umber.copy(alpha = contactAlpha))
            }
        }
    }
}

/**
 * Dynamic ambient-occlusion crease overlay for folding greeting cards.
 * Softens smoothly to transparent as fold progress reaches 1f (flat 180°).
 */
fun Modifier.foldCreaseOverlay(
    progress: Float,
    isVertical: Boolean = true,
    isValley: Boolean = true
): Modifier = composed {
    val umber = PaperStudio.colors.shadowUmber
    val intensity = (1f - progress.coerceIn(0f, 1f)) * 0.26f

    drawWithCache {
        val brush = if (isVertical) {
            val colors = if (isValley) {
                listOf(Color.Transparent, umber.copy(alpha = intensity), Color.Transparent)
            } else {
                listOf(Color.Transparent, Color.White.copy(alpha = intensity * 0.7f), Color.Transparent)
            }
            Brush.horizontalGradient(
                colors = colors,
                startX = size.width * 0.36f,
                endX = size.width * 0.64f
            )
        } else {
            val colors = if (isValley) {
                listOf(Color.Transparent, umber.copy(alpha = intensity), Color.Transparent)
            } else {
                listOf(Color.Transparent, Color.White.copy(alpha = intensity * 0.7f), Color.Transparent)
            }
            Brush.verticalGradient(
                colors = colors,
                startY = size.height * 0.36f,
                endY = size.height * 0.64f
            )
        }
        onDrawWithContent {
            drawContent()
            if (intensity > 0.005f) {
                drawRect(brush = brush)
            }
        }
    }
}
