package com.example.data.music

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.spotifyTokenDataStore by preferencesDataStore(name = "paperfold_spotify_secure")

data class SpotifyTokenBundle(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtEpochMs: Long
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis(), safetyBufferMs: Long = 60_000L): Boolean {
        return accessToken.isBlank() || (expiresAtEpochMs - safetyBufferMs) <= nowMs
    }
}

/**
 * Pure PKCE (Proof Key for Code Exchange) generator following RFC 7636 S256.
 */
object PkceUtil {
    private val secureRandom = SecureRandom()

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(64)
        secureRandom.nextBytes(bytes)
        return base64UrlNoPad(bytes)
    }

    fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        return base64UrlNoPad(digest)
    }

    fun generateState(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        return base64UrlNoPad(bytes)
    }

    internal fun base64UrlNoPad(bytes: ByteArray): String {
        // Pure JVM-safe Base64 URL encoding (works identically on Android and unit tests)
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}

/**
 * Stores Spotify PKCE OAuth tokens encrypted with an AES-256-GCM key held in Android Keystore.
 * Zero plaintext tokens are written to disk.
 */
class SpotifyTokenStore(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN_ENC = stringPreferencesKey("access_token_enc")
        val REFRESH_TOKEN_ENC = stringPreferencesKey("refresh_token_enc")
        val EXPIRES_AT_MS = longPreferencesKey("expires_at_epoch_ms")
        val PENDING_VERIFIER_ENC = stringPreferencesKey("pending_verifier_enc")
        val PENDING_STATE_ENC = stringPreferencesKey("pending_state_enc")
        val USER_DISPLAY_NAME_ENC = stringPreferencesKey("user_display_name_enc")
    }

    suspend fun saveTokens(bundle: SpotifyTokenBundle) {
        val accessEnc = encrypt(bundle.accessToken)
        val refreshEnc = bundle.refreshToken?.takeIf { it.isNotBlank() }?.let { encrypt(it) }
        context.spotifyTokenDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN_ENC] = accessEnc
            if (refreshEnc != null) {
                prefs[Keys.REFRESH_TOKEN_ENC] = refreshEnc
            }
            prefs[Keys.EXPIRES_AT_MS] = bundle.expiresAtEpochMs
        }
    }

    suspend fun loadTokens(): SpotifyTokenBundle? {
        val prefs = context.spotifyTokenDataStore.data.first()
        val accessEnc = prefs[Keys.ACCESS_TOKEN_ENC] ?: return null
        val access = decrypt(accessEnc) ?: return null
        val refresh = prefs[Keys.REFRESH_TOKEN_ENC]?.let { decrypt(it) }
        val expiresAt = prefs[Keys.EXPIRES_AT_MS] ?: 0L
        return SpotifyTokenBundle(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochMs = expiresAt
        )
    }

    suspend fun saveDisplayName(displayName: String) {
        val trimmed = displayName.trim()
        if (trimmed.isEmpty()) return
        val enc = encrypt(trimmed)
        context.spotifyTokenDataStore.edit { prefs ->
            prefs[Keys.USER_DISPLAY_NAME_ENC] = enc
        }
    }

    suspend fun loadDisplayName(): String? {
        val prefs = context.spotifyTokenDataStore.data.first()
        val enc = prefs[Keys.USER_DISPLAY_NAME_ENC] ?: return null
        return decrypt(enc)?.trim()?.ifBlank { null }
    }

    suspend fun savePendingAuth(verifier: String, state: String) {
        val verifierEnc = encrypt(verifier)
        val stateEnc = encrypt(state)
        context.spotifyTokenDataStore.edit { prefs ->
            prefs[Keys.PENDING_VERIFIER_ENC] = verifierEnc
            prefs[Keys.PENDING_STATE_ENC] = stateEnc
        }
    }

    suspend fun consumePendingAuth(): Pair<String, String?>? {
        val prefs = context.spotifyTokenDataStore.data.first()
        val verifierEnc = prefs[Keys.PENDING_VERIFIER_ENC] ?: return null
        val stateEnc = prefs[Keys.PENDING_STATE_ENC]
        context.spotifyTokenDataStore.edit {
            it.remove(Keys.PENDING_VERIFIER_ENC)
            it.remove(Keys.PENDING_STATE_ENC)
        }
        val verifier = decrypt(verifierEnc) ?: return null
        val state = stateEnc?.let { decrypt(it) }
        return verifier to state
    }

    suspend fun savePendingVerifier(verifier: String) {
        val enc = encrypt(verifier)
        context.spotifyTokenDataStore.edit { prefs ->
            prefs[Keys.PENDING_VERIFIER_ENC] = enc
        }
    }

    suspend fun consumePendingVerifier(): String? {
        val prefs = context.spotifyTokenDataStore.data.first()
        val enc = prefs[Keys.PENDING_VERIFIER_ENC] ?: return null
        context.spotifyTokenDataStore.edit {
            it.remove(Keys.PENDING_VERIFIER_ENC)
            it.remove(Keys.PENDING_STATE_ENC)
        }
        return decrypt(enc)
    }

    suspend fun clear() {
        context.spotifyTokenDataStore.edit { it.clear() }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? = runCatching {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= GCM_IV_LENGTH) return null
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "paperfold_spotify_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}
