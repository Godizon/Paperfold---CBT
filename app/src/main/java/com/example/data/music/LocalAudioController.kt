package com.example.data.music

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Offline Media3 player controlling:
 * 1) Local Mixtape tracks (via PaperfoldMediaService for background/lockscreen controls).
 * 2) Dedicated looping cozy ambience ExoPlayer (`res/raw/ambient_*.ogg`, failing silently if absent).
 */
class LocalAudioController(private val context: Context) {
    private val appContext = context.applicationContext
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var ambientPlayer: ExoPlayer? = null
    private var baseMusicVolume: Float = 1f
    private var ambientFadeMultiplier: Float = 1f

    private val _tracks = MutableStateFlow<List<LocalAudioTrack>>(emptyList())
    val tracks: StateFlow<List<LocalAudioTrack>> = _tracks.asStateFlow()

    private val _state = MutableStateFlow(MusicPlayerState(source = MusicSource.LOCAL))
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncStateFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncStateFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncStateFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncStateFromPlayer()
        }
    }

    fun ensureConnected(onReady: (() -> Unit)? = null) {
        val existing = mediaController
        if (existing != null) {
            onReady?.invoke()
            return
        }
        if (controllerFuture != null) return

        val token = SessionToken(appContext, ComponentName(appContext, PaperfoldMediaService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        controller.addListener(playerListener)
                        controller.volume = baseMusicVolume
                        _state.update { it.copy(isConnected = true) }
                        syncStateFromPlayer()
                        onReady?.invoke()
                    }
                    .onFailure {
                        controllerFuture = null
                    }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    /**
     * Scans device audio via MediaStore.Audio.Media (call only after READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE grant).
     */
    suspend fun loadDeviceAudioTracks(): List<LocalAudioTrack> = withContext(Dispatchers.IO) {
        val loaded = mutableListOf<LocalAudioTrack>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        runCatching {
            appContext.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    loaded.add(
                        LocalAudioTrack(
                            id = id,
                            contentUri = uri.toString(),
                            title = cursor.getString(titleCol).orEmpty().ifBlank { "Untitled track" },
                            artist = cursor.getString(artistCol).orEmpty().ifBlank { "Local audio" },
                            album = cursor.getString(albumCol).orEmpty(),
                            durationMs = cursor.getLong(durCol).coerceAtLeast(0L)
                        )
                    )
                }
            }
        }
        _tracks.value = loaded
        loaded
    }

    /**
     * Adds SAF-picked audio files without requiring storage permissions.
     */
    suspend fun addPickedAudioUris(uris: List<Uri>): List<LocalAudioTrack> = withContext(Dispatchers.IO) {
        val added = uris.mapIndexed { idx, uri ->
            val title = queryDisplayName(uri) ?: "Picked track ${idx + 1}"
            LocalAudioTrack(
                id = (uri.toString().hashCode().toLong() and 0x7fffffffL) + idx,
                contentUri = uri.toString(),
                title = title.substringBeforeLast('.').ifBlank { title },
                artist = "Local mixtape",
                album = "Picked folder",
                durationMs = 0L
            )
        }
        val merged = (_tracks.value + added).distinctBy { it.contentUri }
        _tracks.value = merged
        added
    }

    fun playUri(uri: String) {
        ensureConnected {
            val controller = mediaController ?: return@ensureConnected
            val currentList = _tracks.value
            val matchingIndex = currentList.indexOfFirst { it.contentUri == uri }
            if (matchingIndex >= 0) {
                val items = currentList.map { it.toMediaItem() }
                controller.setMediaItems(items, matchingIndex, 0L)
            } else {
                controller.setMediaItem(
                    MediaItem.Builder()
                        .setUri(uri)
                        .setMediaId(uri)
                        .setMediaMetadata(MediaMetadata.Builder().setTitle("Local track").build())
                        .build()
                )
            }
            controller.prepare()
            controller.volume = baseMusicVolume
            controller.play()
            syncStateFromPlayer()
        }
    }

    fun enqueueItem(item: MusicCatalogItem) {
        ensureConnected {
            val controller = mediaController ?: return@ensureConnected
            val mediaItem = MediaItem.Builder()
                .setUri(item.uri)
                .setMediaId(item.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(item.subtitle)
                        .build()
                )
                .build()
            if (controller.mediaItemCount == 0) {
                controller.setMediaItem(mediaItem)
                controller.prepare()
            } else {
                val insertAt = (controller.currentMediaItemIndex + 1)
                    .coerceIn(0, controller.mediaItemCount)
                controller.addMediaItem(insertAt, mediaItem)
            }
            syncStateFromPlayer()
        }
    }

    fun removeQueuedUri(uri: String) {
        val controller = mediaController ?: return
        val currentIdx = controller.currentMediaItemIndex
        for (i in (controller.mediaItemCount - 1) downTo 0) {
            if (i != currentIdx && controller.getMediaItemAt(i).mediaId == uri) {
                controller.removeMediaItem(i)
                break
            }
        }
    }

    fun togglePlayPause() {
        ensureConnected {
            val controller = mediaController ?: return@ensureConnected
            if (controller.isPlaying) {
                controller.pause()
            } else {
                controller.volume = baseMusicVolume
                controller.play()
            }
            syncStateFromPlayer()
        }
    }

    fun pause() {
        mediaController?.pause()
        syncStateFromPlayer()
    }

    fun skipNext() {
        mediaController?.seekToNextMediaItem()
        syncStateFromPlayer()
    }

    fun skipPrevious() {
        mediaController?.seekToPreviousMediaItem()
        syncStateFromPlayer()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        syncStateFromPlayer()
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        syncStateFromPlayer()
    }

    fun cycleRepeat() {
        val controller = mediaController ?: return
        val next = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = next
        syncStateFromPlayer()
    }

    fun setFadeMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(0f, 1f)
        mediaController?.volume = baseMusicVolume * clamped
        ambientPlayer?.volume = _state.value.ambientVolume * clamped * ambientFadeMultiplier
    }

    fun resetFadeMultiplier() {
        mediaController?.volume = baseMusicVolume
        ambientPlayer?.volume = _state.value.ambientVolume * ambientFadeMultiplier
    }

    fun setAmbientFadeMultiplier(multiplier: Float) {
        ambientFadeMultiplier = multiplier.coerceIn(0f, 1f)
        ambientPlayer?.volume = (_state.value.ambientVolume * ambientFadeMultiplier).coerceIn(0f, 1f)
    }

    fun refreshPosition() {
        val controller = mediaController ?: return
        _state.update {
            it.copy(
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.coerceAtLeast(0L)
            )
        }
    }

    /**
     * Loops optional cozy ambience from res/raw/ambient_*.ogg.
     * Fails silently if the audio file has not been added yet.
     */
    fun setAmbientTrack(track: AmbientTrack) {
        _state.update { it.copy(ambientTrack = track) }
        val resName = track.rawResName
        if (resName == null) {
            ambientPlayer?.pause()
            return
        }
        val resId = appContext.resources.getIdentifier(resName, "raw", appContext.packageName)
        if (resId == 0) {
            // Silently ignore when user hasn't dropped ambient_*.ogg into res/raw/ yet
            ambientPlayer?.pause()
            return
        }
        val player = ambientPlayer ?: ExoPlayer.Builder(appContext).build().also {
            it.repeatMode = Player.REPEAT_MODE_ONE
            ambientPlayer = it
        }
        val uri = Uri.parse("android.resource://${appContext.packageName}/$resId")
        player.setMediaItem(MediaItem.fromUri(uri))
        player.volume = (_state.value.ambientVolume * ambientFadeMultiplier).coerceIn(0f, 1f)
        player.prepare()
        player.play()
    }

    fun setAmbientVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.update { it.copy(ambientVolume = clamped) }
        ambientPlayer?.volume = (clamped * ambientFadeMultiplier).coerceIn(0f, 1f)
    }

    fun release() {
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        ambientPlayer?.release()
        ambientPlayer = null
    }

    private fun syncStateFromPlayer() {
        val controller = mediaController ?: return
        val metadata = controller.mediaMetadata
        val mediaItem = controller.currentMediaItem
        val repeat = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        _state.update { current ->
            current.copy(
                source = MusicSource.LOCAL,
                isConnected = true,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                title = metadata.title?.toString().orEmpty().ifBlank { current.title },
                artist = metadata.artist?.toString().orEmpty(),
                albumName = metadata.albumTitle?.toString().orEmpty(),
                trackUri = mediaItem?.mediaId.orEmpty(),
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.coerceAtLeast(0L),
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = repeat
            )
        }
    }

    private fun LocalAudioTrack.toMediaItem(): MediaItem = MediaItem.Builder()
        .setUri(contentUri)
        .setMediaId(contentUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build()
        )
        .build()

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}
