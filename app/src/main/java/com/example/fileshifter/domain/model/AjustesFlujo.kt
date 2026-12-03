package com.example.fileshifter.domain.model

data class AjustesFlujo(
    val sugerirCorrector: Boolean = true,
    val sugerirEntrega: Boolean = true,
    val sugerirValidador: Boolean = true,
    val noPreguntarMas: Boolean = false
)
