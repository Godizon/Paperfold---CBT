package com.example.ui.music

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.motion.LocalReducedMotion
import java.text.BreakIterator
import java.util.Locale

internal fun nixieTitleChunks(rawTitle: String): List<String> {
    val clean = rawTitle
        .replace(Regex("(?i)\\\\s*\\\\(feat\\\\..*?\\\\)"), "")
        .replace(Regex("(?i)\\\\s*-\\\\s*(remaster(ed)?.*|\\\\d{4}.*)$"), "")
        .substringBefore(" (").substringBefore(" -")
        .trim().uppercase(Locale.ROOT)
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
    iterator.setText(clean)
    val clusters = mutableListOf<String>()
    var start = iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
        clusters += clean.substring(start, end)
        start = end
        end = iterator.next()
    }
    if (clusters.isEmpty()) return emptyList()
    if (clusters.size <= 4) return clusters
    if (clusters.size <= 8) {
        // Four balanced groups; odd extras are distributed from the left.
        val result = mutableListOf<String>()
        var cursor = 0
        repeat(4) { index ->
            val remaining = clusters.size - cursor
            val groupsLeft = 4 - index
            val take = (remaining + groupsLeft - 1) / groupsLeft
            result += clusters.subList(cursor, (cursor + take).coerceAtMost(clusters.size)).joinToString("")
            cursor += take
        }
        return result
    }
    return (0 until 4).map { index ->
        val startIndex = index * 2
        clusters.drop(startIndex).take(2).joinToString("")
    }
}

@Composable
internal fun NixieTitleTube(text: String, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "nixie_filament")
    val flicker by transition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nixie_breath"
    )
    val glow = if (isPlaying) {
        if (reducedMotion) 1f else flicker
    } else 0.28f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.nixie_tube),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(Modifier.fillMaxSize()) {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFF7A18).copy(alpha = 0.34f * glow), Color.Transparent)
                ),
                topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.24f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.76f, size.height * 0.55f)
            )
        }
        Text(
            text = text,
            color = Color(0xFFFFE8B0).copy(alpha = glow),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            letterSpacing = (-1.2).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            style = androidx.compose.ui.text.TextStyle(
                shadow = Shadow(Color(0xFFFF6A00).copy(alpha = 0.95f * glow), blurRadius = 15f)
            )
        )
    }
}
