package com.matsukiender.diloya.i18n

import androidx.compose.runtime.mutableStateOf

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

    private var state = mutableStateOf(ES)

    /** Cambiarlo con la app abierta (Ajustes) redibuja el texto al momento. */
    var code: String
        get() = state.value
        set(value) { state.value = value }

    /**
     * Idioma guardado, antes de dibujar nada (al abrir la app y en las capturas):
     * crea el estado con ese valor en vez de escribirlo, así no queda ningún
     * cambio pendiente que avisar.
     */
    fun start(id: String?) { state = mutableStateOf(of(id)) }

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
