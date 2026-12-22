package com.example.data.music

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.ContentApi
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.android.appremote.api.error.AuthenticationFailedException
import com.spotify.android.appremote.api.error.CouldNotFindSpotifyApp
import com.spotify.android.appremote.api.error.NotLoggedInException
import com.spotify.android.appremote.api.error.OfflineModeException
import com.spotify.android.appremote.api.error.UserNotAuthorizedException
import com.spotify.protocol.types.Image
import com.spotify.protocol.types.ListItem
import com.spotify.protocol.types.Repeat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Handles Spotify Authorization Code + PKCE sign-in and lazy Spotify App Remote playback control.
 * Never crashes when SPOTIFY_CLIENT_ID is empty or when the Spotify app is not installed.
 */
class SpotifyController(
    private val context: Context,
    private val scope: CoroutineScope,
    val tokenStore: SpotifyTokenStore = SpotifyTokenStore(context),
    val webApi: SpotifyWebApi = SpotifyWebApi(tokenStore)
) {
    private val appContext = context.applicationContext
    private var appRemote: SpotifyAppRemote? = null
    private var lastArtworkUri: String? = null
    private var pendingUriToPlay: String? = null
    private val pendingQueueUris = mutableListOf<String>()

    private val _state = MutableStateFlow(MusicPlayerState(source = MusicSource.SPOTIFY))
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private val _isAuthorized = MutableStateFlow(false)
    val isAuthorized: StateFlow<Boolean> = _isAuthorized.asStateFlow()

    private val _displayName = MutableStateFlow<String?>(null)
    val displayName: StateFlow<String?> = _displayName.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            val tokens = tokenStore.loadTokens()
            val authorized = tokens != null && (!tokens.isExpired() || !tokens.refreshToken.isNullOrBlank())
            _isAuthorized.value = authorized
            _displayName.value = tokenStore.loadDisplayName()
            if (authorized && _displayName.value.isNullOrBlank()) {
                refreshDisplayName()
            }
        }
    }

    private fun refreshDisplayName() {
        scope.launch(Dispatchers.IO) {
            webApi.getCurrentUserDisplayName().onSuccess { name ->
                _displayName.value = name
                tokenStore.saveDisplayName(name)
            }
        }
    }

    fun isSpotifyInstalled(): Boolean = runCatching {
        val pm = appContext.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(SPOTIFY_PACKAGE, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(SPOTIFY_PACKAGE, 0)
        }
        true
    }.getOrDefault(false)

    /**
     * Launches Spotify OAuth 2.0 PKCE sign-in via Chrome Custom Tabs (with browser fallback).
     * Avoids Spotify native app SSO's `Authentication_service_unkown_error` when debug/release SHA-1
     * differs or Spotify's native SSO broker rejects the intent.
     */
    suspend fun launchPkceLogin(activity: Activity): Boolean {
        if (!SpotifyConfig.isConfigured) {
            _state.update {
                it.copy(errorMessage = "Spotify isn't configured in this build — enjoy Local Mixtape & Ambience anytime.")
            }
            return false
        }
        val verifier = PkceUtil.generateCodeVerifier()
        val challenge = PkceUtil.generateCodeChallenge(verifier)
        val state = PkceUtil.generateState()
        tokenStore.savePendingAuth(verifier = verifier, state = state)

        val authUri = buildAuthorizeUri(challenge = challenge, state = state)
        val customTabsOpened = runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(activity, authUri)
        }.isSuccess
        if (customTabsOpened) return true

        val browserFallback = runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, authUri))
        }.isSuccess
        if (!browserFallback) {
            _state.update {
                it.copy(errorMessage = "No browser was found to complete Spotify sign-in.")
            }
        }
        return browserFallback
    }

    /**
     * Handles the OAuth PKCE callback URI (`paperfold://callback?code=...&state=...`).
     */
    fun handleRedirectUri(uri: Uri?, onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        if (uri == null || !isSpotifyCallbackUri(uri)) return
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            val friendly = mapAuthError(error)
            _state.update { it.copy(errorMessage = friendly) }
            onResult(false, friendly)
            return
        }

        val code = uri.getQueryParameter("code")
        val returnedState = uri.getQueryParameter("state")
        if (code.isNullOrBlank()) {
            val msg = "Spotify sign-in did not return an authorization code."
            _state.update { it.copy(errorMessage = msg) }
            onResult(false, msg)
            return
        }

        scope.launch {
            val pending = tokenStore.consumePendingAuth()
            val verifier = pending?.first
            val expectedState = pending?.second
            if (verifier.isNullOrBlank()) {
                val msg = "Spotify sign-in session expired — please tap Connect again."
                _state.update { it.copy(errorMessage = msg) }
                onResult(false, msg)
                return@launch
            }
            if (!expectedState.isNullOrBlank() && expectedState != returnedState) {
                val msg = "Spotify sign-in verification didn't match — please try connecting again."
                _state.update { it.copy(errorMessage = msg) }
                onResult(false, msg)
                return@launch
            }
            val exchange = webApi.exchangeAuthorizationCode(code, verifier)
            exchange.onSuccess {
                _isAuthorized.value = true
                _state.update { it.copy(errorMessage = null) }
                refreshDisplayName()
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.message ?: SpotifyWebApi.OFFLINE_CONNECT_MESSAGE
                _state.update { it.copy(errorMessage = msg) }
                onResult(false, msg)
            }
        }
    }

    fun signOut() {
        disconnect()
        scope.launch {
            tokenStore.clear()
            _isAuthorized.value = false
            _displayName.value = null
            _state.value = MusicPlayerState(source = MusicSource.SPOTIFY)
        }
    }

    fun connect(playUriAfterConnect: String? = null) {
        if (!SpotifyConfig.isConfigured) {
            _state.update {
                it.copy(
                    isConnected = false,
                    errorMessage = "Spotify isn't configured in this build — switch to Local Mixtape or Ambience anytime."
                )
            }
            return
        }
        if (!isSpotifyInstalled()) {
            _state.update {
                it.copy(
                    isConnected = false,
                    errorMessage = "Install the Spotify app to spin Spotify records — Local Mixtape & Ambience work offline right now."
                )
            }
            return
        }

        if (playUriAfterConnect != null) {
            pendingUriToPlay = playUriAfterConnect
        }

        val current = appRemote
        if (current != null && current.isConnected) {
            pendingUriToPlay?.let { uri ->
                pendingUriToPlay = null
                current.playerApi.play(uri)
            }
            return
        }

        _state.update { it.copy(isBuffering = true, errorMessage = null) }
        val params = ConnectionParams.Builder(SpotifyConfig.clientId)
            .setRedirectUri(SpotifyConfig.redirectUri)
            .showAuthView(true)
            .build()

        runCatching {
            SpotifyAppRemote.connect(
                appContext,
                params,
                object : Connector.ConnectionListener {
                    override fun onConnected(remote: SpotifyAppRemote) {
                        appRemote = remote
                        _state.update { it.copy(isConnected = true, isBuffering = false, errorMessage = null) }
                        subscribeToPlayerState(remote)
                        startPlaybackPositionTicker(remote)
                        pendingUriToPlay?.let { uri ->
                            pendingUriToPlay = null
                            remote.playerApi.play(uri)
                        }
                        if (pendingQueueUris.isNotEmpty()) {
                            val toQueue = pendingQueueUris.toList()
                            pendingQueueUris.clear()
                            toQueue.forEach { qUri ->
                                runCatching { remote.playerApi.queue(qUri) }
                            }
                        }
                    }

                    override fun onFailure(error: Throwable) {
                        appRemote = null
                        _state.update {
                            it.copy(
                                isConnected = false,
                                isBuffering = false,
                                errorMessage = mapConnectionError(error)
                            )
                        }
                    }
                }
            )
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isConnected = false,
                    isBuffering = false,
                    errorMessage = mapConnectionError(err)
                )
            }
        }
    }

    private var playbackPositionTicker: Job? = null

    private fun startPlaybackPositionTicker(remote: SpotifyAppRemote) {
        playbackPositionTicker?.cancel()
        playbackPositionTicker = scope.launch {
            while (isActive && appRemote === remote && remote.isConnected) {
                if (!_state.value.isPlaying) {
                    delay(300L)
                    continue
                }
                remote.playerApi.playerState
                    .setResultCallback { ps ->
                        val track = ps.track
                        if (track?.uri == _state.value.trackUri) {
                            _state.update { current ->
                                current.copy(
                                    positionMs = ps.playbackPosition,
                                    isPlaying = !ps.isPaused,
                                    isBuffering = false
                                )
                            }
                        }
                    }
                    .setErrorCallback { /* Keep the last known position; playback must never be interrupted. */ }
                delay(350L)
            }
        }
    }

    fun disconnect() {
        playbackPositionTicker?.cancel()
        playbackPositionTicker = null
        appRemote?.let { remote ->
            runCatching { SpotifyAppRemote.disconnect(remote) }
        }
        appRemote = null
        lastArtworkUri = null
        _state.update { it.copy(isConnected = false, isPlaying = false, isBuffering = false) }
    }

    fun playUri(uri: String) {
        val remote = appRemote
        if (remote == null || !remote.isConnected) {
            connect(playUriAfterConnect = uri)
            return
        }
        _state.update { it.copy(isBuffering = true, errorMessage = null) }
        remote.playerApi.play(uri).setErrorCallback { err ->
            _state.update { it.copy(isBuffering = false, errorMessage = mapConnectionError(err)) }
        }
    }

    fun enqueueUri(uri: String, onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        if (uri.isBlank()) {
            onResult(false, null)
            return
        }
        val remote = appRemote
        if (remote == null || !remote.isConnected) {
            if (isSpotifyInstalled() && SpotifyConfig.isConfigured) {
                pendingQueueUris.add(uri)
                connect()
                onResult(true, "Tucked into Up Next")
            } else {
                onResult(false, "Open Spotify to add to Up Next.")
            }
            return
        }
        remote.playerApi.queue(uri)
            .setResultCallback { onResult(true, "Tucked into Up Next") }
            .setErrorCallback { err -> onResult(false, mapConnectionError(err)) }
    }

    /**
     * Fetches Spotify native Home Picks via App Remote ContentApi when connected.
     * Gracefully returns an empty list if App Remote is disconnected or unavailable.
     */
    suspend fun getRecommendedContentItems(limit: Int = 12): List<MusicCatalogItem> {
        val remote = appRemote ?: return emptyList()
        if (!remote.isConnected) return emptyList()

        val rootItems = withTimeoutOrNull(4_000L) {
            suspendCancellableCoroutine<List<ListItem>> { cont ->
                remote.contentApi.getRecommendedContentItems(ContentApi.ContentType.DEFAULT)
                    .setResultCallback { listItems ->
                        if (cont.isActive) cont.resume(listItems?.items?.toList().orEmpty())
                    }
                    .setErrorCallback {
                        if (cont.isActive) cont.resume(emptyList())
                    }
            }
        }.orEmpty()

        if (rootItems.isEmpty()) return emptyList()

        val collected = mutableListOf<MusicCatalogItem>()
        rootItems.filter { it.playable && !it.uri.isNullOrBlank() }.forEach { item ->
            item.toCatalogItem()?.let { collected.add(it) }
        }

        // Expand up to 2 category folders if needed so playable shelves appear
        if (collected.size < 6) {
            val folders = rootItems.filter { !it.playable && it.hasChildren }.take(2)
            for (folder in folders) {
                val children = withTimeoutOrNull(3_000L) {
                    suspendCancellableCoroutine<List<ListItem>> { cont ->
                        remote.contentApi.getChildrenOfItem(folder, 8, 0)
                            .setResultCallback { listItems ->
                                if (cont.isActive) cont.resume(listItems?.items?.toList().orEmpty())
                            }
                            .setErrorCallback {
                                if (cont.isActive) cont.resume(emptyList())
                            }
                    }
                }.orEmpty()
                children.filter { it.playable && !it.uri.isNullOrBlank() }.forEach { child ->
                    child.toCatalogItem()?.let { collected.add(it) }
                }
            }
        }

        return collected.distinctBy { it.uri }.take(limit)
    }

    private fun ListItem.toCatalogItem(): MusicCatalogItem? {
        val itemUri = uri?.trim().orEmpty()
        val itemTitle = title?.trim().orEmpty()
        if (itemUri.isEmpty() || itemTitle.isEmpty()) return null
        val type = when {
            itemUri.startsWith("spotify:playlist:") -> CatalogItemType.PLAYLIST
            itemUri.startsWith("spotify:album:") -> CatalogItemType.ALBUM
            itemUri.startsWith("spotify:artist:") -> CatalogItemType.ARTIST
            else -> CatalogItemType.TRACK
        }
        val rawImg = imageUri?.raw
        val httpArt = rawImg?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        return MusicCatalogItem(
            id = id?.ifBlank { itemUri.substringAfterLast(':') } ?: itemUri.substringAfterLast(':'),
            uri = itemUri,
            type = type,
            title = itemTitle,
            subtitle = subtitle?.trim().orEmpty().ifBlank { "Picked for you" },
            artworkUrl = httpArt,
            isPlayable = playable,
            albumId = if (type == CatalogItemType.ALBUM) itemUri.substringAfterLast(':') else null
        )
    }

    fun togglePlayPause() {
        val remote = appRemote ?: run {
            connect()
            return
        }
        if (_state.value.isPlaying) {
            remote.playerApi.pause()
        } else {
            remote.playerApi.resume()
        }
    }

    fun pause() {
        appRemote?.playerApi?.pause()
    }

    fun skipNext() {
        appRemote?.playerApi?.skipNext()
    }

    fun skipPrevious() {
        appRemote?.playerApi?.skipPrevious()
    }

    fun seekTo(positionMs: Long) {
        appRemote?.playerApi?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        appRemote?.playerApi?.setShuffle(next)
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        val sdkRepeat = when (next) {
            RepeatMode.OFF -> Repeat.OFF
            RepeatMode.ALL -> Repeat.ALL
            RepeatMode.ONE -> Repeat.ONE
        }
        appRemote?.playerApi?.setRepeat(sdkRepeat)
        _state.update { it.copy(repeatMode = next) }
    }

    fun toggleLike() {
        val uri = _state.value.trackUri
        if (uri.isBlank()) return
        val targetLiked = !_state.value.isLiked
        _state.update { it.copy(isLiked = targetLiked) }
        scope.launch {
            val res = if (targetLiked) webApi.saveToLibrary(uri) else webApi.removeFromLibrary(uri)
            res.onFailure {
                // Roll back optimistic toggle if offline/failed
                _state.update { st ->
                    if (st.trackUri == uri) st.copy(isLiked = !targetLiked, errorMessage = it.message) else st
                }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun subscribeToPlayerState(remote: SpotifyAppRemote) {
        remote.playerApi.subscribeToPlayerState()
            .setEventCallback { ps ->
                val track = ps.track
                val trackUri = track?.uri.orEmpty()
                val previousUri = _state.value.trackUri
                val repeatMode = when (ps.playbackOptions.repeatMode) {
                    Repeat.ALL -> RepeatMode.ALL
                    Repeat.ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                }
                _state.update { current ->
                    current.copy(
                        source = MusicSource.SPOTIFY,
                        isConnected = true,
                        isBuffering = false,
                        isPlaying = !ps.isPaused,
                        title = track?.name.orEmpty(),
                        artist = track?.artist?.name.orEmpty(),
                        albumName = track?.album?.name.orEmpty(),
                        trackUri = trackUri,
                        positionMs = ps.playbackPosition,
                        durationMs = track?.duration ?: 0L,
                        shuffleEnabled = ps.playbackOptions.isShuffling,
                        repeatMode = repeatMode,
                        isLiked = if (trackUri != previousUri) false else current.isLiked
                    )
                }

                // Fetch circular vinyl cover art when track image URI changes
                val imageUri = track?.imageUri
                if (imageUri != null && imageUri.raw != lastArtworkUri) {
                    lastArtworkUri = imageUri.raw
                    remote.imagesApi.getImage(imageUri, Image.Dimension.LARGE)
                        .setResultCallback { bitmap ->
                            _state.update { it.copy(albumArtBitmap = bitmap) }
                        }
                }

                // Refresh Liked status via 2026 GET /v1/me/library/contains?uris=...
                if (trackUri.isNotBlank() && trackUri != previousUri && _isAuthorized.value) {
                    scope.launch {
                        webApi.checkSaved(trackUri).onSuccess { liked ->
                            _state.update { st ->
                                if (st.trackUri == trackUri) st.copy(isLiked = liked) else st
                            }
                        }
                    }
                }
            }
            .setErrorCallback { err ->
                _state.update { it.copy(errorMessage = mapConnectionError(err)) }
            }
    }

    private fun mapConnectionError(error: Throwable): String = when (error) {
        is CouldNotFindSpotifyApp ->
            "Install the Spotify app to play Spotify records — Local Mixtape & Ambience are ready offline."
        is NotLoggedInException ->
            "Open Spotify and sign in once, then return to spin your records."
        is AuthenticationFailedException, is UserNotAuthorizedException ->
            "Spotify playback needs this app's package (${appContext.packageName}) & SHA-1 added in Spotify Dashboard."
        is OfflineModeException ->
            SpotifyWebApi.OFFLINE_CONNECT_MESSAGE
        else ->
            SpotifyWebApi.OFFLINE_CONNECT_MESSAGE
    }

    companion object {
        private const val SPOTIFY_PACKAGE = "com.spotify.music"
        private const val SPOTIFY_ACCOUNTS_AUTH_URL = "https://accounts.spotify.com/authorize"

        fun isSpotifyCallbackUri(uri: Uri?): Boolean {
            if (uri == null) return false
            val expected = Uri.parse(SpotifyConfig.redirectUri)
            return uri.scheme.equals(expected.scheme, ignoreCase = true) &&
                uri.host.equals(expected.host, ignoreCase = true)
        }

        fun buildAuthorizeUri(
            challenge: String,
            state: String,
            clientId: String = SpotifyConfig.clientId,
            redirectUri: String = SpotifyConfig.redirectUri,
            scopes: Array<String> = SpotifyConfig.scopes
        ): Uri = Uri.parse(SPOTIFY_ACCOUNTS_AUTH_URL)
            .buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", scopes.joinToString(" "))
            .build()

        internal fun mapAuthError(rawError: String?): String {
            val cleaned = rawError?.trim().orEmpty()
            return when {
                cleaned.equals("access_denied", ignoreCase = true) ->
                    "Spotify sign-in was cancelled."
                cleaned.contains("unkown", ignoreCase = true) ||
                    cleaned.contains("unknown", ignoreCase = true) ||
                    cleaned.contains("authentication_service", ignoreCase = true) ->
                    "Spotify couldn't verify this build yet — check Redirect URI, Android package/SHA-1, and Users & Access in Spotify Dashboard."
                cleaned.isNotEmpty() -> cleaned
                else -> SpotifyWebApi.OFFLINE_CONNECT_MESSAGE
            }
        }
    }
}
