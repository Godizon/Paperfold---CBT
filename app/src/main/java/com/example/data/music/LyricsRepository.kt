package com.example.data.music

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.music.CachedLyricsDao
import com.example.data.music.CachedLyricsEntity
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale

data class LyricLine(val timeMs: Long, val text: String)

enum class LyricsStatus { LOADING, SYNCED, PLAIN, INSTRUMENTAL, NOT_FOUND }

data class LyricsResult(
    val status: LyricsStatus,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null
)

class LyricsRepository(
    private val context: Context,
    private val cache: CachedLyricsDao?,
    private val httpClient: OkHttpClient
) {
    suspend fun getLyrics(
        trackKey: String,
        artist: String,
        title: String,
        album: String?,
        durationMs: Long,
        localTrackUri: String? = null
    ): LyricsResult = withContext(Dispatchers.IO) {
        if (trackKey.isBlank() || title.isBlank()) return@withContext LyricsResult(LyricsStatus.NOT_FOUND)

        // Room is always checked first: instant offline reuse.
        val cached = runCatching { cache?.get(trackKey) }.getOrNull()
        if (cached != null && (cached.syncedLrc != null || cached.plainLyrics != null || cached.isInstrumental)) {
            return@withContext cached.toResult()
        }

        // For local tracks, a neighbouring .lrc file takes priority over network lookup.
        if (!localTrackUri.isNullOrBlank()) {
            val sidecar = findSiblingLrc(Uri.parse(localTrackUri), title)
            if (!sidecar.isNullOrBlank()) {
                val lines = parseLrc(sidecar)
                if (lines.isNotEmpty()) {
                    runCatching {
                        cache?.upsert(CachedLyricsEntity(trackKey, sidecar, null, false, System.currentTimeMillis()))
                    }
                    return@withContext LyricsResult(LyricsStatus.SYNCED, lines)
                }
                if (sidecar.isNotBlank()) return@withContext LyricsResult(LyricsStatus.PLAIN, plainLyrics = sidecar)
            }
        }

        val durationSeconds = (durationMs / 1000L).takeIf { it > 0L }
        val getAttempt = runCatching {
            val url = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
                .addQueryParameter("artist_name", artist)
                .addQueryParameter("track_name", title)
                .apply { if (!album.isNullOrBlank()) addQueryParameter("album_name", album) }
                .apply { if (durationSeconds != null) addQueryParameter("duration", durationSeconds.toString()) }
                .build()
            requestJson(url.toString())
        }
        val exact = getAttempt.getOrNull()
        val chosen = if (exact != null) {
            runCatching { JsonParser.parseString(exact).asJsonObject }.getOrNull()
        } else if ((getAttempt.exceptionOrNull() as? LrclibHttpException)?.statusCode == 404) {
            // Exactly one search fallback, and only when the exact endpoint returns 404.
            val search = runCatching {
                val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                    .addQueryParameter("q", "$title $artist")
                    .build()
                val body = requestJson(url.toString())
                val array = JsonParser.parseString(body).asJsonArray
                array.mapNotNull { it.takeIf { e -> e.isJsonObject }?.asJsonObject }
                    .filter { obj ->
                        val d = obj.get("duration")?.takeIf { !it.isJsonNull }?.asDouble?.toLong()
                        durationSeconds == null || (d != null && kotlin.math.abs(d - durationSeconds) <= 5L)
                    }
                    .minByOrNull { obj ->
                        val d = obj.get("duration")?.takeIf { !it.isJsonNull }?.asDouble?.toLong()
                        if (durationSeconds == null || d == null) 0L else kotlin.math.abs(d - durationSeconds)
                    }
            }.getOrNull()
            search
        } else null

        if (chosen == null) return@withContext LyricsResult(LyricsStatus.NOT_FOUND)

        val synced = chosen.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }
        val plain = chosen.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }
        val instrumental = chosen.get("instrumental")?.takeIf { !it.isJsonNull }?.asBoolean == true
        val result = when {
            synced != null && parseLrc(synced).isNotEmpty() -> LyricsResult(LyricsStatus.SYNCED, parseLrc(synced))
            plain != null -> LyricsResult(LyricsStatus.PLAIN, plainLyrics = plain)
            instrumental -> LyricsResult(LyricsStatus.INSTRUMENTAL)
            else -> LyricsResult(LyricsStatus.NOT_FOUND)
        }
        // Cache successful hits only. Misses are deliberately retried later.
        if (result.status != LyricsStatus.NOT_FOUND) {
            runCatching {
                cache?.upsert(CachedLyricsEntity(trackKey, synced, plain, instrumental, System.currentTimeMillis()))
            }
        }
        result
    }

    private fun requestJson(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw LrclibHttpException(response.code)
            return response.body?.string().orEmpty()
        }
    }

    private fun findSiblingLrc(audioUri: Uri, title: String): String? {
        // Direct filesystem URI or a MediaStore URI whose filesystem path remains exposed.
        val audioFile = when (audioUri.scheme) {
            "file" -> audioUri.path?.let(::File)
            "content" -> runCatching {
                context.contentResolver.query(audioUri, arrayOf("_data"), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0)?.let(::File) else null
                }
            }.getOrNull()
            else -> null
        }
        if (audioFile != null) {
            val base = audioFile.nameWithoutExtension
            val candidates = listOf(File(audioFile.parentFile, "$base.lrc"), File(audioFile.parentFile, "$title.lrc"))
            candidates.firstOrNull { it.isFile }?.let { return it.readText() }
        }

        // SAF tree URIs allow listing sibling documents without requesting broad storage access.
        return runCatching {
            if (audioUri.authority == null || !DocumentsContract.isTreeUri(audioUri)) return@runCatching null
            val documentId = DocumentsContract.getDocumentId(audioUri)
            val parentId = documentId.substringBeforeLast('/', "")
            if (parentId.isBlank()) return@runCatching null
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(audioUri, parentId)
            val projection = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            context.contentResolver.query(children, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val audioName = queryDisplayName(context.contentResolver, audioUri)?.substringBeforeLast('.') ?: title
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol) ?: continue
                    if (name.equals("$audioName.lrc", true) || name.equals("$title.lrc", true)) {
                        val child = DocumentsContract.buildDocumentUriUsingTree(audioUri, cursor.getString(idCol))
                        return@runCatching context.contentResolver.openInputStream(child)?.bufferedReader()?.use { it.readText() }
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    private class LrclibHttpException(val statusCode: Int) : java.io.IOException("LRCLIB HTTP $statusCode")

    companion object {
        const val USER_AGENT = "Paperfold/1.0 (personal-android-app)"

        fun parseLrc(raw: String): List<LyricLine> {
            val timestamp = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
            return raw.lineSequence().flatMap { line ->
                val matches = timestamp.findAll(line).toList()
                if (matches.isEmpty()) emptySequence()
                else {
                    val text = line.replace(timestamp, "").trim()
                    matches.asSequence().map { match ->
                        val minutes = match.groupValues[1].toLong()
                        val seconds = match.groupValues[2].toLong()
                        val fraction = match.groupValues[3]
                        val millis = when (fraction.length) {
                            1 -> fraction.toLong() * 100L
                            2 -> fraction.toLong() * 10L
                            3 -> fraction.toLong()
                            else -> 0L
                        }
                        LyricLine((minutes * 60L + seconds) * 1000L + millis, text)
                    }
                }
            }.sortedBy { it.timeMs }.toList()
        }

        private fun CachedLyricsEntity.toResult(): LyricsResult = when {
            isInstrumental -> LyricsResult(LyricsStatus.INSTRUMENTAL)
            !syncedLrc.isNullOrBlank() -> LyricsResult(LyricsStatus.SYNCED, parseLrc(syncedLrc))
            !plainLyrics.isNullOrBlank() -> LyricsResult(LyricsStatus.PLAIN, plainLyrics = plainLyrics)
            else -> LyricsResult(LyricsStatus.NOT_FOUND)
        }
    }
}
