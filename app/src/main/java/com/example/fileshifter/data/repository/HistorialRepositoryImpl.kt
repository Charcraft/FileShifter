package com.example.fileshifter.data.repository

import com.example.fileshifter.data.local.dao.HistorialDao
import com.example.fileshifter.data.local.entity.HistorialEntity
import com.example.fileshifter.data.local.entity.aModelo
import com.example.fileshifter.domain.model.RegistroHistorial
import com.example.fileshifter.domain.repository.HistorialRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class HistorialRepositoryImpl(private val dao: HistorialDao) : HistorialRepository {
    override val historial: Flow<List<RegistroHistorial>> =
        dao.observarTodo().map { lista -> lista.map { it.aModelo() } }

    override suspend fun registrar(
        nombre: String,
        ruta: String,
        operacion: String,
        tamanoBytes: Long,
        tipoMime: String,
        publica: String?
    ) = withContext(Dispatchers.IO) {
        dao.insertar(
            HistorialEntity(
                nombre = nombre,
                ruta = ruta,
                operacion = operacion,
                tamanoBytes = tamanoBytes,
                tipoMime = tipoMime,
                creadoEn = System.currentTimeMillis(),
                publica = publica
            )
        )
    }

    override fun recientes(cantidad: Int): Flow<List<RegistroHistorial>> =
        dao.observarRecientes(cantidad).map { lista -> lista.map { it.aModelo() } }

    override suspend fun todos(): List<RegistroHistorial> =
        withContext(Dispatchers.IO) { dao.todos().map { it.aModelo() } }

    override suspend fun eliminar(id: Long) = withContext(Dispatchers.IO) { dao.eliminar(id) }

    override suspend fun actualizarNombre(id: Long, nombre: String, ruta: String, publica: String?) =
        withContext(Dispatchers.IO) { dao.actualizarNombre(id, nombre, ruta, publica) }

    override suspend fun limpiar() = withContext(Dispatchers.IO) { dao.limpiar() }
}
