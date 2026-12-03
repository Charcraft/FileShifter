package com.example.fileshifter.presentation.scanner

import com.example.fileshifter.domain.model.Cuadrilatero
import com.example.fileshifter.domain.model.ResultadoConversion

data class ScannerUiState(
    val paginas: List<PaginaEscaneada> = emptyList(),
    val edicion: EdicionEscaneo? = null,
    val revisando: Boolean = false,
    val procesando: Boolean = false,
    val generando: Boolean = false,
    val extrayendoTexto: Boolean = false,
    val texto: String = "",
    val resultado: ResultadoConversion? = null,
    val cuadroVivo: Cuadrilatero? = null,
    val error: String? = null
) {
    val capturando: Boolean get() = edicion == null && !revisando
}
