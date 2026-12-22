package com.example.ui.music

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SeasonalPlaylistRef
import com.example.data.cycle.CycleSeason
import com.example.data.music.AmbientTrack
import com.example.data.music.CatalogItemType
import com.example.data.music.LocalAudioTrack
import com.example.data.music.MoodQuickStamp
import com.example.data.music.MusicCatalogItem
import com.example.data.music.PlaylistItemsResult
import com.example.data.music.RecordCrateState
import com.example.data.music.RecordSleeveTarget
import com.example.data.music.SpotifySearchResults
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio

enum class MusicDrawerTab(val label: String) {
    CRATE("Crate"),
    SEARCH("Search"),
    LIBRARY("Library"),
    LOCAL("Local")
}

private val SeasonPinOptions: List<Pair<String, String>> = listOf(
    CycleSeason.REST_HEARTH.name to "Rest & Hearth",
    CycleSeason.SOFT_DUSK.name to "Soft Dusk",
    CycleSeason.FRESH_SHEET.name to "Fresh Sheet",
    CycleSeason.FULL_BLOOM.name to "Full Bloom"
)

@Composable
fun MusicDrawerManilaSheet(
    activeTab: MusicDrawerTab,
    onSelectTab: (MusicDrawerTab) -> Unit,
    isSpotifyConfigured: Boolean,
    isSpotifyAuthorized: Boolean,
    hapticsEnabled: Boolean,
    crateState: RecordCrateState,
    onMoodStampClick: (MoodQuickStamp) -> Unit,
    onRefreshCrate: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    recentSearches: List<String>,
    onSelectRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    isSearching: Boolean,
    searchResults: SpotifySearchResults,
    searchError: String?,
    likedSongs: List<MusicCatalogItem>,
    recentlyPlayed: List<MusicCatalogItem>,
    playlists: List<MusicCatalogItem>,
    isLoadingLibrary: Boolean,
    libraryError: String?,
    selectedPlaylist: MusicCatalogItem?,
    playlistItemsResult: PlaylistItemsResult?,
    onOpenPlaylist: (MusicCatalogItem) -> Unit,
    onClosePlaylist: () -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit,
    seasonalPlaylistsMap: Map<String, SeasonalPlaylistRef>,
    onPinPlaylistToSeason: (seasonKey: String, ref: SeasonalPlaylistRef?) -> Unit,
    cycleModeEnabled: Boolean = false,
    localTracks: List<LocalAudioTrack>,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onPickLocalAudioFiles: () -> Unit,
    ambientTrack: AmbientTrack,
    onSelectAmbient: (AmbientTrack) -> Unit,
    onConnectSpotify: () -> Unit,
    onPlayUri: (String) -> Unit,
    onPlayCatalogItem: (MusicCatalogItem) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit,
    onSaveToLibrary: (MusicCatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    var playlistToPin by remember { mutableStateOf<MusicCatalogItem?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Manila folder tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MusicDrawerTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    onClick = {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onSelectTab(tab)
                    },
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 2.dp, bottomEnd = 2.dp),
                    color = if (selected) colors.cardstockPrimary else colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.55f else 0.72f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) colors.antiqueBrass.copy(alpha = 0.75f) else colors.hairline.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("music_tab_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            style = typo.stampMono.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (selected) colors.inkPrimary else colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Folder body card
        Surface(
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            color = colors.cardstockPrimary,
            border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .paperElevationShadow(5.dp, shape = RoundedCornerShape(18.dp))
                .paperFiberGrain()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    MusicDrawerTab.CRATE -> {
                        RecordCrateView(
                            crateState = crateState,
                            localTracks = localTracks,
                            ambientTrack = ambientTrack,
                            isSpotifyConfigured = isSpotifyConfigured,
                            isSpotifyAuthorized = isSpotifyAuthorized,
                            hapticsEnabled = hapticsEnabled,
                            onMoodStampClick = onMoodStampClick,
                            onPlayCatalogItem = onPlayCatalogItem,
                            onEnqueueItem = onEnqueueItem,
                            onSaveToLibrary = onSaveToLibrary,
                            onOpenPlaylist = onOpenPlaylist,
                            onInspectSleeve = onInspectSleeve,
                            onSelectAmbient = onSelectAmbient,
                            onRefreshCrate = onRefreshCrate,
                            onConnectSpotify = onConnectSpotify,
                            onSwitchTabToLocal = { onSelectTab(MusicDrawerTab.LOCAL) },
                            onSwitchTabToLibrary = { onSelectTab(MusicDrawerTab.LIBRARY) }
                        )
                    }

                    MusicDrawerTab.SEARCH -> {
                        if (!isSpotifyConfigured || !isSpotifyAuthorized) {
                            SpotifyDisconnectedCard(
                                isConfigured = isSpotifyConfigured,
                                onConnect = onConnectSpotify,
                                onSwitchLocal = { onSelectTab(MusicDrawerTab.LOCAL) },
                                hapticsEnabled = hapticsEnabled
                            )
                        } else {
                            SearchTabContent(
                                query = searchQuery,
                                onQueryChange = onSearchQueryChange,
                                onSubmit = onSubmitSearch,
                                recentSearches = recentSearches,
                                onSelectRecentSearch = onSelectRecentSearch,
                                onClearRecentSearches = onClearRecentSearches,
                                isSearching = isSearching,
                                results = searchResults,
                                error = searchError,
                                hapticsEnabled = hapticsEnabled,
                                onPlayCatalogItem = onPlayCatalogItem,
                                onEnqueueItem = onEnqueueItem,
                                onSaveToLibrary = onSaveToLibrary,
                                onOpenPlaylist = onOpenPlaylist,
                                onInspectSleeve = onInspectSleeve
                            )
                        }
                    }

                    MusicDrawerTab.LIBRARY -> {
                        if (!isSpotifyConfigured || !isSpotifyAuthorized) {
                            SpotifyDisconnectedCard(
                                isConfigured = isSpotifyConfigured,
                                onConnect = onConnectSpotify,
                                onSwitchLocal = { onSelectTab(MusicDrawerTab.LOCAL) },
                                hapticsEnabled = hapticsEnabled
                            )
                        } else {
                            LibraryTabContent(
                                likedSongs = likedSongs,
                                recentlyPlayed = recentlyPlayed,
                                playlists = playlists,
                                isLoading = isLoadingLibrary,
                                error = libraryError,
                                selectedPlaylist = selectedPlaylist,
                                playlistItemsResult = playlistItemsResult,
                                seasonalPlaylistsMap = seasonalPlaylistsMap,
                                cycleModeEnabled = cycleModeEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onPlayUri = onPlayUri,
                                onPlayCatalogItem = onPlayCatalogItem,
                                onEnqueueItem = onEnqueueItem,
                                onSaveToLibrary = onSaveToLibrary,
                                onOpenPlaylist = onOpenPlaylist,
                                onClosePlaylist = onClosePlaylist,
                                onInspectSleeve = onInspectSleeve,
                                onRequestPin = { playlistToPin = it }
                            )
                        }
                    }

                    MusicDrawerTab.LOCAL -> {
                        LocalTabContent(
                            localTracks = localTracks,
                            hasAudioPermission = hasAudioPermission,
                            hapticsEnabled = hapticsEnabled,
                            onRequestAudioPermission = onRequestAudioPermission,
                            onPickLocalAudioFiles = onPickLocalAudioFiles,
                            onPlayUri = onPlayUri,
                            onEnqueueItem = onEnqueueItem
                        )
                    }
                }
            }
        }
    }

    if (cycleModeEnabled) {
        playlistToPin?.let { playlist ->
        PinPlaylistSeasonDialog(
            playlist = playlist,
            currentMap = seasonalPlaylistsMap,
            hapticsEnabled = hapticsEnabled,
            onDismiss = { playlistToPin = null },
            onSelectSeason = { seasonKey, alreadyPinned ->
                if (alreadyPinned) {
                    onPinPlaylistToSeason(seasonKey, null)
                } else {
                    onPinPlaylistToSeason(seasonKey, SeasonalPlaylistRef(playlist.uri, playlist.title))
                }
                playlistToPin = null
            }
        )
        }
    }
}

@Composable
internal fun SpotifyDisconnectedCard(
    isConfigured: Boolean,
    onConnect: () -> Unit,
    onSwitchLocal: () -> Unit,
    hapticsEnabled: Boolean
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardstockSecondary.copy(alpha = 0.72f))
            .border(1.dp, colors.hairline, RoundedCornerShape(14.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PressedBotanical(
            kind = BotanicalKind.Eucalyptus,
            tint = colors.sageLeafDeep,
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = if (isConfigured) {
                "Connect Spotify to play any song, online or downloaded — or enjoy your Local Mixtape & cozy rain offline."
            } else {
                "Spotify isn't configured in this build yet — enjoy your Local Mixtape & cozy rain completely offline."
            },
            style = typo.bodyWarm.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = colors.inkPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isConfigured) {
                Button(
                    onClick = {
                        PaperHaptics.claspClick(view, hapticsEnabled)
                        onConnect()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.antiqueBrass,
                        contentColor = Color(0xFF1F1915)
                    ),
                    modifier = Modifier.height(48.dp).testTag("connect_spotify_button")
                ) {
                    Text("Connect Spotify", style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold))
                }
            }
            OutlinedButton(
                onClick = {
                    PaperHaptics.softTick(view, hapticsEnabled)
                    onSwitchLocal()
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Local Mixtape", style = typo.bodyUi, color = colors.inkPrimary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchTabContent(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    recentSearches: List<String>,
    onSelectRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    isSearching: Boolean,
    results: SpotifySearchResults,
    error: String?,
    hapticsEnabled: Boolean,
    onPlayCatalogItem: (MusicCatalogItem) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit,
    onSaveToLibrary: (MusicCatalogItem) -> Unit,
    onOpenPlaylist: (MusicCatalogItem) -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    // Lined stationery search slip
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.cardstockSecondary.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(20.dp))
            Box(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search songs, artists...",
                        style = typo.bodyWarm.copy(fontSize = 14.sp, fontStyle = FontStyle.Italic),
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = typo.bodyUi.copy(color = colors.inkPrimary),
                    cursorBrush = SolidColor(colors.antiqueBrass),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth().testTag("music_search_input")
                )
            }
            TextButton(
                onClick = {
                    PaperHaptics.softTick(view, hapticsEnabled)
                    onSubmit()
                },
                modifier = Modifier.height(48.dp)
            ) {
                Text("Find", style = typo.stampMono.copy(fontSize = 10.sp), color = colors.waxOxbloodRose)
            }
        }
    }

    // Recent Searches ink-stamp chips (last 8)
    if (recentSearches.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionStampHeader("Recent Searches")
                TextButton(
                    onClick = {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onClearRecentSearches()
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Clear", style = typo.stampMono.copy(fontSize = 9.sp), color = colors.inkMuted)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("recent_searches_row")
            ) {
                recentSearches.forEachIndexed { idx, term ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.cardstockSecondary.copy(alpha = 0.72f))
                            .border(0.9.dp, colors.antiqueBrass.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                            .clickable {
                                PaperHaptics.softTick(view, hapticsEnabled)
                                onSelectRecentSearch(term)
                            }
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                            .testTag("recent_search_chip_$idx")
                    ) {
                        Text(
                            text = term,
                            style = typo.stampMono.copy(fontSize = 9.5.sp),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (isSearching) {
        Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.antiqueBrass, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
    }
    if (!error.isNullOrBlank()) {
        Text(error, style = typo.bodyUi.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic), color = colors.inkSecondary)
    }

    if (results.tracks.isNotEmpty()) {
        SectionStampHeader("Tracks")
        results.tracks.forEach { item ->
            TrackRowWithActions(
                item = item,
                badge = if (item.durationMs > 0) formatMmSs(item.durationMs) else "TRACK",
                hapticsEnabled = hapticsEnabled,
                onPlay = { onPlayCatalogItem(item) },
                onEnqueue = { onEnqueueItem(item) },
                onSaveToLibrary = { onSaveToLibrary(item) },
                onInspectSleeve = onInspectSleeve
            )
        }
    }
    if (results.playlists.isNotEmpty()) {
        SectionStampHeader("Playlists")
        results.playlists.forEach { item ->
            RuledTicketRow(
                title = item.title,
                subtitle = item.subtitle,
                badge = "PLAYLIST",
                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                hapticsEnabled = hapticsEnabled,
                onClick = { onOpenPlaylist(item) }
            )
        }
    }
    if (results.albums.isNotEmpty()) {
        SectionStampHeader("Albums")
        results.albums.forEach { item ->
            RuledTicketRow(
                title = item.title,
                subtitle = item.subtitle,
                badge = "SLEEVE",
                icon = Icons.Outlined.Album,
                hapticsEnabled = hapticsEnabled,
                onClick = { onInspectSleeve(RecordSleeveTarget.Album(item)) }
            )
        }
    }
}

@Composable
internal fun LibraryTabContent(
    likedSongs: List<MusicCatalogItem>,
    recentlyPlayed: List<MusicCatalogItem>,
    playlists: List<MusicCatalogItem>,
    isLoading: Boolean,
    error: String?,
    selectedPlaylist: MusicCatalogItem?,
    playlistItemsResult: PlaylistItemsResult?,
    seasonalPlaylistsMap: Map<String, SeasonalPlaylistRef>,
    cycleModeEnabled: Boolean,
    hapticsEnabled: Boolean,
    onPlayUri: (String) -> Unit,
    onPlayCatalogItem: (MusicCatalogItem) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit,
    onSaveToLibrary: (MusicCatalogItem) -> Unit,
    onOpenPlaylist: (MusicCatalogItem) -> Unit,
    onClosePlaylist: () -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit,
    onRequestPin: (MusicCatalogItem) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    if (selectedPlaylist != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onClosePlaylist, modifier = Modifier.height(48.dp)) {
                Text("← Back", style = typo.stampMono.copy(fontSize = 10.sp), color = colors.inkSecondary)
            }
            OutlinedButton(
                onClick = {
                    PaperHaptics.claspClick(view, hapticsEnabled)
                    onPlayUri(selectedPlaylist.uri)
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.antiqueBrass),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Play Playlist", style = typo.bodyUi.copy(fontSize = 13.sp), color = colors.inkPrimary)
            }
        }
        Text(selectedPlaylist.title, style = typo.cardCover.copy(fontSize = 20.sp), color = colors.inkPrimary)

        when (playlistItemsResult) {
            null -> Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.antiqueBrass, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            }
            is PlaylistItemsResult.Restricted -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardstockSecondary.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(playlistItemsResult.message, style = typo.bodyWarm.copy(fontSize = 13.5.sp), color = colors.inkPrimary)
                        Button(
                            onClick = {
                                PaperHaptics.claspClick(view, hapticsEnabled)
                                onPlayUri(playlistItemsResult.playlistUri)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.waxOxbloodRose),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Play on Spotify", color = colors.cardstockPrimary)
                        }
                    }
                }
            }
            is PlaylistItemsResult.Error -> {
                Text(playlistItemsResult.message, style = typo.bodyUi.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic), color = colors.inkSecondary)
            }
            is PlaylistItemsResult.Items -> {
                playlistItemsResult.items.forEach { track ->
                    TrackRowWithActions(
                        item = track,
                        badge = if (track.durationMs > 0) formatMmSs(track.durationMs) else "TRACK",
                        hapticsEnabled = hapticsEnabled,
                        onPlay = { onPlayCatalogItem(track) },
                        onEnqueue = { onEnqueueItem(track) },
                        onSaveToLibrary = { onSaveToLibrary(track) },
                        onInspectSleeve = onInspectSleeve
                    )
                }
            }
        }
        return
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.antiqueBrass, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
    }
    if (!error.isNullOrBlank()) {
        Text(error, style = typo.bodyUi.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic), color = colors.inkSecondary)
    }

    if (playlists.isNotEmpty()) {
        SectionStampHeader("My Playlists")
        playlists.forEach { pl ->
            val pinnedLabels = if (cycleModeEnabled) {
                SeasonPinOptions
                    .filter { (key, _) -> seasonalPlaylistsMap[key]?.uri == pl.uri }
                    .map { it.second }
            } else {
                emptyList()
            }
            RuledTicketRow(
                title = pl.title,
                subtitle = if (pinnedLabels.isNotEmpty()) "Pinned · ${pinnedLabels.joinToString(", ")}" else pl.subtitle,
                badge = "PLAYLIST",
                icon = Icons.Outlined.LibraryMusic,
                hapticsEnabled = hapticsEnabled,
                trailingContent = if (!cycleModeEnabled) {
                    null
                } else {
                    {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    1.dp,
                                    if (pinnedLabels.isNotEmpty()) colors.antiqueBrass else colors.hairline,
                                    RoundedCornerShape(8.dp)
                                )
                                .background(
                                    if (pinnedLabels.isNotEmpty()) colors.antiqueBrass.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .clickable {
                                    PaperHaptics.softTick(view, hapticsEnabled)
                                    onRequestPin(pl)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("pin_playlist_${pl.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.PushPin,
                                    contentDescription = "Pin to season",
                                    tint = if (pinnedLabels.isNotEmpty()) colors.antiqueBrass else colors.inkMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Pin",
                                    style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp),
                                    color = colors.inkPrimary
                                )
                            }
                        }
                    }
                },
                onClick = { onOpenPlaylist(pl) }
            )
        }
    }

    if (likedSongs.isNotEmpty()) {
        SectionStampHeader("Liked Songs")
        likedSongs.take(10).forEach { song ->
            TrackRowWithActions(
                item = song,
                badge = "LIKED",
                hapticsEnabled = hapticsEnabled,
                onPlay = { onPlayCatalogItem(song) },
                onEnqueue = { onEnqueueItem(song) },
                onSaveToLibrary = { onSaveToLibrary(song) },
                onInspectSleeve = onInspectSleeve
            )
        }
    }

    if (recentlyPlayed.isNotEmpty()) {
        SectionStampHeader("Recently Played")
        recentlyPlayed.forEach { song ->
            TrackRowWithActions(
                item = song,
                badge = "RECENT",
                hapticsEnabled = hapticsEnabled,
                onPlay = { onPlayCatalogItem(song) },
                onEnqueue = { onEnqueueItem(song) },
                onSaveToLibrary = { onSaveToLibrary(song) },
                onInspectSleeve = onInspectSleeve
            )
        }
    }

    if (!isLoading && playlists.isEmpty() && likedSongs.isEmpty() && recentlyPlayed.isEmpty() && error.isNullOrBlank()) {
        Text(
            "Your playlists and liked songs will appear here once Spotify shares them.",
            style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
            color = colors.inkSecondary
        )
    }
}

@Composable
internal fun LocalTabContent(
    localTracks: List<LocalAudioTrack>,
    hasAudioPermission: Boolean,
    hapticsEnabled: Boolean,
    onRequestAudioPermission: () -> Unit,
    onPickLocalAudioFiles: () -> Unit,
    onPlayUri: (String) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    Text(
        "100% offline — spins right from your phone even in Airplane Mode.",
        style = typo.bodyUi.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic),
        color = colors.inkSecondary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (!hasAudioPermission) {
            Button(
                onClick = {
                    PaperHaptics.softTick(view, hapticsEnabled)
                    onRequestAudioPermission()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.antiqueBrass),
                modifier = Modifier.weight(1f).height(48.dp).testTag("local_scan_audio_button")
            ) {
                Text("Scan Phone", style = typo.bodyUi.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = Color(0xFF1F1915))
            }
        }
        OutlinedButton(
            onClick = {
                PaperHaptics.softTick(view, hapticsEnabled)
                onPickLocalAudioFiles()
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.7f)),
            modifier = Modifier.weight(1f).height(48.dp).testTag("local_pick_files_button")
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pick Files", style = typo.bodyUi.copy(fontSize = 13.sp), color = colors.inkPrimary)
        }
    }

    if (localTracks.isEmpty()) {
        Text(
            "No local songs loaded yet. Scan your music library or pick audio files directly.",
            style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
            color = colors.inkMuted
        )
    } else {
        SectionStampHeader("Local Mixtape (${localTracks.size})")
        localTracks.forEach { track ->
            val catalogItem = remember(track) {
                MusicCatalogItem(
                    id = track.id.toString(),
                    uri = track.contentUri,
                    type = CatalogItemType.TRACK,
                    title = track.title,
                    subtitle = track.artist,
                    durationMs = track.durationMs,
                    artistName = track.artist
                )
            }
            RuledTicketRow(
                title = track.title,
                subtitle = track.artist,
                badge = if (track.durationMs > 0) formatMmSs(track.durationMs) else "LOCAL",
                icon = Icons.Outlined.MusicNote,
                hapticsEnabled = hapticsEnabled,
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, hapticsEnabled)
                                onEnqueueItem(catalogItem)
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.PlaylistAdd,
                                contentDescription = "Add ${track.title} to Up Next",
                                tint = colors.antiqueBrass,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${track.title}",
                            tint = colors.waxOxbloodRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                onClick = { onPlayUri(track.contentUri) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AmbienceMixerSlip(
    selectedTrack: AmbientTrack,
    volume: Float,
    hapticsEnabled: Boolean,
    onSelectTrack: (AmbientTrack) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.cardstockSecondary.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, colors.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = colors.antiqueBrass, modifier = Modifier.size(18.dp))
                    Text("Cozy Ambience Layer", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                }
                Text(
                    "Layer gently beneath Spotify or listen solo with zero music.",
                    style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmbientTrack.entries.forEach { track ->
                        val active = track == selectedTrack
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.antiqueBrass.copy(alpha = 0.25f) else colors.cardstockPrimary)
                                .border(1.dp, if (active) colors.antiqueBrass else colors.hairline, RoundedCornerShape(10.dp))
                                .clickable {
                                    PaperHaptics.softTick(view, hapticsEnabled)
                                    onSelectTrack(track)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("ambient_chip_${track.name.lowercase()}")
                        ) {
                            Text(
                                text = track.displayName,
                                style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 0.5.sp),
                                color = colors.inkPrimary
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = selectedTrack != AmbientTrack.NONE) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "AMBIENCE LEVEL · ${(volume * 100).toInt()}%",
                            style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                            color = colors.inkSecondary
                        )
                        MusicSeekRibbonSlider(
                            positionMs = (volume * 1000f).toLong(),
                            durationMs = 1000L,
                            hapticsEnabled = hapticsEnabled,
                            onSeekTo = { ms -> onVolumeChange((ms / 1000f).coerceIn(0f, 1f)) },
                            ribbonColor = colors.sageLeafDeep,
                            showTimestamps = false
                        )
                    }
                }
            }
        }
        WashiTapeStrip(
            color = colors.sageLeaf,
            rotationDegrees = 4f,
            width = 46.dp,
            height = 11.dp,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 14.dp)
        )
    }
}

@Composable
private fun SectionStampHeader(title: String) {
    val colors = PaperStudio.colors
    RubberInkStamp(
        text = title,
        inkColor = colors.inkSecondary,
        rotationDegrees = -0.8f
    )
}

@Composable
private fun TrackRowWithActions(
    item: MusicCatalogItem,
    badge: String,
    hapticsEnabled: Boolean,
    onPlay: () -> Unit,
    onEnqueue: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit
) {
    val colors = PaperStudio.colors
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }

    RuledTicketRow(
        title = item.title,
        subtitle = item.subtitle,
        badge = badge,
        icon = Icons.Outlined.MusicNote,
        hapticsEnabled = hapticsEnabled,
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onEnqueue()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                        contentDescription = "Add ${item.title} to Up Next",
                        tint = colors.antiqueBrass,
                        modifier = Modifier.size(19.dp)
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
                            contentDescription = "More options for ${item.title}",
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
                        onInspectAlbum = item.albumId?.let { { onInspectSleeve(RecordSleeveTarget.Album(item)) } },
                        onInspectArtist = item.artistName.ifBlank { item.subtitle.substringBefore(",").trim() }
                            .takeIf { it.isNotBlank() && item.uri.startsWith("spotify:") }
                            ?.let { artist -> { onInspectSleeve(RecordSleeveTarget.Artist(artist, item.artworkUrl)) } }
                    )
                }
            }
        },
        onClick = onPlay
    )
}

@Composable
private fun RuledTicketRow(
    title: String,
    subtitle: String,
    badge: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    hapticsEnabled: Boolean,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    PaperHaptics.softTick(view, hapticsEnabled)
                    onClick()
                }
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.cardstockSecondary)
                    .border(0.75.dp, colors.antiqueBrass.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = typo.bodyWarm.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingContent != null) {
                trailingContent()
            } else {
                Text(
                    text = badge,
                    style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 0.6.sp),
                    color = colors.inkMuted
                )
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = colors.waxOxbloodRose, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = colors.ruledLine, thickness = 0.75.dp)
    }
}

@Composable
internal fun PinPlaylistSeasonDialog(
    playlist: MusicCatalogItem,
    currentMap: Map<String, SeasonalPlaylistRef>,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectSeason: (seasonKey: String, alreadyPinned: Boolean) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardstockPrimary,
        title = {
            Text("Pin \"${playlist.title}\"", style = typo.cardCover.copy(fontSize = 20.sp), color = colors.inkPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Choose a season so this playlist waits gently for you in the Music Room.",
                    style = typo.bodyUi.copy(fontSize = 13.sp),
                    color = colors.inkSecondary
                )
                SeasonPinOptions.forEach { (key, label) ->
                    val pinnedHere = currentMap[key]?.uri == playlist.uri
                    Surface(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            onSelectSeason(key, pinnedHere)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (pinnedHere) colors.antiqueBrass.copy(alpha = 0.25f) else colors.cardstockSecondary.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, if (pinnedHere) colors.antiqueBrass else colors.hairline),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = typo.bodyWarm.copy(fontSize = 14.sp), color = colors.inkPrimary)
                            Text(
                                text = if (pinnedHere) "PINNED" else "PIN",
                                style = typo.stampMono.copy(fontSize = 9.sp),
                                color = if (pinnedHere) colors.waxOxbloodRose else colors.inkMuted
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = colors.inkPrimary)
            }
        }
    )
}
