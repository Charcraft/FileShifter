package com.example.fileshifter.data.source

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix as MatrizAndroid
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.fileshifter.domain.model.DatosEntrega
import com.example.fileshifter.domain.model.InfoPdf
import com.example.fileshifter.domain.model.OpcionesEdicion
import com.example.fileshifter.domain.model.PlantillaEntrega
import com.example.fileshifter.domain.model.TipoEdicion
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.io.IOException
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Error con un mensaje pensado para mostrarse tal cual al usuario. */
class ErrorPdf(mensaje: String) : IOException(mensaje)

object PdfEngine {
    private const val MARGEN = 56f
    private const val TAMANO_FUENTE = 11f
    private const val TAMANO_TITULO = 16f
    private const val INTERLINEADO = 15.5f

    /** Memoria máxima en RAM para un PDF abierto; el resto va a archivo temporal. */
    private val MEMORIA_PDF: MemoryUsageSetting
        get() = MemoryUsageSetting.setupMixed(48L * 1024 * 1024)

    /** Fuente Unicode (Liberation Sans) que ya trae PDFBox-Android dentro de sus assets. */
    private const val RUTA_FUENTE = "com/tom_roush/pdfbox/resources/ttf/LiberationSans-Regular.ttf"

    // ================================================================== imágenes

    fun imagenesAPdf(
        context: Context,
        uris: List<Uri>,
        unir: Boolean,
        carpeta: File,
        base: String,
        calidad: Int = 1
    ): List<File> {
        carpeta.mkdirs()
        val generados = mutableListOf<File>()
        if (unir) {
            PDDocument(MEMORIA_PDF).use { doc ->
                uris.forEach { uri ->
                    val bitmap = decodificar(context, uri) ?: return@forEach
                    try {
                        agregarPaginaConImagen(doc, bitmap, calidad, esPng(context, uri))
                    } finally {
                        bitmap.recycle()
                    }
                }
                if (doc.numberOfPages > 0) {
                    val salida = Archivos.libre(File(carpeta, "${base}_unido.pdf"))
                    doc.save(salida)
                    generados += salida
                }
            }
        } else {
            uris.forEachIndexed { indice, uri ->
                val bitmap = decodificar(context, uri) ?: return@forEachIndexed
                try {
                    PDDocument().use { doc ->
                        agregarPaginaConImagen(doc, bitmap, calidad, esPng(context, uri))
                        val nombre = if (uris.size == 1) "$base.pdf" else "${base}_${indice + 1}.pdf"
                        val salida = Archivos.libre(File(carpeta, nombre))
                        doc.save(salida)
                        generados += salida
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }
        return generados
    }

    private fun esPng(context: Context, uri: Uri): Boolean {
        val tipo = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        return tipo == "image/png" || uri.toString().lowercase().endsWith(".png")
    }

    /**
     * Arma un PDF con páginas ya escaneadas (recortadas, enderezadas y filtradas).
     * Cada imagen ocupa la página completa, como en una app de escaneo.
     */
    fun paginasEscaneadasAPdf(rutas: List<String>, salida: File): File {
        PDDocument(MEMORIA_PDF).use { doc ->
            rutas.forEach { ruta ->
                val original = decodificarArchivo(File(ruta)) ?: return@forEach
                val plano = aplanar(original)
                if (plano !== original) original.recycle()
                try {
                    val pagina = paginaPara(plano)
                    doc.addPage(pagina)
                    val imagen = JPEGFactory.createFromImage(doc, plano, 0.9f)
                    dibujarCentrada(doc, pagina, imagen, 1f)
                } finally {
                    plano.recycle()
                }
            }
            if (doc.numberOfPages == 0) throw ErrorPdf("No se pudo leer ninguna página escaneada.")
            doc.documentInformation.title = "Escaneo FileShifter"
            doc.save(salida)
        }
        return salida
    }

    private fun paginaPara(bitmap: Bitmap): PDPage =
        if (bitmap.width > bitmap.height) {
            PDPage(PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width))
        } else {
            PDPage(PDRectangle.A4)
        }

    private fun dibujarCentrada(doc: PDDocument, pagina: PDPage, imagen: PDImageXObject, ocupar: Float) {
        val anchoPagina = pagina.mediaBox.width
        val altoPagina = pagina.mediaBox.height
        val escala = minOf(anchoPagina / imagen.width, altoPagina / imagen.height) * ocupar
        val ancho = imagen.width * escala
        val alto = imagen.height * escala
        PDPageContentStream(doc, pagina).use { contenido ->
            contenido.drawImage(imagen, (anchoPagina - ancho) / 2f, (altoPagina - alto) / 2f, ancho, alto)
        }
    }

    private fun decodificarArchivo(archivo: File): Bitmap? {
        if (!archivo.exists()) return null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.absolutePath, limites)
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null
        var muestra = 1
        val mayor = maxOf(limites.outWidth, limites.outHeight)
        while (mayor / (muestra * 2) > 3400) muestra *= 2
        val opciones = BitmapFactory.Options().apply {
            inSampleSize = muestra
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(archivo.absolutePath, opciones)
    }

    /**
     * Calidad: 0 = baja (JPEG 60 %), 1 = media (JPEG 82 %), 2 = alta (JPEG 92 %;
     * sin pérdida si el origen es PNG, como capturas de pantalla).
     */
    private fun agregarPaginaConImagen(doc: PDDocument, bitmap: Bitmap, calidad: Int, esPng: Boolean) {
        val pagina = paginaPara(bitmap)
        doc.addPage(pagina)
        val imagen = if (calidad >= 2 && esPng) {
            LosslessFactory.createFromImage(doc, bitmap)
        } else {
            val plano = aplanar(bitmap)
            try {
                val factor = when (calidad) {
                    0 -> 0.6f
                    1 -> 0.82f
                    else -> 0.92f
                }
                JPEGFactory.createFromImage(doc, plano, factor)
            } finally {
                if (plano !== bitmap) plano.recycle()
            }
        }
        dibujarCentrada(doc, pagina, imagen, 0.94f)
    }

    /** Pone la imagen sobre blanco (JPEG no tiene transparencia). */
    private fun aplanar(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap
        val salida = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val lienzo = android.graphics.Canvas(salida)
        lienzo.drawColor(android.graphics.Color.WHITE)
        lienzo.drawBitmap(bitmap, 0f, 0f, null)
        return salida
    }

    /** Decodifica reducida a 2400 px y respeta la orientación EXIF de la foto. */
    private fun decodificar(context: Context, uri: Uri): Bitmap? {
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
        if (opciones.outWidth <= 0 || opciones.outHeight <= 0) return null

        var muestra = 1
        val ladoMayor = maxOf(opciones.outWidth, opciones.outHeight)
        while (ladoMayor / muestra > 2400) muestra *= 2

        val opcionesFinales = BitmapFactory.Options().apply {
            inSampleSize = muestra
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opcionesFinales)
        } ?: return null
        val orientacion = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return aplicarOrientacion(bitmap, orientacion)
    }

    fun aplicarOrientacion(bitmap: Bitmap, orientacion: Int): Bitmap {
        val matriz = MatrizAndroid()
        when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matriz.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matriz.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matriz.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matriz.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matriz.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matriz.postRotate(90f); matriz.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matriz.postRotate(270f); matriz.postScale(-1f, 1f) }
            else -> return bitmap
        }
        val girado = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
        if (girado !== bitmap) bitmap.recycle()
        return girado
    }

    // ================================================================== texto

    /**
     * Escribe el texto en un PDF A4 con una fuente Unicode incrustada (acentos, ñ,
     * comillas tipográficas, rayas, €, griego y cirílico). Las líneas se cortan
     * según el ancho real de cada palabra y cada página lleva su número.
     */
    fun textoAPdf(texto: String, titulo: String, salida: File): File {
        PDDocument(MEMORIA_PDF).use { doc ->
            val fuente = fuenteUnicode(doc)
            val anchoUtil = PDRectangle.A4.width - MARGEN * 2
            val lineasPorPagina = ((PDRectangle.A4.height - MARGEN * 2 - 24f) / INTERLINEADO).toInt()

            val tituloSeguro = textoSeguro(fuente, titulo.substringBeforeLast('.').ifBlank { titulo })
            val lineas = mutableListOf<String>()
            texto.replace("\r\n", "\n").replace('\r', '\n').replace("\u000C", "\n")
                .split('\n')
                .forEach { parrafo ->
                    val seguro = textoSeguro(fuente, parrafo).trimEnd()
                    if (seguro.isBlank()) lineas += "" else lineas += ajustar(seguro, fuente, TAMANO_FUENTE, anchoUtil)
                }
            while (lineas.isNotEmpty() && lineas.last().isBlank()) lineas.removeAt(lineas.lastIndex)

            // La primera página reserva espacio para el título.
            val lineasTitulo = ajustar(tituloSeguro, fuente, TAMANO_TITULO, anchoUtil)
            val reservaTitulo = ((lineasTitulo.size * (TAMANO_TITULO + 4f) + 10f) / INTERLINEADO).toInt() + 1
            val paginas = mutableListOf<List<String>>()
            var resto: List<String> = lineas
            var capacidad = (lineasPorPagina - reservaTitulo).coerceAtLeast(1)
            do {
                paginas += resto.take(capacidad)
                resto = resto.drop(capacidad)
                capacidad = lineasPorPagina
            } while (resto.isNotEmpty())

            paginas.forEachIndexed { indice, bloque ->
                val pagina = PDPage(PDRectangle.A4)
                doc.addPage(pagina)
                PDPageContentStream(doc, pagina).use { contenido ->
                    var y = pagina.mediaBox.height - MARGEN
                    if (indice == 0 && lineasTitulo.isNotEmpty()) {
                        contenido.beginText()
                        contenido.setFont(fuente, TAMANO_TITULO)
                        contenido.setLeading(TAMANO_TITULO + 4f)
                        contenido.newLineAtOffset(MARGEN, y - TAMANO_TITULO)
                        lineasTitulo.forEach { linea ->
                            contenido.showText(linea)
                            contenido.newLine()
                        }
                        contenido.endText()
                        y -= reservaTitulo * INTERLINEADO
                    }
                    contenido.beginText()
                    contenido.setFont(fuente, TAMANO_FUENTE)
                    contenido.setLeading(INTERLINEADO)
                    contenido.newLineAtOffset(MARGEN, y - TAMANO_FUENTE)
                    bloque.forEach { linea ->
                        if (linea.isNotEmpty()) contenido.showText(linea)
                        contenido.newLine()
                    }
                    contenido.endText()

                    if (paginas.size > 1) {
                        val pie = "${indice + 1} / ${paginas.size}"
                        val anchoPie = fuente.getStringWidth(pie) / 1000f * 9f
                        contenido.beginText()
                        contenido.setFont(fuente, 9f)
                        contenido.setNonStrokingColor(0.45f, 0.5f, 0.56f)
                        contenido.newLineAtOffset((pagina.mediaBox.width - anchoPie) / 2f, MARGEN / 2f)
                        contenido.showText(pie)
                        contenido.endText()
                    }
                }
            }
            doc.documentInformation.title = titulo
            doc.save(salida)
        }
        return salida
    }

    private fun fuenteUnicode(doc: PDDocument): PDFont = runCatching {
        PDFBoxResourceLoader.getStream(RUTA_FUENTE).use { PDType0Font.load(doc, it, true) }
    }.getOrElse { PDType1Font.HELVETICA }

    /**
     * Deja solo los caracteres que la fuente puede dibujar. Los tabuladores se
     * vuelven cuatro espacios y lo que no tiene glifo (emojis, CJK) se cambia por
     * un signo "?" en lugar de romper el PDF.
     */
    internal fun textoSeguro(fuente: PDFont, texto: String): String {
        val salida = StringBuilder(texto.length)
        var i = 0
        while (i < texto.length) {
            val punto = texto.codePointAt(i)
            i += Character.charCount(punto)
            when {
                punto == '\t'.code -> salida.append("    ")
                punto == 0x00A0 -> salida.append(' ')
                punto < 0x20 || punto in 0x7F..0x9F -> Unit
                punto == 0xFE0F || punto == 0x200D -> Unit
                else -> {
                    val caracter = String(Character.toChars(punto))
                    if (puedeDibujar(fuente, caracter)) salida.append(caracter) else salida.append('?')
                }
            }
        }
        return salida.toString()
    }

    private val cacheGlifos = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    private fun puedeDibujar(fuente: PDFont, caracter: String): Boolean {
        // El nombre de la fuente incrustada lleva un prefijo aleatorio por documento.
        val clave = (if (fuente is PDType0Font) "unicode" else fuente.name) + caracter
        return cacheGlifos.getOrPut(clave) {
            runCatching { fuente.encode(caracter); fuente.getStringWidth(caracter) >= 0 }.getOrDefault(false)
        }
    }

    /** Corta un párrafo en líneas que caben en [ancho] puntos, partiendo palabras muy largas. */
    internal fun ajustar(texto: String, fuente: PDFont, tamano: Float, ancho: Float): List<String> {
        fun medir(s: String) = fuente.getStringWidth(s) / 1000f * tamano
        val sangria = texto.takeWhile { it == ' ' }
        val palabras = texto.trimStart().split(' ')
        val resultado = mutableListOf<String>()
        var actual = StringBuilder(sangria)
        var anchoActual = medir(sangria)
        val espacio = medir(" ")

        fun cerrar() {
            resultado += actual.toString()
            actual = StringBuilder()
            anchoActual = 0f
        }

        palabras.forEach { palabra ->
            var pendiente = palabra
            var anchoPalabra = medir(pendiente)
            val necesitaEspacio = actual.isNotEmpty() && actual.toString().isNotBlank()
            if (necesitaEspacio && anchoActual + espacio + anchoPalabra <= ancho) {
                actual.append(' ').append(pendiente)
                anchoActual += espacio + anchoPalabra
                return@forEach
            }
            if (necesitaEspacio) cerrar()
            // Palabras más anchas que la línea (URLs, hashes): se parten por caracteres.
            while (anchoActual + anchoPalabra > ancho && pendiente.length > 1) {
                var corte = pendiente.length
                while (corte > 1 && anchoActual + medir(pendiente.take(corte)) > ancho) corte--
                actual.append(pendiente.take(corte))
                cerrar()
                pendiente = pendiente.drop(corte)
                anchoPalabra = medir(pendiente)
            }
            actual.append(pendiente)
            anchoActual += anchoPalabra
        }
        if (actual.isNotEmpty()) resultado += actual.toString()
        return resultado
    }

    // ================================================================== edición

    fun editar(
        context: Context,
        tipo: TipoEdicion,
        uris: List<Uri>,
        opciones: OpcionesEdicion,
        carpeta: File,
        base: String
    ): List<File> {
        carpeta.mkdirs()
        fun destino(sufijo: String) = Archivos.libre(File(carpeta, "${base}_$sufijo.pdf"))
        return when (tipo) {
            TipoEdicion.UNIR -> listOf(unir(context, uris, destino("unido")))
            TipoEdicion.DIVIDIR -> dividir(context, uris.first(), carpeta, base)
            TipoEdicion.COMPRIMIR -> listOf(comprimir(context, uris.first(), destino("comprimido")))
            TipoEdicion.ROTAR -> listOf(rotar(context, uris.first(), opciones.grados, destino("rotado")))
            TipoEdicion.ELIMINAR -> {
                val paginas = parsearPaginas(opciones.paginas)
                if (paginas.isEmpty()) throw ErrorPdf("Escribe qué páginas quieres quitar, por ejemplo 2,4-6.")
                listOf(eliminarPaginas(context, uris.first(), paginas, destino("recortado")))
            }
            TipoEdicion.REORDENAR -> {
                val orden = parsearPaginas(opciones.orden)
                if (orden.isEmpty()) throw ErrorPdf("Escribe el nuevo orden, por ejemplo 3,1,2.")
                listOf(reordenar(context, uris.first(), orden, destino("reordenado")))
            }
            TipoEdicion.MARCA_AGUA -> listOf(
                marcaAgua(context, uris.first(), opciones.textoMarcaAgua.ifBlank { "FileShifter" }, destino("marca"))
            )
        }
    }

    fun unir(context: Context, uris: List<Uri>, salida: File): File {
        // Se revisa antes que ninguno tenga contraseña para dar un mensaje claro.
        uris.forEach { abrir(context, it).close() }
        val unidor = PDFMergerUtility()
        val entradas = uris.map {
            context.contentResolver.openInputStream(it) ?: throw ErrorPdf("No se pudo abrir uno de los PDF.")
        }
        try {
            entradas.forEach { unidor.addSource(it) }
            unidor.destinationFileName = salida.absolutePath
            unidor.mergeDocuments(MEMORIA_PDF)
        } finally {
            entradas.forEach { entrada -> runCatching { entrada.close() } }
        }
        return salida
    }

    fun dividir(context: Context, uri: Uri, carpeta: File, base: String): List<File> {
        val generados = mutableListOf<File>()
        abrir(context, uri).use { doc ->
            if (doc.numberOfPages < 2) throw ErrorPdf("El PDF tiene una sola página; no hay nada que dividir.")
            for (indice in 0 until doc.numberOfPages) {
                PDDocument().use { unaPagina ->
                    unaPagina.importPage(doc.getPage(indice))
                    val salida = Archivos.libre(File(carpeta, "${base}_pagina_${indice + 1}.pdf"))
                    unaPagina.save(salida)
                    generados += salida
                }
            }
        }
        return generados
    }

    /**
     * Compresión real: vuelve a codificar como JPEG las imágenes grandes (máximo
     * [ladoMaximo] px por lado). Las imágenes compartidas entre páginas se
     * procesan una sola vez y solo se reemplazan si el resultado pesa menos.
     */
    fun comprimir(
        context: Context,
        uri: Uri,
        salida: File,
        ladoMaximo: Int = 1700,
        calidadJpeg: Float = 0.72f
    ): File {
        abrir(context, uri).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            val reemplazos = HashMap<COSBase, PDImageXObject?>()
            doc.pages.forEach { pagina ->
                comprimirRecursos(doc, pagina.resources, reemplazos, ladoMaximo, calidadJpeg, 0)
            }
            doc.save(salida)
        }
        return salida
    }

    private fun comprimirRecursos(
        doc: PDDocument,
        recursos: PDResources?,
        reemplazos: HashMap<COSBase, PDImageXObject?>,
        ladoMaximo: Int,
        calidad: Float,
        profundidad: Int
    ) {
        if (recursos == null || profundidad > 6) return
        recursos.xObjectNames.toList().forEach { nombre ->
            val objeto = runCatching { recursos.getXObject(nombre) }.getOrNull() ?: return@forEach
            when (objeto) {
                is PDImageXObject -> {
                    val clave = objeto.cosObject
                    val nuevo = if (reemplazos.containsKey(clave)) {
                        reemplazos[clave]
                    } else {
                        recomprimir(doc, objeto, ladoMaximo, calidad).also { reemplazos[clave] = it }
                    }
                    if (nuevo != null) recursos.put(nombre, nuevo)
                }
                is PDFormXObject ->
                    comprimirRecursos(doc, objeto.resources, reemplazos, ladoMaximo, calidad, profundidad + 1)
            }
        }
    }

    private fun recomprimir(doc: PDDocument, imagen: PDImageXObject, ladoMaximo: Int, calidad: Float): PDImageXObject? {
        // Máscaras de 1 bit y escaneos en blanco y negro (CCITT/JBIG2) ya son muy ligeros.
        if (imagen.isStencil || imagen.bitsPerComponent < 8) return null
        val pesoOriginal = imagen.cosObject.length
        if (pesoOriginal < 60_000) return null
        return runCatching {
            val mapa = imagen.image ?: return null
            try {
                val lado = maxOf(mapa.width, mapa.height)
                val reducido = if (lado > ladoMaximo) {
                    val escala = ladoMaximo.toFloat() / lado
                    Bitmap.createScaledBitmap(
                        mapa,
                        (mapa.width * escala).roundToInt().coerceAtLeast(1),
                        (mapa.height * escala).roundToInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    mapa
                }
                try {
                    val nueva = JPEGFactory.createFromImage(doc, reducido, calidad)
                    if (nueva.cosObject.length < pesoOriginal * 0.9) nueva else null
                } finally {
                    if (reducido !== mapa) reducido.recycle()
                }
            } finally {
                mapa.recycle()
            }
        }.getOrNull()
    }

    fun rotar(context: Context, uri: Uri, grados: Int, salida: File): File {
        abrir(context, uri).use { doc ->
            doc.pages.forEach { pagina ->
                pagina.rotation = ((pagina.rotation + grados) % 360 + 360) % 360
            }
            doc.save(salida)
        }
        return salida
    }

    fun eliminarPaginas(context: Context, uri: Uri, paginas: List<Int>, salida: File): File {
        abrir(context, uri).use { doc ->
            val total = doc.numberOfPages
            val validas = paginas.filter { it in 1..total }.distinct()
            if (validas.isEmpty()) throw ErrorPdf("Ninguna de esas páginas existe: el PDF tiene $total.")
            if (validas.size >= total) throw ErrorPdf("No se pueden quitar todas las páginas del PDF.")
            validas.sortedDescending().forEach { numero -> doc.removePage(numero - 1) }
            doc.save(salida)
        }
        return salida
    }

    fun reordenar(context: Context, uri: Uri, orden: List<Int>, salida: File): File {
        abrir(context, uri).use { origen ->
            val total = origen.numberOfPages
            val elegidas = orden.filter { it in 1..total }.map { it - 1 }
            if (elegidas.isEmpty()) throw ErrorPdf("Ninguna de esas páginas existe: el PDF tiene $total.")
            // Las páginas que no se mencionan se conservan al final, en su orden original.
            val indices = elegidas + (0 until total).filterNot { it in elegidas }
            PDDocument(MEMORIA_PDF).use { nuevo ->
                indices.forEach { indice -> nuevo.importPage(origen.getPage(indice)) }
                nuevo.save(salida)
            }
        }
        return salida
    }

    fun marcaAgua(context: Context, uri: Uri, texto: String, salida: File): File {
        abrir(context, uri).use { doc ->
            val fuente = fuenteUnicode(doc)
            val seguro = textoSeguro(fuente, texto.replace('\n', ' ')).trim().ifBlank { "FileShifter" }
            val estado = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 0.22f }
            doc.pages.forEach { pagina ->
                val caja = pagina.cropBox ?: pagina.mediaBox
                val ancho = caja.width
                val alto = caja.height
                val angulo = atan2(alto.toDouble(), ancho.toDouble())
                val diagonal = hypot(ancho, alto)
                // El texto ocupa ~70 % de la diagonal, sin pasar de 96 pt.
                val anchoUnidad = fuente.getStringWidth(seguro) / 1000f
                val tamano = (diagonal * 0.7f / anchoUnidad.coerceAtLeast(0.1f)).coerceIn(14f, 96f)
                val anchoTexto = anchoUnidad * tamano
                PDPageContentStream(doc, pagina, PDPageContentStream.AppendMode.APPEND, true, true).use { contenido ->
                    contenido.saveGraphicsState()
                    contenido.setGraphicsStateParameters(estado)
                    contenido.beginText()
                    contenido.setFont(fuente, tamano)
                    contenido.setNonStrokingColor(0.05f, 0.23f, 0.37f)
                    val matriz = Matrix.getRotateInstance(angulo, caja.lowerLeftX + ancho / 2f, caja.lowerLeftY + alto / 2f)
                    matriz.translate(-anchoTexto / 2f, -tamano / 3f)
                    contenido.setTextMatrix(matriz)
                    contenido.showText(seguro)
                    contenido.endText()
                    contenido.restoreGraphicsState()
                }
            }
            doc.save(salida)
        }
        return salida
    }

    fun pdfATexto(context: Context, uri: Uri): String = abrir(context, uri).use { doc ->
        PDFTextStripper().apply { sortByPosition = true }.getText(doc)
    }

    fun info(context: Context, uri: Uri): InfoPdf = abrir(context, uri).use { doc ->
        val primera = if (doc.numberOfPages > 0) doc.getPage(0) else null
        InfoPdf(
            paginas = doc.numberOfPages,
            ancho = primera?.mediaBox?.width ?: 0f,
            alto = primera?.mediaBox?.height ?: 0f
        )
    }

    /**
     * Abre un PDF con memoria acotada (lo que no cabe va a un archivo temporal) y
     * traduce los errores típicos a mensajes claros.
     */
    fun abrir(context: Context, uri: Uri): PDDocument {
        val entrada = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            ?: throw ErrorPdf("No se pudo abrir el PDF. Puede que ya no exista o no haya permiso.")
        return try {
            entrada.use { PDDocument.load(it, MEMORIA_PDF) }
        } catch (e: InvalidPasswordException) {
            throw ErrorPdf("El PDF está protegido con contraseña. Quítasela e inténtalo de nuevo.")
        } catch (e: OutOfMemoryError) {
            throw ErrorPdf("El PDF es demasiado grande para este teléfono.")
        } catch (e: ErrorPdf) {
            throw e
        } catch (e: IOException) {
            throw ErrorPdf("El archivo no es un PDF válido o está dañado.")
        }
    }

    // ================================================================== portada

    fun portadaEntrega(
        context: Context,
        nombrePlantilla: String,
        datos: DatosEntrega,
        salida: File
    ) {
        val plantilla = runCatching { PlantillaEntrega.valueOf(nombrePlantilla) }
            .getOrDefault(PlantillaEntrega.ESCOLAR)
        val aspecto = aspectoLogo(context, datos.logoUri)
        val layout = PortadaLayoutBuilder.componer(plantilla, datos, aspecto)

        PDDocument().use { doc ->
            val pagina = PDPage(PDRectangle.A4)
            doc.addPage(pagina)

            PDPageContentStream(doc, pagina).use { contenido ->
                layout.fondos.forEach { rect ->
                    contenido.setNonStrokingColor(rect.color.r, rect.color.g, rect.color.b)
                    contenido.addRect(rect.x, rect.y, rect.ancho, rect.alto)
                    contenido.fill()
                }
            }

            layout.logo?.let { logo -> dibujarLogo(context, doc, pagina, logo) }

            PDPageContentStream(doc, pagina, PDPageContentStream.AppendMode.APPEND, true, true).use { contenido ->
                layout.textos.forEach { texto -> dibujarTexto(contenido, layout.ancho, texto) }
            }

            doc.documentInformation.title = datos.titulo.ifBlank { "Portada" }
            if (datos.nombre.isNotBlank()) doc.documentInformation.author = datos.nombre
            doc.save(salida)
        }
    }

    private fun dibujarTexto(contenido: PDPageContentStream, anchoPagina: Float, texto: TextoPortada) {
        val fuente = if (texto.negrita) PDType1Font.HELVETICA_BOLD else PDType1Font.HELVETICA
        val x = if (texto.centrado) (anchoPagina - texto.anchoTexto) / 2f else texto.x
        contenido.beginText()
        contenido.setFont(fuente, texto.tamano)
        contenido.setNonStrokingColor(texto.color.r, texto.color.g, texto.color.b)
        if (texto.espaciado != 0f) contenido.setCharacterSpacing(texto.espaciado)
        contenido.newLineAtOffset(x, texto.yArriba - texto.tamano * 0.78f)
        contenido.showText(textoSeguro(fuente, texto.texto))
        contenido.endText()
        if (texto.espaciado != 0f) contenido.setCharacterSpacing(0f)
    }

    private fun dibujarLogo(context: Context, doc: PDDocument, pagina: PDPage, logo: LogoPortada) {
        val bitmap = cargarLogoBitmap(context, logo.uri) ?: return
        try {
            val imagen = LosslessFactory.createFromImage(doc, bitmap)
            PDPageContentStream(doc, pagina, PDPageContentStream.AppendMode.APPEND, true, true).use { contenido ->
                if (logo.opacidad < 1f) {
                    val estado = PDExtendedGraphicsState()
                    estado.setNonStrokingAlphaConstant(logo.opacidad)
                    estado.setStrokingAlphaConstant(logo.opacidad)
                    contenido.setGraphicsStateParameters(estado)
                }
                contenido.drawImage(imagen, logo.x, logo.y, logo.ancho, logo.alto)
            }
        } finally {
            bitmap.recycle()
        }
    }

    /** Proporción (ancho / alto) del logo, sin cargar la imagen completa. */
    fun aspectoLogo(context: Context, uri: String?): Float? {
        if (uri.isNullOrBlank()) return null
        val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, limites) }
        }
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null
        return limites.outWidth.toFloat() / limites.outHeight.toFloat()
    }

    /** Carga el logo reducido a un tamaño razonable para PDF y vista previa. */
    fun cargarLogoBitmap(context: Context, uri: String): Bitmap? {
        val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, limites) }
        }
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null

        var muestra = 1
        val mayor = maxOf(limites.outWidth, limites.outHeight)
        while (mayor / (muestra * 2) >= 1000) muestra *= 2
        val opciones = BitmapFactory.Options().apply {
            inSampleSize = muestra
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching {
            context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, opciones) }
        }.getOrNull()
    }

    fun parsearPaginas(texto: String): List<Int> {
        val resultado = linkedSetOf<Int>()
        texto.split(',', ' ', ';').filter { it.isNotBlank() }.forEach { parte ->
            if (parte.contains('-')) {
                val (inicio, fin) = parte.split('-').mapNotNull { it.trim().toIntOrNull() }
                    .let { if (it.size == 2) it[0] to it[1] else null } ?: return@forEach
                // Se limita el rango para que "1-999999999" no congele la app.
                if (inicio <= fin) (inicio..minOf(fin, inicio + 10_000)).forEach { if (it > 0) resultado += it }
            } else {
                parte.trim().toIntOrNull()?.let { if (it > 0) resultado += it }
            }
        }
        return resultado.toList()
    }

    fun puntosAPixeles(puntos: Float): Int = (puntos * 1.5f).roundToInt()
}
