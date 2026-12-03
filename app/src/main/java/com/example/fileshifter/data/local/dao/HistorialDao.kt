package com.example.fileshifter.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.fileshifter.data.local.entity.HistorialEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistorialDao {
    @Query("SELECT * FROM historial ORDER BY creadoEn DESC")
    fun observarTodo(): Flow<List<HistorialEntity>>

    @Query("SELECT * FROM historial ORDER BY creadoEn DESC LIMIT :cantidad")
    fun observarRecientes(cantidad: Int): Flow<List<HistorialEntity>>

    @Query("SELECT * FROM historial")
    suspend fun todos(): List<HistorialEntity>

    @Insert
    suspend fun insertar(item: HistorialEntity): Long

    @Query("DELETE FROM historial WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("UPDATE historial SET nombre = :nombre, ruta = :ruta, publica = :publica WHERE id = :id")
    suspend fun actualizarNombre(id: Long, nombre: String, ruta: String, publica: String?)

    @Query("DELETE FROM historial")
    suspend fun limpiar()
}
