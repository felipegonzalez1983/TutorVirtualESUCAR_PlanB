package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.remote.EntregableRemoto
import cl.duoc.tutorvirtual.data.remote.EntregableResponse
import cl.duoc.tutorvirtual.data.remote.EntregablesRemoteRepository
import cl.duoc.tutorvirtual.data.remote.ListaEntregablesResponse
import cl.duoc.tutorvirtual.data.remote.MensajeApiResponse
import cl.duoc.tutorvirtual.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class EntregablesApiViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<EntregablesRemoteRepository>()
    private lateinit var viewModel: EntregablesApiViewModel

    private val entregable = EntregableRemoto(
        1, 1, "Problema", "Planteamiento del problema", "pendiente", "2026-12-01", "2026-12-01"
    )

    @Before
    fun preparar() {
        coEvery { repository.listar(any()) } returns
                ListaEntregablesResponse(ok = true, total = 1, datos = listOf(entregable))
        viewModel = EntregablesApiViewModel(repository)
    }

    // ---------- GET ----------

    @Test
    fun cargar_entregables_actualiza_la_lista() = runTest {
        viewModel.cargarEntregables(1)

        assertEquals(listOf(entregable), viewModel.entregables.value)
        assertFalse(viewModel.cargando.value)
        assertNull(viewModel.error.value)
        coVerify { repository.listar(1) }
    }

    @Test
    fun cargar_con_respuesta_no_ok_muestra_error() = runTest {
        coEvery { repository.listar(any()) } returns
                ListaEntregablesResponse(ok = false, total = 0, datos = emptyList())

        viewModel.cargarEntregables()

        assertEquals("El servidor no pudo entregar los datos.", viewModel.error.value)
    }

    @Test
    fun cargar_sin_conexion_muestra_error() = runTest {
        coEvery { repository.listar(any()) } throws IOException("sin red")

        viewModel.cargarEntregables()

        assertEquals("No se pudo conectar con el servidor ESUCAR.", viewModel.error.value)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun cargar_mientras_ya_carga_no_repite_la_consulta() = runTest {
        val pendiente = CompletableDeferred<ListaEntregablesResponse>()
        coEvery { repository.listar(any()) } coAnswers { pendiente.await() }

        viewModel.cargarEntregables()
        assertTrue(viewModel.cargando.value)
        viewModel.cargarEntregables()
        pendiente.complete(ListaEntregablesResponse(true, 0, emptyList()))

        coVerify(exactly = 1) { repository.listar(any()) }
        assertFalse(viewModel.cargando.value)
    }

    // ---------- POST ----------

    @Test
    fun crear_valida_etapa_titulo_y_descripcion() = runTest {
        viewModel.crearEntregable(9, "Título", "Descripción")
        assertEquals("Selecciona una etapa válida.", viewModel.error.value)

        viewModel.crearEntregable(1, " ", "Descripción")
        assertEquals("El título es obligatorio.", viewModel.error.value)

        viewModel.crearEntregable(1, "Título", "")
        assertEquals("La descripción es obligatoria.", viewModel.error.value)

        coVerify(exactly = 0) { repository.crear(any(), any(), any(), any()) }
    }

    @Test
    fun crear_correcto_muestra_mensaje_y_recarga() = runTest {
        coEvery { repository.crear(1, "Título", "Descripción", "pendiente") } returns
                EntregableResponse(ok = true, datos = entregable)

        viewModel.crearEntregable(1, " Título ", " Descripción ")

        assertEquals("Entregable creado correctamente.", viewModel.mensaje.value)
        assertFalse(viewModel.guardando.value)
        coVerify { repository.listar(null) }
    }

    @Test
    fun crear_rechazado_muestra_mensaje_del_servidor_o_generico() = runTest {
        coEvery { repository.crear(any(), any(), any(), any()) } returns
                EntregableResponse(ok = false, mensaje = "Sin permiso")
        viewModel.crearEntregable(1, "Título", "Descripción")
        assertEquals("Sin permiso", viewModel.error.value)

        coEvery { repository.crear(any(), any(), any(), any()) } returns EntregableResponse(ok = false)
        viewModel.crearEntregable(1, "Título", "Descripción")
        assertEquals("No se pudo crear el entregable.", viewModel.error.value)
    }

    @Test
    fun crear_con_excepcion_muestra_error() = runTest {
        coEvery { repository.crear(any(), any(), any(), any()) } throws IOException()

        viewModel.crearEntregable(1, "Título", "Descripción")

        assertEquals("Error al crear el entregable.", viewModel.error.value)
        assertFalse(viewModel.guardando.value)
    }

    @Test
    fun no_se_puede_guardar_dos_veces_al_mismo_tiempo() = runTest {
        val pendiente = CompletableDeferred<EntregableResponse>()
        coEvery { repository.crear(any(), any(), any(), any()) } coAnswers { pendiente.await() }

        viewModel.crearEntregable(1, "Título", "Descripción")
        assertTrue(viewModel.guardando.value)
        viewModel.crearEntregable(1, "Otro", "Descripción")
        viewModel.actualizarEntregable(1, "Título", "Descripción", "pendiente")
        viewModel.eliminarEntregable(1)
        pendiente.complete(EntregableResponse(ok = true))

        coVerify(exactly = 1) { repository.crear(any(), any(), any(), any()) }
        coVerify(exactly = 0) { repository.actualizar(any(), any(), any(), any()) }
        coVerify(exactly = 0) { repository.eliminar(any()) }
    }

    // ---------- PUT ----------

    @Test
    fun actualizar_valida_los_campos() = runTest {
        viewModel.actualizarEntregable(0, "T", "D", "pendiente")
        assertEquals("Identificador inválido.", viewModel.error.value)

        viewModel.actualizarEntregable(1, "", "D", "pendiente")
        assertEquals("El título es obligatorio.", viewModel.error.value)

        viewModel.actualizarEntregable(1, "T", " ", "pendiente")
        assertEquals("La descripción es obligatoria.", viewModel.error.value)

        viewModel.actualizarEntregable(1, "T", "D", "")
        assertEquals("El estado es obligatorio.", viewModel.error.value)

        coVerify(exactly = 0) { repository.actualizar(any(), any(), any(), any()) }
    }

    @Test
    fun actualizar_correcto_muestra_mensaje() = runTest {
        coEvery { repository.actualizar(1, "T", "D", "aprobado") } returns EntregableResponse(ok = true)

        viewModel.actualizarEntregable(1, " T ", " D ", " aprobado ")

        assertEquals("Entregable actualizado correctamente.", viewModel.mensaje.value)
        assertNull(viewModel.error.value)
    }

    @Test
    fun actualizar_rechazado_o_con_error() = runTest {
        coEvery { repository.actualizar(any(), any(), any(), any()) } returns
                EntregableResponse(ok = false, mensaje = "No autorizado")
        viewModel.actualizarEntregable(1, "T", "D", "aprobado")
        assertEquals("No autorizado", viewModel.error.value)

        coEvery { repository.actualizar(any(), any(), any(), any()) } returns EntregableResponse(ok = false)
        viewModel.actualizarEntregable(1, "T", "D", "aprobado")
        assertEquals("No se pudo actualizar el entregable.", viewModel.error.value)

        coEvery { repository.actualizar(any(), any(), any(), any()) } throws IOException()
        viewModel.actualizarEntregable(1, "T", "D", "aprobado")
        assertEquals("Error al actualizar el entregable.", viewModel.error.value)
    }

    // ---------- DELETE ----------

    @Test
    fun eliminar_con_id_invalido_muestra_error() = runTest {
        viewModel.eliminarEntregable(0)

        assertEquals("Identificador inválido.", viewModel.error.value)
        coVerify(exactly = 0) { repository.eliminar(any()) }
    }

    @Test
    fun eliminar_correcto_rechazado_o_con_error() = runTest {
        coEvery { repository.eliminar(1) } returns MensajeApiResponse(ok = true, mensaje = "ok")
        viewModel.eliminarEntregable(1)
        assertEquals("Entregable eliminado correctamente.", viewModel.mensaje.value)

        coEvery { repository.eliminar(1) } returns MensajeApiResponse(ok = false, mensaje = "Solo administradores")
        viewModel.eliminarEntregable(1)
        assertEquals("Solo administradores", viewModel.error.value)

        coEvery { repository.eliminar(1) } throws IOException()
        viewModel.eliminarEntregable(1)
        assertEquals("Error al eliminar el entregable.", viewModel.error.value)
    }

    @Test
    fun limpiar_mensajes_borra_error_y_mensaje() = runTest {
        viewModel.eliminarEntregable(0)
        viewModel.limpiarMensajes()

        assertNull(viewModel.error.value)
        assertNull(viewModel.mensaje.value)
    }
}
