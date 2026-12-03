package com.example.fileshifter.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.example.fileshifter.di.AppContainer
import com.example.fileshifter.FileShifterApp

@Composable
inline fun <reified VM : ViewModel> appViewModel(
    viewModelStoreOwner: ViewModelStoreOwner? = null,
    crossinline crear: (AppContainer) -> VM
): VM {
    val contenedor = (LocalContext.current.applicationContext as FileShifterApp).container
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = crear(contenedor) as T
    }
    return if (viewModelStoreOwner == null) {
        viewModel(factory = factory)
    } else {
        viewModel(viewModelStoreOwner = viewModelStoreOwner, factory = factory)
    }
}

/**
 * Entrada del grafo anidado (por ejemplo "edit_flow") para compartir su ViewModel
 * entre pasos. Se recuerda por la entrada actual de la pantalla, no por el
 * NavController: así no se busca un grafo que ya salió de la pila durante la
 * animación de regreso (eso cerraba la app).
 */
@Composable
fun rememberEntradaPadre(navController: NavController, ruta: String): NavBackStackEntry {
    val actual = LocalViewModelStoreOwner.current as? NavBackStackEntry
    return remember(actual) { navController.getBackStackEntry(ruta) }
}
