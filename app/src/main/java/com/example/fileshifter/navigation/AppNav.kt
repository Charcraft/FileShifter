package com.example.fileshifter.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.fileshifter.presentation.common.EntradaExterna
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.example.fileshifter.presentation.convert.ConvertScreen
import com.example.fileshifter.presentation.corrector.CorrectorScreen
import com.example.fileshifter.presentation.delivery.DeliveryStep1Screen
import com.example.fileshifter.presentation.delivery.DeliveryStep2Screen
import com.example.fileshifter.presentation.delivery.DeliveryStep3Screen
import com.example.fileshifter.presentation.edit.EditModeScreen
import com.example.fileshifter.presentation.edit.EditPickerScreen
import com.example.fileshifter.presentation.edit.EditTypeScreen
import com.example.fileshifter.presentation.history.HistoryScreen
import com.example.fileshifter.presentation.home.HomeScreen
import com.example.fileshifter.presentation.image.ImageToPdfScreen
import com.example.fileshifter.presentation.qr.QrScreen
import com.example.fileshifter.presentation.references.ReferenciasScreen
import com.example.fileshifter.presentation.scanner.ScannerScreen
import com.example.fileshifter.presentation.settings.SettingsScreen
import com.example.fileshifter.presentation.splash.SplashScreen
import com.example.fileshifter.presentation.validator.ValidatorScreen

sealed class Screen(val route: String, val label: String) {
    data object Splash : Screen("splash", "Bienvenida")
    data object Home : Screen("home", "Inicio")
    data object Convert : Screen("convert", "Convertir")
    data object Image : Screen("image", "Imagen")
    data object EditGraph : Screen("edit_flow", "Editar")
    data object EditPicker : Screen("edit_picker", "Selector")
    data object EditType : Screen("edit_type", "Tipo")
    data object EditMode : Screen("edit_mode", "Modo")
    data object Corrector : Screen("corrector", "Corrector")
    data object DeliveryGraph : Screen("delivery_flow", "Entrega")
    data object Delivery1 : Screen("delivery_1", "Plantilla")
    data object Delivery2 : Screen("delivery_2", "Datos")
    data object Delivery3 : Screen("delivery_3", "Vista previa")
    data object Validator : Screen("validator", "Validador")
    data object Referencias : Screen("referencias", "Referencias")
    data object Scanner : Screen("scanner", "Escáner")
    data object Qr : Screen("qr", "QR")
    data object History : Screen("history", "Historial")
    data object Settings : Screen("settings", "Ajustes")
}

private const val DURACION = 320
private val CURVA = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)

@Composable
fun AppNav(navController: NavHostController, mostrarBienvenida: Boolean = true) {
    // Archivos que llegan de otra app: se abre la herramienta que les corresponde.
    LaunchedEffect(navController) {
        EntradaExterna.pendiente.collect { entrada ->
            if (entrada == null) return@collect
            if (navController.currentDestination?.route == Screen.Splash.route) {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            }
            navController.navigate(entrada.ruta) {
                launchSingleTop = true
                popUpTo(Screen.Home.route)
            }
        }
    }
    NavHost(
        navController = navController,
        startDestination = if (mostrarBienvenida) Screen.Splash.route else Screen.Home.route,
        // Estilo "push": la nueva pantalla entra deslizándose con un fundido y la
        // anterior se aparta un poco y se atenúa. Curvas cortas (320 ms) para que
        // la app se sienta rápida.
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(DURACION, easing = CURVA)) { it / 3 } +
                fadeIn(tween(DURACION, easing = CURVA))
        },
        exitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(DURACION, easing = CURVA)) { it / 8 } +
                fadeOut(tween(DURACION / 2))
        },
        popEnterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(DURACION, easing = CURVA)) { it / 8 } +
                fadeIn(tween(DURACION, easing = CURVA))
        },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(DURACION, easing = CURVA)) { it / 3 } +
                fadeOut(tween(DURACION / 2))
        }
    ) {
        composable(Screen.Splash.route) { SplashScreen(navController) }
        composable(Screen.Home.route) { HomeScreen(navController) }
        composable(Screen.Convert.route) { ConvertScreen(navController) }
        composable(Screen.Image.route) { ImageToPdfScreen(navController) }

        navigation(startDestination = Screen.EditPicker.route, route = Screen.EditGraph.route) {
            composable(Screen.EditPicker.route) { EditPickerScreen(navController) }
            composable(Screen.EditType.route) { EditTypeScreen(navController) }
            composable(Screen.EditMode.route) { EditModeScreen(navController) }
        }

        navigation(startDestination = Screen.Delivery1.route, route = Screen.DeliveryGraph.route) {
            composable(Screen.Delivery1.route) { DeliveryStep1Screen(navController) }
            composable(Screen.Delivery2.route) { DeliveryStep2Screen(navController) }
            composable(Screen.Delivery3.route) { DeliveryStep3Screen(navController) }
        }

        composable(Screen.Corrector.route) { CorrectorScreen(navController) }
        composable(Screen.Validator.route) { ValidatorScreen(navController) }
        composable(Screen.Referencias.route) { ReferenciasScreen(navController) }
        composable(Screen.Scanner.route) { ScannerScreen(navController) }
        composable(Screen.Qr.route) { QrScreen(navController) }
        composable(Screen.History.route) { HistoryScreen(navController) }
        composable(Screen.Settings.route) { SettingsScreen(navController) }
    }
}
