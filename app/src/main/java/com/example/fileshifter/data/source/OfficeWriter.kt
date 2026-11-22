package com.example.fileshifter.data.source

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object OfficeWriter {
    fun docxDesdeTexto(texto: String, titulo: String, salida: File): File {
        salida.parentFile?.mkdirs()
        val parrafos = construirParrafos(titulo, texto)

        ZipOutputStream(salida.outputStream().buffered()).use { zip ->
            agregar(zip, "[Content_Types].xml", CONTENT_TYPES)
            agregar(zip, "_rels/.rels", RELS)
            agregar(zip, "word/_rels/document.xml.rels", DOC_RELS)
            agregar(zip, "word/styles.xml", ESTILOS)
            agregar(zip, "word/document.xml", documento(parrafos))
        }
        return salida
    }

    private fun agregar(zip: ZipOutputStream, ruta: String, contenido: String) {
        zip.putNextEntry(ZipEntry(ruta))
        zip.write(contenido.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    internal fun construirParrafos(titulo: String, texto: String): List<Pair<String, Boolean>> {
        val lista = mutableListOf<Pair<String, Boolean>>()
        val nombre = titulo.substringBeforeLast('.').trim()
        if (nombre.isNotEmpty()) lista += nombre to true
        texto.replace("\r\n", "\n").replace('\r', '\n').split("\n").forEach { linea ->
            lista += linea.replace("\u000C", "").trimEnd() to false
        }
        return lista
    }

    internal fun documento(parrafos: List<Pair<String, Boolean>>): String {
        val cuerpo = parrafos.joinToString("") { (texto, esTitulo) ->
            val estilo = if (esTitulo) "Titulo" else "Normal"
            // Los tabuladores van como <w:tab/>: dentro de <w:t> Word los ignora.
            val corridas = texto.split('\t').joinToString("<w:tab/>") { pieza ->
                if (pieza.isEmpty()) "" else """<w:t xml:space="preserve">${escapar(pieza)}</w:t>"""
            }
            """<w:p><w:pPr><w:pStyle w:val="$estilo"/></w:pPr><w:r>$corridas</w:r></w:p>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:body>$cuerpo<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr></w:body>
</w:document>"""
    }

    /**
     * Escapa el texto para XML y quita los caracteres que XML 1.0 no permite
     * (el carácter nulo, el salto de página que deja PDFTextStripper, etc.).
     * Con uno solo de ellos Word dice que el archivo está dañado.
     */
    internal fun escapar(texto: String): String = soloXmlValido(texto)
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    internal fun soloXmlValido(texto: String): String {
        val salida = StringBuilder(texto.length)
        var i = 0
        while (i < texto.length) {
            val punto = texto.codePointAt(i)
            val valido = punto == 0x9 || punto == 0xA || punto == 0xD ||
                punto in 0x20..0xD7FF || punto in 0xE000..0xFFFD || punto in 0x10000..0x10FFFF
            if (valido) salida.appendCodePoint(punto)
            i += Character.charCount(punto)
        }
        return salida.toString()
    }

    private const val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

    private const val RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private const val DOC_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val ESTILOS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:style w:type="paragraph" w:default="1" w:styleId="Normal">
<w:name w:val="Normal"/><w:rPr><w:sz w:val="22"/></w:rPr>
</w:style>
<w:style w:type="paragraph" w:styleId="Titulo">
<w:name w:val="Título"/><w:basedOn w:val="Normal"/>
<w:rPr><w:b/><w:sz w:val="32"/></w:rPr>
</w:style>
</w:styles>"""
}
