package com.example.fileshifter.presentation.delivery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fileshifter.data.model.DatosEntrega
import com.example.fileshifter.data.model.PlantillaEntrega
import com.example.fileshifter.data.model.PosicionLogo
import com.example.fileshifter.data.model.ResultadoConversion
import com.example.fileshifter.data.local.AjustesRepository
import com.example.fileshifter.data.local.DatosAlumno
import com.example.fileshifter.data.repository.DocumentoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryUiState(
    val plantilla: PlantillaEntrega = PlantillaEntrega.ESCOLAR,
    val datos: DatosEntrega = DatosEntrega(),
    val cargando: Boolean = false,
    val resultado: ResultadoConversion? = null,
    /** Los datos del alumno vienen de la entrega anterior. */
    val datosRecordados: Boolean = false
) {
    val formularioValido: Boolean
        get() = datos.nombre.isNotBlank() && datos.titulo.isNotBlank()
}

class DeliveryViewModel(
    private val repositorio: DocumentoRepository,
    private val ajustes: AjustesRepository
) : ViewModel() {
    private val _estado = MutableStateFlow(DeliveryUiState())
    val estado: StateFlow<DeliveryUiState> = _estado.asStateFlow()

    init {
        // Precarga los datos del alumno guardados en la última entrega.
        viewModelScope.launch {
            val guardados = ajustes.datosAlumno.first()
            if (guardados.vacio) return@launch
            _estado.update { estado ->
                val d = estado.datos
                estado.copy(
                    datos = d.copy(
                        nombre = d.nombre.ifBlank { guardados.nombre },
                        matricula = d.matricula.ifBlank { guardados.matricula },
                        institucion = d.institucion.ifBlank { guardados.institucion },
                        carrera = d.carrera.ifBlank { guardados.carrera },
                        docente = d.docente.ifBlank { guardados.docente }
                    ),
                    datosRecordados = true
                )
            }
        }
    }

    /** Borra los datos guardados y vacía esos campos. */
    fun olvidarDatos() {
        viewModelScope.launch {
            ajustes.olvidarDatosAlumno()
            _estado.update {
                it.copy(
                    datos = it.datos.copy(nombre = "", matricula = "", institucion = "", carrera = "", docente = ""),
                    datosRecordados = false
                )
            }
        }
    }

    fun onPlantilla(plantilla: PlantillaEntrega) {
        _estado.update { it.copy(plantilla = plantilla, resultado = null) }
    }

    fun onInstitucion(valor: String) = actualizar { it.copy(institucion = valor) }
    fun onCarrera(valor: String) = actualizar { it.copy(carrera = valor) }
    fun onMateria(valor: String) = actualizar { it.copy(materia = valor) }
    fun onTitulo(valor: String) = actualizar { it.copy(titulo = valor) }
    fun onNombre(valor: String) = actualizar { it.copy(nombre = valor) }
    fun onMatricula(valor: String) = actualizar { it.copy(matricula = valor) }
    fun onDocente(valor: String) = actualizar { it.copy(docente = valor) }
    fun onFecha(valor: String) = actualizar { it.copy(fecha = valor) }
    fun onTextoExtra(valor: String) = actualizar { it.copy(textoExtra = valor) }
    fun onIndice(valor: String) = actualizar { it.copy(indice = valor) }

    fun onLogo(uri: String?) {
        _estado.update {
            it.copy(
                datos = it.datos.copy(
                    logoUri = uri,
                    posicionLogo = when {
                        uri == null -> PosicionLogo.NINGUNA
                        it.datos.posicionLogo == PosicionLogo.NINGUNA -> PosicionLogo.SUPERIOR_IZQUIERDA
                        else -> it.datos.posicionLogo
                    }
                ),
                resultado = null
            )
        }
    }

    fun onPosicionLogo(posicion: PosicionLogo) {
        _estado.update {
            it.copy(datos = it.datos.copy(posicionLogo = posicion), resultado = null)
        }
    }

    fun generar() {
        val actual = _estado.value
        if (!actual.formularioValido || actual.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, resultado = null) }
            val resultado = repositorio.crearEntregaPdf(actual.plantilla, actual.datos)
            if (resultado.exito) {
                val d = actual.datos
                ajustes.guardarDatosAlumno(DatosAlumno(d.nombre, d.matricula, d.institucion, d.carrera, d.docente))
            }
            _estado.update { it.copy(cargando = false, resultado = resultado) }
        }
    }

    private fun actualizar(transformacion: (DatosEntrega) -> DatosEntrega) {
        _estado.update { it.copy(datos = transformacion(it.datos), resultado = null) }
    }
}
