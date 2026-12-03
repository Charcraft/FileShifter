package com.example.fileshifter.presentation.convert

import com.example.fileshifter.domain.model.ArchivoSeleccionado
import com.example.fileshifter.domain.model.FormatoSalida
import com.example.fileshifter.domain.model.ResultadoConversion

data class ConvertUiState(
    val archivos: List<ArchivoSeleccionado> = emptyList(),
    val salidasDisponibles: List<FormatoSalida> = emptyList(),
    val objetivo: FormatoSalida? = null,
    val cargando: Boolean = false,
    val resultado: ResultadoConversion? = null
)
