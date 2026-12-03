package com.example.fileshifter.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.domain.repository.AjustesRepository
import com.example.fileshifter.domain.repository.HistorialRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val repositorio: AjustesRepository,
    private val historial: HistorialRepository,
    private val carpeta: File
) : ViewModel() {
    private val _almacenamiento = MutableStateFlow(0L)

    val estado: StateFlow<SettingsUiState> = combine(repositorio.ajustes, _almacenamiento) { ajustes, almacenamiento ->
        SettingsUiState(ajustes = ajustes, almacenamiento = almacenamiento)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        recalcular()
    }

    fun setSugerirCorrector(valor: Boolean) {
        viewModelScope.launch { repositorio.setSugerirCorrector(valor) }
    }

    fun setSugerirEntrega(valor: Boolean) {
        viewModelScope.launch { repositorio.setSugerirEntrega(valor) }
    }

    fun setSugerirValidador(valor: Boolean) {
        viewModelScope.launch { repositorio.setSugerirValidador(valor) }
    }

    fun setNoPreguntarMas(valor: Boolean) {
        viewModelScope.launch { repositorio.setNoPreguntarMas(valor) }
    }

    fun recalcular() {
        viewModelScope.launch {
            _almacenamiento.value = withContext(Dispatchers.IO) {
                carpeta.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
        }
    }

    fun liberarEspacio() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                carpeta.listFiles()?.forEach { it.deleteRecursively() }
                historial.limpiar()
            }
            recalcular()
        }
    }
}
