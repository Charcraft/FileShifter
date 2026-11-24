package com.example.fileshifter

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.example.fileshifter.navigation.AppNav
import com.example.fileshifter.presentation.common.AvisoActualizacion
import com.example.fileshifter.presentation.common.EntradaExterna
import com.example.fileshifter.presentation.common.GestorActualizaciones
import com.example.fileshifter.ui.theme.FileShifterTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    private val permisoAlmacenamiento = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (!concedido) {
            Toast.makeText(
                this,
                "Sin acceso a Documentos, los archivos se guardan en la carpeta privada de la app y puedes compartirlos.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Pantalla de carga oficial: se instala antes de super.onCreate.
        val arranque = installSplashScreen()
        super.onCreate(savedInstanceState)
        animarSalidaDelArranque(arranque)
        // Solo al crear: al girar la pantalla no se vuelven a recibir los mismos archivos.
        if (savedInstanceState == null) EntradaExterna.recibir(intent)
        // El fondo de la ventana solo hace falta durante el arranque; después las
        // pantallas lo cubren por completo y pintarlo en cada fotograma es trabajo extra.
        window.decorView.post { window.setBackgroundDrawable(null) }
        // Actualizaciones a través de Google Play (avisa y descarga en segundo plano).
        GestorActualizaciones(this)

        pedirAlmacenamientoSiHaceFalta()

        // Lectura breve (un archivo pequeño) para no mostrar la bienvenida cada vez.
        val forzarBienvenida = intent?.getBooleanExtra(EXTRA_BIENVENIDA, false) == true
        val yaVista = runCatching {
            runBlocking { (application as FileShifterApp).container.ajustesRepository.bienvenidaVista.first() }
        }.getOrDefault(false)
        val mostrarBienvenida = forzarBienvenida || !yaVista

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            FileShifterTheme {
                // Sin color propio: cada pantalla ya pinta su fondo (evita sobrepintado).
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.ui.graphics.Color.Transparent
                ) {
                    val navController = rememberNavController()
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                        AppNav(navController = navController, mostrarBienvenida = mostrarBienvenida)
                        // Aviso global: "Actualización lista · Reiniciar".
                        AvisoActualizacion(Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
                    }
                }
            }
        }
    }

    /**
     * El logotipo crece un poco y se desvanece mientras el fondo se funde con la
     * primera pantalla (300 ms). Con "Quitar animaciones" activado, sale al instante.
     */
    private fun animarSalidaDelArranque(arranque: SplashScreen) {
        arranque.setOnExitAnimationListener { proveedor ->
            val escalaSistema = android.provider.Settings.Global.getFloat(
                contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            )
            if (escalaSistema == 0f) {
                proveedor.remove()
                return@setOnExitAnimationListener
            }
            val curva = android.view.animation.PathInterpolator(0.2f, 0.9f, 0.25f, 1f)
            proveedor.iconView.animate()
                .scaleX(1.18f).scaleY(1.18f).alpha(0f)
                .setDuration(300L).setInterpolator(curva)
                .start()
            proveedor.view.animate()
                .alpha(0f)
                .setStartDelay(80L).setDuration(260L).setInterpolator(curva)
                .withEndAction { proveedor.remove() }
                .start()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        EntradaExterna.recibir(intent)
    }

    companion object {
        /** Solo para pruebas: abre la app en la bienvenida aunque ya se haya visto. */
        const val EXTRA_BIENVENIDA = "mostrar_bienvenida"
    }

    private fun pedirAlmacenamientoSiHaceFalta() {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) return
        val concedido = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        if (!concedido) {
            permisoAlmacenamiento.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
}
