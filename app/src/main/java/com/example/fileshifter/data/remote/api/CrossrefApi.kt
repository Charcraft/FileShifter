package com.example.fileshifter.data.remote.api

import com.example.fileshifter.data.remote.dto.CrossrefRespuesta
import retrofit2.http.GET
import retrofit2.http.Query

interface CrossrefApi {
    @GET("works")
    suspend fun buscar(
        @Query("query.bibliographic") consulta: String,
        @Query("rows") filas: Int,
        @Query("select") campos: String
    ): CrossrefRespuesta
}
