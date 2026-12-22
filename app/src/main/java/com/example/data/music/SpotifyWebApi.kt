package com.example.data.music

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Pure OkHttp + Gson client for Spotify Accounts (PKCE) and 2026 Personal-tier Web API endpoints.
 * Zero Client Secret is ever sent or stored.
 */
class SpotifyWebApi(
    private val tokenStore: SpotifyTokenStore,
    private val clientIdProvider: () -> String = { SpotifyConfig.clientId },
    private val redirectUriProvider: () -> String = { SpotifyConfig.redirectUri },
    private val httpClient: OkHttpClient = defaultClient()
) {
    /** Shared OkHttp client for companion metadata services such as LRCLIB. */
    fun sharedHttpClient(): OkHttpClient = httpClient

    suspend fun exchangeAuthorizationCode(code: String, codeVerifier: String): Result<SpotifyTokenBundle> =
        withContext(Dispatchers.IO) {
            val clientId = clientIdProvider()
            if (!SpotifyConfig.isValidClientId(clientId)) {
                return@withContext Result.failure(IllegalStateException("Spotify Client ID isn't configured yet."))
            }
            val form = FormBody.Builder()
                .add("client_id", clientId)
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", redirectUriProvider())
                .add("code_verifier", codeVerifier)
                .build()
            val req = Request.Builder().url(TOKEN_URL).post(form).build()
            executeTokenRequest(req, previousRefreshToken = null)
        }

    suspend fun refreshAccessToken(refreshToken: String): Result<SpotifyTokenBundle> =
        withContext(Dispatchers.IO) {
            val clientId = clientIdProvider()
            if (!SpotifyConfig.isValidClientId(clientId)) {
                return@withContext Result.failure(IllegalStateException("Spotify Client ID isn't configured yet."))
            }
            val form = FormBody.Builder()
                .add("client_id", clientId)
                .add("grant_type", "refresh_token")
                .add("refresh_token", refreshToken)
                .build()
            val req = Request.Builder().url(TOKEN_URL).post(form).build()
            executeTokenRequest(req, previousRefreshToken = refreshToken)
        }

    private suspend fun executeTokenRequest(
        request: Request,
        previousRefreshToken: String?
    ): Result<SpotifyTokenBundle> = runCatching {
        httpClient.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException(friendlyError(resp.code))
            }
            val bundle = SpotifyApiParser.parseTokenResponse(
                json = body,
                previousRefreshToken = previousRefreshToken,
                nowMs = System.currentTimeMillis()
            ) ?: throw IOException("Spotify returned an unexpected sign-in response.")
            tokenStore.saveTokens(bundle)
            bundle
        }
    }

    suspend fun getValidAccessToken(): String? {
        val stored = tokenStore.loadTokens() ?: return null
        if (!stored.isExpired()) return stored.accessToken
        val refresh = stored.refreshToken ?: return null
        return refreshAccessToken(refresh).getOrNull()?.accessToken
    }

    /**
     * GET /v1/search?q=...&type=track,album,playlist&limit=10 (2026 Personal-tier limit max 10).
     */
    suspend fun search(query: String): Result<SpotifySearchResults> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext Result.success(SpotifySearchResults())
        val url = "$API_BASE/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query.trim())
            .addQueryParameter("type", "track,album,playlist")
            .addQueryParameter("limit", MAX_SEARCH_LIMIT.toString())
            .build()
        authedGet(url.toString()).map { body -> SpotifyApiParser.parseSearchResponse(body) }
    }

    /**
     * GET /v1/me/playlists
     */
    suspend fun getMyPlaylists(limit: Int = 20): Result<List<MusicCatalogItem>> = withContext(Dispatchers.IO) {
        val url = "$API_BASE/me/playlists".toHttpUrl().newBuilder()
            .addQueryParameter("limit", limit.coerceIn(1, 50).toString())
            .build()
        authedGet(url.toString()).map { body -> SpotifyApiParser.parsePlaylistsResponse(body) }
    }

    /**
     * GET /v1/playlists/{id}/items (2026 endpoint; entries use `item` key, NOT `track`).
     * Handles HTTP 403 gracefully for non-owned / editorial playlists so App Remote can still play the URI directly.
     */
    suspend fun getPlaylistItems(playlistId: String, playlistUri: String): PlaylistItemsResult =
        withContext(Dispatchers.IO) {
            val token = getValidAccessToken()
                ?: return@withContext PlaylistItemsResult.Error(OFFLINE_SIGNIN_MESSAGE)
            val url = "$API_BASE/playlists/$playlistId/items".toHttpUrl().newBuilder()
                .addQueryParameter("limit", MAX_PLAYLIST_ITEMS_LIMIT.toString())
                .build()
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            try {
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 403) {
                        return@withContext PlaylistItemsResult.Restricted(
                            playlistUri = playlistUri,
                            message = "This playlist keeps its track list private, so you can play it straight on the turntable."
                        )
                    }
                    if (!resp.isSuccessful) {
                        return@withContext PlaylistItemsResult.Error(friendlyError(resp.code))
                    }
                    val body = resp.body?.string().orEmpty()
                    PlaylistItemsResult.Items(SpotifyApiParser.parsePlaylistItemsResponse(body))
                }
            } catch (_: IOException) {
                PlaylistItemsResult.Error(OFFLINE_CONNECT_MESSAGE)
            }
        }

    /**
     * GET /v1/me/tracks (Liked Songs)
     */
    suspend fun getLikedSongs(limit: Int = 20): Result<List<MusicCatalogItem>> = withContext(Dispatchers.IO) {
        val url = "$API_BASE/me/tracks".toHttpUrl().newBuilder()
            .addQueryParameter("limit", limit.coerceIn(1, 50).toString())
            .build()
        authedGet(url.toString()).map { body -> SpotifyApiParser.parseLikedTracksResponse(body) }
    }

    /**
     * GET /v1/me/player/recently-played?limit=15 (deduplicated by track URI).
     */
    suspend fun getRecentlyPlayed(limit: Int = DEFAULT_RECENT_LIMIT): Result<List<MusicCatalogItem>> =
        withContext(Dispatchers.IO) {
            val url = "$API_BASE/me/player/recently-played".toHttpUrl().newBuilder()
                .addQueryParameter("limit", limit.coerceIn(1, 50).toString())
                .build()
            authedGet(url.toString()).map { body -> SpotifyApiParser.parseRecentlyPlayedResponse(body) }
        }

    /**
     * GET /v1/me/top/tracks?time_range=short_term&limit=10 ("On Repeat").
     */
    suspend fun getTopTracksShortTerm(limit: Int = MAX_SEARCH_LIMIT): Result<List<MusicCatalogItem>> =
        withContext(Dispatchers.IO) {
            val url = "$API_BASE/me/top/tracks".toHttpUrl().newBuilder()
                .addQueryParameter("time_range", "short_term")
                .addQueryParameter("limit", limit.coerceIn(1, 20).toString())
                .build()
            authedGet(url.toString()).map { body -> SpotifyApiParser.parseTopTracksResponse(body) }
        }

    /**
     * GET /v1/me/top/artists?time_range=medium_term&limit=3 (for smart "More Like [Artist]" shelf).
     */
    suspend fun getTopArtistsMediumTerm(limit: Int = 3): Result<List<SpotifyTopArtist>> =
        withContext(Dispatchers.IO) {
            val url = "$API_BASE/me/top/artists".toHttpUrl().newBuilder()
                .addQueryParameter("time_range", "medium_term")
                .addQueryParameter("limit", limit.coerceIn(1, 10).toString())
                .build()
            authedGet(url.toString()).map { body -> SpotifyApiParser.parseTopArtistsResponse(body) }
        }

    /**
     * 2026 Personal-tier safe replacement for deprecated /v1/recommendations:
     * queries GET /v1/search?q=<artistName>&type=track&limit=6 (max 10).
     */
    suspend fun getMoreLikeArtistTracks(
        artistName: String,
        limit: Int = 6
    ): Result<List<MusicCatalogItem>> = withContext(Dispatchers.IO) {
        val clean = artistName.trim()
        if (clean.isEmpty()) return@withContext Result.success(emptyList())
        val url = "$API_BASE/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", clean)
            .addQueryParameter("type", "track")
            .addQueryParameter("limit", limit.coerceIn(1, MAX_SEARCH_LIMIT).toString())
            .build()
        authedGet(url.toString()).map { body -> SpotifyApiParser.parseSearchTracksOnlyResponse(body) }
    }

    /**
     * GET /v1/albums/{id}/tracks?limit=50 (for inline Record Sleeve Tracklist sheet).
     */
    suspend fun getAlbumTracks(
        albumId: String,
        fallbackArtworkUrl: String? = null,
        fallbackAlbumName: String = "",
        limit: Int = MAX_PLAYLIST_ITEMS_LIMIT
    ): Result<List<MusicCatalogItem>> = withContext(Dispatchers.IO) {
        if (albumId.isBlank()) return@withContext Result.success(emptyList())
        val url = "$API_BASE/albums/$albumId/tracks".toHttpUrl().newBuilder()
            .addQueryParameter("limit", limit.coerceIn(1, 50).toString())
            .build()
        authedGet(url.toString()).map { body ->
            SpotifyApiParser.parseAlbumTracksResponse(body, fallbackArtworkUrl = fallbackArtworkUrl, fallbackAlbumName = fallbackAlbumName)
        }
    }

    /**
     * Search tracks by artist for inline Record Sleeve Artist view (limit <= 10).
     */
    suspend fun searchArtistTracks(
        artistName: String,
        limit: Int = MAX_SEARCH_LIMIT
    ): Result<List<MusicCatalogItem>> = withContext(Dispatchers.IO) {
        val primaryArtist = artistName.substringBefore(",").trim()
        if (primaryArtist.isEmpty()) return@withContext Result.success(emptyList())
        val url = "$API_BASE/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", "artist:\"$primaryArtist\"")
            .addQueryParameter("type", "track")
            .addQueryParameter("limit", limit.coerceIn(1, MAX_SEARCH_LIMIT).toString())
            .build()
        authedGet(url.toString()).map { body -> SpotifyApiParser.parseSearchTracksOnlyResponse(body) }
    }

    /**
     * GET /v1/me (returns user display_name when available)
     */
    suspend fun getCurrentUserDisplayName(): Result<String> = withContext(Dispatchers.IO) {
        authedGet("$API_BASE/me").mapCatching { body ->
            SpotifyApiParser.parseUserDisplayName(body)
                ?: throw IOException("Profile name unavailable")
        }
    }

    /**
     * GET /v1/me/library/contains?uris=...
     */
    suspend fun checkSaved(uri: String): Result<Boolean> = withContext(Dispatchers.IO) {
        if (uri.isBlank()) return@withContext Result.success(false)
        val url = "$API_BASE/me/library/contains".toHttpUrl().newBuilder()
            .addQueryParameter("uris", uri)
            .build()
        authedGet(url.toString()).map { body -> SpotifyApiParser.parseContainsResponse(body) }
    }

    /**
     * PUT /v1/me/library?uris=...
     */
    suspend fun saveToLibrary(uri: String): Result<Unit> = withContext(Dispatchers.IO) {
        mutateLibrary(method = "PUT", uri = uri)
    }

    /**
     * DELETE /v1/me/library?uris=...
     */
    suspend fun removeFromLibrary(uri: String): Result<Unit> = withContext(Dispatchers.IO) {
        mutateLibrary(method = "DELETE", uri = uri)
    }

    private suspend fun mutateLibrary(method: String, uri: String): Result<Unit> {
        val token = getValidAccessToken()
            ?: return Result.failure(IllegalStateException(OFFLINE_SIGNIN_MESSAGE))
        val url = "$API_BASE/me/library".toHttpUrl().newBuilder()
            .addQueryParameter("uris", uri)
            .build()
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
        if (method == "PUT") {
            builder.put(ByteArray(0).toRequestBody(null))
        } else {
            builder.delete()
        }
        return runCatching {
            httpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException(friendlyError(resp.code))
            }
        }
    }

    private suspend fun authedGet(url: String): Result<String> {
        val token = getValidAccessToken()
            ?: return Result.failure(IllegalStateException(OFFLINE_SIGNIN_MESSAGE))
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        return try {
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 403) {
                    return Result.failure(SpotifyForbiddenException(friendlyError(403)))
                }
                if (!resp.isSuccessful) {
                    return Result.failure(IOException(friendlyError(resp.code)))
                }
                Result.success(resp.body?.string().orEmpty())
            }
        } catch (_: IOException) {
            Result.failure(IOException(OFFLINE_CONNECT_MESSAGE))
        }
    }

    private fun friendlyError(code: Int): String = when (code) {
        401 -> "Spotify sign-in expired — tap Connect Spotify to refresh."
        403 -> "Reconnect Spotify so Paperfold can read your top tracks & favorites."
        429 -> "Spotify is taking a tiny breather — try again in a moment."
        in 500..599 -> "Spotify is having a quiet hiccup — try again shortly."
        else -> OFFLINE_CONNECT_MESSAGE
    }

    companion object {
        const val TOKEN_URL = "https://accounts.spotify.com/api/token"
        const val API_BASE = "https://api.spotify.com/v1"
        const val MAX_SEARCH_LIMIT = 10
        const val DEFAULT_RECENT_LIMIT = 15
        const val MAX_PLAYLIST_ITEMS_LIMIT = 50
        const val OFFLINE_CONNECT_MESSAGE =
            "Spotify needs a moment of internet to connect — switch to Local Mixtape or Ambience anytime."
        const val OFFLINE_SIGNIN_MESSAGE =
            "Connect Spotify to browse your library — Local Mixtape and Ambience are ready offline."

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}

class SpotifyForbiddenException(message: String) : IOException(message)

/**
 * Stateless JSON parsers for Spotify 2026 Personal-tier Web API responses.
 */
object SpotifyApiParser {

    fun parseTokenResponse(
        json: String,
        previousRefreshToken: String?,
        nowMs: Long
    ): SpotifyTokenBundle? = runCatching {
        val obj = JsonParser.parseString(json).asJsonObject
        val accessToken = obj.optString("access_token") ?: return null
        if (accessToken.isBlank()) return null
        val refreshToken = obj.optString("refresh_token")?.ifBlank { null } ?: previousRefreshToken
        val expiresInSec = obj.optLong("expires_in", 3600L).coerceAtLeast(60L)
        SpotifyTokenBundle(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtEpochMs = nowMs + expiresInSec * 1000L
        )
    }.getOrNull()

    fun parseSearchResponse(json: String): SpotifySearchResults = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val tracks = root.optObject("tracks")?.optArray("items")?.mapTrackObjects().orEmpty()
        val albums = root.optObject("albums")?.optArray("items")?.mapAlbumObjects().orEmpty()
        val playlists = root.optObject("playlists")?.optArray("items")?.mapPlaylistObjects().orEmpty()
        SpotifySearchResults(
            tracks = tracks,
            albums = albums,
            playlists = playlists
        )
    }.getOrDefault(SpotifySearchResults())

    fun parsePlaylistsResponse(json: String): List<MusicCatalogItem> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        root.optArray("items")?.mapPlaylistObjects().orEmpty()
    }.getOrDefault(emptyList())

    /**
     * Parses GET /v1/playlists/{id}/items where each entry holds the track/episode under `item` (2026 API).
     */
    fun parsePlaylistItemsResponse(json: String): List<MusicCatalogItem> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val entries = root.optArray("items") ?: return emptyList()
        entries.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val entry = el.asJsonObject
            // 2026 API uses "item"; never crash if null/local/unsupported
            val itemObj = entry.optObject("item") ?: return@mapNotNull null
            itemObj.toTrackCatalogItem()
        }
    }.getOrDefault(emptyList())

    fun parseLikedTracksResponse(json: String): List<MusicCatalogItem> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val entries = root.optArray("items") ?: return emptyList()
        entries.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val entry = el.asJsonObject
            val trackObj = entry.optObject("track") ?: entry.optObject("item") ?: return@mapNotNull null
            trackObj.toTrackCatalogItem()
        }
    }.getOrDefault(emptyList())

    fun parseRecentlyPlayedResponse(json: String): List<MusicCatalogItem> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val entries = root.optArray("items") ?: return emptyList()
        entries.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val entry = el.asJsonObject
            val trackObj = entry.optObject("track") ?: entry.optObject("item") ?: return@mapNotNull null
            trackObj.toTrackCatalogItem()
        }.distinctBy { it.uri }
    }.getOrDefault(emptyList())

    fun parseTopTracksResponse(json: String): List<MusicCatalogItem> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val items = root.optArray("items") ?: return emptyList()
        items.mapTrackObjects().distinctBy { it.uri }
    }.getOrDefault(emptyList())

    fun parseTopArtistsResponse(json: String): List<SpotifyTopArtist> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val items = root.optArray("items") ?: return emptyList()
        items.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val obj = el.asJsonObject
            val name = obj.optString("name")?.trim()?.ifBlank { null } ?: return@mapNotNull null
            val uri = obj.optString("uri") ?: return@mapNotNull null
            val id = obj.optString("id") ?: uri.substringAfterLast(':')
            SpotifyTopArtist(
                id = id,
                uri = uri,
                name = name,
                artworkUrl = obj.optArray("images")?.firstImageUrl()
            )
        }.distinctBy { it.id }
    }.getOrDefault(emptyList())

    fun parseSearchTracksOnlyResponse(json: String): List<MusicCatalogItem> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        root.optObject("tracks")?.optArray("items")?.mapTrackObjects().orEmpty().distinctBy { it.uri }
    }.getOrDefault(emptyList())

    fun parseAlbumTracksResponse(
        json: String,
        fallbackArtworkUrl: String? = null,
        fallbackAlbumName: String = ""
    ): List<MusicCatalogItem> = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val items = root.optArray("items") ?: return emptyList()
        items.mapTrackObjects().map { track ->
            if (track.artworkUrl == null && fallbackArtworkUrl != null) {
                track.copy(artworkUrl = fallbackArtworkUrl, albumName = fallbackAlbumName)
            } else if (track.albumName.isBlank() && fallbackAlbumName.isNotBlank()) {
                track.copy(albumName = fallbackAlbumName)
            } else {
                track
            }
        }
    }.getOrDefault(emptyList())

    fun parseContainsResponse(json: String): Boolean = runCatching {
        val arr = JsonParser.parseString(json).asJsonArray
        if (arr.size() == 0) false else arr[0].asBoolean
    }.getOrDefault(false)

    fun parseUserDisplayName(json: String): String? = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        root.optString("display_name")?.trim()?.ifBlank { null }
            ?: root.optString("id")?.trim()?.ifBlank { null }
    }.getOrNull()

    private fun JsonArray.mapTrackObjects(): List<MusicCatalogItem> = mapNotNull { el ->
        if (!el.isJsonObject) null else el.asJsonObject.toTrackCatalogItem()
    }

    private fun JsonArray.mapAlbumObjects(): List<MusicCatalogItem> = mapNotNull { el ->
        if (!el.isJsonObject) null else el.asJsonObject.toAlbumCatalogItem()
    }

    private fun JsonArray.mapPlaylistObjects(): List<MusicCatalogItem> = mapNotNull { el ->
        if (!el.isJsonObject) null else el.asJsonObject.toPlaylistCatalogItem()
    }

    private fun JsonObject.toTrackCatalogItem(): MusicCatalogItem? {
        val uri = optString("uri") ?: return null
        val id = optString("id") ?: uri.substringAfterLast(':')
        val name = optString("name")?.ifBlank { null } ?: return null
        val artistNames = optArray("artists")
            ?.mapNotNull { a -> if (a.isJsonObject) a.asJsonObject.optString("name") else null }
            .orEmpty()
        val artists = artistNames.joinToString(", ")
        val primaryArtist = artistNames.firstOrNull().orEmpty()
        val albumObj = optObject("album")
        val art = albumObj?.optArray("images")?.firstImageUrl()
            ?: optArray("images")?.firstImageUrl()
        return MusicCatalogItem(
            id = id,
            uri = uri,
            type = CatalogItemType.TRACK,
            title = name,
            subtitle = artists.ifBlank { albumObj?.optString("name").orEmpty() },
            artworkUrl = art,
            durationMs = optLong("duration_ms", 0L),
            isPlayable = true,
            artistName = primaryArtist,
            albumId = albumObj?.optString("id"),
            albumName = albumObj?.optString("name").orEmpty()
        )
    }

    private fun JsonObject.toAlbumCatalogItem(): MusicCatalogItem? {
        val uri = optString("uri") ?: return null
        val id = optString("id") ?: uri.substringAfterLast(':')
        val name = optString("name")?.ifBlank { null } ?: return null
        val artistNames = optArray("artists")
            ?.mapNotNull { a -> if (a.isJsonObject) a.asJsonObject.optString("name") else null }
            .orEmpty()
        val artists = artistNames.joinToString(", ")
        return MusicCatalogItem(
            id = id,
            uri = uri,
            type = CatalogItemType.ALBUM,
            title = name,
            subtitle = artists,
            artworkUrl = optArray("images")?.firstImageUrl(),
            isPlayable = true,
            artistName = artistNames.firstOrNull().orEmpty(),
            albumId = id,
            albumName = name
        )
    }

    private fun JsonObject.toPlaylistCatalogItem(): MusicCatalogItem? {
        val uri = optString("uri") ?: return null
        val id = optString("id") ?: uri.substringAfterLast(':')
        val name = optString("name")?.ifBlank { null } ?: return null
        val owner = optObject("owner")?.optString("display_name").orEmpty()
        return MusicCatalogItem(
            id = id,
            uri = uri,
            type = CatalogItemType.PLAYLIST,
            title = name,
            subtitle = owner.ifBlank { "Playlist" },
            artworkUrl = optArray("images")?.firstImageUrl(),
            isPlayable = true
        )
    }

    private fun JsonArray.firstImageUrl(): String? {
        for (el in this) {
            if (el.isJsonObject) {
                val url = el.asJsonObject.optString("url")
                if (!url.isNullOrBlank()) return url
            }
        }
        return null
    }

    private fun JsonObject.optObject(key: String): JsonObject? {
        val el = get(key) ?: return null
        return if (el.isJsonObject) el.asJsonObject else null
    }

    private fun JsonObject.optArray(key: String): JsonArray? {
        val el = get(key) ?: return null
        return if (el.isJsonArray) el.asJsonArray else null
    }

    private fun JsonObject.optString(key: String): String? {
        val el = get(key) ?: return null
        return if (el.isJsonPrimitive) runCatching { el.asString }.getOrNull() else null
    }

    private fun JsonObject.optLong(key: String, default: Long): Long {
        val el = get(key) ?: return default
        return if (el.isJsonPrimitive) runCatching { el.asLong }.getOrDefault(default) else default
    }
}
