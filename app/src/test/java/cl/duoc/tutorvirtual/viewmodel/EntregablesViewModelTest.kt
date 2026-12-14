package cl.duoc.tutorvirtual.viewmodel

import android.app.Application
import cl.duoc.tutorvirtual.data.EntregablesPreferences
import cl.duoc.tutorvirtual.data.EsucarRoomRepository
import cl.duoc.tutorvirtual.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test

class EntregablesViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val application = mockk<Application>(relaxed = true)
    private val preferences = mockk<EntregablesPreferences>(relaxed = true)
    private val repository = mockk<EsucarRoomRepository>(relaxed = true)

    private fun crearViewModel(): EntregablesViewModel {
        every { preferences.obtenerEstado(any()) } answers {
            flowOf(if (firstArg<Int>() == 2) "Enviado" else "Por iniciar")
        }
        return EntregablesViewModel(application, preferences, repository)
    }

    @Test
    fun al_iniciar_sincroniza_datastore_con_sqlite() = runTest {
        crearViewModel()

        coVerify { repository.inicializarEtapas() }
        coVerify { repository.actualizarEstadoEtapa(2, "Enviado") }
        coVerify(exactly = 5) { repository.actualizarEstadoEtapa(any(), any()) }
    }

    @Test
    fun si_la_sincronizacion_falla_el_viewmodel_igual_se_crea() = runTest {
        coEvery { repository.inicializarEtapas() } throws IllegalStateException("db")

        val viewModel = crearViewModel()

        assertEquals(5, viewModel.etapas.size)
        coVerify(exactly = 0) { repository.actualizarEstadoEtapa(any(), any()) }
    }

    @Test
    fun observar_estado_reutiliza_el_mismo_flujo_por_etapa() = runTest {
        val viewModel = crearViewModel()

        val primero = viewModel.observarEstado(2)
        val segundo = viewModel.observarEstado(2)

        assertSame(primero, segundo)
        assertEquals("Enviado", primero.first())
    }

    @Test
    fun guardar_estado_actualiza_room_y_datastore() = runTest {
        val viewModel = crearViewModel()

        viewModel.guardarEstado(3, "Aprobado")

        coVerify { repository.actualizarEstadoEtapa(3, "Aprobado") }
        coVerify { preferences.guardarEstado(3, "Aprobado") }
    }

    @Test
    fun guardar_estado_rechaza_estado_o_etapa_invalidos() = runTest {
        val viewModel = crearViewModel()

        val errorEstado = assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { viewModel.guardarEstado(1, "Terminado") }
        }
        val errorEtapa = assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { viewModel.guardarEstado(9, "Aprobado") }
        }

        assertEquals("Estado académico no válido", errorEstado.message)
        assertEquals("Etapa académica no válida", errorEtapa.message)
        coVerify(exactly = 0) { preferences.guardarEstado(any(), any()) }
        verify { preferences.obtenerEstado(1) }
    }
}
