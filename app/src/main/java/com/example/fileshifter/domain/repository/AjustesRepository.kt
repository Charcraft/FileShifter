package com.example.fileshifter.domain.repository

import com.example.fileshifter.domain.model.AjustesFlujo
import com.example.fileshifter.domain.model.DatosAlumno
import kotlinx.coroutines.flow.Flow

interface AjustesRepository {
    val ajustes: Flow<AjustesFlujo>

    /** La bienvenida se muestra solo la primera vez. */
    val bienvenidaVista: Flow<Boolean>

    /** Datos del alumno para el Modo Entrega: se guardan solo en este teléfono. */
    val datosAlumno: Flow<DatosAlumno>

    suspend fun setSugerirCorrector(valor: Boolean)
    suspend fun setSugerirEntrega(valor: Boolean)
    suspend fun setSugerirValidador(valor: Boolean)
    suspend fun setNoPreguntarMas(valor: Boolean)
    suspend fun marcarBienvenidaVista()
    suspend fun guardarDatosAlumno(datos: DatosAlumno)
    suspend fun olvidarDatosAlumno()
}
