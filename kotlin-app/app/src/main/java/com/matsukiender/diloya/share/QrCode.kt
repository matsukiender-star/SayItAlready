package com.matsukiender.diloya.share

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.NotFoundException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Generar y leer el QR de un mazo con ZXing, que ya va dentro del APK:
 * nada se descarga después y funciona en modo avión (plan, sección 2).
 */
object QrCode {
    /** El QR como imagen: un pixel por módulo, se escala al dibujarlo sin suavizar. */
    fun bitmap(text: String): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
        val px = IntArray(m.width * m.height) { i ->
            if (m.get(i % m.width, i / m.width)) Color.rgb(12, 10, 29) else Color.WHITE
        }
        return Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
    }

    private val reader = QRCodeReader()
    private val decodeHints = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.TRY_HARDER to true,
    )

    /** Busca un QR en una imagen en grises; null si no hay ninguno. */
    fun read(source: LuminanceSource): String? {
        fun attempt(s: LuminanceSource): String? = try {
            reader.decode(BinaryBitmap(HybridBinarizer(s)), decodeHints).text
        } catch (e: NotFoundException) {
            null
        } catch (e: Exception) {
            null
        } finally {
            reader.reset()
        }
        // Un QR en una pantalla a veces sale invertido (claro sobre oscuro).
        return attempt(source) ?: attempt(source.invert())
    }
}
