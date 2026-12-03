package com.example.fileshifter.data.repository

import com.example.fileshifter.data.source.ErrorPdf

/**
 * Convierte cualquier error en un mensaje que se puede mostrar al usuario. Los
 * errores propios (ErrorPdf, require, error) ya traen un texto claro; los demás
 * son fallos internos y no se muestran crudos.
 */
internal fun mensajeDe(error: Throwable): String = when (error) {
    is ErrorPdf -> error.message.orEmpty()
    is OutOfMemoryError -> "No hay memoria suficiente para este archivo. Prueba con uno más pequeño."
    is SecurityException -> "No hay permiso para leer ese archivo. Vuelve a elegirlo."
    is java.io.FileNotFoundException -> "El archivo ya no existe o se movió."
    is IllegalArgumentException, is IllegalStateException ->
        error.message?.takeIf { it.isNotBlank() } ?: "No se pudo completar la operación."
    else -> "Ocurrió un problema inesperado al procesar el archivo."
}
