package com.example.fileshifter.data.remote.dto

import com.example.fileshifter.domain.model.Referencia

/** Convierte un resultado de Crossref al modelo de la app; null si no trae título. */
fun CrossrefItem.aModelo(): Referencia? {
    val titulo = titulos?.firstOrNull()?.trim().orEmpty()
    if (titulo.isEmpty()) return null

    val anio = publicado?.partes
        ?.firstOrNull()
        ?.firstOrNull()
        ?.toString()
        .orEmpty()

    val autores = this.autores.orEmpty()
        .mapNotNull { autor ->
            val apellido = autor.apellido?.trim().orEmpty()
            val nombre = autor.nombre?.trim().orEmpty()
            when {
                apellido.isEmpty() && nombre.isEmpty() -> null
                apellido.isEmpty() -> nombre
                nombre.isEmpty() -> apellido
                else -> "$apellido, ${nombre.first()}."
            }
        }
        .let { lista ->
            when {
                lista.isEmpty() -> ""
                lista.size <= 4 -> lista.joinToString(", ")
                else -> lista.take(4).joinToString(", ") + " et al."
            }
        }

    val fuente = contenedor?.firstOrNull()?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: editorial?.trim().orEmpty()

    return Referencia(
        doi = this.doi.orEmpty(),
        titulo = titulo,
        autores = autores,
        anio = anio,
        fuente = fuente,
        tipo = tipo.orEmpty()
    )
}
