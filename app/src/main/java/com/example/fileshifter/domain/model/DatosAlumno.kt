package com.example.fileshifter.domain.model

/** Lo que se repite en cada portada; el título y la materia cambian cada vez. */
data class DatosAlumno(
    val nombre: String = "",
    val matricula: String = "",
    val institucion: String = "",
    val carrera: String = "",
    val docente: String = ""
) {
    val vacio: Boolean get() = listOf(nombre, matricula, institucion, carrera, docente).all { it.isBlank() }
}
