
package cl.duoc.tutorvirtual.data.remote

/**
 * Repositorio remoto de Tutor Virtual ESUCAR.
 *
 * Realiza operaciones CRUD mediante Retrofit
 * contra nuestro backend Node.js y SQLite.
 *
 * No modifica la base de datos Room local.
 */
class EntregablesRemoteRepository(
    private val api: EsucarApiService = RetrofitClient.api
) {

    // CONSULTAR ENTREGABLES
    suspend fun listar(
        etapaId: Int? = null
    ): ListaEntregablesResponse {
        return api.listarEntregables(etapaId)
    }

    // CONSULTAR UN ENTREGABLE
    suspend fun obtener(
        id: Int
    ): EntregableResponse {
        return api.obtenerEntregable(id)
    }

    // CREAR ENTREGABLE
    suspend fun crear(
        etapaId: Int,
        titulo: String,
        descripcion: String,
        estado: String = "pendiente"
    ): EntregableResponse {
        return api.crearEntregable(
            CrearEntregableRequest(
                etapa_id = etapaId,
                titulo = titulo,
                descripcion = descripcion,
                estado = estado
            )
        )
    }

    // ACTUALIZAR ENTREGABLE
    suspend fun actualizar(
        id: Int,
        titulo: String,
        descripcion: String,
        estado: String
    ): EntregableResponse {
        return api.actualizarEntregable(
            id = id,
            entregable = ActualizarEntregableRequest(
                titulo = titulo,
                descripcion = descripcion,
                estado = estado
            )
        )
    }

    // ELIMINAR ENTREGABLE
    suspend fun eliminar(
        id: Int
    ): MensajeApiResponse {
        return api.eliminarEntregable(id)
    }
}
