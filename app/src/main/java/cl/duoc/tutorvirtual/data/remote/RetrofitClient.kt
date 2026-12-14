
package cl.duoc.tutorvirtual.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// ==========================================
// TUTOR VIRTUAL ESUCAR
// CLIENTE RETROFIT CON TOKEN JWT
// ==========================================

object RetrofitClient {

    // IP del computador donde funciona Node.js.
    // La tablet debe estar en la misma red.
    private const val BASE_URL =
        "http://192.168.100.2:3000/"

    // Adjunta el JWT cuando existe una
    // sesion iniciada correctamente.
    private val clienteHttp: OkHttpClient by lazy {

        OkHttpClient.Builder()
            .addInterceptor { chain ->

                val solicitudOriginal = chain.request()

                val nuevaSolicitud =
                    solicitudOriginal.newBuilder()

                val token = SesionJwt.obtenerToken()

                if (!token.isNullOrBlank()) {

                    nuevaSolicitud.header(
                        "Authorization",
                        "Bearer $token"
                    )
                }

                chain.proceed(nuevaSolicitud.build())
            }
            .build()
    }

    private val retrofit: Retrofit by lazy {

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(clienteHttp)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
    }

    val api: EsucarApiService by lazy {

        retrofit.create(
            EsucarApiService::class.java
        )
    }
}
