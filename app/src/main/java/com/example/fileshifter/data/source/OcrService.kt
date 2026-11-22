package com.example.fileshifter.data.source

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * OCR y lectura de códigos 100 % en el teléfono (modelos de ML Kit incluidos en
 * la app, sin descargar nada ni enviar imágenes a ningún servidor).
 */
class OcrService(@Suppress("unused") private val context: Context) {
    private val cliente by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val lector by lazy { BarcodeScanning.getClient() }

    suspend fun reconocer(archivo: File): String {
        // 2560 px por lado es de sobra para el OCR y evita imágenes de 100+ MB en memoria.
        val bitmap = ImagenSegura.cargar(archivo, ladoMaximo = 2560) ?: return ""
        return try {
            cliente.process(InputImage.fromBitmap(bitmap, 0)).esperar().text
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun leerCodigo(archivo: File): String? {
        val bitmap = ImagenSegura.cargar(archivo, ladoMaximo = 2048) ?: return null
        return try {
            lector.process(InputImage.fromBitmap(bitmap, 0)).esperar().firstOrNull()?.rawValue
        } finally {
            bitmap.recycle()
        }
    }
}

suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { continuacion ->
    addOnSuccessListener { resultado ->
        if (continuacion.isActive) continuacion.resume(resultado)
    }
    addOnFailureListener { error ->
        if (continuacion.isActive) continuacion.resumeWithException(error)
    }
}
