package com.example.fileshifter.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.domain.model.RegistroHistorial
import com.example.fileshifter.domain.repository.DocumentoRepository
import com.example.fileshifter.domain.repository.HistorialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    repositorio: HistorialRepository,
    private val documentos: DocumentoRepository
) : ViewModel() {

    private val _aviso = MutableStateFlow<String?>(null)

    val estado: StateFlow<HistoryUiState> = combine(repositorio.historial, _aviso) { historial, aviso ->
        HistoryUiState(historial = historial, aviso = aviso)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    /** Borra el registro y su copia interna; la de Documentos solo si se pide. */
    fun eliminar(item: RegistroHistorial, tambienPublica: Boolean) {
        viewModelScope.launch {
            documentos.eliminar(item, tambienPublica)
            _aviso.value = "Se eliminó ${item.nombre}."
        }
    }

    fun limpiar() {
        viewModelScope.launch {
            documentos.eliminarTodo()
            _aviso.value = "Historial vacío. Las copias de Documentos/FileShifter se conservaron."
        }
    }

    /** Renombra el archivo real y su registro en el historial. */
    fun renombrar(item: RegistroHistorial, nuevoNombre: String) {
        viewModelScope.launch {
            val resultado = documentos.renombrar(item, nuevoNombre)
            _aviso.value = resultado.mensaje
        }
    }

    fun descartarAviso() {
        _aviso.value = null
    }
}
