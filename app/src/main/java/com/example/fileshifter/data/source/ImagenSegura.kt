package com.example.fileshifter.data.source

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.InputStream

/**
 * Carga imágenes sin agotar la memoria: lee primero las dimensiones, decodifica
 * con el submuestreo justo para [ladoMaximo] y aplica la orientación EXIF (las
 * fotos de la cámara suelen venir "acostadas" con una marca de giro).
 */
object ImagenSegura {

    fun cargar(context: Context, uri: Uri, ladoMaximo: Int): Bitmap? =
        cargar({ abrir(context, uri) }, ladoMaximo)

    fun cargar(archivo: File, ladoMaximo: Int): Bitmap? =
        if (archivo.exists()) cargar({ archivo.inputStream() }, ladoMaximo) else null

    private fun abrir(context: Context, uri: Uri): InputStream? =
        if (uri.scheme == "file") File(uri.path.orEmpty()).inputStream()
        else context.contentResolver.openInputStream(uri)

    private fun cargar(abrir: () -> InputStream?, ladoMaximo: Int): Bitmap? {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        abrir()?.use { BitmapFactory.decodeStream(it, null, limites) }
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null

        var muestra = 1
        val mayor = maxOf(limites.outWidth, limites.outHeight)
        while (mayor / (muestra * 2) >= ladoMaximo) muestra *= 2

        val opciones = BitmapFactory.Options().apply {
            inSampleSize = muestra
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val mapa = abrir()?.use { BitmapFactory.decodeStream(it, null, opciones) } ?: return null
        val orientacion = runCatching {
            abrir()?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return PdfEngine.aplicarOrientacion(mapa, orientacion)
    }
}
