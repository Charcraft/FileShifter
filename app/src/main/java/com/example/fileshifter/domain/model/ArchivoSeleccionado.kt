package com.example.fileshifter.domain.model

data class ArchivoSeleccionado(
    val uri: String,
    val nombre: String,
    val tamanoBytes: Long,
    val tipo: TipoDocumento
)
