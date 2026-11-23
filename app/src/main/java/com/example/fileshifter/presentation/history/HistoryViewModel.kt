package com.example.fileshifter.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.data.local.HistorialEntity
import com.example.fileshifter.data.repository.DocumentoRepository
import com.example.fileshifter.data.repository.HistorialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    repositorio: HistorialRepository,
    private val documentos: DocumentoRepository
) : ViewModel() {

    val historial: StateFlow<List<HistorialEntity>> = repositorio.historial.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Mensaje de la última acción (renombrar, eliminar), para mostrarlo en la pantalla. */
    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    /** Borra el registro y su copia interna; la de Documentos solo si se pide. */
    fun eliminar(item: HistorialEntity, tambienPublica: Boolean) {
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
    fun renombrar(item: HistorialEntity, nuevoNombre: String) {
        viewModelScope.launch {
            val resultado = documentos.renombrar(item, nuevoNombre)
            _aviso.value = resultado.mensaje
        }
    }

    fun descartarAviso() {
        _aviso.value = null
    }
}
