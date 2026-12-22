package com.example.ui.music

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PaperfoldSettings
import com.example.data.SeasonalPlaylistRef
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.data.music.AmbientTrack
import com.example.data.music.CatalogItemType
import com.example.data.music.MusicCatalogItem
import com.example.data.music.MusicEngine
import com.example.data.music.MusicPlayerState
import com.example.data.music.MusicSource
import com.example.data.music.LyricsStatus
import com.example.data.music.PlaylistItemsResult
import com.example.data.music.RecordSleeveTarget
import com.example.data.music.RepeatMode
import com.example.data.music.SpotifySearchResults
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.paperDeskBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MusicRoomMode {
    CRATE,
    TURNTABLE
}

private val SleepTimerChoices = listOf<Pair<String, Int?>>(
    "Off" to null,
    "10m" to 10,
    "15m" to 15,
    "30m" to 30,
    "45m" to 45,
    "60m" to 60
)

/**
 * Vintage Vinyl Music Room with two serene modes:
 * - Mode A ("The Record Crate"): physical 3D wooden vinyl bin, clean sleeve caption + actions, and slim pinned mini-deck.
 * - Mode B ("Full Turntable"): spinning vinyl, swinging brass tonearm, silk ribbon slider, and Queue/Sleep/Ambience sheets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TurntableScreen(
    musicEngine: MusicEngine,
    settings: PaperfoldSettings,
    cycleState: CycleState = CycleState(),
    onBack: () -> Unit = {},
    onPinPlaylistToSeason: (seasonKey: String, ref: SeasonalPlaylistRef?) -> Unit,
    onRecordSearch: (String) -> Unit = {},
    onClearSearches: () -> Unit = {},
    onToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current

    val playerState by musicEngine.state.collectAsStateWithLifecycle()
    val lyricsState by musicEngine.lyrics.collectAsStateWithLifecycle()
    val localTracks by musicEngine.localTracks.collectAsStateWithLifecycle()
    val isSpotifyAuthorized by musicEngine.isSpotifyAuthorized.collectAsStateWithLifecycle()
    val crateState by musicEngine.crateState.collectAsStateWithLifecycle()
    val upNextQueue by musicEngine.upNextQueue.collectAsStateWithLifecycle()

    val seasonalPinned = remember(cycleState, settings.seasonalPlaylistsMap) {
        if (cycleState.isEnabled && cycleState.season != CycleSeason.CLASSIC) {
            settings.seasonalPlaylistsMap[cycleState.season.name]
        } else {
            null
        }
    }

    var roomMode by rememberSaveable { mutableStateOf(MusicRoomMode.CRATE) }
    var activeDivider by rememberSaveable {
        mutableStateOf(
            when {
                seasonalPinned != null -> CrateDivider.TODAY
                isSpotifyAuthorized || crateState.recentlySpun.isNotEmpty() -> CrateDivider.RECENT
                else -> CrateDivider.LOCAL
            }
        )
    }
    var activeCrateItem by remember { mutableStateOf<MusicCatalogItem?>(null) }
    var showMoreOptionsMenu by remember { mutableStateOf(false) }

    // Sheet toggles (Ambience, Search, Library, Queue, Record Sleeve, Sleep slip)
    var showSearchSheet by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAmbienceSheet by remember { mutableStateOf(false) }
    var showSleepSlip by remember { mutableStateOf(false) }
    var activeSleepPresetMinutes by remember { mutableStateOf<Int?>(null) }
    var lyricsExpanded by rememberSaveable { mutableStateOf(false) }
    var savedLyric by rememberSaveable { mutableStateOf("") }

    // Advance the lyric clock independently of recomposition/player callbacks.
    // Spotify's position events can arrive irregularly; this keeps the active line moving smoothly.
    var lyricClockPositionMs by remember { mutableLongStateOf(playerState.positionMs) }
    LaunchedEffect(playerState.positionMs) {
        lyricClockPositionMs = playerState.positionMs
    }
    LaunchedEffect(playerState.isPlaying, playerState.positionMs) {
        if (!playerState.isPlaying) return@LaunchedEffect
        val anchorPosition = playerState.positionMs
        val anchorTime = SystemClock.elapsedRealtime()
        while (true) {
            delay(60L)
            lyricClockPositionMs = anchorPosition + (SystemClock.elapsedRealtime() - anchorTime)
        }
    }

    // Inline Record Sleeve Tracklist Sheet state
    var inspectedSleeve by remember { mutableStateOf<RecordSleeveTarget?>(null) }
    var sleeveTracks by remember { mutableStateOf<List<MusicCatalogItem>>(emptyList()) }
    var isLoadingSleeve by remember { mutableStateOf(false) }
    var sleeveError by remember { mutableStateOf<String?>(null) }

    // Spotify Search & Library state
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf(SpotifySearchResults()) }
    var searchError by remember { mutableStateOf<String?>(null) }

    var likedSongs by remember { mutableStateOf<List<MusicCatalogItem>>(emptyList()) }
    var recentlyPlayed by remember { mutableStateOf<List<MusicCatalogItem>>(emptyList()) }
    var playlists by remember { mutableStateOf<List<MusicCatalogItem>>(emptyList()) }
    var isLoadingLibrary by remember { mutableStateOf(false) }
    var libraryError by remember { mutableStateOf<String?>(null) }
    var libraryLoadedOnce by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<MusicCatalogItem?>(null) }
    var playlistItemsResult by remember { mutableStateOf<PlaylistItemsResult?>(null) }

    BackHandler {
        if (roomMode == MusicRoomMode.TURNTABLE) {
            roomMode = MusicRoomMode.CRATE
        } else {
            onBack()
        }
    }

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            scope.launch { musicEngine.localController.loadDeviceAudioTracks() }
        } else {
            onToast("You can still pick audio files anytime via Pick Files.")
        }
    }

    val safAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val added = musicEngine.localController.addPickedAudioUris(uris)
                if (added.isNotEmpty()) {
                    onToast("Added ${added.size} track${if (added.size == 1) "" else "s"} to Local Mixtape")
                }
            }
        }
    }

    LaunchedEffect(isSpotifyAuthorized) {
        if (!isSpotifyAuthorized) {
            libraryLoadedOnce = false
        } else {
            musicEngine.refreshRecordCrate()
        }
    }

    LaunchedEffect(activeDivider, isSpotifyAuthorized) {
        if (activeDivider == CrateDivider.MOODS && crateState.moodCrateTracks.isEmpty()) {
            val stamp = PaperfoldMoodQuickStamps.firstOrNull { it.id == crateState.selectedMoodStampId }
                ?: PaperfoldMoodQuickStamps.first()
            musicEngine.loadMoodCrateStack(stamp, seasonalPinned)
        }
        if (activeDivider == CrateDivider.LOCAL && hasAudioPermission && localTracks.isEmpty()) {
            musicEngine.localController.loadDeviceAudioTracks()
        }
    }

    fun launchSpotifyConnect() {
        val activity = context.findActivity() ?: return
        scope.launch {
            val launched = musicEngine.spotifyController.launchPkceLogin(activity)
            if (!launched) {
                val err = musicEngine.spotifyController.state.value.errorMessage
                if (!err.isNullOrBlank()) onToast(err)
            }
        }
    }

    fun runSearch(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty() || !isSpotifyAuthorized) return
        searchQuery = trimmed
        onRecordSearch(trimmed)
        scope.launch {
            isSearching = true
            searchError = null
            val res = musicEngine.spotifyController.webApi.search(trimmed)
            res.onSuccess { searchResults = it }
                .onFailure { searchError = it.message }
            isSearching = false
        }
    }

    fun inspectRecordSleeve(target: RecordSleeveTarget) {
        inspectedSleeve = target
        sleeveTracks = emptyList()
        sleeveError = null
        if (!isSpotifyAuthorized) {
            sleeveError = "Connect Spotify to view full track listings."
            return
        }
        scope.launch {
            isLoadingSleeve = true
            val api = musicEngine.spotifyController.webApi
            val res = when (target) {
                is RecordSleeveTarget.Album -> {
                    val albumId = target.item.albumId ?: target.item.id
                    api.getAlbumTracks(albumId = albumId, fallbackArtworkUrl = target.item.artworkUrl, fallbackAlbumName = target.item.title)
                }
                is RecordSleeveTarget.Artist -> {
                    api.searchArtistTracks(artistName = target.artistName)
                }
            }
            res.onSuccess { sleeveTracks = it }
                .onFailure { sleeveError = it.message }
            isLoadingSleeve = false
        }
    }

    fun refreshLibrary() {
        if (!isSpotifyAuthorized) return
        scope.launch {
            isLoadingLibrary = true
            libraryError = null
            val api = musicEngine.spotifyController.webApi
            val plRes = api.getMyPlaylists()
            val likedRes = api.getLikedSongs()
            val recentRes = api.getRecentlyPlayed()
            plRes.onSuccess { playlists = it }
            likedRes.onSuccess { likedSongs = it }
            recentRes.onSuccess { recentlyPlayed = it }
            libraryError = plRes.exceptionOrNull()?.message
                ?: likedRes.exceptionOrNull()?.message
                ?: recentRes.exceptionOrNull()?.message
            isLoadingLibrary = false
            libraryLoadedOnce = true
        }
    }

    fun openPlaylistInLibrary(pl: MusicCatalogItem) {
        selectedPlaylist = pl
        playlistItemsResult = null
        showLibrarySheet = true
        scope.launch {
            playlistItemsResult = musicEngine.spotifyController.webApi.getPlaylistItems(pl.id, pl.uri)
        }
    }

    fun spinFromCrate(item: MusicCatalogItem) {
        musicEngine.playCatalogItem(item)
        roomMode = MusicRoomMode.TURNTABLE
    }

    LaunchedEffect(showLibrarySheet, isSpotifyAuthorized) {
        if (showLibrarySheet && isSpotifyAuthorized && !libraryLoadedOnce) {
            refreshLibrary()
        }
        if (showLibrarySheet && hasAudioPermission && localTracks.isEmpty()) {
            musicEngine.localController.loadDeviceAudioTracks()
        }
    }

    AnimatedContent(
        targetState = roomMode,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(150)).togetherWith(fadeOut(tween(120)))
            } else if (targetState == MusicRoomMode.TURNTABLE) {
                (slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = tween(320, easing = PaperMotionSpecs.EnvelopeSlideEase)
                ) + fadeIn(tween(240))).togetherWith(fadeOut(tween(180)))
            } else {
                (fadeIn(tween(240)) + slideInVertically(
                    initialOffsetY = { -it / 6 },
                    animationSpec = tween(280, easing = PaperMotionSpecs.EnvelopeSlideEase)
                )).togetherWith(
                    slideOutVertically(targetOffsetY = { it / 4 }, animationSpec = tween(220)) + fadeOut(tween(180))
                )
            }
        },
        label = "music_room_mode_transition",
        modifier = modifier
            .fillMaxSize()
            .paperDeskBackdrop(colors)
            .testTag("turntable_screen")
    ) { mode ->
        when (mode) {
            MusicRoomMode.CRATE -> {
                // Mode A — "The Record Crate" (4 calm vertical layers, zero boxed clutter)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .navigationBarsPadding()
                        .testTag("crate_browse_mode"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Layer 1: Minimal Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                onBack()
                            },
                            modifier = Modifier.testTag("turntable_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Desk",
                                tint = colors.inkPrimary
                            )
                        }

                        Text(
                            text = "Music Room",
                            style = typo.displayTitle.copy(fontSize = 24.sp),
                            color = colors.inkPrimary
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    showSearchSheet = true
                                },
                                modifier = Modifier.testTag("music_open_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search records",
                                    tint = colors.inkPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    showLibrarySheet = true
                                },
                                modifier = Modifier.testTag("music_open_library_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LibraryMusic,
                                    contentDescription = "Open library & files",
                                    tint = colors.inkPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Layer 2: Hero Physical 3D Wooden Vinyl Crate (~62% vertical space, generous linen breathing room)
                    VinylCrateBrowser(
                        crateState = crateState,
                        localTracks = localTracks,
                        isSpotifyConfigured = musicEngine.isSpotifyAvailable,
                        isSpotifyAuthorized = isSpotifyAuthorized,
                        cycleModeEnabled = cycleState.isEnabled,
                        activeSeason = cycleState.season,
                        seasonalPinned = seasonalPinned,
                        activeDivider = activeDivider,
                        onSelectDivider = { activeDivider = it },
                        onSelectMoodStamp = { stamp -> musicEngine.loadMoodCrateStack(stamp, seasonalPinned) },
                        onActiveItemChanged = { activeCrateItem = it },
                        onSpinItem = { item -> spinFromCrate(item) },
                        onConnectSpotify = { launchSpotifyConnect() },
                        hapticsEnabled = settings.hapticsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Layer 3: Active Sleeve Caption & Clean Horizontal Actions (no outer heavy box)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .testTag("crate_active_caption"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val active = activeCrateItem
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = active?.title ?: "Ready in the crate",
                                style = typo.cardCover.copy(fontSize = 20.sp),
                                color = colors.inkPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = active?.subtitle?.takeIf { it.isNotBlank() }
                                    ?: if (musicEngine.isSpotifyAvailable) "Flip sleeves or tap to pull record"
                                    else "Local mixtape & ambient vinyls",
                                style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (active != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                        spinFromCrate(active)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.waxOxbloodRose,
                                    border = BorderStroke(1.dp, colors.antiqueBrass),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("crate_spin_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = Color(0xFFFAF6F0),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Spin",
                                            style = typo.stampMono.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = Color(0xFFFAF6F0)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        PaperHaptics.softTick(view, settings.hapticsEnabled)
                                        if (active.type == CatalogItemType.ALBUM) {
                                            inspectRecordSleeve(RecordSleeveTarget.Album(active))
                                        } else {
                                            musicEngine.enqueueItem(active) { msg -> onToast(msg) }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.cardstockPrimary.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, colors.hairline),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("crate_enqueue_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (active.type == CatalogItemType.ALBUM) "Sleeve" else "+ Queue",
                                            style = typo.stampMono.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
                                            color = colors.inkPrimary
                                        )
                                    }
                                }

                                Box {
                                    IconButton(
                                        onClick = {
                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                            showMoreOptionsMenu = true
                                        },
                                        modifier = Modifier.testTag("crate_more_options_button")
                                    ) {
                                        Icon(
                                            Icons.Outlined.MoreHoriz,
                                            contentDescription = "More record options",
                                            tint = colors.inkSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    TrackOptionsDropdownMenu(
                                        expanded = showMoreOptionsMenu,
                                        item = active,
                                        onDismiss = { showMoreOptionsMenu = false },
                                        onPlay = { spinFromCrate(active) },
                                        onEnqueue = { musicEngine.enqueueItem(active) { msg -> onToast(msg) } },
                                        onSaveToLibrary = { musicEngine.saveTrackToLibrary(active) { msg -> onToast(msg) } },
                                        onInspectAlbum = active.albumId?.let { { inspectRecordSleeve(RecordSleeveTarget.Album(active)) } }
                                            ?: if (active.type == CatalogItemType.ALBUM) { { inspectRecordSleeve(RecordSleeveTarget.Album(active)) } } else null,
                                        onInspectArtist = active.artistName.ifBlank { active.subtitle.substringBefore(",").trim() }
                                            .takeIf { it.isNotBlank() && active.uri.startsWith("spotify:") }
                                            ?.let { artist -> { inspectRecordSleeve(RecordSleeveTarget.Artist(artist, active.artworkUrl)) } },
                                        onOpenPlaylist = if (active.type == CatalogItemType.PLAYLIST) { { openPlaylistInLibrary(active) } } else null
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Layer 4: Slim Floating Mini-Deck (pinned cleanly at bottom -> expands into Full Turntable)
                    CrateBottomMiniDeck(
                        playerState = playerState,
                        hapticsEnabled = settings.hapticsEnabled,
                        onExpandToTurntable = {
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                            roomMode = MusicRoomMode.TURNTABLE
                        },
                        onTogglePlayPause = {
                            PaperHaptics.claspClick(view, settings.hapticsEnabled)
                            musicEngine.togglePlayPause()
                        },
                        onSkipNext = {
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                            musicEngine.skipNext()
                        },
                        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                    )
                }
            }

            MusicRoomMode.TURNTABLE -> {
                // Mode B — "Full Turntable" (Expanded Now Playing View; Ambience collapsed into bottom sheet)
                val scrollState = rememberScrollState()
                val heartScale by animateFloatAsState(
                    targetValue = if (playerState.isLiked) 1.14f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
                    label = "heart_like_bounce"
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .navigationBarsPadding()
                        .verticalScroll(scrollState)
                        .padding(bottom = 36.dp)
                        .testTag("full_turntable_mode"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header with smooth return to Crate + Back to Desk
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                roomMode = MusicRoomMode.CRATE
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardstockPrimary.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("turntable_to_crate_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Back to Crate",
                                    tint = colors.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Crate",
                                    style = typo.stampMono.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                    color = colors.inkPrimary
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            RubberInkStamp(
                                text = "33⅓ RPM",
                                inkColor = colors.antiqueBrass,
                                rotationDegrees = -1.0f
                            )
                            Text(
                                text = "Vintage Turntable",
                                style = typo.displayTitle.copy(fontSize = 23.sp),
                                color = colors.inkPrimary
                            )
                        }

                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                onBack()
                            },
                            modifier = Modifier.testTag("turntable_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Desk",
                                tint = colors.inkPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                    // Wide vintage console: spinning record at left, taped sleeve and metadata at right.
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (colors.isDark) Color(0xFF352E2A) else Color(0xFFF7F2EA),
                        border = BorderStroke(1.2.dp, if (colors.isDark) colors.hairline else Color(0xFFC9BBA5)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .aspectRatio(1.56f)
                            .paperElevationShadow(7.dp, shape = RoundedCornerShape(16.dp))
                            .paperFiberGrain()
                            .stitchedBorder(insetDp = 10.dp, cornerRadiusDp = 12.dp)
                    ) {
                        Box(Modifier.fillMaxSize().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                VintageVinylTurntable(
                                    isPlaying = playerState.isPlaying,
                                    albumArtBitmap = playerState.albumArtBitmap,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onTogglePlay = { musicEngine.togglePlayPause() },
                                    modifier = Modifier.weight(0.64f).zIndex(2f),
                                    frameless = true
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(0.32f)
                                        .fillMaxSize()
                                        .padding(start = 1.dp, end = 14.dp, top = 3.dp, bottom = 3.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (colors.isDark) Color(0xFF352E2A) else Color(0xFFFAF6F0))
                                        .paperElevationShadow(3.dp, shape = RoundedCornerShape(6.dp))
                                        .border(0.7.dp, Color(0xFFE6D8C7), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(10.dp)
                                            .offset(y = (-8).dp)
                                            .graphicsLayer { rotationZ = -3f }
                                            .background(Color(0xFFE5CFC9).copy(alpha = 0.72f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 98.dp)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(1.dp))
                                            .border(1.dp, colors.hairline)
                                    ) {
                                        playerState.albumArtBitmap?.let { art ->
                                            Image(
                                                bitmap = art.asImageBitmap(),
                                                contentDescription = "Album artwork",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } ?: Box(Modifier.fillMaxSize().background(Color(0xFFE6D4C8)), contentAlignment = Alignment.Center) {
                                            Text("✿", color = Color(0xFFFAF6F0))
                                        }
                                    }
                                    Text(
                                        playerState.title.ifBlank { "A quiet record" },
                                        style = typo.cardCover.copy(fontSize = 13.sp),
                                        color = colors.inkPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        playerState.artist.ifBlank { "Paperfold listening room" },
                                        style = typo.bodyWarm.copy(fontSize = 10.sp, fontStyle = FontStyle.Italic),
                                        color = colors.inkSecondary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.8.dp, colors.antiqueBrass.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                            .background(colors.cardstockPrimary)
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            if (playerState.source == MusicSource.SPOTIFY) "● SPOTIFY" else "● LOCAL",
                                            style = typo.stampMono.copy(fontSize = 7.5.sp, letterSpacing = 0.7.sp),
                                            color = colors.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            listOf(
                                Alignment.TopStart, Alignment.TopEnd,
                                Alignment.BottomStart, Alignment.BottomEnd
                            ).forEach { corner ->
                                Box(
                                    Modifier.align(corner).padding(5.dp).size(9.dp)
                                        .clip(CircleShape)
                                        .background(Brush.radialGradient(listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow)))
                                        .border(0.5.dp, colors.brassShadow, CircleShape)
                                )
                            }
                            PressedFlowerSprig(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 8.dp, bottom = 8.dp)
                                    .size(width = 48.dp, height = 92.dp)
                            )
                        }
                    }

                    // Overlapping torn-edge lyric papers with a rose backing sheet and brass bookmark.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .testTag("turntable_lyric_sheet")
                            .clickable {
                                PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                                lyricsExpanded = !lyricsExpanded
                            }
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 7.dp, end = 2.dp, top = 8.dp, bottom = 5.dp)
                                .height(if (lyricsExpanded) 280.dp else 218.dp)
                                .graphicsLayer { rotationZ = 1.5f }
                                .clip(TornPaperShape(roughness = 2.2f))
                                .background(Color(0xFFE8D4D3))
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 3.dp, end = 7.dp, top = 4.dp, bottom = 8.dp)
                                .height(if (lyricsExpanded) 280.dp else 218.dp)
                                .graphicsLayer { rotationZ = -2.0f }
                                .clip(TornPaperShape(roughness = 2.0f))
                                .background(Color(0xFFDECBB8))
                                .border(1.dp, Color(0xFFCBBBA4), TornPaperShape(roughness = 2.0f))
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .height(if (lyricsExpanded) 280.dp else 218.dp)
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(TornPaperShape(roughness = 2.2f))
                                .background(Color(0xFF6B5140).copy(alpha = 0.15f))
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .height(if (lyricsExpanded) 280.dp else 218.dp)
                                .clip(TornPaperShape(roughness = 2.2f))
                                .background(if (colors.isDark) Color(0xFF352E2A) else Color(0xFFFAF6F0))
                                .paperFiberGrain(alpha = 0.035f, seed = 241)
                                .border(1.dp, Color(0xFFD2C1A9), TornPaperShape(roughness = 2.2f))
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Lyrics", style = typo.cardCover.copy(fontSize = 23.sp, fontStyle = FontStyle.Italic), color = colors.inkPrimary)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (colors.isDark) Color(0xFF352E2A) else Color(0xFFFAF6F0),
                                    border = BorderStroke(0.8.dp, Color(0xFFD2C5B4))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(
                                            if (lyricsState?.status == LyricsStatus.SYNCED) Color(0xFF5B9A68) else colors.antiqueBrass
                                        ))
                                        Text(
                                            when (lyricsState?.status) {
                                                LyricsStatus.SYNCED -> "SYNCED"
                                                LyricsStatus.PLAIN -> "PLAIN"
                                                LyricsStatus.INSTRUMENTAL -> "INSTRUMENTAL"
                                                LyricsStatus.LOADING -> "LOADING"
                                                else -> "OFFLINE"
                                            },
                                            style = typo.stampMono.copy(fontSize = 7.5.sp, letterSpacing = 0.7.sp),
                                            color = colors.inkSecondary
                                        )
                                    }
                                }
                            }
                            val currentLineIndex = lyricsState?.lines?.indexOfLast { it.timeMs <= lyricClockPositionMs && it.text.isNotBlank() } ?: -1
                            val lines = lyricsState?.lines.orEmpty()
                            val centerLine = if (currentLineIndex < 0) 2 else currentLineIndex
                            val lineOffsets = if (lyricsExpanded) -3..3 else -2..2
                            val visibleSlots = lineOffsets.map { offset -> (centerLine + offset) to lines.getOrNull(centerLine + offset) }
                            when (lyricsState?.status) {
                                LyricsStatus.SYNCED -> {
                                    Spacer(Modifier.height(1.dp))
                                    visibleSlots.forEach { (lineIndex, line) ->
                                        val active = line != null && lineIndex == currentLineIndex && line.text.isNotBlank()
                                        if (active && line != null) {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                WatercolorLyricStroke(Modifier.matchParentSize())
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    DoubleLeafSprig(Modifier.size(16.dp, 10.dp).graphicsLayer { rotationZ = -18f })
                                                    Text(
                                                        line.text,
                                                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 3.dp).zIndex(1f),
                                                        style = typo.cardCover.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                                                        color = Color(0xFF2B2522),
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    DoubleLeafSprig(Modifier.size(16.dp, 10.dp).graphicsLayer { rotationZ = 18f })
                                                }
                                            }
                                        } else if (line != null && line.text.isNotBlank()) {
                                            Box(Modifier.fillMaxWidth().height(if (lyricsExpanded) 27.dp else 25.dp), contentAlignment = Alignment.Center) {
                                                Text(line.text, modifier = Modifier.fillMaxWidth(0.94f), style = typo.cardCover.copy(fontSize = 14.sp), color = colors.inkMuted.copy(alpha = 0.82f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                                LyricsStatus.PLAIN -> Text(
                                    lyricsState?.plainLyrics.orEmpty(),
                                    style = typo.cardCover.copy(fontSize = 15.sp),
                                    color = colors.inkPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = if (lyricsExpanded) 8 else 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                LyricsStatus.INSTRUMENTAL -> Text("♪", style = typo.displayTitle.copy(fontSize = 30.sp), color = colors.antiqueBrass)
                                LyricsStatus.LOADING, LyricsStatus.NOT_FOUND, null -> Text(
                                    if (lyricsState?.status == LyricsStatus.LOADING) "Preparing this little lyric sheet…" else "No lyric sheet found for this record.",
                                    style = typo.cardCover.copy(fontSize = 15.sp),
                                    color = colors.inkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(Modifier.weight(1f, fill = false))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Canvas(
                                    modifier = Modifier.size(width = 18.dp, height = 25.dp).clickable {
                                        val line = lyricsState?.lines?.getOrNull(currentLineIndex)?.text.orEmpty()
                                        if (line.isNotBlank()) {
                                            savedLyric = line
                                            onToast("Lyric saved")
                                            PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                        } else onToast("No current lyric to save")
                                    }
                                ) {
                                    val path = Path().apply {
                                        moveTo(size.width * 0.18f, size.height * 0.08f)
                                        lineTo(size.width * 0.82f, size.height * 0.08f)
                                        lineTo(size.width * 0.82f, size.height * 0.92f)
                                        lineTo(size.width * 0.50f, size.height * 0.68f)
                                        lineTo(size.width * 0.18f, size.height * 0.92f)
                                        close()
                                    }
                                    drawPath(path, Color(0xFFB49253), style = Stroke(width = 1.5.dp.toPx()))
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 1.dp, bottom = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(playerState.title.ifBlank { "A quiet record" }, style = typo.displayTitle.copy(fontSize = 24.sp), color = colors.inkPrimary, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(playerState.artist.ifBlank { "Paperfold listening room" }, style = typo.bodyWarm.copy(fontSize = 16.sp, fontStyle = FontStyle.Italic), color = colors.inkSecondary, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(8.dp)).border(0.8.dp, colors.antiqueBrass.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).background(colors.cardstockPrimary).padding(horizontal = 9.dp, vertical = 3.dp)) {
                            Text(if (playerState.source == MusicSource.SPOTIFY) "SPOTIFY" else "LOCAL", style = typo.stampMono.copy(fontSize = 8.sp, letterSpacing = 1.sp), color = colors.inkSecondary)
                        }
                    }

                    // Woven Silk Ribbon Seek Bar
                    MusicSeekRibbonSlider(
                        positionMs = playerState.positionMs,
                        durationMs = playerState.durationMs,
                        hapticsEnabled = settings.hapticsEnabled,
                        onSeekTo = { musicEngine.seekTo(it) },
                        ribbonColor = colors.waxOxbloodRose,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                    )

                    // Tactile Transport Control Row
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                musicEngine.toggleShuffle()
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (playerState.shuffleEnabled) colors.antiqueBrass.copy(alpha = 0.22f) else Color.Transparent)
                                .testTag("music_shuffle_button")
                        ) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (playerState.shuffleEnabled) colors.antiqueBrass else colors.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                musicEngine.skipPrevious()
                            },
                            modifier = Modifier.testTag("music_prev_button")
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = colors.inkPrimary, modifier = Modifier.size(28.dp))
                        }

                        Surface(
                            onClick = {
                                PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                musicEngine.togglePlayPause()
                            },
                            shape = CircleShape,
                            color = colors.waxOxbloodRose,
                            border = BorderStroke(2.dp, colors.antiqueBrass),
                            modifier = Modifier
                                .size(68.dp)
                                .paperElevationShadow(6.dp, shape = CircleShape)
                                .testTag("music_play_pause_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                colors.dustyRose.copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                    tint = Color(0xFFFAF6F0),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                musicEngine.skipNext()
                            },
                            modifier = Modifier.testTag("music_next_button")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = colors.inkPrimary, modifier = Modifier.size(28.dp))
                        }

                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                musicEngine.cycleRepeat()
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (playerState.repeatMode != RepeatMode.OFF) colors.antiqueBrass.copy(alpha = 0.22f) else Color.Transparent)
                                .testTag("music_repeat_button")
                        ) {
                            Icon(
                                imageVector = if (playerState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat mode",
                                tint = if (playerState.repeatMode != RepeatMode.OFF) colors.antiqueBrass else colors.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                musicEngine.toggleLike()
                            },
                            modifier = Modifier.testTag("music_like_button")
                        ) {
                            Icon(
                                imageVector = if (playerState.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Like track",
                                tint = if (playerState.isLiked) colors.waxOxbloodRose else colors.inkMuted,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = heartScale
                                        scaleY = heartScale
                                    }
                            )
                        }
                    }

                    // 3 neat utility pills: Queue · Sleep Timer · Ambience (Ambience opens clean bottom sheet!)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .testTag("turntable_utility_pills_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                showQueueSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (upNextQueue.isNotEmpty()) colors.cardstockSecondary else colors.cardstockPrimary,
                            border = BorderStroke(1.dp, if (upNextQueue.isNotEmpty()) colors.waxOxbloodRose.copy(alpha = 0.7f) else colors.hairline),
                            modifier = Modifier.height(48.dp).testTag("up_next_queue_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.QueueMusic,
                                    contentDescription = null,
                                    tint = if (upNextQueue.isNotEmpty()) colors.waxOxbloodRose else colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (upNextQueue.isNotEmpty()) "Queue (${upNextQueue.size})" else "Queue",
                                    style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 0.5.sp),
                                    color = colors.inkPrimary
                                )
                            }
                        }

                        val sleepSec = playerState.sleepTimerRemainingSec
                        Surface(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                showSleepSlip = !showSleepSlip
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (sleepSec != null || showSleepSlip) colors.cardstockSecondary else colors.cardstockPrimary,
                            border = BorderStroke(1.dp, if (sleepSec != null) colors.antiqueBrass else colors.hairline),
                            modifier = Modifier.height(48.dp).testTag("sleep_timer_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                PocketWatchSleepIcon(active = sleepSec != null, size = 22.dp)
                                Text(
                                    text = if (sleepSec != null) formatSecondsMmSs(sleepSec) else "Sleep Timer",
                                    style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 0.5.sp),
                                    color = colors.inkPrimary
                                )
                            }
                        }

                        val ambientActive = playerState.ambientTrack != AmbientTrack.NONE
                        Surface(
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                showAmbienceSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (ambientActive) colors.cardstockSecondary else colors.cardstockPrimary,
                            border = BorderStroke(1.dp, if (ambientActive) colors.sageLeafDeep else colors.hairline),
                            modifier = Modifier.height(48.dp).testTag("ambience_mixer_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.GraphicEq,
                                    contentDescription = null,
                                    tint = if (ambientActive) colors.sageLeafDeep else colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (ambientActive) playerState.ambientTrack.displayName else "Ambience",
                                    style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 0.5.sp),
                                    color = colors.inkPrimary
                                )
                            }
                        }
                    }

                    // Expandable Sleep Timer slip (collapsed by default)
                    AnimatedVisibility(
                        visible = showSleepSlip,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.cardstockPrimary,
                            border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Pause gently when the watch winds down",
                                    style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
                                    color = colors.inkSecondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val effectivePreset = if (playerState.sleepTimerRemainingSec == null) null else activeSleepPresetMinutes
                                    SleepTimerChoices.forEach { (label, mins) ->
                                        val selected = effectivePreset == mins
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (selected) colors.antiqueBrass.copy(alpha = 0.24f) else colors.cardstockSecondary.copy(alpha = 0.7f))
                                                .border(1.dp, if (selected) colors.antiqueBrass else colors.hairline, RoundedCornerShape(9.dp))
                                                .clickable {
                                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                    activeSleepPresetMinutes = mins
                                                    musicEngine.setSleepTimer(mins)
                                                    showSleepSlip = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                                .testTag("sleep_choice_$label")
                                        ) {
                                            Text(
                                                text = label,
                                                style = typo.stampMono.copy(fontSize = 9.5.sp),
                                                color = colors.inkPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Calm inline error message if disconnected/offline
                    AnimatedVisibility(visible = !playerState.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardstockPrimary.copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, colors.dustyRose.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                        ) {
                            Text(
                                text = playerState.errorMessage.orEmpty(),
                                style = typo.bodyUi.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic),
                                color = colors.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    // Bottom Sheets (Search, Library & Files, Ambience, Up Next Queue, Record Sleeve)
    if (showSearchSheet) {
        MusicSearchSheet(
            isSpotifyConfigured = musicEngine.isSpotifyAvailable,
            isSpotifyAuthorized = isSpotifyAuthorized,
            hapticsEnabled = settings.hapticsEnabled,
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onSubmitSearch = { runSearch(searchQuery) },
            recentSearches = settings.recentMusicSearches,
            onSelectRecentSearch = { term -> runSearch(term) },
            onClearRecentSearches = onClearSearches,
            isSearching = isSearching,
            searchResults = searchResults,
            searchError = searchError,
            onConnectSpotify = { launchSpotifyConnect() },
            onSwitchToLocalLibrary = { showLibrarySheet = true },
            onPlayCatalogItem = { item -> spinFromCrate(item) },
            onEnqueueItem = { item -> musicEngine.enqueueItem(item) { msg -> onToast(msg) } },
            onSaveToLibrary = { item -> musicEngine.saveTrackToLibrary(item) { msg -> onToast(msg) } },
            onOpenPlaylist = { pl -> openPlaylistInLibrary(pl) },
            onInspectSleeve = { target -> inspectRecordSleeve(target) },
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showLibrarySheet) {
        MusicLibrarySheet(
            isSpotifyConfigured = musicEngine.isSpotifyAvailable,
            isSpotifyAuthorized = isSpotifyAuthorized,
            hapticsEnabled = settings.hapticsEnabled,
            likedSongs = likedSongs,
            recentlyPlayed = recentlyPlayed,
            playlists = playlists,
            isLoadingLibrary = isLoadingLibrary,
            libraryError = libraryError,
            selectedPlaylist = selectedPlaylist,
            playlistItemsResult = playlistItemsResult,
            seasonalPlaylistsMap = settings.seasonalPlaylistsMap,
            cycleModeEnabled = cycleState.isEnabled,
            localTracks = localTracks,
            hasAudioPermission = hasAudioPermission,
            onRequestAudioPermission = { audioPermLauncher.launch(audioPermission) },
            onPickLocalAudioFiles = { safAudioLauncher.launch(arrayOf("audio/*")) },
            onConnectSpotify = { launchSpotifyConnect() },
            onPlayUri = { uri ->
                musicEngine.playUri(uri)
                roomMode = MusicRoomMode.TURNTABLE
            },
            onPlayCatalogItem = { item -> spinFromCrate(item) },
            onEnqueueItem = { item -> musicEngine.enqueueItem(item) { msg -> onToast(msg) } },
            onSaveToLibrary = { item -> musicEngine.saveTrackToLibrary(item) { msg -> onToast(msg) } },
            onOpenPlaylist = { pl -> openPlaylistInLibrary(pl) },
            onClosePlaylist = {
                selectedPlaylist = null
                playlistItemsResult = null
            },
            onInspectSleeve = { target -> inspectRecordSleeve(target) },
            onPinPlaylistToSeason = onPinPlaylistToSeason,
            onDismiss = { showLibrarySheet = false }
        )
    }

    if (showAmbienceSheet) {
        AmbienceBottomSheet(
            selectedTrack = playerState.ambientTrack,
            volume = playerState.ambientVolume,
            hapticsEnabled = settings.hapticsEnabled,
            onSelectTrack = { musicEngine.setAmbientTrack(it) },
            onVolumeChange = { musicEngine.setAmbientVolume(it) },
            onDismiss = { showAmbienceSheet = false }
        )
    }

    if (showQueueSheet) {
        UpNextQueueSheet(
            playerState = playerState,
            upNextQueue = upNextQueue,
            hapticsEnabled = settings.hapticsEnabled,
            onDismiss = { showQueueSheet = false },
            onPlayQueuedItem = { idx -> musicEngine.playQueuedItem(idx) },
            onRemoveQueuedItem = { idx -> musicEngine.removeQueueItem(idx) },
            onClearQueue = { musicEngine.clearUpNextQueue() }
        )
    }

    inspectedSleeve?.let { sleeve ->
        RecordSleeveSheet(
            target = sleeve,
            tracks = sleeveTracks,
            isLoading = isLoadingSleeve,
            errorMessage = sleeveError,
            hapticsEnabled = settings.hapticsEnabled,
            onDismiss = { inspectedSleeve = null },
            onPlayUri = { uri ->
                musicEngine.playUri(uri)
                roomMode = MusicRoomMode.TURNTABLE
            },
            onPlayCatalogItem = { item -> spinFromCrate(item) },
            onEnqueueItem = { item ->
                musicEngine.enqueueItem(item) { msg -> onToast(msg) }
            }
        )
    }
}

@Composable
private fun CrateBottomMiniDeck(
    playerState: MusicPlayerState,
    hapticsEnabled: Boolean,
    onExpandToTurntable: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val shape = RoundedCornerShape(14.dp)

    val displayTitle = when {
        playerState.title.isNotBlank() -> playerState.title
        playerState.ambientTrack != AmbientTrack.NONE -> playerState.ambientTrack.displayName
        else -> "Turntable resting"
    }
    val subtitleText = when {
        playerState.artist.isNotBlank() -> playerState.artist
        playerState.ambientTrack != AmbientTrack.NONE -> "Ambient soundscape"
        else -> "Tap to open Full Turntable"
    }

    Surface(
        onClick = {
            PaperHaptics.softTick(view, hapticsEnabled)
            onExpandToTurntable()
        },
        shape = shape,
        color = colors.cardstockPrimary.copy(alpha = if (colors.isDark) 0.96f else 0.98f),
        border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.6f)),
        modifier = modifier
            .paperElevationShadow(elevationDp = 4.dp, shape = shape)
            .paperFiberGrain(seed = 808)
            .stitchedBorder(
                color = colors.inkMuted.copy(alpha = 0.24f),
                insetDp = 4.dp,
                cornerRadiusDp = 11.dp,
                strokeWidthDp = 0.8.dp
            )
            .testTag("crate_mini_deck")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VinylDisc(
                isPlaying = playerState.isPlaying,
                albumArtBitmap = playerState.albumArtBitmap,
                size = 34.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = typo.bodyWarm.copy(fontSize = 14.5.sp),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = typo.bodyUi.copy(fontSize = 11.5.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("mini_deck_play_pause_button")
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                    tint = colors.waxOxbloodRose,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onSkipNext,
                modifier = Modifier.testTag("mini_deck_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}


private data class TornPaperShape(val roughness: Float = 7f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): Outline {
        val path = Path()
        val step = 10.5f
        val amplitude = roughness.coerceIn(0.8f, 2.5f)
        fun irregular(index: Int, amplitude: Float, phase: Float): Float {
            val wave = kotlin.math.sin(index * 0.71f + phase) * 0.52f +
                kotlin.math.sin(index * 0.29f + phase * 1.7f) * 0.31f +
                kotlin.math.sin(index * 1.13f + phase * 0.4f) * 0.17f
            return (wave * amplitude).coerceIn(-amplitude, amplitude)
        }
        var i = 0
        path.moveTo(0f, amplitude + irregular(i++, amplitude, 0f))
        var x = 0f
        while (x < size.width) {
            x = (x + step).coerceAtMost(size.width)
            path.lineTo(x, amplitude + irregular(i++, amplitude, 0.4f))
        }
        var y = 0f
        while (y < size.height) {
            y = (y + step).coerceAtMost(size.height)
            path.lineTo(size.width - amplitude + irregular(i++, amplitude, 1.7f), y)
        }
        x = size.width
        while (x > 0f) {
            x = (x - step).coerceAtLeast(0f)
            path.lineTo(x, size.height - amplitude + irregular(i++, amplitude, 2.6f))
        }
        y = size.height
        while (y > 0f) {
            y = (y - step).coerceAtLeast(0f)
            path.lineTo(amplitude + irregular(i++, amplitude, 3.4f), y)
        }
        path.close()
        return Outline.Generic(path)
    }
}


@Composable
private fun PressedFlowerSprig(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stem = Color(0xFF8D896A)
        val center = Offset(size.width * 0.49f, size.height * 0.28f)
        val stemPath = Path().apply {
            moveTo(size.width * 0.48f, size.height * 0.98f)
            cubicTo(size.width * 0.46f, size.height * 0.76f, size.width * 0.55f, size.height * 0.55f, center.x, center.y + size.height * 0.04f)
        }
        drawPath(stemPath, stem, style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round))
        val leftLeaf = Path().apply {
            moveTo(size.width * 0.48f, size.height * 0.73f)
            quadraticTo(size.width * 0.10f, size.height * 0.60f, size.width * 0.19f, size.height * 0.78f)
            quadraticTo(size.width * 0.34f, size.height * 0.80f, size.width * 0.48f, size.height * 0.73f)
        }
        val rightLeaf = Path().apply {
            moveTo(size.width * 0.49f, size.height * 0.56f)
            quadraticTo(size.width * 0.85f, size.height * 0.43f, size.width * 0.82f, size.height * 0.61f)
            quadraticTo(size.width * 0.64f, size.height * 0.65f, size.width * 0.49f, size.height * 0.56f)
        }
        drawPath(leftLeaf, Color(0xFF9A9B7B))
        drawPath(rightLeaf, Color(0xFF9A9B7B))
        drawPath(leftLeaf, stem.copy(alpha = 0.7f), style = Stroke(width = 0.6.dp.toPx()))
        drawPath(rightLeaf, stem.copy(alpha = 0.7f), style = Stroke(width = 0.6.dp.toPx()))
        // translucent blush washi, behind the petals and transparent around it
        rotate(-24f, Offset(size.width * 0.5f, size.height * 0.35f)) {
            drawRoundRect(
                Color(0xFFE5CFC9).copy(alpha = 0.65f),
                topLeft = Offset(size.width * 0.34f, size.height * 0.32f),
                size = Size(size.width * 0.32f, size.height * 0.07f),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
        }
        // Tiny diagonal blush tape secures the lower stem to the plinth.
        rotate(-28f, Offset(size.width * 0.49f, size.height * 0.83f)) {
            drawRoundRect(
                color = Color(0xFFE5CFC9).copy(alpha = 0.65f),
                topLeft = Offset(size.width * 0.25f, size.height * 0.79f),
                size = Size(size.width * 0.50f, size.height * 0.087f),
                cornerRadius = CornerRadius(1.5.dp.toPx())
            )
        }
        for (i in 0 until 8) {
            rotate(i * 45f, center) {
                drawOval(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFF8EC), Color(0xFFF5E9D5), Color(0xFFE9C6AE))),
                    topLeft = Offset(center.x - size.width * 0.075f, center.y - size.height * 0.19f),
                    size = Size(size.width * 0.15f, size.height * 0.19f)
                )
            }
        }
        drawCircle(Color(0xFFD3A85F), size.width * 0.038f, center)
    }
}

@Composable
private fun DoubleLeafSprig(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val ink = Color(0xFFC89EA0)
        val stem = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.88f)
            quadraticTo(size.width * 0.42f, size.height * 0.42f, size.width * 0.94f, size.height * 0.12f)
        }
        drawPath(stem, ink, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
        val leaf1 = Path().apply {
            moveTo(size.width * 0.36f, size.height * 0.57f)
            quadraticTo(size.width * 0.10f, size.height * 0.05f, size.width * 0.58f, size.height * 0.34f)
            quadraticTo(size.width * 0.54f, size.height * 0.50f, size.width * 0.36f, size.height * 0.57f)
        }
        val leaf2 = Path().apply {
            moveTo(size.width * 0.60f, size.height * 0.38f)
            quadraticTo(size.width * 0.58f, size.height * 0.02f, size.width * 0.94f, size.height * 0.12f)
            quadraticTo(size.width * 0.83f, size.height * 0.38f, size.width * 0.60f, size.height * 0.38f)
        }
        drawPath(leaf1, ink)
        drawPath(leaf2, ink)
    }
}

@Composable
private fun WatercolorLyricStroke(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.02f, size.height * 0.56f)
            cubicTo(size.width * 0.18f, size.height * 0.10f, size.width * 0.32f, size.height * 0.34f, size.width * 0.50f, size.height * 0.28f)
            cubicTo(size.width * 0.70f, size.height * 0.16f, size.width * 0.86f, size.height * 0.46f, size.width * 0.98f, size.height * 0.40f)
            cubicTo(size.width * 0.88f, size.height * 0.88f, size.width * 0.72f, size.height * 0.70f, size.width * 0.50f, size.height * 0.78f)
            cubicTo(size.width * 0.30f, size.height * 0.88f, size.width * 0.14f, size.height * 0.62f, size.width * 0.02f, size.height * 0.56f)
            close()
        }
        drawPath(path, Color(0xFFEDD5D4).copy(alpha = 0.84f))
        drawPath(path, Color(0xFFF4E4E0).copy(alpha = 0.40f), style = Stroke(width = 1.dp.toPx()))
    }
}
