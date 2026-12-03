package com.example.fileshifter.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.domain.model.RegistroHistorial
import com.example.fileshifter.domain.repository.DocumentoRepository
import com.example.fileshifter.domain.repository.HistorialRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    historial: HistorialRepository,
    private val documentos: DocumentoRepository
) : ViewModel() {
    val estado: StateFlow<HomeUiState> = historial.recientes(3).map { HomeUiState(recientes = it) }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    /** Quita el registro y la copia interna; la copia de Documentos se conserva. */
    fun eliminar(item: RegistroHistorial) {
        viewModelScope.launch { documentos.eliminar(item, borrarPublica = false) }
    }
}
