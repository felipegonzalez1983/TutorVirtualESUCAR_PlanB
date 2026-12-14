
package cl.duoc.tutorvirtual.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

// ==========================================
// TUTOR VIRTUAL ESUCAR
// AUTENTICACION API REST
// NODE.JS + SQLITE + JWT
// ==========================================

// Datos enviados al servidor
data class LoginRequest(
    val identificador: String,
    val contrasena: String
)

// Usuario recibido desde SQLite
data class UsuarioRemoto(
    val id: Long,
    val identificador: String,
    val nombre: String,
    val correo: String,
    val curso: String,
    val rol: String
)

// Respuesta del login
data class LoginResponse(
    val ok: Boolean,
    val mensaje: String,
    val datos: UsuarioRemoto?,
    val token: String?,
    val tipoToken: String?,
    val expiraEnSegundos: Long?
)

// Respuesta de validacion del JWT.
// El backend devuelve los datos del usuario
// obtenidos desde el token autenticado.
data class PerfilResponse(
    val ok: Boolean,
    val mensaje: String,
    val datos: PerfilAutenticado?
)

// Los campos opcionales evitan fallos
// si el JWT contiene solo algunos datos.
data class PerfilAutenticado(
    val id: Long? = null,
    val identificador: String? = null,
    val nombre: String? = null,
    val correo: String? = null,
    val curso: String? = null,
    val rol: String? = null
)

// Servicio Retrofit
interface AuthApiService {

    @POST("api/auth/login")
    suspend fun iniciarSesion(
        @Body solicitud: LoginRequest
    ): LoginResponse

    // Verifica el JWT directamente con Node.js.
    @GET("api/seguridad/mi-perfil")
    suspend fun verificarSesion(
        @Header("Authorization") autorizacion: String
    ): PerfilResponse
}

// Cliente de autenticacion
object AuthRetrofitClient {

    // IP del computador que ejecuta Node.js.
    // La tablet debe estar en la misma red.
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

    val api: AuthApiService by lazy {
        retrofit.create(AuthApiService::class.java)
    }
}
