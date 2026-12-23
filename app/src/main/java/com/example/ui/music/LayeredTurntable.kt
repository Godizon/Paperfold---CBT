package com.example.ui.music

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.motion.LocalReducedMotion

// Normalized placement constants are relative to the plinth artwork bounds.
internal const val PLATTER_CENTER_X = 0.50f
internal const val PLATTER_CENTER_Y = 0.58f
internal const val PLATTER_DIAMETER_RATIO = 0.46f
internal const val TONEARM_PIVOT_X = 0.855f
internal const val TONEARM_PIVOT_Y = 0.255f
internal const val NIXIE_RAIL_Y = 0.255f

@Composable
internal fun LayeredTurntable(
    title: String,
    isPlaying: Boolean,
    albumArtBitmap: Bitmap?,
    hapticsEnabled: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val label = remember(albumArtBitmap) { albumArtBitmap?.asImageBitmap() }
    var spinAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion || !isPlaying) return@LaunchedEffect
        var previousFrame = 0L
        while (true) {
            val frame = withFrameNanos { it }
            if (previousFrame != 0L) {
                val delta = ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                spinAngle = (spinAngle + 96f * delta) % 360f
            }
            previousFrame = frame
        }
    }
    val armRotation by animateFloatAsState(
        targetValue = if (isPlaying) (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f) * 12f else -23f,
        animationSpec = if (reducedMotion) tween(120) else spring(dampingRatio = 0.78f, stiffness = 150f),
        label = "layered_tonearm_swing"
    )

    // The artwork is 3:2. Extra vertical room above it is reserved for the glass tubes.
    BoxWithConstraints(modifier = modifier.fillMaxWidth().aspectRatio(1.08f)) {
        val plinthWidth = maxWidth
        val plinthHeight = plinthWidth * (2f / 3f)
        val discDiameter = plinthWidth * PLATTER_DIAMETER_RATIO
        val artDiameter = discDiameter * 0.34f

        Image(
            painter = painterResource(R.drawable.turntable_base),
            contentDescription = "Cream stitched turntable plinth",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().aspectRatio(1.5f)
        )

        // Record and label rotate together; the brass platter and plinth remain stationary.
        Box(
            modifier = Modifier
                .offset(
                    x = plinthWidth * PLATTER_CENTER_X - discDiameter / 2f,
                    y = (maxHeight - plinthHeight) + plinthHeight * PLATTER_CENTER_Y - discDiameter / 2f
                )
                .size(discDiameter)
                .align(Alignment.TopStart)
                .graphicsLayer { rotationZ = spinAngle }
                .zIndex(1f),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.vinyl_disc),
                contentDescription = "Vinyl record",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().clickable(onClick = onTogglePlay)
            )
            Box(
                modifier = Modifier.size(artDiameter).clip(CircleShape)
                    .background(Color(0xFFEAE0CE))
                    .padding(2.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (label != null) {
                    Image(bitmap = label, contentDescription = "Album art on record",
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                } else {
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFFE8D9C5), Color(0xFFB98F79)))))
                }
                Box(Modifier.size(8.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFFFE4A4), Color(0xFF9A6B2F), Color(0xFF59401F)))))
            }
        }

        // Four independently lit tubes sit on the rail, above the base artwork.
        val chunks = nixieTitleChunks(title)
        repeat(4) { index ->
            NixieTitleTube(
                text = chunks.getOrElse(index) { "" },
                isPlaying = isPlaying,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = plinthWidth * (0.255f + index * 0.125f),
                        y = (maxHeight - plinthHeight) + plinthHeight * NIXIE_RAIL_Y - plinthHeight * 0.34f
                    )
                    .size(width = plinthWidth * 0.125f, height = plinthHeight * 0.34f)
                    .zIndex(2f)
            )
        }

        // PNG includes its own pivot, curved arm and cartridge; rotate around the pivot itself.
        Image(
            painter = painterResource(R.drawable.tonearm),
            contentDescription = "Brass tonearm",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = plinthWidth * (TONEARM_PIVOT_X - 0.79f * 0.34f), y = (maxHeight - plinthHeight) + plinthHeight * (TONEARM_PIVOT_Y - 0.16f * 0.72f))
                .size(width = plinthWidth * 0.34f, height = plinthHeight * 0.72f)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.79f, 0.16f)
                    rotationZ = armRotation
                }
                .zIndex(3f)
                .clickable(onClick = onTogglePlay)
        )
    }
}
