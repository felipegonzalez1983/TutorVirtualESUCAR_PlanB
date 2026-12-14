package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.remote.ClimaActual
import cl.duoc.tutorvirtual.data.remote.ClimaApiService
import cl.duoc.tutorvirtual.data.remote.ClimaResponse
import cl.duoc.tutorvirtual.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ClimaViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = mockk<ClimaApiService>()

    private val actual = ClimaActual("2026-12-14T17:00", 27.5, 30, 12.0)

    @Test
    fun al_iniciar_consulta_el_clima_de_santiago() = runTest {
        coEvery { api.obtenerClima(any(), any(), any(), any()) } returns
                ClimaResponse(-33.45, -70.65, "America/Santiago", actual)

        val viewModel = ClimaViewModel(api)

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals(actual, estado.clima)
        assertNull(estado.error)
    }

    @Test
    fun sin_internet_muestra_error_y_conserva_el_ultimo_clima() = runTest {
        coEvery { api.obtenerClima(any(), any(), any(), any()) } returns
                ClimaResponse(-33.45, -70.65, "America/Santiago", actual)
        val viewModel = ClimaViewModel(api)

        coEvery { api.obtenerClima(any(), any(), any(), any()) } throws IOException("sin red")
        viewModel.cargarClima()

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals(actual, estado.clima)
        assertEquals(
            "No se pudo consultar el clima. Revisa tu conexión a Internet.",
            estado.error
        )
    }
}
