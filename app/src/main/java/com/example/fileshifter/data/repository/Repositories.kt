package com.example.fileshifter.data.repository

import android.content.Context
import android.net.Uri
import com.example.fileshifter.data.local.HistorialDao
import com.example.fileshifter.data.local.HistorialEntity
import com.example.fileshifter.data.model.ArchivoSeleccionado
import com.example.fileshifter.data.model.Chequeo
import com.example.fileshifter.data.model.DatosEntrega
import com.example.fileshifter.data.model.FormatoSalida
import com.example.fileshifter.data.model.InfoPdf
import com.example.fileshifter.data.model.OpcionesEdicion
import com.example.fileshifter.data.model.PlantillaEntrega
import com.example.fileshifter.data.model.ReporteValidacion
import com.example.fileshifter.data.model.ResultadoConversion
import com.example.fileshifter.data.model.Semaforo
import com.example.fileshifter.data.model.TipoDocumento
import com.example.fileshifter.data.model.TipoEdicion
import com.example.fileshifter.data.model.formatearTamano
import com.example.fileshifter.data.source.Archivos
import com.example.fileshifter.data.source.CacheVisor
import com.example.fileshifter.data.source.ErrorPdf
import com.example.fileshifter.data.source.GeneradorCodigos
import com.example.fileshifter.data.source.OfficeTextExtractor
import com.example.fileshifter.data.source.OfficeWriter
import com.example.fileshifter.data.source.PdfEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

private fun avisoDocumentos(publicado: Boolean): String =
    if (publicado) " También quedó en Documentos/FileShifter." else ""

/**
 * Convierte cualquier error en un mensaje que se puede mostrar al usuario. Los
 * errores propios (ErrorPdf, require, error) ya traen un texto claro; los demás
 * son fallos internos y no se muestran crudos.
 */
internal fun mensajeDe(error: Throwable): String = when (error) {
    is ErrorPdf -> error.message.orEmpty()
    is OutOfMemoryError -> "No hay memoria suficiente para este archivo. Prueba con uno más pequeño."
    is SecurityException -> "No hay permiso para leer ese archivo. Vuelve a elegirlo."
    is java.io.FileNotFoundException -> "El archivo ya no existe o se movió."
    is IllegalArgumentException, is IllegalStateException ->
        error.message?.takeIf { it.isNotBlank() } ?: "No se pudo completar la operación."
    else -> "Ocurrió un problema inesperado al procesar el archivo."
}

class HistorialRepository(private val dao: HistorialDao) {
    val historial: Flow<List<HistorialEntity>> = dao.observarTodo()

    suspend fun registrar(
        nombre: String,
        ruta: String,
        operacion: String,
        tamanoBytes: Long,
        tipoMime: String,
        publica: String? = null
    ) = withContext(Dispatchers.IO) {
        dao.insertar(
            HistorialEntity(
                nombre = nombre,
                ruta = ruta,
                operacion = operacion,
                tamanoBytes = tamanoBytes,
                tipoMime = tipoMime,
                creadoEn = System.currentTimeMillis(),
                publica = publica
            )
        )
    }

    fun recientes(cantidad: Int): Flow<List<HistorialEntity>> = dao.observarRecientes(cantidad)

    suspend fun todos(): List<HistorialEntity> = withContext(Dispatchers.IO) { dao.todos() }

    suspend fun eliminar(id: Long) = withContext(Dispatchers.IO) { dao.eliminar(id) }

    suspend fun actualizarNombre(id: Long, nombre: String, ruta: String, publica: String?) =
        withContext(Dispatchers.IO) { dao.actualizarNombre(id, nombre, ruta, publica) }

    suspend fun limpiar() = withContext(Dispatchers.IO) { dao.limpiar() }
}

interface DocumentoRepository {
    suspend fun describir(uris: List<String>): List<ArchivoSeleccionado>
    suspend fun imagenesAPdf(uris: List<String>, unir: Boolean, calidad: Int): ResultadoConversion
    suspend fun convertir(archivos: List<ArchivoSeleccionado>, objetivo: FormatoSalida): ResultadoConversion
    suspend fun editarPdf(tipo: TipoEdicion, uris: List<String>, opciones: OpcionesEdicion): ResultadoConversion
    suspend fun crearEntregaPdf(plantilla: PlantillaEntrega, datos: DatosEntrega): ResultadoConversion
    suspend fun validar(archivo: ArchivoSeleccionado): ReporteValidacion
    suspend fun textoDe(archivo: ArchivoSeleccionado): String
    suspend fun copiarTemporal(uri: String, nombre: String): File
    suspend fun textoAPdf(texto: String, titulo: String): ResultadoConversion
    suspend fun escaneoAPdf(rutas: List<String>): ResultadoConversion
    suspend fun generarCodigo(texto: String, esQr: Boolean): File

    /** Cambia el nombre del archivo (copia privada, copia publica y registro). */
    suspend fun renombrar(registro: HistorialEntity, nuevoNombre: String): ResultadoConversion

    /**
     * Quita el registro y borra la copia privada. Si [borrarPublica] es true,
     * también se borra la copia de Documentos/FileShifter.
     */
    suspend fun eliminar(registro: HistorialEntity, borrarPublica: Boolean)

    /** Vacía el historial y la carpeta privada; las copias en Documentos se conservan. */
    suspend fun eliminarTodo()
}

class DocumentoRepositoryImpl(
    private val context: Context,
    private val historial: HistorialRepository
) : DocumentoRepository {
    override suspend fun describir(uris: List<String>): List<ArchivoSeleccionado> =
        withContext(Dispatchers.IO) {
            uris.map { Archivos.describir(context, Uri.parse(it)) }
        }

    override suspend fun imagenesAPdf(uris: List<String>, unir: Boolean, calidad: Int): ResultadoConversion =
        withContext(Dispatchers.IO) {
            runCatching {
                val generados = PdfEngine.imagenesAPdf(
                    context = context,
                    uris = uris.map(Uri::parse),
                    unir = unir,
                    carpeta = Archivos.carpetaSalida(context),
                    base = "Imagenes_${marcaTiempo()}",
                    calidad = calidad
                )
                val publicado = registrarTodo(generados, "Imagen a PDF")
                val omitidas = if (unir) 0 else uris.size - generados.size
                ResultadoConversion(
                    exito = generados.isNotEmpty(),
                    mensaje = when {
                        generados.isEmpty() -> "No se pudo leer ninguna imagen."
                        omitidas > 0 -> "${generados.size} archivo(s) creado(s); $omitidas imagen(es) no se pudieron leer.${avisoDocumentos(publicado)}"
                        else -> "${generados.size} archivo(s) creado(s).${avisoDocumentos(publicado)}"
                    },
                    archivos = generados.map { it.absolutePath }
                )
            }.getOrElse { error ->
                ResultadoConversion(false, "Error al convertir: ${mensajeDe(error)}")
            }
        }

    override suspend fun convertir(
        archivos: List<ArchivoSeleccionado>,
        objetivo: FormatoSalida
    ): ResultadoConversion = withContext(Dispatchers.IO) {
        val carpeta = Archivos.carpetaSalida(context)
        val generados = mutableListOf<File>()
        val fallos = mutableListOf<String>()

        // Cada archivo se convierte por separado: si uno falla, los demás siguen.
        archivos.forEach { archivo ->
            runCatching {
                val uri = Uri.parse(archivo.uri)
                val base = Archivos.limpiarNombre(archivo.nombre)
                when (objetivo) {
                    FormatoSalida.PDF -> when (archivo.tipo) {
                        TipoDocumento.IMAGEN ->
                            PdfEngine.imagenesAPdf(context, listOf(uri), false, carpeta, base, 2)
                                .ifEmpty { error("No se pudo leer la imagen") }
                        TipoDocumento.PDF -> error("Ya es un PDF")
                        TipoDocumento.DESCONOCIDO -> error("Formato no compatible")
                        else -> listOf(
                            PdfEngine.textoAPdf(
                                texto = textoDeOrigen(uri, archivo),
                                titulo = archivo.nombre,
                                salida = Archivos.libre(File(carpeta, "$base.pdf"))
                            )
                        )
                    }

                    FormatoSalida.TXT -> {
                        val salida = Archivos.libre(File(carpeta, "$base.txt"))
                        salida.writeText(textoDeOrigen(uri, archivo), Charsets.UTF_8)
                        listOf(salida)
                    }

                    FormatoSalida.DOCX -> {
                        val salida = Archivos.libre(File(carpeta, "$base.docx"))
                        OfficeWriter.docxDesdeTexto(textoDeOrigen(uri, archivo), archivo.nombre, salida)
                        listOf(salida)
                    }
                }
            }.onSuccess { archivosNuevos ->
                generados += archivosNuevos
            }.onFailure { error ->
                fallos += "${archivo.nombre}: ${mensajeDe(error)}"
            }
        }

        val publicado = registrarTodo(generados, "Convertir")
        when {
            generados.isEmpty() -> ResultadoConversion(
                false,
                if (fallos.size == 1) fallos.first() else "No se generó ningún archivo.\n" + fallos.joinToString("\n")
            )
            fallos.isEmpty() -> ResultadoConversion(
                true,
                "${generados.size} archivo(s) convertido(s) a ${objetivo.etiqueta}.${avisoDocumentos(publicado)}",
                generados.map { it.absolutePath }
            )
            else -> ResultadoConversion(
                true,
                "${generados.size} convertido(s) a ${objetivo.etiqueta}; ${fallos.size} con problemas:\n" +
                    fallos.joinToString("\n"),
                generados.map { it.absolutePath }
            )
        }
    }

    override suspend fun editarPdf(
        tipo: TipoEdicion,
        uris: List<String>,
        opciones: OpcionesEdicion
    ): ResultadoConversion = withContext(Dispatchers.IO) {
        runCatching {
            require(uris.isNotEmpty()) { "Selecciona al menos un PDF" }
            if (tipo == TipoEdicion.UNIR) {
                require(uris.size >= 2) { "Para unir se necesitan al menos dos PDF" }
            } else {
                require(uris.size == 1) { "Esta edición trabaja con un solo PDF" }
            }
            val generados = PdfEngine.editar(
                context = context,
                tipo = tipo,
                uris = uris.map(Uri::parse),
                opciones = opciones,
                carpeta = Archivos.carpetaSalida(context),
                base = "Edicion_${marcaTiempo()}"
            )

            if (tipo == TipoEdicion.COMPRIMIR) {
                val original = Archivos.tamanoDe(context, Uri.parse(uris.first()))
                val salida = generados.first()
                val comprimido = salida.length()
                if (original > 0 && comprimido >= original * 0.97) {
                    // No se registra una copia que no ahorra nada.
                    salida.delete()
                    return@runCatching ResultadoConversion(
                        false,
                        "Este PDF ya está optimizado (${formatearTamano(original)}): no se pudo reducir más."
                    )
                }
                val publicado = registrarTodo(generados, tipo.etiqueta)
                val ahorro = ((original - comprimido) * 100.0 / original.coerceAtLeast(1)).toInt()
                return@runCatching ResultadoConversion(
                    true,
                    "PDF comprimido: ${formatearTamano(original)} → ${formatearTamano(comprimido)} ($ahorro% menos).${avisoDocumentos(publicado)}",
                    generados.map { it.absolutePath }
                )
            }

            val publicado = registrarTodo(generados, tipo.etiqueta)
            ResultadoConversion(
                true,
                "${generados.size} archivo(s) generado(s): ${tipo.etiqueta}.${avisoDocumentos(publicado)}",
                generados.map { it.absolutePath }
            )
        }.getOrElse { error ->
            ResultadoConversion(false, "No se pudo editar: ${mensajeDe(error)}")
        }
    }

    override suspend fun crearEntregaPdf(
        plantilla: PlantillaEntrega,
        datos: DatosEntrega
    ): ResultadoConversion = withContext(Dispatchers.IO) {
        runCatching {
            val carpeta = Archivos.carpetaSalida(context)
            val base = Archivos.limpiarNombre("Portada ${datos.titulo}".take(60))
            val salida = Archivos.libre(File(carpeta, "${base}_${marcaTiempo()}.pdf"))
            PdfEngine.portadaEntrega(
                context = context,
                nombrePlantilla = plantilla.name,
                datos = datos,
                salida = salida
            )
            val publicado = registrarTodo(listOf(salida), "Modo Entrega")
            ResultadoConversion(true, "Portada generada: ${salida.name}.${avisoDocumentos(publicado)}", listOf(salida.absolutePath))
        }.getOrElse { error ->
            ResultadoConversion(false, "No se pudo generar la portada: ${mensajeDe(error)}")
        }
    }

    override suspend fun validar(archivo: ArchivoSeleccionado): ReporteValidacion =
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(archivo.uri)
            val hash = calcularHash(uri)
            var problema: String? = null
            val info: InfoPdf = runCatching { PdfEngine.info(context, uri) }
                .getOrElse { error ->
                    problema = mensajeDe(error)
                    InfoPdf(0, 0f, 0f)
                }

            val chequeos = listOf(
                Chequeo("PDF legible", info.paginas > 0, problema ?: "${info.paginas} página(s)"),
                Chequeo(
                    "Tamaño",
                    archivo.tamanoBytes <= 25L * 1024L * 1024L,
                    "${formatearTamano(archivo.tamanoBytes)} (límite 25 MB)"
                ),
                Chequeo("Número de páginas", info.paginas in 1..500, "${info.paginas} de 500 máximo"),
                Chequeo(
                    "Dimensión de página",
                    info.ancho >= 200f && info.alto >= 200f,
                    "${info.ancho.toInt()} x ${info.alto.toInt()} pt"
                )
            )
            val semaforo = when {
                info.paginas <= 0 -> Semaforo.ROJO
                chequeos.all { it.correcto } -> Semaforo.VERDE
                else -> Semaforo.AMARILLO
            }
            ReporteValidacion(
                nombre = archivo.nombre,
                tamanoBytes = archivo.tamanoBytes,
                paginas = info.paginas,
                ancho = info.ancho,
                alto = info.alto,
                hash = hash,
                chequeos = chequeos,
                semaforo = semaforo
            )
        }

    override suspend fun textoDe(archivo: ArchivoSeleccionado): String =
        withContext(Dispatchers.IO) { textoDeOrigen(Uri.parse(archivo.uri), archivo, exigirTexto = false) }

    override suspend fun copiarTemporal(uri: String, nombre: String): File =
        withContext(Dispatchers.IO) {
            Archivos.temporal(context, Uri.parse(uri), nombre)
        }

    override suspend fun textoAPdf(texto: String, titulo: String): ResultadoConversion =
        withContext(Dispatchers.IO) {
            runCatching {
                if (texto.isBlank()) error("No hay texto para convertir")
                val carpeta = Archivos.carpetaSalida(context)
                val salida = Archivos.libre(File(carpeta, "${Archivos.limpiarNombre(titulo)}_${marcaTiempo()}.pdf"))
                PdfEngine.textoAPdf(texto, titulo, salida)
                val publicado = registrarTodo(listOf(salida), "Texto a PDF")
                ResultadoConversion(true, "PDF generado: ${salida.name}.${avisoDocumentos(publicado)}", listOf(salida.absolutePath))
            }.getOrElse { error ->
                ResultadoConversion(false, "No se pudo generar el PDF: ${mensajeDe(error)}")
            }
        }

    override suspend fun escaneoAPdf(rutas: List<String>): ResultadoConversion =
        withContext(Dispatchers.IO) {
            runCatching {
                require(rutas.isNotEmpty()) { "No hay páginas escaneadas" }
                val carpeta = Archivos.carpetaSalida(context)
                val salida = Archivos.libre(File(carpeta, "Escaneo_${marcaTiempo()}.pdf"))
                PdfEngine.paginasEscaneadasAPdf(rutas, salida)
                val publicado = registrarTodo(listOf(salida), "Escanear documento")
                ResultadoConversion(
                    true,
                    "PDF creado: ${salida.name}.${avisoDocumentos(publicado)}",
                    listOf(salida.absolutePath)
                )
            }.getOrElse { error ->
                ResultadoConversion(false, "No se pudo crear el PDF: ${mensajeDe(error)}")
            }
        }

    override suspend fun generarCodigo(texto: String, esQr: Boolean): File =
        withContext(Dispatchers.IO) {
            val mapa = if (esQr) GeneradorCodigos.qr(texto) else GeneradorCodigos.barras(texto)
            val salida = Archivos.nombreUnico(context, "Codigo_${marcaTiempo()}", "png")
            try {
                salida.outputStream().use { mapa.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            } finally {
                mapa.recycle()
            }
            val copia = Archivos.publicarEnDocumentos(context, salida)
            historial.registrar(
                nombre = salida.name,
                ruta = salida.absolutePath,
                operacion = if (esQr) "Generar QR" else "Generar barras",
                tamanoBytes = salida.length(),
                tipoMime = "image/png",
                publica = copia?.uri
            )
            salida
        }

    override suspend fun renombrar(
        registro: HistorialEntity,
        nuevoNombre: String
    ): ResultadoConversion = withContext(Dispatchers.IO) {
        runCatching {
            val limpio = nombreLimpio(nuevoNombre, registro.nombre)
            require(limpio.isNotEmpty()) { "Escribe un nombre para el archivo" }

            var rutaFinal = registro.ruta
            val origen = File(registro.ruta)
            if (origen.exists()) {
                val destino = Archivos.libre(File(origen.parentFile, limpio))
                if (!origen.renameTo(destino)) {
                    origen.copyTo(destino, overwrite = false)
                    origen.delete()
                }
                CacheVisor.borrarMiniatura(context, origen)
                rutaFinal = destino.absolutePath
            }

            // Si hubo que añadir sufijo, se guarda el nombre real del archivo.
            val nombreFinal = File(rutaFinal).name.ifBlank { limpio }

            // La copia pública se renombra en su sitio; si la app ya no es su dueña
            // (por ejemplo tras reinstalar), se publica una copia nueva.
            var publicaFinal = registro.publica
            val renombrada = registro.publica?.let { Archivos.renombrarPublicado(context, it, nombreFinal) } ?: false
            if (!renombrada && File(rutaFinal).exists()) {
                Archivos.publicarEnDocumentos(context, File(rutaFinal))?.let { copia ->
                    registro.publica?.let { anterior -> Archivos.borrarPublicado(context, anterior) }
                    publicaFinal = copia.uri
                }
            }

            historial.actualizarNombre(registro.id, nombreFinal, rutaFinal, publicaFinal)
            ResultadoConversion(true, "Listo, ahora se llama $nombreFinal", listOf(rutaFinal))
        }.getOrElse { error ->
            ResultadoConversion(false, "No se pudo cambiar el nombre: ${mensajeDe(error)}")
        }
    }

    override suspend fun eliminar(registro: HistorialEntity, borrarPublica: Boolean) =
        withContext(Dispatchers.IO) {
            val archivo = File(registro.ruta)
            // Solo se borran archivos de la carpeta propia de la app.
            if (dentroDeSalida(archivo)) {
                CacheVisor.borrarMiniatura(context, archivo)
                archivo.delete()
            }
            if (borrarPublica) registro.publica?.let { Archivos.borrarPublicado(context, it) }
            historial.eliminar(registro.id)
        }

    override suspend fun eliminarTodo() = withContext(Dispatchers.IO) {
        historial.todos().forEach { registro ->
            val archivo = File(registro.ruta)
            if (dentroDeSalida(archivo)) archivo.delete()
        }
        historial.limpiar()
        CacheVisor.vaciar(context)
    }

    private fun dentroDeSalida(archivo: File): Boolean = runCatching {
        archivo.canonicalPath.startsWith(Archivos.carpetaSalida(context).canonicalPath + File.separator)
    }.getOrDefault(false)

    /**
     * Quita caracteres no permitidos y conserva la extensión original: "mi.tarea"
     * se vuelve "mi.tarea.pdf"; si el usuario ya escribió ".pdf" no se duplica.
     */
    private fun nombreLimpio(nuevo: String, anterior: String): String {
        val base = nuevo.trim().replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "").trim().trimEnd('.').take(120)
        if (base.isEmpty()) return ""
        val extension = anterior.substringAfterLast('.', "")
        return when {
            extension.isEmpty() -> base
            base.endsWith(".$extension", ignoreCase = true) -> base.dropLast(extension.length + 1) + ".$extension"
            else -> "$base.$extension"
        }
    }

    private suspend fun registrarTodo(archivos: List<File>, operacion: String): Boolean {
        var publicado = false
        archivos.forEach { archivo ->
            val copia = Archivos.publicarEnDocumentos(context, archivo)
            if (copia != null) publicado = true
            historial.registrar(
                nombre = archivo.name,
                ruta = archivo.absolutePath,
                operacion = operacion,
                tamanoBytes = archivo.length(),
                tipoMime = Archivos.mimeDe(archivo.name),
                publica = copia?.uri
            )
        }
        return publicado
    }

    private fun textoDeOrigen(uri: Uri, archivo: ArchivoSeleccionado, exigirTexto: Boolean = true): String {
        val texto = when (archivo.tipo) {
            TipoDocumento.PDF -> PdfEngine.pdfATexto(context, uri)
            TipoDocumento.DOCX, TipoDocumento.XLSX, TipoDocumento.PPTX ->
                OfficeTextExtractor.extraer(context, uri, archivo.nombre)
            TipoDocumento.HTML ->
                OfficeTextExtractor.htmlATexto(Archivos.leerTexto(context, uri))
            TipoDocumento.IMAGEN ->
                error("Una imagen necesita reconocimiento de texto. Usa Escáner.")
            TipoDocumento.DESCONOCIDO ->
                error("Formato no compatible")
            else -> Archivos.leerTexto(context, uri)
        }
        if (exigirTexto && texto.isBlank()) {
            if (archivo.tipo == TipoDocumento.PDF) {
                error("El PDF no tiene texto seleccionable (parece escaneado). Usa Escáner para reconocer el texto.")
            }
            error("No se encontró texto en ${archivo.nombre}")
        }
        return texto
    }

    private fun calcularHash(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val entrada = context.contentResolver.openInputStream(uri) ?: throw ErrorPdf("No se pudo leer el archivo.")
        entrada.use {
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val leidos = it.read(buffer)
                if (leidos < 0) break
                digest.update(buffer, 0, leidos)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
    }

    private fun marcaTiempo(): String =
        java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
}
