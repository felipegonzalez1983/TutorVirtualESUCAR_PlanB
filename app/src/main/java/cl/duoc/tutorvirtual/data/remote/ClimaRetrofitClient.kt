
package cl.duoc.tutorvirtual.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ClimaRetrofitClient {

    private const val BASE_URL =
        "https://api.open-meteo.com/"

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
    }

    val api: ClimaApiService by lazy {
        retrofit.create(
            ClimaApiService::class.java
        )
    }
}
