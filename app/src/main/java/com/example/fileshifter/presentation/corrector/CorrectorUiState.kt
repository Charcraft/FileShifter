package com.example.fileshifter.presentation.corrector

import com.example.fileshifter.domain.model.Sugerencia

data class CorrectorUiState(
    val texto: String = "",
    val sugerencias: List<Sugerencia> = emptyList(),
    val revisado: Boolean = false,
    val revisando: Boolean = false
)
