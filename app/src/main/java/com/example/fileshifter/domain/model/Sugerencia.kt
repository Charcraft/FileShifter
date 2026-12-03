package com.example.fileshifter.domain.model

data class Sugerencia(
    val inicio: Int,
    val fin: Int,
    val original: String,
    val correccion: String,
    val motivo: String
)
