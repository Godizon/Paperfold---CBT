package com.example.ui.cycle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.ActivityTicketEntity
import com.example.data.KeepsakeNoteEntity
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.ui.craft.BotanicalKind
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.theme.PaperColors
import com.example.ui.theme.PaperStudio

@Immutable
data class SeasonalDeskPalette(
    val washTint: Color,
    val accentInk: Color,
    val accentSoft: Color,
    val botanical: BotanicalKind,
    val subtitleText: String,
    val quietNoteAboveCards: String?
)

/**
 * Restrained, high-contrast translucent seasonal stationery washes for Daylight & Lamplight desks.
 * Never lowers WCAG AA readability and returns transparent CLASSIC when Cycle Mode is OFF.
 */
fun resolveSeasonalDeskPalette(
    season: CycleSeason,
    colors: PaperColors,
    isLateLutealPms: Boolean = false
): SeasonalDeskPalette = when (season) {
    CycleSeason.REST_HEARTH -> SeasonalDeskPalette(
        washTint = if (colors.isDark) Color(0xFF9C5D55).copy(alpha = 0.09f) else Color(0xFFC98A7A).copy(alpha = 0.07f),
        accentInk = if (colors.isDark) Color(0xFFD89AA0) else colors.waxOxbloodRose,
        accentSoft = if (colors.isDark) Color(0xFF8D484E) else colors.terracotta,
        botanical = BotanicalKind.WildRosePetal,
        subtitleText = "Warmth and slowness are plenty today.",
        quietNoteAboveCards = "Softer days right now — zero pressure to write."
    )
    CycleSeason.FRESH_SHEET -> SeasonalDeskPalette(
        washTint = if (colors.isDark) Color(0xFF687F6D).copy(alpha = 0.08f) else Color(0xFF9EB3A2).copy(alpha = 0.07f),
        accentInk = colors.sageLeafDeep,
        accentSoft = colors.sageLeaf,
        botanical = BotanicalKind.FernFrond,
        subtitleText = "Clearer light today — create or reflect at your pace.",
        quietNoteAboveCards = null
    )
    CycleSeason.FULL_BLOOM -> SeasonalDeskPalette(
        washTint = if (colors.isDark) Color(0xFFD4B475).copy(alpha = 0.07f) else Color(0xFFE7CE87).copy(alpha = 0.09f),
        accentInk = if (colors.isDark) Color(0xFFE6CE8E) else Color(0xFF8C6E2E),
        accentSoft = colors.antiqueBrass,
        botanical = BotanicalKind.Chamomile,
        subtitleText = "Clearer light today — create or reflect at your pace.",
        quietNoteAboveCards = null
    )
    CycleSeason.SOFT_DUSK -> SeasonalDeskPalette(
        washTint = if (colors.isDark) Color(0xFFA992B5).copy(alpha = 0.09f) else Color(0xFFB799AC).copy(alpha = 0.085f),
        accentInk = if (colors.isDark) Color(0xFFD3B8DE) else Color(0xFF7D5C76),
        accentSoft = if (colors.isDark) Color(0xFF967BA4) else colors.dustyRose,
        botanical = BotanicalKind.Lavender,
        subtitleText = if (isLateLutealPms) {
            "Gentle pace today — smaller steps count."
        } else {
            "A quieter dusk — be kind to your bandwidth."
        },
        quietNoteAboveCards = "Softer days right now — zero pressure to write."
    )
    CycleSeason.CLASSIC -> SeasonalDeskPalette(
        washTint = Color.Transparent,
        accentInk = colors.sageLeafDeep,
        accentSoft = colors.sageLeaf,
        botanical = BotanicalKind.FernFrond,
        subtitleText = "Your quiet desk is always here.",
        quietNoteAboveCards = null
    )
}

/**
 * Pure, testable adaptation helpers connecting CycleState to Card 01, Card 02, and Desk ordering.
 */
object SeasonalAdaptationHelper {
    val ticketSeasonTags: List<Pair<String, String>> = listOf(
        "ANY" to "Any day",
        "REST" to "Rest",
        "LOW_ENERGY" to "Low energy",
        "PMS" to "Softer days",
        "FRESH_ENERGY" to "Fresh energy",
        "SOCIAL" to "Social"
    )

    fun parseTags(csv: String): Set<String> =
        csv.split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun formatTags(tags: Set<String>): String =
        tags.map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .sorted()
            .ifEmpty { listOf("ANY") }
            .joinToString(",")

    fun shouldSpotlightBreather(cycleState: CycleState, autoAdapt: Boolean): Boolean =
        cycleState.isEnabled && autoAdapt && (
            cycleState.season == CycleSeason.REST_HEARTH ||
                cycleState.season == CycleSeason.SOFT_DUSK ||
                cycleState.isLateLutealPms
            )

    fun shouldHighlightSteps(cycleState: CycleState, autoAdapt: Boolean): Boolean =
        cycleState.isEnabled && autoAdapt && (
            cycleState.season == CycleSeason.FRESH_SHEET ||
                cycleState.season == CycleSeason.FULL_BLOOM
            )

    fun shouldSuggestGentleExhale(cycleState: CycleState, autoAdapt: Boolean): Boolean =
        cycleState.isEnabled && autoAdapt && (
            cycleState.season == CycleSeason.REST_HEARTH || cycleState.isLateLutealPms
            )

    fun seasonFilterLabel(season: CycleSeason, isLateLutealPms: Boolean): String = when {
        season == CycleSeason.REST_HEARTH -> "Rest picks"
        season == CycleSeason.SOFT_DUSK || isLateLutealPms -> "Softer picks"
        season == CycleSeason.FRESH_SHEET -> "Fresh picks"
        season == CycleSeason.FULL_BLOOM -> "Bloom picks"
        else -> "Today's picks"
    }

    fun filterTicketsForSeason(
        tickets: List<ActivityTicketEntity>,
        season: CycleSeason,
        isLateLutealPms: Boolean
    ): List<ActivityTicketEntity> {
        val matchingTags = when {
            season == CycleSeason.REST_HEARTH -> setOf("REST", "LOW_ENERGY")
            season == CycleSeason.SOFT_DUSK || isLateLutealPms -> setOf("PMS", "LOW_ENERGY", "REST")
            season == CycleSeason.FRESH_SHEET || season == CycleSeason.FULL_BLOOM -> setOf("FRESH_ENERGY", "SOCIAL")
            else -> return tickets
        }
        val filtered = tickets.filter { ticket ->
            val tags = parseTags(ticket.seasonTagsCsv)
            tags.any { it in matchingTags } ||
                (season == CycleSeason.REST_HEARTH && ticket.title.contains("music", ignoreCase = true)) ||
                (tags.contains("ANY") && (season == CycleSeason.SOFT_DUSK || season == CycleSeason.FRESH_SHEET || season == CycleSeason.FULL_BLOOM))
        }
        // Sort direct phase matches ahead of generic "ANY" matches
        val sorted = filtered.sortedByDescending { ticket ->
            val tags = parseTags(ticket.seasonTagsCsv)
            tags.count { it in matchingTags }
        }
        return sorted.ifEmpty { tickets }
    }

    fun sortCalmPhrasesForSeason(
        phrases: List<KeepsakeNoteEntity>,
        season: CycleSeason,
        isLateLutealPms: Boolean
    ): List<KeepsakeNoteEntity> {
        val prioritizeGentle = season == CycleSeason.REST_HEARTH ||
            season == CycleSeason.SOFT_DUSK ||
            isLateLutealPms
        if (!prioritizeGentle) return phrases
        return phrases.sortedByDescending { phrase ->
            val body = phrase.body.lowercase()
            val title = phrase.triggerTitle.lowercase()
            var score = 0
            if (body.contains("low on energy") || body.contains("sensitive")) score += 4
            if (title.contains("boundary") || title.contains("pause")) score += 2
            if (body.contains("pause") || body.contains("later") || body.contains("gently")) score += 1
            score
        }
    }
}

private val RippleEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Translucent watercolor ripple wash radiating gently across the Desk whenever the active
 * CycleSeason changes. Falls back gracefully to a serene 260ms opacity fade when Gentle Motion is ON.
 */
@Composable
fun SeasonalRippleOverlay(
    season: CycleSeason,
    tintColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val rippleProgress = remember { Animatable(1f) }
    var previousSeason by remember { mutableStateOf(season) }

    LaunchedEffect(season, enabled, reducedMotion) {
        if (!enabled || season == previousSeason) {
            previousSeason = season
            return@LaunchedEffect
        }
        previousSeason = season
        rippleProgress.snapTo(0f)
        rippleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) 260 else 850,
                easing = RippleEase
            )
        )
    }

    if (enabled && rippleProgress.value < 0.995f && tintColor.alpha > 0f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val p = rippleProgress.value
            val fadeAlpha = (1f - p) * 0.42f
            if (reducedMotion) {
                drawRect(color = tintColor.copy(alpha = fadeAlpha))
            } else {
                val origin = Offset(size.width * 0.32f, size.height * 0.14f)
                val radius = size.maxDimension * (0.12f + p * 1.15f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tintColor.copy(alpha = fadeAlpha * 0.45f),
                            tintColor.copy(alpha = fadeAlpha),
                            Color.Transparent
                        ),
                        center = origin,
                        radius = radius
                    ),
                    radius = radius,
                    center = origin
                )
            }
        }
    }
}
