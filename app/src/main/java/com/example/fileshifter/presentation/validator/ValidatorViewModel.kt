package com.example.fileshifter.presentation.validator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.data.source.GeneradorCodigos
import com.example.fileshifter.domain.repository.DocumentoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ValidatorViewModel(private val repositorio: DocumentoRepository) : ViewModel() {
    private val _estado = MutableStateFlow(ValidatorUiState())
    val estado: StateFlow<ValidatorUiState> = _estado.asStateFlow()

    fun onPdfSeleccionado(uri: String) {
        viewModelScope.launch {
            _estado.update { it.copy(analizando = true, error = null, reporte = null, qr = null) }
            runCatching {
                val archivo = repositorio.describir(listOf(uri)).firstOrNull()
                    ?: error("No se pudo leer el archivo")
                val reporte = repositorio.validar(archivo)
                val qr = GeneradorCodigos.qr("FileShifter|${reporte.hash}", 480)
                Triple(archivo, reporte, qr)
            }.onSuccess { (archivo, reporte, qr) ->
                _estado.update {
                    it.copy(archivo = archivo, reporte = reporte, qr = qr, analizando = false)
                }
            }.onFailure { error ->
                _estado.update { it.copy(analizando = false, error = error.message) }
            }
        }
    }
}
