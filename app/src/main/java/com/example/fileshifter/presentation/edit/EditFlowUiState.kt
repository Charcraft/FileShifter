package com.example.fileshifter.presentation.edit

import com.example.fileshifter.domain.model.ArchivoSeleccionado
import com.example.fileshifter.domain.model.OpcionesEdicion
import com.example.fileshifter.domain.model.ResultadoConversion
import com.example.fileshifter.domain.model.TipoEdicion

data class EditFlowUiState(
    val archivos: List<ArchivoSeleccionado> = emptyList(),
    val tipo: TipoEdicion? = null,
    val opciones: OpcionesEdicion = OpcionesEdicion(),
    val cargando: Boolean = false,
    val resultado: ResultadoConversion? = null
)
