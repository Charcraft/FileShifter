package com.example.fileshifter.presentation.qr

data class QrUiState(
    val texto: String = "",
    val esQr: Boolean = true,
    val generando: Boolean = false,
    val rutaGenerada: String? = null,
    val escaneado: String? = null,
    val leyendoGaleria: Boolean = false,
    val error: String? = null
)
