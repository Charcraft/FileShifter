package com.example.fileshifter.domain

data class Sugerencia(
    val inicio: Int,
    val fin: Int,
    val original: String,
    val correccion: String,
    val motivo: String
)

/**
 * Corrector offline basado en reglas. Prefiere callar antes que marcar una
 * palabra correcta: solo sugiere tildes en palabras que NO existen sin tilde
 * (por eso no están "practica", "publico", "numero" o "ultimo", que también son
 * formas verbales válidas).
 */
object CorrectorOrtografico {
    private val acentos = mapOf(
        "aqui" to "aquí",
        "asi" to "así",
        "alli" to "allí",
        "ahi" to "ahí",
        "tambien" to "también",
        "despues" to "después",
        "ademas" to "además",
        "quizas" to "quizás",
        "jamas" to "jamás",
        "detras" to "detrás",
        "atraves" to "a través",
        "facil" to "fácil",
        "dificil" to "difícil",
        "util" to "útil",
        "movil" to "móvil",
        "estandar" to "estándar",
        "caracter" to "carácter",
        "examenes" to "exámenes",
        "imagenes" to "imágenes",
        "tecnica" to "técnica",
        "tecnico" to "técnico",
        "logica" to "lógica",
        "matematicas" to "matemáticas",
        "telefono" to "teléfono",
        "ultimamente" to "últimamente",
        "rapido" to "rápido",
        "rapidamente" to "rápidamente",
        "basicamente" to "básicamente",
        "practicamente" to "prácticamente",
        "metodo" to "método",
        "analisis" to "análisis",
        "pais" to "país",
        "paises" to "países",
        "dia" to "día",
        "dias" to "días",
        "todavia" to "todavía",
        "espanol" to "español",
        "diseno" to "diseño",
        "senor" to "señor",
        "senora" to "señora",
        "nino" to "niño",
        "ninos" to "niños",
        "manana" to "mañana",
        "pequeno" to "pequeño",
        "pequena" to "pequeña",
        "informacion" to "información",
        "aplicacion" to "aplicación"
    )

    private val errores = mapOf(
        "havia" to "había",
        "haigan" to "hayan",
        "haiga" to "haya",
        "hicistes" to "hiciste",
        "dijistes" to "dijiste",
        "fuistes" to "fuiste",
        "sabistes" to "sabiste",
        "andastes" to "anduviste",
        "esplicar" to "explicar",
        "esplicacion" to "explicación",
        "dijieron" to "dijeron",
        "trajieron" to "trajeron",
        "preveyó" to "previó",
        "renocido" to "reconocido",
        "nadien" to "nadie",
        "ojala" to "ojalá",
        "dijeistes" to "dijiste",
        "enserio" to "en serio",
        "osea" to "o sea",
        "porfavor" to "por favor",
        "atravez" to "a través",
        "travez" to "través",

    )

    /** Palabras en -sion/-cion que se escriben sin tilde solo en plural o no llevan. */
    private val excepciones = setOf(
        "decision", "vision", "mision", "television", "revision", "division", "sesion", "version"
    )

    /** Abreviaturas tras las que no empieza una oración nueva. */
    private val abreviaturas = setOf(
        "etc", "pág", "pag", "núm", "num", "dr", "dra", "sr", "sra", "srta", "lic", "ing",
        "prof", "art", "cap", "fig", "vol", "ed", "aprox", "tel", "av", "ej", "p", "pp", "no", "vs", "ud", "uds"
    )

    private val regexRepetida = Regex("\\b(\\p{L}+)(\\s+)(\\1)\\b", RegexOption.IGNORE_CASE)
    private val regexPalabra = Regex("\\p{L}+")

    /** Repeticiones válidas en español ("que que" no, pero "nos nos" a veces; se excluyen las comunes). */
    private val repeticionesValidas = setOf("ja", "je", "ji", "jo", "bla", "no", "si", "sí", "muy", "poco", "tan")

    fun revisar(texto: String): List<Sugerencia> {
        if (texto.isBlank()) return emptyList()
        val sugerencias = mutableListOf<Sugerencia>()

        regexRepetida.findAll(texto).forEach { match ->
            val palabra = match.groups[1]!!.value
            if (palabra.lowercase() in repeticionesValidas) return@forEach
            val espacio = match.groups[2]!!
            val segunda = match.groups[3]!!
            // Se borra el espacio previo junto con la palabra para no dejar "la  casa".
            sugerencias += Sugerencia(
                inicio = espacio.range.first,
                fin = segunda.range.last + 1,
                original = texto.substring(espacio.range.first, segunda.range.last + 1),
                correccion = "",
                motivo = "Palabra repetida"
            )
        }
        val rangosRepetidos = sugerencias.map { it.inicio until it.fin }

        regexPalabra.findAll(texto).forEach { match ->
            val palabra = match.value
            if (rangosRepetidos.any { match.range.first in it }) return@forEach
            val minuscula = palabra.lowercase()
            val inicioOracion = esInicioDeOracion(texto, match.range.first)
            val capitalizar = inicioOracion && palabra.first().isLowerCase()

            val ortografia = if (palabra.length > 2) {
                errores[minuscula] ?: acentos[minuscula] ?: reglaTilde(minuscula)
            } else null

            if (ortografia != null && minuscula != ortografia.lowercase()) {
                var corregida = adaptarMayusculas(palabra, ortografia)
                if (capitalizar) corregida = corregida.replaceFirstChar { it.uppercase() }
                if (corregida != palabra) {
                    sugerencias += Sugerencia(
                        inicio = match.range.first,
                        fin = match.range.last + 1,
                        original = palabra,
                        correccion = corregida,
                        motivo = if (errores.containsKey(minuscula)) "Error frecuente" else "Falta una tilde"
                    )
                }
            } else if (capitalizar) {
                sugerencias += Sugerencia(
                    inicio = match.range.first,
                    fin = match.range.last + 1,
                    original = palabra,
                    correccion = palabra.replaceFirstChar { it.uppercase() },
                    motivo = "Inicio de oración"
                )
            }
        }

        return sugerencias.sortedBy { it.inicio }
    }

    /**
     * Mira hacia atrás desde [posicion] solo hasta el carácter significativo
     * anterior (coste constante por palabra, no se copia el texto).
     */
    private fun esInicioDeOracion(texto: String, posicion: Int): Boolean {
        var i = posicion - 1
        while (i >= 0 && (texto[i].isWhitespace() || texto[i] in "¿¡\"'«(“")) i--
        if (i < 0) return true
        val c = texto[i]
        if (c == '?' || c == '!') return true
        if (c != '.') return false
        // "..." no corta la oración de forma segura; "etc." o "Dr." tampoco.
        if (i > 0 && texto[i - 1] == '.') return false
        var j = i - 1
        while (j >= 0 && texto[j].isLetter()) j--
        val anterior = texto.substring(j + 1, i).lowercase()
        if (anterior in abreviaturas) return false
        // Una sola letra con punto ("J. Pérez") suele ser una inicial.
        if (anterior.length == 1) return false
        // Números como "3.5" no tienen letras; tampoco es inicio si sigue un dígito.
        return !(i > 0 && texto[i - 1].isDigit() && posicion < texto.length && texto[posicion].isDigit())
    }

    private fun reglaTilde(palabra: String): String? {
        if (palabra in excepciones) return null
        return when {
            palabra.endsWith("cion") && palabra.length > 5 -> palabra.dropLast(4) + "ción"
            palabra.endsWith("sion") && palabra.length > 5 -> palabra.dropLast(4) + "sión"
            else -> null
        }
    }

    private fun adaptarMayusculas(original: String, correccion: String): String = when {
        original.length > 1 && original.all { it.isUpperCase() } -> correccion.uppercase()
        original.first().isUpperCase() -> correccion.replaceFirstChar { it.uppercase() }
        else -> correccion
    }

    fun aplicar(texto: String, sugerencias: List<Sugerencia>): String {
        // De atrás hacia adelante para no mover los índices; se saltan las que se traslapan.
        val ordenadas = sugerencias.sortedByDescending { it.inicio }
        val resultado = StringBuilder(texto)
        var limite = Int.MAX_VALUE
        ordenadas.forEach { sugerencia ->
            if (sugerencia.inicio >= 0 && sugerencia.fin <= resultado.length && sugerencia.fin <= limite) {
                resultado.replace(sugerencia.inicio, sugerencia.fin, sugerencia.correccion)
                limite = sugerencia.inicio
            }
        }
        return resultado.toString()
    }
}
