package com.example.fileshifter.domain.model

enum class TipoEdicion(val etiqueta: String, val descripcion: String) {
    UNIR("Unir", "Combina varios PDF en uno solo"),
    DIVIDIR("Dividir", "Genera un PDF por cada página"),
    COMPRIMIR("Comprimir", "Reduce el peso del archivo"),
    ROTAR("Rotar", "Gira las páginas 90, 180 o 270 grados"),
    ELIMINAR("Eliminar", "Quita las páginas que indiques"),
    REORDENAR("Reordenar", "Cambia el orden de las páginas"),
    MARCA_AGUA("Marca de agua", "Escribe un texto sobre cada página")
}
