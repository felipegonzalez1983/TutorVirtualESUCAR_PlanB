
package cl.duoc.tutorvirtual.data

import retrofit2.HttpException
import java.io.IOException

// ==============================================
// TUTOR VIRTUAL ESUCAR
// REPOSITORIO DE AUTENTICACION REMOTA
// RETROFIT + NODE.JS + SQLITE + JWT
// ==============================================

sealed class ResultadoLogin {

    data class Exito(
        val usuario: UsuarioRemoto,
        val token: String,
        val duracionSegundos: Long
    ) : ResultadoLogin()

    data class Error(
        val mensaje: String
    ) : ResultadoLogin()
}

class AuthRepository(
    private val api: AuthApiService =
        AuthRetrofitClient.api
) {

    suspend fun iniciarSesion(
        identificador: String,
        contrasena: String
    ): ResultadoLogin {

        if (identificador.isBlank()) {
            return ResultadoLogin.Error(
                "Ingresa tu identificador."
            )
        }

        if (contrasena.isBlank()) {
            return ResultadoLogin.Error(
                "Ingresa tu contraseña."
            )
        }

        return try {

            val respuesta = api.iniciarSesion(
                LoginRequest(
                    identificador = identificador.trim(),
                    contrasena = contrasena
                )
            )

            val usuario = respuesta.datos
            val token = respuesta.token

            if (
                respuesta.ok &&
                usuario != null &&
                !token.isNullOrBlank()
            ) {

                ResultadoLogin.Exito(
                    usuario = usuario,
                    token = token,
                    duracionSegundos =
                        respuesta.expiraEnSegundos ?: 3600L
                )

            } else {

                ResultadoLogin.Error(
                    respuesta.mensaje.ifBlank {
                        "No se pudo iniciar sesión."
                    }
                )
            }

        } catch (e: HttpException) {

            val mensaje = when (e.code()) {
                400 -> "Revisa los datos ingresados."
                401 -> "Identificador o contraseña incorrectos."
                429 -> "Demasiados intentos. Intenta más tarde."
                else -> "Error del servidor: ${e.code()}"
            }

            ResultadoLogin.Error(mensaje)

        } catch (e: IOException) {

            ResultadoLogin.Error(
                "No se pudo conectar con el servidor ESUCAR. " +
                        "Revisa que Node.js esté funcionando " +
                        "y que la tablet esté conectada a la misma red."
            )

        } catch (e: Exception) {

            ResultadoLogin.Error(
                "Ocurrió un problema al iniciar sesión."
            )
        }
    }
}
