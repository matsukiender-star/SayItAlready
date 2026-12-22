package com.matsukiender.diloya.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Imágenes de las cartas (plan, sección 3): WebP chicos dentro del APK, en
 * packs/img/<id del mazo>/. Nada se descarga, todo funciona sin internet.
 */
object DeckImages {
    fun path(deckId: String, file: String) = "img/$deckId/$file"

    /** Decodifica las imágenes del mazo. Una que falte o esté dañada se salta: la carta queda solo con texto. */
    fun load(context: Context, deck: Deck): Map<String, ImageBitmap> =
        deck.words.mapNotNull { it.image }.distinct().mapNotNull { file ->
            runCatching {
                context.assets.open(path(deck.id, file)).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { file to it.asImageBitmap() }
        }.toMap()
}
