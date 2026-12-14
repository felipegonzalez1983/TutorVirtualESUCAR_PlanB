package cl.duoc.tutorvirtual.viewmodel

import android.app.Application
import cl.duoc.tutorvirtual.data.EsucarRoomRepository
import cl.duoc.tutorvirtual.data.local.EntregableEntity
import cl.duoc.tutorvirtual.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegistroEntregableViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<EsucarRoomRepository>(relaxed = true)
    private val viewModel = RegistroEntregableViewModel(mockk<Application>(relaxed = true), repository)

    private suspend fun registrar(
        etapaId: Int = 1,
        titulo: String = "Planteamiento",
        descripcion: String = "Borrador del capítulo uno",
        fecha: String = "2026-12-20",
        estado: String = "Por iniciar"
    ) = viewModel.registrarEntregable(etapaId, titulo, descripcion, fecha, estado)

    @Test
    fun expone_etapas_ordenadas_y_estados_disponibles() {
        assertEquals((1..5).toList(), viewModel.etapas.map { it.id })
        assertEquals(listOf("Por iniciar", "En desarrollo", "Enviado", "Aprobado"), viewModel.estadosDisponibles)
    }

    @Test
    fun registro_valido_guarda_el_entregable_limpio() = runTest {
        val guardado = slot<EntregableEntity>()
        coEvery { repository.guardarEntregable(capture(guardado)) } returns 1L

        val error = registrar(titulo = "  Planteamiento  ", fecha = " 2026-12-20 ")

        assertNull(error)
        coVerify { repository.inicializarEtapas() }
        assertEquals("Planteamiento", guardado.captured.titulo)
        assertEquals("2026-12-20", guardado.captured.fechaEntrega)
        assertEquals(1, guardado.captured.etapaId)
    }

    @Test
    fun registro_invalido_devuelve_el_primer_error_y_no_guarda() = runTest {
        assertEquals("Selecciona una etapa válida.", registrar(etapaId = 99))
        assertEquals("Debes ingresar un título.", registrar(titulo = " "))
        assertEquals("Escribe al menos 10 caracteres.", registrar(descripcion = "Corta"))
        assertEquals("La fecha debe tener formato AAAA-MM-DD.", registrar(fecha = "20-12-2026"))
        assertEquals("Selecciona un estado válido.", registrar(estado = "Terminado"))

        coVerify(exactly = 0) { repository.guardarEntregable(any()) }
    }

    @Test
    fun error_de_base_de_datos_devuelve_mensaje() = runTest {
        coEvery { repository.guardarEntregable(any()) } throws IllegalStateException("db")

        assertEquals("No se pudo guardar el entregable.", registrar())
    }

    @Test
    fun observar_entregables_entrega_los_datos_de_room() = runTest {
        val entregable = EntregableEntity(1, 2, "T", "Descripción", "2026-12-20")
        every { repository.observarEntregables(2) } returns flowOf(listOf(entregable))

        assertEquals(listOf(entregable), viewModel.observarEntregables(2).first())
    }

    @Test
    fun observar_entregables_con_error_entrega_lista_vacia() = runTest {
        every { repository.observarEntregables(2) } returns flow { throw IllegalStateException("db") }

        assertTrue(viewModel.observarEntregables(2).first().isEmpty())
    }
}
