package com.example

import com.example.data.PreferencesManager
import com.example.data.SeasonalPlaylistRef
import com.example.data.music.CatalogItemType
import com.example.data.music.PkceUtil
import com.example.data.music.SpotifyApiParser
import com.example.data.music.SpotifyConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64

class MusicEngineTest {

    @Test
    fun `spotify config treats blank and placeholder client ids as disabled`() {
        assertFalse(SpotifyConfig.isValidClientId(""))
        assertFalse(SpotifyConfig.isValidClientId("   "))
        assertFalse(SpotifyConfig.isValidClientId("MY_SPOTIFY_CLIENT_ID"))
        assertFalse(SpotifyConfig.isValidClientId("my_spotify_client_id"))
        assertTrue(SpotifyConfig.isValidClientId("5a34142da0eb45e1b3d163a238aa851e"))
    }

    @Test
    fun `pkce util generates url-safe verifier and valid s256 challenge`() {
        val v1 = PkceUtil.generateCodeVerifier()
        val v2 = PkceUtil.generateCodeVerifier()
        assertNotEquals(v1, v2)
        assertTrue(v1.length in 43..128)
        assertFalse(v1.contains("="))
        assertFalse(v1.contains("+"))
        assertFalse(v1.contains("/"))

        val expectedChallenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(v1.toByteArray(Charsets.US_ASCII))
        )
        assertEquals(expectedChallenge, PkceUtil.generateCodeChallenge(v1))
    }

    @Test
    fun `playlist items parser reads 2026 item key and skips null entries`() {
        val json = """
            {
              "items": [
                {
                  "item": {
                    "id": "abc123",
                    "uri": "spotify:track:abc123",
                    "name": "Paper Cranes",
                    "duration_ms": 204000,
                    "artists": [{ "name": "Lofi Artist" }],
                    "album": { "name": "Quiet Hours", "images": [{ "url": "https://img.example/cover.jpg" }] }
                  }
                },
                { "item": null },
                { "track": { "id": "ignoredOldKey", "uri": "spotify:track:old", "name": "Old Shape" } }
              ]
            }
        """.trimIndent()

        val items = SpotifyApiParser.parsePlaylistItemsResponse(json)
        assertEquals(1, items.size)
        val first = items.first()
        assertEquals("abc123", first.id)
        assertEquals("spotify:track:abc123", first.uri)
        assertEquals(CatalogItemType.TRACK, first.type)
        assertEquals("Paper Cranes", first.title)
        assertEquals("Lofi Artist", first.subtitle)
        assertEquals("https://img.example/cover.jpg", first.artworkUrl)
        assertEquals(204000L, first.durationMs)
    }

    @Test
    fun `search contains and token parsers handle spotify responses safely`() {
        val searchJson = """
            {
              "tracks": { "items": [{ "id": "t1", "uri": "spotify:track:t1", "name": "Rainy Window", "artists": [{ "name": "Maya" }] }] },
              "albums": { "items": [{ "id": "a1", "uri": "spotify:album:a1", "name": "Sunday Tea", "artists": [{ "name": "Kira" }] }] },
              "playlists": { "items": [{ "id": "p1", "uri": "spotify:playlist:p1", "name": "Soft Dusk Mix", "owner": { "display_name": "Paperfold" } }] }
            }
        """.trimIndent()
        val parsed = SpotifyApiParser.parseSearchResponse(searchJson)
        assertEquals(1, parsed.tracks.size)
        assertEquals(1, parsed.albums.size)
        assertEquals(1, parsed.playlists.size)
        assertEquals("Soft Dusk Mix", parsed.playlists.first().title)

        assertTrue(SpotifyApiParser.parseContainsResponse("[true]"))
        assertFalse(SpotifyApiParser.parseContainsResponse("[false]"))
        assertFalse(SpotifyApiParser.parseContainsResponse("[]"))

        val refreshed = SpotifyApiParser.parseTokenResponse(
            json = """{"access_token":"new_tok","expires_in":3600}""",
            previousRefreshToken = "old_ref",
            nowMs = 1_000_000L
        )
        assertEquals("new_tok", refreshed?.accessToken)
        assertEquals("old_ref", refreshed?.refreshToken)
        assertEquals(4_600_000L, refreshed?.expiresAtEpochMs)
        assertNull(SpotifyApiParser.parseTokenResponse("not-json", null, 0L))
    }

    @Test
    fun `seasonal playlists map encodes and decodes safely`() {
        val map = mapOf(
            "REST_HEARTH" to SeasonalPlaylistRef("spotify:playlist:rest", "Warm Tea"),
            "SOFT_DUSK" to SeasonalPlaylistRef("content://local/dusk", "Quiet Evening")
        )
        val encoded = PreferencesManager.encodeSeasonalPlaylists(map)
        val decoded = PreferencesManager.decodeSeasonalPlaylists(encoded)
        assertEquals(map, decoded)
        assertEquals(emptyMap<String, SeasonalPlaylistRef>(), PreferencesManager.decodeSeasonalPlaylists("broken"))
    }

    @Test
    fun `user profile parser reads display_name and falls back cleanly`() {
        assertEquals("Maya", SpotifyApiParser.parseUserDisplayName("""{"id":"maya_id","display_name":"Maya"}"""))
        assertEquals("maya_id", SpotifyApiParser.parseUserDisplayName("""{"id":"maya_id","display_name":""}"""))
        assertNull(SpotifyApiParser.parseUserDisplayName("""{}"""))
        assertNull(SpotifyApiParser.parseUserDisplayName("broken"))
    }

    @Test
    fun `spotify config includes user-top-read scope for record crate discovery`() {
        assertTrue(SpotifyConfig.scopes.contains("user-top-read"))
        assertTrue(SpotifyConfig.scopes.contains("user-read-recently-played"))
        assertTrue(SpotifyConfig.scopes.contains("user-library-read"))
    }

    @Test
    fun `recent search helper deduplicates case-insensitively and caps at 8`() {
        var list = emptyList<String>()
        listOf("Rain", "Piano", "Acoustic", "Lofi", "Jazz", "Night", "Tea", "Warm", "Wind", "rain")
            .forEach { term ->
                list = PreferencesManager.updateRecentSearches(list, term)
            }
        assertEquals(8, list.size)
        assertEquals("rain", list.first())
        assertFalse(list.contains("Piano"))
        assertFalse(list.contains("Rain"))

        val encoded = PreferencesManager.encodeRecentSearches(list)
        assertEquals(list, PreferencesManager.decodeRecentSearches(encoded))
        assertEquals(emptyList<String>(), PreferencesManager.decodeRecentSearches("not-json"))
    }

    @Test
    fun `record crate parsers deduplicate recents and parse top tracks, artists, artist search, and album tracks`() {
        val recentlyPlayedJson = """
            {
              "items": [
                { "track": { "id": "t1", "uri": "spotify:track:t1", "name": "Quiet Rain", "duration_ms": 180000, "artists": [{ "name": "Nora" }], "album": { "id": "alb1", "images": [{ "url": "https://img/1.jpg" }] } } },
                { "track": { "id": "t1", "uri": "spotify:track:t1", "name": "Quiet Rain", "duration_ms": 180000, "artists": [{ "name": "Nora" }], "album": { "id": "alb1", "images": [{ "url": "https://img/1.jpg" }] } } },
                { "track": { "id": "t2", "uri": "spotify:track:t2", "name": "Soft Dusk", "duration_ms": 210000, "artists": [{ "name": "Eli" }], "album": { "id": "alb2", "images": [] } } }
              ]
            }
        """.trimIndent()
        val recents = SpotifyApiParser.parseRecentlyPlayedResponse(recentlyPlayedJson)
        assertEquals(2, recents.size)
        assertEquals("Quiet Rain", recents[0].title)
        assertEquals("Nora", recents[0].artistName)
        assertEquals("alb1", recents[0].albumId)

        val topTracksJson = """
            {
              "items": [
                { "id": "top1", "uri": "spotify:track:top1", "name": "Evening Tea", "duration_ms": 195000, "artists": [{ "name": "Sora" }], "album": { "id": "alb3", "images": [{ "url": "https://img/top.jpg" }] } }
              ]
            }
        """.trimIndent()
        val topTracks = SpotifyApiParser.parseTopTracksResponse(topTracksJson)
        assertEquals(1, topTracks.size)
        assertEquals("Evening Tea", topTracks[0].title)
        assertEquals("Sora", topTracks[0].artistName)

        val topArtistsJson = """
            {
              "items": [
                { "id": "art1", "name": "Phoebe", "uri": "spotify:artist:art1", "images": [{ "url": "https://img/art.jpg" }] }
              ]
            }
        """.trimIndent()
        val topArtists = SpotifyApiParser.parseTopArtistsResponse(topArtistsJson)
        assertEquals(1, topArtists.size)
        assertEquals("Phoebe", topArtists[0].name)

        val artistSearchJson = """
            {
              "tracks": {
                "items": [
                  { "id": "s1", "uri": "spotify:track:s1", "name": "Kyoto Rain", "duration_ms": 200000, "artists": [{ "name": "Phoebe" }], "album": { "id": "alb4", "images": [] } }
                ]
              }
            }
        """.trimIndent()
        val artistTracks = SpotifyApiParser.parseSearchTracksOnlyResponse(artistSearchJson)
        assertEquals(1, artistTracks.size)
        assertEquals("Kyoto Rain", artistTracks[0].title)

        val albumTracksJson = """
            {
              "items": [
                { "id": "albt1", "uri": "spotify:track:albt1", "name": "Track One", "duration_ms": 160000, "artists": [{ "name": "Kira" }] }
              ]
            }
        """.trimIndent()
        val albumTracks = SpotifyApiParser.parseAlbumTracksResponse(albumTracksJson, fallbackArtworkUrl = "https://img/alb.jpg")
        assertEquals(1, albumTracks.size)
        assertEquals("https://img/alb.jpg", albumTracks[0].artworkUrl)
    }

    @Test
    fun `ambient catalog helper round-trips synthetic uris and builds offline sleeves`() {
        val uri = com.example.data.music.AmbientCatalogHelper.ambientUri(com.example.data.music.AmbientTrack.RAIN)
        assertEquals("paperfold:ambient:RAIN", uri)
        assertEquals(
            com.example.data.music.AmbientTrack.RAIN,
            com.example.data.music.AmbientCatalogHelper.parseAmbientUri(uri)
        )
        assertEquals(
            com.example.data.music.AmbientTrack.VINYL_CRACKLE,
            com.example.data.music.AmbientCatalogHelper.parseAmbientUri("paperfold:ambient:VINYL_CRACKLE")
        )
        assertNull(com.example.data.music.AmbientCatalogHelper.parseAmbientUri("spotify:track:123"))

        val sleeves = com.example.data.music.AmbientCatalogHelper.offlineAmbientSleeves()
        assertEquals(3, sleeves.size)
        assertTrue(sleeves.all { it.uri.startsWith("paperfold:ambient:") })
    }

    @Test
    fun `resolveDividerSleeves gates today tab on seasonal pin and populates local pool`() {
        val pinned = SeasonalPlaylistRef("spotify:playlist:hearth", "Warm Hearth")
        val emptyState = com.example.data.music.RecordCrateState()

        val noPinToday = com.example.ui.music.resolveDividerSleeves(
            divider = com.example.ui.music.CrateDivider.TODAY,
            crateState = emptyState,
            localTracks = emptyList(),
            seasonalPinned = null,
            season = com.example.data.cycle.CycleSeason.REST_HEARTH
        )
        assertTrue(noPinToday.isEmpty())

        val withPinToday = com.example.ui.music.resolveDividerSleeves(
            divider = com.example.ui.music.CrateDivider.TODAY,
            crateState = emptyState,
            localTracks = emptyList(),
            seasonalPinned = pinned,
            season = com.example.data.cycle.CycleSeason.REST_HEARTH
        )
        assertEquals(1, withPinToday.size)
        assertEquals("Warm Hearth", withPinToday.first().title)

        val localTrack = com.example.data.music.LocalAudioTrack(
            id = 42L,
            contentUri = "content://media/external/audio/media/42",
            title = "Attic Tape",
            artist = "Home Reel",
            album = "Garage",
            durationMs = 120_000L
        )
        val localPool = com.example.ui.music.resolveDividerSleeves(
            divider = com.example.ui.music.CrateDivider.LOCAL,
            crateState = emptyState,
            localTracks = listOf(localTrack),
            seasonalPinned = null,
            season = com.example.data.cycle.CycleSeason.CLASSIC
        )
        assertEquals(4, localPool.size)
        assertEquals("Attic Tape", localPool.first().title)
    }
}
