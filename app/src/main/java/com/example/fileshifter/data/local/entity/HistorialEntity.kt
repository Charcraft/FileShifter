package com.example.fileshifter.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.fileshifter.domain.model.RegistroHistorial

@Entity(tableName = "historial")
data class HistorialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val ruta: String,
    val operacion: String,
    val tamanoBytes: Long,
    val tipoMime: String,
    val creadoEn: Long,
    /**
     * Copia publica en Documentos/FileShifter (content:// de MediaStore).
     * Es la que sobrevive a la desinstalacion de la app y la que abre el visor.
     */
    val publica: String? = null
)

fun HistorialEntity.aModelo(): RegistroHistorial = RegistroHistorial(
    id = id,
    nombre = nombre,
    ruta = ruta,
    operacion = operacion,
    tamanoBytes = tamanoBytes,
    tipoMime = tipoMime,
    creadoEn = creadoEn,
    publica = publica
)
