
package cl.duoc.tutorvirtual.data.remote

// ==============================================
// TUTOR VIRTUAL ESUCAR
// MODELOS PARA LA API REST
// ==============================================

// Datos que devuelve el backend SQLite
data class EntregableRemoto(
    val id: Int,
    val etapa_id: Int,
    val titulo: String,
    val descripcion: String,
    val estado: String,
    val fecha_creacion: String,
    val fecha_actualizacion: String
)

// Respuesta al consultar todos los entregables
data class ListaEntregablesResponse(
    val ok: Boolean,
    val total: Int,
    val datos: List<EntregableRemoto>
)

// Respuesta al consultar, crear o actualizar
// un entregable
data class EntregableResponse(
    val ok: Boolean,
    val mensaje: String? = null,
    val datos: EntregableRemoto? = null
)

// Datos para crear un entregable
data class CrearEntregableRequest(
    val etapa_id: Int,
    val titulo: String,
    val descripcion: String,
    val estado: String = "pendiente"
)

// Datos para actualizar un entregable
data class ActualizarEntregableRequest(
    val etapa_id: Int? = null,
    val titulo: String? = null,
    val descripcion: String? = null,
    val estado: String? = null
)

// Respuesta de eliminación
data class MensajeApiResponse(
    val ok: Boolean,
    val mensaje: String
)
