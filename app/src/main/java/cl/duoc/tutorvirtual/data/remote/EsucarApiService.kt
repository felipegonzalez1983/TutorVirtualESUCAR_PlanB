
package cl.duoc.tutorvirtual.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// ==========================================
// TUTOR VIRTUAL ESUCAR
// INTERFAZ RETROFIT - API REST
// ==========================================

interface EsucarApiService {

    // Consultar todos los entregables.
    // Opcionalmente, filtrar por etapa.
    @GET("api/entregables")
    suspend fun listarEntregables(
        @Query("etapa_id") etapaId: Int? = null
    ): ListaEntregablesResponse

    // Consultar un entregable por su ID.
    @GET("api/entregables/{id}")
    suspend fun obtenerEntregable(
        @Path("id") id: Int
    ): EntregableResponse

    // Crear un entregable.
    @POST("api/entregables")
    suspend fun crearEntregable(
        @Body entregable: CrearEntregableRequest
    ): EntregableResponse

    // Actualizar un entregable existente.
    @PUT("api/entregables/{id}")
    suspend fun actualizarEntregable(
        @Path("id") id: Int,
        @Body entregable: ActualizarEntregableRequest
    ): EntregableResponse

    // Eliminar un entregable.
    @DELETE("api/entregables/{id}")
    suspend fun eliminarEntregable(
        @Path("id") id: Int
    ): MensajeApiResponse
}
