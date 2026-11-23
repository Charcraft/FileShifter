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
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * turquesa. Es estático (no se anima) para que el desenfoque no se recalcule.
 */
fun Modifier.fondoLiquido(): Modifier = drawWithCache {
    val ancho = size.width
    val alto = size.height
    val base = Brush.verticalGradient(listOf(Color(0xFFF5FAFE), Color(0xFFEAF3FA), Color(0xFFF2F7FB)))
    fun mancha(color: Color, centro: Offset, radio: Float) =
        Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = centro, radius = radio)
    val celeste = mancha(Primary.copy(alpha = 0.30f), Offset(ancho * 0.92f, alto * 0.06f), ancho * 0.85f)
    val marino = mancha(Navy.copy(alpha = 0.14f), Offset(ancho * 0.02f, alto * 0.42f), ancho * 0.80f)
    val aqua = mancha(Aqua.copy(alpha = 0.26f), Offset(ancho * 0.80f, alto * 0.88f), ancho * 0.75f)
    onDrawBehind {
        drawRect(base)
        drawRect(celeste)
        drawRect(marino)
        drawRect(aqua)
    }
}

/**
 * Sombra difusa azulada que se dibuja solo FUERA de la forma, para que no
 * ensucie el vidrio translúcido. Android 8.1 o anterior la omite.
 */
fun Modifier.sombraSuave(
    forma: Shape,
    color: Color = SombraVidrio,
    radio: Dp = 16.dp,
    desplazamientoY: Dp = 6.dp
): Modifier = drawWithCache {
    val contorno = Path().apply { addOutline(forma.createOutline(size, layoutDirection, this@drawWithCache)) }
    val pincel = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.argb(
            (color.alpha * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()
        )
        maskFilter = BlurMaskFilter(radio.toPx(), BlurMaskFilter.Blur.NORMAL)
    }
    val dy = desplazamientoY.toPx()
    val caminoNativo = contorno.asAndroidPath()
    onDrawBehind {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@onDrawBehind
        drawIntoCanvas { lienzo ->
            lienzo.save()
            lienzo.clipPath(contorno, ClipOp.Difference)
            lienzo.nativeCanvas.translate(0f, dy)
            lienzo.nativeCanvas.drawPath(caminoNativo, pincel)
            lienzo.restore()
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

/** Superficie de vidrio claro para tarjetas, campos y chips. */
fun Modifier.vidrio(
    forma: Shape = FormaVidrio,
    relleno: Color = VidrioClaro,
    sombra: Boolean = true,
    intensidad: Float = 1f
): Modifier = this
    .then(if (sombra) Modifier.sombraSuave(forma) else Modifier)
    .clip(forma)
    .drawBehind { drawOutline(forma.createOutline(size, layoutDirection, this), relleno) }
    .brilloVidrio(forma, intensidad)

/**
 * Vidrio que desenfoca lo que pasa por detrás (barras). Sin Haze disponible usa
 * el relleno sólido, así nunca queda texto ilegible.
 */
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
        )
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
