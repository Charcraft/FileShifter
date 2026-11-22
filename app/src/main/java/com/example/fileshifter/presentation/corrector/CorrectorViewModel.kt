package com.example.fileshifter.presentation.corrector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.domain.CorrectorOrtografico
import com.example.fileshifter.domain.Sugerencia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CorrectorUiState(
    val texto: String = "",
    val sugerencias: List<Sugerencia> = emptyList(),
    val revisado: Boolean = false,
    val revisando: Boolean = false
)

/** La revisión corre fuera del hilo principal: un DOCX largo no congela la pantalla. */
class CorrectorViewModel : ViewModel() {
    private val _estado = MutableStateFlow(CorrectorUiState())
    val estado: StateFlow<CorrectorUiState> = _estado.asStateFlow()
    private var trabajo: Job? = null

    fun onTextoCambia(texto: String) {
        trabajo?.cancel()
        _estado.update { it.copy(texto = texto, revisado = false, revisando = false, sugerencias = emptyList()) }
    }

    fun onTextoInicial(texto: String) = onTextoCambia(texto)

    fun revisar() = revisarTexto(_estado.value.texto)

    fun aplicarUna(sugerencia: Sugerencia) {
        revisarTexto(CorrectorOrtografico.aplicar(_estado.value.texto, listOf(sugerencia)))
    }

    fun aplicarTodas() {
        val actual = _estado.value
        revisarTexto(CorrectorOrtografico.aplicar(actual.texto, actual.sugerencias))
    }

    fun omitir() {
        trabajo?.cancel()
        _estado.update { it.copy(sugerencias = emptyList(), revisado = false, revisando = false) }
    }

    private fun revisarTexto(texto: String) {
        trabajo?.cancel()
        _estado.update { it.copy(texto = texto, revisando = true) }
        trabajo = viewModelScope.launch {
            val sugerencias = withContext(Dispatchers.Default) { CorrectorOrtografico.revisar(texto) }
            _estado.update {
                if (it.texto != texto) it
                else it.copy(sugerencias = sugerencias, revisado = true, revisando = false)
            }
        }
    }
}
