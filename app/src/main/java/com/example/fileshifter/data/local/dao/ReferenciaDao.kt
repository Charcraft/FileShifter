package com.example.fileshifter.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.fileshifter.data.local.entity.ReferenciaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReferenciaDao {
    @Query("SELECT * FROM referencia ORDER BY guardadoEn DESC")
    fun observar(): Flow<List<ReferenciaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(item: ReferenciaEntity)

    @Query(
        "SELECT * FROM referencia " +
            "WHERE titulo LIKE '%' || :consulta || '%' " +
            "OR autores LIKE '%' || :consulta || '%' " +
            "OR doi LIKE '%' || :consulta || '%' " +
            "ORDER BY guardadoEn DESC"
    )
    suspend fun buscarLocal(consulta: String): List<ReferenciaEntity>

    @Query("DELETE FROM referencia WHERE doi = :doi")
    suspend fun eliminar(doi: String)

    @Query("DELETE FROM referencia")
    suspend fun limpiar()
}
