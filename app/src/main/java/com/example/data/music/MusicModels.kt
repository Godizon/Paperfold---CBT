package com.example.data.music

import android.graphics.Bitmap
import com.example.BuildConfig

enum class MusicSource {
    SPOTIFY,
    LOCAL
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class AmbientTrack(val displayName: String, val rawResName: String?) {
    NONE("Silence", null),
    RAIN("Soft Rain", "ambient_rain"),
    VINYL_CRACKLE("Vinyl Crackle", "ambient_vinyl"),
    NIGHT_WIND("Night Wind", "ambient_wind")
}

data class MusicPlayerState(
    val source: MusicSource = MusicSource.LOCAL,
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val albumName: String = "",
    val albumArtBitmap: Bitmap? = null,
    val trackUri: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isLiked: Boolean = false,
    val sleepTimerRemainingSec: Int? = null,
    val ambientTrack: AmbientTrack = AmbientTrack.NONE,
    val ambientVolume: Float = 0.45f,
    val errorMessage: String? = null
)

enum class CatalogItemType {
    TRACK,
    ALBUM,
    PLAYLIST,
    ARTIST
}

data class MusicCatalogItem(
    val id: String,
    val uri: String,
    val type: CatalogItemType,
    val title: String,
    val subtitle: String,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val isPlayable: Boolean = true,
    val artistName: String = "",
    val albumId: String? = null,
    val albumName: String = ""
)

data class SpotifyTopArtist(
    val id: String,
    val uri: String,
    val name: String,
    val artworkUrl: String? = null
)

data class MoodQuickStamp(
    val id: String,
    val label: String,
    val query: String,
    val preferLiked: Boolean = false,
    val rotationDeg: Float = 0f
)

data class RecordCrateState(
    val isLoading: Boolean = false,
    val recentlySpun: List<MusicCatalogItem> = emptyList(),
    val pickedForYou: List<MusicCatalogItem> = emptyList(),
    val onRepeatTracks: List<MusicCatalogItem> = emptyList(),
    val favoriteArtistName: String? = null,
    val moreLikeArtistTracks: List<MusicCatalogItem> = emptyList(),
    val likedPreview: List<MusicCatalogItem> = emptyList(),
    val playlistsPreview: List<MusicCatalogItem> = emptyList(),
    val moodCrateTracks: List<MusicCatalogItem> = emptyList(),
    val selectedMoodStampId: String = "soft_and_slow",
    val isLoadingMoodCrate: Boolean = false,
    val needsTopReadReconnect: Boolean = false,
    val errorMessage: String? = null
)

object AmbientCatalogHelper {
    const val URI_PREFIX = "paperfold:ambient:"

    fun ambientUri(track: AmbientTrack): String = "$URI_PREFIX${track.name}"

    fun parseAmbientUri(uri: String): AmbientTrack? {
        if (!uri.startsWith(URI_PREFIX)) return null
        val name = uri.removePrefix(URI_PREFIX)
        return AmbientTrack.entries.firstOrNull { it.name == name }
    }

    fun offlineAmbientSleeves(): List<MusicCatalogItem> = listOf(
        MusicCatalogItem(
            id = "ambient_rain",
            uri = ambientUri(AmbientTrack.RAIN),
            type = CatalogItemType.TRACK,
            title = "Soft Rain",
            subtitle = "Cozy window-pane ambience",
            isPlayable = true,
            artistName = "Paperfold Ambience"
        ),
        MusicCatalogItem(
            id = "ambient_vinyl",
            uri = ambientUri(AmbientTrack.VINYL_CRACKLE),
            type = CatalogItemType.TRACK,
            title = "Vinyl Crackle",
            subtitle = "Warm needle hearth crackle",
            isPlayable = true,
            artistName = "Paperfold Ambience"
        ),
        MusicCatalogItem(
            id = "ambient_wind",
            uri = ambientUri(AmbientTrack.NIGHT_WIND),
            type = CatalogItemType.TRACK,
            title = "Night Wind",
            subtitle = "Gentle twilight breeze",
            isPlayable = true,
            artistName = "Paperfold Ambience"
        )
    )
}

sealed interface RecordSleeveTarget {
    data class Album(val item: MusicCatalogItem) : RecordSleeveTarget
    data class Artist(val artistName: String, val seedArtworkUrl: String? = null) : RecordSleeveTarget
}

sealed class PlaylistItemsResult {
    data class Items(val items: List<MusicCatalogItem>) : PlaylistItemsResult()
    data class Restricted(val playlistUri: String, val message: String) : PlaylistItemsResult()
    data class Error(val message: String) : PlaylistItemsResult()
}

data class SpotifySearchResults(
    val tracks: List<MusicCatalogItem> = emptyList(),
    val albums: List<MusicCatalogItem> = emptyList(),
    val playlists: List<MusicCatalogItem> = emptyList()
)

data class LocalAudioTrack(
    val id: Long,
    val contentUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long
)

/**
 * Safe runtime accessor for BuildConfig Spotify settings.
 * Never throws or crashes when SPOTIFY_CLIENT_ID is blank or still set to the template placeholder.
 */
object SpotifyConfig {
    private const val PLACEHOLDER_CLIENT_ID = "MY_SPOTIFY_CLIENT_ID"

    val clientId: String
        get() = runCatching { BuildConfig.SPOTIFY_CLIENT_ID.trim() }.getOrDefault("")

    val redirectUri: String
        get() = runCatching { BuildConfig.SPOTIFY_REDIRECT_URI.trim() }
            .getOrDefault("paperfold://callback")
            .ifBlank { "paperfold://callback" }

    val isConfigured: Boolean
        get() = isValidClientId(clientId)

    internal fun isValidClientId(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isNotEmpty() &&
            !trimmed.equals(PLACEHOLDER_CLIENT_ID, ignoreCase = true)
    }

    val scopes: Array<String> = arrayOf(
        "app-remote-control",
        "user-library-read",
        "user-library-modify",
        "playlist-read-private",
        "playlist-read-collaborative",
        "playlist-modify-private",
        "user-read-recently-played",
        "user-read-playback-state",
        "user-top-read"
    )
}
