package com.example.fileshifter.domain.model

/** Archivo generado por la app, tal como lo usan las pantallas (sin depender de Room). */
data class RegistroHistorial(
    val id: Long,
    val nombre: String,
    val ruta: String,
    val operacion: String,
    val tamanoBytes: Long,
    val tipoMime: String,
    val creadoEn: Long,
    /** Copia pública en Documentos/FileShifter (content:// de MediaStore), si existe. */
    val publica: String? = null
)
