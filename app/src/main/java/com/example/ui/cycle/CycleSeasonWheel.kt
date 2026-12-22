package com.example.ui.cycle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cycle.CycleCalculator
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.foilShimmer
import com.example.ui.motion.rememberTiltOffset
import com.example.ui.theme.PaperColors
import com.example.ui.theme.PaperStudio
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DialSweepEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Immutable
data class SeasonArcSpec(
    val season: CycleSeason,
    val startDeg: Float,
    val sweepDeg: Float
)

/**
 * Pure geometry helper computing the 4 proportional seasonal quadrants on the 360° brass dial.
 * Starts at 12 o'clock (0° in dial space = -90° in Canvas space).
 */
fun computeSeasonArcs(avgCycleLength: Int, avgPeriodLength: Int): List<SeasonArcSpec> {
    val cycleLen = avgCycleLength.coerceIn(CycleCalculator.MIN_CYCLE_LENGTH, CycleCalculator.MAX_CYCLE_LENGTH)
    val periodLen = avgPeriodLength.coerceIn(CycleCalculator.MIN_PERIOD_LENGTH, CycleCalculator.MAX_PERIOD_LENGTH)
    val ovulationStart = ((cycleLen / 2) - 1).coerceAtLeast(periodLen + 2)
    val ovulationEnd = (ovulationStart + 3).coerceAtMost((cycleLen - 3).coerceAtLeast(ovulationStart))

    val restDays = periodLen.toFloat()
    val freshDays = (ovulationStart - periodLen - 1).coerceAtLeast(1).toFloat()
    val bloomDays = (ovulationEnd - ovulationStart + 1).coerceAtLeast(1).toFloat()
    val duskDays = (cycleLen - ovulationEnd).coerceAtLeast(1).toFloat()
    val total = (restDays + freshDays + bloomDays + duskDays).coerceAtLeast(1f)

    val restSweep = (restDays / total) * 360f
    val freshSweep = (freshDays / total) * 360f
    val bloomSweep = (bloomDays / total) * 360f
    val duskSweep = (360f - restSweep - freshSweep - bloomSweep).coerceAtLeast(1f)

    return listOf(
        SeasonArcSpec(CycleSeason.REST_HEARTH, 0f, restSweep),
        SeasonArcSpec(CycleSeason.FRESH_SHEET, restSweep, freshSweep),
        SeasonArcSpec(CycleSeason.FULL_BLOOM, restSweep + freshSweep, bloomSweep),
        SeasonArcSpec(CycleSeason.SOFT_DUSK, restSweep + freshSweep + bloomSweep, duskSweep)
    )
}

fun resolveSeasonBotanical(season: CycleSeason): BotanicalKind = when (season) {
    CycleSeason.REST_HEARTH -> BotanicalKind.WildRosePetal
    CycleSeason.FRESH_SHEET -> BotanicalKind.FernFrond
    CycleSeason.FULL_BLOOM -> BotanicalKind.Chamomile
    CycleSeason.SOFT_DUSK -> BotanicalKind.Lavender
    CycleSeason.CLASSIC -> BotanicalKind.Eucalyptus
}

fun resolveSeasonWashColor(season: CycleSeason, colors: PaperColors): Color = when (season) {
    CycleSeason.REST_HEARTH -> if (colors.isDark) Color(0xFFA05B5D) else colors.waxOxbloodRose
    CycleSeason.FRESH_SHEET -> colors.sageLeaf
    CycleSeason.FULL_BLOOM -> if (colors.isDark) Color(0xFFD6BE7A) else Color(0xFFE7CE87)
    CycleSeason.SOFT_DUSK -> if (colors.isDark) Color(0xFFA992B5) else Color(0xFFB799AC)
    CycleSeason.CLASSIC -> colors.antiqueBrass
}

fun resolveSeasonAccentInk(season: CycleSeason, colors: PaperColors): Color = when (season) {
    CycleSeason.REST_HEARTH -> if (colors.isDark) Color(0xFFD89AA0) else colors.waxOxbloodRose
    CycleSeason.FRESH_SHEET -> colors.sageLeafDeep
    CycleSeason.FULL_BLOOM -> if (colors.isDark) Color(0xFFE6CE8E) else Color(0xFF8C6E2E)
    CycleSeason.SOFT_DUSK -> if (colors.isDark) Color(0xFFD3B8DE) else Color(0xFF7D5C76)
    CycleSeason.CLASSIC -> colors.antiqueBrass
}

fun resolveWheelSubtitle(state: CycleState, irregularMode: Boolean): String = when {
    irregularMode -> "Manual rhythm — pick how today feels below"
    state.isOnPeriod -> "Rest day ${state.cycleDay ?: 1} · take things slow"
    state.cycleDay == null -> "Tap a day below to begin your quiet almanac"
    state.isManualOverride -> "Manual lens · ${state.season.displayName} for today"
    state.isLateLutealPms && state.daysUntilNextPeriod != null -> when (state.daysUntilNextPeriod) {
        0 -> "Rest days may begin gently anytime (approx.)"
        1 -> "~1 day until softer rest days (approx.)"
        else -> "~${state.daysUntilNextPeriod} days until softer rest days (approx.)"
    }
    state.daysUntilNextPeriod != null -> when (state.daysUntilNextPeriod) {
        0 -> "Rest days may begin gently anytime (approx.)"
        1 -> "~1 day until your next rest window (approx.)"
        else -> "~${state.daysUntilNextPeriod} days until your next rest window (approx.)"
    }
    else -> state.season.subtitle
}

/**
 * Hand-drawn brass & watercolor parchment season wheel with zero per-frame allocations,
 * tilt-responsive antique brass foil shimmer, damped needle sweep, and phase-boundary haptics.
 */
@Composable
fun CycleSeasonWheel(
    cycleState: CycleState,
    irregularMode: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val tilt by rememberTiltOffset(enabled = !reducedMotion)

    val cycleLen = cycleState.avgCycleLength.coerceIn(
        CycleCalculator.MIN_CYCLE_LENGTH,
        CycleCalculator.MAX_CYCLE_LENGTH
    )
    val arcs = remember(cycleLen, cycleState.avgPeriodLength) {
        computeSeasonArcs(cycleLen, cycleState.avgPeriodLength)
    }

    val targetDialDeg = remember(cycleState, arcs, cycleLen, irregularMode) {
        when {
            cycleState.isManualOverride -> {
                val arc = arcs.firstOrNull { it.season == cycleState.season }
                if (arc != null) arc.startDeg + arc.sweepDeg * 0.5f else 0f
            }
            irregularMode && cycleState.isOnPeriod -> {
                val arc = arcs.first()
                arc.startDeg + arc.sweepDeg * 0.5f
            }
            cycleState.cycleDay != null && !irregularMode -> {
                val clampedDay = ((cycleState.cycleDay - 1) % cycleLen) + 1
                ((clampedDay - 0.5f) / cycleLen.toFloat()) * 360f
            }
            else -> 0f
        }
    }

    // Animated brass needle sweep (750ms ease-out), instant when reduced motion is active
    val needleAnim = remember { Animatable(0f) }
    var lastCrossedBoundary by remember { mutableIntStateOf(-1) }
    val showNeedle = cycleState.cycleDay != null || cycleState.isManualOverride || cycleState.isOnPeriod

    LaunchedEffect(targetDialDeg, reducedMotion, showNeedle) {
        if (!showNeedle) return@LaunchedEffect
        if (reducedMotion) {
            needleAnim.snapTo(targetDialDeg)
            return@LaunchedEffect
        }
        val fromDeg = if (needleAnim.value == 0f) 0f else needleAnim.value
        lastCrossedBoundary = boundaryIndexForDeg(fromDeg, arcs)
        needleAnim.animateTo(
            targetValue = targetDialDeg,
            animationSpec = tween(durationMillis = 750, easing = DialSweepEasing)
        ) {
            val currentIdx = boundaryIndexForDeg(value, arcs)
            if (currentIdx != lastCrossedBoundary && value > 2f) {
                lastCrossedBoundary = currentIdx
                PaperHaptics.softTick(view, hapticsEnabled)
            }
        }
    }

    val needleAlpha by animateFloatAsState(
        targetValue = if (showNeedle) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 260 else 220),
        label = "needle_alpha"
    )

    val subtitle = remember(cycleState, irregularMode) {
        resolveWheelSubtitle(cycleState, irregularMode)
    }

    val dayStampLabel = when {
        irregularMode && cycleState.isOnPeriod -> "REST DAY"
        irregularMode && cycleState.isManualOverride -> "MANUAL"
        irregularMode -> "TODAY"
        cycleState.cycleDay != null -> "DAY ${cycleState.cycleDay}"
        else -> "UNSET"
    }

    val wheelDesc = "Cycle season wheel showing ${cycleState.season.displayName}, $dayStampLabel. $subtitle"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = wheelDesc },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 264.dp)
                .fillMaxWidth(0.76f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            // Layer 1: Cached watercolor quadrants, engraved brass bezel & radial day ticks
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .foilShimmer(
                        tiltX = tilt.x,
                        tiltY = tilt.y,
                        highlightColor = colors.brassHighlight,
                        enabled = !reducedMotion
                    )
                    .drawWithCache {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val minDim = size.minDimension
                        val outerR = minDim * 0.485f
                        val bezelThickness = minDim * 0.036f
                        val watercolorOuterR = outerR - bezelThickness * 0.55f
                        val watercolorInnerR = minDim * 0.255f
                        val tickOuterR = outerR - bezelThickness * 0.9f
                        val tickInnerR = tickOuterR - minDim * 0.032f
                        val boundaryTickInnerR = tickOuterR - minDim * 0.056f

                        val sectorSize = Size(watercolorOuterR * 2f, watercolorOuterR * 2f)
                        val sectorTopLeft = Offset(cx - watercolorOuterR, cy - watercolorOuterR)

                        val brassRingBrush = Brush.sweepGradient(
                            colors = listOf(
                                colors.brassShadow,
                                colors.brassHighlight,
                                colors.antiqueBrass,
                                colors.brassShadow,
                                colors.brassHighlight,
                                colors.antiqueBrass,
                                colors.brassShadow
                            ),
                            center = Offset(cx, cy)
                        )

                        val basePlateColor = if (colors.isDark) Color(0xFF2B2420) else Color(0xFFF6EFE5)
                        val washAlphaBase = if (colors.isDark) 0.28f else 0.34f
                        val washAlphaActive = if (colors.isDark) 0.48f else 0.56f
                        val tickColor = colors.inkMuted.copy(alpha = if (colors.isDark) 0.48f else 0.42f)
                        val boundaryColor = colors.antiqueBrass.copy(alpha = 0.78f)

                        // Precompute watercolor fills for each arc
                        val sectorColors = arcs.map { spec ->
                            val tint = resolveSeasonWashColor(spec.season, colors)
                            val active = spec.season == cycleState.season && cycleState.season != CycleSeason.CLASSIC
                            tint.copy(alpha = if (active) washAlphaActive else washAlphaBase)
                        }

                        // Precompute radial day tick coordinates
                        data class TickSegment(val start: Offset, val end: Offset, val isBoundary: Boolean)
                        val boundaryAngles = arcs.map { it.startDeg }
                        val ticks = buildList {
                            for (dayIdx in 0 until cycleLen) {
                                val deg = (dayIdx.toFloat() / cycleLen.toFloat()) * 360f
                                val rad = ((deg - 90f) * PI / 180.0)
                                val cosA = cos(rad).toFloat()
                                val sinA = sin(rad).toFloat()
                                val isBoundary = boundaryAngles.any { kotlin.math.abs(it - deg) < (180f / cycleLen) }
                                val inner = if (isBoundary) boundaryTickInnerR else tickInnerR
                                add(
                                    TickSegment(
                                        start = Offset(cx + cosA * inner, cy + sinA * inner),
                                        end = Offset(cx + cosA * tickOuterR, cy + sinA * tickOuterR),
                                        isBoundary = isBoundary
                                    )
                                )
                            }
                        }

                        // Precompute divider lines between quadrants
                        val dividers = arcs.map { spec ->
                            val rad = ((spec.startDeg - 90f) * PI / 180.0)
                            val cosA = cos(rad).toFloat()
                            val sinA = sin(rad).toFloat()
                            Offset(cx + cosA * watercolorInnerR, cy + sinA * watercolorInnerR) to
                                Offset(cx + cosA * watercolorOuterR, cy + sinA * watercolorOuterR)
                        }

                        onDrawBehind {
                            // Subtle contact shadow plate
                            drawCircle(
                                color = colors.shadowUmber.copy(alpha = if (colors.isDark) 0.42f else 0.14f),
                                radius = outerR,
                                center = Offset(cx, cy + 3.dp.toPx())
                            )
                            // Parchment base disc
                            drawCircle(
                                color = basePlateColor,
                                radius = outerR,
                                center = Offset(cx, cy)
                            )

                            // Soft watercolor seasonal quadrants
                            arcs.forEachIndexed { idx, spec ->
                                drawArc(
                                    color = sectorColors[idx],
                                    startAngle = spec.startDeg - 90f,
                                    sweepAngle = spec.sweepDeg,
                                    useCenter = true,
                                    topLeft = sectorTopLeft,
                                    size = sectorSize
                                )
                            }

                            // Gentle inner highlight halo around medallion edge
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        colors.shadowUmber.copy(alpha = 0.12f)
                                    ),
                                    center = Offset(cx, cy),
                                    radius = watercolorInnerR * 1.16f
                                ),
                                radius = watercolorInnerR * 1.16f,
                                center = Offset(cx, cy)
                            )

                            // Delicate phase dividers
                            dividers.forEach { (start, end) ->
                                drawLine(
                                    color = colors.cardstockPrimary.copy(alpha = 0.65f),
                                    start = start,
                                    end = end,
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Perimeter radial day tick marks
                            ticks.forEach { seg ->
                                drawLine(
                                    color = if (seg.isBoundary) boundaryColor else tickColor,
                                    start = seg.start,
                                    end = seg.end,
                                    strokeWidth = if (seg.isBoundary) 1.7.dp.toPx() else 1.0.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Outer engraved antique brass bezel rings
                            drawCircle(
                                brush = brassRingBrush,
                                radius = outerR,
                                center = Offset(cx, cy),
                                style = Stroke(width = bezelThickness)
                            )
                            drawCircle(
                                color = colors.brassHighlight.copy(alpha = 0.55f),
                                radius = outerR - bezelThickness * 0.55f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 0.9.dp.toPx())
                            )
                            drawCircle(
                                color = colors.brassShadow.copy(alpha = 0.45f),
                                radius = outerR + bezelThickness * 0.35f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 0.9.dp.toPx())
                            )
                        }
                    }
            )

            // Layer 2: Center ivory deckled medallion with botanical & day stamp
            Box(
                modifier = Modifier
                    .fillMaxSize(0.56f)
                    .paperElevationShadow(elevationDp = 4.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(colors.cardstockPrimary)
                    .paperFiberGrain(seed = 819)
                    .border(1.1.dp, colors.antiqueBrass.copy(alpha = 0.52f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = Triple(cycleState.season, dayStampLabel, cycleState.season.displayName),
                    transitionSpec = {
                        fadeIn(tween(260)) togetherWith fadeOut(tween(200))
                    },
                    label = "wheel_center_medallion"
                ) { (season, stamp, label) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        PressedBotanical(
                            kind = resolveSeasonBotanical(season),
                            size = 38.dp,
                            tint = resolveSeasonAccentInk(season, colors)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stamp,
                            style = typo.stampMono.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
                            color = colors.antiqueBrass,
                            maxLines = 1,
                            modifier = Modifier.testTag("wheel_day_stamp")
                        )
                        Text(
                            text = label,
                            style = typo.cardCover.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("wheel_season_label")
                        )
                    }
                }
            }

            // Layer 3: Animated thin pointed antique brass dial needle sweeping clockwise
            if (needleAlpha > 0.01f) {
                val needlePath = remember { Path() }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("wheel_brass_needle")
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = size.minDimension * 0.485f
                    val tipR = outerR - size.minDimension * 0.012f
                    val baseR = size.minDimension * 0.28f
                    val halfW = 4.6.dp.toPx()

                    rotate(degrees = needleAnim.value, pivot = Offset(cx, cy)) {
                        needlePath.reset()
                        needlePath.moveTo(cx, cy - tipR)
                        needlePath.lineTo(cx + halfW, cy - baseR)
                        needlePath.lineTo(cx, cy - baseR + 5.dp.toPx())
                        needlePath.lineTo(cx - halfW, cy - baseR)
                        needlePath.close()

                        // Subtle shadow under pointer
                        drawPath(
                            path = needlePath,
                            color = colors.shadowUmber.copy(alpha = 0.26f * needleAlpha)
                        )
                        drawPath(
                            path = needlePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.brassHighlight.copy(alpha = needleAlpha),
                                    colors.antiqueBrass.copy(alpha = needleAlpha),
                                    colors.brassShadow.copy(alpha = needleAlpha)
                                ),
                                startY = cy - tipR,
                                endY = cy - baseR
                            )
                        )
                        drawCircle(
                            color = colors.brassHighlight.copy(alpha = needleAlpha),
                            radius = 3.6.dp.toPx(),
                            center = Offset(cx, cy - tipR + 5.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = subtitle,
            style = typo.bodyUi.copy(
                fontSize = 13.sp,
                fontStyle = FontStyle.Italic
            ),
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .testTag("wheel_subtitle_text")
        )
    }
}

private fun boundaryIndexForDeg(deg: Float, arcs: List<SeasonArcSpec>): Int {
    val norm = ((deg % 360f) + 360f) % 360f
    return arcs.indexOfFirst { norm >= it.startDeg && norm < it.startDeg + it.sweepDeg }.coerceAtLeast(0)
}
