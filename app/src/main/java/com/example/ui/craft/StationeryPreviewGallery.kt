package com.example.ui.craft

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ui.motion.DoubleSidedFoldBox
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.foilShimmer
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.PaperStudioTheme
import com.example.ui.theme.paperDeskBackdrop

/**
 * Acceptance gallery showcasing Daylight & Lamplight palettes, all die-cut shapes,
 * wax seals, pressed botanicals, silk ribbon slider, and double-sided hinge flip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StationeryDesignGallery() {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    var waxCracked by remember { mutableStateOf(false) }
    var twineUntied by remember { mutableStateOf(false) }
    var sliderVal by remember { mutableIntStateOf(6) }
    var flipped by remember { mutableStateOf(false) }
    val flipDeg by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = PaperMotionSpecs.FlapHingeSpring,
        label = "gallery_flip"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .paperDeskBackdrop()
            .paperFiberGrain()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Paperfold Stationery", style = typo.displayTitle, color = colors.inkPrimary)
        Text("Quiet, warm, tactile craft tokens.", style = typo.handwrittenAccent, color = colors.inkSecondary)

        // Wax seals row
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            WaxSealButton(colors.waxBotanicalSage, onClick = { waxCracked = !waxCracked }, isCracked = waxCracked)
            WaxSealButton(colors.waxOxbloodRose, icon = Icons.Rounded.Favorite, onClick = {})
            WaxSealButton(colors.waxSlateInk, icon = Icons.Rounded.Spa, onClick = {})
            WaxSealButton(colors.waxOchreClay, onClick = {})
        }

        // Die-cut shapes gallery
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = DeckledEdgeShape(seed = 21),
                color = colors.cardstockPrimary,
                modifier = Modifier
                    .size(width = 140.dp, height = 74.dp)
                    .paperElevationShadow(4.dp, shape = DeckledEdgeShape(seed = 21))
                    .paperFiberGrain()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Deckled", style = typo.stampMono, color = colors.inkSecondary)
                }
            }
            Surface(
                shape = PerforatedTicketShape(),
                color = colors.cardstockKraft,
                modifier = Modifier
                    .size(width = 140.dp, height = 74.dp)
                    .paperElevationShadow(3.dp, shape = PerforatedTicketShape())
                    .paperFiberGrain()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Ticket", style = typo.stampMono, color = colors.inkPrimary)
                }
            }
            Surface(
                shape = PostageStampShape(),
                color = colors.cardstockSecondary,
                modifier = Modifier
                    .size(74.dp)
                    .paperElevationShadow(3.dp, shape = PostageStampShape())
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("STAMP", style = typo.stampMono, color = colors.waxOxbloodRose)
                }
            }
            Surface(
                shape = TornSlipShape(seed = 7),
                color = colors.cardstockPrimary,
                modifier = Modifier
                    .size(width = 140.dp, height = 74.dp)
                    .paperElevationShadow(3.dp, shape = TornSlipShape(seed = 7))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Torn Slip", style = typo.stampMono, color = colors.inkSecondary)
                }
            }
        }

        // Pressed botanicals & hardware
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PressedBotanical(BotanicalKind.Eucalyptus, tint = colors.sageLeafDeep)
            PressedBotanical(BotanicalKind.Lavender, tint = colors.dustySlateDeep)
            PressedBotanical(BotanicalKind.Chamomile, tint = colors.sageLeafDeep)
            PressedBotanical(BotanicalKind.OliveLeaf, tint = colors.sageLeafDeep)
            PressedBotanical(BotanicalKind.WildRosePetal, tint = colors.dustyRoseDeep)
            PressedBotanical(BotanicalKind.FernFrond, tint = colors.sageLeafDeep)
        }

        // Washi tape, twine & ink stamps
        Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardstockPrimary,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth().stitchedBorder()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RubberInkStamp("Calm", inkColor = colors.sageLeafDeep)
                        RubberInkStamp("Clarity", inkColor = colors.dustySlateDeep, rotationDegrees = 1.5f)
                        BrassBrad()
                        BrassEyelet()
                    }
                    TwineRibbon(
                        isUntied = twineUntied,
                        modifier = Modifier.clickable { twineUntied = !twineUntied }
                    )
                    SilkRibbonSlider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        ribbonColor = colors.dustySlate
                    )
                }
            }
            WashiTapeStrip(
                color = colors.dustyRose,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 18.dp)
            )
        }

        // Sample double-sided hinge flip with crease overlay & foil shimmer
        DoubleSidedFoldBox(
            rotationY = flipDeg,
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clickable { flipped = !flipped },
            front = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.sageLeaf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .foldCreaseOverlay(progress = flipDeg / 180f, isVertical = true, isValley = true)
                        .foilShimmer(0.2f, 0.1f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Tap to flip front → back", style = typo.cardCover, color = colors.cardstockPrimary)
                    }
                }
            },
            back = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardstockPrimary,
                    border = BorderStroke(1.dp, colors.sageLeafDeep),
                    modifier = Modifier.fillMaxWidth().height(96.dp).paperFiberGrain()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Backside stays crisp & un-mirrored", style = typo.bodyWarm, color = colors.inkPrimary)
                    }
                }
            }
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Preview(name = "Daylight Desk", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
private fun DaylightGalleryPreview() {
    PaperStudioTheme(darkTheme = false) {
        StationeryDesignGallery()
    }
}

@Preview(name = "Lamplight Desk", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
private fun LamplightGalleryPreview() {
    PaperStudioTheme(darkTheme = true) {
        StationeryDesignGallery()
    }
}
