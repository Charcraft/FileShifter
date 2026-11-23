package com.example.fileshifter

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fileshifter.presentation.delivery.DeliveryViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** El Modo Entrega recuerda los datos del alumno entre una entrega y otra. */
@RunWith(AndroidJUnit4::class)
class EntregaRecuerdaDatosTest {
    private val app = ApplicationProvider.getApplicationContext<FileShifterApp>()
    private val contenedor = app.container

    @Test
    fun recuerdaYOlvidaLosDatos() = runBlocking {
        contenedor.ajustesRepository.olvidarDatosAlumno()

        val primera = DeliveryViewModel(contenedor.documentoRepository, contenedor.ajustesRepository)
        primera.onNombre("Ana López")
        primera.onMatricula("2024-0123")
        primera.onInstitucion("Universidad Nacional")
        primera.onTitulo("Práctica 1")
        primera.generar()
        withTimeout(15_000) { primera.estado.first { it.resultado != null } }
        assertTrue(primera.estado.value.resultado!!.mensaje, primera.estado.value.resultado!!.exito)

        // Una entrega nueva (como al volver a abrir la app) trae los datos fijos, no el título.
        val segunda = DeliveryViewModel(contenedor.documentoRepository, contenedor.ajustesRepository)
        val datos = withTimeout(5_000) { segunda.estado.first { it.datosRecordados } }.datos
        assertEquals("Ana López", datos.nombre)
        assertEquals("2024-0123", datos.matricula)
        assertEquals("Universidad Nacional", datos.institucion)
        assertEquals("", datos.titulo)

        segunda.olvidarDatos()
        withTimeout(5_000) { segunda.estado.first { !it.datosRecordados } }
        assertFalse(contenedor.ajustesRepository.datosAlumno.first().let { !it.vacio })
    }
}
