package com.example.data.music

import android.content.Context
import com.example.data.PaperfoldRepository
import com.example.data.SeasonalPlaylistRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Single unified audio facade for the Vintage Vinyl Music Room.
 * Exposes one StateFlow<MusicPlayerState> regardless of active source (SPOTIFY | LOCAL),
 * manages the sleep timer (with smooth fade-out on local audio), Up Next queue,
 * Record Crate discovery shelves, Room playback memory, and cozy ambience.
 */
class MusicEngine(
    context: Context,
    private val scope: CoroutineScope,
    val spotifyController: SpotifyController = SpotifyController(context, scope),
    val localController: LocalAudioController = LocalAudioController(context),
    private val repository: PaperfoldRepository? = null
) {
    private val lyricsRepository = LyricsRepository(context, repository?.cachedLyricsDao, spotifyController.webApi.sharedHttpClient())
    private val _lyrics = MutableStateFlow<LyricsResult?>(null)
    val lyrics: StateFlow<LyricsResult?> = _lyrics.asStateFlow()

    private val activeSource = MutableStateFlow(MusicSource.LOCAL)
    private val sleepTimerRemainingSec = MutableStateFlow<Int?>(null)
    private val _miniPlayerDismissed = MutableStateFlow(false)
    val miniPlayerDismissed: StateFlow<Boolean> = _miniPlayerDismissed

    private val _upNextQueue = MutableStateFlow<List<MusicCatalogItem>>(emptyList())
    val upNextQueue: StateFlow<List<MusicCatalogItem>> = _upNextQueue.asStateFlow()

    private val _inMemoryRecentSpun = MutableStateFlow<List<MusicCatalogItem>>(emptyList())
    private val persistedRecentSpun = repository?.recentSpun ?: flowOf(emptyList())
    val recentSpun: StateFlow<List<MusicCatalogItem>> = combine(
        persistedRecentSpun,
        _inMemoryRecentSpun
    ) { rows, memory ->
        val persisted = rows.map { row ->
            MusicCatalogItem(
                id = row.trackId,
                uri = row.uri,
                type = CatalogItemType.TRACK,
                title = row.title,
                subtitle = row.artist,
                artworkUrl = row.artworkUrl,
                durationMs = row.durationMs,
                isPlayable = true,
                artistName = row.artist.substringBefore(",").trim()
            )
        }
        val persistedByUri = persisted.associateBy { it.uri }
        val optimistic = memory.map { item ->
            val stored = persistedByUri[item.uri]
            item.copy(
                artworkUrl = item.artworkUrl ?: stored?.artworkUrl,
                durationMs = item.durationMs.takeIf { it > 0L } ?: (stored?.durationMs ?: 0L),
                albumName = item.albumName.ifBlank { stored?.albumName.orEmpty() }
            )
        }
        (optimistic + persisted.filterNot { stored -> memory.any { it.uri == stored.uri } })
            .distinctBy { it.uri }
            .take(20)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    private val _remoteCrateData = MutableStateFlow(RecordCrateState())
    private val _moodCrateTracks = MutableStateFlow<List<MusicCatalogItem>>(emptyList())
    private val _selectedMoodStampId = MutableStateFlow("soft_and_slow")
    private val _isLoadingMoodCrate = MutableStateFlow(false)
    private var crateLoadedOnce = false

    private var sleepTimerJob: Job? = null
    private var positionTickerJob: Job? = null
    private var breatherAmbienceJob: Job? = null
    private var breatherOwnsAmbience: Boolean = false

    val localTracks: StateFlow<List<LocalAudioTrack>> = localController.tracks
    val isSpotifyAuthorized: StateFlow<Boolean> = spotifyController.isAuthorized
    val spotifyDisplayName: StateFlow<String?> = spotifyController.displayName
    val isSpotifyAvailable: Boolean get() = SpotifyConfig.isConfigured

    val state: StateFlow<MusicPlayerState> = combine(
        activeSource,
        spotifyController.state,
        localController.state,
        sleepTimerRemainingSec
    ) { source, spotify, local, sleepSec ->
        val base = if (source == MusicSource.SPOTIFY && SpotifyConfig.isConfigured) {
            spotify
        } else {
            local
        }
        base.copy(
            source = if (SpotifyConfig.isConfigured) source else MusicSource.LOCAL,
            sleepTimerRemainingSec = sleepSec,
            ambientTrack = local.ambientTrack,
            ambientVolume = local.ambientVolume
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = MusicPlayerState(
            source = MusicSource.LOCAL
        )
    )

    val crateState: StateFlow<RecordCrateState> = combine(
        _remoteCrateData,
        recentSpun,
        _moodCrateTracks,
        _selectedMoodStampId,
        _isLoadingMoodCrate
    ) { remote, localRecent, moodTracks, moodId, loadingMood ->
        // Local playback events are newest and authoritative; remote Spotify history fills gaps.
        val mergedRecent = (localRecent + remote.recentlySpun)
            .distinctBy { it.uri }
            .take(20)
        remote.copy(
            recentlySpun = mergedRecent,
            moodCrateTracks = moodTracks,
            selectedMoodStampId = moodId,
            isLoadingMoodCrate = loadingMood
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RecordCrateState()
    )

    init {
        positionTickerJob = scope.launch {
            while (isActive) {
                if (activeSource.value == MusicSource.LOCAL && localController.state.value.isPlaying) {
                    localController.refreshPosition()
                }
                delay(500L)
            }
        }
        scope.launch {
            var lyricsTrackKey = ""
            state.collect { player ->
                val uri = player.trackUri
                val key = if (uri.isBlank()) "" else "${player.source.name}:$uri|${player.title}|${player.artist}"
                if (key != lyricsTrackKey) {
                    lyricsTrackKey = key
                    if (key.isBlank()) {
                        _lyrics.value = null
                    } else {
                        _lyrics.value = LyricsResult(LyricsStatus.LOADING)
                        val result = lyricsRepository.getLyrics(
                            trackKey = "${player.source.name}:$uri",
                            artist = player.artist,
                            title = player.title,
                            album = player.albumName,
                            durationMs = player.durationMs,
                            localTrackUri = uri.takeUnless { it.startsWith("spotify:") }
                        )
                        if (lyricsTrackKey == key) _lyrics.value = result
                    }
                }
            }
        }
        scope.launch {
            var previousUri = ""
            var previousPositionMs = 0L
            var previousWasPlaying = false
            state.collect { player ->
                val uri = player.trackUri
                val restartedSameTrack = uri.isNotBlank() &&
                    uri == previousUri &&
                    player.isPlaying &&
                    previousWasPlaying &&
                    previousPositionMs > 30_000L &&
                    player.positionMs + 10_000L < previousPositionMs
                val newlyStarted = uri.isNotBlank() &&
                    player.title.isNotBlank() &&
                    (uri != previousUri || restartedSameTrack)

                if (newlyStarted) {
                    // Record locally first; Spotify's Recently Played endpoint can lag behind playback.
                    runCatching { recordLocalPlayHistory(player) }
                    if (uri != previousUri) {
                        _upNextQueue.update { queue ->
                            val idx = queue.indexOfFirst { it.uri == uri }
                            if (idx >= 0) queue.toMutableList().apply { removeAt(idx) } else queue
                        }
                    }
                }
                previousUri = uri
                previousPositionMs = player.positionMs
                previousWasPlaying = player.isPlaying
            }
        }
        scope.launch {
            isSpotifyAuthorized.collect { authed ->
                if (!authed) {
                    crateLoadedOnce = false
                    _remoteCrateData.value = RecordCrateState()
                }
            }
        }
    }

    private suspend fun recordLocalPlayHistory(player: MusicPlayerState) {
        val item = MusicCatalogItem(
            id = player.trackUri.substringAfterLast(':'),
            uri = player.trackUri,
            type = CatalogItemType.TRACK,
            title = player.title,
            subtitle = player.artist,
            artworkUrl = null,
            durationMs = player.durationMs,
            isPlayable = true,
            artistName = player.artist.substringBefore(",").trim()
        )
        // Optimistic in-memory update keeps the crate immediate even while Room is writing.
        _inMemoryRecentSpun.update { existing ->
            (listOf(item) + existing.filterNot { it.uri == item.uri }).take(20)
        }
        repository?.recordSpunTrack(
            uri = player.trackUri,
            trackId = item.id,
            title = player.title,
            artist = player.artist,
            source = player.source.name,
            durationMs = player.durationMs
        )
    }

    fun selectSource(source: MusicSource) {
        if (source == MusicSource.SPOTIFY && !SpotifyConfig.isConfigured) {
            activeSource.value = MusicSource.LOCAL
            return
        }
        activeSource.value = source
    }

    fun playUri(uri: String) {
        _miniPlayerDismissed.value = false
        AmbientCatalogHelper.parseAmbientUri(uri)?.let { ambient ->
            setAmbientTrack(ambient)
            return
        }
        if (uri.startsWith("spotify:")) {
            if (!SpotifyConfig.isConfigured) return
            localController.pause()
            activeSource.value = MusicSource.SPOTIFY
            spotifyController.playUri(uri)
        } else {
            spotifyController.pause()
            activeSource.value = MusicSource.LOCAL
            localController.playUri(uri)
        }
    }

    fun playCatalogItem(item: MusicCatalogItem) {
        _miniPlayerDismissed.value = false
        scope.launch {
            if (item.type == CatalogItemType.TRACK && item.uri.isNotBlank() && item.title.isNotBlank()) {
                _inMemoryRecentSpun.update { existing ->
                    (listOf(item) + existing.filterNot { it.uri == item.uri }).take(20)
                }
                repository?.recordSpunTrack(
                    uri = item.uri,
                    trackId = item.id,
                    title = item.title,
                    artist = item.subtitle,
                    artworkUrl = item.artworkUrl,
                    source = if (item.uri.startsWith("spotify:")) "SPOTIFY" else "LOCAL",
                    durationMs = item.durationMs
                )
            }
        }
        playUri(item.uri)
    }

    fun enqueueItem(item: MusicCatalogItem, onResult: (String) -> Unit = {}) {
        if (item.uri.isBlank()) return
        if (item.uri.startsWith("spotify:")) {
            spotifyController.enqueueUri(item.uri) { ok, msg ->
                if (ok) {
                    _upNextQueue.update { q ->
                        if (q.lastOrNull()?.uri == item.uri) q else q + item
                    }
                }
                if (!msg.isNullOrBlank()) onResult(msg)
            }
        } else {
            localController.enqueueItem(item)
            _upNextQueue.update { q ->
                if (q.lastOrNull()?.uri == item.uri) q else q + item
            }
            onResult("Tucked into Up Next")
        }
    }

    fun playQueuedItem(index: Int) {
        val current = _upNextQueue.value
        if (index !in current.indices) return
        val item = current[index]
        _upNextQueue.value = current.toMutableList().apply { removeAt(index) }
        playCatalogItem(item)
    }

    fun removeQueueItem(index: Int) {
        val current = _upNextQueue.value
        if (index !in current.indices) return
        val removed = current[index]
        _upNextQueue.value = current.toMutableList().apply { removeAt(index) }
        if (!removed.uri.startsWith("spotify:")) {
            localController.removeQueuedUri(removed.uri)
        }
    }

    fun clearUpNextQueue() {
        val old = _upNextQueue.value
        _upNextQueue.value = emptyList()
        old.filterNot { it.uri.startsWith("spotify:") }.forEach {
            localController.removeQueuedUri(it.uri)
        }
    }

    fun saveTrackToLibrary(item: MusicCatalogItem, onResult: (String) -> Unit) {
        if (!item.uri.startsWith("spotify:")) return
        scope.launch {
            spotifyController.webApi.saveToLibrary(item.uri)
                .onSuccess { onResult("Saved \"${item.title}\" to Liked Records") }
                .onFailure { onResult(it.message ?: SpotifyWebApi.OFFLINE_CONNECT_MESSAGE) }
        }
    }

    fun refreshRecordCrate(force: Boolean = false) {
        if (!force && crateLoadedOnce) return
        if (!SpotifyConfig.isConfigured || !isSpotifyAuthorized.value) return
        scope.launch {
            _remoteCrateData.update { it.copy(isLoading = true, errorMessage = null) }
            val api = spotifyController.webApi
            coroutineScope {
                val recentDeferred = async { api.getRecentlyPlayed(limit = 15) }
                val topTracksDeferred = async { api.getTopTracksShortTerm(limit = 10) }
                val topArtistsDeferred = async { api.getTopArtistsMediumTerm(limit = 3) }
                val pickedDeferred = async { spotifyController.getRecommendedContentItems(limit = 12) }
                val likedDeferred = async { api.getLikedSongs(limit = 10) }
                val playlistsDeferred = async { api.getMyPlaylists(limit = 10) }

                val recentRes = recentDeferred.await()
                val topTracksRes = topTracksDeferred.await()
                val topArtistsRes = topArtistsDeferred.await()
                val pickedItems = pickedDeferred.await()
                val likedRes = likedDeferred.await()
                val playlistsRes = playlistsDeferred.await()

                val recentList = recentRes.getOrDefault(emptyList())
                if (recentList.isNotEmpty()) {
                    repository?.mergeRemoteRecentlyPlayed(recentList)
                }

                val topArtists = topArtistsRes.getOrDefault(emptyList())
                var chosenArtistName: String? = null
                var moreLikeTracks: List<MusicCatalogItem> = emptyList()
                for (artist in topArtists) {
                    val suggestions = api.getMoreLikeArtistTracks(artist.name, limit = 6)
                        .getOrDefault(emptyList())
                    if (suggestions.isNotEmpty()) {
                        chosenArtistName = artist.name
                        moreLikeTracks = suggestions
                        break
                    }
                }

                val scopeMissing = (topTracksRes.exceptionOrNull() is SpotifyForbiddenException) ||
                    (topArtistsRes.exceptionOrNull() is SpotifyForbiddenException)

                val firstError = listOfNotNull(
                    recentRes.exceptionOrNull()?.takeIf { it !is SpotifyForbiddenException }?.message,
                    likedRes.exceptionOrNull()?.takeIf { it !is SpotifyForbiddenException }?.message
                ).firstOrNull()

                _remoteCrateData.value = RecordCrateState(
                    isLoading = false,
                    recentlySpun = recentList,
                    pickedForYou = pickedItems,
                    onRepeatTracks = topTracksRes.getOrDefault(emptyList()),
                    favoriteArtistName = chosenArtistName,
                    moreLikeArtistTracks = moreLikeTracks,
                    likedPreview = likedRes.getOrDefault(emptyList()),
                    playlistsPreview = playlistsRes.getOrDefault(emptyList()),
                    needsTopReadReconnect = scopeMissing,
                    errorMessage = firstError
                )
                crateLoadedOnce = true
            }
        }
    }

    /**
     * Loads a stack of sleeves matching the tapped MoodQuickStamp straight into the wooden crate
     * without interrupting playback unless the user chooses to spin one.
     */
    fun loadMoodCrateStack(stamp: MoodQuickStamp, seasonalRef: SeasonalPlaylistRef? = null) {
        _selectedMoodStampId.value = stamp.id
        if (!SpotifyConfig.isConfigured || !isSpotifyAuthorized.value) {
            val offlineLocal = localTracks.value.map { tr ->
                MusicCatalogItem(
                    id = tr.id.toString(),
                    uri = tr.contentUri,
                    type = CatalogItemType.TRACK,
                    title = tr.title,
                    subtitle = tr.artist,
                    durationMs = tr.durationMs,
                    artistName = tr.artist
                )
            }
            _moodCrateTracks.value = (offlineLocal + AmbientCatalogHelper.offlineAmbientSleeves()).distinctBy { it.uri }
            return
        }
        scope.launch {
            _isLoadingMoodCrate.value = true
            val api = spotifyController.webApi
            val loaded = when {
                stamp.preferLiked -> {
                    val cached = _remoteCrateData.value.likedPreview
                    if (cached.isNotEmpty()) cached else api.getLikedSongs(limit = 10).getOrDefault(emptyList())
                }
                else -> {
                    val res = api.search(stamp.query).getOrNull()
                    val combined = if (res != null) (res.tracks + res.albums + res.playlists).distinctBy { it.uri } else emptyList()
                    if (seasonalRef != null && (stamp.id == "soft_and_slow" || stamp.id == "rainy_evening")) {
                        val seasonalItem = MusicCatalogItem(
                            id = "mood_seasonal_${stamp.id}",
                            uri = seasonalRef.uri,
                            type = CatalogItemType.PLAYLIST,
                            title = seasonalRef.title,
                            subtitle = "Seasonal Pin · ${stamp.label}"
                        )
                        (listOf(seasonalItem) + combined).distinctBy { it.uri }
                    } else {
                        combined
                    }
                }
            }
            _moodCrateTracks.value = loaded.ifEmpty { AmbientCatalogHelper.offlineAmbientSleeves() }
            _isLoadingMoodCrate.value = false
        }
    }

    fun playMoodStamp(
        stamp: MoodQuickStamp,
        seasonalRef: SeasonalPlaylistRef? = null,
        onStatus: (String) -> Unit = {}
    ) {
        if (stamp.id == "rainy_evening" && state.value.ambientTrack == AmbientTrack.NONE) {
            setAmbientTrack(AmbientTrack.RAIN)
        }

        if (SpotifyConfig.isConfigured && isSpotifyAuthorized.value) {
            scope.launch {
                if (stamp.preferLiked) {
                    val cached = _remoteCrateData.value.likedPreview
                    val liked = if (cached.isNotEmpty()) {
                        cached
                    } else {
                        spotifyController.webApi.getLikedSongs(limit = 10).getOrDefault(emptyList())
                    }
                    if (liked.isNotEmpty()) {
                        playCatalogItem(liked.first())
                        onStatus("Spinning your Liked records")
                        return@launch
                    }
                }

                if (seasonalRef != null && (stamp.id == "soft_and_slow" || stamp.id == "rainy_evening")) {
                    playUri(seasonalRef.uri)
                    onStatus("Spinning \"${seasonalRef.title}\"")
                    return@launch
                }

                val res = spotifyController.webApi.search(stamp.query)
                res.onSuccess { results ->
                    val tracks = results.tracks
                    val playlist = results.playlists.firstOrNull()
                    when {
                        tracks.isNotEmpty() -> {
                            val chosen = tracks.random()
                            playCatalogItem(chosen)
                            onStatus("Spinning ${stamp.label} · ${chosen.title}")
                        }
                        playlist != null -> {
                            playUri(playlist.uri)
                            onStatus("Spinning ${playlist.title}")
                        }
                        else -> onStatus("No matching Spotify tracks found right now.")
                    }
                }.onFailure { err ->
                    val local = localTracks.value.firstOrNull()
                    if (local != null) {
                        playUri(local.contentUri)
                        onStatus("Spinning Local Mixtape · ${local.title}")
                    } else {
                        onStatus(err.message ?: SpotifyWebApi.OFFLINE_CONNECT_MESSAGE)
                    }
                }
            }
        } else if (seasonalRef != null) {
            playUri(seasonalRef.uri)
            onStatus("Spinning \"${seasonalRef.title}\"")
        } else {
            val local = localTracks.value.firstOrNull()
            if (local != null) {
                playUri(local.contentUri)
                onStatus("Spinning Local Mixtape · ${local.title}")
            } else {
                if (stamp.id == "rainy_evening") {
                    setAmbientTrack(AmbientTrack.RAIN)
                    onStatus("Soft Rain layered gently")
                } else {
                    setAmbientTrack(AmbientTrack.VINYL_CRACKLE)
                    onStatus("Connect Spotify or load Local Mixtape tracks")
                }
            }
        }
    }

    fun togglePlayPause() {
        _miniPlayerDismissed.value = false
        when (activeSource.value) {
            MusicSource.SPOTIFY -> spotifyController.togglePlayPause()
            MusicSource.LOCAL -> localController.togglePlayPause()
        }
    }

    fun skipNext() {
        _miniPlayerDismissed.value = false
        when (activeSource.value) {
            MusicSource.SPOTIFY -> spotifyController.skipNext()
            MusicSource.LOCAL -> localController.skipNext()
        }
    }

    fun skipPrevious() {
        _miniPlayerDismissed.value = false
        when (activeSource.value) {
            MusicSource.SPOTIFY -> spotifyController.skipPrevious()
            MusicSource.LOCAL -> localController.skipPrevious()
        }
    }

    fun seekTo(positionMs: Long) {
        when (activeSource.value) {
            MusicSource.SPOTIFY -> spotifyController.seekTo(positionMs)
            MusicSource.LOCAL -> localController.seekTo(positionMs)
        }
    }

    fun toggleShuffle() {
        when (activeSource.value) {
            MusicSource.SPOTIFY -> spotifyController.toggleShuffle()
            MusicSource.LOCAL -> localController.toggleShuffle()
        }
    }

    fun cycleRepeat() {
        when (activeSource.value) {
            MusicSource.SPOTIFY -> spotifyController.cycleRepeat()
            MusicSource.LOCAL -> localController.cycleRepeat()
        }
    }

    fun toggleLike() {
        if (activeSource.value == MusicSource.SPOTIFY) {
            spotifyController.toggleLike()
        }
    }

    fun setAmbientTrack(track: AmbientTrack) {
        breatherAmbienceJob?.cancel()
        breatherOwnsAmbience = false
        localController.setAmbientFadeMultiplier(1f)
        if (track != AmbientTrack.NONE) {
            _miniPlayerDismissed.value = false
        }
        localController.setAmbientTrack(track)
    }

    fun setAmbientVolume(volume: Float) {
        localController.setAmbientVolume(volume)
    }

    fun beginBreatherAmbience(preferredDefault: AmbientTrack = AmbientTrack.RAIN) {
        if (localController.state.value.ambientTrack != AmbientTrack.NONE && !breatherOwnsAmbience) {
            return
        }
        breatherAmbienceJob?.cancel()
        breatherOwnsAmbience = true
        localController.setAmbientFadeMultiplier(0f)
        localController.setAmbientTrack(preferredDefault)
        breatherAmbienceJob = scope.launch {
            val steps = 16
            for (step in 1..steps) {
                if (!isActive || !breatherOwnsAmbience) return@launch
                localController.setAmbientFadeMultiplier(step.toFloat() / steps)
                delay(50L)
            }
        }
    }

    fun endBreatherAmbience() {
        if (!breatherOwnsAmbience) return
        breatherAmbienceJob?.cancel()
        breatherAmbienceJob = scope.launch {
            val steps = 12
            for (step in (steps - 1) downTo 0) {
                if (!isActive || !breatherOwnsAmbience) return@launch
                localController.setAmbientFadeMultiplier(step.toFloat() / steps)
                delay(45L)
            }
            if (breatherOwnsAmbience) {
                localController.setAmbientTrack(AmbientTrack.NONE)
                localController.setAmbientFadeMultiplier(1f)
                breatherOwnsAmbience = false
            }
        }
    }

    fun pauseAll() {
        breatherAmbienceJob?.cancel()
        breatherOwnsAmbience = false
        spotifyController.pause()
        localController.pause()
        localController.setAmbientTrack(AmbientTrack.NONE)
        localController.setAmbientFadeMultiplier(1f)
    }

    fun dismissMiniPlayer() {
        _miniPlayerDismissed.value = true
        pauseAll()
    }

    /**
     * Local coroutine countdown that smoothly fades volume over the final 8 seconds on local audio
     * and pauses playback cleanly (Spotify App Remote or local Media3) at 0:00.
     */
    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        localController.resetFadeMultiplier()

        if (minutes == null || minutes <= 0) {
            sleepTimerRemainingSec.value = null
            return
        }

        val totalSeconds = minutes * 60
        sleepTimerRemainingSec.value = totalSeconds
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining -= 1
                sleepTimerRemainingSec.value = remaining
                if (remaining in 1..8) {
                    localController.setFadeMultiplier(remaining / 8f)
                }
            }
            if (isActive && remaining <= 0) {
                pauseAll()
                localController.resetFadeMultiplier()
                sleepTimerRemainingSec.value = null
            }
        }
    }

    fun release() {
        sleepTimerJob?.cancel()
        positionTickerJob?.cancel()
        breatherAmbienceJob?.cancel()
        spotifyController.disconnect()
        localController.release()
    }
}
