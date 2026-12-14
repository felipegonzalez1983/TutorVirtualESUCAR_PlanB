
package cl.duoc.tutorvirtual.data.remote

import com.google.gson.annotations.SerializedName

data class ClimaResponse(
    @SerializedName("latitude")
    val latitud: Double,

    @SerializedName("longitude")
    val longitud: Double,

    @SerializedName("timezone")
    val zonaHoraria: String,

    @SerializedName("current")
    val actual: ClimaActual
)

data class ClimaActual(
    @SerializedName("time")
    val fechaHora: String,

    @SerializedName("temperature_2m")
    val temperatura: Double,

    @SerializedName("relative_humidity_2m")
    val humedad: Int,

    @SerializedName("wind_speed_10m")
    val velocidadViento: Double
)
