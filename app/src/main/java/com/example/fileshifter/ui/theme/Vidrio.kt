package com.example.fileshifter.ui.theme

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay

/*
 * Liquid Glass de FileShifter.
 *
 * Tres capas, como el vidrio real:
 *  1. Lo que hay detrás, desenfocado (Haze, Android 12+) o un relleno más opaco
 *     en teléfonos anteriores.
 *  2. Un tinte con la identidad de la marca (blanco frío o azul marino).
 *  3. Luz: un brillo superior y un borde especular que se enciende arriba a la
 *     izquierda y se apaga abajo a la derecha.
 *
 * Todo se dibuja con drawWithCache: los pinceles y contornos se crean una vez
 * por tamaño, no en cada fotograma.
 */

/** Estado de desenfoque de la pantalla actual: las barras de vidrio lo leen. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/** Hay desenfoque real del fondo (RenderEffect existe desde Android 12). */
val desenfoqueDisponible: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

val FormaVidrio = RoundedCornerShape(22.dp)

/**
 * Fondo de la app: base fría con tres manchas de luz en celeste, azul marino y
 * turquesa.
 *
 * Rendimiento: antes se pintaban 4 degradados de pantalla completa en CADA
 * fotograma (mucho sobrepintado en GPUs de gama media). Ahora se pinta una vez
 * por tamaño en una imagen a 1/6 de resolución y solo se escala: como es todo
 * degradado suave, se ve igual y cuesta un único pase.
 */
fun Modifier.fondoLiquido(): Modifier = drawWithCache {
    val ancho = size.width
    val alto = size.height
    if (ancho <= 0f || alto <= 0f) return@drawWithCache onDrawBehind { }
    val escala = 1f / 6f
    val w = (ancho * escala).toInt().coerceAtLeast(1)
    val h = (alto * escala).toInt().coerceAtLeast(1)
    val mapa = androidx.compose.ui.graphics.ImageBitmap(w, h)
    val lienzo = androidx.compose.ui.graphics.Canvas(mapa)
    val pintura = androidx.compose.ui.graphics.Paint()
    fun pintar(pincel: Brush) {
        pincel.applyTo(androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat()), pintura, 1f)
        lienzo.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pintura)
    }
    fun mancha(color: Color, cx: Float, cy: Float, radio: Float) =
        Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = Offset(w * cx, h * cy), radius = w * radio)
    pintar(Brush.verticalGradient(listOf(Color(0xFFF5FAFE), Color(0xFFEAF3FA), Color(0xFFF2F7FB)), endY = h.toFloat()))
    pintar(mancha(Primary.copy(alpha = 0.30f), 0.92f, 0.06f, 0.85f))
    pintar(mancha(Navy.copy(alpha = 0.14f), 0.02f, 0.42f, 0.80f))
    pintar(mancha(Aqua.copy(alpha = 0.26f), 0.80f, 0.88f, 0.75f))
    val destino = IntSize(ancho.roundToInt(), alto.roundToInt())
    onDrawBehind {
        drawImage(mapa, dstSize = destino, filterQuality = FilterQuality.Low)
    }
}

/**
 * Sombra difusa azulada que se dibuja solo FUERA de la forma, para que no
 * ensucie el vidrio translúcido.
 *
 * Rendimiento: el desenfoque se calcula UNA vez por tamaño, en un mapa de
 * alfa a 1/4 de resolución (unos 50 KB por tarjeta), y luego solo se dibuja esa
 * imagen escalada. Antes se recalculaba el desenfoque en cada fotograma.
 */
fun Modifier.sombraSuave(
    forma: Shape,
    color: Color = SombraVidrio,
    radio: Dp = 16.dp,
    desplazamientoY: Dp = 6.dp
): Modifier = drawWithCache {
    if (size.width <= 0f || size.height <= 0f) return@drawWithCache onDrawBehind { }
    val contorno = Path().apply { addOutline(forma.createOutline(size, layoutDirection, this@drawWithCache)) }
    val r = radio.toPx()
    val dy = desplazamientoY.toPx()
    val escala = 0.25f
    val margen = r * 2f
    val ancho = ((size.width + margen * 2f) * escala).toInt().coerceAtLeast(1)
    val alto = ((size.height + margen * 2f) * escala).toInt().coerceAtLeast(1)
    val mapa = android.graphics.Bitmap.createBitmap(ancho, alto, android.graphics.Bitmap.Config.ALPHA_8)
    android.graphics.Canvas(mapa).apply {
        scale(escala, escala)
        translate(margen, margen)
        drawPath(
            contorno.asAndroidPath(),
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                maskFilter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL)
            }
        )
    }
    val imagen = mapa.asImageBitmap()
    val destino = IntSize((ancho / escala).roundToInt(), (alto / escala).roundToInt())
    val origen = IntOffset((-margen).roundToInt(), (-margen + dy).roundToInt())
    val tinte = ColorFilter.tint(color, BlendMode.SrcIn)
    onDrawBehind {
        clipPath(contorno, ClipOp.Difference) {
            drawImage(
                image = imagen,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(ancho, alto),
                dstOffset = origen,
                dstSize = destino,
                colorFilter = tinte,
                filterQuality = FilterQuality.Low
            )
        }
    }
}

/**
 * Brillo del vidrio: velo superior y borde especular. Va encima del relleno y
 * debajo del contenido (el texto nunca queda lavado).
 */
fun Modifier.brilloVidrio(
    forma: Shape,
    intensidad: Float = 1f,
    grosorBorde: Dp = 1.2.dp
): Modifier = drawWithCache {
    val contorno = forma.createOutline(size, layoutDirection, this)
    val velo = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.50f * intensidad),
        0.45f to Color.White.copy(alpha = 0.06f * intensidad),
        1f to Color.White.copy(alpha = 0f)
    )
    val borde = Brush.linearGradient(
        0f to BrilloBorde.copy(alpha = BrilloBorde.alpha * intensidad),
        0.45f to BrilloBordeTenue,
        1f to Primary.copy(alpha = 0.22f * intensidad),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    val trazo = Stroke(width = grosorBorde.toPx())
    onDrawWithContent {
        drawOutline(contorno, velo)
        drawContent()
        drawOutline(contorno, borde, style = trazo)
    }
}

/** Solo el borde especular (el velo ya va dentro del relleno de [vidrio]). */
fun Modifier.bordeVidrio(forma: Shape, intensidad: Float = 1f, grosorBorde: Dp = 1.2.dp): Modifier = drawWithCache {
    val contorno = forma.createOutline(size, layoutDirection, this)
    val borde = Brush.linearGradient(
        0f to BrilloBorde.copy(alpha = BrilloBorde.alpha * intensidad),
        0.45f to BrilloBordeTenue,
        1f to Primary.copy(alpha = 0.22f * intensidad),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    val trazo = Stroke(width = grosorBorde.toPx())
    onDrawWithContent {
        drawContent()
        drawOutline(contorno, borde, style = trazo)
    }
}

/** Superficie de vidrio claro para tarjetas, campos y chips. */
fun Modifier.vidrio(
    forma: Shape = FormaVidrio,
    relleno: Color = VidrioClaro,
    sombra: Boolean = true,
    intensidad: Float = 1f
): Modifier = this
    .then(if (sombra) Modifier.sombraSuave(forma) else Modifier)
    .clip(forma)
    // Relleno y velo de luz en UN solo degradado (antes eran dos capas por tarjeta).
    .drawWithCache {
        val contorno = forma.createOutline(size, layoutDirection, this)
        val luz = Color.White
        fun mezcla(a: Float) = Color(
            red = relleno.red + (luz.red - relleno.red) * a,
            green = relleno.green + (luz.green - relleno.green) * a,
            blue = relleno.blue + (luz.blue - relleno.blue) * a,
            alpha = (relleno.alpha + (1f - relleno.alpha) * a).coerceIn(0f, 1f)
        )
        val cuerpo = Brush.verticalGradient(
            0f to mezcla(0.50f * intensidad),
            0.45f to mezcla(0.06f * intensidad),
            1f to relleno
        )
        onDrawBehind { drawOutline(contorno, cuerpo) }
    }
    .bordeVidrio(forma, intensidad)

/**
 * Vidrio que desenfoca lo que pasa por detrás (barras). Sin Haze disponible usa
 * el relleno sólido, así nunca queda texto ilegible.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun Modifier.vidrioDesenfocado(
    forma: Shape,
    tinte: Color,
    tinteSolido: Color,
    radio: Dp = 26.dp,
    intensidadBrillo: Float = 1f
): Modifier {
    val estado = LocalHaze.current
    val base = this.clip(forma)
    val conDesenfoque = if (estado != null) {
        base.hazeEffect(
            state = estado,
            style = HazeStyle(
                backgroundColor = Background,
                tint = HazeTint(tinte),
                blurRadius = radio,
                noiseFactor = 0.04f,
                fallbackTint = HazeTint(tinteSolido)
            )
        ) {
            // Desenfoca una copia reducida: mismo aspecto, mucho menos trabajo de GPU.
            inputScale = HazeInputScale.Auto
        }
    } else {
        base.drawBehind { drawRect(tinteSolido) }
    }
    return conDesenfoque.brilloVidrio(forma, intensidadBrillo)
}

/**
 * true si la persona activó "Quitar animaciones" en Accesibilidad (escala de
 * animación en 0). Las animaciones decorativas se omiten; las de estado (un
 * color que cambia) siguen, porque Compose ya las acorta a cero.
 */
@Composable
fun animacionesReducidas(): Boolean {
    val contexto = androidx.compose.ui.platform.LocalContext.current
    return remember {
        android.provider.Settings.Global.getFloat(
            contexto.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        ) == 0f
    }
}

/** Botones y tarjetas se "hunden" un poco al tocarlos, con un rebote de resorte. */
@Composable
fun Modifier.escalaAlPresionar(interaccion: InteractionSource, escala: Float = 0.96f): Modifier {
    val presionado by interaccion.collectIsPressedAsState()
    val valor by animateFloatAsState(
        targetValue = if (presionado) escala else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "presion"
    )
    return graphicsLayer {
        scaleX = valor
        scaleY = valor
    }
}

/**
 * Entrada escalonada (sube y aparece). Solo se reproduce la primera vez que se
 * muestra la pantalla; al volver atrás los elementos ya están en su sitio.
 */
@Composable
fun Modifier.aparecer(indice: Int, clave: String = ""): Modifier {
    val mostrado = rememberSaveable(clave) { booleanArrayOf(false) }
    val reducidas = animacionesReducidas()
    val progreso = remember(clave) { Animatable(if (mostrado[0] || reducidas) 1f else 0f) }
    val desplazamiento = with(LocalDensity.current) { 14.dp.toPx() }
    LaunchedEffect(clave) {
        if (progreso.value < 1f) {
            delay(28L * indice.coerceAtMost(14))
            progreso.animateTo(1f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
        }
        mostrado[0] = true
    }
    return graphicsLayer {
        val p = progreso.value
        alpha = p
        translationY = (1f - p) * desplazamiento
        val s = 0.97f + 0.03f * p
        scaleX = s
        scaleY = s
    }
}
