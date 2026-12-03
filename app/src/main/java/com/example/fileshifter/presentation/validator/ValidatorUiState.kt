package com.example.fileshifter.presentation.validator

import android.graphics.Bitmap
import com.example.fileshifter.domain.model.ArchivoSeleccionado
import com.example.fileshifter.domain.model.ReporteValidacion

data class ValidatorUiState(
    val archivo: ArchivoSeleccionado? = null,
    val reporte: ReporteValidacion? = null,
    val qr: Bitmap? = null,
    val analizando: Boolean = false,
    val error: String? = null
)
