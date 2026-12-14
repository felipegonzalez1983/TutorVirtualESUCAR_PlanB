package cl.duoc.tutorvirtual.viewmodel

import android.app.Application
import cl.duoc.tutorvirtual.data.EsucarRoomRepository
import cl.duoc.tutorvirtual.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EsucarDatabaseViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val application = mockk<Application>(relaxed = true)
    private val repository = mockk<EsucarRoomRepository>(relaxed = true)

    @Test
    fun base_lista_cuando_existen_las_cinco_etapas() = runTest {
        coEvery { repository.contarEtapas() } returns 5

        val viewModel = EsucarDatabaseViewModel(application, repository)

        assertTrue(viewModel.baseDatosLista.value)
        assertNull(viewModel.mensajeError.value)
    }

    @Test
    fun base_no_lista_si_faltan_etapas() = runTest {
        coEvery { repository.contarEtapas() } returns 3

        assertFalse(EsucarDatabaseViewModel(application, repository).baseDatosLista.value)
    }

    @Test
    fun error_de_base_de_datos_se_informa() = runTest {
        coEvery { repository.inicializarEtapas() } throws IllegalStateException("Disco lleno")
        val viewModel = EsucarDatabaseViewModel(application, repository)
        assertFalse(viewModel.baseDatosLista.value)
        assertEquals("Disco lleno", viewModel.mensajeError.value)

        coEvery { repository.inicializarEtapas() } throws IllegalStateException()
        assertEquals("Error de base de datos", EsucarDatabaseViewModel(application, repository).mensajeError.value)
    }
}
