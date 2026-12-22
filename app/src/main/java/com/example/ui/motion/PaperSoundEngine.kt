package com.example.ui.motion

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.R
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight, 100% offline SoundPool wrapper for handcrafted stationery foley
 * and soft breathing chimes. Thread-safe and releases native resources cleanly in onDispose.
 */
class PaperSoundPlayer internal constructor(
    private val soundPool: SoundPool?,
    private val enabled: Boolean,
    private val paperFoldId: Int = 0,
    private val waxCrackId: Int = 0,
    private val paperTearId: Int = 0,
    private val brassClaspId: Int = 0,
    private val softTickId: Int = 0,
    private val breathInId: Int = 0,
    private val breathOutId: Int = 0,
    private val loadedIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()
) {
    private val released = AtomicBoolean(false)

    private fun play(sampleId: Int, volume: Float, rate: Float = 1f) {
        val pool = soundPool ?: return
        if (!enabled || released.get() || sampleId == 0) return
        if (sampleId !in loadedIds) return
        val v = volume.coerceIn(0f, 1f)
        runCatching { pool.play(sampleId, v, v, 1, 0, rate) }
    }

    // Core foley palette. Keep these short and deliberately quiet so they feel like
    // paper, wood and brass in the room rather than conventional game UI sounds.
    fun playPaperFold(volume: Float = 0.62f, rate: Float = 0.96f) = play(paperFoldId, volume, rate)
    fun playWaxCrack(volume: Float = 0.52f) = play(waxCrackId, volume, 0.92f)
    fun playPaperTear(volume: Float = 0.48f) = play(paperTearId, volume, 0.94f)
    fun playBrassClasp(volume: Float = 0.48f, rate: Float = 0.90f) = play(brassClaspId, volume, rate)
    fun playSoftTick(volume: Float = 0.30f) = play(softTickId, volume, 0.96f)
    fun playBreathIn(volume: Float = 0.40f) = play(breathInId, volume, 0.92f)
    fun playBreathOut(volume: Float = 0.38f) = play(breathOutId, volume, 0.90f)

    // Semantic cues let screens choose a tactile material without duplicating audio logic.
    fun playPageTurn() = playPaperFold(volume = 0.44f)
    fun playPaperSlide() = playPaperTear(volume = 0.34f)
    fun playDrawerOpen() = playPaperFold(volume = 0.54f, rate = 0.88f)
    fun playDrawerClose() = playPaperFold(volume = 0.40f, rate = 0.82f)
    fun playRecordSeat() = playWaxCrack(volume = 0.40f)
    fun playRecordLift() = playPaperSlide()
    fun playRecordDrop() = playBrassClasp(volume = 0.38f)
    fun playSelection() = playSoftTick(volume = 0.24f)
    fun playConfirm() = playBrassClasp(volume = 0.46f)
    fun playGentleButton() = playSoftTick(volume = 0.28f)

    internal fun release() {
        if (released.compareAndSet(false, true)) {
            runCatching { soundPool?.release() }
        }
    }

    companion object {
        val NoOp = PaperSoundPlayer(soundPool = null, enabled = false)

        internal fun create(context: Context, enabled: Boolean): PaperSoundPlayer {
            return runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build()
                val loaded = ConcurrentHashMap.newKeySet<Int>()
                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loaded.add(sampleId)
                }
                PaperSoundPlayer(
                    soundPool = pool,
                    enabled = enabled,
                    paperFoldId = pool.load(context, R.raw.paper_fold, 1),
                    waxCrackId = pool.load(context, R.raw.wax_crack, 1),
                    paperTearId = pool.load(context, R.raw.paper_tear, 1),
                    brassClaspId = pool.load(context, R.raw.brass_clasp, 1),
                    softTickId = pool.load(context, R.raw.soft_tick, 1),
                    breathInId = pool.load(context, R.raw.breath_chime_in, 1),
                    breathOutId = pool.load(context, R.raw.breath_chime_out, 1),
                    loadedIds = loaded
                )
            }.getOrElse { NoOp }
        }
    }
}

val LocalPaperSoundPlayer = compositionLocalOf { PaperSoundPlayer.NoOp }

/**
 * Provides a single lifecycle-safe [PaperSoundPlayer] across the entire Compose tree,
 * honoring the user's offline Sound Effects toggle.
 */
@Composable
fun ProvidePaperSound(
    enabled: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val player = remember(context, enabled) {
        if (enabled) PaperSoundPlayer.create(context.applicationContext, enabled = true)
        else PaperSoundPlayer.NoOp
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    CompositionLocalProvider(
        LocalPaperSoundPlayer provides player,
        content = content
    )
}
