package com.example.ui.music

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.music.MusicCatalogItem
import com.example.data.music.MusicPlayerState
import com.example.data.music.MusicSource
import com.example.data.music.RecordSleeveTarget
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpNextQueueSheet(
    playerState: MusicPlayerState,
    upNextQueue: List<MusicCatalogItem>,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlayQueuedItem: (Int) -> Unit,
    onRemoveQueuedItem: (Int) -> Unit,
    onClearQueue: () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardstockPrimary,
        contentColor = colors.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .testTag("up_next_queue_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RubberInkStamp(
                        text = "Queue Pull-Out Slip",
                        inkColor = colors.antiqueBrass,
                        rotationDegrees = -1.0f
                    )
                    Text(
                        text = "Up Next",
                        style = typo.cardCover.copy(fontSize = 24.sp),
                        color = colors.inkPrimary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (upNextQueue.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                PaperHaptics.softTick(view, hapticsEnabled)
                                onClearQueue()
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Clear", style = typo.stampMono.copy(fontSize = 10.sp), color = colors.waxOxbloodRose)
                        }
                    }
                    IconButton(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("queue_sheet_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close Up Next queue",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Currently spinning slip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.cardstockSecondary.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.waxOxbloodRose.copy(alpha = 0.14f))
                            .border(1.dp, colors.antiqueBrass.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.QueueMusic,
                            contentDescription = null,
                            tint = colors.waxOxbloodRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (playerState.isPlaying) "NOW SPINNING · ${playerState.source.name}" else "ON PLATTER",
                            style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 0.8.sp),
                            color = colors.antiqueBrass
                        )
                        Text(
                            text = playerState.title.ifBlank { "No record on platter yet" },
                            style = typo.bodyWarm.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (playerState.artist.isNotBlank()) {
                            Text(
                                text = playerState.artist,
                                style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (upNextQueue.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardstockSecondary.copy(alpha = 0.45f),
                    border = BorderStroke(0.8.dp, colors.ruledLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (playerState.source == MusicSource.SPOTIFY) {
                            "Tracks you add with + Queue appear here and are queued straight to Spotify."
                        } else {
                            "No tracks queued next yet — tap + on any song in Crate, Search, Library, or Local to tuck it here."
                        },
                        style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    itemsIndexed(upNextQueue, key = { idx, item -> "${idx}_${item.uri}" }) { idx, item ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        PaperHaptics.softTick(view, hapticsEnabled)
                                        onPlayQueuedItem(idx)
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "%02d".format(idx + 1),
                                    style = typo.stampMono.copy(fontSize = 10.sp),
                                    color = colors.inkMuted
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = typo.bodyWarm.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        PaperHaptics.softTick(view, hapticsEnabled)
                                        onRemoveQueuedItem(idx)
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Remove ${item.title} from Up Next",
                                        tint = colors.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = colors.ruledLine, thickness = 0.75.dp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordSleeveSheet(
    target: RecordSleeveTarget,
    tracks: List<MusicCatalogItem>,
    isLoading: Boolean,
    errorMessage: String?,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlayUri: (String) -> Unit,
    onPlayCatalogItem: (MusicCatalogItem) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val title = when (target) {
        is RecordSleeveTarget.Album -> target.item.title
        is RecordSleeveTarget.Artist -> target.artistName
    }
    val subtitle = when (target) {
        is RecordSleeveTarget.Album -> target.item.subtitle.ifBlank { "Album Record Sleeve" }
        is RecordSleeveTarget.Artist -> "Artist Crate · Top Selections"
    }
    val artwork = when (target) {
        is RecordSleeveTarget.Album -> target.item.artworkUrl
        is RecordSleeveTarget.Artist -> target.seedArtworkUrl
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardstockPrimary,
        contentColor = colors.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .testTag("record_sleeve_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(colors.cardstockSecondary, colors.dustyRose.copy(alpha = 0.25f))
                            )
                        )
                        .border(1.dp, colors.antiqueBrass.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .paperFiberGrain(seed = title.hashCode()),
                    contentAlignment = Alignment.Center
                ) {
                    PressedBotanical(
                        kind = BotanicalKind.OliveLeaf,
                        tint = colors.antiqueBrass.copy(alpha = 0.6f),
                        modifier = Modifier.size(34.dp)
                    )
                    if (!artwork.isNullOrBlank()) {
                        AsyncImage(
                            model = artwork,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    RubberInkStamp(
                        text = if (target is RecordSleeveTarget.Album) "Record Sleeve" else "Artist Crate",
                        inkColor = colors.antiqueBrass,
                        rotationDegrees = -0.8f
                    )
                    Text(
                        text = title,
                        style = typo.cardCover.copy(fontSize = 20.sp),
                        color = colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("sleeve_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close record sleeve",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (target is RecordSleeveTarget.Album) {
                Button(
                    onClick = {
                        PaperHaptics.claspClick(view, hapticsEnabled)
                        onPlayUri(target.item.uri)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.waxOxbloodRose,
                        contentColor = Color(0xFFFAF6F0)
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.Album, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Spin Whole Record", style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold))
                }
            }

            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = colors.antiqueBrass,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                }

                !errorMessage.isNullOrBlank() -> Text(
                    text = errorMessage,
                    style = typo.bodyUi.copy(fontSize = 13.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary
                )

                tracks.isEmpty() -> Text(
                    text = "No individual tracks returned right now.",
                    style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkMuted
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    itemsIndexed(tracks, key = { idx, t -> "${idx}_${t.uri}" }) { idx, track ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        PaperHaptics.softTick(view, hapticsEnabled)
                                        onPlayCatalogItem(track)
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "%02d".format(idx + 1),
                                    style = typo.stampMono.copy(fontSize = 9.5.sp),
                                    color = colors.inkMuted
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = typo.bodyWarm.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.subtitle.ifBlank { subtitle },
                                        style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        PaperHaptics.softTick(view, hapticsEnabled)
                                        onEnqueueItem(track)
                                    }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.PlaylistAdd,
                                        contentDescription = "Add ${track.title} to Up Next",
                                        tint = colors.antiqueBrass,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Play ${track.title}",
                                    tint = colors.waxOxbloodRose,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            HorizontalDivider(color = colors.ruledLine, thickness = 0.75.dp)
                        }
                    }
                }
            }
        }
    }
}
