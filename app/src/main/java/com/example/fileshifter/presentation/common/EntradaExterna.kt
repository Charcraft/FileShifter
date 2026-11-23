package com.example.fileshifter.presentation.common

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.fileshifter.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Archivos que llegaron de otra app y la herramienta que debe recibirlos. */
data class Entrada(val ruta: String, val uris: List<String>)

/**
 * "Compartir con FileShifter" y "Abrir con FileShifter".
 *
 * MainActivity deja aquí lo que llega por Intent; la navegación abre la
 * herramienta adecuada y esa pantalla toma los archivos una sola vez.
 *  - Imágenes → Imagen a PDF.
 *  - PDF → Editar PDF.
 *  - Office, texto, CSV, HTML → Convertir.
 */
object EntradaExterna {
    private val _pendiente = MutableStateFlow<Entrada?>(null)
    val pendiente: StateFlow<Entrada?> = _pendiente.asStateFlow()

    fun recibir(intent: Intent?): Boolean {
        val uris = urisDe(intent ?: return false)
        if (uris.isEmpty()) return false
        val tipo = intent.type.orEmpty().lowercase()
        val nombres = uris.map { it.lastPathSegment.orEmpty().lowercase() }
        val ruta = when {
            tipo.startsWith("image/") -> Screen.Image.route
            tipo == "application/pdf" || (tipo.isBlank() && nombres.all { it.endsWith(".pdf") }) ->
                Screen.EditGraph.route
            else -> Screen.Convert.route
        }
        _pendiente.value = Entrada(ruta, uris.map(Uri::toString))
        return true
    }

    /** La pantalla de [ruta] toma los archivos pendientes (solo una vez). */
    fun tomar(ruta: String): List<String>? {
        val actual = _pendiente.value ?: return null
        if (actual.ruta != ruta) return null
        _pendiente.value = null
        return actual.uris
    }

    /** Solo para saber a dónde navegar; no consume la entrada. */
    fun rutaPendiente(): String? = _pendiente.value?.ruta

    private fun urisDe(intent: Intent): List<Uri> = when (intent.action) {
        Intent.ACTION_SEND -> listOfNotNull(extraUri(intent))
        Intent.ACTION_SEND_MULTIPLE -> extraUris(intent)
        Intent.ACTION_VIEW -> listOfNotNull(intent.data)
        else -> emptyList()
    }.filter { it.scheme == "content" } // Nunca file://: no se leen rutas ajenas.

    @Suppress("DEPRECATION")
    private fun extraUri(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else intent.getParcelableExtra(Intent.EXTRA_STREAM)

    @Suppress("DEPRECATION")
    private fun extraUris(intent: Intent): List<Uri> =
        (if (Build.VERSION.SDK_INT >= 33) intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)).orEmpty()
}

/** Entrega a la pantalla los archivos que llegaron de otra app, si son para ella. */
@Composable
fun RecibirArchivosExternos(ruta: String, alRecibir: (List<String>) -> Unit) {
    val pendiente = EntradaExterna.pendiente
    LaunchedEffect(ruta) {
        pendiente.collect { entrada ->
            if (entrada?.ruta == ruta) EntradaExterna.tomar(ruta)?.let(alRecibir)
        }
    }
}
