package com.example.fileshifter.domain.model

fun formatearTamano(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(java.util.Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
