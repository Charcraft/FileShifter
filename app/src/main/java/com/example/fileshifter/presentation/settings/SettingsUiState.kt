package com.example.fileshifter.presentation.settings

import com.example.fileshifter.domain.model.AjustesFlujo

data class SettingsUiState(
    val ajustes: AjustesFlujo = AjustesFlujo(),
    /** Bytes que ocupa la carpeta interna de archivos generados. */
    val almacenamiento: Long = 0L
)
