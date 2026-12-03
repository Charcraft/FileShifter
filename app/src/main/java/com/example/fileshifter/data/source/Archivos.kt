package com.example.fileshifter.data.source

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.fileshifter.domain.model.ArchivoSeleccionado
import com.example.fileshifter.domain.model.TipoDocumento
import com.example.fileshifter.domain.model.tipoPorNombre
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

object Archivos {
    /** Tamaño máximo de un archivo de texto que se lee completo en memoria. */
    private const val LIMITE_TEXTO = 32L * 1024 * 1024

    fun carpetaSalida(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "FileShifter").apply { mkdirs() }
    }

    /** Carpeta de archivos temporales de trabajo (se vacía sola). */
    fun carpetaTemporal(context: Context): File = File(context.cacheDir, "trabajo").apply { mkdirs() }

    fun nombreDe(context: Context, uri: Uri): String {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).name.ifBlank { "archivo" }
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val indice = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (indice >= 0 && cursor.moveToFirst()) {
                    cursor.getString(indice)?.let { return it }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "archivo"
    }

    fun tamanoDe(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).length()
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val indice = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (indice >= 0 && cursor.moveToFirst() && !cursor.isNull(indice)) {
                    return cursor.getLong(indice)
                }
            }
        }
        // Respaldo: tamaño real del descriptor (available() no da el tamaño del archivo).
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize.coerceAtLeast(0L) } ?: 0L
        }.getOrDefault(0L)
    }

    fun describir(context: Context, uri: Uri): ArchivoSeleccionado {
        var nombre = nombreDe(context, uri)
        var tipo = tipoPorNombre(nombre)
        // Algunas apps comparten archivos sin extensión en el nombre: se usa el tipo MIME.
        if (tipo == TipoDocumento.DESCONOCIDO) {
            val extension = runCatching { context.contentResolver.getType(uri) }.getOrNull()
                ?.let { android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            if (extension != null) {
                nombre = "$nombre.$extension"
                tipo = tipoPorNombre(nombre)
            }
        }
        return ArchivoSeleccionado(
            uri = uri.toString(),
            nombre = nombre,
            tamanoBytes = tamanoDe(context, uri),
            tipo = tipo
        )
    }

    /**
     * Lee un archivo de texto detectando la codificación: UTF-8 (con o sin BOM),
     * UTF-16 con BOM o, si no es UTF-8 válido, Windows-1252 (el típico CSV de Excel).
     */
    fun leerTexto(context: Context, uri: Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.use { entrada ->
            val salida = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = entrada.read(buffer)
                if (n < 0) break
                total += n
                if (total > LIMITE_TEXTO) error("El archivo de texto es demasiado grande (más de 32 MB).")
                salida.write(buffer, 0, n)
            }
            salida.toByteArray()
        } ?: error("No se pudo abrir el archivo")
        return decodificarTexto(bytes)
    }

    internal fun decodificarTexto(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (e: CharacterCodingException) {
            String(bytes, Charset.forName("windows-1252"))
        }
    }

    fun copiarA(context: Context, uri: Uri, destino: File): File {
        context.contentResolver.openInputStream(uri)?.use { entrada ->
            FileOutputStream(destino).use { salida -> entrada.copyTo(salida) }
        } ?: error("No se pudo abrir el archivo de origen")
        return destino
    }

    fun temporal(context: Context, uri: Uri, nombre: String): File {
        val destino = File(carpetaTemporal(context), File(nombre).name)
        return copiarA(context, uri, destino)
    }

    /**
     * Borra los archivos temporales con más de [horas] horas: fotos de la cámara,
     * copias para leer códigos, etc. No toca la caché del visor (tiene su propia regla).
     */
    fun limpiarTemporales(context: Context, horas: Int = 24) {
        runCatching {
            val limite = System.currentTimeMillis() - horas * 60L * 60L * 1000L
            val carpetas = listOf(carpetaTemporal(context), File(context.cacheDir, "fotos"))
            carpetas.forEach { carpeta ->
                carpeta.listFiles()?.forEach { if (it.isFile && it.lastModified() < limite) it.delete() }
            }
            // Capturas sueltas que versiones anteriores dejaban en la raíz de la caché.
            context.cacheDir.listFiles()?.forEach { archivo ->
                val suelto = archivo.isFile && (archivo.name.startsWith("captura_") ||
                    archivo.name.startsWith("qr_") || archivo.name.startsWith("escaneo_"))
                if (suelto && archivo.lastModified() < limite) archivo.delete()
            }
        }
    }

    fun uriCompartir(context: Context, ruta: String): Uri {
        val archivo = File(ruta)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
    }

    fun nombreUnico(context: Context, base: String, extension: String): File =
        libre(File(carpetaSalida(context), "$base.$extension"))

    /** Si el archivo ya existe, devuelve "nombre_1.ext", "nombre_2.ext"... sin sobrescribir nada. */
    fun libre(deseado: File): File {
        if (!deseado.exists()) return deseado
        val base = deseado.nameWithoutExtension
        val sufijo = deseado.extension.let { if (it.isEmpty()) "" else ".$it" }
        var contador = 1
        while (true) {
            val candidato = File(deseado.parentFile, "${base}_$contador$sufijo")
            if (!candidato.exists()) return candidato
            contador++
        }
    }

    /**
     * Base de nombre segura para un archivo: conserva letras con acento, ñ y
     * números de cualquier idioma; cambia el resto por "_" y limita la longitud.
     */
    fun limpiarNombre(nombre: String): String =
        nombre.substringBeforeLast('.')
            .replace(Regex("[^\\p{L}\\p{N}_\\- ]"), "_")
            .replace(Regex("_{2,}"), "_")
            .trim(' ', '_')
            .take(80)
            .ifBlank { "archivo" }

    fun mimeDe(nombre: String): String = when (nombre.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "txt" -> "text/plain"
        "csv" -> "text/csv"
        "html", "htm" -> "text/html"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        else -> "application/octet-stream"
    }

    fun publicarEnDocumentos(context: Context, archivo: File): Publicado? = runCatching {
        if (!archivo.exists()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val valores = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, archivo.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeDe(archivo.name))
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/FileShifter")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val coleccion = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = resolver.insert(coleccion, valores) ?: return null
            try {
                resolver.openOutputStream(uri)?.use { salida ->
                    archivo.inputStream().use { entrada -> entrada.copyTo(salida) }
                } ?: error("sin flujo de salida")
                valores.clear()
                valores.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, valores, null, null)
            } catch (e: Exception) {
                // No dejar una entrada "pendiente" vacía en Documentos.
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            Publicado(uri = uri.toString(), rutaVisible = "Documentos/FileShifter/${nombrePublicado(context, uri) ?: archivo.name}")
        } else {
            @Suppress("DEPRECATION")
            val carpeta = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                "FileShifter"
            ).apply { mkdirs() }
            val destino = libre(File(carpeta, archivo.name))
            archivo.copyTo(destino, overwrite = false)
            Publicado(uri = Uri.fromFile(destino).toString(), rutaVisible = destino.absolutePath)
        }
    }.getOrNull()

    private fun nombrePublicado(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()

    /**
     * Cambia el nombre de la copia pública sin volver a copiar el archivo.
     * Devuelve false si no se pudo (por ejemplo, si la app ya no es dueña de la copia).
     */
    fun renombrarPublicado(context: Context, uri: String, nuevoNombre: String): Boolean = runCatching {
        val direccion = Uri.parse(uri)
        if (direccion.scheme == "file") {
            val actual = File(direccion.path.orEmpty())
            val destino = libre(File(actual.parentFile, nuevoNombre))
            return actual.renameTo(destino)
        }
        val valores = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, nuevoNombre) }
        context.contentResolver.update(direccion, valores, null, null) > 0
    }.getOrDefault(false)

    /** Borra la copia pública si la app todavía es su dueña. */
    fun borrarPublicado(context: Context, uri: String): Boolean = runCatching {
        val direccion = Uri.parse(uri)
        if (direccion.scheme == "file") File(direccion.path.orEmpty()).delete()
        else context.contentResolver.delete(direccion, null, null) > 0
    }.getOrDefault(false)

    /** Copia publica del archivo: Uri de MediaStore y ruta legible. */
    data class Publicado(val uri: String, val rutaVisible: String)
}
