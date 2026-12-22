package com.matsukiender.diloya.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.matsukiender.diloya.data.DeckText
import com.matsukiender.diloya.i18n.t
import java.io.File

/**
 * El archivo .diloya (plan 3.1, punto 3): un texto con el enlace del mazo.
 * Se manda con el menú Compartir de Android y se abre tocándolo o con
 * «Abrir archivo», que usa el selector del sistema sin pedir permisos.
 */
object ShareFiles {
    const val EXTENSION = "diloya"
    private const val MAX_BYTES = 512 * 1024

    /** Abre el menú Compartir con el archivo del mazo. */
    fun sendFile(context: Context, deckName: String, link: String) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "${DeckText.slugify(deckName).ifEmpty { "mazo" }}.$EXTENSION")
        file.writeText(link + "\n")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, t("Mandar el mazo «$deckName»", "Send the deck “$deckName”"))
        if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /** Lee un archivo que llegó (o que eligieron), con tope de tamaño. Null si no se pudo. */
    fun read(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readNBytesCompat(MAX_BYTES + 1)
            if (bytes.size > MAX_BYTES) null else String(bytes, Charsets.UTF_8)
        }
    }.getOrNull()

    private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (out.size() < max) {
            val n = read(buf, 0, minOf(buf.size, max - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }
}
