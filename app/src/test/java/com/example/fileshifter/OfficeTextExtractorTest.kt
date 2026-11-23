package com.example.fileshifter

import com.example.fileshifter.data.source.OfficeTextExtractor
import com.example.fileshifter.data.source.OfficeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class OfficeTextExtractorTest {

    private fun zip(vararg partes: Pair<String, String>): ByteArray {
        val salida = ByteArrayOutputStream()
        ZipOutputStream(salida).use { z ->
            partes.forEach { (nombre, contenido) ->
                z.putNextEntry(ZipEntry(nombre))
                z.write(contenido.toByteArray(Charsets.UTF_8))
                z.closeEntry()
            }
        }
        return salida.toByteArray()
    }

    private fun extraer(bytes: ByteArray, ext: String) =
        OfficeTextExtractor.extraer(ByteArrayInputStream(bytes), ext)

    private val W = """xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main""""

    @Test
    fun `docx con tablas y tabuladores no deja XML basura`() {
        val documento = """<?xml version="1.0"?><w:document $W><w:body>
            <w:p><w:pPr><w:tabs><w:tab w:val="left" w:pos="720"/></w:tabs></w:pPr>
              <w:r><w:t>Título</w:t></w:r><w:r><w:tab/><w:t xml:space="preserve">con tab</w:t></w:r></w:p>
            <w:tbl><w:tblPr/><w:tr><w:tc><w:tcPr><w:tcW w:w="100"/></w:tcPr><w:p><w:r><w:t>A1</w:t></w:r></w:p></w:tc>
              <w:tc><w:p><w:r><w:t>B1 &amp; más</w:t></w:r></w:p></w:tc></w:tr></w:tbl>
            </w:body></w:document>"""
        val texto = extraer(zip("word/document.xml" to documento), "docx")
        assertFalse("Hay XML en el texto: $texto", texto.contains("<"))
        assertTrue(texto, texto.contains("Título\tcon tab"))
        assertTrue(texto, texto.contains("A1\tB1 & más"))
    }

    @Test
    fun `xlsx respeta celdas vacias, columnas y orden de hojas`() {
        val workbook = """<workbook xmlns:r="r"><sheets>
            <sheet name="Primera" sheetId="1" r:id="rId1"/><sheet name="Segunda" sheetId="2" r:id="rId2"/></sheets></workbook>"""
        val rels = """<Relationships>
            <Relationship Id="rId1" Target="worksheets/sheet2.xml"/>
            <Relationship Id="rId2" Target="worksheets/sheet10.xml"/></Relationships>"""
        val compartidas = """<sst><si><t>Nombre</t></si><si><r><t>Ca</t></r><r><t>lif</t></r></si></sst>"""
        val hoja = """<worksheet><sheetData>
            <row r="1"><c r="A1" s="1"/><c r="B1" t="s"><v>0</v></c><c r="D1" t="s"><v>1</v></c></row>
            <row r="2"><c r="B2" t="inlineStr"><is><t>Ana</t></is></c><c r="D2"><v>9.5</v></c></row>
            </sheetData></worksheet>"""
        val otra = """<worksheet><sheetData><row r="1"><c r="A1"><v>3</v></c></row></sheetData></worksheet>"""
        val texto = extraer(
            zip(
                "xl/workbook.xml" to workbook,
                "xl/_rels/workbook.xml.rels" to rels,
                "xl/sharedStrings.xml" to compartidas,
                "xl/worksheets/sheet2.xml" to hoja,
                "xl/worksheets/sheet10.xml" to otra
            ),
            "xlsx"
        )
        val lineas = texto.lines()
        assertEquals("--- Hoja: Primera ---", lineas[0])
        assertEquals("\tNombre\t\tCalif", lineas[1])
        assertEquals("\tAna\t\t9.5", lineas[2])
        assertTrue(texto.indexOf("Primera") < texto.indexOf("Segunda"))
    }

    @Test
    fun `xlsx convierte fechas con formato de fecha`() {
        val estilos = """<styleSheet><cellXfs count="2"><xf numFmtId="0"/><xf numFmtId="14"/></cellXfs></styleSheet>"""
        val workbook = """<workbook xmlns:r="r"><sheets><sheet name="H" sheetId="1" r:id="rId1"/></sheets></workbook>"""
        val rels = """<Relationships><Relationship Id="rId1" Target="worksheets/sheet1.xml"/></Relationships>"""
        val hoja = """<worksheet><sheetData><row r="1"><c r="A1" s="1"><v>45658</v></c><c r="B1"><v>45658</v></c></row></sheetData></worksheet>"""
        val texto = extraer(
            zip(
                "xl/workbook.xml" to workbook, "xl/_rels/workbook.xml.rels" to rels,
                "xl/styles.xml" to estilos, "xl/worksheets/sheet1.xml" to hoja
            ),
            "xlsx"
        )
        assertEquals("2025-01-01\t45658", texto)
    }

    @Test
    fun `pptx con tabla y orden de diapositivas`() {
        val presentacion = """<p:presentation xmlns:p="p" xmlns:r="r"><p:sldIdLst>
            <p:sldId id="256" r:id="rId2"/><p:sldId id="257" r:id="rId1"/></p:sldIdLst></p:presentation>"""
        val rels = """<Relationships><Relationship Id="rId1" Target="slides/slide1.xml"/>
            <Relationship Id="rId2" Target="slides/slide2.xml"/></Relationships>"""
        val s1 = """<p:sld xmlns:p="p" xmlns:a="a"><a:p><a:r><a:t>Segunda</a:t></a:r></a:p></p:sld>"""
        val s2 = """<p:sld xmlns:p="p" xmlns:a="a"><a:tbl><a:tr><a:tc><a:txBody><a:p><a:r><a:t>X</a:t></a:r></a:p></a:txBody></a:tc>
            <a:tc><a:txBody><a:p><a:r><a:t>Y</a:t></a:r></a:p></a:txBody></a:tc></a:tr></a:tbl></p:sld>"""
        val texto = extraer(
            zip(
                "ppt/presentation.xml" to presentacion, "ppt/_rels/presentation.xml.rels" to rels,
                "ppt/slides/slide1.xml" to s1, "ppt/slides/slide2.xml" to s2
            ),
            "pptx"
        )
        assertFalse(texto, texto.contains("<"))
        assertTrue(texto, texto.indexOf("X\tY") < texto.indexOf("Segunda"))
    }

    @Test
    fun `formato antiguo da un mensaje claro`() {
        val ole = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0, 0, 0, 0)
        try {
            extraer(ole, "doc")
            fail("Debió fallar")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!, e.message!!.contains(".docx"))
        }
    }

    @Test
    fun `no resuelve entidades externas`() {
        val malicioso = """<?xml version="1.0"?><!DOCTYPE x [<!ENTITY xxe SYSTEM "file:///etc/passwd">]>
            <w:document $W><w:body><w:p><w:r><w:t>&xxe;</w:t></w:r></w:p></w:body></w:document>"""
        val resultado = runCatching { extraer(zip("word/document.xml" to malicioso), "docx") }
        // O se rechaza el DTD, o la entidad queda vacía; nunca debe aparecer el archivo.
        assertFalse(resultado.getOrNull().orEmpty().contains("root:"))
    }

    @Test
    fun `entidades html con hex y nombres comunes`() {
        assertEquals("Año — 2026 ñ €", OfficeTextExtractor.htmlATexto("A&ntilde;o &mdash; 2026 &#xF1; &euro;"))
    }

    @Test
    fun `columnas de excel`() {
        assertEquals(0, OfficeTextExtractor.indiceColumna("A1"))
        assertEquals(1, OfficeTextExtractor.indiceColumna("B12"))
        assertEquals(26, OfficeTextExtractor.indiceColumna("AA3"))
    }

    @Test
    fun `docx generado no lleva caracteres invalidos y se vuelve a leer`() {
        val archivo = File.createTempFile("prueba", ".docx")
        try {
            OfficeWriter.docxDesdeTexto("Hola\u0000 mundo\u000C\nCol1\tCol2 & <b>", "Doc.pdf", archivo)
            val texto = OfficeTextExtractor.extraer(archivo.inputStream(), "docx")
            assertEquals("Doc\nHola mundo\nCol1\tCol2 & <b>", texto)
        } finally {
            archivo.delete()
        }
    }
}
