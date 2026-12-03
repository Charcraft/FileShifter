package com.example.fileshifter

import android.content.Intent
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck
import com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityValidator
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityViewCheckResult
import org.hamcrest.Description
import org.hamcrest.TypeSafeMatcher
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Revisión automática de accesibilidad (Accessibility Test Framework de Google):
 * etiquetas para TalkBack, tamaño táctil mínimo (48 dp) y contraste de texto.
 * Falla si alguna pantalla principal tiene un problema.
 */
@RunWith(AndroidJUnit4::class)
class AccesibilidadE2ETest {
    @get:Rule
    val regla = AndroidComposeTestRule(
        activityRule = ActivityScenarioRule<MainActivity>(
            Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_BIENVENIDA, true)
        ),
        activityProvider = { r ->
            var actividad: MainActivity? = null
            r.scenario.onActivity { actividad = it }
            actividad!!
        }
    )

    @Before
    fun activar() {
        // El contenido se desplaza por debajo de la barra de pestañas flotante: un botón
        // a medio cubrir mide "29 dp" visibles aunque real mide 48 dp. Solo ese caso
        // (tamaño táctil de algo pegado al borde superior de la barra) se ignora.
        val altoPantalla = ApplicationProvider.getApplicationContext<android.content.Context>()
            .resources.displayMetrics.heightPixels
        val zonaBarra = (110 * ApplicationProvider.getApplicationContext<android.content.Context>()
            .resources.displayMetrics.density).toInt()
        val validador = AccessibilityValidator().setSuppressingResultMatcher(
            object : TypeSafeMatcher<AccessibilityViewCheckResult>() {
                override fun describeTo(d: Description) {
                    d.appendText("tamaño táctil de elementos cubiertos por la barra flotante")
                }
                override fun matchesSafely(r: AccessibilityViewCheckResult): Boolean {
                    if (r.accessibilityHierarchyCheck != TouchTargetSizeCheck::class.java) return false
                    val limites = r.element?.boundsInScreen ?: return false
                    return limites.bottom >= altoPantalla - zonaBarra - 60 && limites.bottom <= altoPantalla
                }
            }
        )
        regla.enableAccessibilityChecks(validador)
    }

    private fun revisar() {
        regla.waitForIdle()
        regla.onAllNodesWithText("FileShifter").onFirst().tryPerformAccessibilityChecks()
    }

    private fun abrir(herramienta: String) {
        regla.onAllNodesWithText(herramienta).onFirst().performClick()
        regla.waitForIdle()
    }

    private fun volver() {
        regla.onNodeWithContentDescription("Volver").performClick()
        regla.waitForIdle()
    }

    @Test
    fun bienvenidaEInicio() {
        revisar()
        regla.onNodeWithText("Comenzar").performClick()
        regla.waitForIdle()
        regla.onNodeWithText("Herramientas").tryPerformAccessibilityChecks()
    }

    @Test
    fun herramientasPrincipales() {
        regla.onNodeWithText("Comenzar").performClick()
        regla.waitForIdle()
        listOf("Convertir", "Imagen → PDF", "Corrector", "Referencias", "Validador").forEach { nombre ->
            abrir(nombre)
            regla.onNodeWithContentDescription("Volver").tryPerformAccessibilityChecks()
            volver()
        }
    }

    @Test
    fun ajustesEHistorial() {
        regla.onNodeWithText("Comenzar").performClick()
        regla.waitForIdle()
        regla.onNodeWithContentDescription("Ajustes").performClick()
        regla.waitForIdle()
        regla.onNodeWithContentDescription("Volver").tryPerformAccessibilityChecks()
        volver()
        regla.onAllNodesWithText("Historial").onFirst().performClick()
        regla.waitForIdle()
        regla.onNodeWithContentDescription("Volver").tryPerformAccessibilityChecks()
    }
}
