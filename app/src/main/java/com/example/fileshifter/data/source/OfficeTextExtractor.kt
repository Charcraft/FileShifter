package com.example.fileshifter.data.source

import android.content.Context
import android.net.Uri
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

/**
 * Extrae el texto de DOCX, XLSX y PPTX sin dependencias externas.
 *
 * Los tres formatos son un ZIP con XML dentro. Se leen con un parser SAX real
 * (no con expresiones regulares), así que tablas, tabuladores, celdas vacías y
 * entidades se interpretan bien. Además:
 *  - se rechazan los DTD (protección XXE),
 *  - hay límites de tamaño por entrada y totales (protección contra "zip bombs"),
 *  - los formatos binarios antiguos (.doc/.xls/.ppt) dan un mensaje claro.
 */
object OfficeTextExtractor {

    /** Tamaño máximo descomprimido de una sola parte XML. */
    private const val LIMITE_ENTRADA = 64L * 1024 * 1024

    /** Tamaño máximo descomprimido sumando todas las partes leídas. */
    private const val LIMITE_TOTAL = 256L * 1024 * 1024

    fun extraer(context: Context, uri: Uri, nombre: String): String {
        val extension = nombre.substringAfterLast('.', "").lowercase()
        val entrada = context.contentResolver.openInputStream(uri)
            ?: error("No se pudo abrir $nombre")
        return entrada.use { extraer(it, extension) }
    }

    /** Versión sin Android, para poder probarla en la JVM. */
    fun extraer(entrada: InputStream, extension: String): String {
        val buffer = entrada.buffered()
        buffer.mark(8)
        val firma = ByteArray(4)
        val leidos = buffer.read(firma)
        buffer.reset()
        val esZip = leidos == 4 && firma[0] == 'P'.code.toByte() && firma[1] == 'K'.code.toByte()
        if (!esZip) {
            val antiguo = when (extension) {
                "doc" -> ".doc"
                "xls" -> ".xls"
                "ppt" -> ".ppt"
                else -> null
            }
            if (antiguo != null || leidos == 4 && firma.contentEquals(FIRMA_OLE)) {
                error(
                    "El formato antiguo de Office (${antiguo ?: ".doc/.xls/.ppt"}) no es compatible. " +
                        "Ábrelo y guárdalo como .docx, .xlsx o .pptx."
                )
            }
            error("El archivo no es un documento de Office válido.")
        }

        val partes = leerPartes(buffer) { nombre ->
            nombre == "word/document.xml" ||
                nombre == "xl/sharedStrings.xml" ||
                nombre == "xl/workbook.xml" ||
                nombre == "xl/_rels/workbook.xml.rels" ||
                nombre == "xl/styles.xml" ||
                (nombre.startsWith("xl/worksheets/") && nombre.endsWith(".xml")) ||
                nombre == "ppt/presentation.xml" ||
                nombre == "ppt/_rels/presentation.xml.rels" ||
                (nombre.startsWith("ppt/slides/slide") && nombre.endsWith(".xml"))
        }

        return when {
            "word/document.xml" in partes -> docx(partes.getValue("word/document.xml"))
            "xl/workbook.xml" in partes -> xlsx(partes)
            "ppt/presentation.xml" in partes || partes.keys.any { it.startsWith("ppt/slides/") } -> pptx(partes)
            else -> error("No se reconoció el contenido del documento.")
        }.trim()
    }

    private val FIRMA_OLE = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte())

    // ------------------------------------------------------------------ DOCX

    internal fun docx(xml: ByteArray): String {
        val salida = StringBuilder()
        var enTexto = false
        var enTabuladores = false
        parsear(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                when (qName) {
                    "w:t" -> enTexto = true
                    // <w:tabs> define las paradas de tabulación del párrafo; no es texto.
                    "w:tabs" -> enTabuladores = true
                    "w:tab" -> if (!enTabuladores) salida.append('\t')
                    "w:br", "w:cr" -> salida.append('\n')
                    "w:noBreakHyphen" -> salida.append('-')
                }
            }

            override fun endElement(uri: String?, local: String?, qName: String) {
                when (qName) {
                    "w:t" -> enTexto = false
                    "w:tabs" -> enTabuladores = false
                    "w:p" -> salida.append('\n')
                    "w:tc" -> {
                        // Dentro de una celda el párrafo termina en salto; se cambia por tabulador.
                        if (salida.endsWith("\n")) salida.setLength(salida.length - 1)
                        salida.append('\t')
                    }
                    "w:tr" -> {
                        if (salida.endsWith("\t")) salida.setLength(salida.length - 1)
                        salida.append('\n')
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (enTexto) salida.appendRange(ch, start, start + length)
            }
        })
        return salida.toString().replace(Regex("\n{3,}"), "\n\n")
    }

    // ------------------------------------------------------------------ XLSX

    private fun xlsx(partes: Map<String, ByteArray>): String {
        val compartidos = partes["xl/sharedStrings.xml"]?.let { cadenasCompartidas(it) } ?: emptyList()
        val estilosFecha = partes["xl/styles.xml"]?.let { estilosDeFecha(it) } ?: emptySet()
        val hojas = ordenHojas(partes)

        val salida = StringBuilder()
        hojas.forEach { (nombre, ruta) ->
            val xml = partes[ruta] ?: return@forEach
            val filas = filasDeHoja(xml, compartidos, estilosFecha)
            if (filas.isEmpty()) return@forEach
            if (hojas.size > 1) salida.append("--- Hoja: ").append(nombre).append(" ---\n")
            filas.forEach { fila -> salida.append(fila.joinToString("\t")).append('\n') }
            salida.append('\n')
        }
        return salida.toString()
    }

    private fun cadenasCompartidas(xml: ByteArray): List<String> {
        val lista = mutableListOf<String>()
        val actual = StringBuilder()
        var enTexto = false
        var enFonetica = false
        parsear(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                when (qName) {
                    "si" -> actual.setLength(0)
                    "rPh" -> enFonetica = true
                    "t" -> enTexto = !enFonetica
                }
            }

            override fun endElement(uri: String?, local: String?, qName: String) {
                when (qName) {
                    "si" -> lista += actual.toString()
                    "rPh" -> enFonetica = false
                    "t" -> enTexto = false
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (enTexto) actual.appendRange(ch, start, start + length)
            }
        })
        return lista
    }

    /** Devuelve los índices de cellXfs cuyo formato numérico es de fecha. */
    private fun estilosDeFecha(xml: ByteArray): Set<Int> {
        val formatosPropios = mutableMapOf<Int, String>()
        val xfs = mutableListOf<Int>()
        var enCellXfs = false
        parsear(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                when (qName) {
                    "numFmt" -> {
                        val id = atts?.getValue("numFmtId")?.toIntOrNull() ?: return
                        formatosPropios[id] = atts.getValue("formatCode").orEmpty()
                    }
                    "cellXfs" -> enCellXfs = true
                    "xf" -> if (enCellXfs) xfs += atts?.getValue("numFmtId")?.toIntOrNull() ?: 0
                }
            }

            override fun endElement(uri: String?, local: String?, qName: String) {
                if (qName == "cellXfs") enCellXfs = false
            }
        })
        return xfs.withIndex()
            .filter { (_, formato) -> esFormatoFecha(formato, formatosPropios[formato]) }
            .map { it.index }
            .toSet()
    }

    internal fun esFormatoFecha(id: Int, codigo: String?): Boolean {
        if (id in 14..22 || id in 45..47) return true
        if (codigo == null) return false
        // Quita texto entre comillas y secciones de color para no confundir "d" de un literal.
        val limpio = codigo.replace(Regex("\"[^\"]*\""), "").replace(Regex("\\[[^]]*]"), "").lowercase()
        return limpio.any { it == 'd' || it == 'y' } || (limpio.contains('m') && !limpio.contains('0') && !limpio.contains('#'))
    }

    private fun ordenHojas(partes: Map<String, ByteArray>): List<Pair<String, String>> {
        val relaciones = partes["xl/_rels/workbook.xml.rels"]?.let { relaciones(it) } ?: emptyMap()
        val hojas = mutableListOf<Pair<String, String>>()
        partes["xl/workbook.xml"]?.let { xml ->
            parsear(xml, object : DefaultHandler() {
                override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                    if (qName != "sheet" || atts == null) return
                    val nombre = atts.getValue("name").orEmpty()
                    val id = atts.getValue("r:id") ?: return
                    val destino = relaciones[id] ?: return
                    hojas += nombre to resolver("xl/", destino)
                }
            })
        }
        if (hojas.isNotEmpty()) return hojas
        // Respaldo: orden numérico real (sheet2 antes que sheet10).
        return partes.keys.filter { it.startsWith("xl/worksheets/sheet") }
            .sortedBy { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            .mapIndexed { i, ruta -> "Hoja ${i + 1}" to ruta }
    }

    private fun filasDeHoja(xml: ByteArray, compartidos: List<String>, estilosFecha: Set<Int>): List<List<String>> {
        val filas = mutableListOf<List<String>>()
        var fila = mutableMapOf<Int, String>()
        var columnaSiguiente = 0
        var columna = 0
        var tipo: String? = null
        var estilo = 0
        val valor = StringBuilder()
        var leyendo = false

        parsear(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                when (qName) {
                    "row" -> {
                        fila = mutableMapOf()
                        columnaSiguiente = 0
                    }
                    "c" -> {
                        columna = atts?.getValue("r")?.let { indiceColumna(it) } ?: columnaSiguiente
                        columnaSiguiente = columna + 1
                        tipo = atts?.getValue("t")
                        estilo = atts?.getValue("s")?.toIntOrNull() ?: 0
                        valor.setLength(0)
                    }
                    "v", "t" -> leyendo = true
                }
            }

            override fun endElement(uri: String?, local: String?, qName: String) {
                when (qName) {
                    "v", "t" -> leyendo = false
                    "c" -> {
                        val crudo = valor.toString()
                        val texto = when (tipo) {
                            "s" -> compartidos.getOrNull(crudo.trim().toIntOrNull() ?: -1).orEmpty()
                            "b" -> if (crudo.trim() == "1") "VERDADERO" else "FALSO"
                            "inlineStr", "str", "e" -> crudo
                            else -> numero(crudo, estilo in estilosFecha)
                        }
                        if (texto.isNotEmpty()) fila[columna] = texto
                    }
                    "row" -> if (fila.values.any { it.isNotBlank() }) {
                        val ultima = fila.keys.max()
                        filas += (0..ultima).map { fila[it].orEmpty() }
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (leyendo) valor.appendRange(ch, start, start + length)
            }
        })
        return filas
    }

    /** "B12" -> 1, "AA3" -> 26. */
    internal fun indiceColumna(referencia: String): Int {
        var indice = 0
        for (c in referencia) {
            if (!c.isLetter()) break
            indice = indice * 26 + (c.uppercaseChar() - 'A' + 1)
        }
        return (indice - 1).coerceAtLeast(0)
    }

    private fun numero(crudo: String, esFecha: Boolean): String {
        val texto = crudo.trim()
        val doble = texto.toDoubleOrNull() ?: return texto
        if (esFecha && doble > 0 && doble < 2958466) {
            return fechaDeSerie(doble)
        }
        // 3.0 -> "3", 0.1 + 0.2 -> "0.3" (Excel guarda 15 cifras significativas)
        if (doble == Math.floor(doble) && kotlin.math.abs(doble) < 1e15) return doble.toLong().toString()
        return java.math.BigDecimal(doble).round(java.math.MathContext(15)).stripTrailingZeros().toPlainString()
    }

    internal fun fechaDeSerie(serie: Double): String {
        // Sistema 1900 de Excel: el día 60 es el inexistente 29/02/1900.
        val dias = Math.floor(serie).toLong()
        val fecha = if (dias < 60) {
            java.time.LocalDate.of(1899, 12, 31).plusDays(dias)
        } else {
            java.time.LocalDate.of(1899, 12, 30).plusDays(dias)
        }
        val fraccion = serie - Math.floor(serie)
        if (fraccion < 1e-9) return fecha.toString()
        val segundos = Math.round(fraccion * 86400).toInt()
        return "%s %02d:%02d".format(java.util.Locale.ROOT, fecha, segundos / 3600, (segundos % 3600) / 60)
    }

    // ------------------------------------------------------------------ PPTX

    private fun pptx(partes: Map<String, ByteArray>): String {
        val salida = StringBuilder()
        ordenDiapositivas(partes).forEachIndexed { indice, ruta ->
            val xml = partes[ruta] ?: return@forEachIndexed
            salida.append("--- Diapositiva ${indice + 1} ---\n")
            salida.append(textoDiapositiva(xml).trim()).append("\n\n")
        }
        return salida.toString()
    }

    private fun ordenDiapositivas(partes: Map<String, ByteArray>): List<String> {
        val relaciones = partes["ppt/_rels/presentation.xml.rels"]?.let { relaciones(it) } ?: emptyMap()
        val orden = mutableListOf<String>()
        partes["ppt/presentation.xml"]?.let { xml ->
            parsear(xml, object : DefaultHandler() {
                override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                    if (qName != "p:sldId" || atts == null) return
                    val destino = relaciones[atts.getValue("r:id") ?: return] ?: return
                    orden += resolver("ppt/", destino)
                }
            })
        }
        if (orden.isNotEmpty()) return orden
        return partes.keys.filter { it.startsWith("ppt/slides/slide") }
            .sortedBy { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    }

    internal fun textoDiapositiva(xml: ByteArray): String {
        val salida = StringBuilder()
        var enTexto = false
        parsear(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                when (qName) {
                    "a:t" -> enTexto = true
                    "a:br" -> salida.append('\n')
                    "a:tab" -> salida.append('\t')
                }
            }

            override fun endElement(uri: String?, local: String?, qName: String) {
                when (qName) {
                    "a:t" -> enTexto = false
                    "a:p" -> if (!salida.endsWith("\n") && salida.isNotEmpty()) salida.append('\n')
                    "a:tc" -> {
                        if (salida.endsWith("\n")) salida.setLength(salida.length - 1)
                        salida.append('\t')
                    }
                    "a:tr" -> {
                        if (salida.endsWith("\t")) salida.setLength(salida.length - 1)
                        salida.append('\n')
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (enTexto) salida.appendRange(ch, start, start + length)
            }
        })
        return salida.toString()
    }

    // ------------------------------------------------------------------ HTML

    fun htmlATexto(html: String): String {
        val sinCodigo = html
            .replace(Regex("(?is)<!--.*?-->"), "")
            .replace(Regex("(?is)<(script|style|head|noscript|template)[^>]*>.*?</\\1\\s*>"), "")
        return sinCodigo
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</t[dh]\\s*>"), "\t")
            .replace(Regex("(?i)<li[^>]*>"), "\n• ")
            .replace(Regex("(?i)</(p|div|h[1-6]|li|tr|table|section|article|header|footer|blockquote|pre)\\s*>"), "\n")
            .replace(Regex("(?s)<[^>]+>"), "")
            .let { decodificarEntidades(it) }
            .replace(Regex("[ \\t\\u00A0]+\n"), "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private val ENTIDADES = mapOf(
        "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "amp" to "&", "nbsp" to " ",
        "aacute" to "á", "eacute" to "é", "iacute" to "í", "oacute" to "ó", "uacute" to "ú",
        "Aacute" to "Á", "Eacute" to "É", "Iacute" to "Í", "Oacute" to "Ó", "Uacute" to "Ú",
        "ntilde" to "ñ", "Ntilde" to "Ñ", "uuml" to "ü", "Uuml" to "Ü", "iexcl" to "¡", "iquest" to "¿",
        "laquo" to "«", "raquo" to "»", "ldquo" to "“", "rdquo" to "”", "lsquo" to "‘", "rsquo" to "’",
        "ndash" to "–", "mdash" to "—", "hellip" to "…", "euro" to "€", "copy" to "©", "reg" to "®",
        "deg" to "°", "middot" to "·", "bull" to "•", "ordm" to "º", "ordf" to "ª"
    )

    internal fun decodificarEntidades(texto: String): String =
        Regex("&(#x[0-9a-fA-F]+|#\\d+|[a-zA-Z]+);").replace(texto) { m ->
            val cuerpo = m.groupValues[1]
            when {
                cuerpo.startsWith("#x") || cuerpo.startsWith("#X") ->
                    cuerpo.drop(2).toIntOrNull(16)?.let { codigo(it) } ?: m.value
                cuerpo.startsWith("#") -> cuerpo.drop(1).toIntOrNull()?.let { codigo(it) } ?: m.value
                else -> ENTIDADES[cuerpo] ?: m.value
            }
        }

    private fun codigo(punto: Int): String =
        if (Character.isValidCodePoint(punto)) String(Character.toChars(punto)) else ""

    // ------------------------------------------------------------------ utilidades

    private fun leerPartes(entrada: InputStream, interesa: (String) -> Boolean): Map<String, ByteArray> {
        val resultado = mutableMapOf<String, ByteArray>()
        var total = 0L
        ZipInputStream(entrada).use { zip ->
            var actual = zip.nextEntry
            while (actual != null) {
                val nombre = actual.name
                if (!actual.isDirectory && interesa(nombre)) {
                    val bytes = leerConLimite(zip, LIMITE_ENTRADA)
                    total += bytes.size
                    if (total > LIMITE_TOTAL) error("El documento es demasiado grande para procesarlo.")
                    resultado[nombre] = bytes
                }
                actual = zip.nextEntry
            }
        }
        return resultado
    }

    private fun leerConLimite(entrada: InputStream, limite: Long): ByteArray {
        val salida = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val n = entrada.read(buffer)
            if (n < 0) break
            total += n
            if (total > limite) error("Una parte del documento supera el tamaño permitido.")
            salida.write(buffer, 0, n)
        }
        return salida.toByteArray()
    }

    private fun relaciones(xml: ByteArray): Map<String, String> {
        val mapa = mutableMapOf<String, String>()
        parsear(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, local: String?, qName: String, atts: Attributes?) {
                if (qName != "Relationship" || atts == null) return
                val id = atts.getValue("Id") ?: return
                val destino = atts.getValue("Target") ?: return
                mapa[id] = destino
            }
        })
        return mapa
    }

    /** Resuelve "worksheets/sheet1.xml" o "/xl/worksheets/sheet1.xml" contra la carpeta base. */
    private fun resolver(base: String, destino: String): String =
        if (destino.startsWith("/")) destino.removePrefix("/") else base + destino.removePrefix("./")

    private fun parsear(xml: ByteArray, manejador: DefaultHandler) {
        val fabrica = SAXParserFactory.newInstance().apply {
            isNamespaceAware = false
            isValidating = false
            // En Android algunas de estas opciones no existen; se aplican donde se puedan.
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val lector = fabrica.newSAXParser().xmlReader
        lector.contentHandler = manejador
        lector.errorHandler = manejador
        // Nunca se resuelven entidades externas: se sustituyen por texto vacío.
        lector.setEntityResolver { _, _ -> InputSource(StringReader("")) }
        lector.parse(InputSource(ByteArrayInputStream(xml)))
    }
}
