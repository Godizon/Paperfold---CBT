package com.example.ui.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.craft.BrassBrad
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.launch

/**
 * Signature Pop-Up Paper Balance Scale for Exercise 2 (Panel 4).
 * - Hinges upright from flat (rotationX: 90° -> 0°) on pager settle with PopUpRiseSpring.
 * - Pivots on a real BrassBrad with twin hanging kraft (For) and sage (Against) paper pans.
 * - Tilts realistically using damped pendulum physics (capped at ±16°) when entries change.
 * - Drops a tiny animated paper slip into the matching pan on each addition.
 */
@Composable
fun PaperBalanceScale(
    leftCount: Int,
    rightCount: Int,
    settleProgress: Float,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    // Pop-up hinge standing upright from flat as panel settles
    val standUpAngle by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else (1f - settleProgress.coerceIn(0f, 1f)) * 90f,
        animationSpec = PaperMotionSpecs.PopUpRiseSpring,
        label = "scale_popup_rx"
    )

    // Heavier side dips down accurately: more left -> negative angle (left down), more right -> positive angle (right down)
    val targetTiltDeg = ((rightCount - leftCount) * 5.8f).coerceIn(-16f, 16f)
    val beamAngle by animateFloatAsState(
        targetValue = targetTiltDeg,
        animationSpec = if (reducedMotion) tween(180)
        else spring(dampingRatio = 0.38f, stiffness = 135f), // ~650ms damped pendulum settle
        label = "balance_beam_tilt"
    )

    // Track additions to drop a mini slip into the corresponding pan
    var prevLeft by remember { mutableIntStateOf(leftCount) }
    var prevRight by remember { mutableIntStateOf(rightCount) }
    var dropSide by remember { mutableStateOf<Int?>(null) } // -1 left, 1 right
    val dropAnim = remember { Animatable(0f) }

    LaunchedEffect(leftCount, rightCount) {
        val addedLeft = leftCount > prevLeft
        val addedRight = rightCount > prevRight
        prevLeft = leftCount
        prevRight = rightCount
        if ((addedLeft || addedRight) && !reducedMotion) {
            dropSide = if (addedLeft) -1 else 1
            dropAnim.snapTo(0f)
            launch {
                dropAnim.animateTo(1f, tween(340, easing = PaperMotionSpecs.EnvelopeSlideEase))
                dropSide = null
            }
        }
    }

    val shadowSpread = (settleProgress.coerceIn(0f, 1f) * 0.16f).coerceIn(0.04f, 0.18f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp)
            .graphicsLayer {
                this.cameraDistance = cameraDistance
                transformOrigin = TransformOrigin(0.5f, 0.92f)
                rotationX = standUpAngle
            }
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardstockSecondary.copy(alpha = 0.72f))
            .paperFiberGrain()
            .border(1.dp, colors.hairline, RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val baseY = size.height - 22.dp.toPx()
            val pivotY = size.height * 0.36f
            val armHalf = size.width * 0.32f

            // Grounded dual contact shadow under stand
            drawOval(
                color = colors.shadowUmber.copy(alpha = shadowSpread),
                topLeft = Offset(cx - 56.dp.toPx(), baseY - 4.dp.toPx()),
                size = Size(112.dp.toPx(), 10.dp.toPx())
            )

            // Die-cut triangular cardstock fulcrum stand
            val stand = Path().apply {
                moveTo(cx, pivotY - 4.dp.toPx())
                lineTo(cx - 24.dp.toPx(), baseY)
                lineTo(cx + 24.dp.toPx(), baseY)
                close()
            }
            drawPath(stand, color = colors.cardstockKraft)
            drawPath(stand, color = colors.brassShadow.copy(alpha = 0.55f), style = Stroke(1.3.dp.toPx()))
            // Inner highlight ridge
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(cx, pivotY + 2.dp.toPx()),
                end = Offset(cx - 8.dp.toPx(), baseY - 2.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            // Rotating layered paper beam & hanging pans
            rotate(degrees = beamAngle, pivot = Offset(cx, pivotY)) {
                val leftTip = Offset(cx - armHalf, pivotY)
                val rightTip = Offset(cx + armHalf, pivotY)
                val cordLen = 28.dp.toPx()

                // Shadow beam offset slightly down-right
                drawLine(
                    color = colors.shadowUmber.copy(alpha = 0.14f),
                    start = leftTip + Offset(0f, 3.dp.toPx()),
                    end = rightTip + Offset(0f, 3.dp.toPx()),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Main wooden/cardstock balance beam
                drawLine(
                    color = colors.inkSecondary,
                    start = leftTip,
                    end = rightTip,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Hanging twin cotton strings (Left: For / Kraft)
                drawLine(colors.inkMuted, leftTip, Offset(leftTip.x - 18.dp.toPx(), leftTip.y + cordLen), 1.2.dp.toPx())
                drawLine(colors.inkMuted, leftTip, Offset(leftTip.x + 18.dp.toPx(), leftTip.y + cordLen), 1.2.dp.toPx())
                // Left kraft pan + stacked paper slips matching count
                val leftPanY = leftTip.y + cordLen
                drawRoundRect(
                    color = colors.kraftAccent,
                    topLeft = Offset(leftTip.x - 28.dp.toPx(), leftPanY),
                    size = Size(56.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                repeat(leftCount.coerceAtMost(5)) { idx ->
                    drawRoundRect(
                        color = colors.cardstockPrimary,
                        topLeft = Offset(leftTip.x - 18.dp.toPx() + (idx % 2) * 2f, leftPanY - (idx + 1) * 4.5.dp.toPx()),
                        size = Size(34.dp.toPx(), 4.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.hairline,
                        topLeft = Offset(leftTip.x - 18.dp.toPx() + (idx % 2) * 2f, leftPanY - (idx + 1) * 4.5.dp.toPx()),
                        size = Size(34.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(0.6.dp.toPx())
                    )
                }

                // Hanging twin cotton strings (Right: Against / Sage)
                drawLine(colors.inkMuted, rightTip, Offset(rightTip.x - 18.dp.toPx(), rightTip.y + cordLen), 1.2.dp.toPx())
                drawLine(colors.inkMuted, rightTip, Offset(rightTip.x + 18.dp.toPx(), rightTip.y + cordLen), 1.2.dp.toPx())
                // Right sage pan + stacked paper slips matching count
                val rightPanY = rightTip.y + cordLen
                drawRoundRect(
                    color = colors.sageLeaf,
                    topLeft = Offset(rightTip.x - 28.dp.toPx(), rightPanY),
                    size = Size(56.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                repeat(rightCount.coerceAtMost(5)) { idx ->
                    drawRoundRect(
                        color = colors.cardstockPrimary,
                        topLeft = Offset(rightTip.x - 18.dp.toPx() - (idx % 2) * 2f, rightPanY - (idx + 1) * 4.5.dp.toPx()),
                        size = Size(34.dp.toPx(), 4.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.sageLeafDeep.copy(alpha = 0.5f),
                        topLeft = Offset(rightTip.x - 18.dp.toPx() - (idx % 2) * 2f, rightPanY - (idx + 1) * 4.5.dp.toPx()),
                        size = Size(34.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(0.6.dp.toPx())
                    )
                }
            }

            // Dropping mini slip animation on new addition
            dropSide?.let { side ->
                val targetX = if (side < 0) cx - armHalf else cx + armHalf
                val slipY = 10.dp.toPx() + dropAnim.value * 56.dp.toPx()
                drawRoundRect(
                    color = if (side < 0) colors.cardstockKraft else colors.sageLeaf,
                    topLeft = Offset(targetX - 10.dp.toPx(), slipY),
                    size = Size(20.dp.toPx(), 6.dp.toPx()),
                    alpha = (1f - dropAnim.value * 0.6f).coerceIn(0f, 1f)
                )
            }
        }

        // Real metallic BrassBrad pivot mounted cleanly at center fulcrum
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 40.dp)
        ) {
            BrassBrad(size = 14.dp)
        }

        // Crisp count labels along the bottom edge
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "FOR · $leftCount",
                style = typo.stampMono.copy(fontSize = 9.5.sp),
                color = colors.inkSecondary
            )
            Text(
                text = "AGAINST · $rightCount",
                style = typo.stampMono.copy(fontSize = 9.5.sp),
                color = colors.sageLeafDeep
            )
        }
    }
}
