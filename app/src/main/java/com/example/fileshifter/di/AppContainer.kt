package com.example.fileshifter.di

import android.content.Context
import com.example.fileshifter.data.local.AppDatabase
import com.example.fileshifter.data.repository.AjustesRepositoryImpl
import com.example.fileshifter.data.repository.DocumentoRepositoryImpl
import com.example.fileshifter.data.repository.HistorialRepositoryImpl
import com.example.fileshifter.data.repository.ReferenciasRepositoryImpl
import com.example.fileshifter.data.source.Archivos
import com.example.fileshifter.data.source.OcrService
import com.example.fileshifter.domain.repository.AjustesRepository
import com.example.fileshifter.domain.repository.DocumentoRepository
import com.example.fileshifter.domain.repository.HistorialRepository
import com.example.fileshifter.domain.repository.ReferenciasRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Inyección de dependencias manual: crea una sola vez los repositorios y los entrega a los ViewModel. */
class AppContainer(context: Context) {
    /** Trabajo breve que debe terminar aunque se cierre la pantalla que lo pidió. */
    val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val baseDatos = AppDatabase.obtener(context)

    val carpetaSalida: File = Archivos.carpetaSalida(context)
    val historialRepository: HistorialRepository = HistorialRepositoryImpl(baseDatos.historialDao())
    val ajustesRepository: AjustesRepository = AjustesRepositoryImpl(context)
    val documentoRepository: DocumentoRepository =
        DocumentoRepositoryImpl(context, historialRepository)
    val referenciasRepository: ReferenciasRepository =
        ReferenciasRepositoryImpl(baseDatos.referenciaDao())
    val ocrService: OcrService = OcrService(context)
}
