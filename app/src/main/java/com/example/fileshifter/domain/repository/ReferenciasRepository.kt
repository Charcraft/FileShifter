package com.example.fileshifter.domain.repository

import com.example.fileshifter.domain.model.Referencia
import kotlinx.coroutines.flow.Flow

interface ReferenciasRepository {
    val guardadas: Flow<List<Referencia>>

    suspend fun buscar(consulta: String): Result<List<Referencia>>

    suspend fun buscarGuardadas(consulta: String): List<Referencia>

    suspend fun guardar(referencia: Referencia)

    suspend fun eliminar(doi: String)

    suspend fun limpiar()
}
