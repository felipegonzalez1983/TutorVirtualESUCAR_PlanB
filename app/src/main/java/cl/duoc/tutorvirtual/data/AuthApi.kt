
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

// Respuesta del inicio de sesion
data class LoginResponse(
    val ok: Boolean,
    val mensaje: String,
    val datos: UsuarioRemoto?,
    val token: String?,
    val tipoToken: String?,
    val expiraEnSegundos: Long?
)

// Datos devueltos por la ruta mi-perfil
data class PerfilAutenticado(
    val id: Long? = null,
    val identificador: String? = null,
    val nombre: String? = null,
    val correo: String? = null,
    val curso: String? = null,
    val rol: String? = null
)

// Respuesta de validacion de JWT
data class PerfilResponse(
    val ok: Boolean,
    val mensaje: String,
    val datos: PerfilAutenticado?
)

// ==========================================
// SERVICIO RETROFIT
// ==========================================

interface AuthApiService {

    // Iniciar sesion con usuario y contrasena
    @POST("api/auth/login")
    suspend fun iniciarSesion(
        @Body solicitud: LoginRequest
    ): LoginResponse

    // Verificar un JWT existente
    @GET("api/seguridad/mi-perfil")
    suspend fun verificarSesion(
        @Header("Authorization")
        autorizacion: String
    ): PerfilResponse
}

// ==========================================
// CLIENTE DE AUTENTICACION
// ==========================================

object AuthRetrofitClient {

    // Direccion del computador con Node.js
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
