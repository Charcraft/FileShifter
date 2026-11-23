package com.example.fileshifter.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.data.local.HistorialEntity
import com.example.fileshifter.data.repository.DocumentoRepository
import com.example.fileshifter.data.repository.HistorialRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    historial: HistorialRepository,
    private val documentos: DocumentoRepository
) : ViewModel() {
    /** Solo los 3 más recientes: el inicio no carga todo el historial. */
    val recientes: StateFlow<List<HistorialEntity>> = historial.recientes(3).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Quita el registro y la copia interna; la copia de Documentos se conserva. */
    fun eliminar(item: HistorialEntity) {
        viewModelScope.launch { documentos.eliminar(item, borrarPublica = false) }
    }
}
