package com.example.fileshifter.presentation.common

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.fileshifter.R
import com.example.fileshifter.data.source.Archivos
import com.example.fileshifter.domain.model.ResultadoConversion
import com.example.fileshifter.navigation.Screen
import com.example.fileshifter.presentation.settings.SettingsViewModel
import com.example.fileshifter.presentation.visor.VisorActivity
import com.example.fileshifter.ui.theme.Border
import com.example.fileshifter.ui.theme.LocalHaze
import com.example.fileshifter.ui.theme.Navy
import com.example.fileshifter.ui.theme.Primary
import com.example.fileshifter.ui.theme.PrimaryDark
import com.example.fileshifter.ui.theme.PrimaryGlow
import com.example.fileshifter.ui.theme.PrimaryLight
import com.example.fileshifter.ui.theme.SurfaceMuted
import com.example.fileshifter.ui.theme.TextMuted
import com.example.fileshifter.ui.theme.TextPrimary
import com.example.fileshifter.ui.theme.TextSecondary
import com.example.fileshifter.ui.theme.VidrioClaro
import com.example.fileshifter.ui.theme.VidrioClaroSolido
import com.example.fileshifter.ui.theme.VidrioNavy
import com.example.fileshifter.ui.theme.VidrioNavySolido
import com.example.fileshifter.ui.theme.aparecer
import com.example.fileshifter.ui.theme.brilloVidrio
import com.example.fileshifter.ui.theme.escalaAlPresionar
import com.example.fileshifter.ui.theme.fondoLiquido
import com.example.fileshifter.ui.theme.sombraSuave
import com.example.fileshifter.ui.theme.vidrio
import com.example.fileshifter.ui.theme.vidrioDesenfocado
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val ALTO_BARRA = 64.dp
private val ALTO_BARRA_INFERIOR = 66.dp
private val FormaBarraSuperior = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
private val FormaBoton = RoundedCornerShape(18.dp)

// ===================================================================== estructura

@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    mostrarLogo: Boolean = false,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    Box(
        Modifier
            .fillMaxWidth()
            .sombraSuave(FormaBarraSuperior, color = Navy.copy(alpha = 0.28f), radio = 18.dp, desplazamientoY = 5.dp)
            .vidrioDesenfocado(FormaBarraSuperior, tinte = VidrioNavy, tinteSolido = VidrioNavySolido, intensidadBrillo = 0.45f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(ALTO_BARRA)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onVolver != null) {
                BotonCircularVidrio(
                    icono = Icons.AutoMirrored.Filled.ArrowBack,
                    descripcion = "Volver",
                    onClick = onVolver
                )
                Spacer(Modifier.width(11.dp))
            }
            if (mostrarLogo) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .brilloVidrio(RoundedCornerShape(12.dp), intensidad = 0.6f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_logo_blanco),
                        contentDescription = "FileShifter",
                        tint = Color.White,
                        modifier = Modifier.padding(5.dp).size(30.dp)
                    )
                }
                Spacer(Modifier.width(11.dp))
            }
            Text(
                text = titulo,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            acciones()
        }
    }
}

/** Botón redondo de vidrio sobre la barra azul (volver, acciones). */
@Composable
fun BotonCircularVidrio(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        interactionSource = interaccion,
        modifier = Modifier
            .size(48.dp)
            .escalaAlPresionar(interaccion, 0.9f)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .brilloVidrio(CircleShape, intensidad = 0.6f)
    ) {
        Icon(icono, contentDescription = descripcion, tint = Color.White)
    }
}

/**
 * Estructura de todas las pantallas: fondo líquido, contenido y barras de vidrio
 * que flotan encima y desenfocan lo que pasa por detrás.
 *
 * El [PaddingValues] que recibe [contenido] deja libre el espacio de las barras.
 */
@Composable
fun PantallaBase(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    mostrarLogo: Boolean = false,
    acciones: @Composable RowScope.() -> Unit = {},
    barraInferior: (@Composable () -> Unit)? = null,
    /**
     * false en pantallas con cámara: el desenfoque no debe capturar la vista
     * previa (es una superficie del sistema) y las barras usan vidrio sólido.
     */
    desenfoque: Boolean = true,
    contenido: @Composable (PaddingValues) -> Unit
) {
    SistemaBarras(iconosOscuros = false)
    val haze = if (desenfoque) rememberHazeState() else null
    val arriba = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + ALTO_BARRA
    val abajo = if (barraInferior != null) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + ALTO_BARRA_INFERIOR + 20.dp
    } else 0.dp

    CompositionLocalProvider(LocalHaze provides haze) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (haze != null) Modifier.hazeSource(haze) else Modifier)
                    .fondoLiquido()
            ) {
                contenido(PaddingValues(top = arriba, bottom = abajo))
            }
            Box(Modifier.align(Alignment.TopCenter)) {
                BarraSuperior(titulo = titulo, onVolver = onVolver, mostrarLogo = mostrarLogo, acciones = acciones)
            }
            if (barraInferior != null) {
                Box(Modifier.align(Alignment.BottomCenter)) { barraInferior() }
            }
        }
    }
}

@Composable
fun ContenidoResponsive(
    modifier: Modifier = Modifier,
    anchoMax: Dp = 620.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = anchoMax).fillMaxWidth(),
            content = content
        )
    }
}

// ===================================================================== tiras y pasos

/** Píldora de vidrio con datos clave bajo la barra superior. */
@Composable
fun TiraInfo(partes: List<Pair<String, Boolean>>) {
    ContenidoResponsive {
        Row(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .fillMaxWidth()
                .vidrio(RoundedCornerShape(16.dp), relleno = Color.White.copy(alpha = 0.55f), sombra = false, intensidad = 0.8f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(Brush.linearGradient(listOf(PrimaryGlow, Primary)), CircleShape)
            )
            partes.forEachIndexed { indice, (texto, destacado) ->
                if (indice > 0) Text("·", color = TextMuted, fontSize = 13.sp)
                Text(
                    text = texto,
                    color = if (destacado) PrimaryDark else TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (destacado) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun Migas(partes: List<String>) {
    ContenidoResponsive {
        Row(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .fillMaxWidth()
                .vidrio(RoundedCornerShape(16.dp), relleno = Color.White.copy(alpha = 0.55f), sombra = false, intensidad = 0.8f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            partes.forEachIndexed { indice, texto ->
                if (indice > 0) Text("›", color = TextMuted, modifier = Modifier.padding(horizontal = 8.dp))
                Text(
                    text = texto,
                    color = if (indice == partes.lastIndex) PrimaryDark else TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (indice == partes.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Pasos numerados; el paso activo se "enciende" con una transición suave. */
@Composable
fun Pasos(pasos: List<String>, actual: Int) {
    ContenidoResponsive {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pasos.forEachIndexed { indice, texto ->
                val numero = indice + 1
                val activo = numero <= actual
                val fondo by animateColorAsState(if (activo) Primary else Color.White.copy(alpha = 0.7f), tween(300), label = "paso")
                val escala by animateFloatAsState(
                    if (numero == actual) 1.08f else 1f,
                    spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
                    label = "pasoEscala"
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { scaleX = escala; scaleY = escala }
                        .clip(CircleShape)
                        .background(fondo)
                        .brilloVidrio(CircleShape, intensidad = if (activo) 0.6f else 1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$numero",
                        color = if (activo) Color.White else TextMuted,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    text = texto,
                    color = if (numero == actual) PrimaryDark else TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (numero == actual) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
                if (indice < pasos.lastIndex) {
                    val relleno by animateFloatAsState(if (numero < actual) 1f else 0f, tween(400), label = "linea")
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(Border)
                            .drawWithContent {
                                drawRect(Primary, size = size.copy(width = size.width * relleno))
                            }
                    )
                }
            }
        }
    }
}

// ===================================================================== superficies

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .vidrio()
            .padding(padding),
        content = content
    )
}

@Composable
fun EncabezadoSeccion(
    titulo: String,
    accion: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            titulo,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        if (accion != null) {
            if (onAccion != null) {
                TextButton(onClick = onAccion) {
                    Text(accion, color = PrimaryDark, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text(
                    accion,
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
    }
}

/** Icono dentro de una gota de vidrio teñida. */
@Composable
fun ChipIcono(
    icono: ImageVector,
    modifier: Modifier = Modifier,
    tamano: Dp = 46.dp,
    fondo: Color = PrimaryLight,
    tinte: Color = Primary
) {
    val forma = RoundedCornerShape(tamano * 0.32f)
    Box(
        modifier
            .size(tamano)
            .clip(forma)
            .background(Brush.linearGradient(listOf(fondo, fondo.copy(alpha = 0.55f))))
            .brilloVidrio(forma, intensidad = 0.9f),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = null, tint = tinte, modifier = Modifier.size(tamano * 0.52f))
    }
}

@Composable
fun BotonPrincipal(
    texto: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interaccion = remember { MutableInteractionSource() }
    val fondo = if (enabled) {
        Modifier
            .sombraSuave(FormaBoton, color = Primary.copy(alpha = 0.38f), radio = 14.dp, desplazamientoY = 6.dp)
            .clip(FormaBoton)
            .background(Brush.verticalGradient(listOf(PrimaryGlow, Primary, PrimaryDark.copy(alpha = 0.95f))))
            .brilloVidrio(FormaBoton, intensidad = 0.75f)
    } else {
        Modifier.vidrio(FormaBoton, relleno = SurfaceMuted.copy(alpha = 0.8f), sombra = false)
    }
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaccion,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .escalaAlPresionar(interaccion)
            .then(fondo),
        shape = FormaBoton,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = TextMuted
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
    ) {
        Text(texto, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
    }
}

@Composable
fun BotonSecundario(
    texto: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaccion = remember { MutableInteractionSource() }
    androidx.compose.material3.Button(
        onClick = onClick,
        interactionSource = interaccion,
        modifier = modifier
            .height(54.dp)
            .escalaAlPresionar(interaccion)
            .vidrio(FormaBoton, relleno = Color.White.copy(alpha = 0.66f)),
        shape = FormaBoton,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Navy
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
    ) {
        Text(texto, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun EtiquetaTipo(texto: String) {
    Text(
        texto,
        color = PrimaryDark,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(PrimaryLight.copy(alpha = 0.85f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/** Campo de texto de vidrio; al enfocarlo el borde se ilumina en celeste. */
@Composable
fun CampoTexto(
    valor: String,
    onCambia: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    singleLine: Boolean = false,
    placeholder: String = "Escribe aquí…",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val luz by animateFloatAsState(if (enfocado) 1f else 0f, tween(220), label = "foco")
    val forma = RoundedCornerShape(16.dp)
    val foco = remember { FocusRequester() }
    Column(
        modifier
            .fillMaxWidth()
            .vidrio(forma, relleno = Color.White.copy(alpha = 0.74f), sombra = false)
            // Tocar cualquier parte del recuadro (también la etiqueta) enfoca el campo.
            .clickable(interactionSource = null, indication = null) { foco.requestFocus() }
            .drawWithContent {
                drawContent()
                if (luz > 0f) {
                    val r = 16.dp.toPx()
                    drawRoundRect(
                        color = Primary.copy(alpha = 0.85f * luz),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            etiqueta.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (enfocado) PrimaryDark else TextSecondary
        )
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth()) {
            if (valor.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = TextMuted)
            }
            BasicTextField(
                value = valor,
                onValueChange = onCambia,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                singleLine = singleLine,
                minLines = minLines,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interaccion,
                cursorBrush = SolidColor(Primary),
                modifier = Modifier.fillMaxWidth().focusRequester(foco)
            )
        }
    }
}

@Composable
fun MenuTresPuntos(contenido: @Composable ColumnScope.() -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones", tint = TextSecondary)
        }
        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = VidrioClaroSolido
        ) {
            Column {
                CompositionLocalProvider(LocalCerrarMenu provides { abierto = false }) { contenido() }
            }
        }
    }
}

private val LocalCerrarMenu = androidx.compose.runtime.compositionLocalOf<() -> Unit> { {} }

@Composable
fun OpcionMenu(texto: String, onClick: () -> Unit) {
    val cerrar = LocalCerrarMenu.current
    DropdownMenuItem(text = { Text(texto) }, onClick = {
        cerrar()
        onClick()
    })
}

@Composable
fun FilaArchivo(
    nombre: String,
    detalle: String,
    icono: ImageVector,
    onQuitar: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    etiqueta: String? = null
) {
    val clicable = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clicable)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChipIcono(icono, tamano = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                nombre,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (etiqueta != null) {
                    EtiquetaTipo(etiqueta)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onQuitar != null) {
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onQuitar,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.6f))
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Quitar archivo",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ===================================================================== barra inferior

/** Recuerda la pestaña anterior para que la burbuja "viaje" al cambiar de pantalla. */
private object MemoriaBarra {
    var ultimoIndice = 0
}

private data class Pestana(val texto: String, val icono: ImageVector, val ruta: String)

private val PESTANAS = listOf(
    Pestana("Inicio", Icons.Filled.Home, Screen.Home.route),
    Pestana("Editar", Icons.Filled.Edit, Screen.EditPicker.route),
    Pestana("Escanear", Icons.Filled.DocumentScanner, Screen.Scanner.route),
    Pestana("QR", Icons.Filled.QrCode, Screen.Qr.route),
    Pestana("Historial", Icons.Filled.History, Screen.History.route)
)

/**
 * Barra de pestañas flotante de vidrio. La pestaña activa se marca con una gota
 * que se desliza con un resorte y se estira según su velocidad, como un líquido.
 */
@Composable
fun BarraInferior(navController: NavController, rutaActual: String) {
    val indice = PESTANAS.indexOfFirst { pestana ->
        when (pestana.ruta) {
            Screen.EditPicker.route -> rutaActual.startsWith("edit")
            else -> rutaActual == pestana.ruta
        }
    }.coerceAtLeast(0)

    val posicion = remember { Animatable(MemoriaBarra.ultimoIndice.toFloat()) }
    LaunchedEffect(indice) {
        MemoriaBarra.ultimoIndice = indice
        posicion.animateTo(indice.toFloat(), spring(dampingRatio = 0.62f, stiffness = 340f))
    }
    val forma = RoundedCornerShape(33.dp)

    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(ALTO_BARRA_INFERIOR)
                .sombraSuave(forma, radio = 20.dp, desplazamientoY = 8.dp)
                .vidrioDesenfocado(forma, tinte = VidrioClaro, tinteSolido = VidrioClaroSolido)
        ) {
            val anchoPestana = maxWidth / PESTANAS.size
            val formaGota = RoundedCornerShape(28.dp)
            // Gota líquida: se estira en horizontal mientras viaja y recupera su forma al llegar.
            Box(
                Modifier
                    .offset { IntOffset((posicion.value * anchoPestana.toPx()).roundToInt(), 0) }
                    .width(anchoPestana)
                    .fillMaxHeight()
                    .padding(5.dp)
                    .graphicsLayer {
                        val estiramiento = 1f + (abs(posicion.velocity) * 0.06f).coerceAtMost(0.42f)
                        scaleX = estiramiento
                        scaleY = 1f / sqrt(estiramiento)
                    }
                    .clip(formaGota)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), PrimaryLight.copy(alpha = 0.9f))))
                    .brilloVidrio(formaGota)
            )
            Row(Modifier.fillMaxSize()) {
                PESTANAS.forEachIndexed { i, pestana ->
                    val activa = i == indice
                    val color by animateColorAsState(if (activa) PrimaryDark else TextMuted, tween(250), label = "tab")
                    val escala by animateFloatAsState(
                        if (activa) 1.1f else 1f,
                        spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow),
                        label = "tabEscala"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = activa,
                                onClick = { if (!activa) navController.navegarA(pestana.ruta) },
                                role = Role.Tab,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            pestana.icono,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer { scaleX = escala; scaleY = escala }
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            pestana.texto,
                            color = color,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (activa) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

fun NavController.navegarA(ruta: String) {
    navigate(ruta) {
        launchSingleTop = true
        popUpTo(Screen.Home.route) { saveState = true }
        restoreState = true
    }
}

// ===================================================================== resultado

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarjetaResultado(
    resultado: ResultadoConversion,
    onValidar: (() -> Unit)? = null,
    onInicio: (() -> Unit)? = null,
    onCorregir: (() -> Unit)? = null,
    onEntrega: (() -> Unit)? = null
) {
    val contexto = LocalContext.current
    val ajustesEstado by appViewModel {
        SettingsViewModel(it.ajustesRepository, it.historialRepository, it.carpetaSalida)
    }.estado.collectAsStateWithLifecycle()
    val ajustes = ajustesEstado.ajustes
    val mostrarCorrector = onCorregir != null && ajustes.sugerirCorrector && !ajustes.noPreguntarMas
    val mostrarEntrega = onEntrega != null && ajustes.sugerirEntrega && !ajustes.noPreguntarMas
    val mostrarValidador = onValidar != null && ajustes.sugerirValidador && !ajustes.noPreguntarMas

    // El icono "salta" al aparecer el resultado.
    val pop = remember(resultado) { Animatable(0.6f) }
    LaunchedEffect(resultado) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) }

    Tarjeta(Modifier.aparecer(0, clave = resultado.mensaje)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChipIcono(
                icono = if (resultado.exito) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                tamano = 42.dp,
                fondo = if (resultado.exito) PrimaryLight else MaterialTheme.colorScheme.errorContainer,
                tinte = if (resultado.exito) Primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (resultado.exito) "Listo" else "No se pudo completar",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    resultado.mensaje,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
        resultado.archivos.take(4).forEach { ruta ->
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    File(ruta).name,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { VisorActivity.abrir(contexto, ruta, File(ruta).name) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ver", color = PrimaryDark)
                }
            }
        }
        if (resultado.archivos.size > 4) {
            Text(
                "y ${resultado.archivos.size - 4} más en el historial",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (resultado.archivos.isNotEmpty()) {
                AccionResultado("Abrir") { abrirArchivo(contexto, resultado.archivos.first()) }
                AccionResultado("Compartir") { compartirArchivo(contexto, resultado.archivos.first()) }
            }
            if (mostrarCorrector) AccionResultado("Corregir", onClick = onCorregir!!)
            if (mostrarEntrega) AccionResultado("Entrega", onClick = onEntrega!!)
            if (mostrarValidador) AccionResultado("Validar", onClick = onValidar!!)
            if (onInicio != null) AccionResultado("Inicio", destacada = false, onClick = onInicio)
        }
    }
}

@Composable
private fun AccionResultado(texto: String, destacada: Boolean = true, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
    ) { Text(texto, color = if (destacada) PrimaryDark else TextMuted) }
}

fun compartirArchivo(context: Context, ruta: String) {
    runCatching {
        val uri = Archivos.uriCompartir(context, ruta)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = Archivos.mimeDe(ruta)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir archivo"))
    }
}

fun abrirArchivo(context: Context, ruta: String) {
    runCatching {
        val uri = Archivos.uriCompartir(context, ruta)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, Archivos.mimeDe(ruta))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Abrir archivo"))
    }
}

/** Panel de vidrio para la acción principal al pie de la pantalla. */
@Composable
fun BarraAccion(content: @Composable () -> Unit) {
    val forma = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .sombraSuave(forma, radio = 18.dp, desplazamientoY = (-4).dp)
            .vidrioDesenfocado(forma, tinte = VidrioClaro, tinteSolido = VidrioClaroSolido)
    ) {
        content()
    }
}
