
package cl.duoc.tutorvirtual.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// ==========================================
// TUTOR VIRTUAL ESUCAR
// CLIENTE RETROFIT
// ==========================================

object RetrofitClient {

    // IP del computador donde funciona Node.js
    private const val BASE_URL =
        "http://192.168.100.2:3000/"

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
    }

    val api: EsucarApiService by lazy {
        retrofit.create(EsucarApiService::class.java)
    }
}
