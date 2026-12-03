package com.example.fileshifter

import android.app.Application
import com.example.fileshifter.data.source.Archivos
import com.example.fileshifter.data.source.CacheVisor
import com.example.fileshifter.di.AppContainer
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class FileShifterApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
        // Limpieza de cachés en segundo plano para no retrasar el arranque.
        Thread({
            CacheVisor.limpiar(this)
            Archivos.limpiarTemporales(this)
        }, "limpieza-cache").apply {
            priority = Thread.MIN_PRIORITY
            isDaemon = true
            start()
        }
    }
}
