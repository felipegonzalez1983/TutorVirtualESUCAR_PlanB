package cl.duoc.tutorvirtual.viewmodel

import android.app.Application
import android.util.Base64
import cl.duoc.tutorvirtual.data.AuthApiService
import cl.duoc.tutorvirtual.data.AuthRepository
import cl.duoc.tutorvirtual.data.PerfilAutenticado
import cl.duoc.tutorvirtual.data.PerfilResponse
import cl.duoc.tutorvirtual.data.ResultadoLogin
import cl.duoc.tutorvirtual.data.SesionGuardada
import cl.duoc.tutorvirtual.data.SesionSeguraStore
import cl.duoc.tutorvirtual.data.UsuarioRemoto
import cl.duoc.tutorvirtual.data.remote.SesionJwt
import cl.duoc.tutorvirtual.util.MainDispatcherRule
import cl.duoc.tutorvirtual.util.esperarHasta
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class LoginViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val authRepository = mockk<AuthRepository>()
    private val store = mockk<SesionSeguraStore>()
    private val authApi = mockk<AuthApiService>()

    private val usuario = UsuarioRemoto(1, "EST-001", "Estudiante Uno", "e@esucar.cl", "Curso A", "Estudiante")

    @Before
    fun preparar() {
        SesionJwt.cerrarSesion()
        // android.util.Base64 no funciona en la JVM: se reemplaza por java.util.Base64
        mockkStatic(Base64::class)
        every { Base64.decode(any<String>(), any()) } answers {
            java.util.Base64.getUrlDecoder().decode(firstArg<String>())
        }
        every { store.recuperarSesion() } returns null
        every { store.guardarSesion(any()) } just runs
        every { store.cerrarSesion() } just runs
    }

    @After
    fun limpiar() {
        unmockkAll()
        SesionJwt.cerrarSesion()
    }

    // Crea un JWT de prueba (header.payload.firma) que vence en "segundos".
    private fun jwt(segundos: Long = 3600, conExp: Boolean = true): String {
        val exp = System.currentTimeMillis() / 1000 + segundos
        val payload = if (conExp) """{"sub":"EST-001","exp":$exp}""" else """{"sub":"EST-001"}"""
        val codificar = { texto: String ->
            java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(texto.toByteArray())
        }
        return codificar("""{"alg":"HS256"}""") + "." + codificar(payload) + ".firma"
    }

    private suspend fun crearViewModel(): LoginViewModel {
        val viewModel = LoginViewModel(mockk<Application>(relaxed = true), authRepository, store, authApi)
        esperarHasta { !viewModel.restaurandoSesion.value }
        return viewModel
    }

    private fun sesionGuardada(token: String = jwt(), rol: String = "docente") =
        SesionGuardada(token, "EST-001", "Nombre Guardado", "Curso A", rol, Long.MAX_VALUE)

    private fun httpError(codigo: Int): HttpException {
        val error = mockk<HttpException>()
        every { error.code() } returns codigo
        return error
    }

    // ---------- INICIO DE SESIÓN ----------

    @Test
    fun sin_sesion_guardada_inicia_sin_usuario() = runTest {
        val viewModel = crearViewModel()

        assertNull(viewModel.estudianteActual.value)
        assertNull(viewModel.mensajeError.value)
        assertFalse(viewModel.tieneSesionActiva())
    }

    @Test
    fun campos_vacios_no_llaman_al_servidor() = runTest {
        val viewModel = crearViewModel()

        assertFalse(viewModel.iniciarSesion(" ", "clave"))
        assertEquals("Ingresa tu identificador.", viewModel.mensajeError.value)

        assertFalse(viewModel.iniciarSesion("EST-001", ""))
        assertEquals("Ingresa tu contraseña.", viewModel.mensajeError.value)
    }

    @Test
    fun login_correcto_guarda_la_sesion_y_el_rol() = runTest {
        val token = jwt()
        coEvery { authRepository.iniciarSesion("EST-001", "clave") } returns
                ResultadoLogin.Exito(usuario, token, 3600)
        val viewModel = crearViewModel()

        assertTrue(viewModel.iniciarSesion("EST-001", "clave"))

        assertEquals("estudiante", viewModel.rolActual.value)
        assertEquals(token, viewModel.tokenJWT.value)
        assertEquals("Estudiante Uno", viewModel.estudianteActual.value?.nombre)
        assertEquals(token, SesionJwt.obtenerToken())
        assertTrue(viewModel.tieneSesionActiva())
        assertFalse(viewModel.iniciandoSesion.value)
        verify { store.guardarSesion(match { it.rol == "estudiante" && it.token == token }) }
    }

    @Test
    fun login_con_rol_desconocido_es_rechazado() = runTest {
        coEvery { authRepository.iniciarSesion(any(), any()) } returns
                ResultadoLogin.Exito(usuario.copy(rol = "invitado"), jwt(), 3600)
        val viewModel = crearViewModel()

        assertFalse(viewModel.iniciarSesion("EST-001", "clave"))
        assertEquals("El servidor entregó una sesión inválida.", viewModel.mensajeError.value)
        assertNull(viewModel.estudianteActual.value)
    }

    @Test
    fun login_con_token_vencido_o_mal_formado_es_rechazado() = runTest {
        val viewModel = crearViewModel()

        listOf(jwt(segundos = -60), "token-sin-puntos", jwt(conExp = false)).forEach { token ->
            coEvery { authRepository.iniciarSesion(any(), any()) } returns
                    ResultadoLogin.Exito(usuario, token, 3600)

            assertFalse(viewModel.iniciarSesion("EST-001", "clave"))
            assertEquals("El servidor entregó una sesión inválida.", viewModel.mensajeError.value)
        }
        assertFalse(SesionJwt.tieneToken())
    }

    @Test
    fun login_con_error_muestra_el_mensaje_del_repositorio() = runTest {
        coEvery { authRepository.iniciarSesion(any(), any()) } returns
                ResultadoLogin.Error("Identificador o contraseña incorrectos.")
        val viewModel = crearViewModel()

        assertFalse(viewModel.iniciarSesion("EST-001", "mala"))
        assertEquals("Identificador o contraseña incorrectos.", viewModel.mensajeError.value)
    }

    @Test
    fun login_con_excepcion_muestra_mensaje_generico() = runTest {
        coEvery { authRepository.iniciarSesion(any(), any()) } throws IllegalStateException()
        val viewModel = crearViewModel()

        assertFalse(viewModel.iniciarSesion("EST-001", "clave"))
        assertEquals("Ocurrió un problema al iniciar sesión.", viewModel.mensajeError.value)
        assertFalse(viewModel.iniciandoSesion.value)
    }

    // ---------- CIERRE DE SESIÓN ----------

    @Test
    fun cerrar_sesion_limpia_el_estado_y_borra_lo_guardado() = runTest {
        coEvery { authRepository.iniciarSesion(any(), any()) } returns
                ResultadoLogin.Exito(usuario, jwt(), 3600)
        val viewModel = crearViewModel()
        viewModel.iniciarSesion("EST-001", "clave")

        viewModel.cerrarSesion()
        esperarHasta { runCatching { verify { store.cerrarSesion() } }.isSuccess }

        assertNull(viewModel.estudianteActual.value)
        assertNull(viewModel.rolActual.value)
        assertFalse(SesionJwt.tieneToken())
        assertFalse(viewModel.tieneSesionActiva())
    }

    @Test
    fun si_no_se_puede_borrar_la_sesion_se_avisa() = runTest {
        every { store.cerrarSesion() } throws IllegalStateException("keystore")
        val viewModel = crearViewModel()

        viewModel.cerrarSesion()
        esperarHasta { viewModel.mensajeError.value != null }

        assertEquals("No se pudo borrar la sesión guardada.", viewModel.mensajeError.value)
        viewModel.limpiarError()
        assertNull(viewModel.mensajeError.value)
    }

    // ---------- RESTAURAR SESIÓN GUARDADA ----------

    @Test
    fun restaura_sesion_valida_confirmada_por_el_servidor() = runTest {
        val sesion = sesionGuardada()
        every { store.recuperarSesion() } returns sesion
        coEvery { authApi.verificarSesion("Bearer ${sesion.token}") } returns PerfilResponse(
            ok = true, mensaje = "ok",
            datos = PerfilAutenticado(identificador = "EST-001", nombre = "Nombre Servidor", curso = null, rol = "Docente")
        )

        val viewModel = crearViewModel()

        assertEquals("docente", viewModel.rolActual.value)
        assertEquals("Nombre Servidor", viewModel.estudianteActual.value?.nombre)
        assertEquals("Curso A", viewModel.estudianteActual.value?.curso)
        assertTrue(viewModel.tieneSesionActiva())
    }

    @Test
    fun restaura_con_nombre_guardado_si_el_servidor_no_lo_envia() = runTest {
        every { store.recuperarSesion() } returns sesionGuardada()
        coEvery { authApi.verificarSesion(any()) } returns PerfilResponse(
            ok = true, mensaje = "ok", datos = PerfilAutenticado(nombre = " ", rol = "coordinador", curso = "Curso Z")
        )

        val viewModel = crearViewModel()

        assertEquals("Nombre Guardado", viewModel.estudianteActual.value?.nombre)
        assertEquals("Curso Z", viewModel.estudianteActual.value?.curso)
    }

    @Test
    fun sesion_guardada_vencida_o_con_rol_invalido_se_borra() = runTest {
        listOf(sesionGuardada(token = jwt(segundos = -10)), sesionGuardada(rol = "hacker")).forEach { sesion ->
            every { store.recuperarSesion() } returns sesion

            val viewModel = crearViewModel()

            assertNull(viewModel.estudianteActual.value)
        }
        verify(exactly = 2) { store.cerrarSesion() }
    }

    @Test
    fun servidor_que_no_confirma_la_sesion_la_invalida() = runTest {
        every { store.recuperarSesion() } returns sesionGuardada()
        val respuestas = listOf(
            PerfilResponse(ok = false, mensaje = "Token inválido", datos = null),
            PerfilResponse(ok = true, mensaje = "ok", datos = PerfilAutenticado(rol = "invitado")),
            PerfilResponse(ok = true, mensaje = "ok", datos = PerfilAutenticado(identificador = "OTRO", rol = "docente"))
        )

        respuestas.forEach { respuesta ->
            coEvery { authApi.verificarSesion(any()) } returns respuesta
            assertNull(crearViewModel().estudianteActual.value)
        }
        verify(exactly = 3) { store.cerrarSesion() }
    }

    @Test
    fun token_rechazado_por_el_servidor_pide_iniciar_sesion_de_nuevo() = runTest {
        every { store.recuperarSesion() } returns sesionGuardada()
        coEvery { authApi.verificarSesion(any()) } throws httpError(401)

        val viewModel = crearViewModel()

        assertEquals("Tu sesión venció. Inicia sesión nuevamente.", viewModel.mensajeError.value)
        verify { store.cerrarSesion() }
    }

    @Test
    fun error_del_servidor_al_verificar_no_borra_la_sesion() = runTest {
        every { store.recuperarSesion() } returns sesionGuardada()
        coEvery { authApi.verificarSesion(any()) } throws httpError(500)

        val viewModel = crearViewModel()

        assertEquals(
            "No se pudo verificar la sesión. Revisa la conexión con el servidor.",
            viewModel.mensajeError.value
        )
        verify(exactly = 0) { store.cerrarSesion() }
    }

    @Test
    fun sin_conexion_al_restaurar_se_informa() = runTest {
        every { store.recuperarSesion() } returns sesionGuardada()
        coEvery { authApi.verificarSesion(any()) } throws IOException("sin red")

        val viewModel = crearViewModel()

        assertEquals(
            "No se pudo recuperar la sesión. Revisa que el servidor ESUCAR esté funcionando.",
            viewModel.mensajeError.value
        )
        assertNull(viewModel.estudianteActual.value)
    }
}
