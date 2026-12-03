package com.example.fileshifter.domain.model

data class ResultadoConversion(
    val exito: Boolean,
    val mensaje: String,
    val archivos: List<String> = emptyList()
)
