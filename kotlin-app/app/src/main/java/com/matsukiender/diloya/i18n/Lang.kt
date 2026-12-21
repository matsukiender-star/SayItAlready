package com.matsukiender.diloya.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Idioma de la interfaz: español (por defecto) o inglés.
 *
 * Es estado de Compose, así que al cambiarlo en Ajustes todo el texto se
 * vuelve a dibujar en el momento, sin reiniciar la actividad ni parpadear.
 * Los mazos incluidos siguen en español: solo cambia la interfaz.
 */
object Lang {
    const val ES = "es"
    const val EN = "en"

    var code by mutableStateOf(ES)

    val english: Boolean get() = code == EN

    fun of(id: String?): String = if (id == EN) EN else ES
}

/** El texto en el idioma elegido: `t("Ajustes", "Settings")`. */
fun t(es: String, en: String): String = if (Lang.english) en else es

/** «1 palabra» / «12 palabras», en el idioma elegido. */
fun wordsCount(n: Int): String = if (Lang.english) {
    if (n == 1) "1 word" else "$n words"
} else {
    if (n == 1) "1 palabra" else "$n palabras"
}
