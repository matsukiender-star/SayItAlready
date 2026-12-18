package com.matsukiender.diloya.data

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.random.Random

/** Enlaces para compartir mazos (js/services/share.js y compress.js). */
object Share {
    /** Versión web publicada, la misma que usaba la app de Android 2.0.0. */
    private const val WEB_URL = "https://matsukiender-star.github.io/SayItAlready/"

    fun deckUrl(deck: Deck): String = "${WEB_URL}?view=edit&add=${compress(DeckParser.toJson(deck).toString())}"

    /** DeflateRaw + base64 apto para URL, sin «=». */
    fun compress(text: String): String {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
        deflater.setInput(text.toByteArray(Charsets.UTF_8))
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!deflater.finished()) out.write(buf, 0, deflater.deflate(buf))
        deflater.end()
        return Base64.encodeToString(out.toByteArray(), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    fun decompress(b64: String): String {
        val bytes = Base64.decode(b64, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        val inflater = Inflater(true)
        inflater.setInput(bytes)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished()) {
            val n = inflater.inflate(buf)
            if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            out.write(buf, 0, n)
        }
        inflater.end()
        return out.toString(Charsets.UTF_8.name())
    }
}

/** randomVividColor() y slugify() de la 2.0.0. */
object DeckText {
    fun slugify(text: String): String =
        Categories.normalize(text).replace(Regex("[^a-z0-9]+"), "-").trim('-')

    fun randomVividColor(): Long {
        val h = Random.nextInt(360).toFloat()
        val s = (60 + Random.nextInt(25)) / 100f
        val l = (42 + Random.nextInt(14)) / 100f
        val a = s * minOf(l, 1 - l)
        fun channel(n: Int): Int {
            val k = (n + h / 30f) % 12f
            val v = l - a * maxOf(minOf(k - 3f, 9f - k, 1f), -1f)
            return Math.round(v * 255f)
        }
        return 0xFF000000L or (channel(0).toLong() shl 16) or (channel(8).toLong() shl 8) or channel(4).toLong()
    }
}
