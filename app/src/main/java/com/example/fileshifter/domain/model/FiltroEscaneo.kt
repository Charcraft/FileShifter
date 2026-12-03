package com.example.fileshifter.domain.model

/** Estilos de escaneo disponibles en el editor. */
enum class FiltroEscaneo(val etiqueta: String, val descripcion: String) {
    ORIGINAL("Original", "Solo recorta y endereza"),
    MEJORADO("Mejorado", "Blanquea el papel y resalta el texto"),
    GRIS("Grises", "Escala de grises con papel limpio"),
    BLANCO_NEGRO("B/N", "Texto negro, fondo blanco");

    companion object {
        fun desdeNombre(nombre: String?): FiltroEscaneo =
            entries.firstOrNull { it.name == nombre } ?: MEJORADO
    }
}
