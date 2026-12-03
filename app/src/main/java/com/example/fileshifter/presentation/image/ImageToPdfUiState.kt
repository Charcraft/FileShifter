package com.example.fileshifter.presentation.image

import com.example.fileshifter.domain.model.ArchivoSeleccionado
import com.example.fileshifter.domain.model.ResultadoConversion

data class ImageToPdfUiState(
    val imagenes: List<ArchivoSeleccionado> = emptyList(),
    val unir: Boolean = true,
    val calidad: Int = 1,
    val cargando: Boolean = false,
    val resultado: ResultadoConversion? = null
)
