package com.example.fileshifter.navigation

/** Definición central de las rutas de la app. */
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
