package com.example.fileshifter.presentation.scanner

import android.graphics.Bitmap
import com.example.fileshifter.domain.model.Cuadrilatero
import com.example.fileshifter.domain.model.FiltroEscaneo

data class PaginaEscaneada(
    val id: Long,
    val rutaOriginal: String,
    val rutaProcesada: String,
    val miniatura: Bitmap,
    val filtro: FiltroEscaneo,
    val cuadrilatero: Cuadrilatero,
    val giros: Int,
    val ancho: Int,
    val alto: Int
)
