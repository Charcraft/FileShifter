package com.example.fileshifter.presentation.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.fileshifter.FileShifterApp
import com.example.fileshifter.R
import com.example.fileshifter.navigation.Screen
import com.example.fileshifter.presentation.common.BotonPrincipal
import com.example.fileshifter.presentation.common.ChipIcono
import com.example.fileshifter.presentation.common.SistemaBarras
import com.example.fileshifter.presentation.common.Tarjeta
import com.example.fileshifter.ui.theme.Primary
import com.example.fileshifter.ui.theme.TextPrimary
import com.example.fileshifter.ui.theme.TextSecondary
import com.example.fileshifter.ui.theme.animacionesReducidas
import com.example.fileshifter.ui.theme.aparecer
import com.example.fileshifter.ui.theme.fondoLiquido
import com.example.fileshifter.ui.theme.vidrio
import com.example.fileshifter.ui.theme.brilloVidrio
import com.example.fileshifter.ui.theme.sombraSuave
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(navController: NavController) {
    SistemaBarras(iconosOscuros = true)
    val contexto = LocalContext.current

    // Los anillos "respiran" alrededor del logo; solo existe en esta pantalla.
    val reducidas = animacionesReducidas()
    val pulso = rememberInfiniteTransition(label = "pulso")
    val respiracionAnimada by pulso.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "respiracion"
    )
    // Con "Quitar animaciones" los anillos se quedan quietos.
    val respiracion = if (reducidas) 0.5f else respiracionAnimada

    Box(Modifier.fillMaxSize().fondoLiquido(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(48.dp))

            Box(contentAlignment = Alignment.Center, modifier = Modifier.aparecer(0, "splash_logo")) {
                Box(
                    Modifier
                        .size(200.dp)
                        .graphicsLayer {
                            val s = 0.94f + 0.08f * respiracion
                            scaleX = s; scaleY = s
                            alpha = 0.55f + 0.45f * (1f - respiracion)
                        }
                        .border(1.dp, Primary.copy(alpha = 0.22f), CircleShape)
                )
                Box(
                    Modifier
                        .size(164.dp)
                        .graphicsLayer {
                            val s = 0.97f + 0.05f * respiracion
                            scaleX = s; scaleY = s
                        }
                        .vidrio(CircleShape, sombra = false, intensidad = 0.8f)
                )
                // El logotipo ya trae su tarjeta blanca: se le añade solo la luz del
                // vidrio y la sombra, sin anidar otra tarjeta (antes se veía descentrado).
                val formaLogo = RoundedCornerShape(31.dp)
                Image(
                    painter = painterResource(R.drawable.ic_logo_marca),
                    contentDescription = "Logotipo de FileShifter",
                    modifier = Modifier
                        .size(124.dp)
                        .sombraSuave(formaLogo, radio = 18.dp, desplazamientoY = 8.dp)
                        .clip(formaLogo)
                        .brilloVidrio(formaLogo, intensidad = 0.7f)
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "FileShifter",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary,
                modifier = Modifier.aparecer(1, "splash_titulo")
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Convierte, edita y escanea documentos.\nTodo en tu teléfono, sin internet.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.aparecer(2, "splash_lema")
            )

            Spacer(Modifier.height(28.dp))
            Tarjeta(Modifier.aparecer(3, "splash_beneficios")) {
                Beneficio(Icons.Filled.CloudOff, "100% offline", "Tus archivos nunca salen del dispositivo")
                Spacer(Modifier.height(14.dp))
                Beneficio(Icons.Filled.Lock, "Privado", "Sin cuentas, sin registro y sin rastreo")
                Spacer(Modifier.height(14.dp))
                Beneficio(Icons.Filled.Block, "Sin anuncios", "Todas las herramientas, sin límites ni suscripción")
            }

            Spacer(Modifier.height(28.dp))
            Box(Modifier.aparecer(4, "splash_boton")) {
                BotonPrincipal(texto = "Comenzar") {
                    // Alcance de la app: la pantalla se destruye al navegar y no debe cortar el guardado.
                    val contenedor = (contexto.applicationContext as FileShifterApp).container
                    contenedor.alcance.launch { contenedor.ajustesRepository.marcarBienvenidaVista() }
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Sin registro · Sin cuentas · Sin anuncios",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Beneficio(icono: ImageVector, titulo: String, detalle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ChipIcono(icono, tamano = 42.dp)
        Spacer(Modifier.size(12.dp))
        Column {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
