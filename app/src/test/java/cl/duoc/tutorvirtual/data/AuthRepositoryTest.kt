package cl.duoc.tutorvirtual.data

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class AuthRepositoryTest {

    private val api = mockk<AuthApiService>()
    private val repository = AuthRepository(api)

    private val usuario = UsuarioRemoto(
        id = 1,
        identificador = "EST-001",
        nombre = "Estudiante Uno",
        correo = "estudiante@esucar.cl",
        curso = "Curso A",
        rol = "estudiante"
    )

    private fun respuesta(
        ok: Boolean = true,
        mensaje: String = "",
        datos: UsuarioRemoto? = usuario,
        token: String? = "token.jwt.valido",
        expira: Long? = 1800L
    ) = LoginResponse(ok, mensaje, datos, token, "Bearer", expira)

    private fun httpError(codigo: Int): HttpException {
        val error = mockk<HttpException>()
        every { error.code() } returns codigo
        return error
    }

    private suspend fun mensajeDeError(resultado: ResultadoLogin): String {
        assertTrue(resultado is ResultadoLogin.Error)
        return (resultado as ResultadoLogin.Error).mensaje
    }

    @Test
    fun identificador_vacio_no_llama_a_la_api() = runTest {
        val resultado = repository.iniciarSesion("  ", "clave")
        assertEquals("Ingresa tu identificador.", mensajeDeError(resultado))
        coVerify(exactly = 0) { api.iniciarSesion(any()) }
    }

    @Test
    fun contrasena_vacia_no_llama_a_la_api() = runTest {
        val resultado = repository.iniciarSesion("EST-001", "")
        assertEquals("Ingresa tu contraseña.", mensajeDeError(resultado))
        coVerify(exactly = 0) { api.iniciarSesion(any()) }
    }

    @Test
    fun login_correcto_devuelve_usuario_token_y_duracion() = runTest {
        coEvery { api.iniciarSesion(any()) } returns respuesta()

        val resultado = repository.iniciarSesion(" EST-001 ", "clave")

        assertTrue(resultado is ResultadoLogin.Exito)
        resultado as ResultadoLogin.Exito
        assertEquals(usuario, resultado.usuario)
        assertEquals("token.jwt.valido", resultado.token)
        assertEquals(1800L, resultado.duracionSegundos)
        // El identificador se envía sin espacios
        coVerify { api.iniciarSesion(LoginRequest("EST-001", "clave")) }
    }

    @Test
    fun login_sin_expiracion_usa_una_hora_por_defecto() = runTest {
        coEvery { api.iniciarSesion(any()) } returns respuesta(expira = null)

        val resultado = repository.iniciarSesion("EST-001", "clave")

        assertEquals(3600L, (resultado as ResultadoLogin.Exito).duracionSegundos)
    }

    @Test
    fun respuesta_no_ok_devuelve_mensaje_del_servidor() = runTest {
        coEvery { api.iniciarSesion(any()) } returns
                respuesta(ok = false, mensaje = "Usuario bloqueado", datos = null, token = null)

        assertEquals(
            "Usuario bloqueado",
            mensajeDeError(repository.iniciarSesion("EST-001", "clave"))
        )
    }

    @Test
    fun respuesta_sin_token_y_sin_mensaje_usa_mensaje_generico() = runTest {
        coEvery { api.iniciarSesion(any()) } returns respuesta(token = "  ")

        assertEquals(
            "No se pudo iniciar sesión.",
            mensajeDeError(repository.iniciarSesion("EST-001", "clave"))
        )
    }

    @Test
    fun errores_http_se_traducen_a_mensajes_claros() = runTest {
        val esperados = mapOf(
            400 to "Revisa los datos ingresados.",
            401 to "Identificador o contraseña incorrectos.",
            429 to "Demasiados intentos. Intenta más tarde.",
            500 to "Error del servidor: 500"
        )

        esperados.forEach { (codigo, mensaje) ->
            coEvery { api.iniciarSesion(any()) } throws httpError(codigo)
            assertEquals(mensaje, mensajeDeError(repository.iniciarSesion("EST-001", "clave")))
        }
    }

    @Test
    fun sin_conexion_informa_que_el_servidor_no_responde() = runTest {
        coEvery { api.iniciarSesion(any()) } throws IOException("sin red")

        val mensaje = mensajeDeError(repository.iniciarSesion("EST-001", "clave"))

        assertTrue(mensaje.startsWith("No se pudo conectar con el servidor ESUCAR."))
    }

    @Test
    fun error_inesperado_devuelve_mensaje_generico() = runTest {
        coEvery { api.iniciarSesion(any()) } throws IllegalStateException("falla")

        assertEquals(
            "Ocurrió un problema al iniciar sesión.",
            mensajeDeError(repository.iniciarSesion("EST-001", "clave"))
        )
    }
}
