package com.example.ui.music

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SeasonalPlaylistRef
import com.example.data.music.AmbientTrack
import com.example.data.music.LocalAudioTrack
import com.example.data.music.MusicCatalogItem
import com.example.data.music.PlaylistItemsResult
import com.example.data.music.RecordSleeveTarget
import com.example.data.music.SpotifySearchResults
import com.example.ui.craft.RubberInkStamp
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicSearchSheet(
    isSpotifyConfigured: Boolean,
    isSpotifyAuthorized: Boolean,
    hapticsEnabled: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    recentSearches: List<String>,
    onSelectRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    isSearching: Boolean,
    searchResults: SpotifySearchResults,
    searchError: String?,
    onConnectSpotify: () -> Unit,
    onSwitchToLocalLibrary: () -> Unit,
    onPlayCatalogItem: (MusicCatalogItem) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit,
    onSaveToLibrary: (MusicCatalogItem) -> Unit,
    onOpenPlaylist: (MusicCatalogItem) -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit,
    onDismiss: () -> Unit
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
                .heightIn(min = 300.dp, max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 22.dp)
                .testTag("music_search_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RubberInkStamp(
                        text = "Catalogue Index",
                        inkColor = colors.antiqueBrass,
                        rotationDegrees = -1.0f
                    )
                    Text(
                        text = "Search Records",
                        style = typo.cardCover.copy(fontSize = 23.sp),
                        color = colors.inkPrimary
                    )
                }
                IconButton(
                    onClick = {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("search_sheet_close_button")
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Close search",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!isSpotifyConfigured || !isSpotifyAuthorized) {
                SpotifyDisconnectedCard(
                    isConfigured = isSpotifyConfigured,
                    onConnect = onConnectSpotify,
                    onSwitchLocal = {
                        onDismiss()
                        onSwitchToLocalLibrary()
                    },
                    hapticsEnabled = hapticsEnabled
                )
            } else {
                SearchTabContent(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSubmit = onSubmitSearch,
                    recentSearches = recentSearches,
                    onSelectRecentSearch = onSelectRecentSearch,
                    onClearRecentSearches = onClearRecentSearches,
                    isSearching = isSearching,
                    results = searchResults,
                    error = searchError,
                    hapticsEnabled = hapticsEnabled,
                    onPlayCatalogItem = { item ->
                        onPlayCatalogItem(item)
                        onDismiss()
                    },
                    onEnqueueItem = onEnqueueItem,
                    onSaveToLibrary = onSaveToLibrary,
                    onOpenPlaylist = { pl ->
                        onDismiss()
                        onOpenPlaylist(pl)
                    },
                    onInspectSleeve = onInspectSleeve
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLibrarySheet(
    isSpotifyConfigured: Boolean,
    isSpotifyAuthorized: Boolean,
    hapticsEnabled: Boolean,
    likedSongs: List<MusicCatalogItem>,
    recentlyPlayed: List<MusicCatalogItem>,
    playlists: List<MusicCatalogItem>,
    isLoadingLibrary: Boolean,
    libraryError: String?,
    selectedPlaylist: MusicCatalogItem?,
    playlistItemsResult: PlaylistItemsResult?,
    seasonalPlaylistsMap: Map<String, SeasonalPlaylistRef>,
    cycleModeEnabled: Boolean,
    localTracks: List<LocalAudioTrack>,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onPickLocalAudioFiles: () -> Unit,
    onConnectSpotify: () -> Unit,
    onPlayUri: (String) -> Unit,
    onPlayCatalogItem: (MusicCatalogItem) -> Unit,
    onEnqueueItem: (MusicCatalogItem) -> Unit,
    onSaveToLibrary: (MusicCatalogItem) -> Unit,
    onOpenPlaylist: (MusicCatalogItem) -> Unit,
    onClosePlaylist: () -> Unit,
    onInspectSleeve: (RecordSleeveTarget) -> Unit,
    onPinPlaylistToSeason: (seasonKey: String, ref: SeasonalPlaylistRef?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showLocalSection by remember(isSpotifyAuthorized) { mutableStateOf(!isSpotifyAuthorized) }
    var playlistToPin by remember { mutableStateOf<MusicCatalogItem?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardstockPrimary,
        contentColor = colors.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 660.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 22.dp)
                .testTag("music_library_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RubberInkStamp(
                        text = "Personal Shelf",
                        inkColor = colors.antiqueBrass,
                        rotationDegrees = -1.0f
                    )
                    Text(
                        text = "Library & Mixtape",
                        style = typo.cardCover.copy(fontSize = 23.sp),
                        color = colors.inkPrimary
                    )
                }
                IconButton(
                    onClick = {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("library_sheet_close_button")
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Close library",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Quiet switcher between Spotify Library and Local Phone Files
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Spotify Shelf", true to "Phone Files").forEach { (isLocal, label) ->
                    val selected = showLocalSection == isLocal
                    Surface(
                        onClick = {
                            PaperHaptics.softTick(view, hapticsEnabled)
                            showLocalSection = isLocal
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.antiqueBrass.copy(alpha = 0.24f) else colors.cardstockSecondary.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, if (selected) colors.antiqueBrass else colors.hairline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = typo.stampMono.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = colors.inkPrimary
                            )
                        }
                    }
                }
            }

            if (showLocalSection) {
                LocalTabContent(
                    localTracks = localTracks,
                    hasAudioPermission = hasAudioPermission,
                    hapticsEnabled = hapticsEnabled,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onPickLocalAudioFiles = onPickLocalAudioFiles,
                    onPlayUri = { uri ->
                        onPlayUri(uri)
                        onDismiss()
                    },
                    onEnqueueItem = onEnqueueItem
                )
            } else if (!isSpotifyConfigured || !isSpotifyAuthorized) {
                SpotifyDisconnectedCard(
                    isConfigured = isSpotifyConfigured,
                    onConnect = onConnectSpotify,
                    onSwitchLocal = { showLocalSection = true },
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
                    onPlayUri = { uri ->
                        onPlayUri(uri)
                        onDismiss()
                    },
                    onPlayCatalogItem = { item ->
                        onPlayCatalogItem(item)
                        onDismiss()
                    },
                    onEnqueueItem = onEnqueueItem,
                    onSaveToLibrary = onSaveToLibrary,
                    onOpenPlaylist = onOpenPlaylist,
                    onClosePlaylist = onClosePlaylist,
                    onInspectSleeve = onInspectSleeve,
                    onRequestPin = { playlistToPin = it }
                )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbienceBottomSheet(
    selectedTrack: AmbientTrack,
    volume: Float,
    hapticsEnabled: Boolean,
    onSelectTrack: (AmbientTrack) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDismiss: () -> Unit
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
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
                .testTag("ambience_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Room Ambience",
                    style = typo.cardCover.copy(fontSize = 22.sp),
                    color = colors.inkPrimary
                )
                IconButton(
                    onClick = {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("ambience_sheet_close_button")
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Close ambience sheet",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AmbienceMixerSlip(
                selectedTrack = selectedTrack,
                volume = volume,
                hapticsEnabled = hapticsEnabled,
                onSelectTrack = onSelectTrack,
                onVolumeChange = onVolumeChange
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
