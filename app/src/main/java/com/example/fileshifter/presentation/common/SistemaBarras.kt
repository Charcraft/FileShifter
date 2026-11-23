package com.example.fileshifter.presentation.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private tailrec fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}

/**
 * Color de los iconos de las barras del sistema para la pantalla actual.
 * Se aplica en cada composición (SideEffect): así gana sobre el estilo inicial
 * de enableEdgeToEdge y sobre la pantalla anterior durante las transiciones.
 */
@Composable
fun SistemaBarras(iconosOscuros: Boolean) {
    val vista = LocalView.current
    val contexto = LocalContext.current
    if (vista.isInEditMode) return
    SideEffect {
        val ventana = contexto.actividad()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(ventana, vista).apply {
            isAppearanceLightStatusBars = iconosOscuros
            isAppearanceLightNavigationBars = true
        }
    }
}
