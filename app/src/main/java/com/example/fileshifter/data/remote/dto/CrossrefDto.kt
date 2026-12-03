package com.example.fileshifter.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CrossrefRespuesta(
    @SerializedName("message") val mensaje: CrossrefMensaje? = null
)

data class CrossrefMensaje(
    @SerializedName("items") val elementos: List<CrossrefItem>? = null
)

data class CrossrefItem(
    @SerializedName("DOI") val doi: String? = null,
    @SerializedName("title") val titulos: List<String>? = null,
    @SerializedName("author") val autores: List<CrossrefAutor>? = null,
    @SerializedName("issued") val publicado: CrossrefFecha? = null,
    @SerializedName("container-title") val contenedor: List<String>? = null,
    @SerializedName("publisher") val editorial: String? = null,
    @SerializedName("type") val tipo: String? = null
)

data class CrossrefAutor(
    @SerializedName("given") val nombre: String? = null,
    @SerializedName("family") val apellido: String? = null
)

data class CrossrefFecha(
    @SerializedName("date-parts") val partes: List<List<Int>>? = null
)
