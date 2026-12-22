package com.example.ui.music

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.music.AmbientTrack
import com.example.data.music.CatalogItemType
import com.example.data.music.LocalAudioTrack
import com.example.data.music.MoodQuickStamp
import com.example.data.music.MusicCatalogItem
import com.example.data.music.RecordCrateState
import com.example.data.music.RecordSleeveTarget
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio

val PaperfoldMoodQuickStamps: List<MoodQuickStamp> = listOf(
    MoodQuickStamp(
        id = "soft_and_slow",
        label = "Soft & Slow",
        query = "soft slow acoustic warm indie",
        rotationDeg = -1.2f
    ),
    MoodQuickStamp(
        id = "rainy_evening",
        label = "Rainy Evening",
        query = "rainy evening cozy lofi jazz",
        rotationDeg = 0.8f
    ),
    MoodQuickStamp(
        id = "need_a_hug",
        label = "Need a Hug",
        query = "gentle comforting acoustic folk",
        rotationDeg = -0.9f
    ),
    MoodQuickStamp(
        id = "quiet_focus",
        label = "Quiet Focus",
        query = "calm solo piano ambient instrumental",
        rotationDeg = 1.0f
    ),
    MoodQuickStamp(
        id = "golden_walk",
        label = "Golden Walk",
        query = "warm golden hour indie folk",
        rotationDeg = -0.7f
    ),
    MoodQuickStamp(
        id = "liked",
        label = "Liked",
        query = "warm acoustic",
        preferLiked = true,
        rotationDeg = 0.9f
    )
)

@Composable
fun RecordCrateView(
    crateState: RecordCrateState,
    localTracks: List<LocalAudioTrack>,
    ambientTrack: AmbientTrack,
    isSpotifyConfigured: Boolean,
    isSpotifyAuthorized: Boolean,
    hapticsEnabled: Boolean,
    onMoodStampClick: (MoodQuickStamp) -> Unit,
    onPlayCatalogItem: (MusicCatalogItem) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit,
    onSaveToLibrary: (MusicCatalogItem) -> Unit,
    onOpenPlaylist: (MusicCatalogItem) -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit,
    onSelectAmbient: (AmbientTrack) -> Unit,
    onRefreshCrate: () -> Unit,
    onConnectSpotify: () -> Unit,
    onSwitchTabToLocal: () -> Unit,
    onSwitchTabToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("record_crate_view"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1-Tap Mood Quick-Play Stamps
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RubberInkStamp(
                    text = "Spin by Mood",
                    inkColor = colors.inkSecondary,
                    rotationDegrees = -0.8f
                )
                if (isSpotifyConfigured && isSpotifyAuthorized) {
                    IconButton(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            onRefreshCrate()
                        },
                        modifier = Modifier.testTag("crate_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh crate",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.testTag("crate_mood_stamps_row")
            ) {
                items(PaperfoldMoodQuickStamps, key = { it.id }) { stamp ->
                    Surface(
                        onClick = {
                            PaperHaptics.claspClick(view, hapticsEnabled)
                            onMoodStampClick(stamp)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.cardstockSecondary.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            if (stamp.preferLiked) colors.waxOxbloodRose.copy(alpha = 0.7f)
                            else colors.antiqueBrass.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .graphicsLayer { rotationZ = stamp.rotationDeg }
                            .testTag("mood_stamp_${stamp.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stamp.label.uppercase(),
                                style = typo.stampMono.copy(
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (stamp.preferLiked) colors.waxOxbloodRose else colors.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (crateState.isLoading) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = colors.antiqueBrass,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Flipping through your record crate...",
                    style = typo.bodyWarm.copy(fontSize = 13.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary
                )
            }
        }

        if (crateState.needsTopReadReconnect && isSpotifyConfigured) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.cardstockSecondary.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Reconnect Spotify once to unlock On Repeat & artist picks.",
                        style = typo.bodyUi.copy(fontSize = 12.5.sp),
                        color = colors.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            onConnectSpotify()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.antiqueBrass),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Reconnect", style = typo.stampMono.copy(fontSize = 9.sp), color = colors.inkPrimary)
                    }
                }
            }
        }

        // Shelf 1: Recently Spun (Room offline memory + Spotify recents)
        if (crateState.recentlySpun.isNotEmpty()) {
            CrateShelfHeader(title = "Recently Spun", subtitle = "Last 20 pressed locally")
            AlbumSleeveShelfRow(
                items = crateState.recentlySpun,
                badgeForItem = { "RECENT" },
                hapticsEnabled = hapticsEnabled,
                onPlay = onPlayCatalogItem,
                onEnqueue = onEnqueueItem,
                onSaveToLibrary = onSaveToLibrary,
                onOpenPlaylist = onOpenPlaylist,
                onInspectSleeve = onInspectSleeve,
                testTagPrefix = "recent"
            )
        }

        // Shelf 2: Picked for You (Spotify Native ContentApi)
        if (crateState.pickedForYou.isNotEmpty()) {
            CrateShelfHeader(title = "Picked for You", subtitle = "From Spotify Home")
            AlbumSleeveShelfRow(
                items = crateState.pickedForYou,
                badgeForItem = { item ->
                    when (item.type) {
                        CatalogItemType.PLAYLIST -> "PLAYLIST"
                        CatalogItemType.ALBUM -> "ALBUM"
                        else -> "PICKED"
                    }
                },
                hapticsEnabled = hapticsEnabled,
                onPlay = onPlayCatalogItem,
                onEnqueue = onEnqueueItem,
                onSaveToLibrary = onSaveToLibrary,
                onOpenPlaylist = onOpenPlaylist,
                onInspectSleeve = onInspectSleeve,
                testTagPrefix = "picked"
            )
        }

        // Shelf 3: On Repeat (/v1/me/top/tracks?time_range=short_term)
        if (crateState.onRepeatTracks.isNotEmpty()) {
            CrateShelfHeader(title = "On Repeat", subtitle = "Recent favorites")
            AlbumSleeveShelfRow(
                items = crateState.onRepeatTracks,
                badgeForItem = { "REPEAT" },
                hapticsEnabled = hapticsEnabled,
                onPlay = onPlayCatalogItem,
                onEnqueue = onEnqueueItem,
                onSaveToLibrary = onSaveToLibrary,
                onOpenPlaylist = onOpenPlaylist,
                onInspectSleeve = onInspectSleeve,
                testTagPrefix = "repeat"
            )
        }

        // Shelf 4: Because You Love [Top Artist]
        val artistName = crateState.favoriteArtistName
        if (!artistName.isNullOrBlank() && crateState.moreLikeArtistTracks.isNotEmpty()) {
            CrateShelfHeader(
                title = "More Like $artistName",
                subtitle = "Tap artist sleeve for more",
                onActionLabel = "Explore",
                onActionClick = { onInspectSleeve(RecordSleeveTarget.Artist(artistName)) }
            )
            AlbumSleeveShelfRow(
                items = crateState.moreLikeArtistTracks,
                badgeForItem = { "SUGGESTED" },
                hapticsEnabled = hapticsEnabled,
                onPlay = onPlayCatalogItem,
                onEnqueue = onEnqueueItem,
                onSaveToLibrary = onSaveToLibrary,
                onOpenPlaylist = onOpenPlaylist,
                onInspectSleeve = onInspectSleeve,
                testTagPrefix = "artist"
            )
        }

        // Shelf 5: Liked Records & Playlists quick-jump
        if (crateState.playlistsPreview.isNotEmpty() || crateState.likedPreview.isNotEmpty()) {
            val combined = (crateState.playlistsPreview.take(4) + crateState.likedPreview.take(6))
                .distinctBy { it.uri }
            CrateShelfHeader(
                title = "Liked & Playlists",
                subtitle = "Quick crate",
                onActionLabel = "See All",
                onActionClick = onSwitchTabToLibrary
            )
            AlbumSleeveShelfRow(
                items = combined,
                badgeForItem = { if (it.type == CatalogItemType.PLAYLIST) "PLAYLIST" else "LIKED" },
                hapticsEnabled = hapticsEnabled,
                onPlay = onPlayCatalogItem,
                onEnqueue = onEnqueueItem,
                onSaveToLibrary = onSaveToLibrary,
                onOpenPlaylist = onOpenPlaylist,
                onInspectSleeve = onInspectSleeve,
                testTagPrefix = "liked_pl"
            )
        }

        // Offline Local Mixtape & Cozy Ambience shelves (always calm and ready)
        if (localTracks.isNotEmpty()) {
            CrateShelfHeader(
                title = "Local Mixtape",
                subtitle = "100% offline",
                onActionLabel = "Manage",
                onActionClick = onSwitchTabToLocal
            )
            val localAsCatalog = remember(localTracks) {
                localTracks.take(12).map {
                    MusicCatalogItem(
                        id = it.id.toString(),
                        uri = it.contentUri,
                        type = CatalogItemType.TRACK,
                        title = it.title,
                        subtitle = it.artist,
                        durationMs = it.durationMs,
                        artistName = it.artist
                    )
                }
            }
            AlbumSleeveShelfRow(
                items = localAsCatalog,
                badgeForItem = { "LOCAL" },
                hapticsEnabled = hapticsEnabled,
                onPlay = onPlayCatalogItem,
                onEnqueue = onEnqueueItem,
                onSaveToLibrary = onSaveToLibrary,
                onOpenPlaylist = onOpenPlaylist,
                onInspectSleeve = onInspectSleeve,
                testTagPrefix = "local_crate"
            )
        }

        // Cozy Ambience sleeves
        CrateShelfHeader(title = "Cozy Ambience", subtitle = "Solo or layered underneath")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            val ambienceOptions = listOf(AmbientTrack.RAIN, AmbientTrack.VINYL_CRACKLE, AmbientTrack.NIGHT_WIND)
            items(ambienceOptions, key = { it.name }) { track ->
                val active = ambientTrack == track
                Surface(
                    onClick = {
                        PaperHaptics.claspClick(view, hapticsEnabled)
                        onSelectAmbient(if (active) AmbientTrack.NONE else track)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) colors.sageLeaf.copy(alpha = 0.28f) else colors.cardstockSecondary.copy(alpha = 0.72f),
                    border = BorderStroke(
                        1.dp,
                        if (active) colors.sageLeafDeep else colors.antiqueBrass.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .width(126.dp)
                        .height(92.dp)
                        .paperElevationShadow(2.dp, shape = RoundedCornerShape(14.dp))
                        .testTag("crate_ambience_${track.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = if (active) colors.sageLeafDeep else colors.antiqueBrass,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (active) "ON" else "LOOP",
                                style = typo.stampMono.copy(fontSize = 8.sp, letterSpacing = 0.8.sp),
                                color = if (active) colors.sageLeafDeep else colors.inkMuted
                            )
                        }
                        Text(
                            text = track.displayName,
                            style = typo.bodyWarm.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isSpotifyConfigured && !isSpotifyAuthorized) {
            HorizontalDivider(color = colors.ruledLine, thickness = 0.8.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Connect Spotify to unlock On Repeat & personalized sleeves.",
                    style = typo.bodyWarm.copy(fontSize = 13.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Button(
                    onClick = {
                        PaperHaptics.claspClick(view, hapticsEnabled)
                        onConnectSpotify()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.antiqueBrass,
                        contentColor = Color(0xFF1F1915)
                    ),
                    modifier = Modifier.height(48.dp).testTag("crate_connect_spotify_button")
                ) {
                    Text("Connect", style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
private fun CrateShelfHeader(
    title: String,
    subtitle: String? = null,
    onActionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            RubberInkStamp(
                text = title,
                inkColor = colors.inkSecondary,
                rotationDegrees = -0.6f
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = typo.bodyUi.copy(fontSize = 11.5.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (!onActionLabel.isNullOrBlank() && onActionClick != null) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        PaperHaptics.softTick(view, true)
                        onActionClick()
                    }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = onActionLabel,
                    style = typo.stampMono.copy(fontSize = 9.sp),
                    color = colors.waxOxbloodRose
                )
            }
        }
    }
}

@Composable
private fun AlbumSleeveShelfRow(
    items: List<MusicCatalogItem>,
    badgeForItem: (MusicCatalogItem) -> String,
    hapticsEnabled: Boolean,
    onPlay: (MusicCatalogItem) -> Unit,
    onEnqueue: (MusicCatalogItem) -> Unit,
    onSaveToLibrary: (MusicCatalogItem) -> Unit,
    onOpenPlaylist: (MusicCatalogItem) -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit,
    testTagPrefix: String
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(items, key = { "${testTagPrefix}_${it.uri}" }) { item ->
            AlbumSleeveCard(
                item = item,
                badge = badgeForItem(item),
                hapticsEnabled = hapticsEnabled,
                onPlay = {
                    if (item.type == CatalogItemType.PLAYLIST && !item.isPlayable) {
                        onOpenPlaylist(item)
                    } else {
                        onPlay(item)
                    }
                },
                onInspect = {
                    when {
                        item.type == CatalogItemType.PLAYLIST -> onOpenPlaylist(item)
                        item.type == CatalogItemType.ALBUM && !item.albumId.isNullOrBlank() ->
                            onInspectSleeve(RecordSleeveTarget.Album(item))
                        item.albumId != null -> onInspectSleeve(RecordSleeveTarget.Album(item))
                        item.artistName.isNotBlank() ->
                            onInspectSleeve(RecordSleeveTarget.Artist(item.artistName, item.artworkUrl))
                        else -> onPlay(item)
                    }
                },
                onEnqueue = { onEnqueue(item) },
                onSaveToLibrary = { onSaveToLibrary(item) },
                onInspectArtist = {
                    val artist = item.artistName.ifBlank { item.subtitle.substringBefore(",").trim() }
                    if (artist.isNotBlank()) {
                        onInspectSleeve(RecordSleeveTarget.Artist(artist, item.artworkUrl))
                    }
                }
            )
        }
    }
}

@Composable
fun AlbumSleeveCard(
    item: MusicCatalogItem,
    badge: String,
    hapticsEnabled: Boolean,
    onPlay: () -> Unit,
    onInspect: () -> Unit,
    onEnqueue: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onInspectArtist: () -> Unit,
    cardWidth: Dp = 142.dp
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        onClick = {
            PaperHaptics.softTick(view, hapticsEnabled)
            if (item.type == CatalogItemType.TRACK) onPlay() else onInspect()
        },
        shape = RoundedCornerShape(14.dp),
        color = colors.cardstockPrimary,
        border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.52f)),
        modifier = Modifier
            .width(cardWidth)
            .paperElevationShadow(4.dp, shape = RoundedCornerShape(14.dp))
            .paperFiberGrain(seed = item.id.hashCode())
    ) {
        Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            // Square cotton-paper sleeve art frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardWidth - 18.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.cardstockSecondary,
                                colors.dustyRose.copy(alpha = 0.24f),
                                colors.sageLeaf.copy(alpha = 0.20f)
                            )
                        )
                    )
                    .border(0.8.dp, colors.hairline.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                PressedBotanical(
                    kind = when (item.type) {
                        CatalogItemType.PLAYLIST -> BotanicalKind.Eucalyptus
                        CatalogItemType.ALBUM -> BotanicalKind.OliveLeaf
                        else -> BotanicalKind.WildRosePetal
                    },
                    tint = colors.antiqueBrass.copy(alpha = 0.55f),
                    modifier = Modifier.size(44.dp)
                )

                if (!item.artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.artworkUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom-start subtle stamp badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.cardstockPrimary.copy(alpha = 0.88f))
                        .border(0.6.dp, colors.antiqueBrass.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = typo.stampMono.copy(fontSize = 7.5.sp, letterSpacing = 0.6.sp),
                        color = colors.inkSecondary
                    )
                }

                // Play stamp button (48.dp touch target)
                IconButton(
                    onClick = {
                        PaperHaptics.claspClick(view, hapticsEnabled)
                        onPlay()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.waxOxbloodRose)
                            .border(1.dp, colors.antiqueBrass, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${item.title}",
                            tint = Color(0xFFFAF6F0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = typo.bodyWarm.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle.ifBlank { "Paperfold Crate" },
                        style = typo.bodyUi.copy(fontSize = 11.5.sp, fontStyle = FontStyle.Italic),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            showMenu = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = "Track options",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TrackOptionsDropdownMenu(
                        expanded = showMenu,
                        item = item,
                        onDismiss = { showMenu = false },
                        onPlay = onPlay,
                        onEnqueue = onEnqueue,
                        onSaveToLibrary = onSaveToLibrary,
                        onInspectAlbum = if (item.albumId != null) onInspect else null,
                        onInspectArtist = if (item.uri.startsWith("spotify:") && (item.artistName.isNotBlank() || item.subtitle.isNotBlank())) onInspectArtist else null
                    )
                }
            }
        }
    }
}

@Composable
fun TrackOptionsDropdownMenu(
    expanded: Boolean,
    item: MusicCatalogItem,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onEnqueue: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onInspectAlbum: (() -> Unit)? = null,
    onInspectArtist: (() -> Unit)? = null,
    onOpenPlaylist: (() -> Unit)? = null
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = colors.cardstockPrimary
    ) {
        DropdownMenuItem(
            text = { Text("Spin Now", style = typo.bodyUi, color = colors.inkPrimary) },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.waxOxbloodRose) },
            onClick = {
                onDismiss()
                onPlay()
            }
        )
        if (onOpenPlaylist != null) {
            DropdownMenuItem(
                text = { Text("Open Playlist Sleeve", style = typo.bodyUi, color = colors.inkPrimary) },
                leadingIcon = { Icon(Icons.Outlined.Album, contentDescription = null, tint = colors.antiqueBrass) },
                onClick = {
                    onDismiss()
                    onOpenPlaylist()
                }
            )
        }
        if (item.type == CatalogItemType.TRACK) {
            DropdownMenuItem(
                text = { Text("Add to Up Next", style = typo.bodyUi, color = colors.inkPrimary) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = null, tint = colors.antiqueBrass) },
                onClick = {
                    onDismiss()
                    onEnqueue()
                }
            )
        }
        if (item.uri.startsWith("spotify:") && item.type == CatalogItemType.TRACK) {
            DropdownMenuItem(
                text = { Text("Save to Liked Records", style = typo.bodyUi, color = colors.inkPrimary) },
                leadingIcon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = colors.waxOxbloodRose) },
                onClick = {
                    onDismiss()
                    onSaveToLibrary()
                }
            )
        }
        if (onInspectAlbum != null) {
            DropdownMenuItem(
                text = { Text("Inspect Record Sleeve", style = typo.bodyUi, color = colors.inkPrimary) },
                leadingIcon = { Icon(Icons.Outlined.Album, contentDescription = null, tint = colors.inkSecondary) },
                onClick = {
                    onDismiss()
                    onInspectAlbum()
                }
            )
        }
        if (onInspectArtist != null) {
            DropdownMenuItem(
                text = { Text("Explore Artist Tracks", style = typo.bodyUi, color = colors.inkPrimary) },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = colors.inkSecondary) },
                onClick = {
                    onDismiss()
                    onInspectArtist()
                }
            )
        }
    }
}
