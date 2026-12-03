package com.example.fileshifter.domain.repository

import com.example.fileshifter.domain.model.ArchivoSeleccionado
import com.example.fileshifter.domain.model.DatosEntrega
import com.example.fileshifter.domain.model.FormatoSalida
import com.example.fileshifter.domain.model.OpcionesEdicion
import com.example.fileshifter.domain.model.PlantillaEntrega
import com.example.fileshifter.domain.model.RegistroHistorial
import com.example.fileshifter.domain.model.ReporteValidacion
import com.example.fileshifter.domain.model.ResultadoConversion
import com.example.fileshifter.domain.model.TipoEdicion
import java.io.File

interface DocumentoRepository {
    suspend fun describir(uris: List<String>): List<ArchivoSeleccionado>
    suspend fun imagenesAPdf(uris: List<String>, unir: Boolean, calidad: Int): ResultadoConversion
    suspend fun convertir(archivos: List<ArchivoSeleccionado>, objetivo: FormatoSalida): ResultadoConversion
    suspend fun editarPdf(tipo: TipoEdicion, uris: List<String>, opciones: OpcionesEdicion): ResultadoConversion
    suspend fun crearEntregaPdf(plantilla: PlantillaEntrega, datos: DatosEntrega): ResultadoConversion
    suspend fun validar(archivo: ArchivoSeleccionado): ReporteValidacion
    suspend fun textoDe(archivo: ArchivoSeleccionado): String
    suspend fun copiarTemporal(uri: String, nombre: String): File
    suspend fun textoAPdf(texto: String, titulo: String): ResultadoConversion
    suspend fun escaneoAPdf(rutas: List<String>): ResultadoConversion
    suspend fun generarCodigo(texto: String, esQr: Boolean): File

    /** Cambia el nombre del archivo (copia privada, copia publica y registro). */
    suspend fun renombrar(registro: RegistroHistorial, nuevoNombre: String): ResultadoConversion

    /**
     * Quita el registro y borra la copia privada. Si [borrarPublica] es true,
     * también se borra la copia de Documentos/FileShifter.
     */
    suspend fun eliminar(registro: RegistroHistorial, borrarPublica: Boolean)

    /** Vacía el historial y la carpeta privada; las copias en Documentos se conservan. */
    suspend fun eliminarTodo()
}
