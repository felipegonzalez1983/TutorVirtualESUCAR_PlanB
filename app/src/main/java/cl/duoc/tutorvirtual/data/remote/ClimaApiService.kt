
package cl.duoc.tutorvirtual.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface ClimaApiService {

    @GET("v1/forecast")
    suspend fun obtenerClima(
        @Query("latitude")
        latitud: Double = -33.45,

        @Query("longitude")
        longitud: Double = -70.65,

        @Query("current")
        variables: String =
            "temperature_2m,relative_humidity_2m,wind_speed_10m",

        @Query("timezone")
        zonaHoraria: String = "America/Santiago"
    ): ClimaResponse
}
