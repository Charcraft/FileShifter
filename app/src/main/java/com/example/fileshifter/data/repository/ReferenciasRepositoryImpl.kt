package com.example.fileshifter.data.repository

import com.example.fileshifter.data.local.dao.ReferenciaDao
import com.example.fileshifter.data.local.entity.ReferenciaEntity
import com.example.fileshifter.data.local.entity.aModelo
import com.example.fileshifter.data.remote.api.ClienteReferencias
import com.example.fileshifter.data.remote.dto.aModelo
import com.example.fileshifter.domain.model.Referencia
import com.example.fileshifter.domain.repository.ReferenciasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ReferenciasRepositoryImpl(
    private val dao: ReferenciaDao
) : ReferenciasRepository {
    override val guardadas: Flow<List<Referencia>> =
        dao.observar().map { lista -> lista.map { it.aModelo() } }

    override suspend fun buscar(consulta: String): Result<List<Referencia>> =
        withContext(Dispatchers.IO) {
            var ultimoError: Throwable? = null

            repeat(2) { intento ->
                try {
                    val respuesta = ClienteReferencias.api.buscar(
                        consulta = consulta.trim(),
                        filas = 12,
                        campos = ClienteReferencias.CAMPOS
                    )
                    val elementos = respuesta.mensaje?.elementos.orEmpty()
                    val referencias = elementos.mapNotNull { it.aModelo() }
                    return@withContext Result.success(referencias)
                } catch (e: Exception) {
                    ultimoError = e
                    if (intento == 0) delay(600)
                }
            }

            Result.failure(ultimoError ?: IllegalStateException("Sin respuesta del catálogo"))
        }

    override suspend fun buscarGuardadas(consulta: String): List<Referencia> =
        withContext(Dispatchers.IO) {
            dao.buscarLocal(consulta.trim()).map { it.aModelo() }
        }

    override suspend fun guardar(referencia: Referencia) = withContext(Dispatchers.IO) {
        dao.guardar(
            ReferenciaEntity(
                doi = referencia.doi.ifBlank { referencia.titulo.hashCode().toString() },
                titulo = referencia.titulo,
                autores = referencia.autores,
                anio = referencia.anio,
                fuente = referencia.fuente,
                tipo = referencia.tipo,
                guardadoEn = System.currentTimeMillis()
            )
        )
    }

    override suspend fun eliminar(doi: String) = withContext(Dispatchers.IO) {
        dao.eliminar(doi)
    }

    override suspend fun limpiar() = withContext(Dispatchers.IO) {
        dao.limpiar()
    }
}
