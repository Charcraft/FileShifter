package com.example.fileshifter.domain.model

enum class TipoDocumento { PDF, DOCX, XLSX, PPTX, TXT, CSV, HTML, IMAGEN, DESCONOCIDO }

fun tipoPorNombre(nombre: String): TipoDocumento = when (nombre.substringAfterLast('.', "").lowercase()) {
    "pdf" -> TipoDocumento.PDF
    "doc", "docx" -> TipoDocumento.DOCX
    "xls", "xlsx" -> TipoDocumento.XLSX
    "ppt", "pptx" -> TipoDocumento.PPTX
    "txt" -> TipoDocumento.TXT
    "csv" -> TipoDocumento.CSV
    "html", "htm" -> TipoDocumento.HTML
    "jpg", "jpeg", "png", "webp", "heic", "heif", "bmp" -> TipoDocumento.IMAGEN
    else -> TipoDocumento.DESCONOCIDO
}
