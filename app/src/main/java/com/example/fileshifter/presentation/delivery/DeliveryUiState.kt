package com.example.fileshifter.presentation.delivery

import com.example.fileshifter.domain.model.DatosEntrega
import com.example.fileshifter.domain.model.PlantillaEntrega
import com.example.fileshifter.domain.model.ResultadoConversion

data class DeliveryUiState(
    val plantilla: PlantillaEntrega = PlantillaEntrega.ESCOLAR,
    val datos: DatosEntrega = DatosEntrega(),
    val cargando: Boolean = false,
    val resultado: ResultadoConversion? = null,
    /** Los datos del alumno vienen de la entrega anterior. */
    val datosRecordados: Boolean = false
) {
    val formularioValido: Boolean
        get() = datos.nombre.isNotBlank() && datos.titulo.isNotBlank()
}
