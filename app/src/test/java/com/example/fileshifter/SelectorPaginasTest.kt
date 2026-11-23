package com.example.fileshifter

import com.example.fileshifter.presentation.edit.aRangos
import com.example.fileshifter.presentation.edit.mover
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectorPaginasTest {
    @Test
    fun `agrupa paginas consecutivas en rangos`() {
        assertEquals("2-4,7", aRangos(setOf(7, 3, 2, 4)))
        assertEquals("1", aRangos(listOf(1)))
        assertEquals("", aRangos(emptyList()))
        assertEquals("1,3,5-6", aRangos(listOf(5, 1, 6, 3)))
    }

    @Test
    fun `mover cambia la posicion de una pagina`() {
        assertEquals(listOf(2, 1, 3), mover(listOf(1, 2, 3), 1, 0))
        assertEquals(listOf(1, 3, 2), mover(listOf(1, 2, 3), 1, 2))
        assertEquals(listOf(1, 2, 3), mover(listOf(1, 2, 3), 0, -1))
    }
}
