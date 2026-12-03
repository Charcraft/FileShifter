package com.example.fileshifter.presentation.home

import com.example.fileshifter.domain.model.RegistroHistorial

data class HomeUiState(
    /** Solo los 3 más recientes: el inicio no carga todo el historial. */
    val recientes: List<RegistroHistorial> = emptyList()
)
