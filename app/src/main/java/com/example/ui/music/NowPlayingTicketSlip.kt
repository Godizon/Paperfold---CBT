package com.example.ui.music

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.music.MusicPlayerState
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio

@Composable
internal fun NowPlayingTicketSlip(
    visible: Boolean,
    playerState: MusicPlayerState,
    hapticsEnabled: Boolean,
    onOpenTurntable: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    val titleText = playerState.title.ifBlank { "Quiet Ambience" }
    val artistText = playerState.artist.ifBlank { "Paperfold Sound" }

    AnimatedVisibility(
        visible = visible && (playerState.isPlaying || playerState.title.isNotBlank()),
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier
    ) {
        Surface(
            onClick = {
                PaperHaptics.paperSelect(view, hapticsEnabled)
                onOpenTurntable()
            },
            shape = RoundedCornerShape(14.dp),
            color = colors.cardstockPrimary,
            border = BorderStroke(1.2.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .paperElevationShadow(elevationDp = 6.dp, shape = RoundedCornerShape(14.dp))
                .stitchedBorder(
                    color = colors.inkMuted.copy(alpha = 0.28f),
                    insetDp = 4.dp,
                    cornerRadiusDp = 10.dp,
                    strokeWidthDp = 0.8.dp
                )
                .testTag("now_playing_ticket_slip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VinylDisc(
                    isPlaying = playerState.isPlaying,
                    albumArtBitmap = playerState.albumArtBitmap,
                    size = 32.dp
                )

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (playerState.isPlaying) colors.waxOxbloodRose else colors.inkMuted)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            style = typo.cardCover.copy(fontSize = 13.5.sp),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = artistText,
                            style = typo.bodyUi.copy(fontSize = 10.5.sp),
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            PaperHaptics.claspClick(view, hapticsEnabled)
                            onTogglePlayPause()
                        },
                        modifier = Modifier.size(36.dp).testTag("slip_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            onSkipNext()
                        },
                        modifier = Modifier.size(36.dp).testTag("slip_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next Track",
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp).testTag("slip_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss Mini Player",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
