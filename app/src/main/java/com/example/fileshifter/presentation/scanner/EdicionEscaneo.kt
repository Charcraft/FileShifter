package com.example.fileshifter.presentation.scanner

import android.graphics.Bitmap
import com.example.fileshifter.domain.model.Cuadrilatero
import com.example.fileshifter.domain.model.FiltroEscaneo

data class EdicionEscaneo(
    val paginaId: Long,
    val rutaOriginal: String,
    val vista: Bitmap,
    val cuadrilatero: Cuadrilatero,
    val filtro: FiltroEscaneo,
    val giros: Int = 0,
    val previa: Bitmap? = null,
    val calculandoPrevia: Boolean = false
)
