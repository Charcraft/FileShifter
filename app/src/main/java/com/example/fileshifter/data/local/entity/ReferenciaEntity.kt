package com.example.fileshifter.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.fileshifter.domain.model.Referencia

@Entity(tableName = "referencia")
data class ReferenciaEntity(
    @PrimaryKey val doi: String,
    val titulo: String,
    val autores: String,
    val anio: String,
    val fuente: String,
    val tipo: String,
    val guardadoEn: Long
)

fun ReferenciaEntity.aModelo(): Referencia = Referencia(
    doi = doi,
    titulo = titulo,
    autores = autores,
    anio = anio,
    fuente = fuente,
    tipo = tipo
)
