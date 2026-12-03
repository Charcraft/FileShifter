package com.example.fileshifter.domain.model

data class DatosEntrega(
    val institucion: String = "",
    val carrera: String = "",
    val materia: String = "",
    val titulo: String = "",
    val nombre: String = "",
    val matricula: String = "",
    val docente: String = "",
    val fecha: String = "",
    val textoExtra: String = "",
    val indice: String = "",
    val logoUri: String? = null,
    val posicionLogo: PosicionLogo = PosicionLogo.NINGUNA
)
