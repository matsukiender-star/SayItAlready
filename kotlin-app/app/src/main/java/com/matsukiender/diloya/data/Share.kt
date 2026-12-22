package com.matsukiender.diloya.data

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.random.Random

/**
 * Compresión de mazos de js/services/compress.js. La usa el código de mazo
 * (DeckCode) del QR, el archivo .diloya y «Copiar código».
 */
object Share {
    class TooBig : Exception()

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

    /** Al revés; [limit] corta los códigos que se inflan de más (bytes). */
    fun decompress(b64: String, limit: Int = Int.MAX_VALUE): String {
        val bytes = Base64.decode(b64, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        val inflater = Inflater(true)
        inflater.setInput(bytes)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished()) {
            val n = inflater.inflate(buf)
            if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            out.write(buf, 0, n)
            if (out.size() > limit) { inflater.end(); throw TooBig() }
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
