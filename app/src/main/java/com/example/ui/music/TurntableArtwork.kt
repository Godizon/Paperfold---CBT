package com.example.ui.music

import android.graphics.BitmapFactory
import android.util.Base64

/**
 * Small bundled artwork cut from the generated Paperfold botanical/postcard assets.
 * Decoded lazily once; no network request and no album-art substitution.
 */
internal object TurntableArtwork {
    private const val FLOWER_WEBP = "$flower"
    private const val DUSK_WEBP = "$photo"

    val pressedFlower by lazy(LazyThreadSafetyMode.PUBLICATION) {
        BitmapFactory.decodeByteArray(Base64.decode(FLOWER_WEBP, Base64.DEFAULT), 0, Base64.decode(FLOWER_WEBP, Base64.DEFAULT).size)
    }
    val duskPostcard by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val bytes = Base64.decode(DUSK_WEBP, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
}
