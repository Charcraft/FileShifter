package com.example.fileshifter.presentation.history

import com.example.fileshifter.domain.model.RegistroHistorial

data class HistoryUiState(
    val historial: List<RegistroHistorial> = emptyList(),
    /** Mensaje de la última acción (renombrar, eliminar), para mostrarlo en la pantalla. */
    val aviso: String? = null
)
