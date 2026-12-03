package com.example.fileshifter.domain.repository

import com.example.fileshifter.domain.model.RegistroHistorial
import kotlinx.coroutines.flow.Flow

interface HistorialRepository {
    val historial: Flow<List<RegistroHistorial>>

    fun recientes(cantidad: Int): Flow<List<RegistroHistorial>>

    suspend fun registrar(
        nombre: String,
        ruta: String,
        operacion: String,
        tamanoBytes: Long,
        tipoMime: String,
        publica: String? = null
    ): Long

    suspend fun todos(): List<RegistroHistorial>

    suspend fun eliminar(id: Long)

    suspend fun actualizarNombre(id: Long, nombre: String, ruta: String, publica: String?)

    suspend fun limpiar()
}
