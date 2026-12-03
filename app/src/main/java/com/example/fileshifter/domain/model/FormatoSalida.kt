package com.example.fileshifter.domain.model

enum class FormatoSalida(val etiqueta: String, val extension: String) {
    PDF("PDF", "pdf"),
    TXT("TXT", "txt"),
    DOCX("DOCX", "docx")
}

fun salidasCompatibles(tipo: TipoDocumento): List<FormatoSalida> = when (tipo) {
    TipoDocumento.PDF -> listOf(FormatoSalida.TXT, FormatoSalida.DOCX)
    TipoDocumento.IMAGEN -> listOf(FormatoSalida.PDF)
    TipoDocumento.DOCX, TipoDocumento.XLSX, TipoDocumento.PPTX,
    TipoDocumento.TXT, TipoDocumento.CSV, TipoDocumento.HTML ->
        listOf(FormatoSalida.PDF, FormatoSalida.TXT, FormatoSalida.DOCX)
    TipoDocumento.DESCONOCIDO -> emptyList()
}
