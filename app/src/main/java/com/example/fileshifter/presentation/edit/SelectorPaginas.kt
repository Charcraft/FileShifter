package com.example.fileshifter.presentation.edit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as ColorAndroid
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fileshifter.ui.theme.Border
import com.example.fileshifter.ui.theme.Navy
import com.example.fileshifter.ui.theme.PrimaryDark
import com.example.fileshifter.ui.theme.PrimaryLight
import com.example.fileshifter.ui.theme.TextMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Miniaturas de las páginas de un PDF con el PdfRenderer del sistema (sin
 * bibliotecas extra). Un solo renderer por pantalla, páginas de una en una
 * (PdfRenderer no admite hilos simultáneos) y una caché pequeña en memoria.
 */
class MiniaturasPdf(private val context: Context, private val uri: Uri) {
    private val candado = Mutex()
    private var descriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    // ~40 miniaturas de 240 px de ancho: unos 10 MB como máximo.
    private val cache = object : LruCache<Int, Bitmap>(10 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
    }

    suspend fun paginas(): Int = candado.withLock {
        withContext(Dispatchers.IO) { abrir()?.pageCount ?: 0 }
    }

    suspend fun miniatura(indice: Int): Bitmap? {
        cache.get(indice)?.let { return it }
        return candado.withLock {
            cache.get(indice) ?: withContext(Dispatchers.IO) {
                runCatching {
                    val r = abrir() ?: return@runCatching null
                    r.openPage(indice).use { pagina ->
                        val ancho = 240
                        val alto = (ancho.toFloat() * pagina.height / pagina.width).toInt().coerceIn(1, 480)
                        Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888).also { mapa ->
                            mapa.eraseColor(ColorAndroid.WHITE)
                            pagina.render(mapa, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            cache.put(indice, mapa)
                        }
                    }
                }.getOrNull()
            }
        }
    }

    private fun abrir(): PdfRenderer? {
        renderer?.let { return it }
        val fd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull() ?: return null
        return runCatching { PdfRenderer(fd) }
            .onSuccess { descriptor = fd; renderer = it }
            .onFailure { runCatching { fd.close() } }
            .getOrNull()
    }

    fun cerrar() {
        runCatching { renderer?.close() }
        runCatching { descriptor?.close() }
        renderer = null
        descriptor = null
        cache.evictAll()
    }
}

@Composable
private fun rememberMiniaturas(uri: String): MiniaturasPdf {
    val contexto = LocalContext.current
    val miniaturas = remember(uri) { MiniaturasPdf(contexto.applicationContext, Uri.parse(uri)) }
    DisposableEffect(miniaturas) { onDispose { miniaturas.cerrar() } }
    return miniaturas
}

@Composable
private fun rememberTotalPaginas(miniaturas: MiniaturasPdf): Int? {
    val total by produceState<Int?>(initialValue = null, miniaturas) { value = miniaturas.paginas() }
    return total
}

@Composable
private fun Miniatura(miniaturas: MiniaturasPdf, indice: Int, modifier: Modifier = Modifier) {
    val mapa by produceState<Bitmap?>(initialValue = null, miniaturas, indice) { value = miniaturas.miniatura(indice) }
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        val imagen = mapa
        if (imagen == null) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = PrimaryDark)
        } else {
            Image(
                bitmap = imagen.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun NumeroPagina(numero: Int, modifier: Modifier = Modifier) {
    Text(
        "$numero",
        color = Color.White,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        modifier = modifier
            .padding(5.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Navy.copy(alpha = 0.82f))
            .padding(horizontal = 6.dp, vertical = 1.dp)
    )
}

/** Cuadrícula para marcar páginas a eliminar (toque para marcar o desmarcar). */
@Composable
fun SelectorPaginasEliminar(uri: String, marcadas: Set<Int>, onCambia: (Set<Int>) -> Unit) {
    val miniaturas = rememberMiniaturas(uri)
    val total = rememberTotalPaginas(miniaturas)
    when (total) {
        null -> Cargando()
        0 -> Aviso("No se pudo leer el PDF para mostrar sus páginas. Escribe los números abajo.")
        else -> {
            Text(
                if (marcadas.isEmpty()) "Toca las páginas que quieres quitar."
                else "${marcadas.size} de $total página(s) marcada(s) para quitar.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 92.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(total) { indice ->
                    val numero = indice + 1
                    val marcada = numero in marcadas
                    val escala by animateFloatAsState(if (marcada) 0.92f else 1f, spring(dampingRatio = 0.55f), label = "marca")
                    val borde by animateColorAsState(if (marcada) MaterialTheme.colorScheme.error else Border, label = "borde")
                    Box(
                        Modifier
                            .graphicsLayer { scaleX = escala; scaleY = escala }
                            .border(if (marcada) 2.dp else 1.dp, borde, RoundedCornerShape(10.dp))
                            .toggleable(value = marcada, role = Role.Checkbox) { activa ->
                                onCambia(if (activa) marcadas + numero else marcadas - numero)
                            }
                            .semantics {
                                contentDescription = "Página $numero"
                                stateDescription = if (marcada) "se eliminará" else "se conserva"
                            }
                    ) {
                        Miniatura(miniaturas, indice, Modifier.graphicsLayer { alpha = if (marcada) 0.45f else 1f })
                        NumeroPagina(numero, Modifier.align(Alignment.TopStart))
                        if (marcada) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cuadrícula para reordenar: cada página tiene flechas para moverla antes o
 * después (funciona igual con TalkBack). Se muestra el orden final en vivo.
 */
@Composable
fun SelectorPaginasReordenar(uri: String, orden: List<Int>, onCambia: (List<Int>) -> Unit) {
    val miniaturas = rememberMiniaturas(uri)
    val total = rememberTotalPaginas(miniaturas)
    when (total) {
        null -> Cargando()
        0 -> Aviso("No se pudo leer el PDF para mostrar sus páginas. Escribe el orden abajo.")
        else -> {
            // Orden actual completo: lo elegido primero y lo demás después, en su sitio.
            val actual = remember(orden, total) {
                val validas = orden.filter { it in 1..total }.distinct()
                validas + (1..total).filterNot { it in validas }
            }
            Text(
                "Usa las flechas para mover cada página. Las páginas quedan en este orden.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 100.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(actual, key = { _, pagina -> pagina }) { posicion, pagina ->
                    Column(
                        Modifier
                            .animateItem()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryLight.copy(alpha = 0.6f))
                            .padding(4.dp)
                    ) {
                        Box(Modifier.semantics { contentDescription = "Página $pagina, posición ${posicion + 1}" }) {
                            Miniatura(miniaturas, pagina - 1)
                            NumeroPagina(pagina, Modifier.align(Alignment.TopStart))
                        }
                        Row(
                            Modifier.fillMaxWidth().height(48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onCambia(mover(actual, posicion, posicion - 1)) },
                                enabled = posicion > 0
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mover página $pagina antes", tint = PrimaryDark)
                            }
                            Text("${posicion + 1}", style = MaterialTheme.typography.labelLarge, color = PrimaryDark)
                            IconButton(
                                onClick = { onCambia(mover(actual, posicion, posicion + 1)) },
                                enabled = posicion < actual.lastIndex
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mover página $pagina después", tint = PrimaryDark)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun mover(lista: List<Int>, desde: Int, hacia: Int): List<Int> {
    if (desde !in lista.indices || hacia !in lista.indices) return lista
    return lista.toMutableList().apply { add(hacia, removeAt(desde)) }
}

/** "2,3,4,7" → "2-4,7": lo que se escribe en el campo de rangos. */
internal fun aRangos(paginas: Collection<Int>): String {
    val ordenadas = paginas.toSortedSet().toList()
    if (ordenadas.isEmpty()) return ""
    val partes = mutableListOf<String>()
    var inicio = ordenadas.first()
    var anterior = inicio
    for (n in ordenadas.drop(1) + Int.MIN_VALUE) {
        if (n == anterior + 1) {
            anterior = n
            continue
        }
        partes += if (inicio == anterior) "$inicio" else "$inicio-$anterior"
        inicio = n
        anterior = n
    }
    return partes.joinToString(",")
}

@Composable
private fun Cargando() {
    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(28.dp), color = PrimaryDark)
    }
}

@Composable
private fun Aviso(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = TextMuted)
}
