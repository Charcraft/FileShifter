package com.example.fileshifter.presentation.common

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.fileshifter.ui.theme.PrimaryGlow
import com.example.fileshifter.ui.theme.VidrioNavy
import com.example.fileshifter.ui.theme.VidrioNavySolido
import com.example.fileshifter.ui.theme.vidrioDesenfocado

/** Lo que la interfaz necesita saber de las actualizaciones. */
sealed interface EstadoActualizacion {
    data object SinRevisar : EstadoActualizacion
    data object Buscando : EstadoActualizacion
    data object AlDia : EstadoActualizacion
    data class Disponible(val versionCode: Int) : EstadoActualizacion
    data class Descargando(val progreso: Float) : EstadoActualizacion
    data object Lista : EstadoActualizacion
    /** Instalada fuera de Google Play (APK de prueba): Play no puede actualizarla. */
    data object FueraDePlay : EstadoActualizacion
}

/**
 * Actualizaciones dentro de la app con la API oficial de Google Play.
 *
 * - Normal (flexible): se descarga mientras se usa la app; al terminar aparece
 *   "Actualización lista · Reiniciar".
 * - Crítica (prioridad 4 o 5 al publicarla en Play Console): se instala antes de
 *   seguir usando la app.
 *
 * Google Play no permite que una app de la tienda se actualice por otro medio,
 * por eso no se descargan APK desde GitHub ni desde otro servidor.
 */
object Actualizaciones {
    private val _estado = MutableStateFlow<EstadoActualizacion>(EstadoActualizacion.SinRevisar)
    val estado: StateFlow<EstadoActualizacion> = _estado.asStateFlow()

    private var gestor: GestorActualizaciones? = null

    internal fun registrar(g: GestorActualizaciones?) {
        gestor = g
    }

    internal fun publicar(nuevo: EstadoActualizacion) {
        _estado.value = nuevo
    }

    /** "Buscar actualizaciones" desde Ajustes: siempre muestra el diálogo de Play. */
    fun buscarAhora() {
        gestor?.comprobar(manual = true)
    }

    /** Reinicia la app para instalar la actualización ya descargada. */
    fun reiniciarParaActualizar() {
        gestor?.completar()
    }
}

/** Se conecta al ciclo de vida de MainActivity. */
class GestorActualizaciones(private val actividad: ComponentActivity) : DefaultLifecycleObserver {
    private val manager: AppUpdateManager = AppUpdateManagerFactory.create(actividad)
    private val preferencias = actividad.getSharedPreferences("actualizaciones", Context.MODE_PRIVATE)

    private val lanzador: ActivityResultLauncher<IntentSenderRequest> =
        actividad.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { resultado ->
            // Si la persona cancela una actualización normal, se respeta y no se insiste.
            if (resultado.resultCode != android.app.Activity.RESULT_OK &&
                Actualizaciones.estado.value is EstadoActualizacion.Disponible
            ) {
                Actualizaciones.publicar(EstadoActualizacion.AlDia)
            }
        }

    private val oyente = InstallStateUpdatedListener { estado ->
        when (estado.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val total = estado.totalBytesToDownload().coerceAtLeast(1)
                Actualizaciones.publicar(EstadoActualizacion.Descargando(estado.bytesDownloaded().toFloat() / total))
            }
            InstallStatus.DOWNLOADED -> Actualizaciones.publicar(EstadoActualizacion.Lista)
            InstallStatus.FAILED, InstallStatus.CANCELED -> Actualizaciones.publicar(EstadoActualizacion.AlDia)
            else -> Unit
        }
    }

    init {
        actividad.lifecycle.addObserver(this)
        Actualizaciones.registrar(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        manager.registerListener(oyente)
        comprobar(manual = false)
    }

    override fun onResume(owner: LifecycleOwner) {
        // Al volver a la app: si ya se descargó, se avisa; si había una crítica a medias, se retoma.
        actividad.lifecycleScope.launch {
            val info = runCatching { manager.requestAppUpdateInfo() }.getOrNull() ?: return@launch
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                Actualizaciones.publicar(EstadoActualizacion.Lista)
            } else if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                iniciar(info, AppUpdateType.IMMEDIATE)
            }
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        manager.unregisterListener(oyente)
        Actualizaciones.registrar(null)
    }

    fun comprobar(manual: Boolean) {
        actividad.lifecycleScope.launch {
            if (manual) Actualizaciones.publicar(EstadoActualizacion.Buscando)
            val info = runCatching { manager.requestAppUpdateInfo() }.getOrElse {
                // Sin Play Store o instalada desde un APK: no hay a quién preguntar.
                Actualizaciones.publicar(EstadoActualizacion.FueraDePlay)
                return@launch
            }
            when {
                info.installStatus() == InstallStatus.DOWNLOADED ->
                    Actualizaciones.publicar(EstadoActualizacion.Lista)

                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE -> {
                    val version = info.availableVersionCode()
                    Actualizaciones.publicar(EstadoActualizacion.Disponible(version))
                    val critica = info.updatePriority() >= 4 && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                    val yaOfrecida = preferencias.getInt("ofrecida", -1) == version
                    when {
                        critica -> iniciar(info, AppUpdateType.IMMEDIATE)
                        manual || !yaOfrecida -> if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                            preferencias.edit().putInt("ofrecida", version).apply()
                            iniciar(info, AppUpdateType.FLEXIBLE)
                        }
                    }
                }

                else -> Actualizaciones.publicar(EstadoActualizacion.AlDia)
            }
        }
    }

    private fun iniciar(info: AppUpdateInfo, tipo: Int) {
        runCatching {
            manager.startUpdateFlowForResult(info, lanzador, AppUpdateOptions.newBuilder(tipo).build())
        }
    }

    fun completar() {
        manager.completeUpdate()
    }
}

/**
 * Píldora de vidrio que aparece sobre cualquier pantalla cuando la actualización
 * ya se descargó (o mientras se descarga).
 */
@androidx.compose.runtime.Composable
fun AvisoActualizacion(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val estado by Actualizaciones.estado.collectAsStateWithLifecycle()
    val visible = estado is EstadoActualizacion.Lista || estado is EstadoActualizacion.Descargando
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut()
    ) {
        val forma = androidx.compose.foundation.shape.RoundedCornerShape(26.dp)
        androidx.compose.foundation.layout.Row(
            androidx.compose.ui.Modifier
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .vidrioDesenfocado(forma, tinte = VidrioNavy, tinteSolido = VidrioNavySolido)
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            val actual = estado
            androidx.compose.material3.Text(
                when (actual) {
                    is EstadoActualizacion.Descargando -> "Descargando actualización… ${(actual.progreso * 100).toInt()} %"
                    else -> "Actualización lista"
                },
                color = androidx.compose.ui.graphics.Color.White,
                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                modifier = androidx.compose.ui.Modifier.weight(1f).padding(vertical = 12.dp)
            )
            if (actual is EstadoActualizacion.Lista) {
                androidx.compose.material3.TextButton(onClick = { Actualizaciones.reiniciarParaActualizar() }) {
                    androidx.compose.material3.Text("Reiniciar", color = PrimaryGlow)
                }
            }
        }
    }
}
