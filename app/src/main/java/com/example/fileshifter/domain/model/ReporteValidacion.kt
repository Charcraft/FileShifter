package com.example.fileshifter.domain.model

data class ReporteValidacion(
    val nombre: String,
    val tamanoBytes: Long,
    val paginas: Int,
    val ancho: Float,
    val alto: Float,
    val hash: String,
    val chequeos: List<Chequeo>,
    val semaforo: Semaforo
) {
    val tamanoLegible: String get() = formatearTamano(tamanoBytes)
}
