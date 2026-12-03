package com.example.fileshifter.data.remote.api

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ClienteReferencias {
    const val CAMPOS = "DOI,title,author,issued,container-title,publisher,type"

    private const val BASE = "https://api.crossref.org/"
    // Sin datos personales: Crossref no exige correo y no se envía nada del usuario.
    private val AGENTE = "FileShifter/${com.example.fileshifter.BuildConfig.VERSION_NAME} (Android)"

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { cadena ->
                cadena.proceed(
                    cadena.request().newBuilder()
                        .header("User-Agent", AGENTE)
                        .build()
                )
            }
            .build()
    }

    val api: CrossrefApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CrossrefApi::class.java)
    }
}
