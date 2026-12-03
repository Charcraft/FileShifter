package com.example.fileshifter.presentation.references

import com.example.fileshifter.domain.model.Referencia

data class ReferenciasUiState(
    val consulta: String = "",
    val cargando: Boolean = false,
    val resultados: List<Referencia> = emptyList(),
    val error: String? = null,
    val sinResultados: Boolean = false,
    val desdeCache: Boolean = false,
    val aviso: String? = null
)
