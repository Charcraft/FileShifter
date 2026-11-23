package com.example.fileshifter.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.fileshifter.data.model.AjustesFlujo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fileshifter_ajustes")

class AjustesRepository(private val context: Context) {
    private object Claves {
        val CORRECTOR = booleanPreferencesKey("sugerir_corrector")
        val ENTREGA = booleanPreferencesKey("sugerir_entrega")
        val VALIDADOR = booleanPreferencesKey("sugerir_validador")
        val NO_PREGUNTAR = booleanPreferencesKey("no_preguntar_mas")
        val BIENVENIDA = booleanPreferencesKey("bienvenida_vista")
        val ALUMNO_NOMBRE = stringPreferencesKey("alumno_nombre")
        val ALUMNO_MATRICULA = stringPreferencesKey("alumno_matricula")
        val ALUMNO_INSTITUCION = stringPreferencesKey("alumno_institucion")
        val ALUMNO_CARRERA = stringPreferencesKey("alumno_carrera")
        val ALUMNO_DOCENTE = stringPreferencesKey("alumno_docente")
    }

    val ajustes: Flow<AjustesFlujo> = context.dataStore.data.map { prefs ->
        AjustesFlujo(
            sugerirCorrector = prefs[Claves.CORRECTOR] ?: true,
            sugerirEntrega = prefs[Claves.ENTREGA] ?: true,
            sugerirValidador = prefs[Claves.VALIDADOR] ?: true,
            noPreguntarMas = prefs[Claves.NO_PREGUNTAR] ?: false
        )
    }

    suspend fun setSugerirCorrector(valor: Boolean) = guardar(Claves.CORRECTOR, valor)
    suspend fun setSugerirEntrega(valor: Boolean) = guardar(Claves.ENTREGA, valor)
    suspend fun setSugerirValidador(valor: Boolean) = guardar(Claves.VALIDADOR, valor)
    suspend fun setNoPreguntarMas(valor: Boolean) = guardar(Claves.NO_PREGUNTAR, valor)

    /** La bienvenida se muestra solo la primera vez. */
    val bienvenidaVista: Flow<Boolean> = context.dataStore.data.map { it[Claves.BIENVENIDA] ?: false }

    suspend fun marcarBienvenidaVista() = guardar(Claves.BIENVENIDA, true)

    /** Datos del alumno para el Modo Entrega: se guardan solo en este teléfono. */
    val datosAlumno: Flow<DatosAlumno> = context.dataStore.data.map { p ->
        DatosAlumno(
            nombre = p[Claves.ALUMNO_NOMBRE].orEmpty(),
            matricula = p[Claves.ALUMNO_MATRICULA].orEmpty(),
            institucion = p[Claves.ALUMNO_INSTITUCION].orEmpty(),
            carrera = p[Claves.ALUMNO_CARRERA].orEmpty(),
            docente = p[Claves.ALUMNO_DOCENTE].orEmpty()
        )
    }

    suspend fun guardarDatosAlumno(datos: DatosAlumno) {
        context.dataStore.edit { p ->
            p[Claves.ALUMNO_NOMBRE] = datos.nombre.trim()
            p[Claves.ALUMNO_MATRICULA] = datos.matricula.trim()
            p[Claves.ALUMNO_INSTITUCION] = datos.institucion.trim()
            p[Claves.ALUMNO_CARRERA] = datos.carrera.trim()
            p[Claves.ALUMNO_DOCENTE] = datos.docente.trim()
        }
    }

    suspend fun olvidarDatosAlumno() {
        context.dataStore.edit { p ->
            listOf(Claves.ALUMNO_NOMBRE, Claves.ALUMNO_MATRICULA, Claves.ALUMNO_INSTITUCION,
                Claves.ALUMNO_CARRERA, Claves.ALUMNO_DOCENTE).forEach { p.remove(it) }
        }
    }

    private suspend fun guardar(clave: Preferences.Key<Boolean>, valor: Boolean) {
        context.dataStore.edit { prefs -> prefs[clave] = valor }
    }
}

/** Lo que se repite en cada portada; el título y la materia cambian cada vez. */
data class DatosAlumno(
    val nombre: String = "",
    val matricula: String = "",
    val institucion: String = "",
    val carrera: String = "",
    val docente: String = ""
) {
    val vacio: Boolean get() = listOf(nombre, matricula, institucion, carrera, docente).all { it.isBlank() }
}
