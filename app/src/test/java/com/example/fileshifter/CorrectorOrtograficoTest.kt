package com.example.fileshifter

import com.example.fileshifter.domain.CorrectorOrtografico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CorrectorOrtograficoTest {
    @Test
    fun `detecta tildes faltantes`() {
        val sugerencias = CorrectorOrtografico.revisar("Ya aqui tambien falta informacion")
        val correcciones = sugerencias.map { it.correccion }

        assertTrue(correcciones.contains("aquí"))
        assertTrue(correcciones.contains("también"))
        assertTrue(correcciones.contains("información"))
    }

    @Test
    fun `al inicio de oracion une tilde y mayuscula`() {
        val sugerencias = CorrectorOrtografico.revisar("aqui esta. tambien aquí.")
        val correcciones = sugerencias.map { it.correccion }
        assertTrue(correcciones.contains("Aquí"))
        assertTrue(correcciones.contains("También"))
    }

    @Test
    fun `detecta palabras repetidas sin dejar doble espacio`() {
        val texto = "la la casa es grande"
        val sugerencias = CorrectorOrtografico.revisar(texto)
        assertEquals(1, sugerencias.count { it.motivo == "Palabra repetida" })
        assertEquals("La casa es grande", CorrectorOrtografico.aplicar(texto, sugerencias))
    }

    @Test
    fun `detecta errores frecuentes`() {
        val sugerencias = CorrectorOrtografico.revisar("Había una vez que havia")
        assertEquals("había", sugerencias.single().correccion)
    }

    @Test
    fun `aplicar corrige todo el texto`() {
        val original = "aqui tambien havia informacion"
        val sugerencias = CorrectorOrtografico.revisar(original)
        val corregido = CorrectorOrtografico.aplicar(original, sugerencias)

        assertEquals("Aquí también había información", corregido)
    }

    @Test
    fun `no marca texto correcto`() {
        val sugerencias = CorrectorOrtografico.revisar("Aquí también había información correcta.")
        assertTrue(sugerencias.isEmpty())
    }

    @Test
    fun `no marca formas verbales validas sin tilde`() {
        val sugerencias = CorrectorOrtografico.revisar("Ella practica, publico el numero y ultimo detalle.")
        assertTrue(sugerencias.toString(), sugerencias.isEmpty())
    }

    @Test
    fun `las abreviaturas no inician oracion`() {
        val sugerencias = CorrectorOrtografico.revisar("Libros, cuadernos, etc. y más cosas. Vino el Dr. pérez.")
        assertFalse(sugerencias.any { it.motivo == "Inicio de oración" })
    }

    @Test
    fun `texto largo se revisa rapido`() {
        val texto = "esta es una oracion de prueba con informacion. ".repeat(20_000)
        val inicio = System.nanoTime()
        CorrectorOrtografico.revisar(texto)
        val ms = (System.nanoTime() - inicio) / 1_000_000
        assertTrue("Tardó $ms ms", ms < 5_000)
    }

    @Test
    fun `texto vacio no produce sugerencias`() {
        assertTrue(CorrectorOrtografico.revisar("").isEmpty())
    }
}
